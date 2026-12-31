/*
 * Licensed to the Apache Software Foundation (ASF) under one or more
 * contributor license agreements.  See the NOTICE file distributed with
 * this work for additional information regarding copyright ownership.
 * The ASF licenses this file to You under the Apache License, Version 2.0
 * (the "License"); you may not use this file except in compliance with
 * the License.  You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package io.microsphere.reflect;

import io.microsphere.LoggingTest;
import io.microsphere.lang.Prioritized;
import io.microsphere.reflect.MethodUtils.MethodKey;
import io.microsphere.test.Data;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.management.RuntimeMXBean;
import java.lang.reflect.Method;
import java.util.AbstractList;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EventListener;
import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;

import static io.microsphere.AbstractTestCase.JACOCO_AGENT_INSTRUCTED;
import static io.microsphere.collection.ListUtils.newArrayList;
import static io.microsphere.collection.Lists.ofList;
import static io.microsphere.reflect.MemberUtils.PUBLIC_MEMBER_PREDICATE;
import static io.microsphere.reflect.MethodUtils.BANNED_METHODS_PROPERTY_NAME;
import static io.microsphere.reflect.MethodUtils.FINAL_METHOD_PREDICATE;
import static io.microsphere.reflect.MethodUtils.GET_METHOD_NAME_PREFIX;
import static io.microsphere.reflect.MethodUtils.IS_METHOD_NAME_PREFIX;
import static io.microsphere.reflect.MethodUtils.NON_PRIVATE_METHOD_PREDICATE;
import static io.microsphere.reflect.MethodUtils.NON_STATIC_METHOD_PREDICATE;
import static io.microsphere.reflect.MethodUtils.OBJECT_DECLARED_METHODS;
import static io.microsphere.reflect.MethodUtils.OBJECT_METHOD_PREDICATE;
import static io.microsphere.reflect.MethodUtils.OBJECT_PUBLIC_METHODS;
import static io.microsphere.reflect.MethodUtils.PUBLIC_METHOD_PREDICATE;
import static io.microsphere.reflect.MethodUtils.SET_METHOD_NAME_PREFIX;
import static io.microsphere.reflect.MethodUtils.STATIC_METHOD_PREDICATE;
import static io.microsphere.reflect.MethodUtils.banMethod;
import static io.microsphere.reflect.MethodUtils.buildKey;
import static io.microsphere.reflect.MethodUtils.buildSignature;
import static io.microsphere.reflect.MethodUtils.clearBannedMethodsCache;
import static io.microsphere.reflect.MethodUtils.clearDeclaredMethodsCache;
import static io.microsphere.reflect.MethodUtils.clearMethodsCache;
import static io.microsphere.reflect.MethodUtils.excludedDeclaredClass;
import static io.microsphere.reflect.MethodUtils.findAllDeclaredMethods;
import static io.microsphere.reflect.MethodUtils.findAllMethods;
import static io.microsphere.reflect.MethodUtils.findDeclaredMethods;
import static io.microsphere.reflect.MethodUtils.findFunctionalInterfaceMethod;
import static io.microsphere.reflect.MethodUtils.findMethod;
import static io.microsphere.reflect.MethodUtils.findMethods;
import static io.microsphere.reflect.MethodUtils.findNearestOverriddenMethod;
import static io.microsphere.reflect.MethodUtils.findOverriddenMethod;
import static io.microsphere.reflect.MethodUtils.getAllDeclaredMethods;
import static io.microsphere.reflect.MethodUtils.getAllMethods;
import static io.microsphere.reflect.MethodUtils.getDeclaredMethods;
import static io.microsphere.reflect.MethodUtils.getMethodName;
import static io.microsphere.reflect.MethodUtils.getMethods;
import static io.microsphere.reflect.MethodUtils.getSignature;
import static io.microsphere.reflect.MethodUtils.initBannedMethods;
import static io.microsphere.reflect.MethodUtils.invokeMethod;
import static io.microsphere.reflect.MethodUtils.invokeStaticMethod;
import static io.microsphere.reflect.MethodUtils.isCallerSensitiveMethod;
import static io.microsphere.reflect.MethodUtils.isGetterMethod;
import static io.microsphere.reflect.MethodUtils.isIsMethod;
import static io.microsphere.reflect.MethodUtils.isObjectMethod;
import static io.microsphere.reflect.MethodUtils.isOverriddenObjectMethod;
import static io.microsphere.reflect.MethodUtils.isOverridenObjectMethod;
import static io.microsphere.reflect.MethodUtils.isSetterMethod;
import static io.microsphere.reflect.MethodUtils.matchesParameterCount;
import static io.microsphere.reflect.MethodUtils.matchesReturnType;
import static io.microsphere.reflect.MethodUtils.overrides;
import static io.microsphere.util.ArrayUtils.EMPTY_CLASS_ARRAY;
import static io.microsphere.util.ArrayUtils.ofArray;
import static io.microsphere.util.ClassUtils.PRIMITIVE_TYPES;
import static java.lang.Integer.valueOf;
import static java.lang.System.getProperties;
import static java.lang.System.setProperty;
import static java.util.Collections.emptyList;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link MethodUtils} Test
 *
 * @author <a href="mailto:mercyblitz@gmail.com">Mercy</a>
 * @since 1.0.0
 */
