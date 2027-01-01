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
package io.microsphere.collection;

import io.microsphere.Loggable;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Deque;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Queue;
import java.util.Set;

import static io.microsphere.AbstractTestCase.TEST_ELEMENT;
import static io.microsphere.AbstractTestCase.TEST_EMPTY_COLLECTION;
import static io.microsphere.AbstractTestCase.TEST_EMPTY_DEQUE;
import static io.microsphere.AbstractTestCase.TEST_EMPTY_LIST;
import static io.microsphere.AbstractTestCase.TEST_EMPTY_QUEUE;
import static io.microsphere.AbstractTestCase.TEST_EMPTY_SET;
import static io.microsphere.AbstractTestCase.TEST_NULL_CLASS;
import static io.microsphere.AbstractTestCase.TEST_NULL_COLLECTION;
import static io.microsphere.AbstractTestCase.TEST_NULL_DEQUE;
import static io.microsphere.AbstractTestCase.TEST_NULL_ENUMERATION;
import static io.microsphere.AbstractTestCase.TEST_NULL_ITERABLE;
import static io.microsphere.AbstractTestCase.TEST_NULL_ITERATOR;
import static io.microsphere.AbstractTestCase.TEST_NULL_LIST;
import static io.microsphere.AbstractTestCase.TEST_NULL_QUEUE;
import static io.microsphere.AbstractTestCase.TEST_NULL_SET;
import static io.microsphere.AbstractTestCase.TEST_NULL_STRING;
import static io.microsphere.AbstractTestCase.TEST_SINGLETON_DEQUE;
import static io.microsphere.AbstractTestCase.TEST_SINGLETON_LIST;
import static io.microsphere.AbstractTestCase.TEST_SINGLETON_QUEUE;
import static io.microsphere.AbstractTestCase.TEST_SINGLETON_SET;
import static io.microsphere.collection.CollectionUtils.addAll;
import static io.microsphere.collection.CollectionUtils.emptyDeque;
import static io.microsphere.collection.CollectionUtils.emptyIterable;
import static io.microsphere.collection.CollectionUtils.emptyIterator;
import static io.microsphere.collection.CollectionUtils.emptyQueue;
import static io.microsphere.collection.CollectionUtils.first;
import static io.microsphere.collection.CollectionUtils.isCollection;
import static io.microsphere.collection.CollectionUtils.isEmpty;
import static io.microsphere.collection.CollectionUtils.isNotEmpty;
import static io.microsphere.collection.CollectionUtils.singletonEnumeration;
import static io.microsphere.collection.CollectionUtils.singletonIterable;
import static io.microsphere.collection.CollectionUtils.singletonIterator;
import static io.microsphere.collection.CollectionUtils.size;
import static io.microsphere.collection.CollectionUtils.toIterable;
import static io.microsphere.collection.CollectionUtils.toIterator;
import static io.microsphere.collection.CollectionUtils.unmodifiableIterator;
import static io.microsphere.collection.ListUtils.newLinkedList;
import static io.microsphere.collection.Lists.ofList;
import static io.microsphere.collection.QueueUtils.EMPTY_DEQUE;
import static io.microsphere.collection.SetUtils.newHashSet;
import static java.util.Collections.emptyEnumeration;
import static java.util.Collections.emptyList;
import static java.util.Collections.singletonList;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link CollectionUtils} Test
 *
 * @author <a href="mailto:mercyblitz@gmail.com">Mercy</a>
 * @since 1.0.0
 */
class CollectionUtilsTest implements Loggable {

    @Test
    void testIsEmpty() {
        assertTrue(isEmpty(TEST_NULL_COLLECTION));
        assertTrue(isEmpty(TEST_NULL_LIST));
        assertTrue(isEmpty(TEST_NULL_SET));
        assertTrue(isEmpty(TEST_NULL_QUEUE));
        assertTrue(isEmpty(TEST_NULL_DEQUE));

        assertTrue(isEmpty(TEST_EMPTY_COLLECTION));
        assertTrue(isEmpty(TEST_EMPTY_LIST));
        assertTrue(isEmpty(TEST_EMPTY_SET));
        assertTrue(isEmpty(TEST_EMPTY_QUEUE));
        assertTrue(isEmpty(TEST_EMPTY_DEQUE));

        assertFalse(isEmpty(TEST_SINGLETON_LIST));
        assertFalse(isEmpty(TEST_SINGLETON_SET));
        assertFalse(isEmpty(TEST_SINGLETON_QUEUE));
        assertFalse(isEmpty(TEST_SINGLETON_DEQUE));
    }

