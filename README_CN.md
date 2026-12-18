# No Bats

[English](README.md) | **简体中文**

让蝙蝠**彻底不出现在世界里**。现在同一个仓库同时提供 **Forge、NeoForge 与 Fabric**，覆盖 **Minecraft 1.20.1 与 1.21.1**。

- 拦截所有让蝙蝠进入世界的途径：自然生成、结构/世界生成、刷怪笼、刷怪蛋、`/summon` 指令。
- 存档里已经存在的蝙蝠在区块载入时也会被丢弃，下次保存后即从存档中消失。
- 两个开关可随时在配置文件里调整。
- **Forge 与 NeoForge 版本是纯运行时事件实现：不使用 Mixin，不修改原版数据**；**Fabric 版本需要一个极小的 Mixin**，因为那边没有可取消的“实体加入世界”事件，详见[工作原理](#工作原理)。

## 支持的版本

| Minecraft | 加载器 | 产物 | 加载器版本范围 | Java（运行游戏） |
| --- | --- | --- | --- | --- |
| 1.20.1 | Forge | `nobats-1.20.1-forge-1.2.0.jar` | Forge 47 线的 47 及以上（`[47,)`） | 17 |
| 1.20.1 | Fabric | `nobats-1.20.1-fabric-1.2.0.jar` | Fabric Loader 0.15.0+（无需 Fabric API） | 17 |
| 1.20.1 | NeoForge | `nobats-1.20.1-neoforge-1.2.0.jar` | NeoForge 47.1.x（`[47.1.9,)`） | 17 |
| 1.21.1 | Forge | `nobats-1.21.1-forge-1.2.0.jar` | Forge 52 线的 52 及以上（`[52,)`） | 21 |
| 1.21.1 | Fabric | `nobats-1.21.1-fabric-1.2.0.jar` | Fabric Loader 0.15.0+（无需 Fabric API） | 21 |
| 1.21.1 | NeoForge | `nobats-1.21.1-neoforge-1.2.0.jar` | NeoForge 21.1.x（`[21.1.1,)`） | 21 |

加载器兼容性：每个目标都针对该加载器线路的较早发布版编译（Forge `47.1.0` / `52.1.0`、NeoForge `21.1.1` / `47.1.9`），运行期依赖范围则放宽。若要调整范围，改对应 `gradle.properties` 里的 `forge_version_range` / `neo_version_range` 即可（`forge_version`、`neo_version` 只是编译目标）。

关于 NeoForge 1.20.1：它与 Legacy Forge 1.20.1 的 API 相同——使用同一套 `net.minecraftforge.*` 包，并且注册在 mod id `forge` 下（显示名称为 "NeoForge"）。因此 NeoForge 1.20.1 目标使用 ModDevGradle 的 `legacyforge` 插件构建，针对 `net.neoforged:forge:1.20.1-47.1.9` 编译，并在元数据里把加载器依赖声明为 `forge [47.1.9,)`。`47.1.9` 是最早自带“按 Forge 版本命名开发用 jar”的 FancyModLoader 的 NeoForge 1.20.1 版本（与 ModDevGradle 的命名一致），所以它是 `runClient` / `runServer` 的最低版本；发布用的 jar 本身不含 Mixin，代码与 Forge 1.20.1 目标相同。

## 安装

1. 安装你需要的 Minecraft 版本与加载器（例如 Minecraft 1.21.1 + Fabric Loader，或 Minecraft 1.20.1 + Forge 47.x）。
2. 把上表中对应的 jar 放进 `.minecraft/mods/`，服务端则放入服务器的 `mods/` 目录。
3. 启动游戏或服务器即可，无需额外设置。

模组为双端模组，但只安装在**服务端**也能生效（服务端才是权威判定方）。装在客户端时只影响单人存档（以及该客户端自己开的房间）：联机时蝙蝠是否存在由服务端决定，这一点与任何生物相关模组一致。

## 配置

所有加载器的配置项名称完全相同，只是文件格式不同。

**Forge / NeoForge** —— `config/nobats-common.toml`（客户端在 `.minecraft/config/`，服务端在服务器根目录的 `config/`）：

```toml
#Master switch. When true, bats are never allowed to enter a level.
remove_bats = true

#When true, bats that already exist in a saved world are removed as well.
remove_existing_bats = true
```

**Fabric** —— `config/nobats.json`，首次启动时按默认值生成：

```json
{
  "remove_bats": true,
  "remove_existing_bats": true
}
```

| 配置项 | 默认 | 说明 |
| --- | --- | --- |
| `remove_bats` | `true` | 总开关。为 `false` 时本模组不干预任何蝙蝠。 |
| `remove_existing_bats` | `true` | 为 `true` 时，存档里已有的蝙蝠在区块载入时也会被清除。为 `false` 时保留旧蝙蝠，只拦截新生成的蝙蝠。 |

改完配置需要重启客户端/服务端。Forge 与 NeoForge 使用各自加载器的标准配置系统（`COMMON` 类型），不依赖网络同步；Fabric 在启动时读取一次该文件，文件缺失或格式错误时回退到默认值，不会导致崩溃。

## 工作原理

### Forge / NeoForge：纯运行时事件

Forge 与 NeoForge 在实体被加入世界时触发 `EntityJoinLevelEvent`，它同时覆盖 `Level#addFreshEntity` 和 `PersistentEntitySectionManager#addEntity` 两条路径——自然生成、世界生成区块实体、刷怪笼、刷怪蛋、指令、从存档载入的实体都经过这里。该事件可取消，**取消后实体根本不会被加入世界**。

```java
// BatSpawnBlocker#onEntityJoinLevel（简化）
if (!NoBatsConfig.isRemoveBatsEnabled()) return;
if (!(event.getEntity() instanceof Bat)) return;
if (event.loadedFromDisk() && !NoBatsConfig.isRemoveExistingBatsEnabled()) return;
event.setCanceled(true);
```

处理函数**不访问世界数据**（不查方块、不加载区块）：该事件可能在区块达到 `ChunkStatus.FULL` 之前触发，此时访问世界会造成区块加载死锁。

### Fabric：一个极小的 Mixin

Fabric 没有可取消的“实体加入世界”事件：Fabric API 的 `ServerEntityEvents.ENTITY_LOAD` 在实体**已经进入世界之后**才触发，也无法区分它是否来自存档。为了与 Forge 版行为完全一致（蝙蝠永不进入世界，且 `remove_existing_bats` 语义不变），Fabric 版在一个“所有实体进入世界都必须经过”的方法上注入：

```java
// BatJoinBlockerMixin（简化）
@Inject(method = "addEntity(Lnet/minecraft/world/level/entity/EntityAccess;Z)Z",
        at = @At("HEAD"), cancellable = true)
private void nobats$blockBatFromJoiningLevel(EntityAccess entity, boolean loadedFromDisk, ...) {
    if (!(entity instanceof Bat)) return;
    if (!NoBatsConfig.isRemoveBatsEnabled()) return;
    if (loadedFromDisk && !NoBatsConfig.isRemoveExistingBatsEnabled()) return;
    callback.setReturnValue(false);   // 实体根本不会被加入世界
}
```

`PersistentEntitySectionManager#addEntity(T, boolean)` 正是 NeoForge 自己用来派发实体加入事件的同一个钩子，在这里返回 `false` 与取消事件的后果完全等价，覆盖自然生成、刷怪笼、刷怪蛋、`/summon`、世界生成、旧版区块数据以及从存档载入的实体。这是整个项目**唯一**的 Mixin；Fabric 版本除 Fabric Loader 外**没有任何其他依赖**（不需要 Fabric API），同样不修改任何原版数据。

## 仓库结构

| 路径 | 内容 |
| --- | --- |
| `common/resources/` | 所有目标共享的资源：图标与两个语言文件。 |
| `fabric/` | Fabric 构建根目录（Gradle 9.7.1、Loom 1.14.10），每个 Minecraft 版本一个子项目。 |
| `forge/` | Forge 构建根目录（Gradle 8.12.1、ForgeGradle 6），每个 Minecraft 版本一个子项目。 |
| `neoforge/1.20.1/` | NeoForge 1.20.1 构建根目录（Gradle 8.14.9、ModDevGradle `legacyforge` 插件 2.0.148）。 |
| `neoforge/1.21.1/` | NeoForge 1.21.1 构建根目录（Gradle 9.2.1、ModDevGradle 2.0.148）。 |

每个目标都是自包含的 Gradle 工程：`fabric/1.20.1`、`fabric/1.21.1`、`forge/1.20.1`、`forge/1.21.1`、`neoforge/1.20.1`、`neoforge/1.21.1`。Minecraft 1.20.x 目标使用 Java 17，1.21.x 目标使用 Java 21。

## 从源码构建

前置条件：

- 运行 Gradle 需要 **JDK 21**（三个构建根目录都是）。1.20.1 目标另外需要 **JDK 17 工具链**；`foojay-resolver-convention` 插件会在首次构建时自动下载，无需手动安装。
- 首次构建需要联网：Gradle 会下载加载器、Minecraft 及其依赖并反编译 Minecraft，每个 Minecraft 版本约 10–40 分钟。

```powershell
# Fabric：两个 Minecraft 版本（Gradle 9.7.1）
cd fabric
.\gradlew.bat build

# Forge：两个 Minecraft 版本（Gradle 8.12.1）
cd ..\forge
.\gradlew.bat build

# NeoForge 1.21.1（Gradle 9.2.1）
cd ..\neoforge\1.21.1
.\gradlew.bat build

# NeoForge 1.20.1（Gradle 8.14.9，legacyforge 插件）
cd ..\neoforge\1.20.1
.\gradlew.bat build
```

请先把 `JAVA_HOME` 指向 JDK 21（例如 `$env:JAVA_HOME = 'C:\Program Files\Java\jdk-21'`）。NeoForge 1.21.1 构建也支持 `-Pjdk21_path=<路径>`，详见 `neoforge/1.21.1/gradle.properties`。

产物位置：

| 目标 | 产物 |
| --- | --- |
| Fabric 1.20.1 | `fabric/1.20.1/build/libs/nobats-1.20.1-fabric-1.2.0.jar` |
| Fabric 1.21.1 | `fabric/1.21.1/build/libs/nobats-1.21.1-fabric-1.2.0.jar` |
| Forge 1.20.1 | `forge/1.20.1/build/libs/nobats-1.20.1-forge-1.2.0.jar` |
| Forge 1.21.1 | `forge/1.21.1/build/libs/nobats-1.21.1-forge-1.2.0.jar` |
| NeoForge 1.20.1 | `neoforge/1.20.1/build/libs/nobats-1.20.1-neoforge-1.2.0.jar` |
| NeoForge 1.21.1 | `neoforge/1.21.1/build/libs/nobats-1.21.1-neoforge-1.2.0.jar` |

每个目标都带有运行配置，例如在 `fabric/` 或 `forge/` 下执行 `.\gradlew.bat :v1_20_1:runServer`，或在 `neoforge/1.20.1` 下执行 `.\gradlew.bat runServer`（首次运行需接受 `eula.txt`；本地测试请把 `online-mode` 设为 `false`）。

## 许可证

MIT，见 [LICENSE](LICENSE)。所有代码为本项目独立编写，不包含第三方源码。
