# Changelog

## 1.2.0

- 新增 **NeoForge 1.20.1** 目标：`nobats-1.20.1-neoforge-1.2.0.jar`，与现有的 Forge 1.20.1、Fabric 1.20.1 等目标并存，仓库结构不变（`neoforge/1.20.1/` 为独立构建根目录）。
- NeoForge 1.20.1 与 Legacy Forge 1.20.1 的 API 相同（同一套 `net.minecraftforge.*` 包，加载器注册在 mod id `forge` 下、显示名为 "NeoForge"），因此使用 ModDevGradle 的 `legacyforge` 插件 2.0.148 + Gradle 8.14.9 + Java 17 构建；发布 jar 由该插件自动 reobf 到 SRG，**不使用 Mixin**，代码与 Forge 1.20.1 目标一致（纯运行时 `EntityJoinLevelEvent` 处理）。
- 编译目标为 `net.neoforged:forge:1.20.1-47.1.9`，元数据里把加载器依赖声明为 `forge [47.1.9,)`（`minecraft [1.20.1,1.21)`）。`47.1.9` 是最早自带“按 Forge 版本命名开发用 jar”的 FancyModLoader（47.1.40）的 1.20.1 NeoForge；更早的 47.1.5 / 47.1.8（FML 47.1.37）按 FML 版本命名，与 ModDevGradle 的命名不一致，会导致 `runClient` / `runServer` 启动失败。
- 所有目标的 `mod_version` 同步升到 **1.2.0**，产物名相应变为 `nobats-<mc>-<loader>-1.2.0.jar`。
- 验证：NeoForge 1.20.1 目标的开发环境（MDG `runServer`）与真实 NeoForge 1.20.1-47.1.106 生产服务器都通过：`remove_bats=false` 时蝙蝠可正常生成；`remove_existing_bats=false` 时存档旧蝙蝠保留、新生成被拦截；`remove_existing_bats=true` 时存档蝙蝠在区块载入时被清除；`/summon` 的蝙蝠均不会进入世界，对照生物（猪）不受影响。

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
