package io.microsphere.logging;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link Sfl4jLoggerFactory} Test
 *
 * @author <a href="mailto:mercyblitz@gmail.com">Mercy<a/>
 * @see Sfl4jLoggerFactory
 * @since 1.0.0
 */
class Sfl4jLoggerFactoryTest extends AbstractLoggerTest {

    @Override
    protected Logger createLogger() {
        return new Sfl4jLoggerFactory().createLogger(Sfl4jLoggerFactoryTest.class.getName());
    }

    @Test
    void testBackwardCompatibility() {
        Sfl4jLoggerFactory factory = new Sfl4jLoggerFactory();
        // The deprecated factory is substitutable by the correctly named one
        assertInstanceOf(Slf4jLoggerFactory.class, factory);
        assertEquals(Slf4jLoggerFactory.SLF4J_LOGGER_CLASS_NAME, factory.getDelegateLoggerClassName());
        assertEquals(factory.getPriority(), new Slf4jLoggerFactory().getPriority());

        // The constant remains accessible through the old class name (inherited)
        assertEquals("org.slf4j.Logger", Sfl4jLoggerFactory.SLF4J_LOGGER_CLASS_NAME);

        // Loggers created via the deprecated factory keep the legacy runtime type,
        // which is also an instance of the new logger type
        Logger logger = factory.createLogger("compat");
        assertInstanceOf(Sfl4jLoggerFactory.Sfl4jLogger.class, logger);
        assertInstanceOf(Slf4jLoggerFactory.Slf4jLogger.class, logger);
        assertTrue(logger.isInfoEnabled());
    }
}
