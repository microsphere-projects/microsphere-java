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

import io.microsphere.lang.MutableInteger;
import io.microsphere.util.ValueHolder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static io.microsphere.collection.Lists.ofList;
import static io.microsphere.lang.Prioritized.MAX_PRIORITY;
import static io.microsphere.util.ValueHolder.of;
import static java.util.Collections.emptyList;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link DirectEventDispatcher} Test
 *
 * @since 1.0.0
 */
class DirectEventDispatcherTest {

    private DirectEventDispatcher dispatcher;

    private EchoEventListener echoEventListener;

    private EchoEventListener2 echoEventListener2;

    @BeforeEach
    void setUp() {
        dispatcher = new DirectEventDispatcher();
        dispatcher.removeAllEventListeners();
        echoEventListener = new EchoEventListener();
        echoEventListener2 = new EchoEventListener2();
    }

    @Test
    void testGetExecutor() {
        assertNotNull(dispatcher.getExecutor());
    }

    @Test
    void testGetAllListeners() {
        assertTrue(dispatcher.getAllEventListeners().isEmpty());
    }

    @Test
    void testSingleListener() {
        // add two listeners
        dispatcher.addEventListener(echoEventListener);
        dispatcher.addEventListener(echoEventListener2);
        assertEquals(ofList(echoEventListener2, echoEventListener), dispatcher.getAllEventListeners());

        // add a duplicated listener
        dispatcher.addEventListener(echoEventListener);
        assertEquals(ofList(echoEventListener2, echoEventListener), dispatcher.getAllEventListeners());

        // remove
        dispatcher.removeEventListener(echoEventListener);
        assertEquals(ofList((EventListener) echoEventListener2), dispatcher.getAllEventListeners());

        dispatcher.removeEventListener(echoEventListener2);
        assertEquals(emptyList(), dispatcher.getAllEventListeners());
    }

    @Test
    void testMultipleListeners() {

        // add two listeners
        dispatcher.addEventListeners(echoEventListener, echoEventListener2);
        assertEquals(ofList(echoEventListener2, echoEventListener), dispatcher.getAllEventListeners());

        // remove all listeners
        dispatcher.removeAllEventListeners();
        assertEquals(emptyList(), dispatcher.getAllEventListeners());

        // add the duplicated listeners
        dispatcher.addEventListeners(echoEventListener, echoEventListener, echoEventListener2);
        assertEquals(ofList(echoEventListener2, echoEventListener), dispatcher.getAllEventListeners());

        // remove all listeners
        dispatcher.removeAllEventListeners();
        assertEquals(emptyList(), dispatcher.getAllEventListeners());

        dispatcher.addEventListeners(ofList(echoEventListener, echoEventListener, echoEventListener2));
        assertEquals(ofList(echoEventListener2, echoEventListener), dispatcher.getAllEventListeners());

        dispatcher.removeEventListeners(ofList(echoEventListener, echoEventListener, echoEventListener2));
        assertEquals(emptyList(), dispatcher.getAllEventListeners());
    }

    @Test
    void testDispatchEvent() {

        dispatcher.addEventListener(echoEventListener);

        // dispatch a Event
        dispatcher.dispatch(new Event("Test") {
        });

        // no-op occurs
        assertEquals(0, echoEventListener.getEventOccurs());

        // dispatch a EchoEvent
        dispatcher.dispatch(new EchoEvent("Hello,World"));

        // event has been handled
        assertEquals(1, echoEventListener.getEventOccurs());

        dispatcher.addEventListener(echoEventListener2);

        // reset the listeners
        setUp();
        dispatcher.addEventListeners(echoEventListener, echoEventListener2);

        // dispatch a Event
        dispatcher.dispatch(new Event("Test") {
        });

        // echoEventListener will be not triggered + 0
        // echoEventListener2 will be triggered    + 1
        assertEquals(0, echoEventListener.getEventOccurs());
        assertEquals(1, echoEventListener2.getEventOccurs());

        // dispatch a EchoEvent
        // echoEventListener and echoEventListener2 are triggered both (+1)
        dispatcher.dispatch(new EchoEvent("Hello,World"));
        assertEquals(1, echoEventListener.getEventOccurs());
        assertEquals(2, echoEventListener2.getEventOccurs());

        // both +1
        dispatcher.dispatch(new EchoEvent("2019"));
        assertEquals(2, echoEventListener.getEventOccurs());
        assertEquals(3, echoEventListener2.getEventOccurs());
    }

