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
package io.microsphere.util;

import io.microsphere.Loggable;
import io.microsphere.util.StopWatch.Task;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.concurrent.locks.LockSupport;

import static io.microsphere.constants.SymbolConstants.SPACE;
import static io.microsphere.util.StopWatch.Task.start;
import static java.util.concurrent.TimeUnit.MILLISECONDS;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link StopWatch} Test
 *
 * @author <a href="mailto:mercyblitz@gmail.com">Mercy</a>
 * @since 1.0.0
 */
class StopWatchTest implements Loggable {

    private static final String TEST_NAME = "test";

    private StopWatch stopWatch;

    @BeforeEach
    void setUp() {
        this.stopWatch = new StopWatch(TEST_NAME);
    }

    @Test
    void test() {
        this.stopWatch.start("1");
        LockSupport.parkNanos(100_000_000L);
        this.stopWatch.start("2");
        LockSupport.parkNanos(10_000_000L);
        this.stopWatch.stop();
        this.stopWatch.stop();
        Task currentTask = this.stopWatch.getCurrentTask();
        assertNull(currentTask);
        assertEquals(TEST_NAME, this.stopWatch.getId());
        assertEquals(0, this.stopWatch.getRunningTasks().size());
        assertEquals(2, this.stopWatch.getCompletedTasks().size());
        Task task = this.stopWatch.getCompletedTasks().get(1);
        assertEquals("1", task.getTaskName());
        assertFalse(task.isReentrant());
        assertTrue(task.getStartTimeNanos() > 0);
        assertTrue(task.getElapsedNanos() > 0);
        assertTrue(this.stopWatch.getTotalTimeNanos() > 0);
        assertTrue(this.stopWatch.getTotalTime(MILLISECONDS) > 0);
        log(this.stopWatch.toString());
    }

    @Test
    void testTask() {
        Task task = start(TEST_NAME);
        task.stop();
        assertSame(TEST_NAME, task.getTaskName());
        assertFalse(task.isReentrant());
        assertTrue(task.getStartTimeNanos() > 0);
        assertTrue(task.getElapsedNanos() > 0);
    }

    @Test
    void testTaskOnEquals() {
        Task task = start(TEST_NAME);
        assertEquals(task, task);
        assertEquals(task, start(TEST_NAME));
    }

    @Test
    void testTaskOnNotEquals() {
        Task task = start(TEST_NAME);
        assertFalse(task.equals(TEST_NAME));
    }

    @Test
    void testTaskHashCode() {
        Task task = start(TEST_NAME);
        assertEquals(task.hashCode(), start(TEST_NAME).hashCode());
    }

    @Test
    void testStartOnNullTaskName() {
        assertThrows(IllegalArgumentException.class, () -> this.stopWatch.start(null));
    }

    @Test
    void testStartOnEmptyTaskName() {
        assertThrows(IllegalArgumentException.class, () -> this.stopWatch.start(""));
    }

    @Test
    void testStartOnBlankTaskName() {
        assertThrows(IllegalArgumentException.class, () -> this.stopWatch.start(SPACE));
    }

    @Test
    void testStartOnAlreadyRunning() {
        assertThrows(IllegalStateException.class, () -> {
            this.stopWatch.start("1");
            this.stopWatch.start("1");
        });
    }

    @Test
    void testStartOnReentrant() {
        this.stopWatch.start("1", true);
        Task runningTask = this.stopWatch.getCurrentTask();
        assertEquals("1", runningTask.getTaskName());
        this.stopWatch.start("1");
        assertSame(runningTask, this.stopWatch.getCurrentTask());
    }

    @Test
    void testStopOnNoTaskRunning() {
        assertThrows(IllegalStateException.class, this.stopWatch::stop);
    }

    @Test
    void testGetCurrentTask() {
        this.stopWatch.start("1", true);
        Task currentTask = this.stopWatch.getCurrentTask();
        assertEquals("1", currentTask.getTaskName());

        currentTask = this.stopWatch.getCurrentTask(true);
        assertEquals("1", currentTask.getTaskName());

        assertNull(this.stopWatch.getCurrentTask());
        assertNull(this.stopWatch.getCurrentTask(true));
    }
}
