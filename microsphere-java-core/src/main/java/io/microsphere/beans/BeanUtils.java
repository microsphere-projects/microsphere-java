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

package io.microsphere.beans;

import io.microsphere.annotation.ConfigurationProperty;
import io.microsphere.annotation.Immutable;
import io.microsphere.annotation.Nonnull;
import io.microsphere.annotation.Nullable;
import io.microsphere.lang.MutableInteger;
import io.microsphere.logging.Logger;
import io.microsphere.util.Utils;

import java.beans.PropertyDescriptor;
import java.lang.reflect.Method;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.ConcurrentMap;

import static io.microsphere.collection.CollectionUtils.size;
import static io.microsphere.collection.CollectionUtils.toIterable;
import static io.microsphere.collection.EnumerationUtils.isEnumeration;
import static io.microsphere.collection.ListUtils.isList;
import static io.microsphere.collection.ListUtils.newArrayList;
import static io.microsphere.collection.ListUtils.newLinkedList;
import static io.microsphere.collection.MapUtils.isMap;
import static io.microsphere.collection.MapUtils.newConcurrentHashMap;
import static io.microsphere.collection.MapUtils.newFixedHashMap;
import static io.microsphere.collection.MapUtils.newFixedLinkedHashMap;
import static io.microsphere.collection.MapUtils.size;
import static io.microsphere.collection.QueueUtils.isQueue;
import static io.microsphere.collection.QueueUtils.newArrayDeque;
import static io.microsphere.collection.SetUtils.isSet;
import static io.microsphere.collection.SetUtils.newFixedLinkedHashSet;
import static io.microsphere.constants.PropertyConstants.MICROSPHERE_PROPERTY_NAME_PREFIX;
import static io.microsphere.lang.MutableInteger.of;
import static io.microsphere.logging.LoggerFactory.getLogger;
import static io.microsphere.reflect.AccessibleObjectUtils.trySetAccessible;
import static io.microsphere.reflect.MethodUtils.invokeMethod;
import static io.microsphere.util.ClassUtils.getTypeName;
import static io.microsphere.util.ClassUtils.isArray;
import static io.microsphere.util.ClassUtils.isCharSequence;
import static io.microsphere.util.ClassUtils.isClass;
import static io.microsphere.util.ClassUtils.isEnum;
import static io.microsphere.util.ClassUtils.isNumber;
import static io.microsphere.util.ClassUtils.isPrimitive;
import static io.microsphere.util.ClassUtils.isSimpleType;
import static io.microsphere.util.ObjectUtils.nullSafe;
import static java.lang.Integer.getInteger;
import static java.lang.Integer.parseInt;
import static java.lang.reflect.Array.get;
import static java.lang.reflect.Array.getLength;
import static java.lang.reflect.Array.newInstance;
import static java.lang.reflect.Array.set;
import static java.util.Collections.emptyMap;
import static java.util.Collections.enumeration;
import static java.util.Collections.unmodifiableMap;

/**
 * The utilities class for Java Beans
 *
 * @author <a href="mailto:mercyblitz@gmail.com">Mercy</a>
 * @see Utils
 * @since 1.0.0
 */
public abstract class BeanUtils implements Utils {

    private static final Logger logger = getLogger(BeanUtils.class);

    static final String DEFAULT_BEAN_PROPERTIES_MAX_RESOLVED_DEPTH_PROPERTY_VALUE = "100";

    /**
     * The property name for the maximum depth of resolving properties of a bean.
     * <p>
     * This property is used to configure the maximum depth to which nested properties
     * of a Java Bean will be resolved. This helps in preventing stack overflow errors
     * when dealing with deeply nested objects. The default value is defined by
     * {@link #DEFAULT_BEAN_PROPERTIES_MAX_RESOLVED_DEPTH_PROPERTY_VALUE}.
     * </p>
     *
     * <h4>Example Usage</h4>
     * <pre>{@code
     * // Setting the system property to limit the resolution depth
     * System.setProperty(BEAN_PROPERTIES_MAX_RESOLVED_DEPTH_PROPERTY_NAME, "50");
     * }</pre>
     */
    public static final String BEAN_PROPERTIES_MAX_RESOLVED_DEPTH_PROPERTY_NAME = MICROSPHERE_PROPERTY_NAME_PREFIX + "bean.properties.max-resolved-depth";

