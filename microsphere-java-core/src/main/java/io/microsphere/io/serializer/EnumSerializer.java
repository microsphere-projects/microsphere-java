package io.microsphere.io.serializer;

import io.microsphere.annotation.Nonnull;
import io.microsphere.annotation.Nullable;

import java.io.IOException;

import static io.microsphere.io.serializer.ShortSerializer.SHORT_SERIALIZER;
import static io.microsphere.reflect.MethodUtils.invokeStaticMethod;
import static io.microsphere.util.SizeUtils.BYTE_BYTES_SIZE;
import static io.microsphere.util.SizeUtils.SHORT_BYTES_SIZE;
import static java.lang.Byte.MAX_VALUE;

/**
 * {@link Enum} {@link Serializer} and {@link Deserializer} Class
 * <p>
 * The serialization is based on the {@link Enum#ordinal()} of the enum constant, which is
 * compact but positional: if the enum constants are reordered or removed, the serialized bytes
 * silently map to different constants. If the enum type evolves, the stability of the constant
 * order must be guaranteed, or a name-based serialization should be used instead.
 *
 * @author <a href="mailto:mercyblitz@gmail.com">Mercy</a>
 * @since 1.0.0
 */
public class EnumSerializer<E extends Enum> implements Serializer<E>, Deserializer<E> {

    private static final String VALUES_METHOD_NAME = "values";

    private final Class<E> enumType;

    private final E[] enums;

    private final int bytesLength;

    public EnumSerializer(@Nonnull Class<E> enumType) {
        this.enumType = enumType;
        this.enums = invokeValues();
        this.bytesLength = calcBytesLength(enums);
    }

    static <E extends Enum<E>> int calcBytesLength(E[] enums) {
        int enumsLength = enums.length;
        return enumsLength < MAX_VALUE ? BYTE_BYTES_SIZE : SHORT_BYTES_SIZE;
    }

    private E[] invokeValues() {
        return invokeStaticMethod(true, enumType, VALUES_METHOD_NAME);
    }

    @Override
    @Nullable
    public byte[] serialize(@Nullable Enum e) throws IOException {
        // null compatible case
        if (e == null) {
            return null;
        }

        int ordinal = e.ordinal();
        final byte[] bytes;

        if (bytesLength == BYTE_BYTES_SIZE) { // Most scenarios match
            bytes = new byte[1];
            bytes[0] = (byte) ordinal;
        } else {
            bytes = SHORT_SERIALIZER.serialize((short) ordinal);
        }

        return bytes;
    }

    @Override
    @Nullable
    public E deserialize(@Nullable byte[] bytes) throws IOException {
        // null compatible case
        if (bytes == null) {
            return null;
        }

        int expectedBytesLength = this.bytesLength;
        if (bytes.length != expectedBytesLength) {
            throw new IOException("The bytes length must be " + expectedBytesLength + ", but the actual is " + bytes.length
                    + " on the enum type : " + enumType.getName());
        }

        // bytes[0] is a signed byte, mask it to an unsigned value to avoid a negative ordinal
        int ordinal = expectedBytesLength == BYTE_BYTES_SIZE ? bytes[0] & 0xFF : SHORT_SERIALIZER.deserialize(bytes);

        int enumsLength = this.enums.length;
        if (ordinal < 0 || ordinal >= enumsLength) {
            throw new IOException("The enum ordinal is out of bounds : " + ordinal
                    + ", the enum type '" + enumType.getName() + "' has " + enumsLength + " constants");
        }
        return enums[ordinal];
    }

    @Nonnull
    public Class<E> getEnumType() {
        return enumType;
    }

    public int getBytesLength() {
        return bytesLength;
    }

    @Nonnull
    public Class<E> getTargetType() {
        return getEnumType();
    }
}
