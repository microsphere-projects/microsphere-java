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
package io.microsphere.classloading;

import io.microsphere.annotation.Nonnull;
import io.microsphere.annotation.Nullable;
import io.microsphere.io.FastByteArrayInputStream;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.util.List;
import java.util.Set;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;

import static io.microsphere.collection.CollectionUtils.first;
import static io.microsphere.collection.ListUtils.first;
import static io.microsphere.io.FileUtils.resolveRelativePath;
import static io.microsphere.io.IOUtils.close;
import static io.microsphere.io.IOUtils.toByteArray;
import static io.microsphere.io.scanner.SimpleFileScanner.INSTANCE;
import static io.microsphere.net.URLUtils.resolveArchiveFile;
import static io.microsphere.util.jar.JarUtils.filter;

/**
 * An abstract base class for implementing {@link ArtifactResourceResolver} that provides a
 * skeletal implementation to resolve artifact resources from either a streamable resource (like a URL)
 * or an archive file (like a JAR). This class handles common concerns such as:
 *
 * <ul>
 *     <li><b>Stream Handling:</b> Reads and processes artifact metadata from various sources including URLs, JAR files, and directories.</li>
 *     <li><b>Error Handling:</b> Provides consistent error logging when reading or resolving artifacts fails.</li>
 *     <li><b>Archive Support:</b> Offers utility methods to extract metadata from JARs or files within a directory structure.</li>
 *     <li><b>Extensibility:</b> Declares abstract methods that subclasses must implement to define custom logic for identifying
 *         metadata locations and constructing artifact instances.</li>
 * </ul>
 *
 * <h3>Key Abstract Methods</h3>
 * <ul>
 *     <li>{@link #isArtifactMetadata(String)}: Determines if the given relative path represents an artifact metadata file.</li>
 *     <li>{@link #resolve(URL, InputStream, ClassLoader)}: Constructs an artifact from the provided metadata stream.</li>
 * </ul>
 *
 * <h3>Example Usage</h3>
 * <pre>{@code
 * public class CustomStreamArtifactResourceResolver extends StreamArtifactResourceResolver {
 *
 *     public CustomStreamArtifactResourceResolver(ClassLoader classLoader, int priority) {
 *         super(classLoader, priority);
 *     }
 *
 *     @Override
 *     protected boolean isArtifactMetadata(String relativePath) {
 *         return relativePath.equals("META-INF/custom-artifact.properties");
 *     }
 *
 *     @Override
 *     protected Artifact resolve(URL resourceURL, InputStream artifactMetadataData, ClassLoader classLoader) throws IOException {
 *         Properties properties = new Properties();
 *         properties.load(artifactMetadataData);
 *         return new DefaultArtifact(resourceURL, properties);
 *     }
 * }
 * }</pre>
 *
 * <p>In the example above:
 * <ul>
 *     <li>The constructor forwards the class loader and priority to the superclass.</li>
 *     <li>{@code isArtifactMetadata()} checks whether a given path matches the expected metadata location.</li>
 *     <li>{@code resolve()} parses the metadata stream into a custom artifact instance.</li>
 * </ul>
 *
 * @author <a href="mailto:mercyblitz@gmail.com">Mercy</a>
 * @see ArtifactResourceResolver
 * @see AbstractArtifactResourceResolver
 * @since 1.0.0
 */
public abstract class StreamArtifactResourceResolver extends AbstractArtifactResourceResolver {

    protected StreamArtifactResourceResolver(int priority) {
        super(priority);
    }

    protected StreamArtifactResourceResolver(@Nullable ClassLoader classLoader, int priority) {
        super(classLoader, priority);
    }

    @Nullable
    @Override
    public final Artifact resolve(@Nullable URL resourceURL) {
        if (resourceURL == null) {
            return null;
        }

        File archiveFile = resolveArchiveFile(resourceURL);
        InputStream artifactMetadataData = null;
        Artifact artifact = null;
        try {
            if (archiveFile == null) {
                if (logger.isTraceEnabled()) {
                    logger.trace("The resourceURL['{}'] can't be resolved to be an archive file", resourceURL);
                }
                artifactMetadataData = readArtifactMetadataDataFromResource(resourceURL, classLoader);
            } else {
                artifactMetadataData = readArtifactMetadataDataFromArchiveFile(archiveFile);
            }
            if (artifactMetadataData != null) {
                artifact = resolve(resourceURL, artifactMetadataData, classLoader);
            }
        } catch (IOException e) {
            logger.error("The Artifact can't be resolved from the resource URL : {}", resourceURL, e);
        } finally {
            // close the InputStream
            close(artifactMetadataData);
        }
        return artifact;
    }

