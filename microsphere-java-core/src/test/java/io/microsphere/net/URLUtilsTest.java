/**
 *
 */
package io.microsphere.net;

import io.microsphere.LoggingTest;
import io.microsphere.net.console.Handler;
import io.microsphere.util.StringUtils;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.annotation.Nonnull;
import java.io.File;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.MalformedURLException;
import java.net.URL;
import java.net.URLConnection;
import java.net.URLStreamHandlerFactory;
import java.util.List;
import java.util.Map;

import static io.microsphere.AbstractTestCase.TEST_CLASS_LOADER;
import static io.microsphere.AbstractTestCase.TEST_NULL_STRING;
import static io.microsphere.collection.Lists.ofList;
import static io.microsphere.collection.MapUtils.newHashMap;
import static io.microsphere.collection.MapUtils.newLinkedHashMap;
import static io.microsphere.collection.MapUtils.ofMap;
import static io.microsphere.constants.FileConstants.CLASS_EXTENSION;
import static io.microsphere.constants.PathConstants.SLASH;
import static io.microsphere.constants.PathConstants.SLASH_CHAR;
import static io.microsphere.constants.ProtocolConstants.EAR_PROTOCOL;
import static io.microsphere.constants.ProtocolConstants.FILE_PROTOCOL;
import static io.microsphere.constants.ProtocolConstants.FTP_PROTOCOL;
import static io.microsphere.constants.ProtocolConstants.HTTP_PROTOCOL;
import static io.microsphere.constants.ProtocolConstants.JAR_PROTOCOL;
import static io.microsphere.constants.ProtocolConstants.WAR_PROTOCOL;
import static io.microsphere.constants.ProtocolConstants.ZIP_PROTOCOL;
import static io.microsphere.constants.SymbolConstants.AND_CHAR;
import static io.microsphere.constants.SymbolConstants.COLON;
import static io.microsphere.constants.SymbolConstants.COLON_CHAR;
import static io.microsphere.constants.SymbolConstants.SPACE;
import static io.microsphere.net.URLUtils.FILE_URL_PREFIX;
import static io.microsphere.net.URLUtils.attachURLStreamHandlerFactory;
import static io.microsphere.net.URLUtils.buildMatrixString;
import static io.microsphere.net.URLUtils.buildPath;
import static io.microsphere.net.URLUtils.buildString;
import static io.microsphere.net.URLUtils.buildURI;
import static io.microsphere.net.URLUtils.clearURLStreamHandlerFactory;
import static io.microsphere.net.URLUtils.close;
import static io.microsphere.net.URLUtils.decode;
import static io.microsphere.net.URLUtils.encode;
import static io.microsphere.net.URLUtils.findMutableURLStreamHandlerFactory;
import static io.microsphere.net.URLUtils.getMutableURLStreamHandlerFactory;
import static io.microsphere.net.URLUtils.getSubProtocol;
import static io.microsphere.net.URLUtils.getURLStreamHandlerFactory;
import static io.microsphere.net.URLUtils.isArchiveProtocol;
import static io.microsphere.net.URLUtils.isArchiveURL;
import static io.microsphere.net.URLUtils.isDirectoryURL;
import static io.microsphere.net.URLUtils.isJarURL;
import static io.microsphere.net.URLUtils.isResourcePathOnClassPath;
import static io.microsphere.net.URLUtils.normalizePath;
import static io.microsphere.net.URLUtils.ofURL;
import static io.microsphere.net.URLUtils.registerURLStreamHandler;
import static io.microsphere.net.URLUtils.resolveArchiveEntryPath;
import static io.microsphere.net.URLUtils.resolveArchiveDirectory;
import static io.microsphere.net.URLUtils.resolveArchiveFile;
import static io.microsphere.net.URLUtils.resolveBasePath;
import static io.microsphere.net.URLUtils.resolveMatrixParameters;
import static io.microsphere.net.URLUtils.resolveParameters;
import static io.microsphere.net.URLUtils.resolvePath;
import static io.microsphere.net.URLUtils.resolvePathFromFile;
import static io.microsphere.net.URLUtils.resolvePathFromJar;
import static io.microsphere.net.URLUtils.resolveProtocol;
import static io.microsphere.net.URLUtils.resolveQueryParameters;
import static io.microsphere.net.URLUtils.resolveSubProtocols;
import static io.microsphere.net.URLUtils.toExternalForm;
import static io.microsphere.net.URLUtils.truncateMatrixString;
import static io.microsphere.net.console.HandlerTest.TEST_CONSOLE_URL;
import static io.microsphere.util.ClassLoaderUtils.ResourceType.PACKAGE;
import static io.microsphere.util.ClassLoaderUtils.getClassLoader;
import static io.microsphere.util.ClassLoaderUtils.getClassResource;
import static io.microsphere.util.ClassLoaderUtils.getResource;
import static io.microsphere.util.StringUtils.EMPTY_STRING;
import static io.microsphere.util.StringUtils.EMPTY_STRING_ARRAY;
import static io.microsphere.util.StringUtils.substringBeforeLast;
import static io.microsphere.util.SystemUtils.USER_DIR;
import static io.microsphere.util.jar.JarUtils.isDirectoryEntry;
import static java.nio.file.Paths.get;
import static java.util.Collections.emptyMap;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link URLUtils} Test
 *
 * @author <a href="mailto:mercyblitz@gmail.com">Mercy<a/>
 * @see URLUtilsTest
 * @since 1.0.0
 */
