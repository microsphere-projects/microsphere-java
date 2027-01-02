/**
 *
 */
package io.microsphere.util;

import io.microsphere.Loggable;
import io.microsphere.LoggingTest;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import javax.annotation.Nonnull;
import java.io.IOException;
import java.lang.management.ClassLoadingMXBean;
import java.lang.reflect.Field;
import java.net.URL;
import java.net.URLClassLoader;
import java.security.SecureClassLoader;
import java.util.Comparator;
import java.util.EventListener;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import static io.microsphere.AbstractTestCase.TEST_EMPTY_COLLECTION;
import static io.microsphere.AbstractTestCase.TEST_EMPTY_LIST;
import static io.microsphere.AbstractTestCase.TEST_EMPTY_SET;
import static io.microsphere.AbstractTestCase.TEST_NULL_ITERABLE;
import static io.microsphere.AbstractTestCase.TEST_NULL_STRING_ARRAY;
import static io.microsphere.collection.Lists.ofList;
import static io.microsphere.collection.MapUtils.ofEntry;
import static io.microsphere.collection.MapUtils.toFixedMap;
import static io.microsphere.collection.SetUtils.newLinkedHashSet;
import static io.microsphere.collection.SetUtils.newTreeSet;
import static io.microsphere.constants.FileConstants.CLASS_EXTENSION;
import static io.microsphere.constants.SymbolConstants.SPACE;
import static io.microsphere.management.JmxUtils.getClassLoadingMXBean;
import static io.microsphere.reflect.FieldUtils.findAllDeclaredFields;
import static io.microsphere.reflect.Modifier.isStatic;
import static io.microsphere.util.ArrayUtils.EMPTY_URL_ARRAY;
import static io.microsphere.util.ArrayUtils.asArray;
import static io.microsphere.util.ArrayUtils.ofArray;
import static io.microsphere.util.ClassLoaderUtils.ResourceType.CLASS;
import static io.microsphere.util.ClassLoaderUtils.ResourceType.DEFAULT;
import static io.microsphere.util.ClassLoaderUtils.ResourceType.PACKAGE;
import static io.microsphere.util.ClassLoaderUtils.doLoadClass;
import static io.microsphere.util.ClassLoaderUtils.findAllClassPathURLs;
import static io.microsphere.util.ClassLoaderUtils.findLoadedClass;
import static io.microsphere.util.ClassLoaderUtils.findLoadedClasses;
import static io.microsphere.util.ClassLoaderUtils.findLoadedClassesInClassPath;
import static io.microsphere.util.ClassLoaderUtils.findLoadedClassesInClassPaths;
import static io.microsphere.util.ClassLoaderUtils.findURLClassLoader;
import static io.microsphere.util.ClassLoaderUtils.getAllLoadedClasses;
import static io.microsphere.util.ClassLoaderUtils.getAllLoadedClassesMap;
import static io.microsphere.util.ClassLoaderUtils.getCallerClassLoader;
import static io.microsphere.util.ClassLoaderUtils.getClassLoader;
import static io.microsphere.util.ClassLoaderUtils.getClassResource;
import static io.microsphere.util.ClassLoaderUtils.getDefaultClassLoader;
import static io.microsphere.util.ClassLoaderUtils.getInheritableClassLoaders;
import static io.microsphere.util.ClassLoaderUtils.getLoadedClassCount;
import static io.microsphere.util.ClassLoaderUtils.getLoadedClasses;
import static io.microsphere.util.ClassLoaderUtils.getResource;
import static io.microsphere.util.ClassLoaderUtils.getResourceAsString;
import static io.microsphere.util.ClassLoaderUtils.getResources;
import static io.microsphere.util.ClassLoaderUtils.getTotalLoadedClassCount;
import static io.microsphere.util.ClassLoaderUtils.getUnloadedClassCount;
import static io.microsphere.util.ClassLoaderUtils.invokeFindLoadedClassMethod;
import static io.microsphere.util.ClassLoaderUtils.isLoadedClass;
import static io.microsphere.util.ClassLoaderUtils.isPresent;
import static io.microsphere.util.ClassLoaderUtils.isVerbose;
import static io.microsphere.util.ClassLoaderUtils.loadClass;
import static io.microsphere.util.ClassLoaderUtils.logOnFindLoadedClassInvocationFailed;
import static io.microsphere.util.ClassLoaderUtils.newURLClassLoader;
import static io.microsphere.util.ClassLoaderUtils.nullSafeClassLoader;
import static io.microsphere.util.ClassLoaderUtils.removeClassPathURL;
import static io.microsphere.util.ClassLoaderUtils.resolveClass;
import static io.microsphere.util.ClassLoaderUtils.resolveURLClassLoader;
import static io.microsphere.util.ClassLoaderUtils.setVerbose;
import static io.microsphere.util.ClassPathUtils.getClassPaths;
import static io.microsphere.util.VersionUtils.JAVA_VERSION_12;
import static io.microsphere.util.VersionUtils.testCurrentJavaVersion;
import static java.lang.ClassLoader.getSystemClassLoader;
import static java.lang.Thread.currentThread;
import static java.net.URLClassLoader.newInstance;
import static java.util.Collections.emptyList;
import static java.util.Collections.emptySet;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link ClassLoaderUtils} {@link Test}
 *
 * @author <a href="mailto:mercyblitz@gmail.com">Mercy</a>
 * @see ClassLoaderUtils
 * @since 1.0.0
 */
