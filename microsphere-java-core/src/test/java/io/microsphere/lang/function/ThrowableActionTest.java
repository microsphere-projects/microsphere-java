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
package io.microsphere.lang.function;

import io.microsphere.Loggable;

import org.junit.jupiter.api.Test;

import java.util.function.Consumer;

import static io.microsphere.lang.function.ThrowableAction.execute;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * {@link ThrowableAction} Test
 *
 * @since 1.0.0
 */
class ThrowableActionTest implements Loggable {

    private final ThrowableAction action = () -> {
        log("ThrowableAction#execute()");
    };

    private final ThrowableAction exceptionalAction = () -> {
        throw new Exception("Test");
    };

    @Test
    void testExecute() throws Throwable {
        action.execute();
        assertThrows(Exception.class, exceptionalAction::execute);
    }

    @Test
    void testExecuteWithThrowableAction() {
        execute(action);
        assertThrows(RuntimeException.class, () -> execute(exceptionalAction));
    }

    @Test
    void testExecuteWithThrowableActionOnNull() {
        assertThrows(NullPointerException.class, () -> execute(null));
    }

    @Test
    void testExecuteWithThrowableActionAndConsumer() {
        execute(action, e -> {
        });

        assertThrows(RuntimeException.class, () -> execute(exceptionalAction, e -> {
            throw new RuntimeException(e);
        }));
    }

    @Test
    void testExecuteWithThrowableActionAndConsumerOnNull() {
        assertThrows(IllegalArgumentException.class, () -> execute(null, e -> {
        }));
        assertThrows(IllegalArgumentException.class, () -> execute(action, null));
        assertThrows(IllegalArgumentException.class, () -> action.execute((Consumer<Throwable>) null));
    }

    @Test
    void testExecuteWithConsumerHandlesException() {
        StringBuilder message = new StringBuilder();
        exceptionalAction.execute(e -> message.append(e.getMessage()));
        assertEquals("Test", message.toString());
    }
}
