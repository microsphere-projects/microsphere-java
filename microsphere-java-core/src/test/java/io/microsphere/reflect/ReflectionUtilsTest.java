package io.microsphere.reflect;

import io.microsphere.test.Data;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static io.microsphere.collection.Lists.ofList;
import static io.microsphere.collection.MapUtils.newHashMap;
import static io.microsphere.reflect.ReflectionUtils.INACCESSIBLE_OBJECT_EXCEPTION_CLASS;
import static io.microsphere.reflect.ReflectionUtils.INACCESSIBLE_OBJECT_EXCEPTION_CLASS_NAME;
import static io.microsphere.reflect.ReflectionUtils.STACK_WALKER_CLASS;
import static io.microsphere.reflect.ReflectionUtils.STACK_WALKER_CLASS_NAME;
import static io.microsphere.reflect.ReflectionUtils.STACK_WALKER_STACK_FRAME_CLASS;
import static io.microsphere.reflect.ReflectionUtils.STACK_WALKER_STACK_FRAME_CLASS_NAME;
import static io.microsphere.reflect.ReflectionUtils.SUN_REFLECT_REFLECTION_CLASS;
import static io.microsphere.reflect.ReflectionUtils.SUN_REFLECT_REFLECTION_CLASS_NAME;
import static io.microsphere.reflect.ReflectionUtils.getCallerClass;
import static io.microsphere.reflect.ReflectionUtils.getCallerClassInSunReflectReflection;
import static io.microsphere.reflect.ReflectionUtils.getCallerClassName;
import static io.microsphere.reflect.ReflectionUtils.getCallerClassNameInSunReflectReflection;
import static io.microsphere.reflect.ReflectionUtils.getCallerClassNamesInStackWalker;
import static io.microsphere.reflect.ReflectionUtils.isInaccessibleObjectException;
import static io.microsphere.reflect.ReflectionUtils.isSupportedSunReflectReflection;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static io.microsphere.reflect.ReflectionUtils.readFieldsAsMap;
import static io.microsphere.reflect.ReflectionUtils.readNestedValue;
import static io.microsphere.reflect.ReflectionUtils.toList;
import static io.microsphere.reflect.ReflectionUtils.toObject;
import static io.microsphere.util.ArrayUtils.ofArray;
import static io.microsphere.util.StackTraceUtils.getCallerClassInStatckTrace;
import static io.microsphere.util.StackTraceUtils.getCallerClassNameInStackTrace;
import static io.microsphere.util.VersionUtils.JAVA_VERSION_9;
import static io.microsphere.util.VersionUtils.testCurrentJavaVersion;
import static java.util.Arrays.asList;
import static java.util.Collections.emptyList;
import static java.util.Collections.emptyMap;
import static java.util.Collections.newSetFromMap;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link ReflectionUtils} Test
 *
 * @author <a href="mailto:mercyblitz@gmail.com">Mercy<a/>
 * @see ReflectionUtilsTest
 * @since 1.0.0
 */
class ReflectionUtilsTest {

    private static final Class<?> CALLER_CLASS = ReflectionUtilsTest.class;

    private static final String CALLER_CLASS_NAME = CALLER_CLASS.getName();

    @Test
    void testGetCallerClassX() {
        Class<?> callerClass = getCallerClass();
        assertEquals(CALLER_CLASS, callerClass);

        Class<?> callerClassInSunReflectReflection = getCallerClassInSunReflectReflection();
        if (isSupportedSunReflectReflection()) {
            assertEquals(CALLER_CLASS, callerClassInSunReflectReflection);
        } else {
            assertNull(callerClassInSunReflectReflection);
        }

        Class<?> callerClassInStatckTrace = getCallerClassInStatckTrace();
        assertEquals(callerClassInStatckTrace, callerClass);
    }

