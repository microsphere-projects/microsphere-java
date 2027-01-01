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
package io.microsphere.io.serializer;

import io.microsphere.annotation.ConfigurationProperty;
import io.microsphere.io.FastByteArrayInputStream;
import io.microsphere.io.FastByteArrayOutputStream;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

import static io.microsphere.annotation.ConfigurationProperty.SYSTEM_PROPERTIES_SOURCE;
import static io.microsphere.collection.ListUtils.newArrayList;
import static io.microsphere.reflect.FieldUtils.findField;
import static io.microsphere.reflect.MethodUtils.findMethod;
import static io.microsphere.reflect.MethodUtils.invokeMethod;
import static java.lang.System.identityHashCode;
import static java.lang.reflect.Proxy.newProxyInstance;
import static java.util.Arrays.asList;
import static java.util.Objects.hash;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * {@link ObjectInputFilterUtils} Test
 *
 * @author <a href="mailto:mercyblitz@gmail.com">Mercy</a>
 * @see ObjectInputFilterUtils
 * @since 1.0.0
 */
class ObjectInputFilterUtilsTest {

    private static byte[] serialize(Object value) throws IOException {
        try (ByteArrayOutputStream bos = new FastByteArrayOutputStream();
             ObjectOutputStream oos = new ObjectOutputStream(bos)) {
            oos.writeObject(value);
            oos.flush();
            return bos.toByteArray();
        }
    }

    private static Object deserialize(byte[] bytes, java.util.function.Predicate<Class<?>> classFilter) throws IOException {
        try (ByteArrayInputStream bis = new FastByteArrayInputStream(bytes);
             ObjectInputStream ois = new ObjectInputStream(bis)) {
            ObjectInputFilterUtils.setFilter(ois, classFilter);
            return ois.readObject();
        } catch (ClassNotFoundException e) {
            throw new IOException(e);
        }
    }

    @Test
    void testSupportDetectionIsConsistent() {
        assertEquals(ObjectInputFilterUtils.isSupported(), ObjectInputFilterUtils.getFilterClassName() != null);
        if (ObjectInputFilterUtils.isSupported()) {
            String name = ObjectInputFilterUtils.getFilterClassName();
            assertTrue(ObjectInputFilterUtils.JAVA_IO_OBJECT_INPUT_FILTER_CLASS_NAME.equals(name)
                    || ObjectInputFilterUtils.SUN_MISC_OBJECT_INPUT_FILTER_CLASS_NAME.equals(name));
        }
    }

    @Test
    void testNestedType() {
        assertSame(Payload.class, ObjectInputFilterUtils.nestedType(getClass(), "Payload"));
        assertNull(ObjectInputFilterUtils.nestedType(getClass(), "Missing"));
    }

    @Test
    void testEnumConstant() {
        assertSame(TimeUnit.DAYS, ObjectInputFilterUtils.enumConstant(TimeUnit.class, "DAYS"));
        assertNull(ObjectInputFilterUtils.enumConstant(TimeUnit.class, "MISSING"));
        assertNull(ObjectInputFilterUtils.enumConstant(String.class, "DAYS"));
        assertNull(ObjectInputFilterUtils.enumConstant(null, "DAYS"));
    }

    @Test
    void testFilterProxyClassLoader() {
        assertSame(ObjectInputFilterUtils.class.getClassLoader(), ObjectInputFilterUtils.filterProxyClassLoader(Object.class));
        assertSame(getClass().getClassLoader(), ObjectInputFilterUtils.filterProxyClassLoader(getClass()));
    }

    @Test
    void testInvokeFilterMethod() throws Exception {
        assumeTrue(ObjectInputFilterUtils.isSupported(), "ObjectInputFilter not supported on this runtime");
        Object proxy = new Object();

        assertEquals(identityHashCode(proxy), ObjectInputFilterUtils.invokeFilterMethod(
                proxy, Object.class.getMethod("hashCode"), null, null));
        assertTrue((Boolean) ObjectInputFilterUtils.invokeFilterMethod(
                proxy, Object.class.getMethod("equals", Object.class), new Object[]{proxy}, null));
        assertFalse((Boolean) ObjectInputFilterUtils.invokeFilterMethod(
                proxy, Object.class.getMethod("equals", Object.class), new Object[]{this}, null));
        assertEquals("MicrosphereObjectInputFilter[" + ObjectInputFilterUtils.getFilterClassName() + "]",
                ObjectInputFilterUtils.invokeFilterMethod(proxy, Object.class.getMethod("toString"), null, null));
        assertNull(ObjectInputFilterUtils.invokeFilterMethod(
                proxy, Object.class.getDeclaredMethod("wait"), null, null));

        Method noArgsCheckInput = FilterOperations.class.getDeclaredMethod("checkInput");
        assertNull(ObjectInputFilterUtils.invokeFilterMethod(proxy, noArgsCheckInput, null, null));
        Method oneArgCheckInput = FilterOperations.class.getDeclaredMethod("checkInput", Object.class);
        assertNull(ObjectInputFilterUtils.invokeFilterMethod(proxy, oneArgCheckInput, new Object[0], null));
        assertNull(ObjectInputFilterUtils.invokeFilterMethod(
                proxy, FilterOperations.class.getDeclaredMethod("other"), null, null));
    }