class ClassLoaderUtilsTest extends LoggingTest implements Loggable {

    private static final boolean LESS_THAN_JAVA_12 = testCurrentJavaVersion("<", JAVA_VERSION_12);

    private static final boolean VERBOSE = isVerbose();

    private static final Class<?> currentClass = ClassLoaderUtilsTest.class;

    private static final List<Class<?>> testClasses = ofList(currentClass, Nonnull.class, CharSequence.class, EventListener.class);

    private static final Map<Class<?>, String> testClassNamesMap = toFixedMap(testClasses, type -> ofEntry(type, type.getName()));

    private static final String[] testResources = ofArray(
            currentClass.getName() + CLASS_EXTENSION,
            "javax.annotation.Nonnull.class",
            "/java/lang/CharSequence.class",
            "///META-INF//services/io.microsphere.event.EventListener"
    );

    private final ClassLoader classLoader = getClassLoader(getClass());

    @AfterAll
    static void afterAll() {
        setVerbose(VERBOSE);
    }

    @AfterEach
    void reset() {
        setVerbose(false);
    }

    @Test
    void testFields() throws Exception {
        Set<Field> allFields = findAllDeclaredFields(ClassLoader.class);
        assertNotNull(allFields);

        Set<ClassLoader> classLoaders = getInheritableClassLoaders(classLoader);
        assertNotNull(classLoaders);

        for (ClassLoader classLoader : classLoaders) {
            log("ClassLoader : {}", classLoader);
            for (Field field : allFields) {
                if (!isStatic(field.getModifiers())) {
                    field.setAccessible(true);
                    log("Field name : {} , value : {}", field.getName(), field.get(classLoader));
                }
            }
        }

    }

    @Test
    void testGetLoadedClassCount() {
        long count = getLoadedClassCount();
        assertTrue(count > 0);
    }

    @Test
    void testGetUnloadedClassCount() {
        long count = getUnloadedClassCount();
        assertTrue(count > -1);
    }

    @Test
    void testGetTotalLoadedClassCount() {
        long count = getTotalLoadedClassCount();
        assertTrue(count > 0);
    }

    @Test
    void testIsVerbose() {
        boolean verbose = isVerbose();
        assertFalse(verbose);
    }

    @Test
    void testSetVerbose() {
        boolean verbose = isVerbose();
        setVerbose(true);
        assertTrue(isVerbose());
        setVerbose(false);
        assertFalse(isVerbose());
        setVerbose(verbose);
    }

    @Test
    void testClassLoadingMXBean() {
        ClassLoadingMXBean classLoadingMXBean = getClassLoadingMXBean();
        assertEquals(classLoadingMXBean.getTotalLoadedClassCount(), getTotalLoadedClassCount());
        assertEquals(classLoadingMXBean.getLoadedClassCount(), getLoadedClassCount());
        assertEquals(classLoadingMXBean.getUnloadedClassCount(), getUnloadedClassCount());
        assertEquals(classLoadingMXBean.isVerbose(), isVerbose());

        setVerbose(true);
        assertTrue(isVerbose());
    }