class MethodUtilsTest extends LoggingTest {

    private static final int JACOCO_ADDED_METHOD_COUNT;

    static {
        JACOCO_ADDED_METHOD_COUNT = JACOCO_AGENT_INSTRUCTED ? 1 : 0;
    }

    @BeforeEach
    void setUp() {
        afterAll();
    }

    @AfterAll
    static void afterAll() {
        getProperties().remove(BANNED_METHODS_PROPERTY_NAME);
        clearMethodsCache();
        clearBannedMethodsCache();
        clearDeclaredMethodsCache();
    }

    @Test
    void testConstants() {
        assertEquals("get", GET_METHOD_NAME_PREFIX);
        assertEquals("set", SET_METHOD_NAME_PREFIX);
        assertEquals("is", IS_METHOD_NAME_PREFIX);
        assertEquals("microsphere.reflect.banned-methods", BANNED_METHODS_PROPERTY_NAME);

        assertEquals(OBJECT_PUBLIC_METHODS, ofList(Object.class.getMethods()));
        assertEquals(OBJECT_DECLARED_METHODS, ofList(Object.class.getDeclaredMethods()));

        assertNotNull(OBJECT_METHOD_PREDICATE);
        assertNotNull(PUBLIC_METHOD_PREDICATE);
        assertNotNull(STATIC_METHOD_PREDICATE);
        assertNotNull(NON_STATIC_METHOD_PREDICATE);
        assertNotNull(FINAL_METHOD_PREDICATE);
        assertNotNull(NON_PRIVATE_METHOD_PREDICATE);
    }

    @Test
    void testSTATIC_METHOD_PREDICATE() {
        assertTrue(STATIC_METHOD_PREDICATE.test(findMethod(ReflectionTestFixture.class, "staticMethod")));
    }

    @Test
    void testNON_STATIC_METHOD_PREDICATE() {
        assertTrue(NON_STATIC_METHOD_PREDICATE.test(findMethod(ReflectionTestFixture.class, "privateMethod")));
    }

    @Test
    void testFINAL_METHOD_PREDICATE() {
        assertTrue(FINAL_METHOD_PREDICATE.test(findMethod(ReflectionTestFixture.class, "errorMethod")));
    }

    @Test
    void testPUBLIC_METHOD_PREDICATE() {
        assertTrue(PUBLIC_MEMBER_PREDICATE.test(findMethod(ReflectionTestFixture.class, "publicMethod", int.class)));
    }

    @Test
    void testNON_PRIVATE_METHOD_PREDICATE() {
        assertTrue(NON_PRIVATE_METHOD_PREDICATE.test(findMethod(ReflectionTestFixture.class, "publicMethod", int.class)));
        assertTrue(NON_PRIVATE_METHOD_PREDICATE.test(findMethod(ReflectionTestFixture.class, "protectedMethod", Object[].class)));
        assertTrue(NON_PRIVATE_METHOD_PREDICATE.test(findMethod(ReflectionTestFixture.class, "packagePrivateMethod", String.class)));
    }

    @Test
    void testInitBannedMethods() {
        String signature = buildSignature(String.class, "substring", int.class);
        String signature2 = buildSignature(String.class, "substring", int.class, int.class);
        setProperty(BANNED_METHODS_PROPERTY_NAME, signature + " | " + signature2);
        initBannedMethods();
        assertNull(findMethod(String.class, "substring", int.class));
        assertNull(findMethod(String.class, "substring", int.class, int.class));
    }

    @Test
    void testInitBannedMethodsWithoutProperty() {
        initBannedMethods();
        assertNotNull(findMethod(String.class, "substring", int.class));
        assertNotNull(findMethod(String.class, "substring", int.class, int.class));
    }

    @Test
    void testBanMethod() {
        assertBanMethod(String.class, "substring", int.class);
        assertBanMethod(String.class, "substring", int.class, int.class);
    }

