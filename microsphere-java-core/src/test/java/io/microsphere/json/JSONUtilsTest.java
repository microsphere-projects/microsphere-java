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

package io.microsphere.json;

import io.microsphere.beans.ConfigurationProperty;
import io.microsphere.collection.CollectionUtils;
import io.microsphere.test.A;
import io.microsphere.test.B;
import io.microsphere.test.C;
import io.microsphere.test.D;
import io.microsphere.test.Data;
import io.microsphere.test.MultipleValueData;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Enumeration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.TimeUnit;

import static io.microsphere.JSONTestUtils.assertConfigurationPropertyJSON;
import static io.microsphere.JSONTestUtils.newConfigurationProperty;
import static io.microsphere.collection.EnumerationUtils.ofEnumeration;
import static io.microsphere.collection.Lists.ofList;
import static io.microsphere.collection.MapUtils.newHashMap;
import static io.microsphere.collection.Maps.ofMap;
import static io.microsphere.collection.QueueUtils.ofQueue;
import static io.microsphere.collection.Sets.ofSet;
import static io.microsphere.json.JSONObject.NULL;
import static io.microsphere.json.JSONUtils.append;
import static io.microsphere.json.JSONUtils.appendName;
import static io.microsphere.json.JSONUtils.convertValue;
import static io.microsphere.json.JSONUtils.determineElementClass;
import static io.microsphere.json.JSONUtils.escape;
import static io.microsphere.json.JSONUtils.isEmpty;
import static io.microsphere.json.JSONUtils.isNotEmpty;
import static io.microsphere.json.JSONUtils.isNotNull;
import static io.microsphere.json.JSONUtils.isNull;
import static io.microsphere.json.JSONUtils.isUnknownClass;
import static io.microsphere.json.JSONUtils.jsonArray;
import static io.microsphere.json.JSONUtils.jsonObject;
import static io.microsphere.json.JSONUtils.length;
import static io.microsphere.json.JSONUtils.readArray;
import static io.microsphere.json.JSONUtils.readValue;
import static io.microsphere.json.JSONUtils.readValueAsBean;
import static io.microsphere.json.JSONUtils.readValues;
import static io.microsphere.json.JSONUtils.writeBeanAsString;
import static io.microsphere.json.JSONUtils.writeValueAsString;
import static io.microsphere.util.ArrayUtils.ofArray;
import static io.microsphere.util.StringUtils.EMPTY_STRING;
import static java.lang.Boolean.FALSE;
import static java.lang.Boolean.TRUE;
import static java.lang.Byte.valueOf;
import static java.lang.Character.valueOf;
import static java.lang.System.currentTimeMillis;
import static java.lang.Void.TYPE;
import static java.util.concurrent.TimeUnit.DAYS;
import static java.util.concurrent.TimeUnit.HOURS;
import static java.util.concurrent.TimeUnit.MINUTES;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link JSONUtils} Test
 *
 * @author <a href="mailto:mercyblitz@gmail.com">Mercy</a>
 * @see JSONUtils
 * @since 1.0.0
 */
class JSONUtilsTest {

    private StringBuilder jsonBuilder;

    @BeforeEach
    void setUp() {
        this.jsonBuilder = new StringBuilder();
    }

    @Test
    void testAppendOnBoolean() {
        append(this.jsonBuilder, "name", true);
        assertEquals("\"name\":true", this.jsonBuilder.toString());
    }

    @Test
    void testAppendOnByte() {
        append(this.jsonBuilder, "name", (byte) 1);
        assertEquals("\"name\":1", this.jsonBuilder.toString());
    }

    @Test
    void testAppendOnShort() {
        append(this.jsonBuilder, "name", (short) 1);
        assertEquals("\"name\":1", this.jsonBuilder.toString());
    }

    @Test
    void testAppendOnInt() {
        append(this.jsonBuilder, "name", 1);
        assertEquals("\"name\":1", this.jsonBuilder.toString());
    }