    @Test
    void testGetCallerClassName() {
        String callerClassName = getCallerClassName();
        assertEquals(CALLER_CLASS_NAME, callerClassName);

        String callerClassNameInSunJVM = getCallerClassNameInSunReflectReflection();
        if (isSupportedSunReflectReflection()) {
            assertEquals(callerClassNameInSunJVM, callerClassName);
        } else {
            assertNull(callerClassNameInSunJVM);
        }

        String callerClassNameInGeneralJVM = getCallerClassNameInStackTrace();
        assertEquals(callerClassNameInGeneralJVM, callerClassName);
    }

    @Test
    void testGetCallerClassNameOnStackWalkerSupportedForTesting() {
        assertEquals(getCallerClassNameInStackTrace(), getCallerClassName(null, 1));
        assertEquals(CALLER_CLASS_NAME, getCallerClassName());
    }

    @Test
    void testGetCallerClassNamesInStackWalker() {
        if (testCurrentJavaVersion("<", JAVA_VERSION_9)) {
            assertThrows(IllegalArgumentException.class, () -> getCallerClassNamesInStackWalker());
        } else {
            assertTrue(getCallerClassNamesInStackWalker().contains(CALLER_CLASS_NAME));
        }
    }

    @Test
    void testToList() {
        int[] intArray = {1, 2, 3, 4, 5, 6, 7, 8, 9};
        List<Integer> list = toList(intArray);
        Object expectedList = asList(1, 2, 3, 4, 5, 6, 7, 8, 9);
        assertEquals(expectedList, list);

        int[][] intIntArray = {{1, 2, 3}, {4, 5, 6,}, {7, 8, 9}};
        list = toList(intIntArray);
        expectedList = asList(asList(1, 2, 3), asList(4, 5, 6), asList(7, 8, 9));
        assertEquals(expectedList, list);
    }

    @Test
    void testReadFieldsAsMap() {
        Map<String, Object> map = readFieldsAsMap(new String("abc"));
        assertFalse(map.isEmpty());

        map = readFieldsAsMap(asList(1, 2, 3, 4));
        assertFalse(map.isEmpty());

        HashMap<String, String> value = newHashMap(3);
        value.put("a", "a");
        value.put("b", "b");
        value.put("c", "c");
        map = readFieldsAsMap(value);
        assertFalse(map.isEmpty());

        T t = new T();
        t.self = t;
        t.other = new T();

        map = readFieldsAsMap(t);
        assertFalse(map.isEmpty());
    }

    @Test
    void testToObject() {
        assertNull(toObject(null));
        assertEquals("test", toObject("test"));
        assertEquals(ofList("a", "b", "c"), toObject(ofArray("a", "b", "c")));
    }

    @Test
    void testIsInaccessibleObjectException() {
        assertFalse(isInaccessibleObjectException(new RuntimeException()));
        assertFalse(isInaccessibleObjectException((Throwable) null));
        assertFalse(isInaccessibleObjectException((Class) null));
        assertFalse(isInaccessibleObjectException(Class.class));
        assertEquals(INACCESSIBLE_OBJECT_EXCEPTION_CLASS != null, isInaccessibleObjectException(INACCESSIBLE_OBJECT_EXCEPTION_CLASS));
        assertTrue(isInaccessibleObjectException(INACCESSIBLE_OBJECT_EXCEPTION_CLASS_NAME));
    }

    @Test
    void testReadFieldsAsMapOnNull() {
        assertTrue(readFieldsAsMap(null).isEmpty());
    }

    @Test
    void testReadFieldsAsMapWithSharedReference() {
        Child shared = new Child();
        Parent parent = new Parent();
        parent.first = shared;
        parent.second = shared;

        Map<String, Object> map = readFieldsAsMap(parent);
        Map<String, Object> first = (Map<String, Object>) map.get("first");
        Map<String, Object> second = (Map<String, Object>) map.get("second");
        assertEquals("child", first.get("name"));
        // The shared reference must be expanded again instead of being dropped as a false cycle
        assertEquals("child", second.get("name"));
    }

