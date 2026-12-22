<div align="center">

<img src="art/icon.png" width="128" alt="Power Grid: Flashback Compat">

# Power Grid: Flashback Compat

**Makes [Create: Power Grid](https://modrinth.com/mod/power-grid) work with [Flashback](https://modrinth.com/mod/flashback) replays.**<br>
Fixes the replay crash and records what wires and gauges were really doing.

[![License: MIT](https://img.shields.io/badge/license-MIT-e0a030)](LICENSE)
![Minecraft](https://img.shields.io/badge/Minecraft-1.21.1-62b47a)
![NeoForge](https://img.shields.io/badge/NeoForge-21.1.x-d7742f)
![Java](https://img.shields.io/badge/Java-21-437291?logo=openjdk&logoColor=white)
![Side](https://img.shields.io/badge/side-client-4c6ef5)

[**Download**](https://github.com/Bernardo-vignatti/Power-Grid-Flashback-Compat/releases/latest) · [Changelog](CHANGELOG.md)

</div>

## Why it exists

Recording a world with Power Grid used to crash the replay as soon as the camera flew near a wire. Even without a crash, wires were missing and gauges showed wrong values. This mod fixes that without changing Power Grid or Flashback.

## Features

| | |
|---|---|
| 💥 **No replay crash** | Fixes the `NullPointerException` caused by `this.wireEntry` being null in `BaseWireEntity`. |
| 🔌 **Wires in replays** | Wires and power cords are recorded and show up, even after seeking. |
| 📟 **Correct gauges** | Voltmeters, ammeters and others show the recorded values instead of oscillating. |
| 🧊 **Frozen simulation** | Power Grid does not simulate on the replay server, so you see exactly what was recorded. |

## Installation

1. Install the versions listed below.
2. Put the jar from the [latest release](https://github.com/Bernardo-vignatti/Power-Grid-Flashback-Compat/releases/latest) in your `mods` folder. It is client-side only.
3. Record again: recordings made before the mod have no wire data.

## Compatibility

| Mod | Version |
|---|---|
| Minecraft | 1.21.1 |
| NeoForge | 21.1.x (built against 21.1.250) |
| Create: Power Grid | 0.6.x (built against 0.6.2) |
| Flashback | 0.39.9, via Sinytra Connector |
| Create: Flashback | 1.0.3 (recommended) |

## How it works

```mermaid
flowchart LR
  A[Power Grid packets] --> B[RecorderMixin<br>independent copy]
  B --> C[(Flashback<br>recording)]
  C --> D[ReplayServerMixin<br>data per wire]
  D --> E[Wires and gauges<br>in the replay]
  F[Replay server] -. read-only .-> E
```


| Where | Mixin | What it does |
|---|---|---|
| Recording | `flashback.RecorderMixin` | Records an independent copy of every `powergrid:s2c` payload (the client used to consume the buffer before Flashback encoded it) and adds each wire's data to the snapshot. |
| Playback | `flashback.ReplayServerMixin` + `replay.ReplayWireData` | Stores recorded wire data per entity id and re-sends it when the wire is paired with the viewer. |
| Playback | `WorldNetworksMixin`, `LevelMixin`, `PacketSetMixin` | Turns Flashback's replay server read-only for Power Grid: no simulation, no block entity ticks, no packets of its own. |
| Anywhere | `BaseWireEntityMixin`, `*RendererMixin` | Makes wires tolerate a missing `wireEntry` instead of crashing. |

Flashback is not on the compile classpath: its mixins use `@Pseudo` string targets, and it runs with Mojang names at runtime through Sinytra Connector.

## Building

Requires JDK 21.

```bash
./gradlew build
```

The jar is written to `build/libs/`. Power Grid is fetched from the Modrinth Maven and only used at compile time.

To regenerate the icon from Power Grid's logo:

```bash
java art/IconGen.java <path-to-powergrid-icon.png> art/out
```

## Known limitations

- Built and used against the versions in the table. Other versions may need changes.
- There is no automated test suite: replays have to be checked in the game.

## License

[MIT](LICENSE). Create: Power Grid (Apache-2.0) and Flashback are not included in this repository or in the jar. The icon is based on Create: Power Grid's logo.
