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

import io.microsphere.annotation.Nonnull;

/**
 * The {@link LoggerFactory} implementation for creating and managing SLF4J-based {@link Logger} instances.
 *
 * <p>The class name contains a typo: "Sfl4j" should be "Slf4j" (Simple Logging Facade for Java).
 * All behavior is inherited from {@link Slf4jLoggerFactory}; this class is kept only so that
 * existing code and SPI registrations referencing the old name keep working.
 *
 * @author <a href="mailto:mercyblitz@gmail.com">Mercy</a>
 * @see Slf4jLoggerFactory
 * @since 1.0.0
 * @deprecated The class name is misspelled. Use {@link Slf4jLoggerFactory} instead.
 * This class will be removed in a future release.
 */
@Deprecated
public class Sfl4jLoggerFactory extends Slf4jLoggerFactory {

    /**
     * Creates the legacy {@link Sfl4jLogger} so that the runtime type of loggers created
     * through this deprecated factory stays unchanged for backward compatibility.
     *
     * @param name the name of {@link Logger}
     * @return non-null
     */
    @Override
    @Nonnull
    public Logger createLogger(@Nonnull String name) {
        return new Sfl4jLogger(name);
    }

    /**
     * @deprecated Use {@link Slf4jLoggerFactory.Slf4jLogger} instead.
     */
    @Deprecated
    static class Sfl4jLogger extends Slf4jLoggerFactory.Slf4jLogger {

        protected Sfl4jLogger(@Nonnull String name) {
            super(name);
        }
    }
}
