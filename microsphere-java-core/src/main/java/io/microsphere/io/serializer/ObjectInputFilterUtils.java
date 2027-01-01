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
package io.microsphere.io.serializer;

import io.microsphere.annotation.ConfigurationProperty;
import io.microsphere.annotation.Nonnull;
import io.microsphere.annotation.Nullable;
import io.microsphere.logging.Logger;
import io.microsphere.util.Utils;

import java.io.ObjectInputStream;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

import static io.microsphere.annotation.ConfigurationProperty.SYSTEM_PROPERTIES_SOURCE;
import static io.microsphere.collection.Lists.ofList;
import static io.microsphere.collection.Sets.ofSet;
import static io.microsphere.logging.LoggerFactory.getLogger;
import static io.microsphere.reflect.MethodUtils.findMethod;
import static io.microsphere.reflect.MethodUtils.invokeMethod;
import static io.microsphere.util.ArrayUtils.ofArray;
import static io.microsphere.util.ClassLoaderUtils.getDefaultClassLoader;
import static io.microsphere.util.ClassLoaderUtils.loadClass;
import static io.microsphere.util.ClassUtils.isArray;
import static io.microsphere.util.ClassUtils.isEnum;
import static io.microsphere.util.ClassUtils.isPrimitive;
import static java.lang.Enum.valueOf;
import static java.lang.Integer.MAX_VALUE;
import static java.lang.Long.parseLong;
import static java.lang.Math.max;
import static java.lang.Math.min;
import static java.lang.System.getProperty;
import static java.lang.System.identityHashCode;
import static java.lang.reflect.Proxy.newProxyInstance;

/**
 * Utility class that installs a JEP 290-style {@code ObjectInputFilter} on an {@link ObjectInputStream}
 * to mitigate unsafe Java deserialization (CWE-502).
 *
 * <p>The project compiles against Java 8, so neither {@code java.io.ObjectInputFilter} (Java 9+) nor
 * {@code sun.misc.ObjectInputFilter} (Java 8u121+) can be referenced directly. This class therefore
 * detects the available filter API at runtime and applies it through reflection and a dynamic proxy:
 * <ol>
 *     <li>{@code java.io.ObjectInputFilter} — preferred, present on Java 9 and later;</li>
 *     <li>{@code sun.misc.ObjectInputFilter} — fallback, present on Java 8u121 and later;</li>
 *     <li>neither — {@link #isSupported()} returns {@code false} and {@link #setFilter(ObjectInputStream)}
 *     becomes a no-op, i.e. deserialization keeps its original (unfiltered) behavior.</li>
 * </ol>
 *
 * <h2>Default policy</h2>
 * <p>When no custom class filter is supplied, the installed filter rejects a curated list of well-known
 * deserialization gadget classes/package prefixes and enforces resource limits (nesting depth, array
 * length, object references and stream bytes). Everything else is left {@code UNDECIDED} so legitimate
 * payloads keep working and any JVM-level {@code jdk.serialFilter} still applies.
 *
 * <p><b>Important:</b> a deny-list is a best-effort mitigation, not a guarantee. For untrusted input prefer
 * a strict allow-list via {@link #setFilter(ObjectInputStream, Predicate)} (the predicate returns
 * {@code true} to permit a class), or avoid native deserialization of untrusted data altogether.
 *
 * <h3>Resource limits</h3>
 * <p>The defaults are generous and can be overridden through system properties:
 * <ul>
 *     <li>{@code microsphere.deserialization.max-depth} (default {@code 512})</li>
 *     <li>{@code microsphere.deserialization.max-array} (default {@code 1000000})</li>
 *     <li>{@code microsphere.deserialization.max-references} (default {@code 1000000})</li>
 *     <li>{@code microsphere.deserialization.max-bytes} (default {@code 16000000})</li>
 * </ul>
 *
 * @author <a href="mailto:mercyblitz@gmail.com">Mercy</a>
 * @see ObjectInputStream
 * @see DefaultDeserializer
 * @since 1.0.0
 */
public abstract class ObjectInputFilterUtils implements Utils {

    private static final Logger logger = getLogger(ObjectInputFilterUtils.class);

