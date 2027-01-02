/**
 *
 */
package io.microsphere.io.scanner;

import io.microsphere.AbstractTestCase;
import org.junit.jupiter.api.Test;

import javax.annotation.Nonnull;
import java.net.URL;
import java.util.Enumeration;
import java.util.Set;

import static io.microsphere.io.scanner.SimpleClassScanner.INSTANCE;
import static io.microsphere.util.ClassLoaderUtils.getClassResource;
import static io.microsphere.util.ClassPathUtils.getBootstrapClassPaths;
import static java.util.Collections.emptyList;
import static java.util.Collections.enumeration;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link SimpleClassScanner} Test
 *
 * @author <a href="mailto:mercyblitz@gmail.com">Mercy</a>
 * @see SimpleClassScanner
 * @since 1.0.0
 */
class SimpleClassScannerTest extends AbstractTestCase {

    private static final SimpleClassScanner simpleClassScanner = INSTANCE;

    @Test
    void testScanPackageInDirectory() {
        Set<Class<?>> classesSet = simpleClassScanner.scan(classLoader, "io.microsphere.io.scanner");
        assertFalse(classesSet.isEmpty());
    }

    @Test
    void testScanPackageUsingClassDataRepository() {
        ClassLoader emptyResourceClassLoader = new ClassLoader(null) {
            @Override
            public Enumeration<URL> getResources(String name) {
                return enumeration(emptyList());
            }
        };
        Set<Class<?>> classesSet = simpleClassScanner.scan(emptyResourceClassLoader,
                "io.microsphere.io.scanner", false, false);
        assertNotNull(classesSet);
    }

    @Test
    void testScanPackageInJar() {
        Set<Class<?>> classesSet = simpleClassScanner.scan(classLoader, "javax.annotation.concurrent", false, true);
        assertEquals(4, classesSet.size());

        classesSet = simpleClassScanner.scan(TEST_CLASS_LOADER, "java.lang", false, true);
        assertEquals(getBootstrapClassPaths().isEmpty(), classesSet.isEmpty());

        classesSet = simpleClassScanner.scan(TEST_CLASS_LOADER, "i", false, true);
        assertTrue(classesSet.isEmpty());

    }

    @Test
    void testScanInArchive() {
        URL nonnullClassResource = getClassResource(classLoader, Nonnull.class);
        Set<Class<?>> classesSet = simpleClassScanner.scan(TEST_CLASS_LOADER, nonnullClassResource, false);
        assertFalse(classesSet.isEmpty());

        classesSet = simpleClassScanner.scan(TEST_CLASS_LOADER, nonnullClassResource, true);
        assertFalse(classesSet.isEmpty());
    }
}
