<p align="center"><img src="art/icon.png" width="160" alt="Power Grid: Flashback Compat"></p>

<h1 align="center">Power Grid: Flashback Compat</h1>

<p align="center">Makes <a href="https://modrinth.com/mod/power-grid">Create: Power Grid</a> work with <a href="https://modrinth.com/mod/flashback">Flashback</a> replays on NeoForge 1.21.1.</p>

## Features

- Fixes the replay crash `NullPointerException ... because "this.wireEntry" is null` in `BaseWireEntity`.
- Wires and power cords are recorded and show up in replays, even after seeking.
- Gauges (voltmeter, ammeter, ...) show the recorded values instead of oscillating.
- Power Grid's simulation and block entities are frozen on Flashback's replay server, so the replay shows exactly what was recorded.

Client-side only. Recordings made before installing the mod don't contain wire data and must be recorded again.

## Compatibility

| Mod | Version |
|---|---|
| Minecraft | 1.21.1 |
| NeoForge | 21.1.x (built against 21.1.250) |
| Create: Power Grid | 0.6.x (built against 0.6.2) |
| Flashback | 0.39.9, via Sinytra Connector |
| Create: Flashback | 1.0.3 (recommended) |

## How it works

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

## License

[MIT](LICENSE). Create: Power Grid (Apache-2.0) and Flashback are not included in this repository or in the jar. The icon is based on Create: Power Grid's logo.
