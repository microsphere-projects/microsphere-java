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

import io.microsphere.lang.model.element.StringAnnotationValue;
import io.microsphere.test.annotation.TestAnnotation;
import io.microsphere.test.model.Model;
import io.microsphere.test.service.TestService;
import io.microsphere.test.service.TestServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.ComponentScans;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Service;

import javax.lang.model.element.AnnotationMirror;
import javax.lang.model.element.AnnotationValue;
import javax.lang.model.element.Element;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.VariableElement;
import javax.lang.model.type.DeclaredType;
import javax.ws.rs.DefaultValue;
import javax.ws.rs.GET;
import javax.ws.rs.HttpMethod;
import javax.ws.rs.Path;
import javax.ws.rs.PathParam;
import javax.xml.ws.ServiceMode;
import java.io.Serializable;
import java.lang.annotation.Annotation;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Inherited;
import java.lang.annotation.Target;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;

import static io.microsphere.lang.function.Predicates.alwaysFalse;
import static io.microsphere.lang.function.Predicates.alwaysTrue;
import static io.microsphere.lang.model.util.AnnotationUtils.EMPTY_ELEMENT_TYPE_ARRAY;
import static io.microsphere.lang.model.util.AnnotationUtils.findAllAnnotations;
import static io.microsphere.lang.model.util.AnnotationUtils.findAnnotation;
import static io.microsphere.lang.model.util.AnnotationUtils.findAnnotations;
import static io.microsphere.lang.model.util.AnnotationUtils.findMetaAnnotation;
import static io.microsphere.lang.model.util.AnnotationUtils.getAllAnnotations;
import static io.microsphere.lang.model.util.AnnotationUtils.getAnnotation;
import static io.microsphere.lang.model.util.AnnotationUtils.getAnnotations;
import static io.microsphere.lang.model.util.AnnotationUtils.getAttribute;
import static io.microsphere.lang.model.util.AnnotationUtils.getAttributeName;
import static io.microsphere.lang.model.util.AnnotationUtils.getAttributesMap;
import static io.microsphere.lang.model.util.AnnotationUtils.getElementTypes;
import static io.microsphere.lang.model.util.AnnotationUtils.getElementValue;
import static io.microsphere.lang.model.util.AnnotationUtils.getElementValues;
import static io.microsphere.lang.model.util.AnnotationUtils.getValue;
import static io.microsphere.lang.model.util.AnnotationUtils.isAnnotationPresent;
import static io.microsphere.lang.model.util.AnnotationUtils.matchesAnnotationType;
import static io.microsphere.lang.model.util.AnnotationUtils.matchesAnnotationTypeName;
import static io.microsphere.lang.model.util.AnnotationUtils.matchesAttributeMethod;
import static io.microsphere.lang.model.util.AnnotationUtils.matchesAttributeValue;
import static io.microsphere.lang.model.util.AnnotationUtils.matchesDefaultAttributeValue;
import static io.microsphere.lang.model.util.FieldUtils.findField;
import static io.microsphere.lang.model.util.MethodUtils.findMethod;
import static io.microsphere.lang.model.util.MethodUtils.getAllDeclaredMethods;
import static io.microsphere.util.ArrayUtils.EMPTY_STRING_ARRAY;
import static io.microsphere.util.ArrayUtils.ofArray;
import static io.microsphere.util.ClassUtils.isArray;
import static io.microsphere.util.StringUtils.EMPTY_STRING;
import static java.lang.annotation.ElementType.METHOD;
import static java.lang.annotation.ElementType.TYPE;
import static java.util.Collections.emptyMap;
import static javax.xml.ws.Service.Mode.PAYLOAD;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The {@link AnnotationUtils} Test
 *
 * @author <a href="mailto:mercyblitz@gmail.com">Mercy<a/>
 * @since 1.0.0
 */
class AnnotationUtilsTest extends UtilTest {

    @Test
    void testGetAnnotation() {
        asserGetAnnotation(Service.class);
    }

    @Test
    void testGetAnnotationWithClassName() {
        asserGetAnnotation("org.springframework.stereotype.Service");
    }

    @Test
    void testGetAnnotationOnNull() {
        assertNull(getAnnotation(super.testTypeElement, NULL_CLASS));
        assertNull(getAnnotation(super.testTypeElement.asType(), NULL_CLASS));
        assertNull(getAnnotation(NULL_ANNOTATED_CONSTRUCT, NULL_CLASS));
    }

    @Test
    void testGetAnnotationWithClassNameOnNull() {
        assertNull(getAnnotation(super.testTypeElement, NULL_STRING));
        assertNull(getAnnotation(super.testTypeElement.asType(), NULL_STRING));
        assertNull(getAnnotation(NULL_ANNOTATED_CONSTRUCT, NULL_STRING));
    }

