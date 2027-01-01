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
package io.microsphere.jdk.tools.compiler;

import io.microsphere.annotation.Nonnull;
import io.microsphere.annotation.Nullable;
import io.microsphere.io.StringBuilderWriter;
import io.microsphere.logging.Logger;

import javax.annotation.processing.Processor;
import javax.tools.DiagnosticListener;
import javax.tools.JavaCompiler;
import javax.tools.JavaCompiler.CompilationTask;
import javax.tools.JavaFileObject;
import javax.tools.StandardJavaFileManager;
import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.nio.charset.Charset;
import java.security.CodeSource;
import java.security.ProtectionDomain;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

import static io.microsphere.collection.CollectionUtils.addAll;
import static io.microsphere.collection.CollectionUtils.first;
import static io.microsphere.collection.CollectionUtils.isEmpty;
import static io.microsphere.collection.Lists.ofList;
import static io.microsphere.collection.SetUtils.newLinkedHashSet;
import static io.microsphere.collection.Sets.ofSet;
import static io.microsphere.constants.FileConstants.JAVA_EXTENSION;
import static io.microsphere.constants.SymbolConstants.DOT_CHAR;
import static io.microsphere.io.scanner.SimpleFileScanner.INSTANCE;
import static io.microsphere.logging.LoggerFactory.getLogger;
import static io.microsphere.text.FormatUtils.format;
import static io.microsphere.util.ArrayUtils.ofArray;
import static io.microsphere.util.Assert.assertNotNull;
import static io.microsphere.util.ClassUtils.getTypeName;
import static io.microsphere.util.StringUtils.substringBefore;
import static java.io.File.separatorChar;
import static java.util.Collections.emptyList;
import static java.util.Collections.emptySet;
import static java.util.Collections.unmodifiableList;
import static java.util.Collections.unmodifiableSet;
import static java.util.Objects.requireNonNull;
import static java.util.stream.Stream.of;
import static javax.tools.StandardLocation.CLASS_OUTPUT;
import static javax.tools.StandardLocation.SOURCE_OUTPUT;
import static javax.tools.StandardLocation.SOURCE_PATH;
import static javax.tools.ToolProvider.getSystemJavaCompiler;

/**
 * The Java Compiler
 *
 * @author <a href="mailto:mercyblitz@gmail.com">Mercy</a>
 * @since 1.0.0
 */
public class Compiler {

    private static final Logger logger = getLogger(Compiler.class);

    public static final String[] DEFAULT_OPTIONS = ofArray("-parameters", "-Xlint:-unchecked", "-nowarn",
            "-Xlint:deprecation");

    private final Set<File> sourcePaths;

    private final File targetDirectory;

    private final JavaCompiler javaCompiler;

    private Set<Processor> processors;

    private List<String> options;

    private DiagnosticListener<? super JavaFileObject> diagnosticListener;

    private Locale locale;

    private Charset charset;

    public Compiler() {
        this(defaultTargetDirectory());
    }

    public Compiler(@Nullable File targetDirectory) {
        this(defaultSourceDirectory(), targetDirectory);
    }

    public Compiler(@Nullable File defaultSourceDirectory, @Nullable File targetDirectory) {
        options(DEFAULT_OPTIONS);
        this.sourcePaths = newLinkedHashSet(defaultSourceDirectory);
        this.targetDirectory = targetDirectory;
        this.javaCompiler = requireSystemJavaCompiler(getSystemJavaCompiler());
    }

    @Nonnull
    public Compiler options(String... options) {
        this.options = ofList(options);
        return this;
    }

    @Nonnull
    public Compiler sourcePaths(File... sourcePaths) {
        addAll(this.sourcePaths, sourcePaths);
        return this;
    }

    @Nonnull
    public Compiler sourcePaths(Class<?>... sourceClasses) {
        for (Class<?> sourceClass : sourceClasses) {
            sourcePath(sourceClass);
        }
        return this;
    }

    @Nonnull
    public Compiler sourcePath(@Nonnull Class<?> sourceClass) {
        File sourcePath = detectSourcePath(sourceClass);
        if (sourcePath != null) {
            return sourcePaths(sourcePath);
        }
        return this;
    }

    @Nonnull
    public Compiler processors(Processor... processors) {
        this.processors = ofSet(processors);
        return this;
    }

    @Nonnull
    public Compiler diagnosticListener(@Nullable DiagnosticListener<? super JavaFileObject> diagnosticListener) {
        this.diagnosticListener = diagnosticListener;
        return this;
    }

    @Nonnull
    public Compiler locale(@Nullable Locale locale) {
        this.locale = locale;
        return this;
    }

    @Nonnull
    public Compiler charset(@Nullable Charset charset) {
        this.charset = charset;
        return this;
    }

    public boolean compile(Class<?>... sourceClasses) throws IOException {
        JavaCompiler javaCompiler = getJavaCompiler();
        StringBuilderWriter writer = new StringBuilderWriter();
        try (StandardJavaFileManager javaFileManager = getJavaFileManager()) {
            CompilationTask task = javaCompiler.getTask(writer, javaFileManager,
                    getDiagnosticListener(), getOptions(), null, getJavaFileObjects(javaFileManager, sourceClasses));
            task.setProcessors(this.getProcessors());
            return task.call();
        } finally {
            logger.trace("The output of the Java compiler:\n{}", writer);
        }
    }

