package io.microsphere.process;

import io.microsphere.Loggable;
import io.microsphere.io.FastByteArrayOutputStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static io.microsphere.process.ProcessManager.INSTANCE;
import static java.util.concurrent.Executors.newFixedThreadPool;
import static java.util.concurrent.TimeUnit.SECONDS;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;

/**
 * {@link ProcessManager} Test
 *
 * @author <a href="mailto:mercyblitz@gmail.com">Mercy<a/>
 * @see ProcessManager
 * @since 1.0.0
 */
class ProcessManagerTest implements Loggable {

    @BeforeEach
    void setUp() {
        INSTANCE.unfinishedProcessesCache.clear();
    }

    @Test
    void test() {
        ProcessManager processManager = INSTANCE;
        ProcessExecutor processExecutor = new ProcessExecutor("java", "-version");
        ExecutorService executorService = newFixedThreadPool(1);
        ByteArrayOutputStream outputStream = new FastByteArrayOutputStream(8 * 1024);
        TimeUnit timeUnit = SECONDS;
        long timeout = timeUnit.toMillis(2);
        Future<Boolean> future = executorService.submit(() -> {
            processExecutor.execute(outputStream, timeout);
            return true;
        });

        while (!future.isDone()) {
            Map<Process, Object> unfinishedProcessesMap = processManager.unfinishedProcessesMap();
            for (Map.Entry<Process, Object> entry : unfinishedProcessesMap.entrySet()) {
                Process process = entry.getKey();
                Object holder = entry.getValue();
                assertNotNull(process);
                assertSame(INSTANCE, holder);
            }
        }

        executorService.shutdown();

        String response = new String(outputStream.toByteArray());
        log(response);
    }

}
