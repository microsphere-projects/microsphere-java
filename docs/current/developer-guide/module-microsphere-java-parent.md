# `microsphere-java-parent` — Developer Guide

Source read from the **`release` branch**: `microsphere-java-parent/pom.xml` (65 lines), root `pom.xml`, and
`microsphere-java-dependencies/pom.xml`. All `file:line` references are to that branch.

---

## 1. Architecture Design

`microsphere-java-parent` is the **build-convention layer** of the reactor. It is a `pom`-packaged module with no
`src/` tree, sitting between the root aggregator and the seven code modules. Its responsibilities:

1. Inherit the external `microsphere-build` conventions (compiler level, plugins, publishing).
2. Import third-party BOMs (`microsphere-all-bom`, `spring-framework-bom`) to manage transitive versions.
3. Pin a JDK-conditional Spring version through a profile.
4. Serve as the parent of the in-repo BOM and (transitively) of every code module.

```mermaid
flowchart TD
    BUILD["microsphere-build:0.3.16<br/>(external, plugin/compiler conventions)"]
    ROOT["microsphere-java<br/>(root aggregator, packaging=pom)"]
    PARENT["microsphere-java-parent<br/>(this module)"]
    BOM["microsphere-java-dependencies<br/>(in-repo BOM)"]
    CODE["7 code modules"]

    BUILD --> ROOT --> PARENT
    PARENT --> BOM
    PARENT -.parent POM.-> CODE
    BOM -.imports versions to.-> CODE

    PARENT -->|-- imports| ALLBOM["microsphere-all-bom:0.3.18"]
    PARENT -->|-- imports| SPRING["spring-framework-bom:7.1.0<br/>(5.3.39 on JDK 8-16)"]
```

Dependency direction is strictly downward: this module depends on the external build parent, never on any code
module. Nothing in the reactor imports a class from it (there are none).

---

## 2. Source Code Analysis

The entire "source" is the POM. Section by section:

### 2.1 Parent declaration (`:5-10`)

```xml
<parent>
    <groupId>io.github.microsphere-projects</groupId>
    <artifactId>microsphere-java</artifactId>
    <version>${revision}</version>
    <relativePath>../pom.xml</relativePath>
</parent>
```

The parent is the root aggregator, resolved via `relativePath`. `${revision}` is the CI-friendly version property
defined at root `pom.xml:54` (`0.3.20-SNAPSHOT` on `release`). The root in turn inherits `microsphere-build:0.3.16`
(root `pom.xml:8-9`), which is where the effective Java 8 bytecode level and plugin configuration live — **not** in
this module.

### 2.2 Coordinates (`:13-19`)

`groupId` is `io.github.microsphere-projects`, `artifactId` `microsphere-java-parent`, `packaging` `pom`
(`:16`). The `<name>` is `Microsphere :: Java :: Parent`.

### 2.3 Properties (`:21-24`)

```xml
<microsphere-bom.version>0.3.18</microsphere-bom.version>
<spring-framework.version>7.1.0</spring-framework.version>
```

These two properties are the only mutable knobs of the module. They are consumed by the imports in §2.4 and are
overridable in any child POM.

### 2.4 Imported BOMs (`:26-50`)

```xml
<dependency>
    <groupId>io.github.microsphere-projects</groupId>
    <artifactId>microsphere-all-bom</artifactId>
    <version>${microsphere-bom.version}</version>
    <type>pom</type>
    <scope>import</scope>
</dependency>
<dependency>
    <groupId>org.springframework</groupId>
    <artifactId>spring-framework-bom</artifactId>
    <version>${spring-framework.version}</version>
    <type>pom</type>
    <scope>import</scope>
</dependency>
```

Both use `scope=import`, which Maven resolves by splicing the imported BOM's `<dependencyManagement>` into this
POM's — no artifact is added to any dependency graph.

### 2.5 JDK-conditional profile (`:52-64`)

