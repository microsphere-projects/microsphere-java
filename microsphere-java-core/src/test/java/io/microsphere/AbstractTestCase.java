/**
 *
 */
package io.microsphere;

import io.microsphere.lang.function.ThrowableAction;
import io.microsphere.process.ProcessExecutor;
import org.junit.jupiter.api.Disabled;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.lang.annotation.Annotation;
import java.lang.management.RuntimeMXBean;
import java.lang.reflect.Type;
import java.util.Collection;
import java.util.Deque;
import java.util.Enumeration;
import java.util.Iterator;
import java.util.List;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Consumer;

import static io.microsphere.collection.QueueUtils.emptyDeque;
import static io.microsphere.collection.QueueUtils.emptyQueue;
import static io.microsphere.collection.QueueUtils.singletonDeque;
import static io.microsphere.collection.QueueUtils.singletonQueue;
import static io.microsphere.collection.SetUtils.newHashSet;
import static io.microsphere.management.JmxUtils.getRuntimeMXBean;
import static io.microsphere.reflect.TypeUtils.asClass;
import static io.microsphere.util.ClassLoaderUtils.getClassLoader;
import static io.microsphere.util.SystemUtils.IS_OS_WINDOWS;
import static io.microsphere.util.SystemUtils.JAVA_IO_TMPDIR;
import static java.util.Collections.emptyList;
import static java.util.Collections.emptySet;
import static java.util.Collections.singleton;
import static java.util.Collections.singletonList;
import static java.util.UUID.randomUUID;
import static java.util.concurrent.ThreadLocalRandom.current;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Abstract Test
 *
 * @author <a href="mailto:mercyblitz@gmail.com">Mercy<a/>
 * @see AbstractTestCase
 * @since 1.0.0
 */
@Disabled
public abstract class AbstractTestCase implements Loggable {

    public static final String TEST_ELEMENT = "test";

    public static final String TEST_NULL_STRING = null;

    public static final Object[] TEST_NULL_OBJECT_ARRAY = null;

    public static final String[] TEST_NULL_STRING_ARRAY = null;

    public static final Class<?> TEST_NULL_CLASS = null;

    public static final Annotation TEST_NULL_ANNOTATION = null;

    public static final Class<? extends Annotation> TEST_NULL_ANNOTATION_CLASS = null;

    public static final Class<? extends Annotation>[] TEST_NULL_ANNOTATION_CLASSES = null;

    public static final Class<? extends Annotation>[] TEST_EMPTY_ANNOTATION_CLASSES = new Class[0];

    public static final Enumeration TEST_NULL_ENUMERATION = null;

    public static final Iterator TEST_NULL_ITERATOR = null;

    public static final Iterable TEST_NULL_ITERABLE = null;

    public static final Collection TEST_NULL_COLLECTION = null;

    public static final List TEST_NULL_LIST = null;

    public static final Set TEST_NULL_SET = null;

    public static final Queue TEST_NULL_QUEUE = null;

    public static final Deque TEST_NULL_DEQUE = null;

    public static final Collection TEST_EMPTY_COLLECTION = emptySet();

    public static final List TEST_EMPTY_LIST = emptyList();

    public static final Set TEST_EMPTY_SET = emptySet();

    public static final Queue TEST_EMPTY_QUEUE = emptyQueue();

    public static final Deque TEST_EMPTY_DEQUE = emptyDeque();

    public static final List TEST_SINGLETON_LIST = singletonList(TEST_ELEMENT);

    public static final Set TEST_SINGLETON_SET = singleton(TEST_ELEMENT);

    public static final Queue TEST_SINGLETON_QUEUE = singletonQueue(TEST_ELEMENT);

    public static final Deque TEST_SINGLETON_DEQUE = singletonDeque(TEST_ELEMENT);

    public static final File TEST_TEMP_DIR = new File(JAVA_IO_TMPDIR);

    public static final ClassLoader TEST_CLASS_LOADER = getClassLoader(AbstractTestCase.class);

    public static final ThreadLocalRandom random = current();

    public static final boolean JACOCO_AGENT_INSTRUCTED;

    static {
        RuntimeMXBean runtimeMXBean = getRuntimeMXBean();
        JACOCO_AGENT_INSTRUCTED = runtimeMXBean.getInputArguments()
                .stream()
                .filter(arg -> arg.contains("org.jacoco.agent"))
                .findFirst()
                .isPresent();
    }

    protected final ClassLoader classLoader = getClassLoader(getClass());

    public static File createRandomTempDirectory() {
        return createRandomDirectory(TEST_TEMP_DIR);
    }

    public static File createRandomTempFile() throws IOException {
        return createRandomFile(TEST_TEMP_DIR);
    }

    public static File newRandomTempFile() {
        return newRandomFile(TEST_TEMP_DIR);
    }

    public static File createRandomDirectory(File parentDir) {
        File tempDir = newRandomFile(parentDir);
        assertTrue(tempDir.mkdir());
        tempDir.deleteOnExit();
        return tempDir;
    }

    public static File createRandomFile(File parentDir) throws IOException {
        File randomFile = newRandomFile(parentDir);
        assertTrue(randomFile.createNewFile());
        randomFile.deleteOnExit();
        return randomFile;
    }

    public static File newRandomFile(File parentDir) {
        return new File(parentDir, randomFileName());
    }

    public static String randomFileName() {
        return randomUUID().toString();
    }

    public static File makeLinkFile(File targetFile) throws Exception {
        File tempDir = createRandomTempDirectory();
        File linkFile = new File(tempDir, "link");
        boolean directory = targetFile.isDirectory();
        String targetPatth = targetFile.getAbsolutePath();
        String linkPath = linkFile.getAbsolutePath();
        final ProcessExecutor processExecutor;
        if (IS_OS_WINDOWS) {
            processExecutor = directory ?
                    new ProcessExecutor("mklink", "/D", targetPatth, linkPath) :
                    new ProcessExecutor("mklink", targetPatth, linkPath);
        } else {
            processExecutor = new ProcessExecutor("ln", "-s", targetPatth, linkPath);
        }
        processExecutor.execute(System.out);
        return linkFile;
    }

    @SuppressWarnings("unchecked")
    public static <T> T serializeAndDeserialize(T object) throws IOException, ClassNotFoundException {
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        try (ObjectOutputStream objectOutputStream = new ObjectOutputStream(outputStream)) {
            objectOutputStream.writeObject(object);
        }
        ByteArrayInputStream inputStream = new ByteArrayInputStream(outputStream.toByteArray());
        try (ObjectInputStream objectInputStream = new ObjectInputStream(inputStream)) {
            return (T) objectInputStream.readObject();
        }
    }

    public static void assertThrowable(ThrowableAction action, Consumer<Throwable> failureHandler) {
        Throwable failure = null;
        try {
            action.execute();
        } catch (Throwable t) {
            failure = t;
        }
        assertNotNull(failure);
        failureHandler.accept(failure);
    }

    public static void assertValues(List<?> values, Object... expectedValues) {
        assertValues(values, expectedValues.length, expectedValues);
    }

    public static void assertValues(List<?> values, int expectedSize, Object... expectedTypes) {
        assertEquals(expectedSize, values.size());
        assertEquals(newHashSet(expectedTypes), newHashSet(values));
    }

    public static void assertType(Type expect, Type actual) {
        assertEquals(asClass(expect), asClass(actual));
    }
}