    /**
     * The standard filter interface available since Java 9 (JEP 290).
     */
    static final String JAVA_IO_OBJECT_INPUT_FILTER_CLASS_NAME = "java.io.ObjectInputFilter";

    /**
     * The back-ported filter interface available since Java 8u121.
     */
    static final String SUN_MISC_OBJECT_INPUT_FILTER_CLASS_NAME = "sun.misc.ObjectInputFilter";

    /**
     * The default property value for the maximum nesting depth : "512"
     */
    public static final String DEFAULT_MAX_DEPTH_PROPERTY_VALUE = "512";

    /**
     * The default property value for the maximum array length : "1000000"
     */
    public static final String DEFAULT_MAX_ARRAY_PROPERTY_VALUE = "1000000";

    /**
     * The default property value for the maximum number of object references : "1000000"
     */
    public static final String DEFAULT_MAX_REFERENCES_PROPERTY_VALUE = "1000000";

    /**
     * The default property value for the maximum stream bytes : "16000000"
     */
    public static final String DEFAULT_MAX_BYTES_PROPERTY_VALUE = "16000000";

    /**
     * System property key overriding the maximum nesting depth.
     */
    @ConfigurationProperty(
            type = int.class,
            defaultValue = DEFAULT_MAX_DEPTH_PROPERTY_VALUE,
            description = "The maximum nesting depth allowed during Java deserialization",
            source = SYSTEM_PROPERTIES_SOURCE
    )
    public static final String MAX_DEPTH_PROPERTY_KEY = "microsphere.deserialization.max-depth";

    /**
     * System property key overriding the maximum array length.
     */
    @ConfigurationProperty(
            type = long.class,
            defaultValue = DEFAULT_MAX_ARRAY_PROPERTY_VALUE,
            description = "The maximum array length allowed during Java deserialization",
            source = SYSTEM_PROPERTIES_SOURCE
    )
    public static final String MAX_ARRAY_PROPERTY_KEY = "microsphere.deserialization.max-array";

    /**
     * System property key overriding the maximum number of object references.
     */
    @ConfigurationProperty(
            type = long.class,
            defaultValue = DEFAULT_MAX_REFERENCES_PROPERTY_VALUE,
            description = "The maximum number of object references allowed during Java deserialization",
            source = SYSTEM_PROPERTIES_SOURCE
    )
    public static final String MAX_REFERENCES_PROPERTY_KEY = "microsphere.deserialization.max-references";

    /**
     * System property key overriding the maximum stream bytes.
     */
    @ConfigurationProperty(
            type = long.class,
            defaultValue = DEFAULT_MAX_BYTES_PROPERTY_VALUE,
            description = "The maximum stream bytes allowed during Java deserialization",
            source = SYSTEM_PROPERTIES_SOURCE
    )
    public static final String MAX_BYTES_PROPERTY_KEY = "microsphere.deserialization.max-bytes";

    /**
     * The maximum nesting depth (default {@value #DEFAULT_MAX_DEPTH_PROPERTY_VALUE}). The configured
     * value is clamped to the range {@code [1, Integer.MAX_VALUE]} so that an out-of-range setting can
     * neither overflow the {@code int} nor reject every deserialization.
     */
    public static final int MAX_DEPTH = clampDepth(longProperty(MAX_DEPTH_PROPERTY_KEY, parseLong(DEFAULT_MAX_DEPTH_PROPERTY_VALUE)));

    /**
     * The maximum array length (default {@value #DEFAULT_MAX_ARRAY_PROPERTY_VALUE}).
     */
    public static final long MAX_ARRAY = longProperty(MAX_ARRAY_PROPERTY_KEY, parseLong(DEFAULT_MAX_ARRAY_PROPERTY_VALUE));

    /**
     * The maximum number of object references (default {@value #DEFAULT_MAX_REFERENCES_PROPERTY_VALUE}).
     */
    public static final long MAX_REFERENCES = longProperty(MAX_REFERENCES_PROPERTY_KEY, parseLong(DEFAULT_MAX_REFERENCES_PROPERTY_VALUE));

    /**
     * The maximum stream bytes (default {@value #DEFAULT_MAX_BYTES_PROPERTY_VALUE}).
     */
    public static final long MAX_BYTES = longProperty(MAX_BYTES_PROPERTY_KEY, parseLong(DEFAULT_MAX_BYTES_PROPERTY_VALUE));

