# hyunit-calibration

A Hytale plugin that records what a **real client** actually sends and receives, so the simulated
player can be matched against it rather than guessed at. Not published.

This module exists because guessing was expensive: the simulated player spent a long time sending
plausible-looking movement that a real client never sends.

## Using it

```
./gradlew :hyunit-calibration:calibrationServer
```

Join with a real client, then in chat:

```
/calibrate breaking-a-block
```

It records for 60 seconds, then writes `calibration/breaking-a-block.txt` in the server's working
directory and prints the path.

The capture is **not filtered by packet type**. Which packets make up an action is exactly what a
calibration is for, so naming the action and capturing everything beats guessing a filter — an
action spanning several packet types comes out whole.

## What the report contains

- a chronological log, each line tagged `C>S` (client sent) or `S>C` (server sent back), with every
  field of every packet
- per-type totals and median gap, which is how the ~16.7ms movement cadence was found
- **per-field population counts** — the most useful part. A field that never appears is one the mock
  should leave null, which is how `wishMovement` and `relativePosition` were found to be unused

Fields are dumped reflectively, one level into nested protocol objects, so packets nobody has
written code for are covered and it survives Hytale renaming things.

The per-packet log is capped at 2000 entries because a login alone streams hundreds of asset
packets. Counts and field statistics still cover everything, and the file says when the cap bit.

## Layout

| Class | Role |
|---|---|
| `CalibrationPlugin` | Registers the command. Found via `manifest.json` on the classpath. |
| `CalibrateCommand` | `/calibrate <name>`. |
| `Capture` | Records both directions and renders the report. |
| `PacketDump` | Reflective field description of any packet. |
| `CalibrationReport` | Writes `<name>.txt`, announces the path. |
| `CalibrationTool` | Quiet boot and an auto-flushing stdout. |
| `CalibrationServer` | Boots a server and holds it open. |