    @Test
    void testIsNotEmpty() {

        assertFalse(isNotEmpty(TEST_NULL_COLLECTION));
        assertFalse(isNotEmpty(TEST_NULL_LIST));
        assertFalse(isNotEmpty(TEST_NULL_SET));
        assertFalse(isNotEmpty(TEST_NULL_QUEUE));
        assertFalse(isNotEmpty(TEST_NULL_DEQUE));

        assertFalse(isNotEmpty(TEST_EMPTY_COLLECTION));
        assertFalse(isNotEmpty(TEST_EMPTY_LIST));
        assertFalse(isNotEmpty(TEST_EMPTY_SET));
        assertFalse(isNotEmpty(TEST_EMPTY_QUEUE));
        assertFalse(isNotEmpty(TEST_EMPTY_DEQUE));

        assertTrue(isNotEmpty(TEST_SINGLETON_LIST));
        assertTrue(isNotEmpty(TEST_SINGLETON_SET));
        assertTrue(isNotEmpty(TEST_SINGLETON_QUEUE));
        assertTrue(isNotEmpty(TEST_SINGLETON_DEQUE));
    }

    @Test
    void testToIterable() {
        Iterable iterable = toIterable(emptyList());
        assertEmptyIterable(iterable);

        iterable = toIterable(emptyIterator());
        assertEmptyIterable(iterable);

        iterable = toIterable(emptyEnumeration());
        assertEmptyIterable(iterable);

        iterable = toIterable(emptyList());
        assertEmptyIterable(iterable);

        iterable = toIterable(TEST_NULL_ITERATOR);
        assertEmptyIterable(iterable);

        iterable = toIterable(TEST_NULL_COLLECTION);
        assertEmptyIterable(iterable);

        iterable = toIterable(TEST_NULL_ENUMERATION);
        assertEmptyIterable(iterable);

    }

    private void assertEmptyIterable(Iterable iterable) {
        assertEmptyIterator(iterable.iterator());
    }

    private void assertEmptyIterator(Iterator iterator) {
        assertFalse(iterator.hasNext());
        assertThrows(NoSuchElementException.class, iterator::next);
        assertThrows(IllegalStateException.class, iterator::remove);
    }

    @Test
    void testEmptyIterator() {
        assertSame(Collections.emptyIterator(), emptyIterator());
    }

    @Test
    void testEmptyIterable() {
        assertSame(EmptyIterable.INSTANCE, emptyIterable());
    }

    @Test
    void testSize() {
        assertEquals(0, size(TEST_NULL_ITERABLE));
        assertEquals(0, size(TEST_NULL_COLLECTION));
        assertEquals(0, size(TEST_NULL_LIST));
        assertEquals(0, size(TEST_NULL_SET));
        assertEquals(0, size(TEST_NULL_QUEUE));
        assertEquals(0, size(TEST_NULL_DEQUE));

        assertEquals(0, size(TEST_EMPTY_COLLECTION));
        assertEquals(0, size(TEST_EMPTY_LIST));
        assertEquals(0, size(TEST_EMPTY_SET));
        assertEquals(0, size(TEST_EMPTY_QUEUE));
        assertEquals(0, size(TEST_EMPTY_DEQUE));

        assertEquals(1, size(TEST_SINGLETON_LIST));
        assertEquals(1, size(TEST_SINGLETON_SET));
        assertEquals(1, size(TEST_SINGLETON_QUEUE));
        assertEquals(1, size(TEST_SINGLETON_DEQUE));

        assertEquals(1, size((Iterable) TEST_SINGLETON_LIST));
        assertEquals(1, size(singletonIterable(TEST_ELEMENT)));
    }

    @Test
    void testEquals() {
        assertFalse(CollectionUtils.equals(null, TEST_SINGLETON_LIST));
        assertFalse(CollectionUtils.equals(TEST_SINGLETON_LIST, null));

        assertTrue(CollectionUtils.equals(null, null));
        assertTrue(CollectionUtils.equals(TEST_EMPTY_LIST, TEST_EMPTY_SET));
        assertTrue(CollectionUtils.equals(TEST_EMPTY_LIST, TEST_EMPTY_QUEUE));
        assertTrue(CollectionUtils.equals(TEST_EMPTY_LIST, TEST_EMPTY_DEQUE));
        assertTrue(CollectionUtils.equals(TEST_SINGLETON_LIST, TEST_SINGLETON_LIST));
        assertTrue(CollectionUtils.equals(TEST_SINGLETON_LIST, TEST_SINGLETON_SET));
        assertTrue(CollectionUtils.equals(TEST_SINGLETON_LIST, TEST_SINGLETON_QUEUE));
        assertTrue(CollectionUtils.equals(TEST_SINGLETON_LIST, TEST_SINGLETON_DEQUE));

        assertFalse(CollectionUtils.equals(TEST_SINGLETON_LIST, singletonList(1)));
        List list = newLinkedList();
        list.add(null);
        assertFalse(CollectionUtils.equals(TEST_SINGLETON_LIST, list));
    }