    @Test
    void testNullSafeClassLoader() {
        ClassLoader classLoader = nullSafeClassLoader(null);
        assertSame(getDefaultClassLoader(), classLoader);

        classLoader = nullSafeClassLoader(this.classLoader);
        assertSame(this.classLoader, classLoader);
    }

    @Test
    void testGetDefaultClassLoader() {
        Thread currentThread = currentThread();
        ClassLoader classLoader = currentThread.getContextClassLoader();
        try {
            assertEquals(classLoader, getDefaultClassLoader());
            currentThread.setContextClassLoader(null);
            assertEquals(ClassLoaderUtils.class.getClassLoader(), getDefaultClassLoader());
            currentThread.setContextClassLoader(getSystemClassLoader().getParent());
        } finally {
            // recovery
            currentThread.setContextClassLoader(classLoader);
        }
    }

    @Test
    void testGetDefaultClassLoaderWithNull() {
        assertSame(getSystemClassLoader(), getDefaultClassLoader(null));
    }

    @Test
    void testGetClassLoader() {
        ClassLoader classLoader = currentClass.getClassLoader();
        // ClassLoaderUtilsTest -> classLoader
        assertSame(classLoader, getClassLoader(currentClass));
        // String.class -> Bootstrap ClassLoader(null)
        assertSame(classLoader, getClassLoader(String.class));
    }

    @Test
    void testGetClassLoaderOnNull() {
        ClassLoader classLoader = currentClass.getClassLoader();
        assertSame(classLoader, getClassLoader(null));
    }

    @Test
    void testGetCallerClassLoader() {
        assertSame(currentClass.getClassLoader(), getCallerClassLoader());
    }

    @Test
    void testGetCallerClassLoaderOnFrameOutOfBound() {
        assertNull(getCallerClassLoader(9999));
    }

    @Test
    void testFindLoadedClasses() {
        Set<Class<?>> classes = findLoadedClasses(classLoader, currentClass.getName());
        assertEquals(1, classes.size());
        assertTrue(classes.contains(currentClass));

        classes = findLoadedClasses(classLoader, ofList(currentClass.getName(), currentClass.getName(), currentClass.getName()));
        assertEquals(1, classes.size());
        assertTrue(classes.contains(currentClass));
    }

    @Test
    void testFindLoadedClassesOnNullClassLoader() {
        Set<Class<?>> classes = findLoadedClasses(null, currentClass.getName());
        assertEquals(1, classes.size());
        assertTrue(classes.contains(currentClass));
    }

    @Test
    void testFindLoadedClassesOnNullClassNames() {
        Set<Class<?>> classes = findLoadedClasses(classLoader, TEST_NULL_STRING_ARRAY);
        assertSame(emptySet(), classes);

        classes = findLoadedClasses(classLoader, TEST_NULL_ITERABLE);
        assertSame(emptySet(), classes);
    }

    @Test
    void testFindLoadedClassesOnEmptyClassNames() {
        Set<Class<?>> classes = findLoadedClasses(classLoader, TEST_EMPTY_LIST);
        assertSame(emptySet(), classes);

        classes = findLoadedClasses(classLoader, TEST_EMPTY_SET);
        assertSame(emptySet(), classes);

        classes = findLoadedClasses(classLoader, TEST_EMPTY_COLLECTION);
        assertSame(emptySet(), classes);
    }

    @Test
    void testIsLoadedClassOnClass() {
        assertIsLoadedClass(classLoader, false);
    }

    @Test
    void testIsLoadedClassOnClassName() {
        assertIsLoadedClass(classLoader, true);
    }

    @Test
    void testIsLoadedClassOnNull() {
        assertIsLoadedClass(null, true);
        assertIsLoadedClass(null, false);
    }

    private void assertIsLoadedClass(ClassLoader classLoader, boolean testClassName) {
        testClassNamesMap.forEach((type, name) -> assertTrue(testClassName ? isLoadedClass(classLoader, name) : isLoadedClass(classLoader, type)));
    }

    @Test
    void testFindLoadedClass() {
        Class<?> type = null;
        if (LESS_THAN_JAVA_12) {
            for (Class<?> class_ : getAllLoadedClasses(classLoader)) {
                type = findLoadedClass(classLoader, class_.getName());
                assertEquals(class_, type);
            }
        }

        type = findLoadedClass(classLoader, String.class.getName());
        assertEquals(String.class, type);

        type = findLoadedClass(classLoader, Double.class.getName());
        assertEquals(Double.class, type);

        type = findLoadedClass(classLoader, "java/lang/String.class");
        assertNull(type);

        type = findLoadedClass(classLoader, "com.acme.NotFound");
        assertNull(type);
    }

