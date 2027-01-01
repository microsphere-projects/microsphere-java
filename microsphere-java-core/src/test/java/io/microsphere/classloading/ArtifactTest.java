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
package io.microsphere.classloading;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.net.URL;

import static io.microsphere.AbstractTestCase.TEST_CLASS_LOADER;
import static io.microsphere.classloading.Artifact.UNKNOWN;
import static io.microsphere.classloading.Artifact.WILDCARD;
import static io.microsphere.classloading.Artifact.create;
import static io.microsphere.constants.SymbolConstants.HYPHEN;
import static io.microsphere.util.ClassLoaderUtils.getClassResource;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link Artifact} Test
 *
 * @author <a href="mailto:mercyblitz@gmail.com">Mercy<a/>
 * @see Artifact
 * @since 1.0.0
 */
class ArtifactTest {

    private static final String ARTIFACT_ID = "microsphere-core";

    private static final String VERSION = "1.0.0";

    private static final URL LOCATION = getClassResource(TEST_CLASS_LOADER, ArtifactTest.class);

    private Artifact artifact;

    @BeforeEach
    void setUp() {
        this.artifact = create(ARTIFACT_ID, VERSION, LOCATION);
    }

    @Test
    void testCreateOnArtifactId() {
        Artifact artifact = create(ARTIFACT_ID);
        assertEquals(ARTIFACT_ID, artifact.getArtifactId());
        assertEquals(UNKNOWN, artifact.getVersion());
        assertNull(artifact.getLocation());
    }

    @Test
    void testCreateOnArtifactIdAndVersion() {
        Artifact artifact = create(ARTIFACT_ID, VERSION);
        assertEquals(ARTIFACT_ID, artifact.getArtifactId());
        assertEquals(VERSION, artifact.getVersion());
        assertNull(artifact.getLocation());
    }

    @Test
    void testCreateOnArtifactIdAndVersionAndLocation() {
        Artifact artifact = create(ARTIFACT_ID, VERSION, LOCATION);
        assertEquals(ARTIFACT_ID, artifact.getArtifactId());
        assertEquals(VERSION, artifact.getVersion());
        assertEquals(LOCATION, artifact.getLocation());
    }

    @Test
    void testEquals() {
        assertEquals(this.artifact, this.artifact);
        assertEquals(this.artifact, create(ARTIFACT_ID, VERSION, LOCATION));

        assertFalse(this.artifact.equals(null));
        assertFalse(this.artifact.equals("test"));
        assertNotEquals(create(ARTIFACT_ID), this.artifact);
        assertNotEquals(create(ARTIFACT_ID, VERSION), this.artifact);
        assertNotEquals(create(ARTIFACT_ID, HYPHEN), this.artifact);
        assertNotEquals(create(HYPHEN), this.artifact);
        assertNotEquals(create(HYPHEN, HYPHEN), this.artifact);
    }

    @Test
    void testHashCode() {
        assertEquals(artifact.hashCode(), create(ARTIFACT_ID, VERSION, LOCATION).hashCode());
    }

    @Test
    void testToString() {
        assertNotNull(artifact.toString());
    }

    @Test
    void testMatches() {
        assertTrue(create(WILDCARD, WILDCARD).matches(artifact));
        assertTrue(create(WILDCARD, WILDCARD).matches(artifact));
        assertTrue(create(ARTIFACT_ID, WILDCARD).matches(artifact));
        assertTrue(create(ARTIFACT_ID, VERSION).matches(artifact));
        assertFalse(create(VERSION).matches(artifact));
        assertFalse(create(ARTIFACT_ID, HYPHEN).matches(artifact));
        assertFalse(create(ARTIFACT_ID, HYPHEN).matches(null));
    }
}
