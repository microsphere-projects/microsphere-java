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

import io.microsphere.annotation.Immutable;
import io.microsphere.annotation.Nonnull;
import io.microsphere.annotation.Nullable;
import io.microsphere.lang.Deprecation;
import io.microsphere.util.Version;

import java.lang.reflect.Constructor;

import static io.microsphere.constants.SymbolConstants.QUOTE_CHAR;
import static io.microsphere.reflect.ConstructorUtils.findConstructor;
import static io.microsphere.util.ArrayUtils.arrayToString;

/**
 * The definition class for {@link Constructor}
 *
 * <h2>Example Usage</h2>
 * <pre>{@code
 * // Create a ConstructorDefinition for String(int) constructor
 * ConstructorDefinition def = new ConstructorDefinition("1.0.0", "java.lang.String", "java.lang.Integer");
 *
 * // Get the actual Constructor object
 * Constructor<?> constructor = def.getConstructor();
 *
 * // Create a new instance using the constructor
 * String instance = def.newInstance(123);
 * }</pre>
 *
 * @author <a href="mailto:mercyblitz@gmail.com">Mercy</a>
 * @see Constructor
 * @see ExecutableDefinition
 * @since 1.0.0
 */
@Immutable
public final class ConstructorDefinition extends ExecutableDefinition<Constructor> {

    /**
     * @param since               the 'since' version
     * @param declaredClassName   The declared class name of the method
     * @param parameterClassNames the class names of parameters
     */
    public ConstructorDefinition(@Nonnull String since, @Nonnull String declaredClassName,
                                 @Nonnull String... parameterClassNames) {
        super(since, declaredClassName, declaredClassName, parameterClassNames);
    }

    /**
     * @param since               the 'since' version
     * @param deprecation         the deprecation
     * @param declaredClassName   The declared class name of the method
     * @param parameterClassNames the parameter class names
     */
    public ConstructorDefinition(@Nonnull String since, @Nullable Deprecation deprecation, @Nonnull String declaredClassName,
                                 @Nonnull String... parameterClassNames) {
        super(since, deprecation, declaredClassName, declaredClassName, parameterClassNames);
    }

    /**
     * @param since               the 'since' version
     * @param declaredClassName   The declared class name of the method
     * @param parameterClassNames the class names of parameters
     */
    public ConstructorDefinition(@Nonnull Version since, @Nonnull String declaredClassName,
                                 @Nonnull String... parameterClassNames) {
        super(since, declaredClassName, declaredClassName, parameterClassNames);
    }

    /**
     * @param since               the 'since' version
     * @param deprecation         the deprecation
     * @param declaredClassName   The declared class name of the method
     * @param parameterClassNames the parameter class names
     */
    public ConstructorDefinition(@Nonnull Version since, @Nullable Deprecation deprecation,
                                 @Nonnull String declaredClassName, @Nonnull String... parameterClassNames) {
        super(since, deprecation, declaredClassName, declaredClassName, parameterClassNames);
    }

    @Override
    @Nullable
    protected Constructor resolveMember() {
        return findConstructor(super.getDeclaredClass(), super.getParameterTypes());
    }

    /**
     * Get the {@link Constructor}
     *
     * @return <code>null</code> if the {@link Constructor} can't be resolved.
     */
    @Nullable
    public Constructor<?> getConstructor() {
        return getMember();
    }

    /**
     * Create an instance by the specified {@link Constructor} and arguments
     *
     * @param args the {@link Constructor Constructors} arguments
     * @param <T>  the type of instance
     * @return non-null
     */
    @Nonnull
    public <T> T newInstance(Object... args) {
        return ConstructorUtils.newInstance((Constructor<T>) getConstructor(), args);
    }

    @Override
    public String toString() {
        return "ConstructorDefinition{" +
                "since=" + super.since +
                ", deprecation=" + super.deprecation +
                ", declaredClassName='" + super.getDeclaredClassName() + QUOTE_CHAR +
                ", declaredClass=" + super.getDeclaredClass() +
                ", parameterClassName=" + arrayToString(super.parameterClassNames) +
                ", parameterTypes=" + arrayToString(super.getParameterTypes()) +
                '}';
    }
}