    void assertBanMethod(Class<?> declaringClass, String methodName, Class<?>... parameterTypes) {
        banMethod(declaringClass, methodName, parameterTypes);
        assertNull(findMethod(declaringClass, methodName, parameterTypes));
    }

    @Test
    void testExcludedDeclaredClass() {
        Predicate<? super Method> predicate = excludedDeclaredClass(Object.class);
        for (Method method : ReflectionTestFixture.class.getDeclaredMethods()) {
            assertTrue(predicate.test(method));
        }
        for (Method method : Object.class.getDeclaredMethods()) {
            assertFalse(predicate.test(method));
        }
    }

    @Test
    void testGetDeclaredMethods() {
        List<Method> methods = getDeclaredMethods(Object.class);
        assertEquals(OBJECT_DECLARED_METHODS, methods);

        methods = getDeclaredMethods(TestClass.class);
        assertEquals(7 + JACOCO_ADDED_METHOD_COUNT, methods.size());

        methods = getDeclaredMethods(null);
        assertTrue(methods.isEmpty());
    }


    @Test
    void testGetMethods() {
        List<Method> methods = getMethods(Object.class);
        assertEquals(OBJECT_PUBLIC_METHODS, methods);

        methods = getMethods(Object.class);
        assertEquals(OBJECT_PUBLIC_METHODS, methods);

        methods = getMethods(TestClass.class);
        assertEquals(1, methods.size());

        methods = getMethods(TestClass.class);
        assertEquals(1, methods.size());

        methods = getMethods(null);
        assertTrue(methods.isEmpty());
    }

    @Test
    void testGetAllDeclaredMethods() {
        List<Method> methods = getAllDeclaredMethods(Object.class);
        assertEquals(OBJECT_DECLARED_METHODS, methods);

        methods = getAllDeclaredMethods(TestClass.class);
        assertEquals(OBJECT_DECLARED_METHODS.size() + 7 + JACOCO_ADDED_METHOD_COUNT, methods.size());

        methods = getAllDeclaredMethods(null);
        assertTrue(methods.isEmpty());
    }

    @Test
    void testGetAllMethods() {
        List<Method> methods = getAllMethods(Object.class);
        assertEquals(OBJECT_PUBLIC_METHODS, methods);

        methods = getAllMethods(Object.class);
        assertEquals(OBJECT_PUBLIC_METHODS, methods);

        methods = getAllMethods(TestClass.class);
        assertEquals(OBJECT_PUBLIC_METHODS.size() + 1, methods.size());

        methods = getAllMethods(null);
        assertTrue(methods.isEmpty());
    }

    @Test
    void testFindDeclaredMethods() {
        List<Method> methods = findDeclaredMethods(Object.class, PUBLIC_METHOD_PREDICATE);
        assertEquals(OBJECT_PUBLIC_METHODS, methods);

        methods = findDeclaredMethods(TestClass.class);
        assertEquals(7 + JACOCO_ADDED_METHOD_COUNT, methods.size());

        methods = findDeclaredMethods(TestClass.class, PUBLIC_METHOD_PREDICATE);
        assertEquals(1, methods.size());

        methods = findDeclaredMethods(null);
        assertTrue(methods.isEmpty());
    }

    @Test
    void testFindMethods() {
        List<Method> methods = findMethods(Object.class, PUBLIC_METHOD_PREDICATE);
        assertEquals(OBJECT_PUBLIC_METHODS, methods);

        methods = findMethods(Object.class, PUBLIC_METHOD_PREDICATE);
        assertEquals(OBJECT_PUBLIC_METHODS, methods);

        methods = findMethods(TestClass.class);
        assertEquals(1, methods.size());

        methods = findMethods(TestClass.class, PUBLIC_METHOD_PREDICATE);
        assertEquals(1, methods.size());

        methods = findMethods(null);
        assertTrue(methods.isEmpty());
    }

    @Test
    void testFindAllDeclaredMethods() {
        List<Method> methods = findAllDeclaredMethods(Object.class, PUBLIC_METHOD_PREDICATE);
        assertEquals(OBJECT_PUBLIC_METHODS, methods);

        methods = findAllDeclaredMethods(TestClass.class);
        assertEquals(OBJECT_DECLARED_METHODS.size() + 7 + JACOCO_ADDED_METHOD_COUNT, methods.size());

        methods = findAllDeclaredMethods(TestClass.class, PUBLIC_METHOD_PREDICATE);
        assertEquals(OBJECT_PUBLIC_METHODS.size() + 1, methods.size());

        methods = findAllDeclaredMethods(null);
        assertTrue(methods.isEmpty());
    }

