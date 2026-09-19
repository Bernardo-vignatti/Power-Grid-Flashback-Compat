**Makes [Create: Power Grid](https://modrinth.com/mod/power-grid) work with [Flashback](https://modrinth.com/mod/flashback) replays.**

Recording a world with Power Grid in Flashback used to crash the replay as soon as the camera flew near a wire, and even when it didn't, wires were missing and gauges went crazy. This mod fixes all of that without touching Power Grid or Flashback themselves.

## What it fixes

- 💥 **No more replay crash.** Fixes `NullPointerException: Cannot invoke "WireItemEntry.colorable()" because "this.wireEntry" is null` when the replay camera gets close to wires.
- 🔌 **Wires and power cords show up in replays**, including wires that were already loaded when the recording started, and after seeking back and forth.
- 📟 **Gauges read correctly.** Voltmeters, ammeters and other meters show the recorded values instead of jumping up and down.
- 🧊 **The replay is exactly what was recorded.** Power Grid's electrical simulation and block entities are frozen inside the replay, so nothing overheats, burns out or explodes there, and Create-driven generators keep their recorded speed.

## Requirements

| | |
|---|---|
| Minecraft | 1.21.1 |
| Loader | NeoForge 21.1 |
| [Create: Power Grid](https://modrinth.com/mod/power-grid) | 0.6.x (tested with 0.6.2) |
| [Flashback](https://modrinth.com/mod/flashback) | tested with 0.39.9, running on NeoForge through [Sinytra Connector](https://modrinth.com/mod/connector) |
| [Create: Flashback](https://modrinth.com/mod/create-flashback) | recommended, tested together |

**Client-side only.** Recording and playback both happen on your client; you don't need it on the server (it's harmless there).

## Important

- **Recordings made before installing this mod don't contain wire data.** They won't crash anymore, but wires will be missing. Record again to get them.
- The snapshot hook targets Flashback 0.39.9 internals. If a future Flashback version changes them, that part turns itself off (no crash) until this mod is updated.

## How it works (for the curious)

- Power Grid sends wire and electrical data through its own `powergrid:s2c` payload. In singleplayer the client consumed that buffer before Flashback could encode it, so it was silently dropped from recordings. The mod records an independent copy, and adds every loaded wire's data to Flashback's snapshots.
- On Flashback's replay server, wire data from the recording is kept per entity and re-sent whenever the wire comes into view, just like Power Grid does on a normal server.
- The replay server also ran Power Grid's simulation, which fought with the recorded values. It's now read-only for Power Grid: no simulation, no block entity ticking, no packets of its own.

## Credits

- [Create: Power Grid](https://modrinth.com/mod/power-grid) by patryk3211 and contributors. The icon is based on its logo.
- [Flashback](https://modrinth.com/mod/flashback) by Moulberry.
- [Create: Flashback](https://modrinth.com/mod/create-flashback) by tatuto, whose approach to Flashback snapshots inspired part of this mod.

This is an unofficial compatibility mod, not affiliated with or endorsed by the authors above. Please report problems on the [issue tracker](https://github.com/Bernardo-vignatti/Power-Grid-Flashback-Compat/issues), not to them.

Source code: [GitHub](https://github.com/Bernardo-vignatti/Power-Grid-Flashback-Compat) (MIT).
