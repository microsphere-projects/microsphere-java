package io.microsphere.process;

import io.microsphere.annotation.ConfigurationProperty;
import io.microsphere.annotation.Nonnull;
import io.microsphere.annotation.Nullable;
import io.microsphere.io.FastByteArrayOutputStream;
import io.microsphere.io.IOUtils;
import io.microsphere.logging.Logger;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import static io.microsphere.annotation.ConfigurationProperty.SYSTEM_PROPERTIES_SOURCE;
import static io.microsphere.concurrent.CustomizedThreadFactory.newThreadFactory;
import static io.microsphere.concurrent.ExecutorUtils.shutdown;
import static io.microsphere.logging.LoggerFactory.getLogger;
import static io.microsphere.process.ProcessManager.INSTANCE;
import static io.microsphere.text.FormatUtils.format;
import static io.microsphere.util.ArrayUtils.arrayToString;
import static io.microsphere.util.ArrayUtils.combine;
import static io.microsphere.util.Assert.assertNoNullElements;
import static io.microsphere.util.Assert.assertNotBlank;
import static io.microsphere.util.Assert.assertTrue;
import static io.microsphere.util.ExceptionUtils.wrap;
import static io.microsphere.util.ShutdownHookUtils.addShutdownHookCallback;
import static io.microsphere.util.ShutdownHookUtils.removeShutdownHookCallback;
import static java.lang.Long.getLong;
import static java.lang.Long.parseLong;
import static java.lang.Thread.currentThread;
import static java.util.concurrent.Executors.newSingleThreadExecutor;
import static java.util.concurrent.TimeUnit.MILLISECONDS;

/**
 * {@link Process} Executor
 *
 * <p>Executes operating system commands and manages the execution lifecycle, including handling input/output streams,
 * monitoring process status, and enforcing timeouts. This class wraps command execution in a structured way to provide
 * enhanced control and integration with the framework.
 *
 * <p>The command and its options are passed to {@link ProcessBuilder} as an argument array, preserved as-is:
 * whitespace inside an argument (e.g. {@code "-Dfoo=a b"}) is passed to the process as a single token, and no
 * shell is involved at all.
 *
 * <p>Each instance owns a worker thread and a JVM shutdown hook callback, which are released by
 * {@link #close()}. When the instance is no longer needed, close it (ideally with a try-with-resources block)
 * so that both can be reclaimed in long-running applications. If it is never closed, the worker thread and
 * the callback simply live until the JVM exits.
 *
 * <p>The process output is buffered in memory up to {@link #MAX_OUTPUT_SIZE} bytes (8 MB by default,
 * configurable via the {@code process.execution.max-output-size} system property or the
 * {@link #execute(OutputStream, long, TimeUnit, long)} overload), so a command with unbounded output
 * cannot exhaust the JVM heap. If the output exceeds the cap, the process is destroyed and an
 * {@link IOException} is thrown.
 *
 * <h3>Example Usage</h3>
 * <pre>
 *     // Execute a simple command with options and capture output
 *     ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
 *     try (ProcessExecutor executor = new ProcessExecutor("ls", "-l", "/home")) {
 *         executor.execute(outputStream);
 *     }
 *     System.out.println("Command Output: " + outputStream.toString());
 *
 *     // Execute a command with timeout protection
 *     try (ProcessExecutor executor = new ProcessExecutor("ls", "-l", "/home")) {
 *         executor.execute(outputStream, 5000); // 5 seconds timeout
 *     } catch (TimeoutException e) {
 *         System.err.println("Command timed out!");
 *     }
 * </pre>
 *
 * @author <a href="mailto:mercyblitz@gmail.com">Mercy</a>
 * @see ProcessManager
 * @since 1.0.0
 */
public class ProcessExecutor implements AutoCloseable {

    private static final Logger logger = getLogger(ProcessExecutor.class);

    /**
     * The default property value for the timeout of process execution : 30 seconds
     */
    public static final String DEFAULT_PROCESS_EXECUTION_TIMEOUT_PROPERTY_VALUE = "30000";

    /**
     * The default property value for the timeout of process execution : 30 seconds
     *
     * @deprecated Use {@link #DEFAULT_PROCESS_EXECUTION_TIMEOUT_PROPERTY_VALUE} instead. This constant
     * misspells "VALUE" as "VAUE" and is retained only for backward compatibility.
     */
    @Deprecated
    public static final String DEFAULT_PROCESS_EXECUTION_TIMEOUT_PROPERTY_VAUE = DEFAULT_PROCESS_EXECUTION_TIMEOUT_PROPERTY_VALUE;