    @Test
    void testFindAllMethods() {
        List<Method> methods = findAllMethods(Object.class, PUBLIC_METHOD_PREDICATE);
        assertEquals(OBJECT_PUBLIC_METHODS, methods);

        methods = findAllMethods(Object.class, PUBLIC_METHOD_PREDICATE);
        assertEquals(OBJECT_PUBLIC_METHODS, methods);

        methods = findAllMethods(TestClass.class);
        assertEquals(OBJECT_PUBLIC_METHODS.size() + 1, methods.size());

        methods = findAllMethods(null);
        assertTrue(methods.isEmpty());
    }

    @Test
    void testFindMethodsOnNull() {
        testFindMethodsOnEmptyList(null);
    }

    @Test
    void testFindMethodsOnPrimitive() {
        PRIMITIVE_TYPES.forEach(primitiveType -> {
            testFindMethodsOnEmptyList(primitiveType);
        });
    }

    @Test
    void testFindMethodsOnArray() {
        Class<?> arrayClass = EMPTY_CLASS_ARRAY.getClass();
        List<Method> methods = findMethods(arrayClass, true, true);
        assertEquals(OBJECT_PUBLIC_METHODS, methods);

        methods = findMethods(arrayClass, false, true);
        assertEquals(OBJECT_PUBLIC_METHODS, methods);

        methods = findMethods(arrayClass, true, false);
        assertEquals(OBJECT_DECLARED_METHODS, methods);

        methods = findMethods(arrayClass, false, false);
        assertEquals(OBJECT_DECLARED_METHODS, methods);
    }

    @Test
    void testFindMethodsOnClass() {
        List<Method> objectMethods = findMethods(Object.class, true, true);

        List<Method> methods = findMethods(TestClass.class, true, true);
        assertEquals(1 + objectMethods.size(), methods.size());

        methods = findMethods(TestClass.class, false, true);
        assertEquals(1, methods.size());

        methods = findMethods(TestClass.class, false, false);
        assertEquals(7 + JACOCO_ADDED_METHOD_COUNT, methods.size());

        methods = findMethods(TestClass.class, true, false);
        objectMethods = findMethods(Object.class, true, false);

        assertEquals(7 + JACOCO_ADDED_METHOD_COUNT + objectMethods.size(), methods.size());
    }

    @Test
    void testFindMethodsFromInterface() {
        List<Method> methods = findMethods(TestInterface.class, true, true);
        assertEquals(2, methods.size()); // method + useLambda

        methods = findMethods(TestInterface.class, true, false);
        assertEquals(3 + JACOCO_ADDED_METHOD_COUNT, methods.size()); // method + useLambda + generated lambda method by compiler

        List<Method> subMethods = findMethods(TestSubInterface.class, false, true);
        assertEquals(1, subMethods.size()); // subMethod

        subMethods = findMethods(TestSubInterface.class, true, true);
        assertEquals(3, subMethods.size()); // method + useLambda + subMethod
    }

    @Test
    void testFindMethodWithoutParameterTypes() {
        assertNotNull(findMethod(Object.class, "getClass"));
        assertNotNull(findMethod(Object.class, "hashCode"));
        assertNotNull(findMethod(Object.class, "clone"));
        assertNotNull(findMethod(Object.class, "toString"));
        assertNotNull(findMethod(Object.class, "notify"));
        assertNotNull(findMethod(Object.class, "notifyAll"));
        assertNotNull(findMethod(Object.class, "wait"));
    }

    @Test
    void testFindMethodWithoutParameterTypesOnNotFound() {
        assertNull(findMethod(Object.class, "equals"));
    }

    @Test
    void testFindMethodWithParameterTypes() {
        assertNotNull(findMethod(Object.class, "equals", Object.class));
        assertNotNull(findMethod(Object.class, "wait", long.class));
        assertNotNull(findMethod(Object.class, "wait", long.class, int.class));
    }

    @Test
    void testFindMethodWithParameterTypesOnNotFound() {
        assertNull(findMethod(Object.class, "equals", int.class));
        assertNull(findMethod(Object.class, "wait", Object.class));
        assertNull(findMethod(Object.class, "notFound"));
    }

