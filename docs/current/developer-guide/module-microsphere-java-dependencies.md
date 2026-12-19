# `microsphere-java-dependencies` (BOM) — Developer Guide

Source read from the **`release` branch**: `microsphere-java-dependencies/pom.xml` (70 lines),
`microsphere-java-parent/pom.xml`, and root `pom.xml`. All `file:line` references are to that branch.

---

## 1. Architecture Design

`microsphere-java-dependencies` is the **in-repo Bill of Materials**: a `pom`-packaged module whose only content is a
`<dependencyManagement>` block listing all seven code modules at `${revision}`. It has no `src/` tree and no runtime
behaviour. Its responsibilities:

1. Publish one version pin per module, so consumers import a single BOM instead of writing seven versions.
2. Keep the reactor's modules in lockstep (all use `${revision}`).
3. Inherit the external BOM management (Spring, Microsphere) from `microsphere-java-parent` — the BOM itself only
   manages the seven local modules, it does not re-declare third-party versions.

```mermaid
flowchart TD
    BUILD["microsphere-build:0.3.16"]
    ROOT["microsphere-java (root)"]
    PARENT["microsphere-java-parent<br/>imports microsphere-all-bom + spring-framework-bom"]
    BOM["microsphere-java-dependencies<br/>(this BOM)"]
    MODS["7 managed modules:<br/>annotations, core, jdk-tools,<br/>lang-model, annotation-processor,<br/>java-test, annotation-test"]

    BUILD --> ROOT --> PARENT --> BOM
    BOM -->|"manages versions via ${revision}"| MODS
```

Dependency direction: this module's parent is `microsphere-java-parent` (`:5-10`); it depends on nothing else.
Consumers depend on the BOM via `<scope>import</scope>` — a build-time relation, not a runtime one.

---

## 2. Source Code Analysis

### 2.1 Parent declaration (`:5-10`)

```xml
<parent>
    <groupId>io.github.microsphere-projects</groupId>
    <artifactId>microsphere-java-parent</artifactId>
    <version>${revision}</version>
    <relativePath>../microsphere-java-parent/pom.xml</relativePath>
</parent>
```

The BOM inherits from `microsphere-java-parent`, resolved via `relativePath`. This is the key line: it means the
BOM transitively carries the parent's imported BOMs (Microsphere, Spring) and the JDK-conditional profile. A consumer
importing this BOM gets **module version management only** (import scope splices only this POM's own
`<dependencyManagement>`), but the reactor's code modules, built under this parent, see the full convention chain.

### 2.2 Coordinates (`:13-19`)

`groupId` `io.github.microsphere-projects`, `artifactId` `microsphere-java-dependencies`, `packaging` `pom`
(`:16`), `<name>` `Microsphere :: Java :: Dependencies`.

### 2.3 Managed entries (`:21-68`)

Seven `<dependency>` entries, all with `version=${revision}` and no scope/type overrides:

| Line | Artifact ID | Managed version |
|------|-------------|-----------------|
| `:24-28` | `microsphere-java-annotations` | `${revision}` |
| `:30-34` | `microsphere-java-core` | `${revision}` |
| `:36-40` | `microsphere-jdk-tools` | `${revision}` |
| `:42-46` | `microsphere-java-test` | `${revision}` |
| `:48-52` | `microsphere-annotation-test` | `${revision}` |
| `:54-58` | `microsphere-lang-model` | `${revision}` |
| `:60-64` | `microsphere-annotation-processor` | `${revision}` |

The uniformity is the point: a single `${revision}` value (root `pom.xml:54`, `0.3.20-SNAPSHOT` on `release`) is
expanded into every module version at flatten/publish time. There is no per-module version property.

---

## 3. Design Patterns

| Pattern | Where | Why |
|---------|-------|-----|
| **Bill of Materials (BOM)** | whole file, `<dependencyManagement>` | Provide a single version-management surface for a multi-module library |
| **CI-friendly versions / flatten** | `${revision}` at `:27,33,39,45,51,57,63` | One version property for all modules; Maven Flatten Plugin writes concrete versions into published POMs |
| **Parent POM inheritance** | `:5-10` | Inherit external BOM imports and conventions instead of duplicating them |

No runtime patterns apply — there is no Java code in this module.

---

## 4. Workflow

### 4.1 How an import resolves at consumer build time

```mermaid
sequenceDiagram
    participant C as Consumer pom.xml
    participant R as Maven
    participant BOM as microsphere-java-dependencies (published)
    participant M as Code module (e.g. core)

    C->>R: import BOM in <dependencyManagement> (scope=import, type=pom)
    R->>BOM: resolve BOM pom (version 0.3.20)
    BOM-->>R: 7 managed entries, versions = 0.3.20 (concrete after flatten)
    C->>R: declare core dependency with no <version>
    R->>R: look up managed version 0.3.20 from BOM
    R->>M: resolve microsphere-java-core:0.3.20
```

### 4.2 Error handling

No runtime error surface. Build-time failure modes: (a) importing the BOM with wrong scope/type → Maven resolution
error; (b) declaring a module with no version *without* importing the BOM → `'dependencies.dependency.version' is
missing` error. Both are Maven-time fail-fast, not degradable.

---

## 5. Module Dependencies

```mermaid
flowchart LR
    subgraph Reactor["Reactor"]
        PARENT["microsphere-java-parent"]
        BOM["microsphere-java-dependencies (this)"]
    end
    subgraph Managed["Managed (version pins only)"]
        A["annotations"]
        C["core"]
        J["jdk-tools"]
        L["lang-model"]
        AP["annotation-processor"]
        JT["java-test"]
        AT["annotation-test"]
    end

    PARENT --> BOM
    BOM -.manages.-> A
    BOM -.manages.-> C
    BOM -.manages.-> J
    BOM -.manages.-> L
    BOM -.manages.-> AP
    BOM -.manages.-> JT
    BOM -.manages.-> AT
```

Compile-time dependencies: none (no Java code). Build-time: parent inheritance from `microsphere-java-parent`.
Managed-module edges (dashed) are version pins, **not** dependencies — the BOM does not pull in any module.

---

## 6. Review notes

* **Adding a module.** A new code module must be added to the reactor `<modules>` (root `pom.xml`) **and** here in
  `<dependencyManagement>`; otherwise consumers get an unmanaged version. Keep both in one commit.
* **No third-party versions here.** Do not add Spring/Microsphere entries to this BOM — they belong to the parent's
  imports. This BOM intentionally manages only the seven local modules.
* **Published POM is flattened.** The `${revision}` placeholder is resolved to a concrete version by the flatten
  step at publish time, so consumers see a normal BOM with literal `0.3.20` versions.

---

## 7. See also

* [microsphere-java-dependencies — User Guide](../user-guide/module-microsphere-java-dependencies.md)
* [microsphere-java-parent — Developer Guide](./module-microsphere-java-parent.md)
* [Developer Guide index](./README.md) — SPI registry and cross-module flows
* [中文开发者指南](./module-microsphere-java-dependencies.zh.md)