class URLUtilsTest extends LoggingTest {

    private static final String TEST_PATH = "/abc/def";

    private static final String UTF8_ENCODED_TEST_PATH = "%2Fabc%2Fdef";

    private static final String userDirURLString = FILE_URL_PREFIX + USER_DIR;

    private static final String TEST_HTTP_BASE = "http://localhost/";

    private static final String TEST_HTTP_WITH_PATH = TEST_HTTP_BASE + TEST_PATH;

    private static final String TEST_HTTP_WITH_PATH_HASH = TEST_HTTP_WITH_PATH + "#hash";

    private static final String TEST_QUERY_STRING = "?q=java&oq=java&sourceid=chrome&es_sm=122&ie=UTF-8";

    private static final String TEST_MATRIX_STRING = ";q=java;oq=java;sourceid=chrome;es_sm=122;ie=UTF-8";

    private static final String TEST_HTTP_WITH_QUERY_STRING = TEST_HTTP_BASE + TEST_QUERY_STRING;

    private static final String TEST_HTTP_WITH_MATRIX_STRING = TEST_HTTP_BASE + TEST_MATRIX_STRING;

    private static final String TEST_HTTP_WITH_MATRIX_QUERY_STRING = TEST_HTTP_BASE + TEST_MATRIX_STRING + TEST_QUERY_STRING;

    private static final String TEST_HTTP_WITH_SP_MATRIX = TEST_HTTP_BASE + ";_sp=text;_sp=properties";

    private static URL userDirURL;

    private static URL classPathURL;

    private static URL classFileURL;

    private static URL classArchiveEntryURL;

    @BeforeAll
    static void beforeAll() throws Throwable {
        userDirURL = get(USER_DIR).toUri().toURL();
        classPathURL = getResource(getClassLoader(URLUtilsTest.class), SLASH);
        classFileURL = getClassResource(StringUtils.class);
        classArchiveEntryURL = getClassResource(Nonnull.class);
    }

    @AfterEach
    void tearDown() {
        clearURLStreamHandlerFactory();
    }

    @Test
    void testOfURL() throws MalformedURLException {
        assertEquals(new URL(userDirURLString), ofURL(userDirURLString));
    }