    @Test
    void testFindMethodOnSuperTypes() {
        assertNotNull(findMethod(TestClass.class, "equals", Object.class));
        assertNotNull(findMethod(TestClass.class, "wait", long.class));
        assertNotNull(findMethod(TestClass.class, "wait", long.class, int.class));

        assertNotNull(findMethod(TestInterface.class, "equals", Object.class));
        assertNotNull(findMethod(TestInterface.class, "wait", long.class));
        assertNotNull(findMethod(TestInterface.class, "wait", long.class, int.class));

        assertNotNull(findMethod(TestSubInterface.class, "equals", Object.class));
        assertNotNull(findMethod(TestSubInterface.class, "wait", long.class));
        assertNotNull(findMethod(TestSubInterface.class, "wait", long.class, int.class));
    }

    @Test
    void testFindMethodOnSuperTypesOnNotFound() {
        assertNull(findMethod(TestClass.class, "equals", int.class));
        assertNull(findMethod(TestClass.class, "wait", Object.class));
        assertNull(findMethod(TestClass.class, "notFound"));

        assertNull(findMethod(TestInterface.class, "equals", int.class));
        assertNull(findMethod(TestInterface.class, "wait", Object.class));
        assertNull(findMethod(TestInterface.class, "notFound"));

        assertNull(findMethod(TestSubInterface.class, "equals", int.class));
        assertNull(findMethod(TestSubInterface.class, "wait", Object.class));
        assertNull(findMethod(TestSubInterface.class, "notFound"));
    }

    @Test
    void testFindMethodOnSuperInterfaces() {
        assertNotNull(findMethod(TestSubInterface.class, "method"));
        assertNotNull(findMethod(TestSubInterface.class, "useLambda"));
    }

    @Test
    void testFindMethodOnSuperInterfacesOnNotFound() {
        assertNull(findMethod(TestInterface.class, "equals", int.class));
        assertNull(findMethod(TestInterface.class, "wait", Object.class));
        assertNull(findMethod(TestInterface.class, "notFound"));

        assertNull(findMethod(TestSubInterface.class, "equals", int.class));
        assertNull(findMethod(TestSubInterface.class, "wait", Object.class));
        assertNull(findMethod(TestSubInterface.class, "notFound"));
    }

    @Test
    void testFindMethodOnNull() {
        assertNull(findMethod(null, "equals", int.class));
        assertNull(findMethod(TestInterface.class, null, Object.class));
        assertNull(findMethod(TestInterface.class, "equals", null));
    }

    @Test
    void testFindMethodOnPrimitiveType() {
        assertNull(findMethod(int.class, "equals", int.class));
    }

    @Test
    void testInvokeMethod() {
        String test = "test";
        assertEquals(test, invokeMethod(test, "toString"));

        TestClass testClass = new TestClass();
        assertEquals(valueOf(0), invokeMethod(true, testClass, "intMethod"));
        assertEquals(testClass, invokeMethod(true, testClass, "objectMethod"));

        String[] values = ofArray("1", "2", "3");
        assertArrayEquals(values, invokeMethod(true, values, "clone"));
    }

    @Test
    void testInvokeMethodOnNullPointerException() {
        assertThrows(IllegalArgumentException.class, () -> invokeMethod("test", (Method) null));
        assertThrows(IllegalArgumentException.class, () -> invokeMethod("test", "notFound"));
    }

    @Test
    void testInvokeMethodOnIllegalArgumentException() {
        Method method = findMethod(String.class, "toString");
        assertThrows(IllegalArgumentException.class, () -> invokeMethod("test", method, "abc"));
    }

    @Test
    void testInvokeMethodOnInvocationTargetException() {
        assertThrows(RuntimeException.class, () -> invokeMethod(new ReflectionTestFixture(), "errorMethod"));
    }

    @Test
    void testInvokeStaticMethod() {
        Method method = findMethod(Integer.class, "valueOf", int.class);
        assertEquals(valueOf(0), (Integer) invokeStaticMethod(method, 0));
        assertEquals(valueOf(0), (Integer) invokeStaticMethod(true, TestClass.class, "value", 0));
        assertEquals(valueOf(0), (Integer) invokeStaticMethod(Integer.class, "parseInt", "0"));
    }

    @Test
    void testOverridesOnNull() {
        assertFalse(overrides(null, null));

        Method method = findMethod(Integer.class, "valueOf", int.class);

        assertFalse(overrides(method, null));
        assertFalse(overrides(null, method));
    }

    @Test
    void testOverridesOnSame() {
        Method method = findMethod(String.class, "toString");
        assertFalse(overrides(method, method));
    }

    @Test
    void testOverridesOnDifferentMethodName() {
        Method hashCodeMethod = findMethod(Object.class, "hashCode");
        Method toStringMethod = findMethod(String.class, "toString");
        assertFalse(overrides(hashCodeMethod, toStringMethod));
        assertFalse(overrides(toStringMethod, hashCodeMethod));
    }