    /**
     * The default value for the timeout of process execution : 30 seconds
     */
    public static final long DEFAULT_PROCESS_EXECUTION_TIMEOUT = parseLong(DEFAULT_PROCESS_EXECUTION_TIMEOUT_PROPERTY_VALUE);

    /**
     * The property name for the timeout of process execution : "process.execution.timeout"
     *
     * @see #DEFAULT_PROCESS_EXECUTION_TIMEOUT_PROPERTY_VALUE
     * @see #DEFAULT_PROCESS_EXECUTION_TIMEOUT
     */
    @ConfigurationProperty(
            type = long.class,
            defaultValue = DEFAULT_PROCESS_EXECUTION_TIMEOUT_PROPERTY_VALUE,
            source = SYSTEM_PROPERTIES_SOURCE
    )
    public static final String PROCESS_EXECUTION_TIMEOUT_PROPERTY_NAME = "process.execution.timeout";

    /**
     * the timeout of process execution
     */
    public static final long DEFAULT_TIMEOUT = getLong(PROCESS_EXECUTION_TIMEOUT_PROPERTY_NAME, DEFAULT_PROCESS_EXECUTION_TIMEOUT);

    /**
     * The default property value for the maximum size of the process output : 8 MB
     */
    public static final String DEFAULT_PROCESS_EXECUTION_MAX_OUTPUT_SIZE_PROPERTY_VALUE = "8388608";

    /**
     * The default value for the maximum size of the process output in bytes : 8 MB
     */
    public static final long DEFAULT_MAX_OUTPUT_SIZE = parseLong(DEFAULT_PROCESS_EXECUTION_MAX_OUTPUT_SIZE_PROPERTY_VALUE);

    /**
     * The property name for the maximum size of the process output : "process.execution.max-output-size"
     *
     * @see #DEFAULT_MAX_OUTPUT_SIZE
     */
    @ConfigurationProperty(
            type = long.class,
            defaultValue = DEFAULT_PROCESS_EXECUTION_MAX_OUTPUT_SIZE_PROPERTY_VALUE,
            source = SYSTEM_PROPERTIES_SOURCE
    )
    public static final String PROCESS_EXECUTION_MAX_OUTPUT_SIZE_PROPERTY_NAME = "process.execution.max-output-size";

    /**
     * The default maximum size of the process output in bytes : 8 MB, unless the system property
     * {@value #PROCESS_EXECUTION_MAX_OUTPUT_SIZE_PROPERTY_NAME} overrides it.
     * <p>
     * The process output is buffered in memory before being written to the caller's stream, so this
     * cap protects the JVM from an {@link OutOfMemoryError} caused by commands with large output.
     * </p>
     */
    public static final long MAX_OUTPUT_SIZE = getLong(PROCESS_EXECUTION_MAX_OUTPUT_SIZE_PROPERTY_NAME, DEFAULT_MAX_OUTPUT_SIZE);

    private static final ProcessManager PROCESS_MANAGER = INSTANCE;

    /**
     * The command and its arguments, preserved as-is. Arguments are never joined
     * and re-split, so whitespace inside an argument (e.g. {@code -Dfoo=a b}) is
     * passed to the process as a single token.
     */
    private final String[] command;

    private final ExecutorService executor;

    /**
     * The JVM shutdown hook callback that shuts down {@link #executor}; kept as a field so that
     * {@link #close()} can remove it from the shutdown hook registry.
     */
    private final Runnable shutdownHookCallback;

    /**
     * Whether this executor has been closed by {@link #close()}.
     */
    private final AtomicBoolean closed = new AtomicBoolean(false);

    /**
     * Constructor
     *
     * @param command command, must not be {@code null}
     * @param options command options, each must not be {@code null}
     * @throws IllegalArgumentException if {@code command} or any element of {@code options} is {@code null}
     */
    public ProcessExecutor(@Nonnull String command, @Nullable String... options) {
        assertNotBlank(command, () -> "The command must not be blank");
        assertNoNullElements(options, () -> "The command options must not contain null elements");
        String[] commandArray = combine(command, options);
        this.command = commandArray;
        this.executor = newSingleThreadExecutor(newThreadFactory("process-exec", true));
        this.shutdownHookCallback = () -> shutdown(this.executor);
        addShutdownHookCallback(this.shutdownHookCallback);
    }

