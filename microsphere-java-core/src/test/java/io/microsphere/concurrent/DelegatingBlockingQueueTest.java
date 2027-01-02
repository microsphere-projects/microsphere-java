package io.microsphere.concurrent;

import io.microsphere.collection.MutableQueueTest;
import org.junit.jupiter.api.Test;

import java.util.Iterator;
import java.util.LinkedList;
import java.util.NoSuchElementException;
import java.util.Spliterator;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingDeque;
import java.util.stream.Stream;

import static io.microsphere.collection.ListUtils.newLinkedList;
import static io.microsphere.collection.Lists.ofList;
import static io.microsphere.collection.QueueUtils.emptyQueue;
import static io.microsphere.util.ArrayUtils.ofArray;
import static java.lang.Integer.MAX_VALUE;
import static java.lang.System.identityHashCode;
import static java.util.concurrent.TimeUnit.SECONDS;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link DelegatingBlockingQueue} Test
 *
 * @author <a href="mailto:mercyblitz@gmail.com">Mercy</a>
 * @see DelegatingBlockingQueue
 * @since 1.0.0
 */
class DelegatingBlockingQueueTest extends MutableQueueTest<DelegatingBlockingQueue<Object>> {

    private BlockingQueue<Integer> delegate = new LinkedBlockingDeque<>();

    private DelegatingBlockingQueue<Integer> queue = new DelegatingBlockingQueue<>(this.delegate);

    @Override
    protected DelegatingBlockingQueue newInstance() {
        return this.queue;
    }

    @Override
    protected DelegatingBlockingQueue newComparedInstance(DelegatingBlockingQueue source) {
        return new DelegatingBlockingQueue(source);
    }

    @Override
    protected boolean supportsNullElement() {
        return false;
    }

    @Test
    void testCollectionOperations() {
        this.queue.clear();

        // test add
        assertTrue(queue.add(1));

        // test size
        assertEquals(1, queue.size());

        // test isEmpty
        assertFalse(queue.isEmpty());

        // test toArray()
        Object[] array = queue.toArray();
        assertArrayEquals(ofArray(1), array);

        // test toArray(Object[])
        array = queue.toArray(new Object[1]);
        assertArrayEquals(ofArray(1), array);

        // test contains
        assertTrue(queue.contains(1));

        // test containsAll
        assertTrue(queue.containsAll(ofList(1)));
        assertFalse(queue.containsAll(ofList(1, 2)));

        // test addAll
        assertTrue(queue.addAll(ofList(2, 3)));

        // test removeAll
        assertTrue(queue.removeAll(ofList(2)));

        // test removeIf
        assertTrue(queue.removeIf(i -> i == 3));

        // test retainAll
        assertFalse(queue.retainAll(ofList(1)));

        // test clear
        queue.clear();
    }

    @Test
    void testEqualsAndHashCode() {
        this.queue.clear();
        // test equals
        assertEquals(queue, queue);
        assertEquals(queue, delegate);
        assertEquals(queue, new DelegatingBlockingQueue<>(delegate));
        assertNotEquals(queue, emptyQueue());

        // test hashCode
        assertEquals(identityHashCode(delegate), queue.hashCode());
    }

    @Test
    void testBlockingOperations() throws Throwable {
        this.queue.clear();
        // test offer
        assertTrue(queue.offer(1));
        assertTrue(queue.offer(2, 1, SECONDS));

        // test put
        queue.put(3);

        // test take
        assertEquals(1, queue.take());

        // test peek
        assertEquals(2, queue.peek());

        // test element
        assertEquals(2, queue.element());

        // test poll
        assertEquals(2, queue.poll());
        assertEquals(3, queue.poll(1, SECONDS));
    }

    @Test
    void testRemoveAndRemainingCapacity() {
        this.queue.clear();
        // test remove
        assertThrows(NoSuchElementException.class, queue::remove);
        assertFalse(queue.remove(1));
        assertFalse(queue.remove(2));
        assertFalse(queue.remove(3));

        // test remainingCapacity
        assertEquals(MAX_VALUE, queue.remainingCapacity());
    }

    @Test
    void testDrainTo() {
        this.queue.clear();
        // test drainTo
        queue.offer(1);
        queue.offer(2);
        queue.offer(3);
        LinkedList<Integer> values = newLinkedList();
        assertEquals(3, queue.drainTo(values));
        assertTrue(queue.isEmpty());
        assertEquals(ofList(1, 2, 3), values);
        values.clear();

        queue.offer(1);
        queue.offer(2);
        queue.offer(3);
        assertEquals(1, queue.drainTo(values, 1));
        assertEquals(ofList(1), values);
    }

    @Test
    void testSpliterator() {
        this.queue.clear();
        queue.offer(2);
        queue.offer(3);

        // test spliterator
        Spliterator<Integer> spliterator = queue.spliterator();
        spliterator.tryAdvance(i -> assertEquals(2, i));
        spliterator.forEachRemaining(i -> assertEquals(3, i));
        queue.clear();
    }

    @Test
    void testStreamOperations() {
        this.queue.clear();
        // test stream()
        queue.offer(1);
        Stream<Integer> stream = queue.stream();
        stream.forEach(i -> assertEquals(1, i));

        // test parallelStream
        Stream<Integer> parallelStream = queue.parallelStream();
        parallelStream.forEach(i -> assertEquals(1, i));

        // test forEach
        queue.forEach(i -> assertEquals(1, i));
    }

    @Test
    void testIterator() {
        this.queue.clear();
        queue.offer(1);

        // test iterator
        Iterator<Integer> iterator = queue.iterator();
        assertTrue(iterator.hasNext());
        assertEquals(1, iterator.next());
    }

    @Test
    void testToString() {
        this.queue.clear();
        // test toString
        assertEquals(queue.toString(), delegate.toString());
    }
}
