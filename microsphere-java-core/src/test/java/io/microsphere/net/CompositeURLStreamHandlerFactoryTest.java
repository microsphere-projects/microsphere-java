package io.microsphere.net;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.net.URLStreamHandler;
import java.net.URLStreamHandlerFactory;
import java.util.List;

import static io.microsphere.constants.ProtocolConstants.FILE_PROTOCOL;
import static io.microsphere.lang.Prioritized.COMPARATOR;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link CompositeURLStreamHandlerFactory} Test
 *
 * @author <a href="mailto:mercyblitz@gmail.com">Mercy<a/>
 * @see CompositeURLStreamHandlerFactory
 * @since 1.0.0
 */
class CompositeURLStreamHandlerFactoryTest {

    private StandardURLStreamHandlerFactory factory;

    private CompositeURLStreamHandlerFactory compositeFactory;

    @BeforeEach
    void setUp() {
        factory = new StandardURLStreamHandlerFactory();
        compositeFactory = new CompositeURLStreamHandlerFactory();
        compositeFactory.addURLStreamHandlerFactory(factory);
    }

    @Test
    void testCreateURLStreamHandler() {
        URLStreamHandler handler = compositeFactory.createURLStreamHandler(FILE_PROTOCOL);
        assertNotNull(handler);
    }

    @Test
    void testAddURLStreamHandlerFactory() {
        assertSame(compositeFactory, compositeFactory.addURLStreamHandlerFactory(compositeFactory));
        assertEquals(1, compositeFactory.getFactories().size());
    }

    @Test
    void testAddURLStreamHandlerFactoryOnNull() {
        assertSame(compositeFactory, compositeFactory.addURLStreamHandlerFactory(null));
        assertEquals(1, compositeFactory.getFactories().size());
    }

    @Test
    void testAddURLStreamHandlerFactoryOnComposite() {
        CompositeURLStreamHandlerFactory newCompositeFactory = new CompositeURLStreamHandlerFactory();
        newCompositeFactory.addURLStreamHandlerFactory(factory);
        compositeFactory.addURLStreamHandlerFactory(newCompositeFactory);
        assertEquals(1, compositeFactory.getFactories().size());
    }

    @Test
    void testGetFactories() {
        testAddURLStreamHandlerFactoryOnComposite();
        List<URLStreamHandlerFactory> factories = compositeFactory.getFactories();
        assertEquals(1, factories.size());
        assertTrue(factories.contains(factory));
    }

    @Test
    void testGetComparator() {
        assertSame(COMPARATOR, compositeFactory.getComparator());
    }

    @Test
    void testTestToString() {
        assertNotNull(compositeFactory.toString());
    }
}
