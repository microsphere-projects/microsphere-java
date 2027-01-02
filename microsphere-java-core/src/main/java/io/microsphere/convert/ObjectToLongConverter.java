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

package io.microsphere.convert;

import io.microsphere.annotation.Nonnull;
import io.microsphere.annotation.Nullable;


import static io.microsphere.util.ClassUtils.isCharSequence;
import static io.microsphere.util.ClassUtils.isNumber;
import static io.microsphere.util.NumberUtils.toLong;
import static java.lang.Long.valueOf;

/**
 * The {@link Converter} for {@link Object} to {@link Long}
 *
 * @author <a href="mailto:mercyblitz@gmail.com">Mercy</a>
 * @see Converter
 * @since 1.0.0
 */
public class ObjectToLongConverter extends AbstractConverter<Object, Long> {

    /**
     * Singleton instance of {@link ObjectToLongConverter}.
     */
    public static final ObjectToLongConverter INSTANCE = new ObjectToLongConverter();

    @Override
    @Nullable
    protected Long doConvert(@Nonnull Object source) {
        if (isNumber(source)) {
            return toLong(source);
        }
        if (isCharSequence(source)) {
            return valueOf(source.toString().trim());
        }
        return null;
    }
}