    @Test
    void testCheckInputWithFilterInfo() {
        assumeTrue(ObjectInputFilterUtils.isSupported(), "ObjectInputFilter not supported on this runtime");
        Class<?> filterInfoClass = ObjectInputFilterUtils.nestedType(ObjectInputFilterUtils.FILTER_CLASS, "FilterInfo");
        Object filterInfo = newFilterInfo(filterInfoClass, false);
        assertSame(ObjectInputFilterUtils.STATUS_UNDECIDED, ObjectInputFilterUtils.checkInput(filterInfo, null));

        Object brokenFilterInfo = newFilterInfo(filterInfoClass, true);
        assertSame(ObjectInputFilterUtils.STATUS_UNDECIDED, ObjectInputFilterUtils.checkInput(brokenFilterInfo, null));
    }

    @Test
    void testSetFilterOnNullStreamIsNoOp() {
        assertDoesNotThrow(() -> ObjectInputFilterUtils.setFilter(null));
        assertDoesNotThrow(() -> ObjectInputFilterUtils.setFilter(null, c -> true));
    }

    @Test
    void testInstalledFilterObjectMethods() throws Exception {
        assumeTrue(ObjectInputFilterUtils.isSupported(), "ObjectInputFilter not supported on this runtime");
        Method getFilterMethod = findMethod(ObjectInputStream.class, "getObjectInputFilter");
        assumeTrue(getFilterMethod != null, "ObjectInputStream filter getter is unavailable");

        try (ObjectInputStream ois = new ObjectInputStream(new FastByteArrayInputStream(serialize("Test")))) {
            ObjectInputFilterUtils.setFilter(ois);
            Object filter = invokeMethod(ois, getFilterMethod);
            assertNotNull(filter);
            assertEquals(identityHashCode(filter), filter.hashCode());
            assertTrue(filter.equals(filter));
            assertFalse(filter.equals(new Object()));
            assertEquals("MicrosphereObjectInputFilter[" + ObjectInputFilterUtils.getFilterClassName() + "]",
                    filter.toString());
        }
    }

    @Test
    void testSetFilterOnAlreadyFilteredStream() throws Exception {
        assumeTrue(ObjectInputFilterUtils.isSupported(), "ObjectInputFilter not supported on this runtime");
        try (ObjectInputStream ois = new ObjectInputStream(new FastByteArrayInputStream(serialize("Test")))) {
            ObjectInputFilterUtils.setFilter(ois);
            assertDoesNotThrow(() -> ObjectInputFilterUtils.setFilter(ois));
        }
    }

    @Test
    void testLegitimatePayloadsRoundTripWithDefaultFilter() throws Exception {
        DefaultDeserializer deserializer = new DefaultDeserializer();

        assertEquals("Test", deserializer.deserialize(serialize("Test")));
        assertEquals(Integer.valueOf(1), deserializer.deserialize(serialize(1)));
        assertArrayEquals(new int[]{1, 2, 3}, (int[]) deserializer.deserialize(serialize(new int[]{1, 2, 3})));

        List<String> list = newArrayList(asList("a", "b"));
        assertEquals(list, deserializer.deserialize(serialize(list)));

        Payload payload = new Payload("name", 42);
        assertEquals(payload, deserializer.deserialize(serialize(payload)));
    }

    @Test
    void testCustomAllowListPermitsListedAndRejectsUnlisted() throws Exception {
        assumeTrue(ObjectInputFilterUtils.isSupported(), "ObjectInputFilter not supported on this runtime");

        byte[] stringBytes = serialize("allowed");
        byte[] integerBytes = serialize(123);

        // Allow only String
        assertEquals("allowed", deserialize(stringBytes, c -> c == String.class));
        assertThrows(IOException.class, () -> deserialize(integerBytes, c -> c == String.class));
    }

