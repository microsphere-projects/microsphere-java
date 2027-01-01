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
package io.microsphere.invoke;

import io.microsphere.annotation.Nonnull;
import io.microsphere.annotation.Nullable;
import io.microsphere.lang.function.ThrowableBiFunction;
import io.microsphere.logging.Logger;
import io.microsphere.util.Utils;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodHandles.Lookup;
import java.lang.invoke.MethodType;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Objects;
import java.util.concurrent.ConcurrentMap;

import static io.microsphere.collection.MapUtils.newConcurrentHashMap;
import static io.microsphere.invoke.MethodHandleUtils.LookupKey.buildKey;
import static io.microsphere.invoke.MethodHandleUtils.LookupMode.ALL;
import static io.microsphere.invoke.MethodHandleUtils.LookupMode.getModes;
import static io.microsphere.invoke.MethodHandlesLookupUtils.NOT_FOUND_METHOD_HANDLE;
import static io.microsphere.invoke.MethodHandlesLookupUtils.findPublic;
import static io.microsphere.logging.LoggerFactory.getLogger;
import static io.microsphere.reflect.ConstructorUtils.findConstructor;
import static io.microsphere.reflect.ConstructorUtils.getDeclaredConstructor;
import static io.microsphere.reflect.ConstructorUtils.newInstance;
import static io.microsphere.reflect.MemberUtils.isPublic;
import static io.microsphere.reflect.MethodUtils.findMethod;
import static io.microsphere.reflect.MethodUtils.isCallerSensitiveMethod;
import static io.microsphere.util.ArrayUtils.arrayToString;
import static java.lang.invoke.MethodHandles.Lookup.PACKAGE;
import static java.lang.invoke.MethodHandles.Lookup.PRIVATE;
import static java.lang.invoke.MethodHandles.Lookup.PROTECTED;
import static java.lang.invoke.MethodHandles.Lookup.PUBLIC;
import static java.lang.invoke.MethodHandles.publicLookup;
import static java.util.Objects.hash;

/**
 * Utility class for working with {@link MethodHandle}.
 * <p>
 * This class provides helper methods to simplify the usage of the {@link MethodHandles} API,
 * including creating lookups, finding methods, and handling invocation failures.
 * </p>
 *
 * <p><b>Security Note</b>: {@link #lookup(Class)} and {@link #lookup(Class, LookupMode...)} create
 * privileged {@link Lookup Lookup instances} that bypass the Java language access control (as if
 * the calling code were inside the target class). They are powerful primitives intended for
 * framework-internal deep reflection, and they must not be exposed to untrusted code. On JDK 16+,
 * creating such a {@link Lookup} for a class in a non-open module requires the JVM option
 * {@code --add-opens java.base/java.lang.invoke=ALL-UNNAMED}.
 * </p>
 *
 * <h2>Example Usage</h2>
 * <pre>{@code
 * // Example 1: Find a virtual method handle
 * MethodHandle mh = MethodHandleUtils.findVirtual(String.class, "length", int.class);
 * int length = (int) mh.invokeExact("Hello");
 * System.out.println(length); // Output: 5
 *
 * // Example 2: Find a static method handle
 * MethodHandle mh = MethodHandleUtils.findStatic(Math.class, "abs", double.class);
 * double abs = (double) mh.invokeExact(-42.0);
 * System.out.println(abs); // Output: 42.0
 *
 * // Example 3: Handle invokeExact failure
 * try {
 *     MethodHandle mh = MethodHandleUtils.findVirtual(Object.class, "nonExistentMethod", void.class);
 *     mh.invokeExact();
 * } catch (Throwable e) {
 *     MethodHandleUtils.handleInvokeExactFailure(e, mh);
 * }
 * }</pre>
 *
 * @author <a href="mailto:mercyblitz@gmail.com">Mercy</a>
 * @see MethodHandles
 * @see MethodHandle
 * @since 1.0.0
 */
public abstract class MethodHandleUtils implements Utils {

    private static final Logger logger = getLogger(MethodHandleUtils.class);