    @Test
    void testGetAnnotations() {
        List<AnnotationMirror> annotations = getAnnotations(super.testTypeElement);
        assertEquals(4, annotations.size());
        assertAnnotation(annotations.get(0), Service.class);
        assertAnnotation(annotations.get(1), ServiceMode.class);
        assertAnnotation(annotations.get(2), ComponentScans.class);
        assertAnnotation(annotations.get(3), TestAnnotation.class);
    }

    @Test
    void testGetAnnotationsOnNull() {
        List<AnnotationMirror> annotations = getAnnotations(NULL_ANNOTATED_CONSTRUCT);
        assertEmptyList(annotations);
    }

    @Test
    void testGetAnnotationsWithAnnotationClass() {
        assertGetAnnotations(Service.class);
        assertGetAnnotations(ServiceMode.class);
    }

    @Test
    void testGetAnnotationsWithAnnotationClassOnNull() {
        assertTrue(getAnnotations(NULL_ANNOTATED_CONSTRUCT, NULL_CLASS).isEmpty());
        assertTrue(getAnnotations(super.testTypeElement, NULL_CLASS).isEmpty());
        assertTrue(getAnnotations(NULL_ANNOTATED_CONSTRUCT, Service.class).isEmpty());
    }

    @Test
    void testGetAnnotationsWithAnnotationClassOnNotFound() {
        List<AnnotationMirror> annotations = getAnnotations(super.testTypeElement, Override.class);
        assertEquals(0, annotations.size());
    }

    @Test
    void testGetAnnotationsWithAnnotationClassName() {
        assertGetAnnotations("org.springframework.stereotype.Service");
        assertGetAnnotations("javax.xml.ws.ServiceMode");
    }

    @Test
    void testGetAnnotationsWithAnnotationClassNameOnNull() {
        assertTrue(getAnnotations(NULL_ANNOTATED_CONSTRUCT, NULL_STRING).isEmpty());
        assertTrue(getAnnotations(super.testTypeElement, NULL_STRING).isEmpty());
        assertTrue(getAnnotations(NULL_ANNOTATED_CONSTRUCT, "org.springframework.stereotype.Service").isEmpty());
    }

    @Test
    void testGetAllAnnotations() {
        List<AnnotationMirror> annotations = getAllAnnotations(super.testTypeElement);
        assertEquals(5, annotations.size());

        annotations = getAllAnnotations(super.testTypeMirror);
        assertEquals(5, annotations.size());
    }

    @Test
    void testGetAllAnnotationsOnNull() {
        assertEmptyList(getAllAnnotations(NULL_ELEMENT));
        assertEmptyList(getAllAnnotations(NULL_TYPE_MIRROR));
    }

    @Test
    void testGetAllAnnotationsWithAnnotationClass() {
        List<AnnotationMirror> annotations = getAllAnnotations(super.testTypeElement, Override.class);
        assertEquals(0, annotations.size());

        annotations = getAllAnnotations(super.testTypeMirror, Override.class);
        assertEquals(0, annotations.size());

        annotations = getAllAnnotations(super.testTypeElement, Service.class);
        assertEquals(1, annotations.size());

        annotations = getAllAnnotations(super.testTypeMirror, Service.class);
        assertEquals(1, annotations.size());

        annotations = getAllAnnotations(processingEnv, TestServiceImpl.class);
        assertEquals(5, annotations.size());
    }

    @Test
    void testGetAllAnnotationsWithAnnotationClassOnNull() {
        assertEmptyList(getAllAnnotations(NULL_ELEMENT, NULL_CLASS));
        assertEmptyList(getAllAnnotations(NULL_TYPE_MIRROR, NULL_CLASS));
        assertEmptyList(getAllAnnotations(NULL_PROCESSING_ENVIRONMENT, NULL_CLASS));

        assertEmptyList(getAllAnnotations(NULL_ELEMENT, Service.class));
        assertEmptyList(getAllAnnotations(NULL_TYPE_MIRROR, Service.class));
        assertEmptyList(getAllAnnotations(NULL_PROCESSING_ENVIRONMENT, Service.class));

        assertEmptyList(getAllAnnotations(super.testTypeElement, NULL_CLASS));
        assertEmptyList(getAllAnnotations(super.testTypeMirror, NULL_CLASS));
        assertEmptyList(getAllAnnotations(processingEnv, NULL_CLASS));
    }