    @Test
    void testOfURLOnFailed() {
        assertThrows(IllegalArgumentException.class, () -> ofURL("unknown://localhost/"));
    }

    @Test
    void testResolveArchiveEntryPath() {
        URL resourceURL = getClassResource(TEST_CLASS_LOADER, Nonnull.class);
        String expectedPath = "javax/annotation/Nonnull.class";
        String relativePath = resolveArchiveEntryPath(resourceURL);
        assertEquals(expectedPath, relativePath);
    }

    @Test
    void testResolveArchiveEntryPathOnFile() {
        assertNull(resolveArchiveEntryPath(userDirURL));
    }

    @Test
    void testResolveBasePathOnFile() {
        assertEquals(new File(USER_DIR), new File(resolveBasePath(userDirURL)));
    }

    @Test
    void testResolveBasePathOnArchiveEntry() {
        String basePath = resolveBasePath(classArchiveEntryURL);
        assertNotNull(basePath);
        assertTrue(new File(basePath).exists());
    }

    @Test
    void testResolveArchiveFile() {
        File archiveFile = resolveArchiveFile(classArchiveEntryURL);
        assertTrue(archiveFile.exists());
    }

    @Test
    void testResolveArchiveFileOnClassFile() {
        File archiveFile = resolveArchiveFile(classFileURL);
        assertTrue(archiveFile.exists());
    }

    @Test
    void testResolveArchiveFileOnNotFoundJar() {
        URL url = ofURL("jar:file:/not-found.jar!/com/acme");
        assertNull(resolveArchiveFile(url));
    }

    /**
     * Regression test for issue #318 : the class path prefix must be matched on the
     * canonical paths with a path-separator boundary, so that "/opt/app" will NOT
     * match "/opt/application" (which substring matching would wrongly accept).
     */
    @Test
    void testIsResourcePathOnClassPath() {
        // The resource is the class path entry itself
        assertTrue(isResourcePathOnClassPath("/opt/app", "/opt/app"));

        // The resource is located under the class path
        assertTrue(isResourcePathOnClassPath("/opt/app/classes/Foo.class", "/opt/app"));

        // '.' and '..' segments are resolved by the canonical paths
        assertTrue(isResourcePathOnClassPath("/opt/app/./classes/Foo.class", "/opt/app"));
        assertTrue(isResourcePathOnClassPath("/opt/app/classes/../classes/Foo.class", "/opt/app"));

        // A trailing separator on the class path does not break the boundary check
        assertTrue(isResourcePathOnClassPath("/opt/app/classes/Foo.class", "/opt/app/"));

        // False prefix match : "/opt/app" must NOT match "/opt/application"
        assertFalse(isResourcePathOnClassPath("/opt/application/Foo.class", "/opt/app"));
        assertFalse(isResourcePathOnClassPath("/opt/app2/classes/Foo.class", "/opt/app"));

        // The class path is not a prefix of the resource path at all
        assertFalse(isResourcePathOnClassPath("/classes/Foo.class", "/opt/app"));
        assertFalse(isResourcePathOnClassPath("/opt/app/Foo.class", "/application"));

        // Blank inputs
        assertFalse(isResourcePathOnClassPath(null, "/opt/app"));
        assertFalse(isResourcePathOnClassPath("/opt/app/Foo.class", null));
        assertFalse(isResourcePathOnClassPath(StringUtils.EMPTY_STRING, StringUtils.EMPTY_STRING));
        assertFalse(isResourcePathOnClassPath(" ", " "));
    }

    @Test
    void testIsResourcePathOnClassPathWithRealPaths(@TempDir File tempDir) throws IOException {
        File appDir = new File(tempDir, "app");
        File applicationDir = new File(tempDir, "application");
        assertTrue(appDir.mkdir());
        assertTrue(applicationDir.mkdir());
        File resourceFile = new File(appDir, "Foo.class");

        assertTrue(isResourcePathOnClassPath(resourceFile.getPath(), appDir.getPath()));
        // A sibling directory whose name merely starts with the class path's last segment
        assertFalse(isResourcePathOnClassPath(new File(applicationDir, "Foo.class").getPath(), appDir.getPath()));
    }