    @Test
    void testFindLoadedClassFromParent() {
        ClassLoader childClassLoader = new TestClassLoader(this.classLoader);
        assertSame(currentClass, findLoadedClass(childClassLoader, currentClass.getName()));
    }

    @Test
    void testLoadClass() {
        assertLoadClass(classLoader);
    }

    @Test
    void testLoadClassOnNullClassLoader() {
        assertLoadClass(null);
    }

    @Test
    void testLoadClassOnNullClassName() {
        assertNull(loadClass(this.classLoader, null));

        assertNull(loadClass(this.classLoader, null, true));
    }

    @Test
    void testLoadClassOnBlankClassName() {
        assertNull(loadClass(this.classLoader, ""));
        assertNull(loadClass(this.classLoader, SPACE));

        assertNull(loadClass(this.classLoader, "", true));
        assertNull(loadClass(this.classLoader, SPACE, true));
    }

    @Test
    void testDoLoadClass() {
        assertSame(ClassLoaderUtilsTest.class, doLoadClass(classLoader, ClassLoaderUtilsTest.class.getName()));
        assertSame(int.class, doLoadClass(classLoader, int.class.getName()));
        assertSame(int.class, doLoadClass(classLoader, "int"));
    }

    @Test
    void testDoLoadClassOnNull() {
        assertNull(doLoadClass(null, ClassLoaderUtilsTest.class.getName()));
        assertNull(doLoadClass(null, Nonnull.class.getName()));
        assertNull(doLoadClass(null, String.class.getName()));
        assertNull(doLoadClass(null, null));
    }

    @Test
    void testLoadClassOnNotFound() {
        assertNull(loadClass(classLoader, "io.microsphere.not.found.class"));
    }

    @Test
    void testLoadClassOnNull() {
        assertLoadClass(null);
    }

    @Test
    void testLoadClassWithCached() {
        assertLoadClass(classLoader, false);
        assertLoadClass(classLoader, true);
    }

    private void assertLoadClass(ClassLoader classLoader) {
        testClassNamesMap.forEach((type, name) -> assertSame(type, loadClass(classLoader, name)));
    }

    private void assertLoadClass(ClassLoader classLoader, boolean cached) {
        testClassNamesMap.forEach((type, name) -> assertSame(type, loadClass(classLoader, name, cached)));
    }

    @Test
    void testGetResources() throws IOException {
        assertGetResources(classLoader);
    }

    @Test
    void testGetResourcesOnNullClassLoader() throws IOException {
        assertGetResources(null);
    }


    private void assertGetResources(ClassLoader classLoader) throws IOException {
        for (String testResource : testResources) {
            Set<URL> resourceURLs = getResources(classLoader, testResource);
            assertNotNull(resourceURLs);
            assertEquals(1, resourceURLs.size());
            log(resourceURLs);
        }
    }

    @Test
    void testGetResource() {
        assertGetResource(classLoader);
    }

    @Test
    void testGetResourceOnNullClassLoader() {
        assertGetResource();
        assertGetResource(null);
    }

    @Test
    void testGetResourceAsString() throws IOException {
        for (String testResource : testResources) {
            String resource = getResourceAsString(testResource);
            assertNotNull(resource);
        }
    }

    @Test
    void testGetResourceAsStringOnNull() throws IOException {
        assertNull(getResourceAsString("not-exists"));
    }

    private void assertGetResource() {
        for (String testResource : testResources) {
            URL resourceURL = getResource(testResource);
            assertNotNull(resourceURL);
            log(resourceURL);
        }
    }

    private void assertGetResource(ClassLoader classLoader) {
        for (String testResource : testResources) {
            URL resourceURL = getResource(classLoader, testResource);
            assertNotNull(resourceURL);
            log(resourceURL);
        }
    }

    @Test
    void testGetClassResource() {
        assertGetClassResource(this.classLoader);
    }

    @Test
    void testGetClassResourceWithClass() {
        assertNotNull(getClassResource(ClassUtilsTest.class));
    }

    @Test
    void testGetClassResourceOnNullClassLoader() {
        assertGetClassResource(null);
    }