    @Test
    void testOverridesOnStaticMethod() {
        Method valueOfMethod1 = findMethod(Integer.class, "valueOf", int.class);
        Method valueOfMethod2 = findMethod(String.class, "valueOf", int.class);
        assertFalse(overrides(valueOfMethod1, valueOfMethod2));
        assertFalse(overrides(valueOfMethod2, valueOfMethod1));

        assertFalse(overrides(findMethod(Object.class, "equals", Object.class),
                findMethod(Objects.class, "equals", Object.class, Object.class)));
    }

    @Test
    void testOverridesOnPrivate() {
        Method privateMethod = findMethod(ReflectionTestFixture.class, "method", int.class);
        Method publicMethod = findMethod(ReflectionTestFixture.class, "method", String.class);
        assertFalse(overrides(privateMethod, publicMethod));
        assertFalse(overrides(publicMethod, privateMethod));
    }

    @Test
    void testOverridesOnDefaultMethod() {
        Method compareToMethod1 = findMethod(Prioritized.class, "compareTo", Object.class);
        Method compareToMethod2 = findMethod(Comparable.class, "compareTo", Object.class);
        assertFalse(overrides(compareToMethod1, compareToMethod2));
    }

    @Test
    void testOverridesOnSameDeclaringClass() {
        Method waitMethod1 = findMethod(Object.class, "wait");
        Method waitMethod2 = findMethod(Object.class, "wait", long.class);
        assertFalse(overrides(waitMethod1, waitMethod2));
    }

    @Test
    void testOverridesOnDifferentDeclaringClass() {
        Method toStringMethod1 = findMethod(Integer.class, "toString");
        Method toStringMethod2 = findMethod(String.class, "toString");
        assertFalse(overrides(toStringMethod1, toStringMethod2));
    }

    @Test
    void testOverridesOnDifferentParameterCount() {
        Method appendMethod1 = findMethod(StringBuilder.class, "append", CharSequence.class);
        Method appendMethod2 = findMethod(Appendable.class, "append", CharSequence.class, int.class, int.class);
        assertFalse(overrides(appendMethod1, appendMethod2));
    }

    @Test
    void testOverridesOnDifferentParameterTypes() {
        Method appendMethod1 = findMethod(StringBuilder.class, "append", CharSequence.class);
        Method appendMethod2 = findMethod(Appendable.class, "append", char.class);
        assertFalse(overrides(appendMethod1, appendMethod2));
    }

    @Test
    void testOverrides() {
        Method overrider = findMethod(List.class, "size");
        Method overridden = findMethod(Collection.class, "size");

        assertTrue(overrides(overrider, overridden));
        assertFalse(overrides(overridden, overrider));
    }

    @Test
    void testFindOverriddenMethod() {
        Method overrider = findMethod(List.class, "size");
        Method overridden = findMethod(Collection.class, "size");
        assertEquals(overridden, findOverriddenMethod(overrider, Collection.class));
    }

    @Test
    void testFindOverriddenMethodOnNotFound() {
        Method overrider = findMethod(List.class, "size");
        assertNull(findOverriddenMethod(overrider, Object.class));
    }

    @Test
    void testFindNearestOverriddenMethod() {
        Method overrider = findMethod(List.class, "size");
        Method overridden = findMethod(Collection.class, "size");
        assertEquals(overridden, findNearestOverriddenMethod(overrider));

        overrider = findMethod(ArrayList.class, "size");
        overridden = findMethod(AbstractList.class, "size");
        assertEquals(overridden, findNearestOverriddenMethod(overrider));
    }

    @Test
    void testFindNearestOverriddenMethodOnObject() {
        Method overrider = findMethod(Object.class, "toString");
        assertNull(findNearestOverriddenMethod(overrider));
    }

    @Test
    void testFindFunctionalInterfaceMethod() {
        Method method = findMethod(Runnable.class, "run");
        assertEquals(method, findFunctionalInterfaceMethod(Runnable.class));

        // non-interface type
        assertNull(findFunctionalInterfaceMethod(Object.class));
        // No method was declared on the interface
        assertNull(findFunctionalInterfaceMethod(EventListener.class));
        // More than one methods were declared on the interface
        assertNull(findFunctionalInterfaceMethod(CharSequence.class));
        // Only default method(s) were declared on the interface
        assertNull(findFunctionalInterfaceMethod(OnlyDefaultMethodsInterface.class));
    }