    @Test
    void testAppendOnLong() {
        append(this.jsonBuilder, "name", 1L);
        assertEquals("\"name\":1", this.jsonBuilder.toString());
    }

    @Test
    void testAppendOnFloat() {
        append(this.jsonBuilder, "name", 1.0f);
        assertEquals("\"name\":1.0", this.jsonBuilder.toString());
    }

    @Test
    void testAppendOnDouble() {
        append(this.jsonBuilder, "name", 1.0);
        assertEquals("\"name\":1.0", this.jsonBuilder.toString());
    }

    @Test
    void testAppendOnChar() {
        append(this.jsonBuilder, "name", 'a');
        assertEquals("\"name\":\"a\"", this.jsonBuilder.toString());
    }

    @Test
    void testAppendOnBooleanObject() {
        append(this.jsonBuilder, "name", TRUE);
        assertEquals("\"name\":true", this.jsonBuilder.toString());
    }

    @Test
    void testAppendOnByteObject() {
        append(this.jsonBuilder, "name", valueOf((byte) 1));
        assertEquals("\"name\":1", this.jsonBuilder.toString());
    }

    @Test
    void testAppendOnShortObject() {
        append(this.jsonBuilder, "name", Short.valueOf((short) 1));
        assertEquals("\"name\":1", this.jsonBuilder.toString());
    }

    @Test
    void testAppendOnIntegerObject() {
        append(this.jsonBuilder, "name", Integer.valueOf(1));
        assertEquals("\"name\":1", this.jsonBuilder.toString());
    }

    @Test
    void testAppendOnLongObject() {
        append(this.jsonBuilder, "name", Long.valueOf(1L));
        assertEquals("\"name\":1", this.jsonBuilder.toString());
    }

    @Test
    void testAppendOnFloatObject() {
        append(this.jsonBuilder, "name", Float.valueOf(1.0f));
        assertEquals("\"name\":1.0", this.jsonBuilder.toString());
    }

    @Test
    void testAppendOnDoubleObject() {
        append(this.jsonBuilder, "name", Double.valueOf(1.0));
        assertEquals("\"name\":1.0", this.jsonBuilder.toString());
    }

    @Test
    void testAppendOnCharacterObject() {
        append(this.jsonBuilder, "name", valueOf('a'));
        assertEquals("\"name\":\"a\"", this.jsonBuilder.toString());
    }

    @Test
    void testAppendOnString() {
        append(this.jsonBuilder, "name", "a");
        assertEquals("\"name\":\"a\"", this.jsonBuilder.toString());
    }

    @Test
    void testAppendOnType() {
        append(this.jsonBuilder, "name", String.class);
        assertEquals("\"name\":\"java.lang.String\"", this.jsonBuilder.toString());
    }

    @Test
    void testAppendOnBooleanObjectArray() {
        append(this.jsonBuilder, "name", new Boolean[]{TRUE, FALSE});
        assertEquals("\"name\":[true,false]", this.jsonBuilder.toString());
    }

    @Test
    void testAppendOnByteObjectArray() {
        append(this.jsonBuilder, "name", new Byte[]{(byte) 1, (byte) 2});
        assertEquals("\"name\":[1,2]", this.jsonBuilder.toString());
    }

    @Test
    void testAppendOnShortObjectArray() {
        append(this.jsonBuilder, "name", new Short[]{(short) 1, (short) 2});
        assertEquals("\"name\":[1,2]", this.jsonBuilder.toString());
    }

    @Test
    void testAppendOnIntegerObjectArray() {
        append(this.jsonBuilder, "name", new Integer[]{1, 2});
        assertEquals("\"name\":[1,2]", this.jsonBuilder.toString());
    }

    @Test
    void testAppendOnLongObjectArray() {
        append(this.jsonBuilder, "name", new Long[]{1L, 2L});
        assertEquals("\"name\":[1,2]", this.jsonBuilder.toString());
    }

    @Test
    void testAppendOnFloatObjectArray() {
        append(this.jsonBuilder, "name", new Float[]{1.0f, 2.0f});
        assertEquals("\"name\":[1.0,2.0]", this.jsonBuilder.toString());
    }

