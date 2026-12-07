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
package io.microsphere.net;

import io.microsphere.net.console.ConsoleURLConnection;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.MalformedURLException;
import java.net.URL;
import java.net.URLConnection;
import java.util.List;

import static io.microsphere.collection.Lists.ofList;
import static java.net.Proxy.NO_PROXY;
import static java.util.Collections.emptyList;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link CompositeSubProtocolURLConnectionFactory} Test
 *
 * @author <a href="mailto:mercyblitz@gmail.com">Mercy</a>
 * @since 1.0.0
 */
class CompositeSubProtocolURLConnectionFactoryTest {

    private CompositeSubProtocolURLConnectionFactory composite;

    @BeforeEach
    void setUp() {
        this.composite = new CompositeSubProtocolURLConnectionFactory();
    }

    @Test
    void test() throws IOException {
        CompositeSubProtocolURLConnectionFactory composite = this.composite;
        ConsoleSubProtocolURLConnectionFactory instance = new ConsoleSubProtocolURLConnectionFactory();
        composite.add(instance);

        URL url = new URL("ftp://...");
        List<String> subProtocols = emptyList();
        if (composite.supports(url, subProtocols)) {
            URLConnection urlConnection = composite.create(url, subProtocols, NO_PROXY);
            assertEquals(ConsoleURLConnection.class, urlConnection.getClass());
        }

        composite.remove(instance);
        assertFalse(composite.supports(url, subProtocols));

        composite.add(instance, instance);
        composite.remove(instance);
        assertFalse(composite.supports(url, subProtocols));
    }

    @Test
    void testRemove() {
        CompositeSubProtocolURLConnectionFactory composite = this.composite;
        assertFalse(composite.remove(null));
        assertFalse(composite.remove(composite));

        FalseSubProtocolURLConnectionFactory factory = new FalseSubProtocolURLConnectionFactory();
        composite.addInternal(factory);
        assertTrue(composite.remove(factory));
    }

    @Test
    void testSupports() throws MalformedURLException {
        CompositeSubProtocolURLConnectionFactory composite = this.composite;

        URL url = new URL("ftp://...");

        assertFalse(composite.supports(url, ofList("test")));

        FalseSubProtocolURLConnectionFactory factory = new FalseSubProtocolURLConnectionFactory();

        composite.addInternal(factory);
        assertFalse(composite.supports(url, ofList("test")));
    }

    /**
     * Regression test for issue #317 : create() must throw a contextual {@link IOException}
     * when no factory supports the URL, instead of an obscure IndexOutOfBoundsException
     * caused by {@code factories.get(-1)}.
     */
    @Test
    void testCreateOnNoFactorySupports() throws MalformedURLException {
        CompositeSubProtocolURLConnectionFactory composite = this.composite;
        URL url = new URL("ftp://...");
        List<String> subProtocols = emptyList();

        // Empty composite
        IOException thrown = assertThrows(IOException.class, () -> composite.create(url, subProtocols, NO_PROXY));
        assertTrue(thrown.getMessage().contains(String.valueOf(url)));

        // A factory exists but does not support the URL
        composite.addInternal(new FalseSubProtocolURLConnectionFactory());
        assertThrows(IOException.class, () -> composite.create(url, subProtocols, NO_PROXY));
    }

    @Test
    void testCreate() throws IOException {
        CompositeSubProtocolURLConnectionFactory composite = this.composite;
        composite.add(new ConsoleSubProtocolURLConnectionFactory());

        URL url = new URL("ftp://...");
        List<String> subProtocols = emptyList();
        URLConnection urlConnection = composite.create(url, subProtocols, NO_PROXY);
        assertEquals(ConsoleURLConnection.class, urlConnection.getClass());
    }

    @Test
    void testSelectFactory() throws MalformedURLException {
        CompositeSubProtocolURLConnectionFactory composite = this.composite;
        URL url = new URL("ftp://...");
        List<String> subProtocols = ofList("test");

        // No factories at all
        assertNull(composite.selectFactory(url, subProtocols));

        // Only a non-supporting factory
        FalseSubProtocolURLConnectionFactory factory = new FalseSubProtocolURLConnectionFactory();
        composite.addInternal(factory);
        assertNull(composite.selectFactory(url, subProtocols));

        // A supporting factory is selected (sorted after the non-supporting one)
        composite.add(new ConsoleSubProtocolURLConnectionFactory());
        SubProtocolURLConnectionFactory selected = composite.selectFactory(url, subProtocols);
        assertEquals(ConsoleSubProtocolURLConnectionFactory.class, selected.getClass());
    }
}
