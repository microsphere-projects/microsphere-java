# `microsphere-java-parent` — 用户指南

| | |
|---|---|
| **构件** | `io.github.microsphere-projects:microsphere-java-parent`（`release` 分支为 `0.3.20-SNAPSHOT`，发布版为 `0.3.20`） |
| **打包方式** | `pom` —— 不包含任何类，也没有可供运行时使用的 jar |
| **父 POM** | 根聚合器 `microsphere-java` → 外部 `microsphere-build:0.3.16` |
| **作用** | 统一的构建约定 + 整个 reactor 共享的 `dependencyManagement` 段 |
| **分析来源** | `release` 分支，`microsphere-java-parent/pom.xml`（65 行） |

> [!IMPORTANT]
> 这是一个**构建期 POM 模块**，不是可供调用的库。你要么把它作为父 POM 继承构建约定，要么通过
> [BOM](./module-microsphere-java-dependencies.md) 间接使用它。这里没有公共 Java API、没有包、也没有运行时类。
> 如果你只是想统一管理依赖版本，请优先导入 BOM —— 参见[该用哪个构件？](#1-该用哪个构件)。

---

## 1. 该用哪个构件？

| 目标 | 应依赖的构件 | 原因 |
|------|--------------|------|
| 在运行时使用库的工具类 | [`microsphere-java-core`](./microsphere-java-core/README.md)（配合 BOM） | 父 POM 对你的运行时类路径没有任何贡献 |
| 无需重复声明即可获得七个模块的版本 | [`microsphere-java-dependencies` BOM](./module-microsphere-java-dependencies.md) | BOM 是最小的依赖管理接口 |
| 继承本项目完全相同的构建约定 | 以本 POM 作为 `<parent>` | 会引入 `microsphere-build`、按 JDK 区分的 Spring 版本以及两个导入的 BOM |
| 为分支定制 Spring 或 Microsphere BOM 版本 | 以本 POM 作为 `<parent>`，覆盖 `microsphere-bom.version` / `spring-framework.version` | 这些都是普通的 Maven 属性，可在子 POM 中覆盖 |

---

## 2. 坐标与继承关系

```xml
<!-- 方式 A：作为父 POM 使用 -->
<parent>
    <groupId>io.github.microsphere-projects</groupId>
    <artifactId>microsphere-java-parent</artifactId>
    <version>0.3.20</version>
</parent>
```

该 POM 自身的父 POM 是 reactor 聚合器（`../pom.xml`），后者又继承自外部的
`io.github.microsphere-projects:microsphere-build:0.3.16`（根 `pom.xml:8-9`）。继承链如下：

```mermaid
flowchart TD
    BUILD["microsphere-build:0.3.16<br/>(外部)"] --> ROOT["microsphere-java<br/>(reactor 聚合器, pom)"]
    ROOT --> PARENT["microsphere-java-parent<br/>(本模块, pom)"]
    PARENT --> BOM["microsphere-java-dependencies<br/>(BOM, pom)"]
    PARENT --> MODULES["7 个代码模块<br/>annotations, core, jdk-tools,<br/>lang-model, annotation-processor,<br/>java-test, annotation-test"]
```

`${revision}` 在 `release` 上为 `0.3.20-SNAPSHOT`（根 `pom.xml:54`），groupId 固定在根 `pom.xml:12`。
reactor 中的全部 8 个构件都通过 CI 友好的 `${revision}` 扁平化模式共享这一个版本。

---

## 3. 版本信息

| 项目 | 值 | 依据 |
|------|----|------|
| 构件版本 | `0.3.20-SNAPSHOT`（`release`），发布为 `0.3.20` | 根 `pom.xml:54` |
| 最新发布版本 | `0.3.20`，打标签于 **2026-10-16** | 仓库标签 `0.3.20` |
| 上一发布版本 | `0.3.19`，打标签于 **2026-08-30** | 仓库标签 `0.3.19` |
| 变更日志来源 | 仓库根目录的 `release-notes.md` | 未发布 `CHANGELOG.md` |
| 打包方式 | `pom` | `microsphere-java-parent/pom.xml:16` |
| 有效字节码级别 | Java 8 —— 继承自 `microsphere-build:0.3.16`，本 reactor 中**未**声明 | 模块树中不存在 `maven.compiler.*` 属性 |

`release-notes.md` 的 `v0.3.16`–`v0.3.20` 段是生成失败后留下的文本（"*Release notes generation failed*"），
只含原始提交列表；因此本文档中的版本事实均引自标签与提交主题，并对照 `release` 源码核实。

---

## 4. 受管理的配置（POM 的 "API"）

POM 模块没有 Java 方法；它的公共接口就是所暴露的属性与 `dependencyManagement` 条目。以下签名均逐字取自
`microsphere-java-parent/pom.xml`。

### 4.1 属性

| 属性 | 默认值（`release`） | 用途 | 可覆盖 |
|------|---------------------|------|--------|
| `microsphere-bom.version` | `0.3.18` | 下方导入的 `microsphere-all-bom` 版本（`:22`） | 是 —— 在子 POM 中设置 |
| `spring-framework.version` | `7.1.0` | 下方导入的 `spring-framework-bom` 版本（`:23`） | 是 —— `java8-16` profile 会覆盖它 |

### 4.2 导入的 BOM（`dependencyManagement`，`:26-50`）

| Group ID | Artifact ID | 版本来源 | 类型 / 作用域 |
|----------|-------------|----------|---------------|
| `io.github.microsphere-projects` | `microsphere-all-bom` | `${microsphere-bom.version}` = `0.3.18` | `pom` / `import` |
| `org.springframework` | `spring-framework-bom` | `${spring-framework.version}` = `7.1.0` | `pom` / `import` |

两者均为 `scope=import`，因此只贡献版本管理 —— 不会向任何依赖树添加 jar。

### 4.3 按 JDK 区分的 profile（`:52-64`）

| Profile | 激活条件 | 效果 |
|---------|----------|------|
| `java8-16` | `<jdk>[1.8,17)</jdk>` | 将 `spring-framework.version` 覆盖为 `5.3.39` —— 兼容 Java 8–16 的最后一条 Spring 线 |

这是 reactor 中唯一在构建期按 JDK 产生差异的地方。JDK 17+ 使用默认 `7.1.0`；JDK 8–16 激活该 profile，改用
`5.3.39`。

---

## 5. 可运行示例

Maven 就是 POM 模块的"运行时"。以下片段是上述配置可直接复制的实用形式。

**在子 POM 中覆盖受管理的 BOM 版本：**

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

**验证当前 JDK 下生效的 Spring 版本：**

```bash
mvn help:active-profiles        # 查看 java8-16 是否激活
mvn help:evaluate -Dexpression=spring-framework.version -q -DforceStdout
# -> JDK 8-16 为 5.3.39，JDK 17+ 为 7.1.0
```

> [!NOTE]
> 本模块没有 Java 测试文件 —— `microsphere-java-parent` 没有 `src/` 目录。它的"测试"就是 reactor 构建本身
> （`.github/workflows/maven-build.yml`）以及上面的属性解析命令。

---

## 6. 兼容性

| Java 版本 | 支持 | 说明 |
|-----------|------|------|
| 8 | 是 | `java8-16` profile 激活 → Spring `5.3.39`；字节码目标 8 |
| 11 | 是 | 构建约定与 JDK 8 相同；发布任务运行在 JDK 11 上 |
| 17 | 是 | 默认 Spring `7.1.0`；`java8-16` profile 未激活 |
| 21 | 是 | 与 JDK 17 相同 |
| 25 | 是 | 与 JDK 17 相同；CI 矩阵上限（`.github/workflows/maven-build.yml:25`） |

Maven 版本：reactor 使用 `${revision}`（CI 友好版本），要求 Maven 3.5+；仓库中的 wrapper 固定了项目使用的
Maven 版本（`.mvn/wrapper/maven-wrapper.properties`）。

---

## 7. 常见陷阱

1. **把此构件放进编译类路径不会有任何效果。** 由于 `packaging=pom` 且不含类，把 `microsphere-java-parent` 当作
   普通 `<dependency>` 声明不会加入任何代码。请作为 `<parent>` 使用，或导入 BOM。
2. **不要以为所有 JDK 上都是同一个 Spring 版本。** 在 JDK 8–16 上 `java8-16` profile 会悄悄切换到 `5.3.39`。
   如果你在 JDK 8 的子 POM 属性中固定 `7.1.0`，profile 激活时仍会覆盖它 —— 激活的 profile 属性优先于子 POM
   的 `<properties>`；要强制指定版本，请在该 profile 内设置属性或停用该 profile。
3. **在错误的地方覆盖 BOM 版本。** 要修改 `microsphere-all-bom`，应覆盖 `microsphere-bom.version`，而不是内联
   修改构件版本 —— `:31-37` 的 import 读取的是该属性。
4. **以为字节码级别在这里定义。** 并非如此。`maven.compiler` 设置位于外部父 POM `microsphere-build:0.3.16` 中；
   不要从这个 POM 中引用 `-source`/`-target` 数字。

---

## 8. 另见

* [microsphere-java-dependencies — 用户指南](./module-microsphere-java-dependencies.md) —— 管理七个模块版本的仓库内 BOM
* [入门 / 用户指南索引](./README.md) —— 坐标、JDK 矩阵与 BOM 导入片段
* [microsphere-java-parent — 开发者指南](../developer-guide/module-microsphere-java-parent.md) —— POM 结构分析与继承图
* [英文用户指南](./module-microsphere-java-parent.md)