    /**
     * Test {@link MethodUtils#getSignature(Method)}
     */
    @Test
    void testGetSignature() {
        Method method = null;

        // Test non-argument Method
        method = findMethod(this.getClass(), "testGetSignature");
        assertEquals("io.microsphere.reflect.MethodUtilsTest#testGetSignature()", getSignature(method));

        // Test one-argument Method
        method = findMethod(Object.class, "equals", Object.class);
        assertEquals("java.lang.Object#equals(java.lang.Object)", getSignature(method));

        // Test two-argument Method
        method = findMethod(MethodUtils.class, "findMethod", Class.class, String.class, Class[].class);
        assertEquals("io.microsphere.reflect.MethodUtils#findMethod(java.lang.Class,java.lang.String,java.lang.Class[])", getSignature(method));
    }

    @Test
    void testBuildSignature() {
        assertEquals("java.lang.String#toString()", buildSignature(String.class, "toString"));
        assertEquals("java.lang.String#substring(int)", buildSignature(String.class, "substring", int.class));
        assertEquals("java.lang.String#substring(int,int)", buildSignature(String.class, "substring", int.class, int.class));
    }

    @Test
    void testIsObjectMethod() {
        assertIsObjectMethod(true, Object.class, "toString");
        assertIsObjectMethod(false, String.class, "toString");
        assertIsObjectMethod(false, String.class, "notFound");
    }

    @Test
    void testIsOverriddenObjectMethod() {
        assertFalse(isOverriddenObjectMethod(null));
        assertIsOverriddenObjectMethod(false, Object.class, "hashCode");
        assertIsOverriddenObjectMethod(true, String.class, "hashCode");
        assertIsOverriddenObjectMethod(true, Collection.class, "equals", Object.class);
        assertIsOverriddenObjectMethod(false, MethodUtilsTest.class, "getMethod", String.class, Class[].class);
    }

    @Test
    @SuppressWarnings("deprecation")
    void testIsOverridenObjectMethodDeprecated() {
        // The deprecated misspelled variant must delegate to isOverriddenObjectMethod
        assertFalse(isOverridenObjectMethod(null));
        assertFalse(isOverridenObjectMethod(findMethod(Object.class, "hashCode")));
        assertTrue(isOverridenObjectMethod(findMethod(String.class, "hashCode")));
    }

    @Test
    void testIsIsMethod() {
        Method method = findMethod(RuntimeMXBean.class, "isBootClassPathSupported");
        assertTrue(isIsMethod(method));

        method = findMethod(MethodUtils.class, "isIsMethod", Method.class);
        assertFalse(isIsMethod(method));

        method = getMethod("isMethod");
        assertFalse(isIsMethod(method));

        method = getMethod("toString");
        assertFalse(isIsMethod(method));

        assertFalse(isIsMethod(null));
    }

    @Test
    void testIsGetterMethod() {
        Method method = findMethod(RuntimeMXBean.class, "getName");
        assertTrue(isGetterMethod(method));

        method = findMethod(MethodUtils.class, "getMethodName", Method.class);
        assertFalse(isGetterMethod(method));

        method = getMethod("get");
        assertFalse(isGetterMethod(method));

        method = getMethod("toString");
        assertFalse(isGetterMethod(method));

        assertFalse(isGetterMethod(null));
    }

    @Test
    void testIsSetterMethod() {
        Method method = findMethod(Data.class, "setName", String.class);
        assertTrue(isSetterMethod(method));

        method = getMethod("set");
        assertFalse(isSetterMethod(method));

        method = getMethod("setValue", Object.class);
        assertFalse(isSetterMethod(method));

        method = getMethod("toString");
        assertFalse(isSetterMethod(method));

        assertFalse(isSetterMethod(null));
    }

    @Test
    void testGetMethodName() {
        assertGetMethodName("toString");
        assertGetMethodName("hashCode");
        assertGetMethodName("clone");
        assertGetMethodName("not-found-method");
    }

    @Test
    void testMatchesParameterCount() {
        assertMatchesParameterCount(0, "toString");
        assertMatchesParameterCount(1, "toString");
        assertMatchesParameterCount(0, "hashCode");
        assertMatchesParameterCount(1, "hashCode");
        assertMatchesParameterCount(1, "equals", Object.class);
        assertMatchesParameterCount(0, "not-found-method");
    }

    @Test
    void testMatchesReturnType() {
        assertMatchesReturnType(String.class, "toString");
        assertMatchesReturnType(int.class, "hashCode");
        assertMatchesReturnType(boolean.class, "equals", Object.class);
        assertMatchesReturnType(void.class, "not-found-method");
    }