    /**
     * A single-bit mask representing {@code module} access,
     * which may contribute to the result of {@link Lookup#lookupModes lookupModes}.
     * The value is {@code 0x10}, which does not correspond meaningfully to
     * any particular {@linkplain Modifier modifier bit}.
     * In conjunction with the {@code PUBLIC} modifier bit, a {@code Lookup}
     * with this lookup mode can access all public types in the module of the
     * lookup class and public types in packages exported by other modules
     * to the module of the class to be looked up.
     * <p>
     * If this lookup mode is set, the {@linkplain Lookup#previousLookupClass()
     * previous lookup class} is always {@code null}.
     *
     * @see Lookup#MODULE
     * @since 9
     */
    public static final int MODULE = PACKAGE << 1;

    /**
     * A single-bit mask representing {@code unconditional} access
     * which may contribute to the result of {@link Lookup#lookupModes lookupModes}.
     * The value is {@code 0x20}, which does not correspond meaningfully to
     * any particular {@linkplain Modifier modifier bit}.
     * A {@code Lookup} with this lookup mode assumes {@linkplain
     * java.lang.Module#canRead(java.lang.Module) readability}.
     * This lookup mode can access all public members of public types
     * of all modules when the type is in a package that is {@link
     * java.lang.Module#isExported(String) exported unconditionally}.
     *
     * <p>
     * If this lookup mode is set, the {@linkplain Lookup#previousLookupClass()
     * previous lookup class} is always {@code null}.
     *
     * @see MethodHandles#publicLookup()
     * @see Lookup#UNCONDITIONAL
     * @since 9
     */
    public static final int UNCONDITIONAL = PACKAGE << 2;

    /**
     * A single-bit mask representing {@code original} access
     * which may contribute to the result of {@link Lookup#lookupModes lookupModes}.
     * The value is {@code 0x40}, which does not correspond meaningfully to
     * any particular {@linkplain Modifier modifier bit}.
     *
     * <p>
     * If this lookup mode is set, the {@code Lookup} object must be
     * created by the original lookup class by calling
     * {@link MethodHandles#lookup()} method or by a bootstrap method
     * invoked by the VM.  The {@code Lookup} object with this lookup
     * mode has {@linkplain Lookup#hasFullPrivilegeAccess() full privilege access}.
     *
     * @see Lookup#ORIGINAL
     * @since 16
     */
    public static final int ORIGINAL = PACKAGE << 3;

    /**
     * A single-bit mask representing all accesses :
     * {@link Lookup#PUBLIC}, {@link Lookup#PRIVATE}, {@link Lookup#PROTECTED}, {@link Lookup#PACKAGE},
     * {@link #MODULE}, {@link #UNCONDITIONAL} and {@link #ORIGINAL}.
     * The value is {@code 0x7f}.
     */
    public static final int ALL_MODES = (PUBLIC | PRIVATE | PROTECTED | PACKAGE | MODULE | UNCONDITIONAL | ORIGINAL);

    /**
     * The lookup modes of the full privilege access :
     * {@link Lookup#PUBLIC}, {@link Lookup#PRIVATE}, {@link Lookup#PROTECTED},
     * {@link Lookup#PACKAGE} and {@link Lookup#MODULE}
     *
     * @see Lookup#hasFullPrivilegeAccess()
     */
    private static final int FULL_PRIVILEGE_ACCESS_MODES = (PUBLIC | PRIVATE | PROTECTED | PACKAGE | MODULE);

    /**
     * The {@link Constructor} for {@link Lookup#Lookup(Class)} since JDK 7
     */
    private static final Constructor<Lookup> lookupConstructor1 = getDeclaredConstructor(Lookup.class, Class.class);

    /**
     * The {@link Constructor} for {@link Lookup#Lookup(Class, int)} since JDK 7
     */
    private static final Constructor<Lookup> lookupConstructor2 = findConstructor(Lookup.class, Class.class, int.class);

    /**
     * The {@link Constructor} for {@link Lookup#Lookup(Class, Class, int)} since JDK 14
     */
    private static final Constructor<Lookup> lookupConstructor3 = findConstructor(Lookup.class, Class.class, Class.class, int.class);

