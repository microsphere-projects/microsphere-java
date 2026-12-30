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

import io.microsphere.annotation.Nullable;
import io.microsphere.io.FastByteArrayInputStream;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.Serializable;
import java.util.function.Predicate;

import static io.microsphere.util.ArrayUtils.isEmpty;

/**
 * Default implementation of the {@link Deserializer} interface using Java's built-in serialization mechanism.
 *
 * <p>This class provides a default way to deserialize objects from byte arrays, leveraging
 * standard Java serialization via {@link ObjectInputStream}. The deserialization process
 * ensures that the input byte array is not empty before attempting to reconstruct the object.
 *
 * <p>To mitigate unsafe deserialization (CWE-502), an {@code ObjectInputFilter} is installed on the
 * stream whenever the runtime supports it (Java 9+ or Java 8u121+); see {@link ObjectInputFilterUtils}.
 * By default a gadget deny-list plus resource limits are applied. A custom allow-list can be supplied
 * through {@link #DefaultDeserializer(Predicate)}. On runtimes without filter support the original
 * (unfiltered) behavior is preserved.
 *
 * <h2>Example Usage</h2>
 * <pre>{@code
 * byte[] serializedData = ...; // previously serialized data
 * DefaultDeserializer deserializer = DefaultDeserializer.DEFAULT_DESERIALIZER;
 * try {
 *     Object deserialized = deserializer.deserialize(serializedData);
 * } catch (IOException e) {
 *     e.printStackTrace();
 * }
 * }</pre>
 *
 * @author <a href="mailto:mercyblitz@gmail.com">Mercy</a>
 * @see Deserializer
 * @see ObjectInputStream
 * @see ObjectInputFilterUtils
 * @see Serializable
 * @since 1.0.0
 */
public class DefaultDeserializer implements Deserializer<Object> {

    public static final DefaultDeserializer DEFAULT_DESERIALIZER = new DefaultDeserializer();

    private final Predicate<Class<?>> classFilter;

    /**
     * Create a deserializer applying the default protective filter (gadget deny-list + resource limits)
     * when the runtime supports {@code ObjectInputFilter}.
     */
    public DefaultDeserializer() {
        this(null);
    }

    /**
     * Create a deserializer with a custom class allow-list.
     *
     * @param classFilter a predicate returning {@code true} to permit a class during deserialization;
     *                    {@code null} selects the default gadget deny-list. Resource limits always apply
     *                    when the runtime supports {@code ObjectInputFilter}.
     */
    public DefaultDeserializer(@Nullable Predicate<Class<?>> classFilter) {
        this.classFilter = classFilter;
    }

    @Override
    @Nullable
    public Object deserialize(@Nullable byte[] bytes) throws IOException {
        if (isEmpty(bytes)) {
            return null;
        }
        Object value = null;
        try (FastByteArrayInputStream inputStream = new FastByteArrayInputStream(bytes);
             ObjectInputStream objectInputStream = new ObjectInputStream(inputStream)
        ) {
            // Install a JEP 290-style filter when supported; no-op otherwise (CWE-502 mitigation)
            ObjectInputFilterUtils.setFilter(objectInputStream, classFilter);
            // byte[] -> Value
            value = objectInputStream.readObject();
        } catch (Exception e) {
            throw new IOException(e);
        }
        return value;
    }
}
