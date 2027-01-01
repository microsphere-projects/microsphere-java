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
package io.microsphere.convert.multiple;

import io.microsphere.annotation.Nonnull;
import io.microsphere.annotation.Nullable;
import io.microsphere.convert.StringConverter;

import java.util.Collection;
import java.util.Optional;

import static io.microsphere.collection.CollectionUtils.isCollection;
import static io.microsphere.convert.Converter.getConverter;
import static io.microsphere.reflect.TypeUtils.resolveActualTypeArgumentClass;
import static io.microsphere.util.ClassUtils.findAllInterfaces;
import static io.microsphere.util.ClassUtils.isAssignableFrom;
import static java.util.Optional.ofNullable;

/**
 * The class to convert {@link String} to {@link Iterable}-based value
 *
 * @since 1.0.0
 */
public abstract class StringToIterableConverter<T extends Iterable> implements StringToMultiValueConverter {

    public boolean accept(@Nullable Class<String> type, @Nullable Class<?> multiValueType) {
        return isAssignableFrom(getSupportedType(), multiValueType);
    }

    @Override
    @Nullable
    public final Object convert(@Nonnull String[] segments, int size, @Nonnull Class<?> multiValueType, @Nullable Class<?> elementType) {

        Optional<StringConverter> stringConverter = getStringConverter(elementType);

        return stringConverter.map(converter -> {

            T convertedObject = createMultiValue(size, multiValueType);

            if (isCollection(convertedObject)) {
                Collection collection = (Collection) convertedObject;
                for (int i = 0; i < size; i++) {
                    String segment = segments[i];
                    Object element = converter.convert(segment);
                    collection.add(element);
                }
                return collection;
            }

            return convertedObject;
        }).orElse(null);
    }

    @Nonnull
    protected abstract T createMultiValue(int size, @Nullable Class<?> multiValueType);

    @Nonnull
    protected Optional<StringConverter> getStringConverter(@Nullable Class<?> elementType) {
        StringConverter converter = (StringConverter) getConverter(String.class, elementType);
        return ofNullable(converter);
    }

    @Nonnull
    protected final Class<T> getSupportedType() {
        return resolveActualTypeArgumentClass(getClass(), StringToIterableConverter.class, 0);
    }

    @Override
    public final int getPriority() {
        int level = findAllInterfaces(getSupportedType(), type -> isAssignableFrom(Iterable.class, type)).size();
        return MIN_PRIORITY - level;
    }
}
