package io.microsphere.process;

import io.microsphere.Loggable;
import io.microsphere.LoggingTest;
import io.microsphere.io.FastByteArrayInputStream;
import io.microsphere.io.FastByteArrayOutputStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import static io.microsphere.process.ProcessExecutor.destroyProcess;
import static io.microsphere.process.ProcessManager.INSTANCE;
import static io.microsphere.util.ShutdownHookUtils.getShutdownHookCallbacks;
import static java.lang.Thread.currentThread;
import static java.nio.charset.StandardCharsets.UTF_8;
import static java.util.concurrent.TimeUnit.MILLISECONDS;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link ProcessExecutor} Test
 *
 * @author <a href="mailto:mercyblitz@gmail.com">Mercy<a/>
 * @see ProcessExecutorTest
 * @since 1.0.0
 */
class ProcessExecutorTest extends LoggingTest implements Loggable {

    private FastByteArrayOutputStream outputStream;

    @BeforeEach
    void setUp() {
        this.outputStream = new FastByteArrayOutputStream(8 * 1024);
    }

    @AfterEach
    void tearDown() {
        this.outputStream.close();
    }

    @Test
    void testExecute() throws Exception {
        ProcessExecutor processExecutor = new ProcessExecutor("java", "-version");
        processExecutor.execute(this.outputStream);
        assertTrue(this.outputStream.size() > 0);
        String response = this.outputStream.toString();
        log(response);
    }

    /**
     * Arguments containing whitespace must be passed to the process as a single token.
     * <p>
     * {@code "-Dfoo=a b"} is one JVM option. With the previous join-then-split
     * implementation, the command line became {@code "java -Dfoo=a b -version"} and was
     * re-split into {@code ["java", "-Dfoo=a", "b", "-version"]}, making {@code java}
     * treat {@code "b"} as the main class and fail with a non-zero exit value.
     */
    @Test
    void testExecuteWithArgumentContainingWhitespace() throws Exception {
        ProcessExecutor processExecutor = new ProcessExecutor("java", "-Dfoo=a b", "-version");
        processExecutor.execute(this.outputStream);
        assertTrue(this.outputStream.size() > 0);
        log(this.outputStream.toString());
    }

    @Test
    void testNullCommand() {
        assertThrows(IllegalArgumentException.class, () -> new ProcessExecutor(null));
    }

    @Test
    void testNullOption() {
        assertThrows(IllegalArgumentException.class, () -> new ProcessExecutor("java", (String) null));
    }

    @Test
    void testExecuteWithTimeout() {
        ProcessExecutor processExecutor = new ProcessExecutor("javac", "--help");
        assertThrows(TimeoutException.class, () -> processExecutor.execute(this.outputStream, 1));
        assertEquals(0, this.outputStream.size());
    }

    @Test
    void testExecuteOnFailed() {
        ProcessExecutor processExecutor = new ProcessExecutor("javac", "-a");
        assertThrows(IOException.class, () -> processExecutor.execute(this.outputStream));
    }

    @Test
    void testExecuteOnNotFoundCommand() {
        ProcessExecutor processExecutor = new ProcessExecutor("not-found-command");
        assertThrows(IOException.class, () -> processExecutor.execute(this.outputStream));
    }

    /**
     * When {@link Process#waitFor(long, TimeUnit)} returns {@code false} (the process does not
     * finish within the timeout), the process must be destroyed forcibly (no orphan process),
     * the process input stream must be closed (no fd leak), and a {@link TimeoutException} must
     * be thrown instead of the obscure {@link IllegalThreadStateException} from
     * {@link Process#exitValue()}.
     */
    @Test
    void testExecuteOnInnerTimeoutDestroysProcess() {
        TrackingProcess process = new TrackingProcess(false, false);
        ProcessExecutor processExecutor = new ProcessExecutor("any-command") {
            @Override
            Process startProcess() {
                return process;
            }
        };
        TimeoutException timeoutException = assertThrows(TimeoutException.class,
                () -> processExecutor.execute(this.outputStream, 10, TimeUnit.SECONDS));
        assertTrue(timeoutException.getMessage().contains("timed out"));
        assertTrue(process.destroyedForcibly, "The orphan process must be destroyed forcibly");
        assertTrue(process.inputStream.closed, "The process input stream must be closed");
        assertFalse(INSTANCE.unfinishedProcessesMap().containsKey(process),
                "The process must be removed from the ProcessManager");
    }

