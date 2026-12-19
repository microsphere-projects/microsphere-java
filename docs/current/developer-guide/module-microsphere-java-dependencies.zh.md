# `microsphere-java-dependencies`（BOM）— 开发者指南

源码来自 **`release` 分支**：`microsphere-java-dependencies/pom.xml`（70 行）、`microsphere-java-parent/pom.xml`
与根 `pom.xml`。所有 `file:line` 引用均指向该分支。

---

## 1. 架构设计

`microsphere-java-dependencies` 是**仓库内物料清单**：一个 `pom` 打包模块，唯一内容是一个列出全部七个代码模块
（版本均为 `${revision}`）的 `<dependencyManagement>` 块。它没有 `src/` 目录，也没有运行时行为。其职责：

1. 为每个模块发布一个版本锁定，让消费者只需导入一个 BOM，而不必写七个版本。
2. 让 reactor 各模块保持版本同步（全部使用 `${revision}`）。
3. 从 `microsphere-java-parent` 继承外部 BOM 管理（Spring、Microsphere）—— BOM 自身只管理七个本地模块，不重复
   声明第三方版本。

```mermaid
flowchart TD
    BUILD["microsphere-build:0.3.16"]
    ROOT["microsphere-java（根）"]
    PARENT["microsphere-java-parent<br/>导入 microsphere-all-bom + spring-framework-bom"]
    BOM["microsphere-java-dependencies<br/>(本 BOM)"]
    MODS["7 个受管理模块：<br/>annotations, core, jdk-tools,<br/>lang-model, annotation-processor,<br/>java-test, annotation-test"]

    BUILD --> ROOT --> PARENT --> BOM
    BOM -->|"通过 ${revision} 管理版本"| MODS
```

依赖方向：本模块的父 POM 是 `microsphere-java-parent`（`:5-10`），不依赖其他任何构件。消费者通过
`<scope>import</scope>` 依赖该 BOM —— 这是构建期关系，不是运行时关系。

---

## 2. 源码分析

### 2.1 父声明（`:5-10`）

```xml
<parent>
    <groupId>io.github.microsphere-projects</groupId>
    <artifactId>microsphere-java-parent</artifactId>
    <version>${revision}</version>
    <relativePath>../microsphere-java-parent/pom.xml</relativePath>
</parent>
```

BOM 继承自 `microsphere-java-parent`，通过 `relativePath` 解析。这是关键一行：意味着 BOM 传递地携带父 POM 导入的
BOM（Microsphere、Spring）与按 JDK 区分的 profile。不过消费者导入这个 BOM 时，只获得**模块版本管理**（import
作用域只拼接本 POM 自身的 `<dependencyManagement>`）；而 reactor 的代码模块在此父 POM 下构建，能看到完整的约定链。

### 2.2 坐标（`:13-19`）

`groupId` 为 `io.github.microsphere-projects`，`artifactId` 为 `microsphere-java-dependencies`，`packaging` 为
`pom`（`:16`），`<name>` 为 `Microsphere :: Java :: Dependencies`。

### 2.3 受管理条目（`:21-68`）

七个 `<dependency>` 条目，全部使用 `version=${revision}`，无 scope/type 覆盖：

| 行 | Artifact ID | 受管理版本 |
|----|-------------|------------|
| `:24-28` | `microsphere-java-annotations` | `${revision}` |
| `:30-34` | `microsphere-java-core` | `${revision}` |
| `:36-40` | `microsphere-jdk-tools` | `${revision}` |
| `:42-46` | `microsphere-java-test` | `${revision}` |
| `:48-52` | `microsphere-annotation-test` | `${revision}` |
| `:54-58` | `microsphere-lang-model` | `${revision}` |
| `:60-64` | `microsphere-annotation-processor` | `${revision}` |

这种一致性正是设计意图：在扁平化/发布时，单一的 `${revision}` 值（根 `pom.xml:54`，`release` 上为
`0.3.20-SNAPSHOT`）被展开为每个模块版本。不存在按模块区分的版本属性。

---

## 3. 设计模式

| 模式 | 位置 | 原因 |
|------|------|------|
| **物料清单（BOM）** | 整个文件，`<dependencyManagement>` | 为多模块库提供单一的版本管理接口 |
| **CI 友好版本 / 扁平化** | `${revision}` 位于 `:27,33,39,45,51,57,63` | 所有模块共用一个版本属性；Maven Flatten Plugin 在发布时写入具体版本 |
| **父 POM 继承** | `:5-10` | 继承外部 BOM 导入与约定，而非重复声明 |

本模块没有 Java 代码，因此没有运行时模式适用。

---

## 4. 工作流

### 4.1 消费者构建时 import 的解析过程

```mermaid
sequenceDiagram
    participant C as 消费者 pom.xml
    participant R as Maven
    participant BOM as microsphere-java-dependencies（已发布）
    participant M as 代码模块（如 core）

    C->>R: 在 <dependencyManagement> 中导入 BOM（scope=import, type=pom）
    R->>BOM: 解析 BOM pom（版本 0.3.20）
    BOM-->>R: 7 个受管理条目，版本 = 0.3.20（扁平化后为具体值）
    C->>R: 声明 core 依赖且不写 <version>
    R->>R: 从 BOM 查得受管理版本 0.3.20
    R->>M: 解析 microsphere-java-core:0.3.20
```

### 4.2 错误处理

没有运行时错误接口。构建期失败模式：(a) 用错误的 scope/type 导入 BOM → Maven 解析错误；
(b) 未导入 BOM 却声明无版本的模块 → `'dependencies.dependency.version' is missing` 错误。两者都是 Maven 期
fail-fast，不可降级。

---

## 5. 模块依赖

```mermaid
flowchart LR
    subgraph Reactor["Reactor"]
        PARENT["microsphere-java-parent"]
        BOM["microsphere-java-dependencies（本模块）"]
    end
    subgraph Managed["受管理（仅版本锁定）"]
        A["annotations"]
        C["core"]
        J["jdk-tools"]
        L["lang-model"]
        AP["annotation-processor"]
        JT["java-test"]
        AT["annotation-test"]
    end

    PARENT --> BOM
    BOM -.管理.-> A
    BOM -.管理.-> C
    BOM -.管理.-> J
    BOM -.管理.-> L
    BOM -.管理.-> AP
    BOM -.管理.-> JT
    BOM -.管理.-> AT
```

编译期依赖：无（没有 Java 代码）。构建期：继承自 `microsphere-java-parent`。受管理模块边（虚线）是版本锁定，
**不是**依赖 —— BOM 不会拉入任何模块。

---

## 6. 审查要点

* **新增模块。** 新代码模块必须同时加入 reactor 的 `<modules>`（根 `pom.xml`）**和**此处的
  `<dependencyManagement>`；否则消费者会得到未管理的版本。请在同一个提交中完成。
* **此处不放第三方版本。** 不要把 Spring/Microsphere 条目加到这个 BOM —— 它们属于父 POM 的 import。本 BOM
  有意只管理七个本地模块。
* **发布的 POM 已扁平化。** `${revision}` 占位符在发布时由扁平化步骤解析为具体版本，因此消费者看到的是带字面量
  `0.3.20` 版本的普通 BOM。

---

## 7. 另见

* [microsphere-java-dependencies — 用户指南](../user-guide/module-microsphere-java-dependencies.md)
* [microsphere-java-parent — 开发者指南](./module-microsphere-java-parent.md)
* [开发者指南索引](./README.md) —— SPI 注册表与跨模块流程
* [英文开发者指南](./module-microsphere-java-dependencies.md)