    /**
     * Releases the resources owned by this executor : the JVM shutdown hook callback is removed
     * from the registry, and the worker {@link ExecutorService} is shut down.
     *
     * <p>An orderly shutdown is initiated, so a command that is still running is neither interrupted
     * nor destroyed; it keeps its own timeout handling. Once this executor has been closed, any
     * further call to {@link #execute(OutputStream, long, TimeUnit)} fails with an
     * {@link IllegalStateException}. Calling this method more than once has no additional effect.
     */
    @Override
    public void close() {
        if (this.closed.compareAndSet(false, true)) {
            removeShutdownHookCallback(this.shutdownHookCallback);
            shutdown(this.executor);
        }
    }

    /**
     * Execute current process.
     *
     * @param outputStream output stream for process normal or error input stream.
     * @throws IOException      if process execution is failed.
     * @throws TimeoutException if the execution is timeout over specified {@link #DEFAULT_TIMEOUT}
     */
    public void execute(@Nonnull OutputStream outputStream) throws IOException, TimeoutException {
        this.execute(outputStream, DEFAULT_TIMEOUT);
    }

    /**
     * Execute current process.
     *
     * @param outputStream          output stream for process normal or error input stream.
     * @param timeoutInMilliseconds milliseconds timeout
     * @throws IOException      if process execution is failed.
     * @throws TimeoutException if the execution is timeout over specified <code>timeoutInMilliseconds</code>
     */
    public void execute(@Nonnull OutputStream outputStream, long timeoutInMilliseconds) throws IOException, TimeoutException {
        execute(outputStream, timeoutInMilliseconds, MILLISECONDS);
    }

    /**
     * Execute current process.
     * <p>
     * The process output is buffered in memory up to {@link #MAX_OUTPUT_SIZE} bytes (8 MB by default).
     * If the output exceeds that cap, the process is destroyed and an {@link IOException} is thrown
     * without writing anything to {@code outputStream}.
     * </p>
     *
     * @param outputStream output stream for process normal or error input stream.
     * @param timeout      the timeout value
     * @param timeUnit     {@link TimeUnit}
     * @throws IOException      if process execution is failed, or the process output exceeds {@link #MAX_OUTPUT_SIZE}
     * @throws TimeoutException if the execution is timeout over specified <code>timeout</code> and <code>timeUnit</code>
     * @throws IllegalStateException    if this executor has been {@link #close() closed}
     */
    public void execute(@Nonnull OutputStream outputStream, long timeout, @Nonnull TimeUnit timeUnit) throws IOException, TimeoutException {
        execute(outputStream, timeout, timeUnit, MAX_OUTPUT_SIZE);
    }

