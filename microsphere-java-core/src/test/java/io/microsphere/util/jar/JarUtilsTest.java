/**
 *
 */
package io.microsphere.util.jar;

import io.microsphere.LoggingTest;
import io.microsphere.filter.JarEntryFilter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.annotation.Nonnull;
import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.util.List;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;

import static io.microsphere.AbstractTestCase.createRandomTempDirectory;
import static io.microsphere.AbstractTestCase.createRandomTempFile;
import static io.microsphere.net.URLUtils.ofURL;
import static io.microsphere.util.ClassLoaderUtils.ResourceType.PACKAGE;
import static io.microsphere.util.ClassLoaderUtils.getClassLoader;
import static io.microsphere.util.ClassLoaderUtils.getClassResource;
import static io.microsphere.util.ClassLoaderUtils.getResource;
import static io.microsphere.util.StringUtils.substringBeforeLast;
import static io.microsphere.util.jar.JarUtils.MANIFEST_RESOURCE_PATH;
import static io.microsphere.util.jar.JarUtils.assertJarURLProtocol;
import static io.microsphere.util.jar.JarUtils.assertTargetFileWithinDirectory;
import static io.microsphere.util.jar.JarUtils.doExtract;
import static io.microsphere.util.jar.JarUtils.extract;
import static io.microsphere.util.jar.JarUtils.filter;
import static io.microsphere.util.jar.JarUtils.findJarEntry;
import static io.microsphere.util.jar.JarUtils.isDirectoryEntry;
import static io.microsphere.util.jar.JarUtils.resolveJarAbsolutePath;
import static io.microsphere.util.jar.JarUtils.resolveRelativePath;
import static io.microsphere.util.jar.JarUtils.toJarFile;
import static java.io.File.separator;
import static java.util.Collections.emptyList;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link JarUtils} Test
 *
 * @author <a href="mailto:mercyblitz@gmail.com">Mercy<a/>
 * @see JarUtilsTest
 * @since 1.0.0
 */
class JarUtilsTest extends LoggingTest {

    private File targetDirectory;

    private final ClassLoader classLoader = getClassLoader(getClass());

    private URL resourceURL;

    @BeforeEach
    void setUp() {
        this.targetDirectory = createRandomTempDirectory();
        this.resourceURL = getClassResource(this.classLoader, Nonnull.class);
    }

    @Test
    void testConstants() {
        assertSame("META-INF/MANIFEST.MF", MANIFEST_RESOURCE_PATH);
    }

    @Test
    void testAssertJarURLProtocol() {
        assertThrows(IllegalArgumentException.class, () -> assertJarURLProtocol(ofURL("http://localhost")));
        assertJarURLProtocol(ofURL("file://localhost"));
    }

    @Test
    void testResolveRelativePath() {
        String relativePath = resolveRelativePath(this.resourceURL);
        String expectedPath = "javax/annotation/Nonnull.class";
        assertEquals(expectedPath, relativePath);
    }

    @Test
    void testResolveJarAbsolutePath() {
        String jarAbsolutePath = resolveJarAbsolutePath(this.resourceURL);
        assertNotNull(jarAbsolutePath);
    }

    @Test
    void testFilter() {
        JarFile jarFile = toJarFile(this.resourceURL);
        List<JarEntry> jarEntries = filter(jarFile, null);
        assertFalse(jarEntries.isEmpty());
    }

    @Test
    void testFilterOnNullJarFile() {
        assertSame(emptyList(), filter(null, null));
    }

    @Test
    void testToJarFile() {
        JarFile jarFile = toJarFile(this.resourceURL);
        assertNotNull(jarFile);
    }

    @Test
    void testToJarFileOnNotFound() throws IOException {
        URL url = new URL("jar:file:/path/to/file.jar!/entry");
        JarFile jarFile = toJarFile(url);
        assertNull(jarFile);
    }

    @Test
    void testToJarFileOnInvalidProtocol() {
        assertThrows(IllegalArgumentException.class, () -> toJarFile(new URL("http://github.com")));
    }

    @Test
    void testToJarFileOnNPE() {
        assertThrows(NullPointerException.class, () -> toJarFile(null));
    }

