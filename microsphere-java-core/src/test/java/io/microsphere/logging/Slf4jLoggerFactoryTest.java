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
package io.microsphere.logging;

import org.junit.jupiter.api.Test;

import java.util.List;

import static io.microsphere.lang.Prioritized.NORMAL_PRIORITY;
import static io.microsphere.logging.LoggerFactory.loadFactories;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link Slf4jLoggerFactory} Test
 *
 * @author <a href="mailto:mercyblitz@gmail.com">Mercy<a/>
 * @see Slf4jLoggerFactory
 * @since 1.0.0
 */
class Slf4jLoggerFactoryTest extends AbstractLoggerTest {

    @Override
    protected Logger createLogger() {
        return new Slf4jLoggerFactory().createLogger(Slf4jLoggerFactoryTest.class.getName());
    }

    @Test
    void testCreateLoggerType() {
        Logger logger = new Slf4jLoggerFactory().createLogger("test");
        assertInstanceOf(Slf4jLoggerFactory.Slf4jLogger.class, logger);
        assertEquals("test", logger.getName());
    }

    @Test
    void testGetDelegateLoggerClassName() {
        assertEquals("org.slf4j.Logger", new Slf4jLoggerFactory().getDelegateLoggerClassName());
        assertEquals("org.slf4j.Logger", Slf4jLoggerFactory.SLF4J_LOGGER_CLASS_NAME);
    }

    @Test
    void testGetPriority() {
        assertEquals(NORMAL_PRIORITY, new Slf4jLoggerFactory().getPriority());
    }

    @Test
    void testSpiRegistration() {
        List<LoggerFactory> factories = loadFactories();
        assertTrue(factories.stream().anyMatch(f -> f.getClass() == Slf4jLoggerFactory.class),
                "Slf4jLoggerFactory should be registered via SPI");
        assertTrue(factories.stream().noneMatch(f -> f.getClass() == Sfl4jLoggerFactory.class),
                "The deprecated Sfl4jLoggerFactory should not be registered alongside its replacement");
    }
}