    @Test
    void testGetAllAnnotationsWithAnnotationClassName() {
        List<AnnotationMirror> annotations = getAllAnnotations(super.testTypeElement, "java.lang.Override");
        assertEquals(0, annotations.size());

        annotations = getAllAnnotations(super.testTypeMirror, "org.springframework.stereotype.Service");
        assertEquals(1, annotations.size());
    }

    @Test
    void testGetAllAnnotationsWithAnnotationClassNameOnNull() {
        assertEmptyList(getAllAnnotations(NULL_ELEMENT, NULL_STRING));
        assertEmptyList(getAllAnnotations(NULL_TYPE_MIRROR, NULL_STRING));

        assertTrue(getAllAnnotations(NULL_ELEMENT, "org.springframework.stereotype.Service").isEmpty());
        assertTrue(getAllAnnotations(NULL_TYPE_MIRROR, "org.springframework.stereotype.Service").isEmpty());

        assertEmptyList(getAllAnnotations(super.testTypeElement, NULL_STRING));
        assertEmptyList(getAllAnnotations(super.testTypeMirror, NULL_STRING));
    }

    @Test
    void testFindAnnotation() {
        assertFindAnnotation(Service.class);
        assertFindAnnotation(Path.class);
    }

    @Test
    void testFindAnnotationOnNotFound() {
        assertNull(findAnnotation(super.testTypeMirror, Target.class));
        assertNull(findAnnotation(super.testTypeElement, Target.class));
        assertNull(findAnnotation(super.testTypeMirror, Override.class));
        assertNull(findAnnotation(super.testTypeElement, Override.class));
    }

    @Test
    void testFindAnnotationOnNull() {
        assertNull(findAnnotation(NULL_ELEMENT, NULL_CLASS));
        assertNull(findAnnotation(NULL_TYPE_MIRROR, NULL_CLASS));
        assertNull(findAnnotation(super.testTypeMirror, NULL_CLASS));
        assertNull(findAnnotation(super.testTypeElement, NULL_CLASS));

        assertNull(findAnnotation(NULL_ELEMENT, NULL_STRING));
        assertNull(findAnnotation(NULL_TYPE_MIRROR, NULL_STRING));
        assertNull(findAnnotation(super.testTypeMirror, NULL_STRING));
        assertNull(findAnnotation(super.testTypeElement, NULL_STRING));
    }

    @Test
    void testFindMetaAnnotationWithAnnotationClass() {
        getAllDeclaredMethods(getTypeElement(TestService.class)).forEach(method -> {
            assertFindMetaAnnotation(method, HttpMethod.class);
        });
    }

    @Test
    void testFindMetaAnnotationWithAnnotationClassOnNotFound() {
        assertNull(findMetaAnnotation(super.testTypeElement, Service.class));
    }

    @Test
    void testFindMetaAnnotationWithAnnotationClassNameOnNotFound() {
        assertNull(findMetaAnnotation(super.testTypeElement, "org.springframework.stereotype.Service"));
    }

    @Test
    void testFindMetaAnnotationWithAnnotationClassOnNull() {
        assertNull(findMetaAnnotation(NULL_ELEMENT, NULL_CLASS));
        assertNull(findMetaAnnotation(NULL_ELEMENT, Service.class));
        assertNull(findMetaAnnotation(super.testTypeElement, NULL_CLASS));
    }

    @Test
    void testFindMetaAnnotationWithAnnotationClassName() {
        getAllDeclaredMethods(getTypeElement(TestService.class)).forEach(method -> {
            assertFindMetaAnnotation(method, "javax.ws.rs.HttpMethod");
        });
    }

    @Test
    void testFindMetaAnnotationWithAnnotationClassNameOnNull() {
        assertNull(findMetaAnnotation(NULL_ELEMENT, NULL_STRING));
        assertNull(findMetaAnnotation(NULL_ELEMENT, "test"));
        assertNull(findMetaAnnotation(super.testTypeElement, NULL_STRING));
    }

    @Test
    void testFindAllAnnotationsWithTypeMirror() {
        List<AnnotationMirror> annotations = findAllAnnotations(super.testTypeMirror, alwaysTrue());
        assertEquals(5, annotations.size());

        annotations = findAllAnnotations(super.testTypeMirror, alwaysFalse());
        assertEmptyList(annotations);
    }

    @Test
    void testFindAllAnnotationsWithTypeElement() {
        List<AnnotationMirror> annotations = findAllAnnotations(super.testTypeElement, alwaysTrue());
        assertEquals(5, annotations.size());

        annotations = findAllAnnotations(super.testTypeElement, alwaysFalse());
        assertEmptyList(annotations);
    }

