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

import io.microsphere.annotation.Nullable;

import static io.microsphere.util.ClassUtils.isNumber;
import static java.lang.Double.parseDouble;
import static java.lang.Float.valueOf;

/**
 * The utilities class for {@link Number}
 *
 * @author <a href="mailto:mercyblitz@gmail.com">Mercy</a>
 * @see Number
 * @see Integer
 * @see Long
 * @see Float
 * @see Double
 * @since 1.0.0
 */
public abstract class NumberUtils implements Utils {

    /**
     * Converts the given value to an {@link Integer}, accepting the following cases in order:
     * <ul>
     *     <li>The value is an {@code Integer}, returns it directly</li>
     *     <li>The value is a {@link Number}, returns its {@link Number#intValue()}</li>
     *     <li>The value is a {@link String}, parses it as a decimal number and truncates
     *     the fractional part, e.g. {@code "1.5"} to {@code 1}</li>
     * </ul>
     *
     * <h4>Example Usage</h4>
     * <pre>{@code
     *     Integer i = NumberUtils.toInteger(123);       // 123
     *     Integer j = NumberUtils.toInteger(1.5D);      // 1
     *     Integer k = NumberUtils.toInteger("1.5");     // 1
     *     Integer m = NumberUtils.toInteger("abc");     // null
     *     Integer n = NumberUtils.toInteger(null);      // null
     * }</pre>
     *
     * @param value the value to convert, may be {@code null}
     * @return the converted {@link Integer}, or {@code null} if the value can't be converted
     * @see Integer
     */
    @Nullable
    public static Integer toInteger(@Nullable Object value) {
        if (value instanceof Integer) {
            return (Integer) value;
        }
        if (isNumber(value)) {
            return ((Number) value).intValue();
        }
        if (value instanceof String) {
            try {
                return (int) parseDouble((String) value);
            } catch (NumberFormatException ignored) {
                // Not a valid number; fall through and return null
            }
        }
        return null;
    }

    /**
     * Converts the given value to a {@link Long}, accepting the following cases in order:
     * <ul>
     *     <li>The value is a {@code Long}, returns it directly</li>
     *     <li>The value is a {@link Number}, returns its {@link Number#longValue()}</li>
     *     <li>The value is a {@link String}, parses it as a decimal number and truncates
     *     the fractional part, e.g. {@code "1.5"} to {@code 1L}</li>
     * </ul>
     *
     * <h4>Example Usage</h4>
     * <pre>{@code
     *     Long a = NumberUtils.toLong(123L);        // 123L
     *     Long b = NumberUtils.toLong(1.5D);        // 1L
     *     Long c = NumberUtils.toLong("1.5");       // 1L
     *     Long d = NumberUtils.toLong("abc");      // null
     *     Long e = NumberUtils.toLong(null);       // null
     * }</pre>
     *
     * @param value the value to convert, may be {@code null}
     * @return the converted {@link Long}, or {@code null} if the value can't be converted
     * @see Long
     */
    @Nullable
    public static Long toLong(@Nullable Object value) {
        if (value instanceof Long) {
            return (Long) value;
        }
        if (isNumber(value)) {
            return ((Number) value).longValue();
        }
        if (value instanceof String) {
            try {
                return (long) parseDouble((String) value);
            } catch (NumberFormatException ignored) {
                // Not a valid number; fall through and return null
            }
        }
        return null;
    }

    /**
     * Converts the given value to a {@link Float}, accepting the following cases in order:
     * <ul>
     *     <li>The value is a {@code Float}, returns it directly</li>
     *     <li>The value is a {@link Number}, returns its {@link Number#floatValue()}</li>
     *     <li>The value is a {@link String}, parses it as a decimal number,
     *     e.g. {@code "1.5"} to {@code 1.5F}</li>
     * </ul>
     *
     * <h4>Example Usage</h4>
     * <pre>{@code
     *     Float a = NumberUtils.toFloat(1.5F);      // 1.5F
     *     Float b = NumberUtils.toFloat(1.5D);      // 1.5F
     *     Float c = NumberUtils.toFloat("1.5");     // 1.5F
     *     Float d = NumberUtils.toFloat("abc");     // null
     *     Float e = NumberUtils.toFloat(null);      // null
     * }</pre>
     *
     * @param value the value to convert, may be {@code null}
     * @return the converted {@link Float}, or {@code null} if the value can't be converted
     * @see Float
     */
    @Nullable
    public static Float toFloat(@Nullable Object value) {
        if (value instanceof Float) {
            return (Float) value;
        }
        if (isNumber(value)) {
            return ((Number) value).floatValue();
        }
        if (value instanceof String) {
            try {
                return valueOf((String) value);
            } catch (NumberFormatException ignored) {
                // Not a valid number; fall through and return null
            }
        }
        return null;
    }

    /**
     * Converts the given value to a {@link Double}, accepting the following cases in order:
     * <ul>
     *     <li>The value is a {@code Double}, returns it directly</li>
     *     <li>The value is a {@link Number}, returns its {@link Number#doubleValue()}</li>
     *     <li>The value is a {@link String}, parses it as a decimal number,
     *     e.g. {@code "1.5"} to {@code 1.5D}</li>
     * </ul>
     *
     * <h4>Example Usage</h4>
     * <pre>{@code
     *     Double a = NumberUtils.toDouble(1.5D);      // 1.5D
     *     Double b = NumberUtils.toDouble(1.5F);      // 1.5D
     *     Double c = NumberUtils.toDouble("1.5");     // 1.5D
     *     Double d = NumberUtils.toDouble("abc");     // null
     *     Double e = NumberUtils.toDouble(null);      // null
     * }</pre>
     *
     * @param value the value to convert, may be {@code null}
     * @return the converted {@link Double}, or {@code null} if the value can't be converted
     * @see Double
     */
    @Nullable
    public static Double toDouble(@Nullable Object value) {
        if (value instanceof Double) {
            return (Double) value;
        }
        if (isNumber(value)) {
            return ((Number) value).doubleValue();
        }
        if (value instanceof String) {
            try {
                return parseDouble((String) value);
            } catch (NumberFormatException ignored) {
                // Not a valid number; fall through and return null
            }
        }
        return null;
    }

    private NumberUtils() {
    }
}