    private static final ConcurrentMap<LookupKey, Lookup> lookupCache = newConcurrentHashMap();

    /**
     * The {@link Lookup} for {@link MethodHandles#publicLookup()}
     */
    public static final Lookup PUBLIC_LOOKUP = publicLookup();

    /**
     * The allowed {@link Lookup} modes enumeration
     *
     * @see Lookup#PUBLIC
     * @see Lookup#PRIVATE
     * @see Lookup#PROTECTED
     * @see Lookup#PACKAGE
     * @see Lookup#MODULE
     * @see Lookup#UNCONDITIONAL
     * @see Lookup#ORIGINAL
     * @see Lookup#TRUSTED
     * @see Lookup#ALL_MODES
     */
    public enum LookupMode {

        /**
         * @see Lookup#PUBLIC
         */
        PUBLIC(Lookup.PUBLIC),

        /**
         * @see Lookup#PRIVATE
         */
        PRIVATE(Lookup.PRIVATE),

        /**
         * @see Lookup#PROTECTED
         */
        PROTECTED(Lookup.PROTECTED),

        /**
         * @see Lookup#PACKAGE
         */
        PACKAGE(Lookup.PACKAGE),

        /**
         * @see MethodHandleUtils#MODULE
         */
        MODULE(MethodHandleUtils.MODULE),

        /**
         * @see MethodHandleUtils#UNCONDITIONAL
         */
        UNCONDITIONAL(MethodHandleUtils.UNCONDITIONAL),

        /**
         * @see MethodHandleUtils#ORIGINAL
         */
        ORIGINAL(MethodHandleUtils.ORIGINAL),

        /**
         * A single-bit mask representing all accesses (public, private, protected and package)
         * The value, 0x0f
         */
        ALL(ALL_MODES),

        /**
         * -1
         */
        TRUSTED(-1);

        private final int value;

        LookupMode(int value) {
            this.value = value;
        }

        public static int getModes(LookupMode... lookupModes) {
            int modes = 0;
            for (int i = 0; i < lookupModes.length; i++) {
                LookupMode lookupMode = lookupModes[i];
                modes |= lookupMode.value;
            }
            return modes;
        }
    }

    static class LookupKey {

        final Class<?> requestedClass;

        final int allowedModes;

        LookupKey(Class<?> requestedClass, int allowedModes) {
            this.requestedClass = requestedClass;
            this.allowedModes = allowedModes;
        }

        @Override
        public boolean equals(@Nullable Object o) {
            if (this == o) {
                return true;
            }
            if (!(o instanceof LookupKey)) {
                return false;
            }
            LookupKey lookupKey = (LookupKey) o;
            return allowedModes == lookupKey.allowedModes &&
                    Objects.equals(requestedClass, lookupKey.requestedClass);
        }

        @Override
        public int hashCode() {
            return hash(requestedClass, allowedModes);
        }

        static LookupKey buildKey(Class<?> requestedClass, int allowedModes) {
            return new LookupKey(requestedClass, allowedModes);
        }
    }

    /**
     * Create an instance of {@link Lookup} by the specified lookup class
     * with {@link #ALL_MODES all accesses (public, private, protected and package)}
     *
     * <p><b>Security Note</b>: the returned {@link Lookup} grants access to the private, protected
     * and package members of the specified class — it bypasses the Java language access control,
     * as if the calling code were inside that class. It's a powerful primitive intended for
     * framework-internal deep reflection, and it must not be exposed to untrusted code.
     *
     * <p>For the classes in open modules (e.g. the unnamed module of the classpath),
     * {@link MethodHandles#privateLookupIn(Class, Lookup)} is used first, which is the
     * sanctioned way and requires no JVM options. Otherwise, the {@link Lookup} instance
     * will be created reflectively, which requires the JVM option
     * {@code --add-opens java.base/java.lang.invoke=ALL-UNNAMED} on JDK 16+ (JEP 396).
     *
     * @param requestedClass the class to be looked up
     * @return non-null
     */
    @Nonnull
    public static Lookup lookup(@Nonnull Class<?> requestedClass) {
        return lookup(requestedClass, ALL);
    }