    private void assertGetClassResource(ClassLoader classLoader) {
        testClasses.forEach(type -> assertNotNull(getClassResource(classLoader, type)));
    }

    @Test
    void testGetInheritableClassLoaders() {
        Set<ClassLoader> classLoaders = getInheritableClassLoaders(classLoader);
        assertNotNull(classLoaders);
        assertTrue(classLoaders.size() > 1);
        log(classLoaders);
    }

    @Test
    void testGetAllLoadedClassesMap() {
        if (LESS_THAN_JAVA_12) {
            Map<ClassLoader, Set<Class<?>>> allLoadedClassesMap = getAllLoadedClassesMap(classLoader);
            assertNotNull(allLoadedClassesMap);
            assertFalse(allLoadedClassesMap.isEmpty());
        }
    }

    @Test
    void testGetAllLoadedClasses() {
        if (LESS_THAN_JAVA_12) {
            Set<Class<?>> classesSet = getAllLoadedClasses(classLoader);
            assertNotNull(classesSet);
            assertFalse(classesSet.isEmpty());

            classesSet = getAllLoadedClasses(getSystemClassLoader());
            assertNotNull(classesSet);
            assertFalse(classesSet.isEmpty());
            log(classesSet);
        }
    }

    @Test
    void testGetLoadedClasses() {
        if (LESS_THAN_JAVA_12) {
            Set<Class<?>> classesSet = getLoadedClasses(classLoader);
            assertNotNull(classesSet);
            assertFalse(classesSet.isEmpty());

            classesSet = getLoadedClasses(getSystemClassLoader());
            assertNotNull(classesSet);
            assertFalse(classesSet.isEmpty());
            log(classesSet);
        }
    }

    @Test
    void testFindLoadedClassesInClassPath() {
        Set<Class<?>> allLoadedClasses = findLoadedClassesInClassPath(classLoader);
        assertNotNull(allLoadedClasses);

        Set<Class<?>> classesSet = getAllLoadedClasses(classLoader);
        assertNotNull(classesSet);

        LinkedHashSet<Class<?>> remainingClasses = newLinkedHashSet(allLoadedClasses);

        remainingClasses.addAll(classesSet);

        TreeSet<Class<?>> sortedClasses = newTreeSet(new ClassComparator());
        sortedClasses.addAll(remainingClasses);

        log(sortedClasses);

        int loadedClassesSize = allLoadedClasses.size() + classesSet.size();

        int loadedClassCount = getLoadedClassCount();

        log(loadedClassesSize);
        log(loadedClassCount);
    }

    @Test
    void testFindLoadedClassesInClassPaths() {
        Set<Class<?>> allLoadedClasses = findLoadedClassesInClassPaths(classLoader, getClassPaths());
        assertFalse(allLoadedClasses.isEmpty());
    }

    @Test
    void testRemoveClassPathURL() {
        assertFalse(removeClassPathURL(new TestClassLoader(), null));
        Set<URL> urls = findAllClassPathURLs(classLoader);
        for (URL url : urls) {
            String path = url.getPath();
            if (path.contains("jmh-generator-annprocess")) {
                assertTrue(removeClassPathURL(classLoader, url));
            }
        }
    }

    @Test
    void testIsPresent() {
        assertFalse(isPresent(null));
        assertFalse(isPresent(""));
        assertFalse(isPresent(SPACE));
        assertFalse(isPresent(null, null));
        assertFalse(isPresent("", null));
        assertFalse(isPresent(SPACE, null));
        assertFalse(isPresent("NotFound"));
        assertFalse(isPresent("NotFound", getDefaultClassLoader()));
        assertTrue(isPresent("java.lang.String"));
        assertTrue(isPresent("java.lang.String", null));
        assertTrue(isPresent("java.lang.String", getSystemClassLoader()));
        assertTrue(isPresent("java.lang.String", ClassLoaderUtils.class.getClassLoader()));
    }

