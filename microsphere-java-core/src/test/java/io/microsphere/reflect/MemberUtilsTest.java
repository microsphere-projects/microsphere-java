package io.microsphere.reflect;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static io.microsphere.reflect.FieldUtils.findField;
import static io.microsphere.reflect.MemberUtils.FINAL_MEMBER_PREDICATE;
import static io.microsphere.reflect.MemberUtils.NON_PRIVATE_MEMBER_PREDICATE;
import static io.microsphere.reflect.MemberUtils.NON_STATIC_MEMBER_PREDICATE;
import static io.microsphere.reflect.MemberUtils.PUBLIC_MEMBER_PREDICATE;
import static io.microsphere.reflect.MemberUtils.STATIC_MEMBER_PREDICATE;
import static io.microsphere.reflect.MemberUtils.asMember;
import static io.microsphere.reflect.MemberUtils.isAbstract;
import static io.microsphere.reflect.MemberUtils.isFinal;
import static io.microsphere.reflect.MemberUtils.isInvalidDeclaringClass;
import static io.microsphere.reflect.MemberUtils.isNonPrivate;
import static io.microsphere.reflect.MemberUtils.isNonStatic;
import static io.microsphere.reflect.MemberUtils.isPrivate;
import static io.microsphere.reflect.MemberUtils.isPublic;
import static io.microsphere.reflect.MemberUtils.isStatic;
import static io.microsphere.reflect.MethodUtils.findMethod;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link MemberUtils} Test
 *
 * @author <a href="mailto:mercyblitz@gmail.com">Mercy<a/>
 * @see MemberUtils
 * @since 1.0.0
 */
class MemberUtilsTest {

    @Test
    void testSTATIC_METHOD_PREDICATE() {
        assertTrue(STATIC_MEMBER_PREDICATE.test(findMethod(ReflectionTestFixture.class, "staticMethod")));
    }

    @Test
    void testNON_STATIC_METHOD_PREDICATE() {
        assertTrue(NON_STATIC_MEMBER_PREDICATE.test(findMethod(ReflectionTestFixture.class, "privateMethod")));
    }

    @Test
    void testFINAL_METHOD_PREDICATE() {
        assertTrue(FINAL_MEMBER_PREDICATE.test(findMethod(ReflectionTestFixture.class, "errorMethod")));
    }

    @Test
    void testPUBLIC_METHOD_PREDICATE() {
        assertTrue(PUBLIC_MEMBER_PREDICATE.test(findMethod(ReflectionTestFixture.class, "publicMethod", int.class)));
    }

    @Test
    void testNON_PRIVATE_METHOD_PREDICATE() {
        assertTrue(NON_PRIVATE_MEMBER_PREDICATE.test(findMethod(ReflectionTestFixture.class, "publicMethod", int.class)));
        assertTrue(NON_PRIVATE_MEMBER_PREDICATE.test(findMethod(ReflectionTestFixture.class, "protectedMethod", Object[].class)));
        assertTrue(NON_PRIVATE_MEMBER_PREDICATE.test(findMethod(ReflectionTestFixture.class, "packagePrivateMethod", String.class)));
    }

    @Test
    void testIsStatic() {
        assertTrue(isStatic(findField(ReflectionTestFixture.class, "staticField")));
    }

    @Test
    void testIsStaticOnNonStaticField() {
        assertFalse(isStatic(findField(ReflectionTestFixture.class, "field")));
    }

    @Test
    void testIsStaticOnNull() {
        assertFalse(isStatic(null));
    }

    @Test
    void testIsAbstract() {
        assertTrue(isAbstract(findMethod(Map.class, "size")));
    }

    @Test
    void testIsAbstractOnNonAbstract() {
        assertFalse(isAbstract(findMethod(ReflectionTestFixture.class, "privateMethod")));
    }

    @Test
    void testIsAbstractOnNull() {
        assertFalse(isAbstract(null));
    }

    @Test
    void testIsNonStatic() {
        assertTrue(isNonStatic(findField(ReflectionTestFixture.class, "privateField")));
    }

    @Test
    void testIsNonStaticOnStaticField() {
        assertFalse(isNonStatic(findField(ReflectionTestFixture.class, "staticField")));
    }

    @Test
    void testIsNonStaticOnNull() {
        assertFalse(isNonStatic(null));
    }

    @Test
    void testIsFinal() {
        assertTrue(isFinal(findField(ReflectionTestFixture.class, "privateField")));
    }

    @Test
    void testIsFinalOnNonFinalField() {
        assertFalse(isFinal(findField(ReflectionTestFixture.class, "packagePrivateField")));
    }

    @Test
    void testIsFinalOnNull() {
        assertFalse(isFinal(null));
    }

    @Test
    void testIsPrivate() {
        assertTrue(isPrivate(findField(ReflectionTestFixture.class, "privateField")));
    }

    @Test
    void testIsPrivateOnNonPrivateField() {
        assertFalse(isPrivate(findField(ReflectionTestFixture.class, "packagePrivateField")));
    }

    @Test
    void testIsPrivateOnNull() {
        assertFalse(isPrivate(null));
    }

    @Test
    void testIsPublic() {
        assertTrue(isPublic(findField(ReflectionTestFixture.class, "publicField")));
    }

    @Test
    void testIsPublicOnNonPublicField() {
        assertFalse(isPublic(findField(ReflectionTestFixture.class, "packagePrivateField")));
    }

    @Test
    void testIsPublicOnNull() {
        assertFalse(isPublic(null));
    }

    @Test
    void testIsNonPrivate() {
        assertTrue(isNonPrivate(findField(ReflectionTestFixture.class, "publicField")));
        assertTrue(isNonPrivate(findField(ReflectionTestFixture.class, "packagePrivateField")));
        assertTrue(isNonPrivate(findField(ReflectionTestFixture.class, "protectedField")));
    }

    @Test
    void testIsNonPrivateOnPrivateField() {
        assertFalse(isNonPrivate(findField(ReflectionTestFixture.class, "privateField")));
    }

    @Test
    void testIsNonPrivateOnNull() {
        assertFalse(isNonPrivate(null));
    }

    @Test
    void testAsMember() {
        assertNotNull(asMember(findField(ReflectionTestFixture.class, "publicField")));
    }

    @Test
    void testAsMemberOnNotMember() {
        assertNull(asMember(new Object()));
    }

    @Test
    void testAsMemberOnNull() {
        assertNull(asMember(null));
    }

    @Test
    void testIsInvalidDeclaringClass() {
        assertTrue(isInvalidDeclaringClass(null));
        assertTrue(isInvalidDeclaringClass(int.class));
        assertFalse(isInvalidDeclaringClass(ReflectionTestFixture.class));
    }
}
