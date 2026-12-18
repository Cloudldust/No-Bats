# No Bats

**English** | [简体中文](README_CN.md)

No Bats keeps bats **out of the world entirely**. It now ships for **Forge, NeoForge and Fabric** on **Minecraft 1.20.1 and 1.21.1** from a single repository.

- Blocks every way a bat can enter a level: natural spawns, structure and world generation, spawners, spawn eggs and the `/summon` command.
- Bats that already exist in a saved world are dropped when their chunk loads and disappear from the save file the next time it is written.
- Two switches you can flip in the config file at any time.
- The **Forge and NeoForge builds are pure runtime event handling: no Mixin, no changes to vanilla data**. The **Fabric build needs exactly one very small Mixin**, because Minecraft has no cancellable "entity joins the level" event there — see [How it works](#how-it-works).

## Supported versions

| Minecraft | Loader | Jar | Loader version range | Java (to run the game) |
| --- | --- | --- | --- | --- |
| 1.20.1 | Forge | `nobats-1.20.1-forge-1.2.0.jar` | Forge 47.x and newer in the 47 line (`[47,)`) | 17 |
| 1.20.1 | Fabric | `nobats-1.20.1-fabric-1.2.0.jar` | Fabric Loader 0.15.0+ (no Fabric API needed) | 17 |
| 1.20.1 | NeoForge | `nobats-1.20.1-neoforge-1.2.0.jar` | NeoForge 47.1.x (`[47.1.9,)`) | 17 |
| 1.21.1 | Forge | `nobats-1.21.1-forge-1.2.0.jar` | Forge 52.x and newer in the 52 line (`[52,)`) | 21 |
| 1.21.1 | Fabric | `nobats-1.21.1-fabric-1.2.0.jar` | Fabric Loader 0.15.0+ (no Fabric API needed) | 21 |
| 1.21.1 | NeoForge | `nobats-1.21.1-neoforge-1.2.0.jar` | NeoForge 21.1.x (`[21.1.1,)`) | 21 |

Loader compatibility: every target is compiled against an early release of its loader line (Forge `47.1.0` / `52.1.0`, NeoForge `21.1.1` / `47.1.9`), while the declared runtime range stays wide. To change a range, edit `forge_version_range` / `neo_version_range` in the matching `gradle.properties` (`forge_version` and `neo_version` are only the compile target).

A note on NeoForge 1.20.1: it is API-compatible with Legacy Forge 1.20.1 — it uses the same `net.minecraftforge.*` packages and registers itself under the mod id `forge` (its display name is "NeoForge"). NeoForge 1.20.1 is therefore built with ModDevGradle's `legacyforge` plugin, compiles against `net.neoforged:forge:1.20.1-47.1.9` and declares its loader dependency as `forge [47.1.9,)`. `47.1.9` is the earliest 1.20.1 NeoForge whose bundled FancyModLoader names its dev jar the way ModDevGradle does, so it is the minimum for `runClient` / `runServer`; the release jar itself has no Mixin and the same code as the Forge 1.20.1 target.

## Installation

1. Install the Minecraft version and loader you want (for example Minecraft 1.21.1 + Fabric Loader, or Minecraft 1.20.1 + Forge 47.x).
2. Drop the matching jar from the table above into `.minecraft/mods/` — or into the server's `mods/` folder.
3. Start the game or server. No further setup is required.

The mod is a both-sides mod, but installing it on the **server** alone is enough, since the server is authoritative. On a client it only affects single-player worlds (and any world hosted by that client): in multiplayer the server decides whether a bat exists, exactly like any other mob-related mod.

## Configuration

Both option names are the same on every loader, only the file format differs.

**Forge / NeoForge** — `config/nobats-common.toml` (`.minecraft/config/` on a client, `<server folder>/config/` on a server):

```toml
#Master switch. When true, bats are never allowed to enter a level.
remove_bats = true

#When true, bats that already exist in a saved world are removed as well.
remove_existing_bats = true
```

**Fabric** — `config/nobats.json`, created with the defaults on first launch:

```json
{
  "remove_bats": true,
  "remove_existing_bats": true
}
```

| Option | Default | Description |
| --- | --- | --- |
| `remove_bats` | `true` | Master switch. When `false` the mod does not touch bats at all. |
| `remove_existing_bats` | `true` | When `true`, bats already stored in a save are removed as well when their chunk loads. When `false`, existing bats are kept and only newly spawned ones are blocked. |

Restart the client/server after changing the config. On Forge and NeoForge this uses the loader's standard configuration system (type `COMMON`) and does not rely on network syncing; on Fabric the file is read once at startup. A missing or malformed Fabric config falls back to the defaults instead of crashing.

## How it works

### Forge and NeoForge: runtime events only

Forge and NeoForge fire `EntityJoinLevelEvent` whenever an entity joins a level. It covers both `Level#addFreshEntity` and `PersistentEntitySectionManager#addEntity`, which is where natural spawns, world generation entities, spawners, spawn eggs, commands and entities loaded from disk all pass through. The event is cancellable, and **a cancelled entity is never added to the level at all**.

```java
// BatSpawnBlocker#onEntityJoinLevel (simplified)
if (!NoBatsConfig.isRemoveBatsEnabled()) return;
if (!(event.getEntity() instanceof Bat)) return;
if (event.loadedFromDisk() && !NoBatsConfig.isRemoveExistingBatsEnabled()) return;
event.setCanceled(true);
```

The handler deliberately **never touches world data** (no block lookups, no chunk access): the event may fire before the underlying chunk reaches `ChunkStatus.FULL`, and accessing the world at that point can deadlock chunk loading.

### Fabric: one small Mixin

Fabric has no cancellable "entity joins the level" event: the Fabric API's `ServerEntityEvents.ENTITY_LOAD` fires *after* the entity is already in the world and cannot tell whether it came from a save file. To get exactly the same behaviour as the Forge builds (a bat is never added, and `remove_existing_bats` keeps its meaning), the Fabric build mixes into the single method every entity passes through on its way into a level:

```java
// BatJoinBlockerMixin (simplified)
@Inject(method = "addEntity(Lnet/minecraft/world/level/entity/EntityAccess;Z)Z",
        at = @At("HEAD"), cancellable = true)
private void nobats$blockBatFromJoiningLevel(EntityAccess entity, boolean loadedFromDisk, ...) {
    if (!(entity instanceof Bat)) return;
    if (!NoBatsConfig.isRemoveBatsEnabled()) return;
    if (loadedFromDisk && !NoBatsConfig.isRemoveExistingBatsEnabled()) return;
    callback.setReturnValue(false);   // the entity is simply never added
}
```

`PersistentEntitySectionManager#addEntity(T, boolean)` is the same hook NeoForge itself uses for its entity-join event, and returning `false` there is exactly what cancelling that event does. It covers fresh spawns, spawners, spawn eggs, `/summon`, world generation, legacy chunk data and entities loaded from a save file. This is the **only** Mixin in the project; the Fabric build depends on nothing but Fabric Loader (no Fabric API, no other library), and it does not modify any vanilla data either.

## Repository layout

| Path | Contents |
| --- | --- |
| `common/resources/` | Resources shared by every target: the icon and the two language files. |
| `fabric/` | Fabric build root (Gradle 9.7.1, Loom 1.14.10) with one subproject per Minecraft version. |
| `forge/` | Forge build root (Gradle 8.12.1, ForgeGradle 6) with one subproject per Minecraft version. |
| `neoforge/1.20.1/` | NeoForge 1.20.1 build root (Gradle 8.14.9, ModDevGradle `legacyforge` plugin 2.0.148). |
| `neoforge/1.21.1/` | NeoForge 1.21.1 build root (Gradle 9.2.1, ModDevGradle 2.0.148). |

Each target is a self-contained Gradle project: `fabric/1.20.1`, `fabric/1.21.1`, `forge/1.20.1`, `forge/1.21.1`, `neoforge/1.20.1` and `neoforge/1.21.1`. Minecraft 1.20.x targets Java 17, 1.21.x targets Java 21.

## Building from source

Requirements:

- **JDK 21** to run Gradle (all three build roots). The 1.20.1 targets additionally need a **JDK 17 toolchain**; the `foojay-resolver-convention` plugin downloads it automatically on the first build, so nothing has to be installed by hand.
- Network access on the first build: Gradle downloads the loaders, Minecraft and its dependencies and decompiles Minecraft (10–40 minutes per Minecraft version).

```powershell
# Fabric: both Minecraft versions (Gradle 9.7.1)
cd fabric
.\gradlew.bat build

# Forge: both Minecraft versions (Gradle 8.12.1)
cd ..\forge
.\gradlew.bat build

# NeoForge 1.21.1 (Gradle 9.2.1)
cd ..\neoforge\1.21.1
.\gradlew.bat build

# NeoForge 1.20.1 (Gradle 8.14.9, legacyforge plugin)
cd ..\neoforge\1.20.1
.\gradlew.bat build
```

Set `JAVA_HOME` to a JDK 21 first (for example `$env:JAVA_HOME = 'C:\Program Files\Java\jdk-21'`). The NeoForge 1.21.1 build also accepts `-Pjdk21_path=<path>` — see `neoforge/1.21.1/gradle.properties`.

Outputs:

| Target | Jar |
| --- | --- |
| Fabric 1.20.1 | `fabric/1.20.1/build/libs/nobats-1.20.1-fabric-1.2.0.jar` |
| Fabric 1.21.1 | `fabric/1.21.1/build/libs/nobats-1.21.1-fabric-1.2.0.jar` |
| Forge 1.20.1 | `forge/1.20.1/build/libs/nobats-1.20.1-forge-1.2.0.jar` |
| Forge 1.21.1 | `forge/1.21.1/build/libs/nobats-1.21.1-forge-1.2.0.jar` |
| NeoForge 1.20.1 | `neoforge/1.20.1/build/libs/nobats-1.20.1-neoforge-1.2.0.jar` |
| NeoForge 1.21.1 | `neoforge/1.21.1/build/libs/nobats-1.21.1-neoforge-1.2.0.jar` |

Run configurations are available inside each target, for example `.\gradlew.bat :v1_20_1:runServer` from `fabric/` or `forge/`, or `.\gradlew.bat runServer` from `neoforge/1.20.1` (accept `eula.txt` on the first run; set `online-mode=false` for local testing).

## License

MIT, see [LICENSE](LICENSE). All code here was written for this project and contains no third-party sources.