    /**
     * The default maximum levels of resolving properties of a bean, default is 100
     */
    public static final int DEFAULT_BEAN_PROPERTIES_MAX_RESOLVED_DEPTH = parseInt(DEFAULT_BEAN_PROPERTIES_MAX_RESOLVED_DEPTH_PROPERTY_VALUE);

    /**
     * The maximum levels of resolving properties of a bean, default is 100
     */
    @ConfigurationProperty(
            name = BEAN_PROPERTIES_MAX_RESOLVED_DEPTH_PROPERTY_NAME,
            defaultValue = DEFAULT_BEAN_PROPERTIES_MAX_RESOLVED_DEPTH_PROPERTY_VALUE,
            description = "The maximum depth of resolving properties of a bean in order to avoid stack overflow, " +
                    "default is " + DEFAULT_BEAN_PROPERTIES_MAX_RESOLVED_DEPTH_PROPERTY_VALUE
    )
    public static final int BEAN_PROPERTIES_MAX_RESOLVED_DEPTH = getInteger(BEAN_PROPERTIES_MAX_RESOLVED_DEPTH_PROPERTY_NAME, DEFAULT_BEAN_PROPERTIES_MAX_RESOLVED_DEPTH);

    /**
     * The property value of default cache size of {@link BeanMetadata}, default value : "64"
     */
    static final String BEAN_METADATA_CACHE_SIZE_DEFAULT_PROPERTY_VALUE = "64";

    /**
     * The default cache size of {@link BeanMetadata}, default value : 64
     */
    public static final int DEFAULT_BEAN_METADATA_CACHE_SIZE = parseInt(BEAN_METADATA_CACHE_SIZE_DEFAULT_PROPERTY_VALUE);

    /**
     * The property name of cache size of {@link BeanMetadata} :  "microsphere.bean.metadata.cache.size"
     */
    public static final String BEAN_METADATA_CACHE_SIZE_PROPERTY_NAME = MICROSPHERE_PROPERTY_NAME_PREFIX + "bean.metadata.cache.size";

    /**
     * The cache size of {@link BeanMetadata}
     */
    @ConfigurationProperty(
            name = BEAN_METADATA_CACHE_SIZE_PROPERTY_NAME,
            defaultValue = BEAN_METADATA_CACHE_SIZE_DEFAULT_PROPERTY_VALUE,
            description = "The cache size of BeanMetadata, default is " + BEAN_METADATA_CACHE_SIZE_DEFAULT_PROPERTY_VALUE
    )
    public static final int BEAN_METADATA_CACHE_SIZE = getInteger(BEAN_METADATA_CACHE_SIZE_PROPERTY_NAME, DEFAULT_BEAN_METADATA_CACHE_SIZE);

    private static final ConcurrentMap<Class<?>, BeanMetadata> beanMetadataCache = newConcurrentHashMap(BEAN_METADATA_CACHE_SIZE);

    /**
     * Resolves the properties of a given Java Bean and returns them as a {@link Map}.
     * <p>
     * This method introspects the provided bean, extracts its properties using
     * {@link PropertyDescriptor PropertyDescriptors}, and constructs a map where
     * each key is the uncapitalized property name and each value is the resolved
     * property value. The resolution process handles nested objects, arrays, lists,
     * sets, and maps recursively up to a maximum depth defined by
     * {@link #BEAN_PROPERTIES_MAX_RESOLVED_DEPTH}.
     * </p>
     *
     * <h4>Example Usage</h4>
     * <pre>{@code
     * public class Person {
     *     private String name;
     *     private Address address;
     *
     *     // Getters and setters...
     * }
     *
     * public class Address {
     *     private String city;
     *
     *     // Getters and setters...
     * }
     *
     * Person person = new Person();
     * person.setName("John Doe");
     * Address address = new Address();
     * address.setCity("New York");
     * person.setAddress(address);
     *
     * Map<String, Object> properties = BeanUtils.resolvePropertiesAsMap(person);
     * // Resulting map:
     * // {
     * //   "name": "John Doe",
     * //   "address": {
     * //     "city": "New York"
     * //   }
     * // }
     * }</pre>
     *
     * @param bean the Java Bean whose properties are to be resolved; may be {@code null}
     * @return an unmodifiable {@link Map} containing the resolved properties,
     * or an empty map if the bean is {@code null} or maximum resolution
     * depth is reached
     * @see #resolvePropertiesAsMap(Object, int)
     * @see #BEAN_PROPERTIES_MAX_RESOLVED_DEPTH
     */
    @Nonnull
    @Immutable
    public static Map<String, Object> resolvePropertiesAsMap(@Nullable Object bean) {
        return resolvePropertiesAsMap(bean, BEAN_PROPERTIES_MAX_RESOLVED_DEPTH);
    }

