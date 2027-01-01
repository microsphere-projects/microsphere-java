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
package io.microsphere.lang.function;

import org.junit.jupiter.api.Test;

import java.util.function.Function;

import static io.microsphere.lang.function.ThrowableSupplier.execute;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * {@link ThrowableSupplier} Test
 *
 * @since 1.0.0
 */
class ThrowableSupplierTest {

    private static final ThrowableSupplier<String> supplier = () -> "Hello,World";

    private static final ThrowableSupplier<String> exceptionalSupplier = () -> {
        throw new Exception("Hello,World");
    };

    @Test
    void testExecute() {
        assertEquals("Hello,World", supplier.execute());
        assertThrows(RuntimeException.class, exceptionalSupplier::execute);
        assertThrows(RuntimeException.class, () -> execute(exceptionalSupplier), "Hello,World");
    }

    @Test
    void testExecuteWithExceptionHandler() {
        assertEquals("Hello,World", execute(supplier, e -> "default"));
        assertEquals("default", exceptionalSupplier.execute(e -> "default"));
        assertEquals("default", execute(exceptionalSupplier, e -> "default"));
    }

    @Test
    void testExecuteOnNullArguments() {
        assertThrows(IllegalArgumentException.class, () -> supplier.execute((Function<Throwable, String>) null));
        assertThrows(IllegalArgumentException.class, () -> execute(null, e -> "default"));
        assertThrows(IllegalArgumentException.class, () -> execute(supplier, null));
    }
}