    @Test
    void testResolveArchiveDirectory() {
        // The class file is under a class path directory (target/classes or a JAR)
        File archiveDirectory = resolveArchiveDirectory(classFileURL);
        assertNotNull(archiveDirectory);
        assertTrue(archiveDirectory.exists());
    }

    @Test
    void testResolveArchiveDirectoryOnNonClassPathResource(@TempDir File tempDir) throws IOException {
        // A resource outside any class path entry resolves to null (no false prefix matches)
        File resourceFile = new File(tempDir, "Foo.class");
        URL resourceURL = resourceFile.toURI().toURL();
        assertNull(resolveArchiveDirectory(resourceURL));
    }

    @Test
    void testResolveQueryParameters() {
        String url = TEST_HTTP_WITH_QUERY_STRING;
        Map<String, List<String>> parametersMap = resolveQueryParameters(url);
        Map<String, List<String>> expectedParametersMap = newLinkedHashMap();
        expectedParametersMap.put("q", ofList("java"));
        expectedParametersMap.put("oq", ofList("java"));
        expectedParametersMap.put("sourceid", ofList("chrome"));
        expectedParametersMap.put("es_sm", ofList("122"));
        expectedParametersMap.put("ie", ofList("UTF-8"));

        assertEquals(expectedParametersMap, parametersMap);

        url = TEST_HTTP_BASE;
        parametersMap = resolveQueryParameters(url);
        expectedParametersMap = emptyMap();
        assertEquals(expectedParametersMap, parametersMap);

        url = TEST_HTTP_BASE;
        parametersMap = resolveQueryParameters(url);
        expectedParametersMap = emptyMap();
        assertEquals(expectedParametersMap, parametersMap);
    }

    @Test
    void testResolveMatrixParameters() {
        String url = TEST_HTTP_WITH_MATRIX_STRING;
        Map<String, List<String>> parametersMap = resolveMatrixParameters(url);
        Map<String, List<String>> expectedParametersMap = newLinkedHashMap();
        expectedParametersMap.put("q", ofList("java"));
        expectedParametersMap.put("oq", ofList("java"));
        expectedParametersMap.put("sourceid", ofList("chrome"));
        expectedParametersMap.put("es_sm", ofList("122"));
        expectedParametersMap.put("ie", ofList("UTF-8"));

        assertEquals(expectedParametersMap, parametersMap);

        url = TEST_HTTP_WITH_MATRIX_QUERY_STRING;
        parametersMap = resolveMatrixParameters(url);
        assertEquals(expectedParametersMap, parametersMap);

        url = TEST_HTTP_WITH_QUERY_STRING;
        parametersMap = resolveMatrixParameters(url);
        expectedParametersMap = emptyMap();
        assertEquals(expectedParametersMap, parametersMap);

        url = TEST_HTTP_BASE;
        parametersMap = resolveMatrixParameters(url);
        expectedParametersMap = emptyMap();
        assertEquals(expectedParametersMap, parametersMap);
    }

    @Test
    void testNormalizePath() {
        String path = null;
        String expectedPath = null;
        String resolvedPath = null;

        resolvedPath = normalizePath(path);
        assertEquals(expectedPath, resolvedPath);

        path = "";
        expectedPath = "";
        resolvedPath = normalizePath(path);
        assertEquals(expectedPath, resolvedPath);

        path = "/abc/";
        expectedPath = "/abc/";
        resolvedPath = normalizePath(path);
        assertEquals(expectedPath, resolvedPath);

        path = "//abc///";
        expectedPath = "/abc/";
        resolvedPath = normalizePath(path);
        assertEquals(expectedPath, resolvedPath);

        path = "//\\abc///";
        expectedPath = "/abc/";
        resolvedPath = normalizePath(path);
        assertEquals(expectedPath, resolvedPath);
    }

