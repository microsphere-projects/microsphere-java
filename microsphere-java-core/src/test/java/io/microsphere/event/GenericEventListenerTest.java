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
package io.microsphere.event;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static io.microsphere.event.EventDispatcher.newDefault;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * {@link GenericEventListener} Test
 *
 * @since 1.0.0
 */
class GenericEventListenerTest {

    private EventDispatcher eventDispatcher;

    private MyGenericEventListener listener;

    @BeforeEach
    void setUp() {
        this.listener = new MyGenericEventListener();
        this.eventDispatcher = newDefault();
        this.eventDispatcher.addEventListener(listener);
    }

    @AfterEach
    void tearDown() {
        this.eventDispatcher.removeAllEventListeners();
    }

    @Test
    void testOnEvent() {
        String value = "Hello,World";
        EchoEvent echoEvent = new EchoEvent(value);
        eventDispatcher.dispatch(echoEvent);
        assertEquals(echoEvent, listener.getEchoEvent());
        assertEquals(value, listener.getEchoEvent().getSource());
    }

    class MyGenericEventListener extends GenericEventListener {

        private EchoEvent echoEvent;

        public void onEvent(EchoEvent echoEvent) {
            this.echoEvent = echoEvent;
        }

        public void event(EchoEvent echoEvent) {
            assertEquals("Hello,World", echoEvent.getSource());
        }

        public void event(EchoEvent echoEvent, Object arg) {
            this.echoEvent = echoEvent;
            assertNotNull(arg);
        }

        protected void notEvent(EchoEvent echoEvent) {
            this.echoEvent = echoEvent;
        }

        protected void notEvent(Object object) {
        }

        public EchoEvent getEchoEvent() {
            return echoEvent;
        }
    }
}