    /**
     * Resolves the properties of a given Java Bean up to a specified maximum depth and returns them as a {@link Map}.
     * <p>
     * This method introspects the provided bean, extracts its properties using
     * {@link PropertyDescriptor PropertyDescriptors}, and constructs a map where
     * each key is the uncapitalized property name and each value is the resolved
     * property value. The resolution process handles nested objects, arrays, lists,
     * sets, and maps recursively, but will stop resolving further once the specified
     * {@code maxResolvedDepth} is reached.
     * </p>
     *
     * <h4>Example Usage</h4>
     * <pre>{@code
     * public class Person {
     *     private String name;
     *     private Address address;
     *
     *     // Getters and setters...
     * }
     *
     * public class Address {
     *     private String city;
     *     private Country country;
     *
     *     // Getters and setters...
     * }
     *
     * public class Country {
     *     private String name;
     *
     *     // Getters and setters...
     * }
     *
     * Person person = new Person();
     * person.setName("John Doe");
     * Address address = new Address();
     * address.setCity("New York");
     * Country country = new Country();
     * country.setName("USA");
     * address.setCountry(country);
     * person.setAddress(address);
     *
     * Map<String, Object> properties = BeanUtils.resolvePropertiesAsMap(person, 2);
     * // Resulting map (depth limited to 2):
     * // {
     * //   "name": "John Doe",
     * //   "address": {
     * //     "city": "New York",
     * //     "country": {}  // country's properties not resolved due to depth limit
     * //   }
     * // }
     * }</pre>
     *
     * @param bean             the Java Bean whose properties are to be resolved; may be {@code null}
     * @param maxResolvedDepth the maximum depth to which nested properties should be resolved;
     *                         must be non-negative
     * @return an unmodifiable {@link Map} containing the resolved properties,
     * or an empty map if the bean is {@code null} or maximum resolution
     * depth is reached
     * @throws IllegalArgumentException if {@code maxResolvedDepth} is negative
     * @see #resolvePropertiesAsMap(Object)
     * @see #resolvePropertiesAsMap(Object, MutableInteger, int)
     */
    @Nonnull
    @Immutable
    public static Map<String, Object> resolvePropertiesAsMap(@Nullable Object bean, int maxResolvedDepth) {
        return resolvePropertiesAsMap(bean, of(0), maxResolvedDepth);
    }

    /**
     * Gets the {@link BeanMetadata} for the specified {@link Class}.
     * <p>
     * This method retrieves the metadata associated with a given class, caching
     * the result to avoid repeated introspection overhead. The metadata contains
     * information about the bean's properties, methods, and other characteristics
     * necessary for Java Beans operations.
     * </p>
     *
     * <h4>Example Usage</h4>
     * <pre>{@code
     * public class Person {
     *     private String name;
     *     private int age;
     *
     *     // Getters and setters...
     * }
     *
     * BeanMetadata metadata = BeanUtils.getBeanMetadata(Person.class);
     * System.out.println(metadata.getProperties().size()); // Outputs: 2 (name and age)
     * System.out.println(metadata.getProperty("name"));   // Returns PropertyDescriptor for name
     * }</pre>
     *
     * @param beanClass the class for which to retrieve bean metadata; must not be {@code null}
     * @return the {@link BeanMetadata} for the specified class, never {@code null}
     * @throws RuntimeException if an exception occurs during bean introspection
     * @see #BEAN_METADATA_CACHE_SIZE
     */
    @Nonnull
    public static BeanMetadata getBeanMetadata(@Nonnull Class<?> beanClass) {
        return beanMetadataCache.computeIfAbsent(beanClass, BeanMetadata::of);
    }