    @Test
    void testEncode() {
        assertEquals(UTF8_ENCODED_TEST_PATH, encode(TEST_PATH));
    }

    @Test
    void testEncodeWithEncoding() {
        assertEquals(UTF8_ENCODED_TEST_PATH, encode(TEST_PATH, "UTF-8"));
    }

    @Test
    void testEncodeOnNull() {
        assertThrows(IllegalArgumentException.class, () -> encode(TEST_NULL_STRING, "UTF-8"));
    }

    @Test
    void testEncodeOnInvalidEncoding() {
        assertThrows(IllegalArgumentException.class, () -> encode(TEST_PATH, "unknown-encoding"));
    }

    @Test
    void testDecode() {
        assertEquals(TEST_PATH, decode(UTF8_ENCODED_TEST_PATH));
    }

    @Test
    void testDecodeWithEncoding() {
        assertEquals(TEST_PATH, decode(UTF8_ENCODED_TEST_PATH, "UTF-8"));
    }

    @Test
    void testDecodeOnInvalidEncoding() {
        assertThrows(IllegalArgumentException.class, () -> decode(UTF8_ENCODED_TEST_PATH, "unknown-encoding"));
    }

    @Test
    void testIsDirectoryURL() {
        assertFalse(isDirectoryURL(null));

        assertFalse(isDirectoryURL(classFileURL));

        URL resourceURL = getClassResource(TEST_CLASS_LOADER, StringUtils.class);
        assertFalse(isDirectoryURL(resourceURL));

        resourceURL = getResource(TEST_CLASS_LOADER, PACKAGE, "javax.annotation");
        assertTrue(isDirectoryEntry(resourceURL));

        String externalForm = null;
        externalForm = substringBeforeLast(resourceURL.toExternalForm(), StringUtils.class.getSimpleName() + CLASS_EXTENSION);
        resourceURL = ofURL(externalForm);
        assertTrue(isDirectoryURL(resourceURL));

        resourceURL = getClassResource(TEST_CLASS_LOADER, String.class);
        assertFalse(isDirectoryURL(resourceURL));

        resourceURL = getClassResource(TEST_CLASS_LOADER, getClass());
        assertFalse(isDirectoryURL(resourceURL));

        externalForm = substringBeforeLast(resourceURL.toExternalForm(), getClass().getSimpleName() + CLASS_EXTENSION);
        resourceURL = ofURL(externalForm);
        assertTrue(isDirectoryURL(resourceURL));
    }

    @Test
    void testIsJarURLOnDirectory() {
        assertFalse(isJarURL(userDirURL));
    }

    @Test
    void testIsJarURLOnClassFile() {
        assertFalse(isJarURL(classFileURL));
    }

    @Test
    void testIsJarURLOnArchiveEntry() {
        assertTrue(isJarURL(classArchiveEntryURL));
    }

    @Test
    void testIsJarURLOnArchiveFile() {
        File archiveFile = resolveArchiveFile(classArchiveEntryURL);
        assertTrue(isJarURL(ofURL(FILE_URL_PREFIX + archiveFile.getAbsolutePath())));
    }

    @Test
    void testIsJarURLOnHttp() {
        URL url = ofURL("http://localhost");
        assertFalse(isJarURL(url));
    }

    @Test
    void testIsJarURLOnNPE() {
        assertThrows(NullPointerException.class, () -> isJarURL(null));
    }

    @Test
    void testIsArchiveURLOnJar() {
        assertTrue(isArchiveURL(classArchiveEntryURL));
    }
//
//    @Test
//    void testIsArchiveURLOnWar() {
//        testIsArchiveURL(WAR_PROTOCOL);
//    }
//
//    @Test
//    void testIsArchiveURLOnEar() {
//        testIsArchiveURL(EAR_PROTOCOL);
//    }