    /**
     * Create an instance of {@link Lookup} by the specified lookup class
     * with the specified {@link LookupMode lookup modes}
     *
     * <p><b>Security Note</b>: if the {@link LookupMode#PRIVATE private} mode is involved,
     * the returned {@link Lookup} grants access to the private members of the specified class,
     * bypassing the Java language access control — a powerful primitive intended for
     * framework-internal deep reflection, and it must not be exposed to untrusted code.
     *
     * <p>When the full privilege access is requested, {@link MethodHandles#privateLookupIn(Class, Lookup)}
     * is used first for the classes in open modules (e.g. the unnamed module of the classpath),
     * which requires no JVM options. Otherwise, the {@link Lookup} instance will be created
     * reflectively, which requires the JVM option
     * {@code --add-opens java.base/java.lang.invoke=ALL-UNNAMED} on JDK 16+ (JEP 396).
     *
     * @param requestedClass the class to be looked up
     * @param lookupModes    the allowed {@link LookupMode lookup modes}
     * @return non-null
     */
    @Nonnull
    public static Lookup lookup(@Nonnull Class<?> requestedClass, LookupMode... lookupModes) {
        int allowedModes = getModes(lookupModes);
        LookupKey key = buildKey(requestedClass, allowedModes);
        return lookupCache.computeIfAbsent(key, MethodHandleUtils::newLookup);
    }

    /**
     * The convenient method to find {@link Lookup#findVirtual(Class, String, MethodType)}
     *
     * @param requestedClass the class to be looked up
     * @param methodName     the target method name
     * @param parameterTypes the types of target method parameters
     * @return {@link MethodHandle}
     */
    @Nullable
    public static MethodHandle findVirtual(@Nullable Class<?> requestedClass, @Nullable String methodName, Class... parameterTypes) {
        return find(requestedClass, methodName, parameterTypes, (lookup, methodType) -> lookup.findVirtual(requestedClass, methodName, methodType));
    }

    /**
     * The convenient method to find {@link Lookup#findStatic(Class, String, MethodType)}
     *
     * @param requestedClass the class to be looked up
     * @param methodName     the target method name
     * @param parameterTypes the types of target method parameters
     * @return {@link MethodHandle}
     */
    @Nullable
    public static MethodHandle findStatic(@Nullable Class<?> requestedClass, @Nullable String methodName, Class... parameterTypes) {
        return find(requestedClass, methodName, parameterTypes, (lookup, methodType) -> lookup.findStatic(requestedClass, methodName, methodType));
    }

    /**
     * handle the failure of {@link MethodHandle#invokeExact(Object...)}
     *
     * @param e            {@link Throwable}
     * @param methodHandle {@link MethodHandle}
     * @param args         the arguments of {@link MethodHandle#invokeExact(Object...)}
     */
    public static void handleInvokeExactFailure(@Nullable Throwable e, @Nullable MethodHandle methodHandle, Object... args) {
        logger.warn("Failed to invokeExact on the {} with arguments : {}", methodHandle, arrayToString(args), e);
    }

    @Nullable
    protected static MethodHandle find(@Nullable Class<?> requestedClass, @Nullable String methodName, @Nullable Class[] parameterTypes,
                                       @Nonnull ThrowableBiFunction<Lookup, MethodType, MethodHandle> function) {
        Method method = findMethod(requestedClass, methodName, parameterTypes);
        if (method == null) {
            return NOT_FOUND_METHOD_HANDLE;
        }
        if (isCandidateMethod(method)) {
            return findPublic(method, function);
        }
        Lookup lookup = lookup(requestedClass);
        return MethodHandlesLookupUtils.find(lookup, requestedClass, methodName, parameterTypes, function);
    }

    /**
     * The {@link MethodHandles#privateLookupIn(Class, Lookup)} method (JDK 9+) that creates a
     * full-privilege {@link Lookup} without any JDK-internal reflection, or {@code null} on JDK 8
     * where the method does not exist.
     */
    private static final Method privateLookupInMethod = findMethod(MethodHandles.class, "privateLookupIn", Class.class, Lookup.class);