    static JavaCompiler requireSystemJavaCompiler(@Nullable JavaCompiler javaCompiler) {
        assertNotNull(javaCompiler, () -> "No Java compiler available. Ensure this process is running on a JDK (not just a JRE).");
        return javaCompiler;
    }

    @Nonnull
    public JavaCompiler getJavaCompiler() {
        return this.javaCompiler;
    }

    @Nonnull
    public StandardJavaFileManager getJavaFileManager() throws IOException {
        StandardJavaFileManager javaFileManager = getJavaCompiler().getStandardFileManager(getDiagnosticListener(), getLocale(), getCharset());
        javaFileManager.setLocation(SOURCE_PATH, this.sourcePaths);
        javaFileManager.setLocation(CLASS_OUTPUT, ofSet(this.targetDirectory));
        javaFileManager.setLocation(SOURCE_OUTPUT, ofSet(this.targetDirectory));
        return javaFileManager;
    }

    @Nullable
    public DiagnosticListener<? super JavaFileObject> getDiagnosticListener() {
        return this.diagnosticListener;
    }

    @Nullable
    public Locale getLocale() {
        return this.locale;
    }

    @Nullable
    public Charset getCharset() {
        return this.charset;
    }

    @Nonnull
    public List<String> getOptions() {
        List<String> options = this.options;
        if (isEmpty(options)) {
            return emptyList();
        }
        return unmodifiableList(options);
    }

    @Nonnull
    public Set<Processor> getProcessors() {
        Set<Processor> processors = this.processors;
        if (processors == null) {
            return emptySet();
        }
        return unmodifiableSet(processors);
    }

    private Iterable<? extends JavaFileObject> getJavaFileObjects(StandardJavaFileManager javaFileManager, Class<?>... sourceClasses) {
        File[] javaFiles = of(sourceClasses)
                .map(this::searchJavaSourceFile)
                .filter(Objects::nonNull)
                .toArray(File[]::new);
        return javaFileManager.getJavaFileObjects(javaFiles);
    }

    private File searchJavaSourceFile(Class<?> sourceClass) {
        String javaSourceFilePath = resolveJavaSourceFileRelativePath(sourceClass);
        for (File sourceDirectory : this.sourcePaths) {
            File javaSourceFile = new File(sourceDirectory, javaSourceFilePath);
            if (javaSourceFile.exists()) {
                return javaSourceFile;
            }
        }
        return null;
    }

    static File defaultSourceDirectory() {
        return detectSourcePath(Compiler.class);
    }

    static File defaultRootDirectory() {
        return detectRootDirectory(Compiler.class);
    }

    static File defaultTargetDirectory() {
        File dir = new File(defaultRootDirectory(), "target/generated-classes");
        dir.mkdirs();
        return dir;
    }

    @Nullable
    public static File detectSourcePath(@Nonnull Class<?> sourceClass) {
        File rootDirectory = detectRootDirectory(sourceClass);
        String javaSourceFileRelativePath = resolveJavaSourceFileRelativePath(sourceClass);

        Set<File> sourceFiles = INSTANCE.scan(rootDirectory, true,
                file -> file.getAbsolutePath().endsWith(javaSourceFileRelativePath));

        File sourceFile = first(sourceFiles);
        if (sourceFile == null) {
            logger.trace("The source files of {} can't be found in the root directory[path :'{}']", sourceClass, rootDirectory);
            return null;
        }

        String javaSourceFilePath = sourceFile.getAbsolutePath();
        String javaSourcePath = substringBefore(javaSourceFilePath, javaSourceFileRelativePath);
        File sourcePath = new File(javaSourcePath);

        logger.trace("The source file[path : '{}] of {} was found in the source directory[path :'{}']", sourceFile, sourceClass, sourcePath);

        return sourcePath;
    }

    @Nonnull
    public static File detectRootDirectory(@Nonnull Class<?> sourceClass) {
        File classPath = detectClassPath(sourceClass);
        // classPath : "${rootDirectory}/target/classes"
        File classesDirectory = requireNonNull(classPath.getParentFile(),
                "The parent directory of the class path can't be detected.");
        File rootDirectory = requireNonNull(classesDirectory.getParentFile(),
                "The root directory of the class path can't be detected.");
        logger.trace("The root directory[path : '{}'] was found by the source class[name : '{}']",
                rootDirectory.getAbsolutePath(), getTypeName(sourceClass));
        return rootDirectory;
    }

    @Nonnull
    public static File detectClassPath(@Nonnull Class<?> sourceClass) {
        ProtectionDomain protectionDomain = sourceClass.getProtectionDomain();
        CodeSource codeSource = protectionDomain.getCodeSource();
        if (codeSource != null) {
            URL location = codeSource.getLocation();
            return new File(location.getPath());
        }
        String message = format("The source {} is based on the file system, the class path can't be detected.", sourceClass);
        throw new UnsupportedOperationException(message);
    }

    @Nonnull
    public static String resolveJavaSourceFileRelativePath(@Nonnull Class<?> sourceClass) {
        return sourceClass.getName().replace(DOT_CHAR, separatorChar).concat(JAVA_EXTENSION);
    }
}