    /**
     * Execute current process.
     * <p>
     * The process output is buffered in memory up to {@code maxOutputSize} bytes, which bounds the
     * memory footprint of commands with large output. If the output exceeds the cap, the process is
     * destroyed and an {@link IOException} is thrown without writing anything to {@code outputStream}.
     * Pass {@link Long#MAX_VALUE} to remove the cap (the previous unbounded behavior).
     * </p>
     *
     * @param outputStream  output stream for process normal or error input stream.
     * @param timeout       the timeout value
     * @param timeUnit      {@link TimeUnit}
     * @param maxOutputSize the maximum number of output bytes to buffer, must be positive
     * @throws IOException              if process execution is failed, or the process output exceeds {@code maxOutputSize}
     * @throws TimeoutException         if the execution is timeout over specified <code>timeout</code> and <code>timeUnit</code>
     * @throws IllegalStateException    if this executor has been {@link #close() closed}
     * @throws IllegalArgumentException if {@code maxOutputSize} is not positive
     */
    public void execute(@Nonnull OutputStream outputStream, long timeout, @Nonnull TimeUnit timeUnit, long maxOutputSize) throws IOException, TimeoutException {
        if (this.closed.get()) {
            throw new IllegalStateException("This ProcessExecutor has been closed");
        }
        assertTrue(maxOutputSize > 0, () -> "The 'maxOutputSize' must be positive");

        // The reference to the running process, so that it can be destroyed on the caller's timeout
        AtomicReference<Process> processReference = new AtomicReference<>();

        Future<FastByteArrayOutputStream> future = executor.submit(() -> {
            // Use ProcessBuilder with merged stderr so we only need to drain one stream,
            // avoiding the classic stdout/stderr deadlock caused by sequential draining.
            // The command array is passed as-is: arguments containing whitespace are NOT
            // joined and re-split, so each element stays a single argument.
            Process process = startProcess();
            processReference.set(process);
            if (currentThread().isInterrupted()) {
                // The caller has timed out before/while this process was started :
                // destroy it immediately instead of leaving an orphan process behind
                destroyProcess(process);
                throw new TimeoutException(timeoutMessage(timeout, timeUnit));
            }
            InputStream processInputStream = process.getInputStream();
            FastByteArrayOutputStream targetOutputStream = new FastByteArrayOutputStream();
            int exitValue = -1;
            try {
                PROCESS_MANAGER.addUnfinishedProcess(process);
                try {
                    // Copy the merged standard + error output stream, bounded by maxOutputSize
                    copyBounded(processInputStream, targetOutputStream, maxOutputSize);
                } catch (IOException e) {
                    // The output overflowed the cap (or the stream failed) : destroy the process
                    // so that it neither floods the memory nor stays behind as an orphan
                    destroyProcess(process);
                    throw e;
                }

                // wait for the process being executed
                boolean finished = process.waitFor(timeout, timeUnit);
                if (!finished) {
                    // The process is not finished within the timeout : destroy the orphan process
                    // and surface the timeout, instead of letting exitValue() throw an obscure
                    // IllegalThreadStateException that masks the real cause
                    destroyProcess(process);
                    throw new TimeoutException(timeoutMessage(timeout, timeUnit));
                }

                // try to exit with value
                exitValue = process.exitValue();
                if (exitValue != 0) {
                    String message = format("The command['{}'] execution is exited with invalid value : {}", arrayToString(this.command), exitValue);
                    throw new IOException(message);
                }
            } finally {
                PROCESS_MANAGER.removeUnfinishedProcess(process);
                // Release the file descriptor of the process input stream.
                // IOUtils is qualified on purpose : the instance method close() would shadow a static import.
                IOUtils.close(processInputStream);
                if (logger.isTraceEnabled()) {
                    logger.trace("The command['{}'] is executed with exit value : {}", arrayToString(this.command), exitValue);
                }
            }
            return targetOutputStream;
        });

        try {
            FastByteArrayOutputStream processOutput = future.get(timeout, timeUnit);
            // Write the buffered output directly, avoiding an extra full byte[] copy
            processOutput.writeTo(outputStream);
        } catch (TimeoutException e) {
            // Interrupt the worker thread, and destroy the process (which becomes an orphan
            // otherwise) referenced by the worker above
            future.cancel(true);
            destroyProcess(processReference.get());
            throw e;
        } catch (ExecutionException e) {
            Throwable cause = e.getCause();
            if (cause instanceof TimeoutException) {
                // The inner waitFor() timed out, and the process was already destroyed there
                throw (TimeoutException) cause;
            }
            throw wrap(e, IOException.class);
        } catch (InterruptedException e) {
            // The calling thread was interrupted while waiting : cancel the worker and destroy the
            // (otherwise orphaned) process, then restore the interrupt flag so that upper-layer
            // cancellation semantics keep working, and surface the failure as an IOException
            future.cancel(true);
            destroyProcess(processReference.get());
            currentThread().interrupt();
            throw new IOException(format("The command['{}'] execution was interrupted", arrayToString(this.command)), e);
        } catch (Exception e) {
            throw wrap(e, IOException.class);
        }
    }

    /**
     * Copies at most {@code maxBytes} bytes from {@code inputStream} to {@code outputStream}.
     *
     * @param inputStream  the process output (merged standard + error stream)
     * @param outputStream the in-memory buffer
     * @param maxBytes     the maximum number of bytes to copy
     * @throws IOException if the process output exceeds {@code maxBytes}, or an I/O error occurs
     */
    private void copyBounded(InputStream inputStream, OutputStream outputStream, long maxBytes) throws IOException {
        byte[] buffer = new byte[8192];
        long total = 0;
        int read;
        while ((read = inputStream.read(buffer)) != -1) {
            total += read;
            if (total > maxBytes) {
                String message = format("The command['{}'] execution output exceeds the maximum size : {} bytes",
                        arrayToString(this.command), maxBytes);
                throw new IOException(message);
            }
            outputStream.write(buffer, 0, read);
        }
    }

    /**
     * Starts the process for the execution : the command array is passed as-is, with the error
     * stream redirected into the standard output stream.
     * <p>
     * Package-private for testability : a subclass in the same package may override it to
     * substitute a controllable {@link Process} instance.
     *
     * @return the started {@link Process}
     * @throws IOException if the process can't be started
     */
    Process startProcess() throws IOException {
        return new ProcessBuilder(this.command)
                .redirectErrorStream(true)
                .start();
    }

    private String timeoutMessage(long timeout, @Nonnull TimeUnit timeUnit) {
        return format("The command['{}'] execution is timed out : {} {}", arrayToString(this.command), timeout, timeUnit);
    }

    static void destroyProcess(@Nullable Process process) {
        if (process != null && process.isAlive()) {
            process.destroyForcibly();
        }
    }
}