    @Test
    void testReadFieldsAsMapWithCollections() {
        Parent parent = new Parent();
        parent.children = asList(new Child());
        parent.childMap = newHashMap();
        parent.childMap.put("c", new Child());

        Map<String, Object> map = readFieldsAsMap(parent);
        // Collections are expanded by their elements, not by reflecting JDK-internal fields
        List<Object> children = (List<Object>) map.get("children");
        assertEquals(1, children.size());
        assertEquals("child", ((Map<String, Object>) children.get(0)).get("name"));

        Map<Object, Object> childMap = (Map<Object, Object>) map.get("childMap");
        assertEquals("child", ((Map<String, Object>) childMap.get("c")).get("name"));
    }

    @Test
    void testReadFieldsAsMapCycleProtection() {
        T t = new T();
        t.self = t;
        t.other = new T();

        Map<String, Object> map = readFieldsAsMap(t);
        // The self back-edge is cut as an empty map
        assertTrue(((Map<String, Object>) map.get("self")).isEmpty());
        assertFalse(((Map<String, Object>) map.get("other")).isEmpty());
    }

    @Test
    void testConstants() {
        assertEquals("sun.reflect.Reflection", SUN_REFLECT_REFLECTION_CLASS_NAME);
        assertEquals("java.lang.StackWalker", STACK_WALKER_CLASS_NAME);
        assertEquals("java.lang.StackWalker$StackFrame", STACK_WALKER_STACK_FRAME_CLASS_NAME);
        assertEquals("java.lang.reflect.InaccessibleObjectException", INACCESSIBLE_OBJECT_EXCEPTION_CLASS_NAME);
    }

    @Test
    void testStackWalkerClassAvailability() {
        if (testCurrentJavaVersion("<", JAVA_VERSION_9)) {
            assertNull(STACK_WALKER_CLASS);
            assertNull(STACK_WALKER_STACK_FRAME_CLASS);
        } else {
            assertNotNull(STACK_WALKER_CLASS);
            assertNotNull(STACK_WALKER_STACK_FRAME_CLASS);
        }
    }

    @Test
    void testSunReflectReflectionClassAvailability() {
        boolean supported = isSupportedSunReflectReflection();
        if (supported) {
            assertNotNull(SUN_REFLECT_REFLECTION_CLASS);
        }
        // On JDK 9+, sun.reflect.Reflection#getCallerClass(int) was removed,
        // so isSupportedSunReflectReflection() returns false even though the class may exist
    }

    @Test
    void testGetCallerClassInSunReflectReflectionWithOffset() {
        if (isSupportedSunReflectReflection()) {
            assertNotNull(getCallerClassInSunReflectReflection(0));
        } else {
            assertNull(getCallerClassInSunReflectReflection(0));
        }
    }

    static class Child {

        private final String name = "child";
    }

    static class Parent {

        private Child first;

        private Child second;

        private List<Child> children;

        private Map<String, Child> childMap;
    }

    static class T extends Data {

        private T self;

        private T other;
    }

    @Test
    void testReadNestedValueWithCircularReferences() {
        Set<Object> visitedInstances = newSetFromMap(new IdentityHashMap<>());

        List<Object> list = new ArrayList<>();
        list.add(list);
        List<Object> listResult = (List<Object>) readNestedValue(list, visitedInstances);
        assertEquals(1, listResult.size());
        assertEquals(emptyList(), listResult.get(0));

        Map<Object, Object> map = new LinkedHashMap<>();
        map.put("self", map);
        Map<Object, Object> mapResult = (Map<Object, Object>) readNestedValue(map, visitedInstances);
        assertEquals(emptyMap(), mapResult.get("self"));

        Object[] array = new Object[1];
        array[0] = array;
        List<Object> arrayResult = (List<Object>) readNestedValue(array, visitedInstances);
        assertEquals(emptyList(), arrayResult.get(0));
    }

}
