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

import org.junit.jupiter.api.Test;

import java.io.IOException;

import static io.microsphere.io.serializer.BooleanSerializer.BOOLEAN_SERIALIZER;
import static java.lang.Boolean.FALSE;
import static java.lang.Boolean.TRUE;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link BooleanSerializer} Test
 *
 * @author <a href="mailto:mercyblitz@gmail.com">Mercy</a>
 * @see BooleanSerializer
 * @since 1.0.0
 */
class BooleanSerializerTest extends AbstractSerializerTest<Boolean> {

    @Override
    protected AbstractSerializer<Boolean> getSerializer() {
        return BOOLEAN_SERIALIZER;
    }

    @Override
    protected Boolean getValue() {
        return FALSE;
    }

    @Test
    void testTrueValue() throws IOException {
        byte[] bytes = BOOLEAN_SERIALIZER.serialize(TRUE);
        assertArrayEquals(new byte[]{1}, bytes);
        assertTrue(BOOLEAN_SERIALIZER.deserialize(bytes));
    }

    @Test
    void testDeserializeWithMismatchedBytesLength() throws IOException {
        assertNull(BOOLEAN_SERIALIZER.deserialize(new byte[2]));
    }

}
