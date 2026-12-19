# `microsphere-java-dependencies`（BOM）— 用户指南

| | |
|---|---|
| **构件** | `io.github.microsphere-projects:microsphere-java-dependencies`（`release` 分支为 `0.3.20-SNAPSHOT`，发布版为 `0.3.20`） |
| **打包方式** | `pom` —— 物料清单（BOM）：管理全部七个代码模块的版本 |
| **父 POM** | `microsphere-java-parent` → 根聚合器 → 外部 `microsphere-build:0.3.16` |
| **作用** | 导入一次，从此不再为任何 `microsphere-java` 构件手写版本 |
| **分析来源** | `release` 分支，`microsphere-java-dependencies/pom.xml`（70 行） |

> [!TIP]
> 这是使用 `microsphere-java` 的推荐方式。在 `<dependencyManagement>` 中导入 BOM，然后声明任何模块依赖时
> **不写** `<version>`。七个模块共享一个版本（`${revision}`），BOM 让它们保持同步。

---

## 1. 这个模块是什么（以及不是什么）

BOM 不包含任何类和代码 —— `packaging=pom`，只含一个 `<dependencyManagement>` 块。它的全部价值就是导出的版本
锁定集合。它**不会**：

* 向类路径添加任何 jar（仅 import 作用域），
* 替你声明传递依赖 —— 你仍需添加实际使用的模块,
* 直接管理第三方版本（那是其父 POM 导入的两个 BOM 的职责，见
  [microsphere-java-parent](./module-microsphere-java-parent.md)）。

它所做的：把七个模块构件 ID 各自绑定到 `${revision}`（`:24-64`），一次导入即可让所有模块保持同一版本。

---

## 2. 坐标与导入方式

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

之后声明模块时无需写版本：

```xml
<dependencies>
    <dependency>
        <groupId>io.github.microsphere-projects</groupId>
        <artifactId>microsphere-java-core</artifactId>
        <!-- 无 <version> —— 由 BOM 提供 -->
    </dependency>
    <dependency>
        <groupId>io.github.microsphere-projects</groupId>
        <artifactId>microsphere-annotation-processor</artifactId>
        <scope>provided</scope>   <!-- 仅编译期 -->
    </dependency>
</dependencies>
```

`${revision}` 在 `release` 上为 `0.3.20-SNAPSHOT`（根 `pom.xml:54`），groupId 固定在根 `pom.xml:12`。

---

## 3. 版本信息

| 项目 | 值 | 依据 |
|------|----|------|
| 构件版本 | `0.3.20-SNAPSHOT`（`release`），发布为 `0.3.20` | 根 `pom.xml:54` |
| 最新发布版本 | `0.3.20`，打标签于 **2026-10-16** | 仓库标签 `0.3.20` |
| 上一发布版本 | `0.3.19`，打标签于 **2026-08-30** | 仓库标签 `0.3.19` |
| 变更日志来源 | 仓库根目录的 `release-notes.md` | 未发布 `CHANGELOG.md` |
| 打包方式 | `pom` | `microsphere-java-dependencies/pom.xml:16` |
| 管理的模块数 | 7 | `:24-64` |

`release-notes.md` 的 `v0.3.16`–`v0.3.20` 段是生成失败后留下的文本（"*Release notes generation failed*"）；
因此本文档中的版本事实均引自标签与提交主题，并对照 `release` 源码核实。

---

## 4. API 参考 —— 受管理的构件

BOM 的公共接口就是 `:24-64` 的 `<dependencyManagement>` 条目。七个构件均为 `io.github.microsphere-projects`
组，版本 `${revision}`：

| Artifact ID | 声明时的作用域 | 详见 |
|-------------|----------------|------|
| `microsphere-java-annotations` | `compile`（若依赖处理器则为 `provided`） | [用户指南](./module-microsphere-java-annotations.md) |
| `microsphere-java-core` | `compile` | [用户指南](./microsphere-java-core/README.md) |
| `microsphere-jdk-tools` | `compile` | [用户指南](./module-microsphere-jdk-tools.md) |
| `microsphere-java-test` | `test` | [用户指南](./module-microsphere-java-test.md) |
| `microsphere-annotation-test` | `test` | [用户指南](./module-microsphere-annotation-test.md) |
| `microsphere-lang-model` | `compile`（处理器作者） | [用户指南](./module-microsphere-lang-model.md) |
| `microsphere-annotation-processor` | `provided`（仅编译期） | [用户指南](./module-microsphere-annotation-processor.md) |

