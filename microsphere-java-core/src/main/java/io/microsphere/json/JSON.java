/*
 * Copyright (C) 2010 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package io.microsphere.json;


import io.microsphere.annotation.Nullable;

import static io.microsphere.util.ClassUtils.isNumber;
import static java.lang.Double.isInfinite;
import static java.lang.Double.isNaN;
import static java.lang.Double.parseDouble;
import static java.lang.Double.valueOf;

class JSON {

    static double checkDouble(double d) throws JSONException {
        if (isInfinite(d) || isNaN(d)) {
            throw new JSONException("Forbidden numeric value: " + d);
        }
        return d;
    }

    @Nullable
    static Boolean toBoolean(Object value) {
        if (value instanceof Boolean) {
            return (Boolean) value;
        }
        if (value instanceof String) {
            String stringValue = (String) value;
            if ("true".equalsIgnoreCase(stringValue)) {
                return true;
            }
            if ("false".equalsIgnoreCase(stringValue)) {
                return false;
            }
        }
        return null;
    }

    static Double toDouble(Object value) {
        if (value instanceof Double) {
            return (Double) value;
        }
        if (isNumber(value)) {
            return ((Number) value).doubleValue();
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

    static Integer toInteger(Object value) {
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

    static Long toLong(Object value) {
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

    static String toString(Object value) {
        if (value instanceof String) {
            return (String) value;
        }
        if (value != null) {
            return String.valueOf(value);
        }
        return null;
    }

    public static JSONException typeMismatch(Object indexOrName, Object actual, String requiredType)
            throws JSONException {
        if (actual == null) {
            return new JSONException("Value at " + indexOrName + " is null.");
        }
        return new JSONException("Value " + actual + " at " + indexOrName + " of type " + actual.getClass().getName()
                + " cannot be converted to " + requiredType);
    }

    public static JSONException typeMismatch(Object actual, String requiredType) throws JSONException {
        if (actual == null) {
            return new JSONException("Value is null.");
        }
        return new JSONException("Value " + actual + " of type " + actual.getClass().getName()
                + " cannot be converted to " + requiredType);
    }

    private JSON() {
    }
}