    /**
     * Finds the write method (setter) for a specified property of a given bean.
     * <p>
     * This method retrieves the {@link PropertyDescriptor} for the specified property
     * from the provided {@link BeanMetadata}. If the property descriptor exists and
     * has a write method, that method is returned. Otherwise, {@code null} is returned.
     * </p>
     *
     * <h4>Example Usage</h4>
     * <pre>{@code
     * // Example 1: Finding a write method for a simple property
     * BeanMetadata metadata = BeanMetadata.of(Person.class);
     * Method setNameMethod = BeanUtils.findWriteMethod(metadata, "name");
     * if (setNameMethod != null) {
     *     System.out.println("Found setter method: " + setNameMethod.getName());
     * }
     *
     * // Example 2: Handling a property with no setter
     * Method readOnlyPropertyMethod = BeanUtils.findWriteMethod(metadata, "readOnlyProperty");
     * if (readOnlyPropertyMethod == null) {
     *     System.out.println("No setter method found for 'readOnlyProperty'");
     * }
     * }</pre>
     *
     * @param beanMetadata the metadata of the bean to introspect; must not be {@code null}
     * @param propertyName the name of the property for which to find the write method;
     *                     must not be {@code null} or empty
     * @return the write method (setter) for the specified property, or {@code null}
     * if no such method exists or the property is not found
     * @throws IllegalArgumentException if {@code beanMetadata} or {@code propertyName} is {@code null}
     */
    @Nullable
    public static Method findWriteMethod(@Nonnull BeanMetadata beanMetadata, @Nullable String propertyName) {
        PropertyDescriptor propertyDescriptor = findPropertyDescriptor(beanMetadata, propertyName);
        if (propertyDescriptor == null) {
            return null;
        }
        Method writeMethod = propertyDescriptor.getWriteMethod();
        if (writeMethod == null) {
            if (logger.isTraceEnabled()) {
                logger.trace("The property[name : '{}'] of Bean[class : '{}'] has no write method, skipping...",
                        propertyName, getTypeName(beanMetadata.getBeanClass()));
            }
        }
        return writeMethod;
    }

    /**
     * Finds the {@link PropertyDescriptor} for a specified property of a given bean.
     * <p>
     * This method retrieves the {@link PropertyDescriptor} for the specified property
     * from the provided {@link BeanMetadata}. If the property descriptor exists, it is returned.
     * Otherwise, {@code null} is returned. If the property descriptor is not found,
     * a trace log message will be recorded.
     * </p>
     *
     * <h4>Example Usage</h4>
     * <pre>{@code
     * // Example 1: Finding a property descriptor for a simple property
     * BeanMetadata metadata = BeanMetadata.of(Person.class);
     * PropertyDescriptor nameDescriptor = BeanUtils.findPropertyDescriptor(metadata, "name");
     * if (nameDescriptor != null) {
     *     System.out.println("Found property descriptor: " + nameDescriptor.getName());
     * }
     *
     * // Example 2: Handling a non-existent property
     * PropertyDescriptor nonExistentDescriptor = BeanUtils.findPropertyDescriptor(metadata, "nonExistentProperty");
     * if (nonExistentDescriptor == null) {
     *     System.out.println("Property descriptor not found for 'nonExistentProperty'");
     * }
     * }</pre>
     *
     * @param beanMetadata the metadata of the bean to introspect; must not be {@code null}
     * @param propertyName the name of the property for which to find the descriptor;
     *                     must not be {@code null} or empty
     * @return the {@link PropertyDescriptor} for the specified property, or {@code null}
     * if no such descriptor exists or the property is not found
     * @throws IllegalArgumentException if {@code beanMetadata} or {@code propertyName} is {@code null}
     */
    @Nullable
    public static PropertyDescriptor findPropertyDescriptor(@Nonnull BeanMetadata beanMetadata, @Nullable String propertyName) {
        PropertyDescriptor propertyDescriptor = beanMetadata.getPropertyDescriptor(propertyName);
        if (propertyDescriptor == null) {
            if (logger.isTraceEnabled()) {
                logger.trace("The property[name : '{}'] of Bean[class : '{}'] has no property descriptor, skipping...",
                        propertyName, getTypeName(beanMetadata.getBeanClass()));
            }
        }
        return propertyDescriptor;
    }

