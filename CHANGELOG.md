# Changelog

## 1.0.0

First public release.

- Fix the replay crash `NullPointerException` in `BaseWireEntity.addAdditionalSaveData` (`wireEntry` is null) when the Flashback camera flies near wires.
- Record Power Grid wire and electrical data in Flashback replays, including in snapshots.
- Re-send recorded wire data on the replay server, so wires and power cords show up and survive seeking.
- Stop gauges from oscillating in replays.
- Make Flashback's replay server read-only for Power Grid: no simulation, no block entity ticks, no packets of its own.