    @Test
    void testFindAllAnnotationsWithMethod() {
        ExecutableElement method = findMethod(super.testTypeElement, "echo", String.class);

        List<AnnotationMirror> annotations = findAllAnnotations(method, alwaysTrue());
        assertEquals(1, annotations.size());
        assertAnnotation(annotations.get(0), Cacheable.class);

        method = findMethod(getTypeElement(TestService.class), "echo", String.class);

        annotations = findAllAnnotations(method);
        assertEquals(1, annotations.size());
        assertAnnotation(annotations.get(0), GET.class);
    }

    @Test
    void testFindAllAnnotationsWithMethodParameters() {
        ExecutableElement method = findMethod(getTypeElement(TestService.class), "echo", String.class);
        List<? extends VariableElement> parameters = method.getParameters();
        assertEquals(1, parameters.size());

        List<AnnotationMirror> annotations = findAllAnnotations(parameters.get(0), alwaysTrue());
        assertEquals(2, annotations.size());
        assertAnnotation(annotations.get(0), PathParam.class);
        assertAnnotation(annotations.get(1), DefaultValue.class);

        method = findMethod(getTypeElement(TestService.class), "model", Model.class);
        parameters = method.getParameters();
        assertEquals(1, parameters.size());

        annotations = findAllAnnotations(parameters.get(0));
        assertEquals(1, annotations.size());
        assertAnnotation(annotations.get(0), PathParam.class);
    }

    @Test
    void testFindAllAnnotationsWithField() {
        VariableElement field = findField(super.testTypeElement, "context");

        List<AnnotationMirror> annotations = findAllAnnotations(field, alwaysTrue());
        assertEquals(1, annotations.size());
        assertAnnotation(annotations.get(0), Autowired.class);

        field = findField(super.testTypeElement, "environment");
        annotations = findAllAnnotations(field, alwaysTrue());
        assertEmptyList(annotations);
    }

    @Test
    void testFindAllAnnotationsWithTypeMirrorOnNull() {
        assertEmptyList(findAllAnnotations(NULL_TYPE_MIRROR, alwaysTrue()));
        assertEmptyList(findAllAnnotations(NULL_TYPE_MIRROR, alwaysFalse()));
    }

    @Test
    void testFindAllAnnotationsWithTypeElementOnNull() {
        assertEmptyList(findAllAnnotations(NULL_TYPE_ELEMENT, alwaysTrue()));
        assertEmptyList(findAllAnnotations(NULL_TYPE_ELEMENT, alwaysFalse()));
    }

    @Test
    void testFindAllAnnotationsWithElementOnNull() {
        assertEmptyList(findAllAnnotations(NULL_ELEMENT, alwaysTrue()));
        assertEmptyList(findAllAnnotations(NULL_ELEMENT, alwaysFalse()));
    }

    @Test
    void testFindAllAnnotationsOnNull() {
        assertEmptyList(findAllAnnotations(NULL_PROCESSING_ENVIRONMENT, Service.class, alwaysTrue()));
        assertEmptyList(findAllAnnotations(NULL_PROCESSING_ENVIRONMENT, Service.class, alwaysTrue()));
        assertEmptyList(findAllAnnotations(NULL_PROCESSING_ENVIRONMENT, "org.springframework.stereotype.Service", alwaysFalse()));
        assertEmptyList(findAllAnnotations(NULL_PROCESSING_ENVIRONMENT, "org.springframework.stereotype.Service", alwaysFalse()));
        assertEmptyList(findAllAnnotations(processingEnv, NULL_TYPE, alwaysTrue()));
        assertEmptyList(findAllAnnotations(processingEnv, NULL_TYPE, alwaysFalse()));
        assertEmptyList(findAllAnnotations(processingEnv, NULL_STRING, alwaysTrue()));
        assertEmptyList(findAllAnnotations(processingEnv, NULL_STRING, alwaysFalse()));
    }

    @Test
    void testMatchesAnnotationClass() {
        AnnotationMirror annotation = findAnnotation(super.testTypeElement, Service.class);
        assertTrue(matchesAnnotationType(annotation, Service.class));
    }

    @Test
    void testMatchesAnnotationClassOnNull() {
        assertFalse(matchesAnnotationType(NULL_ANNOTATION_MIRROR, Service.class));
        assertFalse(matchesAnnotationType(findAnnotation(super.testTypeElement, Service.class), NULL_CLASS));
    }

    @Test
    void testMatchesAnnotationTypeName() {
        AnnotationMirror annotation = findAnnotation(super.testTypeElement, "org.springframework.stereotype.Service");
        assertTrue(matchesAnnotationTypeName(annotation, "org.springframework.stereotype.Service"));
    }