    @Test
    void testAppendOnDoubleObjectArray() {
        append(this.jsonBuilder, "name", new Double[]{1.0, 2.0});
        assertEquals("\"name\":[1.0,2.0]", this.jsonBuilder.toString());
    }

    @Test
    void testAppendOnCharacterObjectArray() {
        append(this.jsonBuilder, "name", new Character[]{'a', 'b'});
        assertEquals("\"name\":[\"a\",\"b\"]", this.jsonBuilder.toString());
    }

    @Test
    void testAppendOnBooleanArray() {
        append(this.jsonBuilder, "name", new boolean[]{true, false});
        assertEquals("\"name\":[true,false]", this.jsonBuilder.toString());
    }

    @Test
    void testAppendOnByteArray() {
        append(this.jsonBuilder, "name", new byte[]{1, 2});
        assertEquals("\"name\":[1,2]", this.jsonBuilder.toString());
    }

    @Test
    void testAppendOnShortArray() {
        append(this.jsonBuilder, "name", new short[]{1, 2});
        assertEquals("\"name\":[1,2]", this.jsonBuilder.toString());
    }

    @Test
    void testAppendOnIntegerArray() {
        append(this.jsonBuilder, "name", new int[]{1, 2});
        assertEquals("\"name\":[1,2]", this.jsonBuilder.toString());
    }

    @Test
    void testAppendOnLongArray() {
        append(this.jsonBuilder, "name", new long[]{1, 2});
        assertEquals("\"name\":[1,2]", this.jsonBuilder.toString());
    }

    @Test
    void testAppendOnFloatArray() {
        append(this.jsonBuilder, "name", new float[]{1.0f, 2.0f});
        assertEquals("\"name\":[1.0,2.0]", this.jsonBuilder.toString());
    }

    @Test
    void testAppendOnDoubleArray() {
        append(this.jsonBuilder, "name", new double[]{1.0, 2.0});
        assertEquals("\"name\":[1.0,2.0]", this.jsonBuilder.toString());
    }

    @Test
    void testAppendOnCharArray() {
        append(this.jsonBuilder, "name", new char[]{'a', 'b'});
        assertEquals("\"name\":[\"a\",\"b\"]", this.jsonBuilder.toString());
    }

    @Test
    void testAppendOnStringArray() {
        append(this.jsonBuilder, "name", new String[]{"a", "b"});
        assertEquals("\"name\":[\"a\",\"b\"]", this.jsonBuilder.toString());
    }

    @Test
    void testAppendOnObjectAsArray() {
        Object value = new boolean[]{TRUE, FALSE};
        append(this.jsonBuilder, "name", value);
        assertEquals("\"name\":[true,false]", this.jsonBuilder.toString());
    }

    @Test
    void testAppendOnObjectAsMap() {
        Object value = ofMap(
                "z", true,
                "b", (byte) 1,
                "c", '2',
                "d", 3.0,
                "f", 4.0f,
                "l", 5L,
                "i", 6,
                "s", (short) 7,
                "string", "8",
                "strings", new String[]{"9", "10"}
        );
        append(this.jsonBuilder, "name", value);
        String json = this.jsonBuilder.toString();
        assertTrue(json.startsWith("\"name\":{"));
        assertTrue(json.endsWith("}"));
    }

    @Test
    void testAppendOnObjectAsIterable() {
        Object value = ofList(true, (byte) 1, '2', 3.0, 4.0f, 5L, 6, (short) 7, "8", ofArray("9", "10"));
        append(this.jsonBuilder, "name", value);
        assertEquals("\"name\":[true,1,\"2\",3.0,4.0,5,6,7,\"8\",[\"9\",\"10\"]]", this.jsonBuilder.toString());
    }

    @Test
    void testAppendOnObjectAsString() {
        Object value = "s";
        append(this.jsonBuilder, "name", value);
        assertEquals("\"name\":\"s\"", this.jsonBuilder.toString());
    }

