# `microsphere-java-parent` — User Guide

| | |
|---|---|
| **Artifact** | `io.github.microsphere-projects:microsphere-java-parent` (`0.3.20-SNAPSHOT` on `release`, published as `0.3.20`) |
| **Packaging** | `pom` — it ships **no classes** and no jar to put on your runtime classpath |
| **Parent** | root aggregator `microsphere-java` → external `microsphere-build:0.3.16` |
| **Role** | Shared build conventions + a curated `dependencyManagement` section for the whole reactor |
| **Source analyzed** | `release` branch, `microsphere-java-parent/pom.xml` (65 lines) |

> [!IMPORTANT]
> This is a **build-time POM module**, not a library you call. You consume it either as a parent POM (to inherit
> build conventions) or indirectly through the [BOM](./module-microsphere-java-dependencies.md). There is no public
> Java API, no package, and no runtime class. If you only want the version-managed dependencies, prefer importing
> the BOM — see [Which artifact should I use?](#1-which-artifact-should-i-use).

---

## 1. Which artifact should I use?

| Goal | What to depend on | Why |
|------|-------------------|-----|
| Use the library's utilities at runtime | [`microsphere-java-core`](./microsphere-java-core/README.md) (plus the BOM) | The parent POM contributes nothing to your runtime classpath |
| Get all seven module versions without repeating them | [`microsphere-java-dependencies` BOM](./module-microsphere-java-dependencies.md) | The BOM is the smallest dependency-management surface |
| Inherit the exact build conventions this project uses | This POM as `<parent>` | Pulls in `microsphere-build`, the JDK-conditional Spring version, and the two imported BOMs |
| Customize the Spring or Microsphere BOM version for a fork | This POM as `<parent>`, override `microsphere-bom.version` / `spring-framework.version` | Those are ordinary Maven properties and can be overridden in your child POM |

---

## 2. Coordinates and inheritance

```xml
<!-- Option A: use as a parent -->
<parent>
    <groupId>io.github.microsphere-projects</groupId>
    <artifactId>microsphere-java-parent</artifactId>
    <version>0.3.20</version>
</parent>
```

The POM's own parent is the reactor aggregator (`../pom.xml`), which in turn inherits from the external
`io.github.microsphere-projects:microsphere-build:0.3.16` (root `pom.xml:8-9`). The inheritance chain is:

```mermaid
flowchart TD
    BUILD["microsphere-build:0.3.16<br/>(external)"] --> ROOT["microsphere-java<br/>(reactor aggregator, pom)"]
    ROOT --> PARENT["microsphere-java-parent<br/>(this module, pom)"]
    PARENT --> BOM["microsphere-java-dependencies<br/>(BOM, pom)"]
    PARENT --> MODULES["7 code modules<br/>annotations, core, jdk-tools,<br/>lang-model, annotation-processor,<br/>java-test, annotation-test"]
```

`${revision}` is `0.3.20-SNAPSHOT` on `release` (root `pom.xml:54`); the group id is fixed at root `pom.xml:12`.
All eight artifacts in the reactor share this one version through the CI-friendly `${revision}` flatten pattern.

---

## 3. Version information

| Item | Value | Evidence |
|------|-------|----------|
| Artifact version | `0.3.20-SNAPSHOT` (`release`), published as `0.3.20` | root `pom.xml:54` |
| Newest published release | `0.3.20`, tagged **2026-10-16** | repository tag `0.3.20` |
| Previous release | `0.3.19`, tagged **2026-08-30** | repository tag `0.3.19` |
| Changelog source | `release-notes.md` at the repository root | no `CHANGELOG.md` is published |
| Packaging | `pom` | `microsphere-java-parent/pom.xml:16` |
| Effective bytecode level | Java 8 — inherited from `microsphere-build:0.3.16`; **not** declared in this reactor | no `maven.compiler.*` property exists in the module tree |

The `v0.3.16`–`v0.3.20` blocks of `release-notes.md` are generated text that failed to populate
("*Release notes generation failed*") and carry raw commit lists; release facts in these docs are therefore quoted
from tags and commit subjects and checked against the `release` sources.

---

## 4. Managed configuration (the "API" of a POM)

A POM module has no Java methods; its public surface is the properties and `dependencyManagement` entries it
exposes. All signatures below are read verbatim from `microsphere-java-parent/pom.xml`.

### 4.1 Properties

| Property | Default (`release`) | Purpose | Overridable |
|----------|---------------------|---------|-------------|
| `microsphere-bom.version` | `0.3.18` | Version of `microsphere-all-bom` imported below (`:22`) | Yes — set in your child POM |
| `spring-framework.version` | `7.1.0` | Version of `spring-framework-bom` imported below (`:23`) | Yes — the `java8-16` profile overrides it |

### 4.2 Imported BOMs (`dependencyManagement`, `:26-50`)

| Group ID | Artifact ID | Version source | Type / scope |
|----------|-------------|----------------|--------------|
| `io.github.microsphere-projects` | `microsphere-all-bom` | `${microsphere-bom.version}` = `0.3.18` | `pom` / `import` |
| `org.springframework` | `spring-framework-bom` | `${spring-framework.version}` = `7.1.0` | `pom` / `import` |

Both are `scope=import`, so they contribute version management **only** — no jar is added to any dependency tree.

### 4.3 JDK-conditional profile (`:52-64`)

| Profile | Activation | Effect |
|---------|------------|--------|
| `java8-16` | `<jdk>[1.8,17)</jdk>` | Overrides `spring-framework.version` to `5.3.39` — the last Spring line compatible with Java 8–16 |

This is the one place in the reactor where behaviour differs by JDK at build time. On JDK 17+ the default
`7.1.0` applies; on JDK 8–16 the profile is active and Spring `5.3.39` is used instead.

---

## 5. Runnable examples

Maven is the "runtime" for a POM module. These snippets are the practical, copyable forms of the configuration above.

**Override the managed BOM versions in a child POM:**

```xml
<parent>
    <groupId>io.github.microsphere-projects</groupId>
    <artifactId>microsphere-java-parent</artifactId>
    <version>0.3.20</version>
</parent>
<properties>
    <spring-framework.version>6.1.14</spring-framework.version>
    <microsphere-bom.version>0.3.18</microsphere-bom.version>
</properties>
```

**Verify which Spring version is effective on your JDK:**

```bash
mvn help:active-profiles        # shows whether java8-16 is active
mvn help:evaluate -Dexpression=spring-framework.version -q -DforceStdout
# -> 5.3.39 on JDK 8-16, 7.1.0 on JDK 17+
```

> [!NOTE]
> No Java test file exists for this module — `microsphere-java-parent` has no `src/` directory. Its "tests" are
> the reactor builds themselves (`.github/workflows/maven-build.yml`) and the property-resolution commands above.

---

## 6. Compatibility

| Java Version | Supported | Notes |
|--------------|-----------|-------|
| 8 | Yes | `java8-16` profile active → Spring `5.3.39`; bytecode target 8 |
| 11 | Yes | Same as JDK 8 for build conventions; the publishing job runs on JDK 11 |
| 17 | Yes | Default Spring `7.1.0`; `java8-16` profile not active |
| 21 | Yes | Same as JDK 17 |
| 25 | Yes | Same as JDK 17; CI matrix head (`.github/workflows/maven-build.yml:25`) |

Maven version: the reactor uses `${revision}` (CI-friendly versions), which requires Maven 3.5+; the wrapper in the
repository pins the project's Maven version (`.mvn/wrapper/maven-wrapper.properties`).

---

## 7. Common pitfalls

1. **Putting this artifact on your compile classpath does nothing.** With `packaging=pom` and no classes, declaring
   `microsphere-java-parent` as a normal `<dependency>` adds no code. Use it as `<parent>` or import the BOM.
2. **Expecting a single Spring version on all JDKs.** The `java8-16` profile silently switches to `5.3.39` on
   JDK 8–16. If you pin `7.1.0` in a child property on JDK 8, the profile still overrides it — profile properties
   win over the child's `<properties>` when the profile is active; set the property *inside* the profile or disable
   it to force a version.
3. **Overriding a BOM version in the wrong place.** To change `microsphere-all-bom`, override
   `microsphere-bom.version`, not the artifact's version inline — the import at `:31-37` reads the property.
4. **Assuming the bytecode level is here.** It is not. The `maven.compiler` settings live in the external
   `microsphere-build:0.3.16` parent; do not quote a `-source`/`-target` number from this POM.

---

## 8. See also

* [microsphere-java-dependencies — User Guide](./module-microsphere-java-dependencies.md) — the in-repo BOM that manages the seven module versions
* [Getting started / User Guide index](./README.md) — coordinates, JDK matrix, and BOM import snippet
* [microsphere-java-parent — Developer Guide](../developer-guide/module-microsphere-java-parent.md) — POM structure analysis and inheritance diagrams
* [中文用户指南](./module-microsphere-java-parent.zh.md)