    @Test
    void testMatchesAnnotationTypeNameOnNull() {
        assertFalse(matchesAnnotationTypeName(NULL_ANNOTATION_MIRROR, "org.springframework.stereotype.Service"));
        assertFalse(matchesAnnotationTypeName(findAnnotation(super.testTypeElement, "org.springframework.stereotype.Service"), NULL_STRING));
    }

    @Test
    void testGetAttribute() {
        assertEquals("testService", getAttribute(findAnnotation(super.testTypeElement, Service.class), "value"));
        assertEquals("testService", getAttribute(findAnnotation(super.testTypeElement, Service.class), "value", false));
        assertEquals("/echo", getAttribute(findAnnotation(super.testTypeElement, Path.class), "value"));

        assertNull(getAttribute(findAnnotation(super.testTypeElement, Path.class), NULL_STRING));
        assertNull(getAttribute(findAnnotation(super.testTypeElement, NULL_CLASS), NULL_STRING));

        ExecutableElement echoMethod = findMethod(super.testTypeElement, "echo", String.class);
        AnnotationMirror cacheableAnnotation = findAnnotation(echoMethod, Cacheable.class);
        String[] cacheNames = getAttribute(cacheableAnnotation, "cacheNames");
        assertArrayEquals(ofArray("cache-1", "cache-2"), cacheNames);

        String key = getAttribute(cacheableAnnotation, "key");
        assertEquals(EMPTY_STRING, key);

        DeclaredType cacheableAnnotationType = cacheableAnnotation.getAnnotationType();
        AnnotationMirror targetAnnotation = findAnnotation(cacheableAnnotationType, Target.class);
        ElementType[] elementTypes = getAttribute(targetAnnotation, "value");
        assertArrayEquals(ofArray(TYPE, METHOD), elementTypes);

    }

    @Test
    void testGetValue() {
        AnnotationMirror pathAnnotation = getAnnotation(getTypeElement(TestService.class), Path.class);
        assertEquals("/echo", getValue(pathAnnotation));
    }

    @Test
    void testIsAnnotationPresentOnAnnotationClass() {
        assertTrue(isAnnotationPresent(super.testTypeElement, Service.class));
        assertTrue(isAnnotationPresent(super.testTypeElement, Component.class));
        assertTrue(isAnnotationPresent(super.testTypeElement, ServiceMode.class));
        assertTrue(isAnnotationPresent(super.testTypeElement, Inherited.class));
        assertTrue(isAnnotationPresent(super.testTypeElement, Documented.class));
    }

    @Test
    void testIsAnnotationPresentOnAnnotationClassOnNull() {
        assertFalse(isAnnotationPresent(NULL_ELEMENT, Service.class));
        assertFalse(isAnnotationPresent(super.testTypeElement, NULL_CLASS));
        assertFalse(isAnnotationPresent(super.testTypeElement, Override.class));
    }

    @Test
    void testIsAnnotationPresentOnAnnotationClassName() {
        assertTrue(isAnnotationPresent(super.testTypeElement, "org.springframework.stereotype.Service"));
        assertTrue(isAnnotationPresent(super.testTypeElement, "org.springframework.stereotype.Component"));
        assertTrue(isAnnotationPresent(super.testTypeElement, "javax.xml.ws.ServiceMode"));
        assertTrue(isAnnotationPresent(super.testTypeElement, "java.lang.annotation.Inherited"));
        assertTrue(isAnnotationPresent(super.testTypeElement, "java.lang.annotation.Documented"));
    }

    @Test
    void testIsAnnotationPresentOnAnnotationClassNameOnNull() {
        assertFalse(isAnnotationPresent(NULL_ELEMENT, "org.springframework.stereotype.Service"));
        assertFalse(isAnnotationPresent(super.testTypeElement, NULL_STRING));
        assertFalse(isAnnotationPresent(super.testTypeElement, "java.lang.Override"));

    }

    @Test
    void testFindAnnotations() {
        List<AnnotationMirror> annotations = findAnnotations(super.testTypeElement);
        assertEquals(4, annotations.size());
        assertAnnotation(annotations.get(0), Service.class);
        assertAnnotation(annotations.get(1), ServiceMode.class);
        assertAnnotation(annotations.get(2), ComponentScans.class);
        assertAnnotation(annotations.get(3), TestAnnotation.class);

        annotations = findAnnotations(super.testTypeElement, alwaysTrue());
        assertEquals(4, annotations.size());
        assertAnnotation(annotations.get(0), Service.class);
        assertAnnotation(annotations.get(1), ServiceMode.class);
        assertAnnotation(annotations.get(2), ComponentScans.class);
        assertAnnotation(annotations.get(3), TestAnnotation.class);

        annotations = findAnnotations(super.testTypeElement, alwaysFalse());
        assertEmptyList(annotations);
    }

