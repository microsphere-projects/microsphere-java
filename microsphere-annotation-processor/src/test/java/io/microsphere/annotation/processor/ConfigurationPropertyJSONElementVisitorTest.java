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
import io.microsphere.classloading.ManifestArtifactResourceResolver;
import io.microsphere.io.IOUtils;
import io.microsphere.io.StandardFileWatchService;
import io.microsphere.reflect.MethodUtils;
import io.microsphere.reflect.TypeUtils;
import io.microsphere.test.annotation.processing.AbstractAnnotationProcessingTest;
import io.microsphere.util.ServiceLoaderUtils;
import org.junit.jupiter.api.Test;

import javax.annotation.processing.ProcessingEnvironment;
import javax.lang.model.util.Elements;
import java.util.Set;

import static io.microsphere.annotation.processor.ConfigurationPropertyJSONElementVisitor.CONFIGURATION_PROPERTY_ANNOTATION_CLASS_NAME;
import static java.lang.reflect.Proxy.newProxyInstance;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link ConfigurationPropertyJSONElementVisitor} Test
 *
 * @author <a href="mailto:mercyblitz@gmail.com">Mercy</a>
 * @see ConfigurationPropertyJSONElementVisitor
 * @since 1.0.0
 */
class ConfigurationPropertyJSONElementVisitorTest extends AbstractAnnotationProcessingTest {

    @Override
    protected void addCompiledClasses(Set<Class<?>> compiledClasses) {
        compiledClasses.add(ManifestArtifactResourceResolver.class);
        compiledClasses.add(IOUtils.class);
        compiledClasses.add(StandardFileWatchService.class);
        compiledClasses.add(TypeUtils.class);
        compiledClasses.add(ServiceLoaderUtils.class);
        compiledClasses.add(MethodUtils.class);
        compiledClasses.add(ConfigurationProperty.class);
    }

    @Test
    void testConstants() {
        assertEquals("io.microsphere.annotation.ConfigurationProperty", CONFIGURATION_PROPERTY_ANNOTATION_CLASS_NAME);
    }

    @Test
    void testConstructorOnNullProcessingEnvironment() {
        assertThrows(IllegalArgumentException.class, () -> new ConfigurationPropertyJSONElementVisitor(null));
    }

    @Test
    void testConstructorOnMissingAnnotation() {
        ClassLoader classLoader = getClass().getClassLoader();
        Elements elements = (Elements) newProxyInstance(classLoader, new Class[]{Elements.class},
                (proxy, method, args) -> {
                    if ("getTypeElement".equals(method.getName())
                            && CONFIGURATION_PROPERTY_ANNOTATION_CLASS_NAME.equals(args[0])) {
                        return null;
                    }
                    return method.invoke(processingEnv.getElementUtils(), args);
                });
        ProcessingEnvironment missingAnnotationEnv = (ProcessingEnvironment) newProxyInstance(classLoader,
                new Class[]{ProcessingEnvironment.class}, (proxy, method, args) ->
                        "getElementUtils".equals(method.getName()) ? elements : method.invoke(processingEnv, args));

        assertThrows(IllegalArgumentException.class,
                () -> new ConfigurationPropertyJSONElementVisitor(missingAnnotationEnv));
    }

    @Test
    void testSupportsType() {
        ConfigurationPropertyJSONElementVisitor visitor = new ConfigurationPropertyJSONElementVisitor(super.processingEnv);
        assertTrue(visitor.supportsType(super.testTypeElement));
        assertTrue(visitor.supportsType(NULL_TYPE_ELEMENT));
    }

    @Test
    void testSetSourcesOnNoSource() {
        ConfigurationPropertyJSONElementVisitor visitor = new ConfigurationPropertyJSONElementVisitor(super.processingEnv);
        visitor.setSources(null, "noSource", null);
        assertNotNull(visitor);
    }
}