    @Test
    void testAddEventListenerOnLambdaForm() {
        ValueHolder<Event> eventHolder = of(null);

        MutableInteger counter = new MutableInteger(0);

        EventListener<?> eventListener = event -> {
            eventHolder.setValue(event);
            counter.incrementAndGet();
        };

        EventListener<EchoEvent> echoEventEventListener = event -> {
            eventHolder.setValue(event);
            counter.incrementAndGet();
        };

        this.dispatcher.addEventListener(eventListener);
        this.dispatcher.addEventListener(echoEventEventListener);

        Event event = new Event("Test") {
        };

        this.dispatcher.dispatch(event);
        assertSame(eventHolder.getValue(), event);
        assertEquals(1, counter.get());

        event = new EchoEvent("Hello,World");
        this.dispatcher.dispatch(event);
        assertSame(eventHolder.getValue(), event);
        assertEquals(3, counter.get());
    }

    /**
     * Regression test for issue #320 : a listener exception must not break the dispatch
     * chain — the remaining listeners still receive the event, and the failure is logged
     * instead of being swallowed.
     */
    @Test
    void testDispatchOnListenerException() {
        EventListener<EchoEvent> failingListener = new EventListener<EchoEvent>() {

            @Override
            public void onEvent(EchoEvent event) {
                throw new IllegalStateException("intentional failure");
            }

            @Override
            public int getPriority() {
                return MAX_PRIORITY; // dispatched first
            }
        };

        // The failing listener is dispatched first
        this.dispatcher.addEventListeners(failingListener, echoEventListener, echoEventListener2);

        assertDoesNotThrow(() -> this.dispatcher.dispatch(new EchoEvent("Hello,World")));

        // The listeners after the failing one still received the event
        assertEquals(1, echoEventListener.getEventOccurs());
        assertEquals(1, echoEventListener2.getEventOccurs());
    }

    /**
     * Regression test for issue #320 : dispatching (read) while registering/unregistering
     * listeners (write) must not throw ConcurrentModificationException or corrupt the
     * listener lists.
     */
    @Test
    void testConcurrentDispatchAndRegistration() throws InterruptedException {
        this.dispatcher.addEventListeners(echoEventListener, echoEventListener2);

        final int writerThreads = 2, readerThreads = 2, iterations = 200;
        Queue<Throwable> errors = new ConcurrentLinkedQueue<>();
        CountDownLatch done = new CountDownLatch(writerThreads + readerThreads);

        for (int i = 0; i < writerThreads; i++) {
            new Thread(() -> {
                try {
                    for (int j = 0; j < iterations; j++) {
                        EventListener<EchoEvent> transientListener = new EventListener<EchoEvent>() {
                            @Override
                            public void onEvent(EchoEvent event) {
                            }
                        };
                        this.dispatcher.addEventListener(transientListener);
                        this.dispatcher.removeEventListener(transientListener);
                    }
                } catch (Throwable t) {
                    errors.add(t);
                } finally {
                    done.countDown();
                }
            }, "event-writer-" + i).start();
        }

        for (int i = 0; i < readerThreads; i++) {
            new Thread(() -> {
                try {
                    for (int j = 0; j < iterations; j++) {
                        this.dispatcher.dispatch(new EchoEvent("concurrent-" + j));
                        this.dispatcher.getAllEventListeners();
                    }
                } catch (Throwable t) {
                    errors.add(t);
                } finally {
                    done.countDown();
                }
            }, "event-reader-" + i).start();
        }

        assertTrue(done.await(30, TimeUnit.SECONDS));
        assertTrue(errors.isEmpty(), "Concurrent dispatch/registration failures : " + errors);
    }
}