    @Test
    void testFindAnnotationsOnNotFound() {
        assertEmptyList(findAnnotations(getTypeElement(Serializable.class)));
    }

    @Test
    void testFindAnnotationsOnNull() {
        assertEmptyList(findAnnotations(NULL_ELEMENT));
    }

    @Test
    void testGetAttributeName() {
        Map<ExecutableElement, AnnotationValue> elementValues = getElementValues(super.testTypeElement, TestAnnotation.class);
        for (Entry<ExecutableElement, AnnotationValue> entry : elementValues.entrySet()) {
            ExecutableElement attributeMethod = entry.getKey();
            assertEquals(attributeMethod.getSimpleName().toString(), getAttributeName(attributeMethod));
        }
    }

    @Test
    void testMatchesAttributeMethod() {
        Map<ExecutableElement, AnnotationValue> elementValues = getElementValues(super.testTypeElement, TestAnnotation.class);
        for (Entry<ExecutableElement, AnnotationValue> entry : elementValues.entrySet()) {
            ExecutableElement attributeMethod = entry.getKey();
            assertTrue(matchesAttributeMethod(attributeMethod, getAttributeName(attributeMethod)));
        }
    }

    @Test
    void testMatchesAttributeMethodOnNull() {
        assertFalse(matchesAttributeMethod(null, null));

        Map<ExecutableElement, AnnotationValue> elementValues = getElementValues(super.testTypeElement, TestAnnotation.class);
        for (Entry<ExecutableElement, AnnotationValue> entry : elementValues.entrySet()) {
            ExecutableElement attributeMethod = entry.getKey();
            assertFalse(matchesAttributeMethod(attributeMethod, null));
        }
    }

    @Test
    void testMatchesAttributeValue() {
        Map<ExecutableElement, AnnotationValue> elementValues = getElementValues(super.testTypeElement, TestAnnotation.class);
        for (Entry<ExecutableElement, AnnotationValue> entry : elementValues.entrySet()) {
            AnnotationValue annotationValue = entry.getValue();
            assertTrue(matchesAttributeValue(annotationValue, annotationValue));
            assertTrue(matchesAttributeValue(annotationValue, annotationValue.getValue()));
        }

        assertTrue(matchesAttributeValue(new StringAnnotationValue(""), new StringAnnotationValue("")));
    }

    @Test
    void testMatchesAttributeValueOnNull() {
        assertTrue(matchesAttributeValue(null, null));
        assertFalse(matchesAttributeValue(null, (Object) null));

        Map<ExecutableElement, AnnotationValue> elementValues = getElementValues(super.testTypeElement, TestAnnotation.class);
        for (Entry<ExecutableElement, AnnotationValue> entry : elementValues.entrySet()) {
            AnnotationValue annotationValue = entry.getValue();
            assertFalse(matchesAttributeValue(annotationValue, null));
            assertFalse(matchesAttributeValue(annotationValue, (Object) null));
            assertFalse(matchesAttributeValue(null, annotationValue));
        }
    }

    @Test
    void testMatchesDefaultAttributeValue() {
        Map<ExecutableElement, AnnotationValue> elementValues = getElementValues(super.testTypeElement, ServiceMode.class);
        for (Entry<ExecutableElement, AnnotationValue> entry : elementValues.entrySet()) {
            ExecutableElement attributeMethod = entry.getKey();
            assertTrue(matchesDefaultAttributeValue(attributeMethod, attributeMethod.getDefaultValue()));
        }
    }

    @Test
    void testMatchesDefaultAttributeValueOnNull() {
        Map<ExecutableElement, AnnotationValue> elementValues = getElementValues(super.testTypeElement, ServiceMode.class);
        for (Entry<ExecutableElement, AnnotationValue> entry : elementValues.entrySet()) {
            ExecutableElement attributeMethod = entry.getKey();
            assertFalse(matchesDefaultAttributeValue(NULL_METHOD, attributeMethod.getDefaultValue()));
        }
    }

    @Test
    void testGetElementValue() {
        Map<ExecutableElement, AnnotationValue> elementValues = getElementValues(super.testTypeElement, TestAnnotation.class);
        for (Entry<ExecutableElement, AnnotationValue> entry : elementValues.entrySet()) {
            ExecutableElement attributeMethod = entry.getKey();
            String attributeName = getAttributeName(attributeMethod);
            assertEquals(entry, getElementValue(elementValues, attributeName));
        }

        assertNull(getElementValue(elementValues, "unknown"));

        AnnotationMirror annotation = findAnnotation(super.testTypeElement, ServiceMode.class);
        Entry<ExecutableElement, AnnotationValue> elementValue = getElementValue(annotation, "value", true);

        assertAttributeEntry(elementValue, "value", PAYLOAD);

        elementValue = getElementValue(annotation, "value", false);
        assertNull(elementValue);
    }

