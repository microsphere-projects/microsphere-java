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
package io.microsphere.invoke;

import io.microsphere.invoke.MethodHandleUtils.LookupKey;
import org.junit.jupiter.api.Test;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodHandles.Lookup;
import java.lang.reflect.Method;

import static io.microsphere.invoke.MethodHandleUtils.LookupKey.buildKey;
import static io.microsphere.invoke.MethodHandleUtils.LookupMode.PROTECTED;
import static io.microsphere.invoke.MethodHandleUtils.LookupMode.PUBLIC;
import static io.microsphere.invoke.MethodHandleUtils.LookupMode.getModes;
import static io.microsphere.invoke.MethodHandleUtils.findStatic;
import static io.microsphere.invoke.MethodHandleUtils.findVirtual;
import static io.microsphere.invoke.MethodHandleUtils.handleInvokeExactFailure;
import static io.microsphere.invoke.MethodHandleUtils.invokePrivateLookupIn;
import static io.microsphere.invoke.MethodHandleUtils.lookup;
import static io.microsphere.invoke.MethodHandleUtils.newLookupFailure;
import static io.microsphere.invoke.MethodHandlesLookupUtils.NOT_FOUND_METHOD_HANDLE;
import static java.lang.invoke.MethodHandles.Lookup.PRIVATE;
import static java.lang.invoke.MethodType.methodType;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link MethodHandleUtils} Test
 *
 * @author <a href="mailto:mercyblitz@gmail.com">Mercy</a>
 * @since 1.0.0
 */
public class MethodHandleUtilsTest {

    private static final IllegalArgumentException PRIVATE_LOOKUP_FAILURE = new IllegalArgumentException("testing");

    @Test
    void testLookup() {
        Lookup lookup = lookup(String.class);
        Lookup lookup2 = lookup(String.class);
        assertSame(lookup, lookup2);
        assertSame(String.class, lookup.lookupClass());
    }

    /**
     * For a class on the classpath (unnamed module), the privileged lookup is created via the
     * sanctioned {@link MethodHandles#privateLookupIn(Class, Lookup)}, which
     * requires no '--add-opens' JVM option.
     */
    @Test
    void testLookupOnClassPathClass() {
        Lookup lookup = lookup(TestPojo.class);
        assertSame(TestPojo.class, lookup.lookupClass());
        assertNotEquals(0, (lookup.lookupModes() & PRIVATE));
        // cached
        assertSame(lookup, lookup(TestPojo.class));
    }

    @Test
    void testLookupWithRestrictedModes() {
        Lookup lookup = lookup(TestPojo.class, PUBLIC);
        assertSame(TestPojo.class, lookup.lookupClass());
        assertNotEquals(0, (lookup.lookupModes() & Lookup.PUBLIC));
        assertEquals(0, (lookup.lookupModes() & PRIVATE));
    }

    /**
     * The privileged lookup must be able to find the private method of the target class
     * (cross-class deep reflection).
     */
    @Test
    void testLookupFindsPrivateMethodOnTargetClass() throws Throwable {
        Lookup lookup = lookup(TestPojo.class);
        MethodHandle methodHandle = lookup.findVirtual(TestPojo.class, "hidden", methodType(String.class));
        assertEquals("hidden", (String) methodHandle.invoke(new TestPojo()));
    }

    @Test
    void testFindVirtualOnPublicMethod() throws Throwable {
        testFindVirtual("publicMethod");
    }

    @Test
    void testFindVirtualOnProtectedMethod() throws Throwable {
        testFindVirtual("protectedMethod");
    }

    @Test
    void testFindVirtualOnDefaultMethod() throws Throwable {
        testFindVirtual("defaultMethod");
    }

    @Test
    void testFindVirtualOnPrivateMethod() throws Throwable {
        testFindVirtual("privateMethod");
    }

    @Test
    void testFindVirtualOnNotFoundMethod() throws Throwable {
        assertSame(NOT_FOUND_METHOD_HANDLE, findVirtual(MethodHandleUtilsTest.class, "notFound"));
    }

    @Test
    void testFindStaticOnPublicStaticMethod() throws Throwable {
        testFindStatic("publicStaticMethod");
    }

    @Test
    void testFindStaticOnProtectedStaticMethod() throws Throwable {
        testFindStatic("protectedStaticMethod");
    }

    @Test
    void testFindStaticOnDefaultStaticMethod() throws Throwable {
        testFindStatic("defaultStaticMethod");
    }

    @Test
    void testFindStaticOnPrivateStaticMethod() throws Throwable {
        testFindStatic("privateStaticMethod");
    }