```xml
<profile>
    <id>java8-16</id>
    <activation><jdk>[1.8,17)</jdk></activation>
    <properties><spring-framework.version>5.3.39</spring-framework.version></properties>
</profile>
```

The rare build-time branch: on JDK 8–16 the profile property replaces the default `7.1.0` with `5.3.39`, the last
Spring release supporting those JDKs. On JDK 17+ the default stands.

---

## 3. Design Patterns

| Pattern | Where | Why |
|---------|-------|-----|
| **Parent POM / Template** | `:5-10` inherits `microsphere-java` → `microsphere-build` | Centralize compiler level, plugins, and publishing in one external artifact; modules inherit instead of repeat |
| **Bill of Materials (import scope)** | `:26-50` | Manage transitive (Spring, Microsphere) versions without adding dependencies |
| **Property-driven configuration** | `:21-24` | Single point of override for BOM versions, used by child POMs |
| **Profile / conditional configuration** | `:52-64` | Select the JDK-compatible Spring line at build time |

There is no runtime pattern (Strategy, SPI, etc.) because there is no runtime code — the value of this module is
entirely declarative.

---

## 4. Workflow

### 4.1 POM inheritance + BOM import resolution

```mermaid
sequenceDiagram
    participant M as Child module pom.xml
    participant R as Maven reactor
    participant P as microsphere-java-parent
    participant B as microsphere-build (external)
    participant I as Imported BOMs

    M->>R: build with <parent>=microsphere-java-parent
    R->>P: resolve parent via relativePath
    P->>B: resolve grandparent (microsphere-build)
    B-->>R: compiler level, plugins, publishing config
    P->>I: import microsphere-all-bom + spring-framework-bom
    I-->>R: managed versions spliced in
    R->>R: activate java8-16 profile if JDK in [1.8,17)
    R->>R: effective spring-framework.version decided
```

### 4.2 Error handling

There is no runtime error path. The closest "error" surface is Maven resolution failure: if the external
`microsphere-build:0.3.16` parent or an imported BOM cannot be resolved, the build fails at the parent-resolution
phase with a Maven artifact-resolution error — before any module compiles. This is a deliberate fail-fast: build
conventions must be present, not degraded.

---

## 5. Module Dependencies

```mermaid
flowchart LR
    subgraph External["External"]
        BUILD["microsphere-build:0.3.16"]
        ALLBOM["microsphere-all-bom:0.3.18"]
        SPRING["spring-framework-bom:7.1.0 / 5.3.39"]
    end
    subgraph Reactor["Reactor"]
        ROOT["microsphere-java (root)"]
        PARENT["microsphere-java-parent"]
        BOM["microsphere-java-dependencies"]
    end

    BUILD --> ROOT
    ROOT --> PARENT
    PARENT --> BOM
    PARENT --> ALLBOM
    PARENT --> SPRING
```

Compile-time dependencies: **none** (no Java code). Build-time relations: parent inheritance (solid) and BOM
imports (to external artifacts). Runtime dependencies: none.

---

## 6. Review notes

* **No `src/` tree.** Any change here is a build-behaviour change; there are no unit tests to catch it, only the CI
  matrix. Verify with `mvn help:effective-pom` on JDK 8 and JDK 17 to confirm the profile split.
* **Version lockstep.** All reactor artifacts use `${revision}`; changing this module's version in isolation breaks
  the parent resolution of `microsphere-java-dependencies` (`:8`).
* **Profile property precedence.** An active profile's `<properties>` overrides a child POM's `<properties>`. To
  force Spring `7.1.0` on JDK 8, you must deactivate `java8-16` or override inside the profile — not just set a
  child property.

---

## 7. See also

* [microsphere-java-parent — User Guide](../user-guide/module-microsphere-java-parent.md)
* [microsphere-java-dependencies — Developer Guide](./module-microsphere-java-dependencies.md)
* [Developer Guide index](./README.md)
* [中文开发者指南](./module-microsphere-java-parent.zh.md)
