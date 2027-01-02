/*
 * Licensed to the Apache Software Foundation (ASF) under one
 * or more contributor license agreements.  See the NOTICE file distributed with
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

package io.microsphere.util;

import org.junit.jupiter.api.Test;

import static io.microsphere.util.NumberUtils.toDouble;
import static io.microsphere.util.NumberUtils.toFloat;
import static io.microsphere.util.NumberUtils.toInteger;
import static io.microsphere.util.NumberUtils.toLong;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

/**
 * {@link NumberUtils} Test
 *
 * @author <a href="mailto:mercyblitz@gmail.com">Mercy</a>
 * @see NumberUtils
 * @since 1.0.0
 */
class NumberUtilsTest {

    @Test
    void testToInteger() {
        assertNull(toInteger(null));

        Integer integer = 127;
        assertSame(integer, toInteger(integer));

        assertEquals(Integer.valueOf(127), toInteger(127L));
        assertEquals(Integer.valueOf(1), toInteger(1.5D));
        assertEquals(Integer.valueOf(2), toInteger(2.5F));

        assertEquals(Integer.valueOf(123), toInteger("123"));
        assertEquals(Integer.valueOf(1), toInteger("1.5"));
        assertEquals(Integer.valueOf(100), toInteger("1e2"));
        assertNull(toInteger("abc"));

        assertNull(toInteger(Boolean.TRUE));
    }

    @Test
    void testToLong() {
        assertNull(toLong(null));

        Long longValue = 127L;
        assertSame(longValue, toLong(longValue));

        assertEquals(Long.valueOf(127), toLong(127));
        assertEquals(Long.valueOf(1), toLong(1.5D));
        assertEquals(Long.valueOf(2), toLong(2.5F));

        assertEquals(Long.valueOf(123), toLong("123"));
        assertEquals(Long.valueOf(1), toLong("1.5"));
        assertEquals(Long.valueOf(100), toLong("1e2"));
        assertNull(toLong("abc"));

        assertNull(toLong(Boolean.TRUE));
    }

    @Test
    void testToFloat() {
        assertNull(toFloat(null));

        Float floatValue = 1.5F;
        assertSame(floatValue, toFloat(floatValue));

        assertEquals(Float.valueOf(1.5F), toFloat(1.5D));
        assertEquals(Float.valueOf(127.0F), toFloat(127));

        assertEquals(Float.valueOf(1.5F), toFloat("1.5"));
        assertNull(toFloat("abc"));

        assertNull(toFloat(Boolean.TRUE));
    }

    @Test
    void testToDouble() {
        assertNull(toDouble(null));

        Double doubleValue = 1.5D;
        assertSame(doubleValue, toDouble(doubleValue));

        assertEquals(Double.valueOf(1.5), toDouble(1.5F));
        assertEquals(Double.valueOf(127.0), toDouble(127));

        assertEquals(Double.valueOf(1.5), toDouble("1.5"));
        assertEquals(Double.valueOf(100.0), toDouble("1e2"));
        assertNull(toDouble("abc"));

        assertNull(toDouble(Boolean.TRUE));
    }
}