    /**
     * When the worker thread hangs on draining the process output (a hung process), the caller's
     * timeout must destroy the referenced process so that it does not become an orphan.
     */
    @Test
    void testExecuteOnOuterTimeoutDestroysProcess() {
        TrackingProcess process = new TrackingProcess(true, true);
        ProcessExecutor processExecutor = new ProcessExecutor("any-command") {
            @Override
            Process startProcess() {
                return process;
            }
        };
        assertThrows(TimeoutException.class, () -> processExecutor.execute(this.outputStream, 50, MILLISECONDS));
        assertTrue(process.destroyedForcibly, "The hung process must be destroyed forcibly");
    }

    @Test
    void testDestroyProcess() {
        TrackingProcess process = new TrackingProcess(true, true);
        destroyProcess(process);
        assertTrue(process.destroyedForcibly, "The process must be destroyed forcibly");
        destroyProcess(process);
        destroyProcess(null);
    }

    /**
     * When the calling thread is interrupted while waiting in {@code Future.get()}, the execution
     * must fail with an {@link IOException} caused by the {@link InterruptedException}, and the
     * interrupt flag must be restored so that upper-layer cancellation semantics keep working.
     * The interrupt flag is set before the call, so {@code Future.get()} responds deterministically
     * without any timing dependency.
     */
    @Test
    void testExecuteOnInterruptRestoresInterruptFlag() throws Exception {
        TrackingProcess process = new TrackingProcess(true, true); // blocking output : the worker hangs
        ProcessExecutor processExecutor = new ProcessExecutor("any-command") {
            @Override
            Process startProcess() {
                return process;
            }
        };
        try {
            currentThread().interrupt();
            IOException exception = assertThrows(IOException.class,
                    () -> processExecutor.execute(this.outputStream, 10, TimeUnit.SECONDS));
            assertTrue(exception.getCause() instanceof InterruptedException,
                    "The InterruptedException must be preserved as the cause");
            assertTrue(exception.getMessage().contains("interrupted"));
            assertTrue(currentThread().isInterrupted(), "The interrupt flag must be restored");
        } finally {
            // Clear the interrupt flag so that it does not leak into subsequent tests
            Thread.interrupted();
            processExecutor.close();
        }
    }

    /**
     * {@link ProcessExecutor#close()} must remove the JVM shutdown hook callback that the constructor
     * registered, so that a discarded executor no longer retains its worker thread pool.
     */
    @Test
    void testCloseReleasesResources() throws Exception {
        int callbacksBefore = getShutdownHookCallbacks().size();

        ProcessExecutor processExecutor = new ProcessExecutor("java", "-version");
        assertEquals(callbacksBefore + 1, getShutdownHookCallbacks().size(),
                "The constructor must register one shutdown hook callback");

        processExecutor.execute(this.outputStream);
        assertTrue(this.outputStream.size() > 0);

        processExecutor.close();
        assertEquals(callbacksBefore, getShutdownHookCallbacks().size(),
                "close() must remove the shutdown hook callback");

        assertDoesNotThrow(processExecutor::close, "close() must be idempotent");
        assertEquals(callbacksBefore, getShutdownHookCallbacks().size());
    }