> [!NOTE]
> `microsphere-java-parent` 与 `microsphere-java-dependencies` 本身**不在** BOM 中 —— 两者都是 `pom` 打包的构建
> 构件，不是需要声明为依赖的 jar。

---

## 5. 可运行示例

**检查 BOM 是否真正控制了版本：**

```bash
mvn dependency:tree -Dincludes=io.github.microsphere-projects
# 所有 microsphere-java 构件都应显示同一版本（0.3.20）
```

**复现 reactor 自身的导入链**（来自 `microsphere-java-dependencies/pom.xml:5-10` —— 其父 POM 为
`microsphere-java-parent`，后者导入 `microsphere-all-bom` 与 `spring-framework-bom`）：

```mermaid
flowchart LR
    BOM["microsphere-java-dependencies<br/>(本 BOM)"] --> MAN["管理 7 个模块版本<br/>通过 ${revision}"]
    BOM --> PARENT["父 POM: microsphere-java-parent<br/>导入 microsphere-all-bom + spring-framework-bom"]
```

**当仓库镜像中没有该 BOM 时的回退方案：**

```xml
<!-- 为每个构件显式声明完全相同的版本 -->
<dependency>
    <groupId>io.github.microsphere-projects</groupId>
    <artifactId>microsphere-java-core</artifactId>
    <version>0.3.20</version>
</dependency>
```

---

## 6. 兼容性

| Java 版本 | 支持 | 说明 |
|-----------|------|------|
| 8 | 是 | BOM 是 `pom` 构件，无字节码；受管理模块以 Java 8 为目标 |
| 11 | 是 | 相同 |
| 17 | 是 | 相同 |
| 21 | 是 | 相同 |
| 25 | 是 | 相同；CI 矩阵上限（`.github/workflows/maven-build.yml:25`） |

Maven 版本：BOM 的 `import` 作用域要求 Maven 2.0.9+；reactor 使用的 CI 友好 `${revision}` 要求 Maven 3.5+。
发布的 BOM 带具体版本（`0.3.20`），因此消费者只需支持 `import` 作用域即可。

---

## 7. 常见陷阱

1. **在 `<dependencyManagement>` 之外使用 `<scope>import</scope>`。** import 作用域仅对
   `<dependencyManagement>` 内的 BOM 条目有效。放在 `<dependencies>` 中会报错。
2. **忘记 `<type>pom</type>`。** 缺少它时 Maven 会寻找 jar，导入失败。
3. **以为 BOM 会添加依赖。** 它只管理版本。你仍需声明实际使用的模块。
4. **混用 BOM 版本与显式版本。** 一旦在模块上写 `<version>`，它会覆盖 BOM，可能破坏 reactor 的同步版本。
   要么导入 BOM 并省略版本，要么全部使用显式版本 —— 不要混用。
5. **以为第三方版本来自这个 BOM。** 它只管理七个仓库内模块；Spring 与 Microsphere BOM 版本由上一层的
   [microsphere-java-parent](./module-microsphere-java-parent.md) 导入。

---

## 8. 另见

* [microsphere-java-parent — 用户指南](./module-microsphere-java-parent.md) —— 父 POM 与两个导入的 BOM
* [入门 / 用户指南索引](./README.md) —— 坐标、JDK 矩阵、BOM 导入片段
* [模块依赖图](../../README.md#4-module-dependency-graph) —— 各受管理模块所处位置
* [microsphere-java-dependencies — 开发者指南](../developer-guide/module-microsphere-java-dependencies.md) —— POM 分析与依赖图
* [英文用户指南](./module-microsphere-java-dependencies.md)
