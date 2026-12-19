# `microsphere-java-parent` — 开发者指南

源码来自 **`release` 分支**：`microsphere-java-parent/pom.xml`（65 行）、根 `pom.xml` 与
`microsphere-java-dependencies/pom.xml`。所有 `file:line` 引用均指向该分支。

---

## 1. 架构设计

`microsphere-java-parent` 是 reactor 的**构建约定层**。它是一个 `pom` 打包模块，没有 `src/` 目录，位于根聚合器
与七个代码模块之间。其职责：

1. 继承外部 `microsphere-build` 的构建约定（编译器级别、插件、发布）。
2. 导入第三方 BOM（`microsphere-all-bom`、`spring-framework-bom`）以管理传递依赖版本。
3. 通过 profile 固定按 JDK 区分的 Spring 版本。
4. 作为仓库内 BOM 的父 POM，并（传递地）作为所有代码模块的父 POM。

```mermaid
flowchart TD
    BUILD["microsphere-build:0.3.16<br/>(外部，插件/编译器约定)"]
    ROOT["microsphere-java<br/>(根聚合器, packaging=pom)"]
    PARENT["microsphere-java-parent<br/>(本模块)"]
    BOM["microsphere-java-dependencies<br/>(仓库内 BOM)"]
    CODE["7 个代码模块"]

    BUILD --> ROOT --> PARENT
    PARENT --> BOM
    PARENT -.父 POM.-> CODE
    BOM -.导入版本至.-> CODE

    PARENT -->|-- imports| ALLBOM["microsphere-all-bom:0.3.18"]
    PARENT -->|-- imports| SPRING["spring-framework-bom:7.1.0<br/>(JDK 8-16 为 5.3.39)"]
```

依赖方向严格向下：本模块依赖外部构建父 POM，从不依赖任何代码模块。reactor 中没有任何模块从它导入类
（本来也没有类）。

---

## 2. 源码分析

整个"源码"就是 POM。逐节分析：

### 2.1 父声明（`:5-10`）

```xml
<parent>
    <groupId>io.github.microsphere-projects</groupId>
    <artifactId>microsphere-java</artifactId>
    <version>${revision}</version>
    <relativePath>../pom.xml</relativePath>
</parent>
```

父 POM 是根聚合器，通过 `relativePath` 解析。`${revision}` 是根 `pom.xml:54` 定义的 CI 友好版本属性
（`release` 上为 `0.3.20-SNAPSHOT`）。根 POM 又继承 `microsphere-build:0.3.16`（根 `pom.xml:8-9`），有效的 Java 8
字节码级别与插件配置都在那里 —— **不在**本模块。

### 2.2 坐标（`:13-19`）

`groupId` 为 `io.github.microsphere-projects`，`artifactId` 为 `microsphere-java-parent`，`packaging` 为 `pom`
（`:16`）。`<name>` 为 `Microsphere :: Java :: Parent`。

### 2.3 属性（`:21-24`）

```xml
<microsphere-bom.version>0.3.18</microsphere-bom.version>
<spring-framework.version>7.1.0</spring-framework.version>
```

这两个属性是本模块唯一的可变旋钮。它们被 §2.4 的 import 消费，并可在任何子 POM 中覆盖。

### 2.4 导入的 BOM（`:26-50`）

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

两者都使用 `scope=import`，Maven 通过把被导入 BOM 的 `<dependencyManagement>` 拼接进本 POM 来解析 —— 不会向
任何依赖图添加构件。

### 2.5 按 JDK 区分的 profile（`:52-64`）

```xml
<profile>
    <id>java8-16</id>
    <activation><jdk>[1.8,17)</jdk></activation>
    <properties><spring-framework.version>5.3.39</spring-framework.version></properties>
</profile>
```

这是少见的构建期分支：在 JDK 8–16 上，profile 属性把默认 `7.1.0` 替换为 `5.3.39` —— 支持这些 JDK 的最后一版
Spring。JDK 17+ 使用默认值。