    /**
     * Well-known gadget classes that are rejected by the default policy.
     */
    static final Set<String> DENIED_CLASSES = ofSet(
            "org.apache.commons.collections.functors.InvokerTransformer",
            "org.apache.commons.collections.functors.InstantiateTransformer",
            "org.apache.commons.collections.functors.CloneTransformer",
            "org.apache.commons.collections4.functors.InvokerTransformer",
            "org.apache.commons.collections4.functors.InstantiateTransformer",
            "org.apache.commons.collections4.functors.CloneTransformer",
            "org.apache.commons.beanutils.BeanComparator",
            "org.codehaus.groovy.runtime.ConvertedClosure",
            "org.codehaus.groovy.runtime.MethodClosure",
            "org.codehaus.groovy.runtime.ConversionHandler",
            "com.sun.org.apache.xalan.internal.xsltc.trax.TemplatesImpl",
            "org.apache.xalan.xsltc.trax.TemplatesImpl",
            "com.sun.rowset.JdbcRowSetImpl",
            "org.apache.commons.fileupload.disk.DiskFileItem",
            "org.apache.wicket.util.upload.DiskFileItem",
            "org.apache.myfaces.context.servlet.ServletExternalContextImpl",
            "com.mchange.v2.c3p0.JndiRefForwardingDataSource",
            "com.mchange.v2.c3p0.WrapperConnectionPoolDataSource"
    );

    /**
     * Package prefixes that are rejected by the default policy (classic gadget/RMI/JNDI/JMX surfaces).
     */
    static final List<String> DENIED_PREFIXES = ofList(
            "com.sun.jndi.",
            "java.rmi.",
            "sun.rmi.",
            "javax.management.",
            "com.mchange.v2.c3p0.",
            "org.apache.commons.beanutils.",
            "bsh.",
            "org.mozilla.javascript.",
            "javassist."
    );

    static final Class<?> FILTER_CLASS;
    static final Method SET_FILTER_METHOD;
    static final Object STATUS_ALLOWED;
    static final Object STATUS_REJECTED;
    static final Object STATUS_UNDECIDED;
    static final Method SERIAL_CLASS_METHOD;
    static final Method ARRAY_LENGTH_METHOD;
    static final Method DEPTH_METHOD;
    static final Method REFERENCES_METHOD;
    static final Method STREAM_BYTES_METHOD;

    static {
        Class<?> filterClass = null;
        Method setFilterMethod = null;
        Object allowed = null;
        Object rejected = null;
        Object undecided = null;
        Method serialClassMethod = null;
        Method arrayLengthMethod = null;
        Method depthMethod = null;
        Method referencesMethod = null;
        Method streamBytesMethod = null;

        Class<?> candidate = detectFilterClass();
        if (candidate != null) {
            Method setter = findMethod(ObjectInputStream.class, "setObjectInputFilter", candidate);
            Class<?> statusClass = nestedType(candidate, "Status");
            Class<?> filterInfoClass = nestedType(candidate, "FilterInfo");
            if (setter != null && statusClass != null && filterInfoClass != null) {
                Object a = enumConstant(statusClass, "ALLOWED");
                Object r = enumConstant(statusClass, "REJECTED");
                Object u = enumConstant(statusClass, "UNDECIDED");
                Method sc = findMethod(filterInfoClass, "serialClass");
                Method al = findMethod(filterInfoClass, "arrayLength");
                Method dp = findMethod(filterInfoClass, "depth");
                Method rf = findMethod(filterInfoClass, "references");
                Method sb = findMethod(filterInfoClass, "streamBytes");
                if (a != null && r != null && u != null && sc != null && al != null && dp != null && rf != null && sb != null) {
                    filterClass = candidate;
                    setFilterMethod = setter;
                    allowed = a;
                    rejected = r;
                    undecided = u;
                    serialClassMethod = sc;
                    arrayLengthMethod = al;
                    depthMethod = dp;
                    referencesMethod = rf;
                    streamBytesMethod = sb;
                }
            }
        }

        FILTER_CLASS = filterClass;
        SET_FILTER_METHOD = setFilterMethod;
        STATUS_ALLOWED = allowed;
        STATUS_REJECTED = rejected;
        STATUS_UNDECIDED = undecided;
        SERIAL_CLASS_METHOD = serialClassMethod;
        ARRAY_LENGTH_METHOD = arrayLengthMethod;
        DEPTH_METHOD = depthMethod;
        REFERENCES_METHOD = referencesMethod;
        STREAM_BYTES_METHOD = streamBytesMethod;
    }