    @Test
    void testIsArchiveURLOnFile() {
        testIsArchiveURL(FILE_PROTOCOL);
    }

    @Test
    void testIsArchiveURLOnNotJar() {
        assertFalse(isArchiveURL(classFileURL));
    }

    @Test
    void testIsArchiveProtocol() {
        assertTrue(isArchiveProtocol(JAR_PROTOCOL));
        assertTrue(isArchiveProtocol(ZIP_PROTOCOL));
        assertTrue(isArchiveProtocol(WAR_PROTOCOL));
        assertTrue(isArchiveProtocol(EAR_PROTOCOL));
        assertFalse(isArchiveProtocol(FTP_PROTOCOL));
        assertFalse(isArchiveProtocol(FILE_PROTOCOL));
    }

    @Test
    void testBuildURI() {
        String path = buildURI("a", "b", "c");
        assertEquals("/a/b/c", path);

        path = buildURI("a/", "b\\\\", "//c");
        assertEquals("/a/b/c", path);
    }

    @Test
    void testBuildURIOnEmpty() {
        String path = buildURI();
        assertEquals(SLASH, path);

        path = buildURI(null);
        assertEquals(SLASH, path);
    }

    @Test
    void testBuildMatrixString() {
        String matrixString = buildMatrixString("n", "1");
        assertEquals(";n=1", matrixString);

        matrixString = buildMatrixString("n", "1", "2");
        assertEquals(";n=1;n=2", matrixString);

        matrixString = buildMatrixString("n", "1", "2", "3");
        assertEquals(";n=1;n=2;n=3", matrixString);
    }

    @Test
    void testBuildMatrixStringOnEmptyMap() {
        assertNull(buildMatrixString(null));
        assertNull(buildMatrixString(emptyMap()));
        assertNull(buildMatrixString(newHashMap()));
    }

    @Test
    void testToExternalFormOnDirectory() {
        testToExternalForm(userDirURL);
    }

    @Test
    void testToExternalFormOnClassFile() {
        testToExternalForm(classFileURL);
    }

    @Test
    void testToExternalFormOnClassArchiveEntry() {
        testToExternalForm(classArchiveEntryURL);
    }

    @Test
    void testToExternalFormWithMatrixString() {
        testToExternalForm(TEST_HTTP_WITH_MATRIX_STRING);
    }

    @Test
    void testToExternalFormWithQueryString() {
        testToExternalForm(TEST_HTTP_WITH_QUERY_STRING);
    }

    @Test
    void testToExternalFormWithPath() {
        testToExternalForm(TEST_HTTP_WITH_PATH);
    }

    @Test
    void testToExternalFormWithRef() {
        testToExternalForm(TEST_HTTP_WITH_PATH_HASH);
    }

    private void testToExternalForm(String urlString) {
        testToExternalForm(ofURL(urlString));
    }

    private void testToExternalForm(URL url) {
        assertEquals(url.toExternalForm(), toExternalForm(url));
    }

    @Test
    void testGetSubProtocol() {
        assertEquals("text", getSubProtocol(TEST_HTTP_WITH_SP_MATRIX));
    }

    @Test
    void testGetSubProtocolWithSubProtocol() {
        assertNull(getSubProtocol(TEST_HTTP_BASE));
    }

    @Test
    void testResolveSubProtocolsFromMatrixString() {
        URL url = ofURL(TEST_HTTP_WITH_SP_MATRIX);
        List<String> subProtocols = resolveSubProtocols(url);
        assertEquals(2, subProtocols.size());
        assertEquals("text", subProtocols.get(0));
        assertEquals("properties", subProtocols.get(1));
    }