    @Test
    void testAddAllWithList() {
        LinkedList<String> values = newLinkedList();
        assertEquals(2, addAll(values, "A", "B"));
        assertEquals(ofList("A", "B"), values);
    }

    @Test
    void testAddAllWithSet() {
        HashSet<String> set = newHashSet(TEST_ELEMENT);
        assertEquals(0, addAll(set, TEST_ELEMENT));
    }

    @Test
    void testAddAllWithoutValues() {
        assertEquals(0, addAll(TEST_EMPTY_LIST));
        assertEquals(0, addAll(newLinkedList()));
    }

    @Test
    void testAddAllWithNullCollection() {
        assertEquals(0, addAll(TEST_NULL_COLLECTION, "A"));
    }

    @Test
    void testAddAllWithListAndIterable() {
        LinkedList<String> values = newLinkedList();
        assertEquals(2, addAll(values, ofList("A", "B")));
    }

    @Test
    void testAddAllWithSetAndIterable() {
        HashSet<String> set = newHashSet(TEST_ELEMENT);
        assertEquals(0, addAll(set, set));
    }

    @Test
    void testAddAllWithNullList() {
        assertEquals(0, addAll(TEST_NULL_COLLECTION, ofList("A")));
    }

    @Test
    void testAddAllWithNullIterable() {
        assertEquals(0, addAll(newLinkedList(), (List) null));
    }

    @Test
    void testFirst() {
        assertNull(first(TEST_NULL_ITERATOR));
        assertNull(first(TEST_EMPTY_QUEUE.iterator()));
        assertNull(first(TEST_NULL_ITERABLE));
        assertNull(first(TEST_NULL_COLLECTION));
        assertNull(first(TEST_EMPTY_LIST));
        assertNull(first(TEST_EMPTY_SET));
        assertNull(first(TEST_EMPTY_QUEUE));
        assertNull(first(TEST_EMPTY_DEQUE));
        assertEquals(TEST_ELEMENT, first(TEST_SINGLETON_LIST));
        assertEquals(TEST_ELEMENT, first(TEST_SINGLETON_SET));
        assertEquals(TEST_ELEMENT, first(toIterable(TEST_SINGLETON_LIST)));
    }

    @Test
    void testEmptyQueue() {
        assertSame(QueueUtils.emptyQueue(), emptyQueue());
        assertSame(EMPTY_DEQUE, emptyQueue());
    }

    @Test
    void testEmptyDeque() {
        assertSame(QueueUtils.emptyDeque(), emptyDeque());
        assertSame(EMPTY_DEQUE, emptyDeque());
    }

    @Test
    void testToIterableWithNonEmptyCollection() {
        Iterable<String> iterable = toIterable(TEST_SINGLETON_LIST);
        assertSame(TEST_SINGLETON_LIST, iterable);
        Iterator<String> iterator = iterable.iterator();
        assertTrue(iterator.hasNext());
        assertEquals(TEST_ELEMENT, iterator.next());
        assertFalse(iterator.hasNext());
    }

    @Test
    void testToIterableWithNonEmptyIterator() {
        List<String> values = ofList("a", "b");
        Iterable<String> iterable = toIterable(values.iterator());
        int count = 0;
        for (String value : iterable) {
            count++;
        }
        assertEquals(2, count);
        // IterableAdapter is a single-use adapter over one iterator, thus re-create it for each iteration
        assertEquals(2, size(toIterable(ofList("a", "b").iterator())));
        assertEquals("a", first(toIterable(ofList("a", "b").iterator())));
    }

    @Test
    void testToIterableWithNonEmptyEnumeration() {
        Enumeration<String> enumeration = Collections.enumeration(ofList("a", "b"));
        Iterable<String> iterable = toIterable(enumeration);
        int count = 0;
        for (String value : iterable) {
            count++;
        }
        assertEquals(2, count);
        assertEquals(2, size(toIterable(Collections.enumeration(ofList("a", "b")))));
        assertEquals("a", first(toIterable(Collections.enumeration(ofList("a", "b")))));
    }