    /**
     * Whether the current runtime provides an {@code ObjectInputFilter} API (Java 9+ or Java 8u121+).
     *
     * @return {@code true} if a filter can be installed, {@code false} otherwise
     */
    public static boolean isSupported() {
        return SET_FILTER_METHOD != null;
    }

    /**
     * The fully-qualified name of the detected filter interface, or {@code null} when unsupported.
     *
     * @return the filter interface class name, or {@code null}
     */
    @Nullable
    public static String getFilterClassName() {
        return FILTER_CLASS == null ? null : FILTER_CLASS.getName();
    }

    /**
     * Install the default protective filter (gadget deny-list + resource limits) on the given stream.
     * A no-op when the runtime does not support {@code ObjectInputFilter}.
     *
     * @param objectInputStream the stream to protect
     */
    public static void setFilter(@Nonnull ObjectInputStream objectInputStream) {
        setFilter(objectInputStream, null);
    }

    /**
     * Install a filter on the given stream. Resource limits always apply; the class check uses the
     * supplied {@code classFilter} when non-null (returning {@code true} to allow a class), otherwise
     * the default gadget deny-list. A no-op when the runtime does not support {@code ObjectInputFilter}.
     *
     * @param objectInputStream the stream to protect
     * @param classFilter       an optional allow-list predicate; {@code null} selects the default deny-list
     */
    public static void setFilter(@Nonnull ObjectInputStream objectInputStream, @Nullable Predicate<Class<?>> classFilter) {
        if (!isSupported() || objectInputStream == null) {
            // Unsupported runtime (or no stream): keep the original, unfiltered behavior.
            return;
        }
        Object filter = createFilterProxy(classFilter);
        try {
            invokeMethod(objectInputStream, SET_FILTER_METHOD, filter);
        } catch (RuntimeException e) {
            // Installing the filter should not fail in practice; if it does, degrade to unfiltered
            // deserialization rather than breaking the caller.
            logger.warn("Failed to install ObjectInputFilter on ObjectInputStream; falling back to unfiltered deserialization", e);
        }
    }

    private static Class<?> detectFilterClass() {
        ClassLoader classLoader = getDefaultClassLoader();
        Class<?> filterClass = loadClass(classLoader, JAVA_IO_OBJECT_INPUT_FILTER_CLASS_NAME);
        if (filterClass == null) {
            filterClass = loadClass(classLoader, SUN_MISC_OBJECT_INPUT_FILTER_CLASS_NAME);
        }
        return filterClass;
    }