    /**
     * Resolves the properties of a given Java Bean recursively up to a specified maximum depth,
     * tracking the current depth with a {@link MutableInteger}, and returns them as a {@link Map}.
     * <p>
     * This method introspects the provided bean, extracts its properties using
     * {@link PropertyDescriptor PropertyDescriptors}, and constructs a map where
     * each key is the uncapitalized property name and each value is the resolved
     * property value. The resolution process handles nested objects, arrays, lists,
     * sets, and maps recursively, but will stop resolving further once the specified
     * {@code maxResolvedDepth} is reached. The {@code resolvedDepth} parameter is
     * used to track the current depth of recursion and is incremented upon each call.
     * </p>
     *
     * <h4>Example Usage</h4>
     * <pre>{@code
     * public class Person {
     *     private String name;
     *     private Address address;
     *
     *     // Getters and setters...
     * }
     *
     * public class Address {
     *     private String city;
     *     private Country country;
     *
     *     // Getters and setters...
     * }
     *
     * public class Country {
     *     private String name;
     *
     *     // Getters and setters...
     * }
     *
     * Person person = new Person();
     * person.setName("John Doe");
     * Address address = new Address();
     * address.setCity("New York");
     * Country country = new Country();
     * country.setName("USA");
     * address.setCountry(country);
     * person.setAddress(address);
     *
     * MutableInteger depth = MutableInteger.of(0);
     * Map<String, Object> properties = BeanUtils.resolvePropertiesAsMap(person, depth, 3);
     * // Resulting map (depth limited to 3):
     * // {
     * //   "name": "John Doe",
     * //   "address": {
     * //     "city": "New York",
     * //     "country": {
     * //       "name": "USA"
     * //     }
     * //   }
     * // }
     * }</pre>
     *
     * @param bean             the Java Bean whose properties are to be resolved; may be {@code null}
     * @param resolvedDepth    the current depth of property resolution, incremented on each recursive call;
     *                         must not be {@code null}
     * @param maxResolvedDepth the maximum depth to which nested properties should be resolved;
     *                         must be non-negative
     * @return an unmodifiable {@link Map} containing the resolved properties,
     * or an empty map if the bean is {@code null} or maximum resolution
     * depth is reached
     * @throws IllegalArgumentException if {@code maxResolvedDepth} is negative
     * @see #resolvePropertiesAsMap(Object)
     * @see #resolvePropertiesAsMap(Object, int)
     */
    @Nonnull
    @Immutable
    protected static Map<String, Object> resolvePropertiesAsMap(@Nullable Object bean, @Nonnull MutableInteger resolvedDepth, int maxResolvedDepth) {
        if (bean == null) {
            return emptyMap();
        }
        // check the maximum depth of resolving properties
        if (resolvedDepth.incrementAndGet() >= maxResolvedDepth) {
            return emptyMap();
        }

        Class<?> beanClass = bean.getClass();
        BeanMetadata beanMetadata = getBeanMetadata(beanClass);
        Map<String, PropertyDescriptor> propertyDescriptorsMap = beanMetadata.getPropertyDescriptorsMap();
        HashMap<String, Object> propertiesMap = newFixedHashMap(propertyDescriptorsMap.size());
        for (Map.Entry<String, PropertyDescriptor> entry : propertyDescriptorsMap.entrySet()) {
            String propertyName = entry.getKey();
            PropertyDescriptor propertyDescriptor = entry.getValue();
            Object propertyValue = resolveProperty(bean, propertyDescriptor, resolvedDepth, maxResolvedDepth);
            propertiesMap.put(propertyName, propertyValue);
        }
        return unmodifiableMap(propertiesMap);
    }

    static Object resolveProperty(Object instance, PropertyDescriptor propertyDescriptor, MutableInteger resolvedDepth, int maxResolvedDepth) {
        Method readMethod = propertyDescriptor.getReadMethod();
        if (readMethod == null) {
            return null;
        }
        trySetAccessible(readMethod);
        Object propertyValue = invokeMethod(instance, readMethod);
        Class<?> propertyType = propertyDescriptor.getPropertyType();
        return resolveProperty(propertyValue, propertyType, resolvedDepth, maxResolvedDepth);
    }