    @Test
    void testFindURLClassLoader() {
        URLClassLoader parent = newInstance(EMPTY_URL_ARRAY);
        assertFindURLClassLoader(parent, parent);

        URLClassLoader classLoader = newInstance(EMPTY_URL_ARRAY, getDefaultClassLoader());
        assertFindURLClassLoader(classLoader, classLoader);

        SecureClassLoader secureClassLoader = new SecureClassLoader() {
            @Override
            protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
                return super.loadClass(name, resolve);
            }
        };
        findURLClassLoader(secureClassLoader);
    }

    @Test
    void testNewURLClassLoaderWithURLIterable() {
        Set<URL> urls = findAllClassPathURLs(this.classLoader);
        URLClassLoader urlClassLoader = newURLClassLoader(urls, classLoader);
        assertArrayEquals(asArray(urls, URL.class), urlClassLoader.getURLs());
    }

    @Test
    void testNewURLClassLoaderWithURLIterableOnEmpty() throws IOException {
        URLClassLoader urlClassLoader = newURLClassLoader(emptyList(), classLoader);
        assertArrayEquals(EMPTY_URL_ARRAY, urlClassLoader.getURLs());

        urlClassLoader = newURLClassLoader(emptyList(), null);
        assertArrayEquals(EMPTY_URL_ARRAY, urlClassLoader.getURLs());

        try (URLClassLoader defaultParentClassLoader = newURLClassLoader(emptyList())) {
            assertArrayEquals(EMPTY_URL_ARRAY, defaultParentClassLoader.getURLs());
        }
    }

    @Test
    void testNewURLClassLoaderWithURLIterableOnNull() {
        assertThrows(IllegalArgumentException.class, () -> newURLClassLoader((Iterable<URL>) null, classLoader));
        assertThrows(IllegalArgumentException.class, () -> newURLClassLoader((Iterable<URL>) null, null));
        assertThrows(IllegalArgumentException.class, () -> newURLClassLoader((Iterable<URL>) null));

        assertThrows(IllegalArgumentException.class, () -> newURLClassLoader(ofList((URL) null), classLoader));
        assertThrows(IllegalArgumentException.class, () -> newURLClassLoader(ofList((URL) null), null));
        assertThrows(IllegalArgumentException.class, () -> newURLClassLoader(ofList((URL) null)));
    }

    @Test
    void testNewURLClassLoaderWithURLArray() {
        Set<URL> urls = findAllClassPathURLs(this.classLoader);
        URL[] urlsArray = asArray(urls, URL.class);

        URLClassLoader urlClassLoader = newURLClassLoader(urlsArray, classLoader);
        assertArrayEquals(urlsArray, urlClassLoader.getURLs());

        urlClassLoader = newURLClassLoader(urlsArray, classLoader, true);
        assertArrayEquals(urlsArray, urlClassLoader.getURLs());

        urlClassLoader = newURLClassLoader(urlsArray);
        assertArrayEquals(urlsArray, urlClassLoader.getURLs());

        newURLClassLoader(urlsArray, true);
        assertArrayEquals(urlsArray, urlClassLoader.getURLs());
    }

    @Test
    void testNewURLClassLoaderWithURLArrayOnEmpty() {
        URLClassLoader urlClassLoader = newURLClassLoader(EMPTY_URL_ARRAY, classLoader);
        assertArrayEquals(EMPTY_URL_ARRAY, urlClassLoader.getURLs());

        urlClassLoader = newURLClassLoader(EMPTY_URL_ARRAY, classLoader, true);
        assertArrayEquals(EMPTY_URL_ARRAY, urlClassLoader.getURLs());

        urlClassLoader = newURLClassLoader(EMPTY_URL_ARRAY);
        assertArrayEquals(EMPTY_URL_ARRAY, urlClassLoader.getURLs());

        urlClassLoader = newURLClassLoader(EMPTY_URL_ARRAY, true);
        assertArrayEquals(EMPTY_URL_ARRAY, urlClassLoader.getURLs());
    }

    @Test
    void testNewURLClassLoaderWithURLArrayOnNull() {
        assertThrows(IllegalArgumentException.class, () -> newURLClassLoader((URL[]) null, classLoader));
        assertThrows(IllegalArgumentException.class, () -> newURLClassLoader((URL[]) null, null));
        assertThrows(IllegalArgumentException.class, () -> newURLClassLoader((URL[]) null));

        assertThrows(IllegalArgumentException.class, () -> newURLClassLoader(ofArray((URL) null), classLoader));
        assertThrows(IllegalArgumentException.class, () -> newURLClassLoader(ofArray((URL) null), null));
        assertThrows(IllegalArgumentException.class, () -> newURLClassLoader(ofArray((URL) null)));
    }

    @Test
    void testResolveClassOnFailure() {
        ClassLoader failingClassLoader = new TestClassLoader() {
            @Override
            public Class<?> loadClass(String name) {
                throw new AssertionError("For testing");
            }
        };
        assertNull(resolveClass(currentClass.getName(), failingClassLoader, false));
    }

    @Test
    void testResolveURLClassLoader() {
        URLClassLoader urlClassLoader = resolveURLClassLoader(this.classLoader);
        assertNotNull(urlClassLoader.getURLs());
        assertSame(urlClassLoader, resolveURLClassLoader(urlClassLoader));
    }

    @Test
    void testResolveURLClassLoaderOnNull() {
        Set<URL> urls = findAllClassPathURLs(getDefaultClassLoader());
        URLClassLoader urlClassLoader = resolveURLClassLoader(null);
        assertArrayEquals(asArray(urls, URL.class), urlClassLoader.getURLs());
    }

    @Test
    void testInvokeFindLoadedClassMethod() {
        assertInvokeFindLoadedClassMethod(ClassLoaderUtilsTest.class);
        assertInvokeFindLoadedClassMethod(Nonnull.class);
        assertInvokeFindLoadedClassMethod(String.class);
    }

    @Test
    void testInvokeFindLoadedClassMethodOnFailed() {
        assertNull(invokeFindLoadedClassMethod(null, ClassLoaderUtilsTest.class.getName()));
    }

    @Test
    void testLogOnFindLoadedClassInvocationFailed() {
        assertDoesNotThrow(() -> {
            logOnFindLoadedClassInvocationFailed(this.classLoader, "NotFound", new Exception("For testing"));
            logOnFindLoadedClassInvocationFailed(null, "NotFound", new Exception("For testing"));
            logOnFindLoadedClassInvocationFailed(null, null, new Exception("For testing"));
            logOnFindLoadedClassInvocationFailed(null, null, null);
        });
    }

    @Test
    void testDefaultResourceType() {
        String name = "test";
        assertTrue(DEFAULT.supports(name));
        assertEquals(name, DEFAULT.normalize(name));

        assertNull(DEFAULT.resolve(null));
        assertEquals(name, DEFAULT.resolve(name));
    }

    @Test
    void testClassResourceType() {
        String name = ClassLoaderUtilsTest.class.getName();
        assertFalse(CLASS.supports(null));
        assertFalse(CLASS.supports(""));
        assertFalse(CLASS.supports(name));
        assertTrue(CLASS.supports("Test.class"));

        assertNull(CLASS.normalize(null));
        assertEquals("io/microsphere/util/ClassLoaderUtilsTest.class", CLASS.normalize(name));

        assertNull(CLASS.resolve(null));
        assertNull(CLASS.resolve(name));
    }

    @Test
    void testPackageResourceType() {
        assertFalse(PACKAGE.supports(null));
        assertFalse(PACKAGE.supports("/"));
        assertFalse(PACKAGE.supports("\\"));
        assertFalse(PACKAGE.supports("Test.class"));
        assertTrue(PACKAGE.supports(""));
        assertTrue(PACKAGE.supports("com.acme"));

        assertNull(PACKAGE.normalize(null));
        assertEquals("io/microsphere/util/", PACKAGE.normalize("io.microsphere.util"));
        assertEquals("io/microsphere/util/", PACKAGE.normalize("io.microsphere.util."));
    }

    private void assertInvokeFindLoadedClassMethod(Class clazz) {
        assertSame(clazz, invokeFindLoadedClassMethod(this.classLoader, clazz.getName()));
    }

    private void assertFindURLClassLoader(ClassLoader classLoader, ClassLoader expectedClassLoader) {
        URLClassLoader urlClassLoader = findURLClassLoader(classLoader);
        assertSame(expectedClassLoader, urlClassLoader);
    }

    private static class TestClassLoader extends ClassLoader {

        TestClassLoader() {
        }

        TestClassLoader(ClassLoader parent) {
            super(parent);
        }
    }

    private static class ClassComparator implements Comparator<Class<?>> {

        @Override
        public int compare(Class<?> o1, Class<?> o2) {
            String cn1 = o1.getName();
            String cn2 = o2.getName();
            return cn1.compareTo(cn2);
        }
    }

}