    @Test
    void testHandleInvokeExactFailure() {
        MethodHandle methodHandle = findVirtual(MethodHandleUtilsTest.class, "privateMethod");
        assertDoesNotThrow(() -> handleInvokeExactFailure(new Throwable("testing"), methodHandle));
    }

    @Test
    void testLookupKeyEquals() {
        LookupKey key = buildKey(getClass(), getModes(PUBLIC));
        assertNotEquals(key, null);
        assertNotEquals(key, this);

        assertNotEquals(key, buildKey(String.class, getModes(PUBLIC)));
        assertNotEquals(key, buildKey(getClass(), getModes(PROTECTED)));

        assertEquals(key, key);
        assertEquals(key, buildKey(getClass(), getModes(PUBLIC)));
    }

    @Test
    void testLookupKeyHashCode() {
        LookupKey key = buildKey(getClass(), getModes(PUBLIC));
        LookupKey key2 = buildKey(getClass(), getModes(PUBLIC));
        assertEquals(key.hashCode(), key2.hashCode());
    }

    private void testFindVirtual(String methodName) throws Throwable {
        MethodHandle methodHandle = findVirtual(MethodHandleUtilsTest.class, methodName);
        assertEquals(methodName, (String) methodHandle.invokeExact(this));
    }

    private void testFindStatic(String methodName) throws Throwable {
        MethodHandle methodHandle = findStatic(MethodHandleUtilsTest.class, methodName);
        assertEquals(methodName, (String) methodHandle.invokeExact());
    }

    public String publicMethod() {
        return "publicMethod";
    }

    protected String protectedMethod() {
        return "protectedMethod";
    }

    String defaultMethod() {
        return "defaultMethod";
    }

    private String privateMethod() {
        return "privateMethod";
    }

    public static String publicStaticMethod() {
        return "publicStaticMethod";
    }

    private static String protectedStaticMethod() {
        return "protectedStaticMethod";
    }

    static String defaultStaticMethod() {
        return "defaultStaticMethod";
    }

    private static String privateStaticMethod() {
        return "privateStaticMethod";
    }

    @Test
    void testInvokePrivateLookupInWithoutMethod() {
        assertNull(invokePrivateLookupIn(null, String.class));
    }

    @Test
    void testInvokePrivateLookupIn() throws Exception {
        Method method = getClass().getDeclaredMethod("availablePrivateLookupIn", Class.class, Lookup.class);
        Lookup lookup = invokePrivateLookupIn(method, TestPojo.class);
        assertSame(MethodHandleUtils.class, lookup.lookupClass());
    }

    @Test
    void testInvokePrivateLookupInOnIllegalAccessExceptionCause() throws Exception {
        Method method = getClass().getDeclaredMethod("closedPrivateLookupIn", Class.class, Lookup.class);
        assertNull(invokePrivateLookupIn(method, String.class));
    }

    @Test
    void testInvokePrivateLookupInOnTargetFailure() throws Exception {
        Method method = getClass().getDeclaredMethod("failingPrivateLookupIn", Class.class, Lookup.class);
        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> invokePrivateLookupIn(method, String.class));
        assertSame(PRIVATE_LOOKUP_FAILURE, exception.getCause());
        assertTrue(exception.getMessage().contains(String.class.getName()));
    }

    @Test
    void testInvokePrivateLookupInOnInaccessibleMethod() throws Exception {
        Method method = getClass().getDeclaredMethod("inaccessiblePrivateLookupIn", Class.class, Lookup.class);
        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> invokePrivateLookupIn(method, String.class));
        assertTrue(exception.getCause() instanceof IllegalAccessException);
    }

    @Test
    void testNewLookupFailure() {
        IllegalArgumentException cause = new IllegalArgumentException("testing");
        IllegalStateException exception = newLookupFailure(cause, String.class);
        assertSame(cause, exception.getCause());
        assertTrue(exception.getMessage().contains(String.class.getName()));
        assertTrue(exception.getMessage().contains("--add-opens java.base/java.lang.invoke=ALL-UNNAMED"));
    }

    public static Lookup availablePrivateLookupIn(Class<?> requestedClass, Lookup lookup) {
        return lookup;
    }

    public static Lookup closedPrivateLookupIn(Class<?> requestedClass, Lookup lookup) throws IllegalAccessException {
        throw new IllegalAccessException("testing");
    }

    public static Lookup failingPrivateLookupIn(Class<?> requestedClass, Lookup lookup) {
        throw PRIVATE_LOOKUP_FAILURE;
    }

    private static Lookup inaccessiblePrivateLookupIn(Class<?> requestedClass, Lookup lookup) {
        return lookup;
    }

    static class TestPojo {

        private String hidden() {
            return "hidden";
        }
    }
}