    static Object resolveProperty(Object value, MutableInteger resolvedDepth, int maxResolvedDepth) {
        return resolveProperty(value, nullSafe(value, Object::getClass), resolvedDepth, maxResolvedDepth);
    }

    static Object resolveProperty(Object value, Class<?> valueType, MutableInteger resolvedDepth, int maxResolvedDepth) {
        if (value == null) {
            return null;
        }

        if (isPrimitive(valueType)
                || isSimpleType(valueType)
                || isCharSequence(valueType)
                || isNumber(valueType)
                || isEnum(valueType)
                || isClass(value)
        ) {
            // do nothing, just return the propertyValue
            return value;
        } else if (isArray(valueType)) {
            return toArray(value, valueType, resolvedDepth, maxResolvedDepth);
        } else if (isList(valueType)) {
            return toList(value, resolvedDepth, maxResolvedDepth);
        } else if (isSet(valueType)) {
            return toSet(value, resolvedDepth, maxResolvedDepth);
        } else if (isQueue(valueType)) {
            return toQueue(value, resolvedDepth, maxResolvedDepth);
        } else if (isEnumeration(valueType)) {
            return toEnumeration(value, resolvedDepth, maxResolvedDepth);
        } else if (isMap(valueType)) {
            return toMap(value, resolvedDepth, maxResolvedDepth);
        } else { // as the POJO
            return resolvePropertiesAsMap(value, resolvedDepth, maxResolvedDepth);
        }
    }

    static Object toArray(Object value, Class<?> valueType, MutableInteger resolvedDepth, int maxResolvedDepth) {
        int length = getLength(value);
        Object newArray = newInstance(Object.class, length);
        for (int i = 0; i < length; i++) {
            Object element = get(value, i);
            set(newArray, i, resolveProperty(element, valueType.getComponentType(), resolvedDepth, maxResolvedDepth));
        }
        return newArray;
    }

    static List<?> toList(Object value, MutableInteger resolvedDepth, int maxResolvedDepth) {
        List<?> list = (List<?>) value;
        ArrayList<Object> newList = newArrayList(size(list));
        addValues(newList, list, resolvedDepth, maxResolvedDepth);
        return newList;
    }

    static Set<?> toSet(Object value, MutableInteger resolvedDepth, int maxResolvedDepth) {
        Set<?> set = (Set<?>) value;
        LinkedHashSet<Object> newSet = newFixedLinkedHashSet(size(set));
        addValues(newSet, set, resolvedDepth, maxResolvedDepth);
        return newSet;
    }

    static Queue<?> toQueue(Object value, MutableInteger resolvedDepth, int maxResolvedDepth) {
        Queue<?> queue = (Queue<?>) value;
        ArrayDeque<Object> newQueue = newArrayDeque(size(queue));
        addValues(newQueue, queue, resolvedDepth, maxResolvedDepth);
        return newQueue;
    }

    static Enumeration<?> toEnumeration(Object value, MutableInteger resolvedDepth, int maxResolvedDepth) {
        Enumeration<?> enumeration = (Enumeration<?>) value;
        LinkedList<Object> newList = newLinkedList();
        addValues(newList, toIterable(enumeration), resolvedDepth, maxResolvedDepth);
        return enumeration(newList);
    }

    static Object toMap(Object value, MutableInteger resolvedDepth, int maxResolvedDepth) {
        Map<?, ?> map = (Map<?, ?>) value;
        LinkedHashMap<Object, Object> newMap = newFixedLinkedHashMap(size(map));
        for (Map.Entry<?, ?> entry : map.entrySet()) {
            newMap.put(entry.getKey(), resolveProperty(entry.getValue(), resolvedDepth, maxResolvedDepth));
        }
        return newMap;
    }

    static void addValues(Collection<Object> targetValues, Iterable<?> sourceValues, MutableInteger resolvedDepth, int maxResolvedDepth) {
        for (Object value : sourceValues) {
            Object resolvedValue = resolveProperty(value, resolvedDepth, maxResolvedDepth);
            targetValues.add(resolvedValue);
        }
    }

    private BeanUtils() {
    }
}