    static Class<?> nestedType(Class<?> owner, String simpleName) {
        for (Class<?> nested : owner.getDeclaredClasses()) {
            if (simpleName.equals(nested.getSimpleName())) {
                return nested;
            }
        }
        return null;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    static Object enumConstant(Class<?> enumClass, String name) {
        if (enumClass == null || !isEnum(enumClass)) {
            return null;
        }
        try {
            return valueOf((Class<Enum>) enumClass, name);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static Object createFilterProxy(@Nullable Predicate<Class<?>> classFilter) {
        InvocationHandler handler = (proxy, method, args) -> invokeFilterMethod(proxy, method, args, classFilter);
        ClassLoader classLoader = filterProxyClassLoader(FILTER_CLASS);
        return newProxyInstance(classLoader, ofArray(FILTER_CLASS), handler);
    }

    static ClassLoader filterProxyClassLoader(Class<?> filterClass) {
        ClassLoader classLoader = filterClass.getClassLoader();
        if (classLoader == null) {
            // Bootstrap-loaded interface (java.io): define the proxy with a loader that can still see it.
            classLoader = ObjectInputFilterUtils.class.getClassLoader();
        }
        return classLoader;
    }

    static Object invokeFilterMethod(Object proxy, Method method, Object[] args,
                                     @Nullable Predicate<Class<?>> classFilter) {
        String methodName = method.getName();
        if ("checkInput".equals(methodName) && args != null && args.length == 1) {
            return checkInput(args[0], classFilter);
        }
        if (method.getDeclaringClass() == Object.class) {
            switch (methodName) {
                case "hashCode":
                    return identityHashCode(proxy);
                case "equals":
                    return proxy == args[0];
                case "toString":
                    return "MicrosphereObjectInputFilter[" + FILTER_CLASS.getName() + "]";
            }
        }
        return null;
    }

    static Object checkInput(Object filterInfo, @Nullable Predicate<Class<?>> classFilter) {
        int depth;
        long arrayLength;
        long references;
        long streamBytes;
        Class<?> serialClass;
        try {
            depth = ((Number) invokeMethod(filterInfo, DEPTH_METHOD)).intValue();
            arrayLength = ((Number) invokeMethod(filterInfo, ARRAY_LENGTH_METHOD)).longValue();
            references = ((Number) invokeMethod(filterInfo, REFERENCES_METHOD)).longValue();
            streamBytes = ((Number) invokeMethod(filterInfo, STREAM_BYTES_METHOD)).longValue();
            serialClass = (Class<?>) invokeMethod(filterInfo, SERIAL_CLASS_METHOD);
        } catch (RuntimeException e) {
            // The FilterInfo accessors are stable JDK API; if inspection ever fails, leave the decision
            // to the platform rather than breaking legitimate deserialization.
            return STATUS_UNDECIDED;
        }
        if (exceedsResourceLimits(depth, arrayLength, references, streamBytes)) {
            return STATUS_REJECTED;
        }
        return checkClass(serialClass, classFilter);
    }

    static boolean exceedsResourceLimits(int depth, long arrayLength, long references, long streamBytes) {
        return depth > MAX_DEPTH || arrayLength > MAX_ARRAY || references > MAX_REFERENCES || streamBytes > MAX_BYTES;
    }

    static Object checkClass(@Nullable Class<?> serialClass, @Nullable Predicate<Class<?>> classFilter) {
        Class<?> type = resolveComponentType(serialClass);
        if (type != null && !isPrimitive(type)) {
            if (classFilter != null) {
                return classFilter.test(type) ? STATUS_ALLOWED : STATUS_REJECTED;
            }
            if (isDenied(type)) {
                return STATUS_REJECTED;
            }
        }
        return STATUS_UNDECIDED;
    }

    /**
     * Whether the given type matches the default gadget deny-list.
     *
     * @param type the type to check
     * @return {@code true} if the type is denied by the default policy
     */
    static boolean isDenied(@Nullable Class<?> type) {
        if (type == null) {
            return false;
        }
        String name = type.getName();
        if (DENIED_CLASSES.contains(name)) {
            return true;
        }
        for (String prefix : DENIED_PREFIXES) {
            if (name.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }

    private static Class<?> resolveComponentType(@Nullable Class<?> type) {
        Class<?> componentType = type;
        while (componentType != null && isArray(componentType)) {
            componentType = componentType.getComponentType();
        }
        return componentType;
    }

    private static long longProperty(String key, long defaultValue) {
        return parseLongProperty(getProperty(key), defaultValue);
    }

    static long parseLongProperty(@Nullable String value, long defaultValue) {
        if (value == null || value.trim().isEmpty()) {
            return defaultValue;
        }
        try {
            return parseLong(value.trim());
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    /**
     * Clamp the configured maximum depth to the sane {@code int} range {@code [1, Integer.MAX_VALUE]}.
     *
     * <p>A value above {@link Integer#MAX_VALUE} would otherwise silently overflow when narrowed to
     * {@code int} (e.g. {@code 4294967296L} becomes {@code 0}), and a non-positive value would reject
     * every deserialization. Both cases are normalized here instead.
     *
     * @param value the configured depth
     * @return the depth clamped to {@code [1, Integer.MAX_VALUE]}
     */
    static int clampDepth(long value) {
        return (int) min(MAX_VALUE, max(1L, value));
    }

    private ObjectInputFilterUtils() {
    }
}