    @Test
    void testResolveSubProtocolsFromProtocol() {
        new Handler();
        URL url = ofURL("console:text:properties://localhost");
        List<String> subProtocols = resolveSubProtocols(url);
        assertEquals(2, subProtocols.size());
        assertEquals("text", subProtocols.get(0));
        assertEquals("properties", subProtocols.get(1));
    }

    @Test
    void testResolveProtocol() {
        assertNull(resolveProtocol(null));
        assertNull(resolveProtocol(""));
        assertNull(resolveProtocol(SPACE));
        assertNull(resolveProtocol(COLON));
        assertNull(resolveProtocol(" :"));
        assertNull(resolveProtocol(" a:"));
        assertNull(resolveProtocol("a :"));
        assertEquals(FTP_PROTOCOL, resolveProtocol("ftp://..."));
        assertEquals(HTTP_PROTOCOL, resolveProtocol("http://..."));
    }

    @Test
    void testResolvePath() {
        assertResolvePath(userDirURL);
        assertResolvePath(classPathURL);
        assertResolvePath(classFileURL);
    }

    @Test
    void testResolvePathWithMatrixString() {
        assertEquals(new File(USER_DIR), new File(resolvePath(userDirURL)));
    }

    @Test
    void testAttachURLStreamHandlerFactory() {
        URLStreamHandlerFactory factory = new StandardURLStreamHandlerFactory();
        attachURLStreamHandlerFactory(factory);
        assertSame(factory, getURLStreamHandlerFactory());

        attachURLStreamHandlerFactory(factory);
        CompositeURLStreamHandlerFactory compositeFactory = (CompositeURLStreamHandlerFactory) getURLStreamHandlerFactory();
        assertNotSame(factory, compositeFactory);
        assertEquals(1, compositeFactory.getFactories().size());
        assertSame(factory, compositeFactory.getFactories().get(0));
        assertEquals(CompositeURLStreamHandlerFactory.class, compositeFactory.getClass());
    }

    @Test
    void testAttachURLStreamHandlerFactoryOnNull() {
        attachURLStreamHandlerFactory(null);
        assertNull(getURLStreamHandlerFactory());
    }

    @Test
    void testGetURLStreamHandlerFactory() {
        assertNull(getURLStreamHandlerFactory());
    }

    @Test
    void testRegisterURLStreamHandler() throws IOException {
        Handler handler = new Handler();
        registerURLStreamHandler(handler);
        URL url = ofURL(TEST_CONSOLE_URL);
        assertSame(System.in, url.openStream());
    }

    @Test
    void testClose() throws IOException {
        URL url = ofURL("http://localhost");
        URLConnection urlConnection = url.openConnection();
        assertTrue(urlConnection instanceof HttpURLConnection);
        assertDoesNotThrow(() -> close(urlConnection));
    }

    @Test
    void testCloseOnNonHttp() throws IOException {
        URL url = ofURL("ftp://localhost");
        URLConnection urlConnection = url.openConnection();
        assertFalse(urlConnection instanceof HttpURLConnection);
        assertDoesNotThrow(() -> close(urlConnection));
    }

    @Test
    void testCloseOnNull() {
        assertDoesNotThrow(() -> close(null));
    }

    @Test
    void testGetMutableURLStreamHandlerFactory() {
        MutableURLStreamHandlerFactory factory = getMutableURLStreamHandlerFactory();
        assertNull(factory);
    }

    @Test
    void testGetMutableURLStreamHandlerFactoryFromAttached() {
        MutableURLStreamHandlerFactory factory = new MutableURLStreamHandlerFactory();
        attachURLStreamHandlerFactory(factory);
        assertSame(factory, getMutableURLStreamHandlerFactory());
    }

    @Test
    void testGetMutableURLStreamHandlerFactoryOnCreateIfAbsent() {
        MutableURLStreamHandlerFactory factory = getMutableURLStreamHandlerFactory(true);
        assertNotNull(factory);
    }

