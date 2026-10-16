# Changelog

## 1.1.0

- 新增多加载器 / 多版本支持：**Forge 1.20.1、Fabric 1.20.1、Forge 1.21.1、Fabric 1.21.1**，并保留 **NeoForge 1.21.1**，全部在同一仓库、同一条 `main` 分支上维护。
- 仓库改为按加载器/版本分目录：`fabric/`、`forge/`、`neoforge/1.21.1/`，共享资源集中在 `common/resources/`；产物命名改为 `nobats-<mc>-<loader>-<版本>.jar`。
- **Fabric 版使用一个极小的 Mixin**（注入 `PersistentEntitySectionManager#addEntity`，即 NeoForge 派发实体加入事件的同一钩子），因此行为与 Forge/NeoForge 完全一致：蝙蝠永不进入世界，`remove_existing_bats` 语义不变；Fabric 版除 Fabric Loader 外无任何依赖（不需要 Fabric API）。
- **Forge / NeoForge 版仍是纯运行时事件实现**（取消 `EntityJoinLevelEvent`），不使用 Mixin。
- Fabric 版新增 `config/nobats.json` 配置文件，键名与 TOML 版一致；文件缺失或损坏时回退默认值。
- 兼容性策略与其他加载器保持一致：Forge 1.20.1 针对 `47.1.0` 编译、范围 `[47,)`；Forge 1.21.1 针对 `52.1.0` 编译（`reobf = false`，因为 1.20.5+ 运行在 Mojang 映射上）、范围 `[52,)`；NeoForge 1.21.1 维持针对 `21.1.1` 编译、范围 `[21.1.1,)`；Fabric 声明 `fabricloader >=0.15.0`。
- 工具链：Fabric 用 Loom 1.14.10 + Gradle 9.7.1（Loom 1.18+ 要求 Gradle 本身运行在 Java 25 上，本项目三个构建根统一用 Java 21），Forge 用 ForgeGradle 6 + Gradle 8.12.1，NeoForge 用 ModDevGradle 2.0.148 + Gradle 9.2.1；1.20.1 目标由 foojay 解析器自动下载 JDK 17 工具链。

## 1.0.0

- 初始版本，适配 Minecraft 1.21.1 / NeoForge 21.1.x。
- 通过取消 `EntityJoinLevelEvent` 阻止蝙蝠进入世界，覆盖自然生成、结构/世界生成、刷怪笼、刷怪蛋与 `/summon`。
- 新增 `remove_bats` 与 `remove_existing_bats` 两个配置项，后者可清理存档中已存在的蝙蝠。
- 兼容性：改为针对 21.1 线首个版本 `21.1.1` 编译，运行期依赖放宽为 `[21.1.1,)`，任意 1.21.1 的 NeoForge 版本（如 21.1.250、21.1.256）都能加载，不再要求不低于编译版本。
