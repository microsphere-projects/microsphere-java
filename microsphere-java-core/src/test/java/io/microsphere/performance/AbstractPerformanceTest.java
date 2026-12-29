package io.microsphere.performance;

import io.microsphere.Loggable;

import org.junit.jupiter.api.Disabled;

import static java.lang.System.nanoTime;

/**
 * {@link AbstractPerformanceTest}
 *
 * @author <a href="mailto:mercyblitz@gmail.com">Mercy</a>
 * @see AbstractPerformanceTest
 * @since 1.0.0
 */
@Disabled
public abstract class AbstractPerformanceTest implements Loggable {

    protected <T> void execute(PerformanceAction<T> action) {
        long startTime = nanoTime();
        T returnValue = action.execute();
        long costTime = nanoTime() - startTime;
        log("action returns {}, it costs {} ns", action, returnValue, costTime);
    }
}
