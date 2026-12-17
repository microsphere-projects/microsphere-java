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

package io.microsphere.annotation.processor;

import io.microsphere.annotation.ConfigurationProperty;
import io.microsphere.annotation.Nonnull;
import io.microsphere.beans.ConfigurationProperty.Metadata;
import io.microsphere.lang.model.util.JSONElementVisitor;
import io.microsphere.metadata.ConfigurationPropertyGenerator;

import javax.annotation.processing.ProcessingEnvironment;
import javax.lang.model.element.AnnotationMirror;
import javax.lang.model.element.AnnotationValue;
import javax.lang.model.element.Element;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.TypeElement;
import javax.lang.model.element.VariableElement;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.util.Elements;
import java.lang.annotation.ElementType;
import java.util.List;
import java.util.Map;

import static io.microsphere.constants.SymbolConstants.COMMA_CHAR;
import static io.microsphere.lang.model.util.AnnotationUtils.getAnnotation;
import static io.microsphere.lang.model.util.AnnotationUtils.getAttributeName;
import static io.microsphere.lang.model.util.AnnotationUtils.getElementTypes;
import static io.microsphere.lang.model.util.AnnotationUtils.getElementValues;
import static io.microsphere.lang.model.util.AnnotationUtils.matchesDefaultAttributeValue;
import static io.microsphere.lang.model.util.ClassUtils.getClassName;
import static io.microsphere.lang.model.util.ElementUtils.matchesElementType;
import static io.microsphere.lang.model.util.TypeUtils.getDeclaredType;
import static io.microsphere.lang.model.util.TypeUtils.getTypeName;
import static io.microsphere.util.Assert.assertNotNull;
import static io.microsphere.util.ServiceLoaderUtils.loadFirstService;
import static io.microsphere.util.StringUtils.isBlank;

/**
 * {@link ConfigurationProperty @ConfigurationProperty}'s {@link JSONElementVisitor} based on
 * {@link ConfigurationPropertyGenerator} generating the JSON representation of the configuration property metadata.
 *
 * @author <a href="mailto:mercyblitz@gmail.com">Mercy</a>
 * @see JSONElementVisitor
 * @see ConfigurationProperty
 * @see io.microsphere.beans.ConfigurationProperty
 * @since 1.0.0
 */
class ConfigurationPropertyJSONElementVisitor extends JSONElementVisitor {

    static final String CONFIGURATION_PROPERTY_ANNOTATION_CLASS_NAME = "io.microsphere.annotation.ConfigurationProperty";

    private final Elements elements;

    private final ElementType[] elementTypes;

    private final ConfigurationPropertyGenerator generator;

    ConfigurationPropertyJSONElementVisitor(ProcessingEnvironment processingEnv) {
        assertNotNull(processingEnv, () -> "The 'processingEnv' argument must not be null");
        this.elements = processingEnv.getElementUtils();
        this.elementTypes = getElementTypes(getDeclaredType(processingEnv, CONFIGURATION_PROPERTY_ANNOTATION_CLASS_NAME));
        assertNotNull(this.elements.getTypeElement(CONFIGURATION_PROPERTY_ANNOTATION_CLASS_NAME),
                () -> "The annotation can't be found by name : " + CONFIGURATION_PROPERTY_ANNOTATION_CLASS_NAME);
        this.generator = loadFirstService(ConfigurationPropertyGenerator.class);
    }