    @Test
    void testDefaultDenyListRejectsGadgetPackage() throws Exception {
        assumeTrue(ObjectInputFilterUtils.isSupported(), "ObjectInputFilter not supported on this runtime");

        assertTrue(ObjectInputFilterUtils.isDenied(bsh.SerializableGadgetStub.class));
        assertTrue(ObjectInputFilterUtils.isDenied(Class.forName("com.sun.rowset.JdbcRowSetImpl")));
        byte[] bytes = serialize(new bsh.SerializableGadgetStub());
        assertThrows(IOException.class, () -> deserialize(bytes, null));
    }

    @Test
    void testIsDeniedForBenignTypes() {
        assertFalse(ObjectInputFilterUtils.isDenied(null));
        assertFalse(ObjectInputFilterUtils.isDenied(String.class));
        assertFalse(ObjectInputFilterUtils.isDenied(Integer.class));
        assertFalse(ObjectInputFilterUtils.isDenied(ArrayList.class));
        assertFalse(ObjectInputFilterUtils.isDenied(Payload.class));
    }

    @Test
    void testDepthLimitRejectsDeepNesting() throws Exception {
        assumeTrue(ObjectInputFilterUtils.isSupported(), "ObjectInputFilter not supported on this runtime");

        Object nested = new int[0];
        for (int i = 0; i <= ObjectInputFilterUtils.MAX_DEPTH + 1; i++) {
            nested = new Object[]{nested};
        }
        byte[] bytes = serialize(nested);
        assertThrows(IOException.class, () -> deserialize(bytes, null));
    }

    @Test
    void testArrayLimitRejectsOversizedArray() throws Exception {
        assumeTrue(ObjectInputFilterUtils.isSupported(), "ObjectInputFilter not supported on this runtime");

        int[] oversized = new int[(int) ObjectInputFilterUtils.MAX_ARRAY + 1];
        byte[] bytes = serialize(oversized);
        assertThrows(IOException.class, () -> deserialize(bytes, null));
    }

    @Test
    void testExceedsResourceLimits() {
        assertFalse(ObjectInputFilterUtils.exceedsResourceLimits(
                ObjectInputFilterUtils.MAX_DEPTH, ObjectInputFilterUtils.MAX_ARRAY,
                ObjectInputFilterUtils.MAX_REFERENCES, ObjectInputFilterUtils.MAX_BYTES));
        assertTrue(ObjectInputFilterUtils.exceedsResourceLimits(
                ObjectInputFilterUtils.MAX_DEPTH + 1, 0, 0, 0));
        assertTrue(ObjectInputFilterUtils.exceedsResourceLimits(
                0, ObjectInputFilterUtils.MAX_ARRAY + 1, 0, 0));
        assertTrue(ObjectInputFilterUtils.exceedsResourceLimits(
                0, 0, ObjectInputFilterUtils.MAX_REFERENCES + 1, 0));
        assertTrue(ObjectInputFilterUtils.exceedsResourceLimits(
                0, 0, 0, ObjectInputFilterUtils.MAX_BYTES + 1));
    }

    @Test
    void testCheckClass() {
        assertSame(ObjectInputFilterUtils.STATUS_UNDECIDED, ObjectInputFilterUtils.checkClass(null, null));
        assertSame(ObjectInputFilterUtils.STATUS_UNDECIDED, ObjectInputFilterUtils.checkClass(int.class, null));
        assertSame(ObjectInputFilterUtils.STATUS_UNDECIDED, ObjectInputFilterUtils.checkClass(int[][].class, null));
        assertSame(ObjectInputFilterUtils.STATUS_UNDECIDED, ObjectInputFilterUtils.checkClass(String[][].class, null));
        assertSame(ObjectInputFilterUtils.STATUS_REJECTED,
                ObjectInputFilterUtils.checkClass(bsh.SerializableGadgetStub[].class, null));
        assertSame(ObjectInputFilterUtils.STATUS_ALLOWED,
                ObjectInputFilterUtils.checkClass(String[][].class, type -> type == String.class));
        assertSame(ObjectInputFilterUtils.STATUS_REJECTED,
                ObjectInputFilterUtils.checkClass(String.class, type -> false));
    }