    @Test
    void testAppendOnObjectAsInteger() {
        Object value = 1;
        append(this.jsonBuilder, "name", value);
        assertEquals("\"name\":1", this.jsonBuilder.toString());
    }

    @Test
    void testAppendOnGenericArray() {
        TimeUnit[] values = ofArray(DAYS, HOURS, MINUTES);
        append(this.jsonBuilder, "name", values);
        assertEquals("\"name\":[\"DAYS\",\"HOURS\",\"MINUTES\"]", this.jsonBuilder.toString());
    }

    @Test
    void testAppendOnTypeArray() {
        Class<?>[] classes = ofArray(String.class, Integer.class);
        append(this.jsonBuilder, "name", classes);
        assertEquals("\"name\":[\"java.lang.String\",\"java.lang.Integer\"]", this.jsonBuilder.toString());
    }

    @Test
    void testAppendName() {
        appendName(this.jsonBuilder, null);
        assertEquals(EMPTY_STRING, this.jsonBuilder.toString());

        appendName(this.jsonBuilder, "");
        assertEquals(EMPTY_STRING, this.jsonBuilder.toString());

        appendName(this.jsonBuilder, " ");
        assertEquals(EMPTY_STRING, this.jsonBuilder.toString());

        appendName(this.jsonBuilder, "name");
        assertEquals("\"name\":", this.jsonBuilder.toString());
    }

    @Test
    void testIsUnknownClass() {
        assertTrue(isUnknownClass(Void.class));

        assertFalse(isUnknownClass(String.class));
        assertFalse(isUnknownClass(TYPE));
        assertFalse(isUnknownClass(null));
    }

    @Test
    void testLengthWithJSONObject() throws JSONException {
        JSONObject jsonObject = new JSONObject();
        assertEquals(0, length(jsonObject));

        jsonObject.put("name", "Mike");
        assertEquals(1, length(jsonObject));

        jsonObject.put("age", 18);
        assertEquals(2, length(jsonObject));

        jsonObject.put("name", "John");
        assertEquals(2, length(jsonObject));
    }

    @Test
    void testLengthWithNullJSONObject() {
        assertEquals(0, length((JSONObject) null));
    }

    @Test
    void testLengthWithJSONArray() {
        JSONArray jsonArray = new JSONArray();
        assertEquals(0, length(jsonArray));

        jsonArray.put("name");
        assertEquals(1, length(jsonArray));

        jsonArray.put("age");
        assertEquals(2, length(jsonArray));

        jsonArray.put("name");
        assertEquals(3, length(jsonArray));
    }

    @Test
    void testLengthWithNullJSONArray() {
        assertEquals(0, length((JSONArray) null));
    }

    @Test
    void testIsEmptyWithJSONObject() throws JSONException {
        JSONObject jsonObject = new JSONObject();
        assertTrue(isEmpty(jsonObject));

        jsonObject.put("name", "Mike");
        assertFalse(isEmpty(jsonObject));
    }

    @Test
    void testIsEmptyWithNullJSONObject() {
        assertTrue(isEmpty((JSONObject) null));
    }

    @Test
    void testIsEmptyWithJSONArray() {
        JSONArray jsonArray = new JSONArray();
        assertTrue(isEmpty(jsonArray));

        jsonArray.put("name");
        assertFalse(isEmpty(jsonArray));
    }

    @Test
    void testIsEmptyWithNullJSONArray() {
        assertTrue(isEmpty((JSONArray) null));
    }

    @Test
    void testIsNotEmptyWithJSONObject() throws JSONException {
        JSONObject jsonObject = new JSONObject();
        assertFalse(isNotEmpty(jsonObject));

        jsonObject.put("name", "Mike");
        assertTrue(isNotEmpty(jsonObject));
    }

    @Test
    void testIsNotEmptyWithNullJSONObject() {
        assertFalse(isNotEmpty((JSONObject) null));
    }

