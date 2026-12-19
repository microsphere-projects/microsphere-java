# `microsphere-java-dependencies` (BOM) — User Guide

| | |
|---|---|
| **Artifact** | `io.github.microsphere-projects:microsphere-java-dependencies` (`0.3.20-SNAPSHOT` on `release`, published as `0.3.20`) |
| **Packaging** | `pom` — a **Bill of Materials (BOM)**: it manages versions of all seven code modules |
| **Parent** | `microsphere-java-parent` → root aggregator → external `microsphere-build:0.3.16` |
| **Role** | Import it once so you never write a version on any `microsphere-java` artifact again |
| **Source analyzed** | `release` branch, `microsphere-java-dependencies/pom.xml` (70 lines) |

> [!TIP]
> This is the recommended way to consume `microsphere-java`. Import the BOM in `<dependencyManagement>`, then
> declare any module dependency **without** a `<version>`. All seven modules share one version (`${revision}`),
> so the BOM keeps them in lockstep.

---

## 1. What this module is (and is not)

The BOM carries **no classes and no code** — `packaging=pom` with a single `<dependencyManagement>` block. Its
entire value is the set of version pins it exports. It does **not**:

* add any jar to your classpath (import scope only),
* declare transitive dependencies for you — you still add the modules you actually use,
* manage third-party versions directly (that is the job of the two BOMs imported by its parent, see
  [microsphere-java-parent](./module-microsphere-java-parent.md)).

What it does: bind each of the seven module artifact IDs to `${revision}` (`:24-64`), so one import keeps every
module on the same release.

---

## 2. Coordinates and how to import

```xml
<dependencyManagement>
    <dependencies>
        <dependency>
            <groupId>io.github.microsphere-projects</groupId>
            <artifactId>microsphere-java-dependencies</artifactId>
            <version>0.3.20</version>
            <type>pom</type>
            <scope>import</scope>
        </dependency>
    </dependencies>
</dependencyManagement>
```

After that, declare modules without versions:

```xml
<dependencies>
    <dependency>
        <groupId>io.github.microsphere-projects</groupId>
        <artifactId>microsphere-java-core</artifactId>
        <!-- no <version> — supplied by the BOM -->
    </dependency>
    <dependency>
        <groupId>io.github.microsphere-projects</groupId>
        <artifactId>microsphere-annotation-processor</artifactId>
        <scope>provided</scope>   <!-- compile-time only -->
    </dependency>
</dependencies>
```

`${revision}` is `0.3.20-SNAPSHOT` on `release` (root `pom.xml:54`); group id is fixed at root `pom.xml:12`.

---

## 3. Version information

| Item | Value | Evidence |
|------|-------|----------|
| Artifact version | `0.3.20-SNAPSHOT` (`release`), published as `0.3.20` | root `pom.xml:54` |
| Newest published release | `0.3.20`, tagged **2026-10-16** | repository tag `0.3.20` |
| Previous release | `0.3.19`, tagged **2026-08-30** | repository tag `0.3.19` |
| Changelog source | `release-notes.md` at the repository root | no `CHANGELOG.md` is published |
| Packaging | `pom` | `microsphere-java-dependencies/pom.xml:16` |
| Modules managed | 7 | `:24-64` |

The `v0.3.16`–`v0.3.20` blocks of `release-notes.md` are generated text that failed to populate
("*Release notes generation failed*"); release facts here are quoted from tags and commit subjects and checked
against the `release` sources.

---

## 4. API reference — the managed artifacts

The BOM's public surface is exactly the `<dependencyManagement>` entries at `:24-64`. All seven are
`io.github.microsphere-projects` group, version `${revision}`:

| Artifact ID | Scope when you declare it | Covered in |
|-------------|---------------------------|------------|
| `microsphere-java-annotations` | `compile` (or `provided` if you rely on the processor) | [User Guide](./module-microsphere-java-annotations.md) |
| `microsphere-java-core` | `compile` | [User Guide](./microsphere-java-core/README.md) |
| `microsphere-jdk-tools` | `compile` | [User Guide](./module-microsphere-jdk-tools.md) |
| `microsphere-java-test` | `test` | [User Guide](./module-microsphere-java-test.md) |
| `microsphere-annotation-test` | `test` | [User Guide](./module-microsphere-annotation-test.md) |
| `microsphere-lang-model` | `compile` (processor authors) | [User Guide](./module-microsphere-lang-model.md) |
| `microsphere-annotation-processor` | `provided` (compile-time only) | [User Guide](./module-microsphere-annotation-processor.md) |

> [!NOTE]
> `microsphere-java-parent` and `microsphere-java-dependencies` themselves are **not** listed in the BOM — both are
> `pom`-packaged build artifacts, not jars you declare as dependencies.

---

## 5. Runnable examples

**Check that the BOM is actually controlling a version:**

```bash
mvn dependency:tree -Dincludes=io.github.microsphere-projects
# every microsphere-java artifact should show the same version (0.3.20)
```

**Reproduce the reactor's own import chain** (from `microsphere-java-dependencies/pom.xml:5-10` — its parent is
`microsphere-java-parent`, which imports `microsphere-all-bom` and `spring-framework-bom`):

```mermaid
flowchart LR
    BOM["microsphere-java-dependencies<br/>(this BOM)"] --> MAN["manages 7 module versions<br/>via ${revision}"]
    BOM --> PARENT["parent: microsphere-java-parent<br/>imports microsphere-all-bom + spring-framework-bom"]
```

**Fallback when the BOM is not in your repository mirror:**

```xml
<!-- declare each artifact with an explicit, identical version -->
<dependency>
    <groupId>io.github.microsphere-projects</groupId>
    <artifactId>microsphere-java-core</artifactId>
    <version>0.3.20</version>
</dependency>
```

---

## 6. Compatibility

| Java Version | Supported | Notes |
|--------------|-----------|-------|
| 8 | Yes | BOM is a `pom` artifact; no bytecode. Managed modules target Java 8 |
| 11 | Yes | Same |
| 17 | Yes | Same |
| 21 | Yes | Same |
| 25 | Yes | Same; CI matrix head (`.github/workflows/maven-build.yml:25`) |

Maven version: BOM `import` scope requires Maven 2.0.9+; the CI-friendly `${revision}` used by the reactor requires
Maven 3.5+. The published BOM has a concrete version (`0.3.20`), so consumers need no special Maven feature beyond
`import` scope.

---

## 7. Common pitfalls

1. **Using `<scope>import</scope>` outside `<dependencyManagement>`.** Import scope is only valid on a BOM entry
   inside `<dependencyManagement>`. Putting it in `<dependencies>` is an error.
2. **Forgetting `<type>pom</type>`.** Without it Maven looks for a jar and the import fails.
3. **Expecting the BOM to add dependencies.** It only manages versions. You must still declare the modules you use.
4. **Mixing BOM versions with explicit versions.** If you write a `<version>` on a module, it overrides the BOM and
   can split the reactor's lockstep versions. Either import the BOM and omit versions, or use explicit versions
   everywhere — do not mix.
5. **Assuming third-party versions come from this BOM.** It manages only the seven in-repo modules; Spring and
   Microsphere BOM versions are imported one level up by [microsphere-java-parent](./module-microsphere-java-parent.md).

---

## 8. See also

* [microsphere-java-parent — User Guide](./module-microsphere-java-parent.md) — the parent POM and the two imported BOMs
* [Getting started / User Guide index](./README.md) — coordinates, JDK matrix, BOM import snippet
* [Module dependency graph](../../README.md#4-module-dependency-graph) — where each managed module sits
* [microsphere-java-dependencies — Developer Guide](../developer-guide/module-microsphere-java-dependencies.md) — POM analysis and dependency diagrams
* [中文用户指南](./module-microsphere-java-dependencies.zh.md)