    @Test
    void testFindJarEntry() {
        URL resourceURL = getClassResource(this.classLoader, Nonnull.class);
        JarEntry jarEntry = findJarEntry(resourceURL);
        assertNotNull(jarEntry);
    }

    @Test
    void testExtract() {
        String jarAbsolutePath = resolveJarAbsolutePath(this.resourceURL);
        assertDoesNotThrow(() -> extract(new File(jarAbsolutePath), this.targetDirectory));
    }

    @Test
    void testExtractOnNull() {
        assertThrows(IllegalArgumentException.class, () -> extract((URL) null, this.targetDirectory, null));
        assertThrows(IllegalArgumentException.class, () -> extract(this.resourceURL, null, null));
        assertDoesNotThrow(() -> extract(this.resourceURL, this.targetDirectory, null));
    }

    @Test
    void testExtractOnJarFileNotFound() {
        URL resourceURL = ofURL("jar:file:/path/to/file.jar!/entry");
        assertDoesNotThrow(() -> extract(resourceURL, this.targetDirectory, null));
    }

    @Test
    void testExtractOnJarEntryNotFound() {
        String resource = this.resourceURL.toString();
        URL resourceURL = ofURL(resource.replace("Nonnull.class", "NotFound.class"));
        assertDoesNotThrow(() -> extract(resourceURL, this.targetDirectory, null));
    }

    @Test
    void testExtractWithURL() {
        assertDoesNotThrow(() -> extract(this.resourceURL, this.targetDirectory, (JarEntryFilter) filteredObject -> !filteredObject.isDirectory()));

        URL resourceURL = getResource(this.classLoader, PACKAGE, "javax.annotation");
        assertDoesNotThrow(() -> extract(resourceURL, this.targetDirectory, (JarEntryFilter) filteredObject -> !filteredObject.isDirectory()));
    }

    @Test
    void testDoExtractOnNullJarFile() {
        assertDoesNotThrow(() -> doExtract(null, null, this.targetDirectory));
    }

    @Test
    void testDoExtractWithoutJarEntry() {
        JarFile jarFile = toJarFile(this.resourceURL);
        assertDoesNotThrow(() -> doExtract(jarFile, null, this.targetDirectory));
    }

    @Test
    void testDoExtractOnMissingMatch() {
        URL resourceURL = getClassResource(this.classLoader, Test.class);
        JarFile jarFile = toJarFile(resourceURL);
        List<JarEntry> jarEntries = filter(jarFile, null);
        assertDoesNotThrow(() -> doExtract(toJarFile(this.resourceURL), jarEntries, this.targetDirectory));
    }

    @Test
    void testAssertTargetFileWithinDirectory() throws IOException {
        String targetCanonicalPath = this.targetDirectory.getCanonicalPath() + separator;
        File targetFile = new File(this.targetDirectory, "nested/entry.txt");
        assertDoesNotThrow(() -> assertTargetFileWithinDirectory(targetFile, targetCanonicalPath, "nested/entry.txt"));

        String maliciousEntryName = "../outside.txt";
        File outsideFile = new File(this.targetDirectory, maliciousEntryName);
        IOException exception = assertThrows(IOException.class,
                () -> assertTargetFileWithinDirectory(outsideFile, targetCanonicalPath, maliciousEntryName));
        assertTrue(exception.getMessage().contains(maliciousEntryName));
    }

    @Test
    void testIsDirectoryEntry() throws IOException {
        File tempFile = createRandomTempFile();
        resourceURL = tempFile.toURI().toURL();
        assertFalse(isDirectoryEntry(resourceURL));

        URL resourceURL = getResource(this.classLoader, PACKAGE, "javax.annotation");
        assertTrue(isDirectoryEntry(resourceURL));

        String path = substringBeforeLast(resourceURL.toString(), "javax/annotation");
        resourceURL = ofURL(path);
        assertTrue(isDirectoryEntry(resourceURL));

        resourceURL = getClassResource(this.classLoader, Nonnull.class);
        assertFalse(isDirectoryEntry(resourceURL));

        resourceURL = ofURL("jar:file:/path/to/file.jar!/com/acme/");
        assertFalse(isDirectoryEntry(resourceURL));
    }
}
