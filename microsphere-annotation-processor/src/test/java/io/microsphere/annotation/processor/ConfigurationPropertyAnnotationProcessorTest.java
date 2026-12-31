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
import io.microsphere.json.JSONArray;
import io.microsphere.json.JSONObject;
import io.microsphere.test.annotation.processing.AbstractAnnotationProcessingTest;

import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.Test;

import javax.annotation.processing.AbstractProcessor;
import javax.annotation.processing.RoundEnvironment;
import javax.annotation.processing.SupportedAnnotationTypes;
import javax.lang.model.SourceVersion;
import javax.lang.model.element.TypeElement;
import javax.tools.JavaCompiler;
import javax.tools.JavaFileObject;
import javax.tools.SimpleJavaFileObject;
import javax.tools.StandardJavaFileManager;
import java.io.IOException;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;

import static io.microsphere.annotation.ConfigurationProperty.SYSTEM_PROPERTIES_SOURCE;
import static io.microsphere.collection.ListUtils.newArrayList;
import static io.microsphere.constants.ResourceConstants.CONFIGURATION_PROPERTY_METADATA_RESOURCE;
import static java.net.URI.create;
import static java.nio.file.Files.readAllBytes;
import static java.util.Arrays.asList;
import static java.util.Collections.emptySet;
import static javax.lang.model.SourceVersion.latestSupported;
import static javax.tools.StandardLocation.CLASS_OUTPUT;
import static javax.tools.ToolProvider.getSystemJavaCompiler;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static java.nio.charset.StandardCharsets.UTF_8;

/**
 * {@link ConfigurationPropertyAnnotationProcessor} Test
 *
 * @author <a href="mailto:mercyblitz@gmail.com">Mercy</a>
 * @see ConfigurationPropertyAnnotationProcessor
 * @since 1.0.0
 */
class ConfigurationPropertyAnnotationProcessorTest extends AbstractAnnotationProcessingTest {

    /**
     * The test field annotated with {@link ConfigurationProperty @ConfigurationProperty}
     */
    @ConfigurationProperty(
            name = "test.metadata.property.name",
            type = String.class,
            defaultValue = "test-property-default-value",
            required = true,
            description = "The test property",
            source = SYSTEM_PROPERTIES_SOURCE
    )
    private String testProperty;

    @Test
    void testResolveMetadataOnEmptySet() {
        ConfigurationPropertyAnnotationProcessor processor = newProcessor();
        processor.resolveMetadata(emptySet());
        assertEquals("[]", processor.toJSON());
    }

    /**
     * Compiles a generated annotated class to exercise metadata collection across processing rounds,
     * then verifies the resource written in the final round.
     */
    @Test
    void testResolveMetadataOnMultipleRounds(@TempDir Path outputDirectory) throws Throwable {
        JavaCompiler compiler = getSystemJavaCompiler();
        JavaFileObject source = new SimpleJavaFileObject(create("string:///generated/FirstRoundProperties.java"), JavaFileObject.Kind.SOURCE) {
            @Override
            public CharSequence getCharContent(boolean ignoreEncodingErrors) {
                return "package generated;\n" +
                        "public class FirstRoundProperties {\n" +
                        "    @io.microsphere.annotation.ConfigurationProperty(name = \"first.round.property\", type = String.class)\n" +
                        "    private String property;\n" +
                        "}";
            }
        };

        try (StandardJavaFileManager fileManager = compiler.getStandardFileManager(null, null, null)) {
            fileManager.setLocation(CLASS_OUTPUT, asList(outputDirectory.toFile()));
            JavaCompiler.CompilationTask task = compiler.getTask(null, fileManager, null, null, null, asList(source));
            task.setProcessors(asList(new ConfigurationPropertyAnnotationProcessor(), new SecondRoundSourceProcessor()));
            assertTrue(task.call());
        }

        Path metadataResource = outputDirectory.resolve(CONFIGURATION_PROPERTY_METADATA_RESOURCE);
        JSONArray jsonArray = new JSONArray(new String(readAllBytes(metadataResource), UTF_8));
        List<String> propertyNames = newArrayList();
        List<String> spiPropertyNames = newArrayList();

        for (int i = 0; i < jsonArray.length(); i++) {
            JSONObject property = jsonArray.getJSONObject(i);
            String name = property.getString("name");
            propertyNames.add(name);
            if ("io.microsphere.annotation.processor.TestConfigurationPropertyLoader".equals(
                    property.getJSONObject("metadata").getString("declaredClass"))) {
                spiPropertyNames.add(name);
            }
        }

        assertEquals(1L, propertyNames.stream().filter("first.round.property"::equals).count());
        assertEquals(1L, propertyNames.stream().filter("second.round.property"::equals).count());
        assertEquals(new TestConfigurationPropertyLoader().load().size(), spiPropertyNames.size());
        for (int i = 1; i <= spiPropertyNames.size(); i++) {
            String expectedName = "test-name-" + i;
            assertEquals(1L, spiPropertyNames.stream().filter(expectedName::equals).count());
        }
    }

    private ConfigurationPropertyAnnotationProcessor newProcessor() {
        ConfigurationPropertyAnnotationProcessor processor = new ConfigurationPropertyAnnotationProcessor();
        processor.init(super.processingEnv);
        return processor;
    }

    @SupportedAnnotationTypes("*")
    private static class SecondRoundSourceProcessor extends AbstractProcessor {

        private boolean sourceGenerated;

        @Override
        public boolean process(Set<? extends TypeElement> annotations, RoundEnvironment roundEnv) {
            if (!roundEnv.processingOver() && !this.sourceGenerated) {
                this.sourceGenerated = true;
                try (Writer writer = processingEnv.getFiler().createSourceFile("generated.SecondRoundProperties").openWriter()) {
                    writer.write("package generated;\n" +
                            "public class SecondRoundProperties {\n" +
                            "    @io.microsphere.annotation.ConfigurationProperty(name = \"second.round.property\", type = String.class)\n" +
                            "    private String property;\n" +
                            "}");
                } catch (IOException e) {
                    throw new IllegalStateException(e);
                }
            }
            return false;
        }

        @Override
        public SourceVersion getSupportedSourceVersion() {
            return latestSupported();
        }
    }
}
