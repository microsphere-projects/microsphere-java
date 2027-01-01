package io.microsphere.classloading;

import io.microsphere.annotation.Immutable;
import io.microsphere.annotation.Nonnull;
import io.microsphere.annotation.Nullable;
import io.microsphere.lang.Prioritized;
import io.microsphere.logging.Logger;

import java.net.URL;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static io.microsphere.collection.CollectionUtils.size;
import static io.microsphere.collection.ListUtils.newArrayList;
import static io.microsphere.collection.SetUtils.newLinkedHashSet;
import static io.microsphere.logging.LoggerFactory.getLogger;
import static io.microsphere.util.ClassLoaderUtils.findAllClassPathURLs;
import static io.microsphere.util.ClassLoaderUtils.getClassLoader;
import static io.microsphere.util.ClassLoaderUtils.getClassResource;
import static io.microsphere.util.ClassPathUtils.getBootstrapClassPaths;
import static io.microsphere.util.ObjectUtils.defaultIfNull;
import static io.microsphere.util.ServiceLoaderUtils.loadServicesList;
import static io.microsphere.util.SystemUtils.JAVA_HOME;
import static java.util.Collections.emptyList;
import static java.util.Collections.unmodifiableList;

/**
 * The {@code ArtifactDetector} class is responsible for detecting and resolving artifacts from the classpath.
 * It uses a list of registered {@link ArtifactResourceResolver} implementations to resolve each URL in the classpath
 * into an appropriate {@link Artifact} instance.
 *
 * <p>{@code ArtifactDetector} supports filtering out JDK internal libraries based on the configuration flag
 * provided during detection. It also allows customization through different {@link ArtifactResourceResolver}
 * implementations that can be loaded via service loading mechanism.</p>
 *
 * <h2>Example Usage</h2>
 * <pre>{@code
 * // Create an instance using the default ClassLoader
 * ArtifactDetector detector = new ArtifactDetector();
 *
 * // Detect all artifacts including JDK libraries
 * List<Artifact> artifactsIncludingJDK = detector.detect(true);
 *
 * // Detect artifacts excluding JDK libraries
 * List<Artifact> artifactsExcludingJDK = detector.detect(false);
 * }</pre>
 *
 * <p>You can also provide a custom {@link ArtifactResourceResolver} implementation like below:</p>
 *
 * <pre>{@code
 * public class CustomArtifactResolver implements ArtifactResourceResolver {
 *     public Artifact resolve(URL classPathURL) {
 *         if (classPathURL.getProtocol().equals("file")) {
 *             return new FileArtifact(classPathURL); // hypothetical custom artifact
 *         }
 *         return null;
 *     }
 *
 *     public int getPriority() {
 *         return Prioritized.MAX_PRIORITY; // highest priority
 *     }
 * }
 * }</pre>
 *
 * <p>Once registered via service loader or manually added, it will be used by the detector accordingly.</p>
 *
 * @author <a href="mailto:mercyblitz@gmail.com">Mercy</a>
 * @see Artifact
 * @see ArtifactResourceResolver
 * @see Prioritized
 * @since 1.0.0
 */
public class ArtifactDetector {

    private static final Logger logger = getLogger(ArtifactDetector.class);

    private static final String JAVA_HOME_PATH = JAVA_HOME;

    final ClassLoader classLoader;

    private final List<ArtifactResourceResolver> artifactResourceResolvers;

    public ArtifactDetector() {
        this(null);
    }

    public ArtifactDetector(@Nullable ClassLoader classLoader) {
        ClassLoader actualClassLoader = defaultIfNull(classLoader, () -> getClassLoader(getClass()));
        this.artifactResourceResolvers = loadServicesList(ArtifactResourceResolver.class, actualClassLoader, true);
        this.classLoader = actualClassLoader;
        if (logger.isTraceEnabled()) {
            logger.trace("ClassLoader[argument : {} , actual : {}] , ArtifactResolver List : {}",
                    classLoader, actualClassLoader, this.artifactResourceResolvers);
        }
    }

    @Nonnull
    @Immutable
    public List<Artifact> detect() {
        return detect(true);
    }

    @Nonnull
    @Immutable
    public List<Artifact> detect(boolean includedJdkLibraries) {
        Set<URL> classPathURLs = getClassPathURLs(includedJdkLibraries);
        return detect(classPathURLs);
    }

    @Nonnull
    @Immutable
    public List<Artifact> detect(@Nullable Set<URL> classPathURLs) {
        int size = size(classPathURLs);
        if (size < 1) {
            return emptyList();
        }
        ArrayList<Artifact> artifactList = newArrayList(size);
        for (URL classPathURL : classPathURLs) {
            Artifact artifact = detect(classPathURL);
            if (artifact != null) {
                artifactList.add(artifact);
            }
        }
        return unmodifiableList(artifactList);
    }

    @Nullable
    public Artifact detect(@Nonnull Class<?> classInResource) {
        URL classResource = getClassResource(classInResource);
        return detect(classResource);
    }

    @Nullable
    public Artifact detect(@Nullable URL classPathURL) {
        Artifact artifact = null;
        for (ArtifactResourceResolver artifactResourceResolver : artifactResourceResolvers) {
            artifact = artifactResourceResolver.resolve(classPathURL);
            if (artifact != null) {
                if (logger.isTraceEnabled()) {
                    logger.trace("The {} was detected from the URL of Class-Path : {}", artifact, classPathURL);
                }
                break;
            }
        }
        return artifact;
    }

    @Nonnull
    protected Set<URL> getClassPathURLs(boolean includedJdkLibraries) {
        Set<URL> urls = findAllClassPathURLs(classLoader);
        LinkedHashSet<URL> classPathURLs = newLinkedHashSet(urls);
        if (!includedJdkLibraries) {
            removeJdkClassPathURLs(classPathURLs);
        }
        if (logger.isTraceEnabled()) {
            logger.trace("ClassLoader[{}] covers the URLs[expected: {}, actual: {}], class-path : {}",
                    classLoader, urls.size(), classPathURLs.size(), classPathURLs);
        }
        return classPathURLs;
    }

    private void removeJdkClassPathURLs(Set<URL> classPathURLs) {
        removeJdkClassPathURLs(classPathURLs, getBootstrapClassPaths());
    }

    static void removeJdkClassPathURLs(Set<URL> classPathURLs, Set<String> bootstrapClassPaths) {
        Iterator<URL> iterator = classPathURLs.iterator();
        while (iterator.hasNext()) {
            URL url = iterator.next();
            if (isJdkClassPath(url.getPath(), bootstrapClassPaths)) {
                iterator.remove();
            }
        }
    }

    static boolean isJdkClassPath(String path, Set<String> bootstrapClassPaths) {
        return bootstrapClassPaths.contains(path) || path.contains(JAVA_HOME_PATH);
    }
}