    @Test
    void testExecuteAfterClose() {
        ProcessExecutor processExecutor = new ProcessExecutor("java", "-version");
        processExecutor.close();

        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> processExecutor.execute(this.outputStream));
        assertTrue(exception.getMessage().contains("closed"));
    }

    /**
     * When the process output fits within the configured cap, the execution succeeds and the
     * buffered content is written to the caller's stream exactly once.
     */
    @Test
    void testExecuteWithMaxOutputSize() throws Exception {
        byte[] content = "Hello, World!".getBytes(UTF_8);
        TrackingProcess process = new TrackingProcess(true, false) {
            @Override
            public InputStream getInputStream() {
                return new FastByteArrayInputStream(content);
            }
        };
        ProcessExecutor processExecutor = new ProcessExecutor("any-command") {
            @Override
            Process startProcess() {
                return process;
            }
        };
        try {
            processExecutor.execute(this.outputStream, 10, TimeUnit.SECONDS, 1024);
            assertEquals("Hello, World!", new String(this.outputStream.toByteArray(), UTF_8));
        } finally {
            processExecutor.close();
        }
    }

    /**
     * When the process output exceeds the configured cap, the execution must fail with an
     * {@link IOException}, the process must be destroyed (no orphan, no further flooding), and
     * nothing must be written to the caller's stream.
     */
    @Test
    void testExecuteOnOutputExceedingLimit() throws Exception {
        byte[] content = new byte[1024];
        TrackingProcess process = new TrackingProcess(true, false) {
            @Override
            public InputStream getInputStream() {
                return new FastByteArrayInputStream(content);
            }
        };
        ProcessExecutor processExecutor = new ProcessExecutor("any-command") {
            @Override
            Process startProcess() {
                return process;
            }
        };
        try {
            IOException exception = assertThrows(IOException.class,
                    () -> processExecutor.execute(this.outputStream, 10, TimeUnit.SECONDS, 512));
            // Unwrap to the root cause thrown by the bounded copy
            Throwable rootCause = exception;
            while (rootCause.getCause() != null) {
                rootCause = rootCause.getCause();
            }
            assertTrue(rootCause.getMessage().contains("exceeds"),
                    "The root cause must report the output overflow");
            assertTrue(process.destroyedForcibly, "The process must be destroyed on output overflow");
            assertEquals(0, this.outputStream.size(), "Nothing must be written on output overflow");
        } finally {
            processExecutor.close();
        }
    }

    @Test
    void testExecuteOnInvalidMaxOutputSize() throws Exception {
        ProcessExecutor processExecutor = new ProcessExecutor("java", "-version");
        try {
            assertThrows(IllegalArgumentException.class,
                    () -> processExecutor.execute(this.outputStream, 10, TimeUnit.SECONDS, 0));
            assertThrows(IllegalArgumentException.class,
                    () -> processExecutor.execute(this.outputStream, 10, TimeUnit.SECONDS, -1));
        } finally {
            processExecutor.close();
        }
    }

    /**
     * A controllable {@link Process} to test the timeout semantics :
     * {@link #waitFor(long, TimeUnit)} returns the configured result, and reads on the input
     * stream either reach EOF immediately or block to simulate a hung process output.
     */
    static class TrackingProcess extends Process {

        final TrackingInputStream inputStream;

        final boolean waitForResult;

        volatile boolean destroyedForcibly;

        volatile boolean destroyed;

        TrackingProcess(boolean waitForResult, boolean blockingOutput) {
            this.waitForResult = waitForResult;
            this.inputStream = new TrackingInputStream(blockingOutput);
        }

        @Override
        public OutputStream getOutputStream() {
            return new FastByteArrayOutputStream();
        }

        @Override
        public InputStream getInputStream() {
            return this.inputStream;
        }

        @Override
        public InputStream getErrorStream() {
            return this.inputStream;
        }

        @Override
        public int waitFor() {
            return 0;
        }

        @Override
        public boolean waitFor(long timeout, TimeUnit unit) {
            return this.waitForResult;
        }

        @Override
        public int exitValue() {
            return 0;
        }

        @Override
        public void destroy() {
            this.destroyed = true;
        }

        @Override
        public Process destroyForcibly() {
            this.destroy();
            this.destroyedForcibly = true;
            return this;
        }

        @Override
        public boolean isAlive() {
            return !this.destroyed;
        }
    }

    /**
     * An {@link InputStream} that tracks its close status, and optionally blocks the reads
     * to simulate a hung process output.
     */
    static class TrackingInputStream extends InputStream {

        private final boolean blocking;

        volatile boolean closed;

        TrackingInputStream(boolean blocking) {
            this.blocking = blocking;
        }

        @Override
        public int read() throws IOException {
            if (this.blocking) {
                try {
                    new CountDownLatch(1).await(); // simulate a hung process output
                } catch (InterruptedException e) {
                    currentThread().interrupt(); // restore the interrupt status
                }
            }
            return -1; // EOF
        }

        @Override
        public void close() {
            this.closed = true;
        }
    }
}