    @Override
    @Nonnull
    public Boolean visitVariableAsField(@Nonnull VariableElement field, @Nonnull StringBuilder jsonBuilder) {
        AnnotationMirror annotation = getAnnotation(field, CONFIGURATION_PROPERTY_ANNOTATION_CLASS_NAME);
        if (annotation != null) {
            io.microsphere.beans.ConfigurationProperty configurationProperty = null;
            Map<ExecutableElement, AnnotationValue> elementValues = getElementValues(annotation);
            for (Map.Entry<ExecutableElement, AnnotationValue> elementValue : elementValues.entrySet()) {
                ExecutableElement attributeMethod = elementValue.getKey();
                String attributeName = getAttributeName(attributeMethod);
                AnnotationValue annotationValue = elementValue.getValue();
                if ("name".equals(attributeName)) {
                    String name = resolveName(field, attributeMethod, annotationValue);
                    configurationProperty = new io.microsphere.beans.ConfigurationProperty(name);
                } else if ("type".equals(attributeName)) {
                    String type = resolveType(field, attributeMethod, annotationValue);
                    configurationProperty.setType(type);
                } else if ("defaultValue".equals(attributeName)) {
                    String defaultValue = resolveStringValue(attributeMethod, annotationValue);
                    configurationProperty.setDefaultValue(defaultValue);
                } else if ("required".equals(attributeName)) {
                    boolean required = (boolean) annotationValue.getValue();
                    configurationProperty.setRequired(required);
                } else if ("description".equals(attributeName)) {
                    String description = resolveDescription(field, attributeMethod, annotationValue);
                    configurationProperty.setDescription(description);
                } else {
                    setSources(configurationProperty, attributeName, annotationValue);
                }
            }
            setDeclaredClass(configurationProperty, field);
            setDeclaredField(configurationProperty, field);

            String json = generator.generate(configurationProperty);
            jsonBuilder.append(json);
            jsonBuilder.append(COMMA_CHAR);
            return true;
        }
        return false;
    }

    @Override
    protected boolean supports(@Nonnull Element e) {
        return matchesElementType(e, this.elementTypes);
    }

    @Override
    protected boolean supportsType(@Nonnull TypeElement e) {
        return true;
    }

    @Nonnull
    public ConfigurationPropertyGenerator getGenerator() {
        return generator;
    }

    private String resolveName(@Nonnull VariableElement field, @Nonnull ExecutableElement attributeMethod,
                               @Nonnull AnnotationValue annotationValue) {
        Object value = matchesDefaultAttributeValue(attributeMethod, annotationValue) ? field.getConstantValue() : annotationValue.getValue();
        return (String) value;
    }

    private String resolveType(@Nonnull VariableElement field, @Nonnull ExecutableElement attributeMethod,
                               @Nonnull AnnotationValue annotationValue) {
        Object value = matchesDefaultAttributeValue(attributeMethod, annotationValue) ? field.asType() : annotationValue.getValue();
        TypeMirror type = (TypeMirror) value;
        return getTypeName(type);
    }

    private String resolveDescription(@Nonnull VariableElement field, @Nonnull ExecutableElement attributeMethod,
                                      @Nonnull AnnotationValue annotationValue) {
        String description = resolveStringValue(attributeMethod, annotationValue);
        if (isBlank(description)) {
            description = elements.getDocComment(field);
        }
        return description;
    }

    private String resolveStringValue(@Nonnull ExecutableElement attributeMethod, @Nonnull AnnotationValue annotationValue) {
        Object value = matchesDefaultAttributeValue(attributeMethod, annotationValue) ? null : annotationValue.getValue();
        return (String) value;
    }

    void setSources(io.microsphere.beans.ConfigurationProperty configurationProperty, String attributeName, AnnotationValue annotationValue) {
        if ("source".equals(attributeName)) {
            List<? extends AnnotationValue> sources = (List<? extends AnnotationValue>) annotationValue.getValue();
            Metadata metadata = configurationProperty.getMetadata();
            for (AnnotationValue source : sources) {
                String sourceValue = (String) source.getValue();
                metadata.getSources().add(sourceValue);
            }
        }
    }

    private void setDeclaredClass(io.microsphere.beans.ConfigurationProperty configurationProperty, VariableElement field) {
        Element element = field.getEnclosingElement();
        String declaredClassName = getClassName(element.asType());
        configurationProperty.getMetadata().setDeclaredClass(declaredClassName);
    }

    private void setDeclaredField(io.microsphere.beans.ConfigurationProperty configurationProperty, VariableElement field) {
        String declaredFieldName = field.getSimpleName().toString();
        configurationProperty.getMetadata().setDeclaredField(declaredFieldName);
    }
}