    @Test
    void testFindMutableURLStreamHandlerFactory() {
        CompositeURLStreamHandlerFactory compositeFactory = new CompositeURLStreamHandlerFactory();
        assertNull(findMutableURLStreamHandlerFactory(compositeFactory));

        compositeFactory.addURLStreamHandlerFactory(new StandardURLStreamHandlerFactory());
        assertNull(findMutableURLStreamHandlerFactory(compositeFactory));
    }

    @Test
    void testClearURLStreamHandlerFactory() {
        testGetMutableURLStreamHandlerFactoryFromAttached();
        clearURLStreamHandlerFactory();
        testGetMutableURLStreamHandlerFactory();
    }

    @Test
    void testResolveParameters() {
        assertEquals(ofMap("a", ofList("1"), "b", ofList("2")), resolveParameters("a=1&b=2", AND_CHAR));
        assertEquals(ofMap("a", ofList(""), "b", ofList("2")), resolveParameters("a&b=2", AND_CHAR));
    }

    @Test
    void testResolveParametersOnNull() {
        assertSame(emptyMap(), resolveParameters(null, AND_CHAR));
    }

    @Test
    void testResolveParametersOnEmptyString() {
        assertSame(emptyMap(), resolveParameters(EMPTY_STRING, AND_CHAR));
    }

    @Test
    void testResolvePathFromJar() {
        URL url = ofURL("http://acme.com:8080/x.jar");
        String path = resolvePathFromJar(url, true);
        assertEquals("/acme.com:8080/x.jar", path);

        url = ofURL("file:/dir/x.jar");
        path = resolvePathFromJar(url, false);
        assertEquals("/dir/x.jar", path);
    }

    @Test
    void testResolvePathFromFile() {
        URL url = ofURL("file:///D:/test");
        assertEquals("D:/test", resolvePathFromFile(url, true));

        ofURL("file://D:/test");
        assertEquals("D:/test", resolvePathFromFile(url, true));

        ofURL("file:/D:/test");
        assertEquals("D:/test", resolvePathFromFile(url, true));

        ofURL("file:test");
        assertEquals("D:/test", resolvePathFromFile(url, true));

        ofURL("file://D:/test");
        assertEquals("/D:/test", resolvePathFromFile(url, false));
    }

    @Test
    void testResolveWindowsFileURLOnClassPath() {
        URL url = ofURL("file:/D:/app/classes/Foo.class");
        String resourcePath = resolvePathFromFile(url, true);

        assertTrue(isResourcePathOnClassPath(resourcePath, "D:/app/classes"));
    }

    @Test
    void testTruncateMatrixString() {
        assertEquals(TEST_HTTP_BASE, truncateMatrixString(TEST_HTTP_WITH_SP_MATRIX));
        assertEquals(TEST_HTTP_BASE, truncateMatrixString(TEST_HTTP_BASE));
    }

    @Test
    void testBuildPath() {
        URL url = ofURL("file:///D:/test");
        String path = buildPath(url);
        assertEquals(url.getPath(), path);

        url = ofURL("file:");
        path = buildPath(url);
        assertEquals(url.getPath(), path);
    }

    @Test
    void testBuildString() {
        assertNull(buildString(null, EMPTY_STRING_ARRAY, AND_CHAR, COLON_CHAR));
        assertNull(buildString(null, null, AND_CHAR, COLON_CHAR));
    }

    private void assertResolvePath(URL url) {
        assertResolvePath(url, true);
    }

    private void assertResolvePath(URL url, boolean includeArchiveEntryPath) {
        String path = resolvePath(url, includeArchiveEntryPath);
        assertEquals(new File(path), new File(url.getPath()));
    }

    void testIsArchiveURL(String protocol) {
        File archiveFile = resolveArchiveFile(classArchiveEntryURL);
        assertTrue(isArchiveURL(ofURL(protocol + COLON_CHAR + SLASH_CHAR + archiveFile.getAbsolutePath())));
    }

}