    @Test
    void testParseLongProperty() {
        assertEquals(7L, ObjectInputFilterUtils.parseLongProperty(null, 7L));
        assertEquals(7L, ObjectInputFilterUtils.parseLongProperty("", 7L));
        assertEquals(7L, ObjectInputFilterUtils.parseLongProperty("  ", 7L));
        assertEquals(42L, ObjectInputFilterUtils.parseLongProperty(" 42 ", 7L));
        assertEquals(7L, ObjectInputFilterUtils.parseLongProperty("not-a-number", 7L));
    }

    @Test
    void testClampDepth() {
        // In-range values pass through unchanged
        assertEquals(512, ObjectInputFilterUtils.clampDepth(512L));
        assertEquals(1, ObjectInputFilterUtils.clampDepth(1L));
        assertEquals(Integer.MAX_VALUE, ObjectInputFilterUtils.clampDepth(Integer.MAX_VALUE));

        // Non-positive values are normalized to 1 instead of rejecting every deserialization
        assertEquals(1, ObjectInputFilterUtils.clampDepth(0L));
        assertEquals(1, ObjectInputFilterUtils.clampDepth(-1L));
        assertEquals(1, ObjectInputFilterUtils.clampDepth(Long.MIN_VALUE));

        // Values above Integer.MAX_VALUE are clamped instead of silently overflowing
        // (4294967296L would narrow to 0 with a plain (int) cast)
        assertEquals(Integer.MAX_VALUE, ObjectInputFilterUtils.clampDepth(Integer.MAX_VALUE + 1L));
        assertEquals(Integer.MAX_VALUE, ObjectInputFilterUtils.clampDepth(4294967296L));
        assertEquals(Integer.MAX_VALUE, ObjectInputFilterUtils.clampDepth(Long.MAX_VALUE));
    }

    @Test
    void testMaxDepthAlwaysInSaneRange() {
        assertTrue(ObjectInputFilterUtils.MAX_DEPTH >= 1,
                "MAX_DEPTH must stay positive regardless of the configured property value");
    }

    @Test
    void testConfigurationPropertyAnnotations() {
        assertConfigurationProperty("MAX_DEPTH_PROPERTY_KEY", int.class, ObjectInputFilterUtils.DEFAULT_MAX_DEPTH_PROPERTY_VALUE);
        assertConfigurationProperty("MAX_ARRAY_PROPERTY_KEY", long.class, ObjectInputFilterUtils.DEFAULT_MAX_ARRAY_PROPERTY_VALUE);
        assertConfigurationProperty("MAX_REFERENCES_PROPERTY_KEY", long.class, ObjectInputFilterUtils.DEFAULT_MAX_REFERENCES_PROPERTY_VALUE);
        assertConfigurationProperty("MAX_BYTES_PROPERTY_KEY", long.class, ObjectInputFilterUtils.DEFAULT_MAX_BYTES_PROPERTY_VALUE);
    }

    private static void assertConfigurationProperty(String fieldName, Class<?> type, String defaultValue) {
        ConfigurationProperty annotation = findField(ObjectInputFilterUtils.class, fieldName)
                .getAnnotation(ConfigurationProperty.class);
        assertNotNull(annotation, fieldName + " must be annotated with @ConfigurationProperty");
        assertEquals(type, annotation.type());
        assertEquals(defaultValue, annotation.defaultValue());
        assertArrayEquals(new String[]{SYSTEM_PROPERTIES_SOURCE}, annotation.source());
    }

    private Object newFilterInfo(Class<?> filterInfoClass, boolean failing) {
        return newProxyInstance(getClass().getClassLoader(), new Class[]{filterInfoClass}, (proxy, method, args) -> {
            if (failing) {
                throw new IllegalStateException("testing");
            }
            if ("serialClass".equals(method.getName())) {
                return null;
            }
            return 0L;
        });
    }

    interface FilterOperations {

        Object checkInput();

        Object checkInput(Object filterInfo);

        Object other();
    }

    /**
     * A benign serializable payload used to verify legitimate round-trips are unaffected.
     */
    static class Payload implements Serializable {

        private static final long serialVersionUID = 1L;

        private final String name;
        private final int value;

        Payload(String name, int value) {
            this.name = name;
            this.value = value;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof Payload)) return false;
            Payload payload = (Payload) o;
            return value == payload.value && Objects.equals(name, payload.name);
        }

        @Override
        public int hashCode() {
            return hash(name, value);
        }
    }
}