    @Test
    void testGetElementValueOnNotFound() {
        AnnotationMirror annotation = findAnnotation(super.testTypeElement, ServiceMode.class);
        Entry<ExecutableElement, AnnotationValue> elementValue = getElementValue(annotation, "z", true);
        assertNull(elementValue);

        elementValue = getElementValue(annotation, "z", false);
        assertNull(elementValue);
    }

    @Test
    void testGetElementValueOnEmptyElementValues() {
        AnnotationMirror annotation = findAnnotation(super.testTypeElement, ServiceMode.class);
        Map elementValues = annotation.getElementValues();
        assertNull(getElementValue(elementValues, "value"));
    }

    @Test
    void testGetElementValueOnNull() {
        assertNull(getElementValue(null, "value"));
    }

    @Test
    void testGetElementValuesMapOnAnnotatedClass() {
        Map<String, Object> attributesMap = getAttributesMap(super.testTypeElement, Service.class);
        assertEquals(1, attributesMap.size());
        assertEquals("testService", attributesMap.get("value"));
    }

    @Test
    void testGetElementValuesMapOnAnnotatedMethod() {
        ExecutableElement method = findMethod(super.testTypeElement, "echo", String.class);
        Map<String, Object> attributesMap = getAttributesMap(method, Cacheable.class);
        assertEquals(9, attributesMap.size());
        assertArrayEquals(ofArray("cache-1", "cache-2"), (String[]) attributesMap.get("cacheNames"));
    }

    @Test
    void testGetElementValuesMapOnRepeatableAnnotation() {
        Map<String, Object> attributesMap = getAttributesMap(super.testTypeElement, ComponentScans.class);
        assertEquals(1, attributesMap.size());

        ComponentScans componentScans = testClass.getAnnotation(ComponentScans.class);
        ComponentScan[] componentScanArray = (ComponentScan[]) attributesMap.get("value");
        assertEquals(2, componentScanArray.length);
        assertArrayEquals(componentScanArray, componentScans.value());
    }

    @Test
    void testGetElementValuesMapOnNull() {
        Map<String, Object> attributesMap = getAttributesMap(null, null);
        assertSame(emptyMap(), attributesMap);

        attributesMap = getAttributesMap(super.testTypeElement, null);
        assertSame(emptyMap(), attributesMap);

        attributesMap = getAttributesMap(null);
        assertSame(emptyMap(), attributesMap);
    }

    @Test
    void testGetElementValuesOnAnnotatedClass() {
        Map<ExecutableElement, AnnotationValue> elementValues = getElementValues(super.testTypeElement, Service.class);
        assertServiceAttributes(elementValues);

        elementValues = getElementValues(super.testTypeElement, Service.class, false);
        assertServiceAttributes(elementValues);
    }

    @Test
    void testGetElementValuesOnAnnotatedMethod() {
        ExecutableElement method = findMethod(super.testTypeElement, "echo", String.class);
        Map<ExecutableElement, AnnotationValue> elementValues = getElementValues(method, Cacheable.class, false);
        assertEquals(1, elementValues.size());
        assertAttributeEntry(elementValues, "cacheNames", ofArray("cache-1", "cache-2"));

        elementValues = getElementValues(method, Cacheable.class, true);
        assertEquals(9, elementValues.size());
        assertAttributeEntry(elementValues, "value", EMPTY_STRING_ARRAY);
        assertAttributeEntry(elementValues, "cacheNames", ofArray("cache-1", "cache-2"));
        assertAttributeEntry(elementValues, "key", EMPTY_STRING);
        assertAttributeEntry(elementValues, "keyGenerator", EMPTY_STRING);
        assertAttributeEntry(elementValues, "cacheManager", EMPTY_STRING);
        assertAttributeEntry(elementValues, "cacheResolver", EMPTY_STRING);
        assertAttributeEntry(elementValues, "condition", EMPTY_STRING);
        assertAttributeEntry(elementValues, "unless", EMPTY_STRING);
        assertAttributeEntry(elementValues, "sync", false);
    }

    @Test
    void testGetElementValuesOnNull() {
        Map<ExecutableElement, AnnotationValue> elementValues = getElementValues(null);
        assertSame(emptyMap(), elementValues);
    }

    @Test
    void testGetElementTypes() {
        assertElementTypes(Service.class, TYPE);
        assertElementTypes(ServiceMode.class, TYPE);
        assertElementTypes(ComponentScans.class, TYPE);
        assertElementTypes(TestAnnotation.class, TYPE);
    }