    @Test
    void testToIteratorWithNullEnumeration() {
        Iterator<String> iterator = toIterator(TEST_NULL_ENUMERATION);
        assertFalse(iterator.hasNext());
        assertThrows(NoSuchElementException.class, iterator::next);
        assertThrows(IllegalStateException.class, iterator::remove);
    }

    @Test
    void testToIteratorWithEnumeration() {
        Iterator<String> iterator = toIterator(Collections.enumeration(ofList("a", "b")));
        assertTrue(iterator.hasNext());
        assertEquals("a", iterator.next());
        assertEquals("b", iterator.next());
        assertFalse(iterator.hasNext());
        assertThrows(NoSuchElementException.class, iterator::next);
    }

    @Test
    void testSingletonIterable() {
        Iterable<String> iterable = singletonIterable(TEST_ELEMENT);
        assertEquals(1, size(singletonIterable(TEST_ELEMENT)));
        // IterableAdapter is a single-use adapter over one iterator, thus re-create it for each iteration
        assertEquals(TEST_ELEMENT, first(singletonIterable(TEST_ELEMENT)));
        Iterator<String> iterator = iterable.iterator();
        assertTrue(iterator.hasNext());
        assertEquals(TEST_ELEMENT, iterator.next());
        assertFalse(iterator.hasNext());
        assertThrows(NoSuchElementException.class, iterator::next);
    }

    @Test
    void testSingletonIterableWithNullElement() {
        Iterable<String> iterable = singletonIterable(null);
        Iterator<String> iterator = iterable.iterator();
        assertTrue(iterator.hasNext());
        assertNull(iterator.next());
        assertFalse(iterator.hasNext());
    }

    @Test
    void testSingletonIterator() {
        Iterator<String> iterator = singletonIterator(TEST_ELEMENT);
        assertTrue(iterator.hasNext());
        assertEquals(TEST_ELEMENT, iterator.next());
        assertFalse(iterator.hasNext());
        assertThrows(NoSuchElementException.class, iterator::next);
        assertThrows(IllegalStateException.class, iterator::remove);
    }

    @Test
    void testSingletonIteratorWithNullElement() {
        Iterator<String> iterator = singletonIterator(null);
        assertTrue(iterator.hasNext());
        assertNull(iterator.next());
        assertThrows(NoSuchElementException.class, iterator::next);
    }

    @Test
    void testSingletonIteratorForEachRemaining() {
        Iterator<String> iterator = singletonIterator(TEST_ELEMENT);
        List<String> consumed = newLinkedList();
        iterator.forEachRemaining(consumed::add);
        assertEquals(ofList(TEST_ELEMENT), consumed);
        List<String> more = newLinkedList();
        iterator.forEachRemaining(more::add);
        assertTrue(more.isEmpty());
    }

    @Test
    void testSingletonEnumeration() {
        Enumeration<String> enumeration = singletonEnumeration(TEST_ELEMENT);
        assertTrue(enumeration.hasMoreElements());
        assertEquals(TEST_ELEMENT, enumeration.nextElement());
        assertFalse(enumeration.hasMoreElements());
        assertThrows(NoSuchElementException.class, enumeration::nextElement);
    }

    @Test
    void testSingletonEnumerationWithNullElement() {
        Enumeration<String> enumeration = singletonEnumeration(null);
        assertTrue(enumeration.hasMoreElements());
        assertNull(enumeration.nextElement());
        assertFalse(enumeration.hasMoreElements());
        assertThrows(NoSuchElementException.class, enumeration::nextElement);
    }

    @Test
    void testUnmodifiableIterator() {
        Iterator<String> iterator = unmodifiableIterator(ofList("a", "b").iterator());
        assertTrue(iterator.hasNext());
        assertEquals("a", iterator.next());
        assertEquals("b", iterator.next());
        assertFalse(iterator.hasNext());
        assertThrows(IllegalStateException.class, iterator::remove);
    }

    @Test
    void testUnmodifiableIteratorWithNull() {
        Iterator<String> iterator = unmodifiableIterator(TEST_NULL_ITERATOR);
        assertFalse(iterator.hasNext());
        assertThrows(NoSuchElementException.class, iterator::next);
        assertThrows(IllegalStateException.class, iterator::remove);
    }