---

## 3. 设计模式

| 模式 | 位置 | 原因 |
|------|------|------|
| **父 POM / 模板** | `:5-10` 继承 `microsphere-java` → `microsphere-build` | 把编译器级别、插件与发布集中到一个外部构件，模块继承而非重复 |
| **物料清单（import 作用域）** | `:26-50` | 管理传递依赖（Spring、Microsphere）版本而不添加依赖 |
| **属性驱动配置** | `:21-24` | 为 BOM 版本提供单一覆盖点，供子 POM 使用 |
| **Profile / 条件配置** | `:52-64` | 在构建期选择与 JDK 兼容的 Spring 线 |

这里没有运行时模式（Strategy、SPI 等），因为没有运行时代码 —— 本模块的价值完全是声明式的。

---

## 4. 工作流

### 4.1 POM 继承 + BOM 导入解析

```mermaid
sequenceDiagram
    participant M as 子模块 pom.xml
    participant R as Maven reactor
    participant P as microsphere-java-parent
    participant B as microsphere-build（外部）
    participant I as 导入的 BOM

    M->>R: 以 <parent>=microsphere-java-parent 构建
    R->>P: 通过 relativePath 解析父 POM
    P->>B: 解析祖父 POM（microsphere-build）
    B-->>R: 编译器级别、插件、发布配置
    P->>I: 导入 microsphere-all-bom + spring-framework-bom
    I-->>R: 拼接受管理版本
    R->>R: 若 JDK 在 [1.8,17) 激活 java8-16 profile
    R->>R: 确定有效的 spring-framework.version
```

### 4.2 错误处理

没有运行时错误路径。最接近"错误"的接口是 Maven 解析失败：如果外部 `microsphere-build:0.3.16` 父 POM 或某个
导入的 BOM 无法解析，构建会在父解析阶段以 Maven 构件解析错误失败 —— 早于任何模块编译。这是刻意的 fail-fast：
构建约定必须存在，不能降级。

---

## 5. 模块依赖

```mermaid
flowchart LR
    subgraph External["外部"]
        BUILD["microsphere-build:0.3.16"]
        ALLBOM["microsphere-all-bom:0.3.18"]
        SPRING["spring-framework-bom:7.1.0 / 5.3.39"]
    end
    subgraph Reactor["Reactor"]
        ROOT["microsphere-java（根）"]
        PARENT["microsphere-java-parent"]
        BOM["microsphere-java-dependencies"]
    end

    BUILD --> ROOT
    ROOT --> PARENT
    PARENT --> BOM
    PARENT --> ALLBOM
    PARENT --> SPRING
```

编译期依赖：**无**（没有 Java 代码）。构建期关系：父继承（实线）与 BOM 导入（指向外部构件）。运行时依赖：无。

---

## 6. 审查要点

* **没有 `src/` 目录。** 这里的任何改动都是构建行为变更；没有单元测试能捕获它，只有 CI 矩阵。请在 JDK 8 与
  JDK 17 上用 `mvn help:effective-pom` 验证 profile 的分叉。
* **版本同步。** reactor 中所有构件使用 `${revision}`；单独修改本模块版本会破坏 `microsphere-java-dependencies`
  的父解析（`:8`）。
* **Profile 属性优先级。** 激活的 profile 的 `<properties>` 会覆盖子 POM 的 `<properties>`。要在 JDK 8 上强制
  使用 Spring `7.1.0`，必须停用 `java8-16` 或在 profile 内覆盖 —— 仅设置子 POM 属性无效。

---

## 7. 另见

* [microsphere-java-parent — 用户指南](../user-guide/module-microsphere-java-parent.md)
* [microsphere-java-dependencies — 开发者指南](./module-microsphere-java-dependencies.md)
* [开发者指南索引](./README.md)
* [英文开发者指南](./module-microsphere-java-parent.md)