    @Test
    void testIsNotEmptyWithJSONArray() {
        JSONArray jsonArray = new JSONArray();
        assertFalse(isNotEmpty(jsonArray));

        jsonArray.put("Mike");
        assertTrue(isNotEmpty(jsonArray));
    }

    @Test
    void testIsNotEmptyWithNullJSONArray() {
        assertFalse(isNotEmpty((JSONArray) null));
    }

    @Test
    void testIsNull() {
        assertTrue(isNull(null));
        assertTrue(isNull(NULL));

        assertFalse(isNull("null"));
    }

    @Test
    void testIsNotNull() {
        assertFalse(isNotNull(null));
        assertFalse(isNotNull(NULL));

        assertTrue(isNotNull("null"));
    }

    @Test
    void testJsonObject() throws JSONException {
        String jsonString = "{\"name\":\"John\", \"age\":30}";
        JSONObject jsonObject = jsonObject(jsonString);
        assertEquals("John", jsonObject.getString("name")); // "John"
        assertEquals(30, jsonObject.getInt("age"));         // "30"
    }

    @Test
    void testJsonObjectOnInvalidContent() {
        assertThrows(IllegalArgumentException.class, () -> jsonObject("{name}"));
    }

    @Test
    void testJsonArray() throws JSONException {
        JSONArray jsonArray = jsonArray("[1,2,3]");
        assertEquals(1, jsonArray.getInt(0));
        assertEquals(2, jsonArray.getInt(1));
        assertEquals(3, jsonArray.getInt(2));
    }

    @Test
    void testJsonArrayOnInvalidContent() {
        assertThrows(IllegalArgumentException.class, () -> jsonArray("[1,2,3"));
    }

    @Test
    void testReadValueWithMap() {
        Data data = createData();
        String json = writeValueAsString(data);
        Map<String, Object> readValue = readValue(json, Map.class);
        assertEquals(data.getName(), readValue.get("name"));
        assertEquals(data.getAge(), readValue.get("age"));
        assertEquals(data.isMale(), readValue.get("male"));
        assertEquals(data.getHeight(), readValue.get("height"));
        assertEquals(data.getWeight(), ((Double) readValue.get("weight")).floatValue());
        assertEquals(data.getBirth(), readValue.get("birth"));
        assertEquals(data.getIndex(), ((Integer) readValue.get("index")).shortValue());
        assertEquals(data.getGrade(), ((Integer) readValue.get("grade")).byteValue());
        assertEquals(String.valueOf(data.getSex()), readValue.get("sex"));
        assertEquals(data.getObject(), readValue.get("object"));
        assertArrayEquals(data.getNames(), (String[]) readValue.get("names"));
    }

    @Test
    void testReadeValueWithSimpleData() {
        Data data = createData();
        String json = writeValueAsString(data);
        Data readValue = readValue(json, Data.class);
        assertEquals(data, readValue);
    }

    @Test
    void testReadValueAsBean() {
        MultipleValueData md = new MultipleValueData();
        md.setStringList(ofList("a", "b", "c"));
        md.setIntegerSet(ofSet(1, 2, 3));
        md.setDataQueue(ofQueue(createData()));
        md.setClassEnumeration(ofEnumeration(String.class, Integer.class));
        md.setObjects(ofArray("Hello", 123, true, 45.67));
        String json = writeValueAsString(md);
        JSONObject jsonObject = jsonObject(json);
        MultipleValueData readValue = readValueAsBean(jsonObject, MultipleValueData.class);
        assertEquals(md, readValue);
    }

    @Test
    void testReadValueAsBeanOnMissingKey() {
        HashMap<String, Object> map = newHashMap();
        map.put("name", null);
        map.put("test-name", "test-value");
        JSONObject jsonObject = new JSONObject(map);
        Data dataCopy = readValueAsBean(jsonObject, Data.class);
        assertNotNull(dataCopy);
    }

    @Test
    void testReadValuesWithArray() {
        Data data = createData();
        Data[] dataArray = ofArray(data);
        String json = writeValueAsString(ofArray(data));
        Data[] dataArrayCopy = readValues(json, Data[].class, Data.class);
        assertArrayEquals(dataArray, dataArrayCopy);
        assertEquals(data, dataArray[0]);
    }

