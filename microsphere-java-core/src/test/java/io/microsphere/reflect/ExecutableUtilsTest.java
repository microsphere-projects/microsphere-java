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

import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;

import static io.microsphere.reflect.ExecutableUtils.execute;
import static io.microsphere.reflect.ExecutableUtils.matchParameterTypes;
import static io.microsphere.reflect.MethodUtils.findMethod;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link ExecutableUtils} Test
 *
 * @author <a href="mailto:mercyblitz@gmail.com">Mercy<a/>
 * @see ExecutableUtils
 * @see ReflectionTestFixture
 * @since 1.0.0
 */
class ExecutableUtilsTest {

    private static final Class<ReflectionTestFixture> testClass = ReflectionTestFixture.class;

    private static final ReflectionTestFixture test = new ReflectionTestFixture();

    @Test
    void testExecuteWithThrowableConsumerOnPublicMethod() {
        Method method = findMethod(ReflectionTestFixture.class, "publicMethod", int.class);
        execute(method, m -> {
            assertEquals("1", method.invoke(test, 1));
        });
    }

    @Test
    void testExecuteWithThrowableConsumerOnProtectedMethod() {
        Method method = findMethod(ReflectionTestFixture.class, "protectedMethod", Object[].class);
        execute(method, m -> {
            Object[] args = {1};
            Object arg = args;
            assertArrayEquals(args, (Object[]) method.invoke(test, arg));
        });
    }

    @Test
    void testExecuteWithThrowableConsumerOnPackagePrivateMethod() {
        Method method = findMethod(ReflectionTestFixture.class, "packagePrivateMethod", String.class);
        execute(method, m -> {
            assertEquals("1", method.invoke(test, "1"));
        });
    }

    @Test
    void testExecuteWithThrowableConsumerOnIllegalAccessException() {
        Method method = findMethod(ReflectionTestFixture.class, "privateMethod");
        assertThrows(IllegalStateException.class, () -> execute(method, m -> {
            assertEquals("test", method.invoke(test));
        }));
    }

    @Test
    void testExecuteWithThrowableConsumerOnInvocationTargetException() {
        Method method = findMethod(ReflectionTestFixture.class, "errorMethod");
        assertThrows(RuntimeException.class, () -> execute(method, m -> {
            method.invoke(test);
        }));
    }

    @Test
    void testExecuteWithThrowableConsumerOnIllegalArgumentException() {
        Method method = findMethod(ReflectionTestFixture.class, "protectedMethod", Object[].class);
        assertThrows(IllegalArgumentException.class, () -> execute(method, m -> {
            method.invoke(test);
        }));
    }

    @Test
    void testExecuteWithThrowableConsumerOnClassCastException() {
        Method method = findMethod(ReflectionTestFixture.class, "publicMethod", int.class);
        assertThrows(RuntimeException.class, () -> execute(method, m -> {
            assertEquals(1, (int) method.invoke(test, 1));
        }));
    }

    @Test
    void testExecuteWithThrowableSupplier() {
        Method method = findMethod(ReflectionTestFixture.class, "publicMethod", int.class);
        assertNull(execute(method, () -> null));
    }

    @Test
    void testMatchParameterTypes() {
        Method method = findMethod(ReflectionTestFixture.class, "publicMethod", int.class);
        assertTrue(matchParameterTypes(method, 1));
        assertFalse(matchParameterTypes(method, 1L));
        assertFalse(matchParameterTypes(method));

        method = findMethod(Object.class, "hashCode");
        assertTrue(matchParameterTypes(method));
    }
}
