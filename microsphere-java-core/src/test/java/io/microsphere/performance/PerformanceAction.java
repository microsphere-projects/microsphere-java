package io.microsphere.performance;

/**
 * {@link PerformanceAction}
 *
 * @author <a href="mailto:mercyblitz@gmail.com">Mercy</a>
 * @see PerformanceAction
 * @since 1.0.0
 */
public interface PerformanceAction<T> {

    T execute();

}
