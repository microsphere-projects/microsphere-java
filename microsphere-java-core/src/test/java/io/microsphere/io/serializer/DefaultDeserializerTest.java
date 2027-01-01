package io.microsphere.io.serializer;

import io.microsphere.io.FastByteArrayOutputStream;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.ObjectOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * {@link DefaultDeserializer} Test
 *
 * @author <a href="mailto:mercyblitz@gmail.com">Mercy<a/>
 * @see DefaultDeserializer
 * @since 1.0.0
 */
class DefaultDeserializerTest {

    private DefaultDeserializer deserializer = DefaultDeserializer.DEFAULT_DESERIALIZER;

    private static byte[] serialize(Object value) throws IOException {
        try (ByteArrayOutputStream bos = new FastByteArrayOutputStream();
             ObjectOutputStream oos = new ObjectOutputStream(bos)) {
            oos.writeObject(value);
            oos.flush();
            return bos.toByteArray();
        }
    }

    @Test
    void testDeserializeOnNull() throws IOException {
        assertNull(deserializer.deserialize(null));
    }

    @Test
    void testDeserializeOnEmpty() throws IOException {
        assertNull(deserializer.deserialize(new byte[0]));
    }

    @Test
    void testRoundTripWithDefaultFilter() throws IOException {
        assertEquals("Test", deserializer.deserialize(serialize("Test")));
        assertEquals(Integer.valueOf(1), deserializer.deserialize(serialize(1)));
    }

    @Test
    void testCustomAllowList() throws IOException {
        assumeTrue(ObjectInputFilterUtils.isSupported(), "ObjectInputFilter not supported on this runtime");

        DefaultDeserializer allowStringOnly = new DefaultDeserializer(c -> c == String.class);
        assertEquals("ok", allowStringOnly.deserialize(serialize("ok")));
        byte[] serializedBytes = serialize(123);
        assertThrows(IOException.class, () -> allowStringOnly.deserialize(serializedBytes));
    }
}