    @Test
    void testIsCollectionObject() {
        assertTrue(isCollection(TEST_EMPTY_COLLECTION));
        assertTrue(isCollection(TEST_EMPTY_LIST));
        assertTrue(isCollection(TEST_EMPTY_SET));
        assertTrue(isCollection(TEST_EMPTY_QUEUE));
        assertTrue(isCollection(TEST_EMPTY_DEQUE));
        assertTrue(isCollection(TEST_SINGLETON_LIST));
        assertTrue(isCollection(TEST_SINGLETON_SET));
        assertTrue(isCollection(TEST_SINGLETON_QUEUE));
        assertTrue(isCollection(TEST_SINGLETON_DEQUE));
        assertTrue(isCollection(newLinkedList()));
        assertTrue(isCollection(newHashSet()));
        assertTrue(isCollection(new ArrayList<>()));
        assertFalse(isCollection(TEST_ELEMENT));
        assertFalse(isCollection(TEST_NULL_STRING));
    }

    @Test
    void testIsCollectionClass() {
        assertTrue(isCollection(Collection.class));
        assertTrue(isCollection(List.class));
        assertTrue(isCollection(Set.class));
        assertTrue(isCollection(Queue.class));
        assertTrue(isCollection(Deque.class));
        assertTrue(isCollection(ArrayList.class));
        assertTrue(isCollection(LinkedList.class));
        assertTrue(isCollection(HashSet.class));
        assertFalse(isCollection(String.class));
        assertFalse(isCollection(TEST_NULL_CLASS));
    }

    @Test
    void testSizeWithNonCollectionIterable() {
        Iterable<String> iterable = toIterable(ofList("a", "b", "c").iterator());
        assertEquals(3, size(iterable));
        assertEquals(0, size(TEST_NULL_ITERABLE));
        assertEquals(1, size(singletonIterable(null)));
    }

    @Test
    void testFirstWithMultipleElements() {
        assertEquals("a", first(ofList("a", "b")));
        assertEquals("a", first((Iterable<String>) ofList("a", "b")));
        assertEquals("a", first(ofList("a", "b").iterator()));
        LinkedList<String> linkedList = newLinkedList();
        linkedList.add("a");
        linkedList.add("b");
        assertEquals("a", first(linkedList));
    }

    @Test
    void testEqualsWithSameSizeDifferentElements() {
        assertFalse(CollectionUtils.equals(ofList("a"), ofList("b")));
        assertFalse(CollectionUtils.equals(ofList("a", "a"), ofList("a", "b")));
        assertTrue(CollectionUtils.equals(ofList("a", "b"), ofList("b", "a")));
        assertTrue(CollectionUtils.equals(ofList("a", "b"), newHashSet("a", "b")));
        assertTrue(CollectionUtils.equals(newHashSet("a", "b"), ofList("a", "b")));
    }

    @Test
    void testAddAllWithPartialSuccess() {
        HashSet<String> set = newHashSet(TEST_ELEMENT);
        assertEquals(2, addAll(set, TEST_ELEMENT, "A", "B"));
        assertTrue(set.contains("A"));
        assertTrue(set.contains("B"));
    }

    @Test
    void testAddAllWithIterablePartialSuccess() {
        HashSet<String> set = newHashSet(TEST_ELEMENT);
        assertEquals(2, addAll(set, ofList(TEST_ELEMENT, "A", "B")));
        assertTrue(set.contains("A"));
        assertTrue(set.contains("B"));
    }

    @Test
    void testEmptyQueueBehavior() {
        Queue<String> queue = emptyQueue();
        assertTrue(queue.isEmpty());
        assertEquals(0, queue.size());
        assertNull(queue.peek());
        assertFalse(queue.iterator().hasNext());
        assertThrows(UnsupportedOperationException.class, () -> queue.add(TEST_ELEMENT));
    }

    @Test
    void testEmptyDequeBehavior() {
        Deque<String> deque = emptyDeque();
        assertTrue(deque.isEmpty());
        assertEquals(0, deque.size());
        assertNull(deque.peek());
        assertNull(deque.peekFirst());
        assertNull(deque.peekLast());
        assertFalse(deque.iterator().hasNext());
        assertFalse(deque.descendingIterator().hasNext());
        assertThrows(UnsupportedOperationException.class, () -> deque.add(TEST_ELEMENT));
        assertThrows(NoSuchElementException.class, () -> deque.getFirst());
        assertThrows(NoSuchElementException.class, () -> deque.getLast());
    }
}