    @Test
    void testReadValuesWithList() {
        Data data = createData();
        List<Data> dataList = ofList(data);
        String json = writeValueAsString(dataList);
        List<Data> dataListCopy = readValues(json, List.class, Data.class);
        assertEquals(dataList, dataListCopy);
    }

    @Test
    void testReadValuesWithSet() {
        Data data = createData();
        Set<Data> dataSet = ofSet(data);
        String json = writeValueAsString(dataSet);
        Set<Data> dataSetCopy = readValues(json, Set.class, Data.class);
        assertEquals(dataSet, dataSetCopy);
    }

    @Test
    void testReadValuesWithQueue() {
        Data data = createData();
        Queue<Data> dataQueue = ofQueue(data);
        String json = writeValueAsString(dataQueue);
        Queue<Data> dataQueueCopy = readValues(json, Queue.class, Data.class);
        assertTrue(CollectionUtils.equals(dataQueue, dataQueueCopy));
    }

    @Test
    void testReadValuesWithEnumeration() {
        Data data = createData();
        Enumeration<Data> dataEnumeration = ofEnumeration(data);
        String json = writeValueAsString(dataEnumeration);
        Enumeration<Data> dataEnumerationCopy = readValues(json, Enumeration.class, Data.class);
        assertEquals(dataEnumeration, dataEnumerationCopy);
    }

    @Test
    void testReadValuesWithIterable() {
        Data data = createData();
        List<Data> dataList = ofList(data);
        String json = writeValueAsString(dataList);
        Iterable<Data> dataCopy = readValues(json, Iterable.class, Data.class);
        assertEquals(dataList, dataCopy);
    }

    @Test
    void testReadValuesWithUnsupportedType() {
        Data data = createData();
        List<Data> dataList = ofList(data);
        String json = writeValueAsString(dataList);
        Object dataCopy = readValues(json, Object.class, Data.class);
        assertNull(dataCopy);
    }

    @Test
    void testReadArray() {
        Data data = createData();
        Data[] dataArray = ofArray(data);
        String json = writeValueAsString(dataArray);
        Data[] dataArrayCopy = readArray(json, Data.class);
        assertArrayEquals(dataArray, dataArrayCopy);
    }

    @Test
    void testWriteValueAsStringWithJavaBean() throws JSONException {
        ConfigurationProperty configurationProperty = newConfigurationProperty();
        String json = writeValueAsString(configurationProperty);
        assertConfigurationPropertyJSON(json);
    }

    @Test
    void testWriteValueAsStringWithMap() {
        Map<String, Object> map = ofMap("key1", "value1", "key2", 2);
        String json = writeValueAsString(map);
        assertEquals(new JSONObject(map).toString(), json);
    }

    @Test
    void testWriteValueAsStringWithArray() throws JSONException {
        Object array = ofArray("value1", "value2");
        String json = writeValueAsString(array);
        assertEquals(new JSONArray(array).toString(), json);
    }

    @Test
    void testWriteValueAsStringWith() {
        String json = writeValueAsString("Hello");
        assertNull(json);
    }

    @Test
    void testWriteValueAsStringWithNull() {
        String json = writeValueAsString(null);
        assertNull(json);
    }

    @Test
    void testWriteBeanAsString() throws JSONException {
        ConfigurationProperty configurationProperty = newConfigurationProperty();
        String json = writeBeanAsString(configurationProperty);
        assertConfigurationPropertyJSON(json);
    }

    @Test
    void testConvertValueWithNullValue() {
        assertNull(convertValue(null, String.class));
        assertNull(convertValue(NULL, String.class));
    }

    @Test
    void testDetermineElementClassWithSameTypeElements() {
        JSONArray jsonArray = new JSONArray();
        jsonArray.put("1");
        jsonArray.put("2");

        Class<?> elementClass = determineElementClass(jsonArray);
        assertSame(String.class, elementClass);
    }