    /**
     * Reads the artifact metadata as a stream from the given resource URL.
     *
     * <p><b>Stream ownership:</b> the returned {@link InputStream} is owned by the caller, who is
     * responsible for closing it. The default {@link #resolve(URL)} entry point always closes the
     * returned stream in a {@code finally} block, so subclasses do not need to close it themselves
     * when it is returned to that caller; however, any other caller of this method must close it.
     *
     * @param resourceURL the resource URL to read the metadata from
     * @param classLoader the class loader associated with the resource
     * @return the metadata stream, or {@code null} if no metadata is found
     * @throws IOException if reading the metadata fails
     */
    @Nullable
    protected InputStream readArtifactMetadataDataFromResource(@Nullable URL resourceURL, @Nullable ClassLoader classLoader) throws IOException {
        return null;
    }

    /**
     * Reads the artifact metadata as a stream from the given archive file (JAR or directory).
     *
     * <p><b>Stream ownership:</b> the returned {@link InputStream} is owned by the caller, who is
     * responsible for closing it. The default {@link #resolve(URL)} entry point always closes the
     * returned stream in a {@code finally} block.
     *
     * @param archiveFile the archive file or directory to read the metadata from
     * @return the metadata stream, or {@code null} if no metadata is found
     * @throws IOException if reading the metadata fails
     */
    @Nullable
    protected InputStream readArtifactMetadataDataFromArchiveFile(@Nonnull File archiveFile) throws IOException {
        if (archiveFile.isDirectory()) {
            return readArtifactMetadataDataFromDirectory(archiveFile);
        } else {
            return readArtifactMetadataDataFromFile(archiveFile);
        }
    }

    /**
     * Reads the artifact metadata as a stream from a non-directory archive file (e.g. a JAR).
     *
     * <p><b>Stream ownership:</b> the returned {@link InputStream} is owned by the caller, who is
     * responsible for closing it. Note that the content is fully buffered into memory before the
     * {@link JarFile} is closed, so the returned stream is not backed by an open file descriptor.
     *
     * @param archiveFile the archive file (non-directory) to read the metadata from
     * @return the metadata stream, or {@code null} if no metadata is found
     * @throws IOException if reading the metadata fails
     */
    @Nullable
    protected InputStream readArtifactMetadataDataFromFile(@Nonnull File archiveFile) throws IOException {
        try (JarFile jarFile = new JarFile(archiveFile)) {
            JarEntry jarEntry = findArtifactMetadataEntry(jarFile);
            if (jarEntry == null) {
                if (logger.isTraceEnabled()) {
                    logger.trace("The artifact metadata entry can't be resolved from the JarFile[path: '{}']", archiveFile);
                }
                return null;
            }
            // Buffer the entire content so the JarFile can be closed safely
            try (InputStream inputStream = jarFile.getInputStream(jarEntry)) {
                return new FastByteArrayInputStream(toByteArray(inputStream));
            }
        }
    }

    /**
     * Reads the artifact metadata as a stream from a directory that contains the metadata file.
     *
     * <p><b>Stream ownership:</b> the returned {@link InputStream} is owned by the caller, who is
     * responsible for closing it. The default {@link #resolve(URL)} entry point always closes the
     * returned stream in a {@code finally} block. Unlike
     * {@link #readArtifactMetadataDataFromFile(File)}, the returned stream is backed by a live
     * {@link FileInputStream} holding an open file descriptor, so it must be closed promptly to
     * avoid leaking that descriptor.
     *
     * @param directory the directory to scan for the metadata file
     * @return the metadata stream, or {@code null} if no metadata file is found
     * @throws IOException if reading the metadata fails
     */
    @Nullable
    protected InputStream readArtifactMetadataDataFromDirectory(@Nonnull File directory) throws IOException {
        File artifactMetadataFile = findArtifactMetadata(directory);
        if (artifactMetadataFile == null) {
            if (logger.isTraceEnabled()) {
                logger.trace("The artifact metadata file can't be found in the directory[path: '{}']", directory);
            }
            return null;
        }
        return new FileInputStream(artifactMetadataFile);
    }

    @Nullable
    protected JarEntry findArtifactMetadataEntry(@Nullable JarFile jarFile) {
        List<JarEntry> entries = filter(jarFile, this::isArtifactMetadataEntry);
        return first(entries);
    }

    @Nullable
    protected File findArtifactMetadata(@Nonnull File directory) {
        Set<File> files = INSTANCE.scan(directory, true, file -> isArtifactMetadataFile(directory, file));
        return first(files);
    }

    protected boolean isArtifactMetadataEntry(@Nonnull JarEntry jarEntry) {
        return isArtifactMetadata(jarEntry.getName());
    }

    protected boolean isArtifactMetadataFile(@Nonnull File directory, @Nonnull File file) {
        String path = resolveRelativePath(directory, file);
        return isArtifactMetadata(path);
    }

    protected abstract boolean isArtifactMetadata(@Nonnull String relativePath);

    @Nullable
    protected abstract Artifact resolve(@Nullable URL resourceURL, @Nonnull InputStream artifactMetadataData,
                                        @Nullable ClassLoader classLoader) throws IOException;
}