    void assertElementTypes(Class<? extends Annotation> annotationClass, ElementType... expectedElementTypes) {
        AnnotationMirror annotationMirror = findAnnotation(super.testTypeElement, annotationClass);
        assertArrayEquals(expectedElementTypes, getElementTypes(annotationMirror));
    }

    @Test
    void testGetElementTypesOnNull() {
        assertSame(EMPTY_ELEMENT_TYPE_ARRAY, getElementTypes((AnnotationMirror) null));
        assertSame(EMPTY_ELEMENT_TYPE_ARRAY, getElementTypes((DeclaredType) null));
    }

    void assertServiceAttributes(Map<ExecutableElement, AnnotationValue> attributes) {
        assertEquals(1, attributes.size());
        assertAttributeEntry(attributes, "value", "testService");
    }

    void assertAttributeEntry(Map<ExecutableElement, AnnotationValue> attributes, String attributeName, Object attributeValue) {
        for (Entry<ExecutableElement, AnnotationValue> entry : attributes.entrySet()) {
            ExecutableElement attributeMethod = entry.getKey();
            if (matchesAttributeMethod(attributeMethod, attributeName)) {
                assertAttributeEntry(entry, attributeName, attributeValue);
                break;
            }
        }
    }

    void assertAttributeEntry(Entry<ExecutableElement, AnnotationValue> attributeEntry, String attributeName, Object expectedAttributeValue) {
        assertNotNull(attributeEntry);

        ExecutableElement attributeMethod = attributeEntry.getKey();
        AnnotationValue attributeValue = attributeEntry.getValue();
        assertNotNull(attributeMethod);
        assertNotNull(attributeValue);

        assertEquals(attributeName, getAttributeName(attributeMethod));
        assertTrue(matchesAttributeMethod(attributeMethod, getAttributeName(attributeMethod)));

        Object value = getAttribute(attributeEntry);
        Class<?> attributeValueClass = value.getClass();
        if (isArray(attributeValueClass)) {
            Class<?> componentType = attributeValueClass.getComponentType();
            if (String.class.equals(componentType)) {
                assertArrayEquals((String[]) expectedAttributeValue, (String[]) value);
            }
        } else {
            assertEquals(expectedAttributeValue, value);
        }
    }

    private void assertFindMetaAnnotation(Element element, Class<? extends Annotation> annotationClass) {
        assertAnnotation(findMetaAnnotation(element, annotationClass), annotationClass);
    }

    private void assertFindMetaAnnotation(Element element, String annotationClassName) {
        assertAnnotation(findMetaAnnotation(element, annotationClassName), annotationClassName);
    }

    private void assertFindAnnotation(Class<? extends Annotation> annotationClass) {
        assertAnnotation(findAnnotation(super.testTypeMirror, annotationClass), annotationClass);
        assertAnnotation(findAnnotation(super.testTypeElement, annotationClass), annotationClass);
        assertAnnotation(findAnnotation(super.testTypeMirror, annotationClass.getName()), annotationClass);
        assertAnnotation(findAnnotation(super.testTypeElement, annotationClass.getName()), annotationClass);
    }

    private void asserGetAnnotation(Class<? extends Annotation> annotationClass) {
        AnnotationMirror annotation = getAnnotation(super.testTypeElement, annotationClass);
        assertAnnotation(annotation, annotationClass);
    }

    private void asserGetAnnotation(String annotationClassName) {
        AnnotationMirror annotation = getAnnotation(super.testTypeElement, annotationClassName);
        assertAnnotation(annotation, annotationClassName);
    }

    private void assertGetAnnotations(Class<? extends Annotation> annotationClass) {
        List<AnnotationMirror> annotations = getAnnotations(super.testTypeElement, annotationClass);
        assertEquals(1, annotations.size());
        assertAnnotation(annotations.get(0), annotationClass);
    }

    private void assertGetAnnotations(String annotationClassName) {
        List<AnnotationMirror> annotations = getAnnotations(super.testTypeElement, annotationClassName);
        assertEquals(1, annotations.size());
        assertAnnotation(annotations.get(0), annotationClassName);
    }

    private void assertAnnotation(AnnotationMirror annotation, Class<? extends Annotation> annotationClass) {
        assertTrue(matchesAnnotationType(annotation, annotationClass));
        assertAnnotation(annotation, annotationClass.getName());
    }

    private void assertAnnotation(AnnotationMirror annotation, String annotationClassName) {
        assertEquals(annotation.getAnnotationType().toString(), annotationClassName);
    }
}