    @Test
    void testDetermineElementClassWithDifferentTypeElements() {
        JSONArray jsonArray = new JSONArray();
        jsonArray.put("1");
        jsonArray.put("2");
        jsonArray.put(3);
        Class<?> elementClass = determineElementClass(jsonArray);
        assertSame(Object.class, elementClass);
    }

    @Test
    void testDetermineElementClassWithHierarchicalTypeElements() {
        JSONArray jsonArray = new JSONArray();
        jsonArray.put(new D());
        Class<?> elementClass = determineElementClass(jsonArray);
        assertSame(D.class, elementClass);

        jsonArray.put(new B());
        elementClass = determineElementClass(jsonArray);
        assertSame(B.class, elementClass);

        jsonArray.put(new C());
        elementClass = determineElementClass(jsonArray);
        assertSame(B.class, elementClass);

        jsonArray.put(new A());
        elementClass = determineElementClass(jsonArray);
        assertSame(A.class, elementClass);

        jsonArray.put(new Object());
        elementClass = determineElementClass(jsonArray);
        assertSame(Object.class, elementClass);
    }

    @Test
    void testDetermineElementClassWithoutElement() {
        JSONArray jsonArray = new JSONArray();
        Class<?> elementClass = determineElementClass(jsonArray);
        assertSame(Object.class, elementClass);
    }

    @Test
    void testEscape() {
        assertEquals("Hello\\nWorld", escape("Hello\nWorld"));
        assertEquals("Quote: \\\"Hello\\\"", escape("Quote: \"Hello\""));
    }

    @Test
    void testEscapeWithNull() {
        assertNull(escape(null));
    }

    @Test
    void testEscapeWithEmptyString() {
        assertEquals(EMPTY_STRING, escape(EMPTY_STRING));
    }

    @Test
    void testEscapeWithNormalString() {
        String result = escape("hello world");
        assertEquals("hello world", result);
    }

    @Test
    void testEscapeWithNonAsciiString() {
        assertEquals("你好é", escape("你好é"));
    }

    @Test
    void testEscapeAtFirstCharacter() {
        assertEquals("\\n", escape("\n"));
    }

    @Test
    void testEscapeWithNewline() {
        String result = escape("hello\nworld");
        assertEquals("hello\\nworld", result);
    }

    @Test
    void testEscapeWithCarriageReturn() {
        String result = escape("hello\rworld");
        assertEquals("hello\\rworld", result);
    }

    @Test
    void testEscapeWithTab() {
        String result = escape("hello\tworld");
        assertEquals("hello\\tworld", result);
    }

    @Test
    void testEscapeWithDoubleQuote() {
        String result = escape("say \"hello\"");
        assertEquals("say \\\"hello\\\"", result);
    }

    @Test
    void testEscapeWithBackslash() {
        String result = escape("path\\to\\file");
        assertEquals("path\\\\to\\\\file", result);
    }

    @Test
    void testEscapeWithU2028() {
        String result = escape("line\u2028break");
        assertEquals("line\\u2028break", result);
    }

    @Test
    void testEscapeWithU2029() {
        String result = escape("line\u2029break");
        assertEquals("line\\u2029break", result);
    }

    @Test
    void testEscapeWithMultipleEscapes() {
        String input = "a\"b\\c\nd\te\u2028f\u2029g";
        String expected = "a\\\"b\\\\c\\nd\\te\\u2028f\\u2029g";
        String result = escape(input);
        assertEquals(expected, result);
    }

    Data createData() {
        Data data = new Data();
        data.setName("Mercy");
        data.setAge(18);
        data.setMale(true);
        data.setHeight(1.78);
        data.setWeight(68.5f);
        data.setBirth(currentTimeMillis());
        data.setIndex((short) 1);
        data.setGrade((byte) 1);
        data.setSex('M');
        data.setObject("Testing");
        data.setNames(new String[]{"Mercy", "Mercy"});
        return data;
    }

}