    @Test
    void testBuildKey() {
        assertMethodKey(String.class, "toString");
        assertMethodKey(ReflectionTestFixture.class, "publicMethod", int.class);
        assertMethodKey(Appendable.class, "append", CharSequence.class, int.class, int.class);

        MethodKey key = new MethodKey(String.class, "valueOf", boolean.class);
        MethodKey key1 = new MethodKey(String.class, "valueOf", char.class);
        MethodKey key2 = new MethodKey(String.class, "equals", Object.class);
        MethodKey key3 = new MethodKey(Object.class, "equals", Object.class);

        assertNotEquals(key, key1);
        assertNotEquals(key1, key2);
        assertNotEquals(key1, key3);
        assertFalse(key1.equals(this));
    }

    @Test
    void testIsCallerSensitiveMethod() {
        Method[] methods = MethodUtilsTest.class.getMethods();
        for (Method method : methods) {
            assertFalse(isCallerSensitiveMethod(method));
        }
    }

    private void assertMatchesReturnType(Class<?> expectedReturnType, String methodName, Class<?>... parameterTypes) {
        Method method = getMethod(methodName, parameterTypes);
        if (method == null) {
            assertFalse(matchesReturnType(method, expectedReturnType));
        } else {
            assertTrue(matchesReturnType(method, expectedReturnType));
        }
    }

    private void assertMatchesParameterCount(int execptedCount, String methodName, Class<?>... parameterTypes) {
        Method method = getMethod(methodName, parameterTypes);
        int parameterCount = parameterTypes.length;
        if (method == null) {
            assertFalse(matchesParameterCount(method, execptedCount));
        } else {
            if (execptedCount == parameterCount) {
                assertTrue(matchesParameterCount(method, execptedCount));
            } else {
                assertFalse(matchesParameterCount(method, execptedCount));
            }
        }
    }

    void assertGetMethodName(String methodName) {
        Method method = getMethod(methodName);
        if (method == null) {
            assertNull(getMethodName(method));
        } else {
            assertEquals(methodName, getMethodName(method));
        }
    }

    private Method getMethod(String methodName, Class<?>... parameterTypes) {
        return findMethod(MethodUtilsTest.class, methodName, parameterTypes);
    }

    private void assertIsObjectMethod(boolean expected, Class<?> declaredClass, String methodName, Class<?>... parameterTypes) {
        Method method = findMethod(declaredClass, methodName, parameterTypes);
        assertEquals(expected, isObjectMethod(method));
    }

    private void assertIsOverriddenObjectMethod(boolean expected, Class<?> declaredClass, String methodName, Class<?>... parameterTypes) {
        Method method = findMethod(declaredClass, methodName, parameterTypes);
        assertEquals(expected, isOverriddenObjectMethod(method));
    }

    private void assertMethodKey(Class<?> declaredClass, String methodName, Class<?>... parameterTypes) {
        MethodKey methodKey1 = buildKey(declaredClass, methodName, parameterTypes);
        MethodKey methodKey2 = buildKey(declaredClass, methodName, parameterTypes.length == 0 ? null : parameterTypes);

        assertTrue(methodKey1.equals(methodKey1));
        assertEquals(methodKey1, methodKey2);
        assertEquals(methodKey1.hashCode(), methodKey2.hashCode());
        assertEquals(methodKey1.toString(), methodKey2.toString());
        assertEquals(methodKey1.toString(), buildSignature(methodKey1.declaredClass, methodKey1.methodName, methodKey1.parameterTypes));
    }

    private void testFindMethodsOnEmptyList(Class<?> type) {
        List<Method> methods = findMethods(type, true, true);
        assertSame(emptyList(), methods);

        methods = findMethods(type, true, false);
        assertSame(emptyList(), methods);

        methods = findMethods(type, false, true);
        assertSame(emptyList(), methods);

        methods = findMethods(type, false, false);
        assertSame(emptyList(), methods);
    }

    static class TestClass {
        public void method1() {
        }

        void method2() {
        }

        protected void method3() {
        }

        private void method4() {
        }

        private int intMethod() {
            return 0;
        }

        private Object objectMethod() {
            return this;
        }

        private static int value(Integer value) {
            return value;
        }
    }

    interface TestInterface {
        void method();

        default void useLambda() {
            newArrayList().stream().toArray(Object[]::new);
        }
    }

    interface TestSubInterface extends TestInterface {
        void subMethod();
    }

    interface OnlyDefaultMethodsInterface {
        default void method1() {
        }

        default void method2() {
        }

        default void method3() {
        }
    }

    void isMethod() {
    }

    void get() {
    }

    void set() {
    }

    Object setValue(Object value) {
        return value;
    }
}