    private static Lookup newLookup(LookupKey key) {
        Class<?> requestedClass = key.requestedClass;
        int allowedModes = key.allowedModes;

        // Preferred : the sanctioned MethodHandles.privateLookupIn (JDK 9+) creates a
        // full-privilege Lookup without any JDK-internal reflection. It works when the module
        // of the requested class opens its package to the caller module, e.g. for the classes
        // on the classpath, so no '--add-opens' JVM option is required in most scenarios.
        if (hasFullPrivilegeModes(allowedModes)) {
            Lookup lookup = tryPrivateLookupIn(requestedClass);
            if (lookup != null) {
                return lookup;
            }
        }

        // Fallback : instantiate the private Lookup constructors reflectively, which requires
        // the JVM option '--add-opens java.base/java.lang.invoke=ALL-UNNAMED' on JDK 16+ (JEP 396)
        if (lookupConstructor3 != null) {
            try {
                return newInstance(true, lookupConstructor3, requestedClass, requestedClass, allowedModes);
            } catch (RuntimeException e) {
                throw newLookupFailure(e, requestedClass);
            }
        }
        if (lookupConstructor2 != null) {
            try {
                return newInstance(true, lookupConstructor2, requestedClass, allowedModes);
            } catch (RuntimeException e) {
                throw newLookupFailure(e, requestedClass);
            }
        }
        // Neither of the Lookup constructors can be found on the current JDK : fail explicitly
        // instead of throwing an obscure NullPointerException
        throw new IllegalStateException("The constructors of " + Lookup.class.getName()
                + " can't be found on the current JDK, the privileged Lookup for the class '"
                + requestedClass + "' can't be created");
    }

    @Nullable
    private static Lookup tryPrivateLookupIn(@Nonnull Class<?> requestedClass) {
        return invokePrivateLookupIn(privateLookupInMethod, requestedClass);
    }

    @Nullable
    static Lookup invokePrivateLookupIn(@Nullable Method method, @Nonnull Class<?> requestedClass) {
        if (method == null) { // JDK 8 : MethodHandles.privateLookupIn is not available
            return null;
        }
        try {
            // The qualified call is required : the single-static-import 'lookup' would be shadowed
            // by the local lookup(Class...) methods declared in this class
            return (Lookup) method.invoke(null, requestedClass, MethodHandles.lookup());
        } catch (InvocationTargetException e) {
            Throwable cause = e.getCause();
            if (cause instanceof IllegalAccessException) {
                // The module of the requested class does not open its package to the caller
                // module (e.g. the class is in a JDK module) : the caller should fall back
                // to the reflective construction of the Lookup instance
                return null;
            }
            throw new IllegalStateException("It's failed to invoke MethodHandles.privateLookupIn for the class '"
                    + requestedClass + "'", cause);
        } catch (IllegalAccessException e) { // defensive : the method is public
            throw new IllegalStateException("It's failed to invoke MethodHandles.privateLookupIn for the class '"
                    + requestedClass + "'", e);
        }
    }

    private static boolean hasFullPrivilegeModes(int allowedModes) {
        return (allowedModes & FULL_PRIVILEGE_ACCESS_MODES) == FULL_PRIVILEGE_ACCESS_MODES;
    }

    static IllegalStateException newLookupFailure(RuntimeException cause, Class<?> requestedClass) {
        // JDK 16+ : JEP 396 Strongly Encapsulate JDK Internals by Default - https://openjdk.org/jeps/396
        return new IllegalStateException("It's failed to create the privileged Lookup for the class '"
                + requestedClass + "' : on JDK 16+ (JEP 396), it requires the JVM option"
                + " '--add-opens java.base/java.lang.invoke=ALL-UNNAMED'", cause);
    }

    private static boolean isCandidateMethod(Method method) {
        return isPublic(method) && !isCallerSensitiveMethod(method);
    }

    private MethodHandleUtils() {
    }
}
