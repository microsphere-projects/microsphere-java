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

package io.microsphere.lang.model.util;

import io.microsphere.annotation.Nonnull;

import javax.lang.model.element.Element;
import javax.lang.model.element.ElementVisitor;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.PackageElement;
import javax.lang.model.element.TypeElement;
import javax.lang.model.element.TypeParameterElement;
import javax.lang.model.element.VariableElement;
import javax.lang.model.util.AbstractElementVisitor6;
import javax.lang.model.util.ElementKindVisitor6;
import java.util.List;

import static java.lang.Boolean.FALSE;

/**
 * A specialized {@link ElementVisitor} implementation that traverses Java elements and generates JSON
 * representations of the elements' metadata.
 *
 * <p>This abstract class extends {@link ElementKindVisitor6} to provide a foundation for creating
 * JSON-based representations of various Java language elements such as packages, types, methods,
 * fields, and type parameters.
 *
 * <h3>Example Usage</h3>
 * <pre>{@code
 * public class CustomJSONElementVisitor extends JSONElementVisitor {
 *     // Implement specific visit methods to customize JSON generation
 * }
 * }</pre>
 *
 * <p>Subclasses should implement or override the appropriate visit methods to customize how
 * different Java elements are represented in JSON.
 *
 * @author <a href="mailto:mercyblitz@gmail.com">Mercy</a>
 * @see ElementVisitor
 * @see ElementKindVisitor6
 * @see AbstractElementVisitor6
 * @since 1.0.0
 */
public abstract class JSONElementVisitor extends ElementKindVisitor6<Boolean, StringBuilder> {

    protected JSONElementVisitor() {
        super(FALSE);
    }

    @Override
    @Nonnull
    public final Boolean visitPackage(@Nonnull PackageElement e, @Nonnull StringBuilder jsonBuilder) {
        if (!supportsPackage(e)) {
            return false;
        }
        return doVisitPackage(e, jsonBuilder);
    }

    @Override
    @Nonnull
    public final Boolean visitVariable(@Nonnull VariableElement e, @Nonnull StringBuilder stringBuilder) {
        if (!supportsVariable(e)) {
            return false;
        }
        return super.visitVariable(e, stringBuilder);
    }

    @Override
    @Nonnull
    public final Boolean visitExecutable(@Nonnull ExecutableElement e, @Nonnull StringBuilder jsonBuilder) {
        if (!supportsExecutable(e)) {
            return false;
        }
        return super.visitExecutable(e, jsonBuilder);
    }

    @Override
    @Nonnull
    public final Boolean visitType(@Nonnull TypeElement e, @Nonnull StringBuilder jsonBuilder) {
        if (!supportsType(e)) {
            return false;
        }

        boolean appended = super.visitType(e, jsonBuilder);

        // The declared members of the type element
        if (visitMembers(e.getEnclosedElements(), jsonBuilder)) {
            appended = true;
        }

        return appended;
    }

    @Override
    @Nonnull
    public final Boolean visitTypeParameter(@Nonnull TypeParameterElement e, @Nonnull StringBuilder jsonBuilder) {
        if (!supportsTypeParameter(e)) {
            return false;
        }
        return doVisitTypeParameter(e, jsonBuilder);
    }

    protected boolean visitMembers(@Nonnull List<? extends Element> members, @Nonnull StringBuilder jsonBuilder) {
        boolean appended = false;
        for (Element member : members) {
            if (Boolean.TRUE.equals(member.accept(this, jsonBuilder))) {
                appended = true;
            }
        }
        return appended;
    }

    /**
     * Determines whether the specified element is supported for processing.
     *
     * <p>This method can be overridden to provide custom logic for deciding
     * if an element should be processed by this visitor.</p>
     *
     * @param e the element to check
     * @return {@code true} if the element is supported; {@code false} otherwise
     */
    protected boolean supports(@Nonnull Element e) {
        return true;
    }

    /**
     * Determines whether the specified package element is supported for processing.
     *
     * <p>This method can be overridden to provide custom logic for deciding
     * if a package element should be processed by this visitor.</p>
     *
     * @param e the package element to check
     * @return {@code true} if the package element is supported; {@code false} otherwise
     */
    protected boolean supportsPackage(@Nonnull PackageElement e) {
        return supports(e);
    }

    /**
     * Determines whether the specified variable element is supported for processing.
     *
     * <p>This method can be overridden to provide custom logic for deciding
     * if a variable element should be processed by this visitor.</p>
     *
     * @param e the variable element to check
     * @return {@code true} if the variable element is supported; {@code false} otherwise
     */
    protected boolean supportsVariable(@Nonnull VariableElement e) {
        return supports(e);
    }

    /**
     * Determines whether the specified executable element is supported for processing.
     *
     * <p>This method can be overridden to provide custom logic for deciding
     * if an executable element should be processed by this visitor.</p>
     *
     * @param e the executable element to check
     * @return {@code true} if the executable element is supported; {@code false} otherwise
     */
    protected boolean supportsExecutable(@Nonnull ExecutableElement e) {
        return supports(e);
    }

    /**
     * Determines whether the specified type element is supported for processing.
     *
     * <p>This method can be overridden to provide custom logic for deciding
     * if a type element should be processed by this visitor.</p>
     *
     * @param e the type element to check
     * @return {@code true} if the type element is supported; {@code false} otherwise
     */
    protected boolean supportsType(@Nonnull TypeElement e) {
        return supports(e);
    }

    /**
     * Determines whether the specified type parameter element is supported for processing.
     *
     * <p>This method can be overridden to provide custom logic for deciding
     * if a type parameter element should be processed by this visitor.</p>
     *
     * @param e the type parameter element to check
     * @return {@code true} if the type parameter element is supported; {@code false} otherwise
     */
    protected boolean supportsTypeParameter(@Nonnull TypeParameterElement e) {
        return supports(e);
    }

    /**
     * Visits a package element and appends its JSON representation to the builder.
     *
     * @param e           the package element to visit
     * @param jsonBuilder the string builder used to construct the JSON output
     * @return {@code true} if any content was appended; {@code false} otherwise
     */
    protected boolean doVisitPackage(@Nonnull PackageElement e, @Nonnull StringBuilder jsonBuilder) {
        return super.visitPackage(e, jsonBuilder);
    }

    /**
     * Visits a type parameter element and appends its JSON representation to the builder.
     *
     * @param e           the type parameter element to visit
     * @param jsonBuilder the string builder used to construct the JSON output
     * @return {@code true} if any content was appended; {@code false} otherwise
     */
    protected boolean doVisitTypeParameter(@Nonnull TypeParameterElement e, @Nonnull StringBuilder jsonBuilder) {
        return super.visitTypeParameter(e, jsonBuilder);
    }
}
