# hyunit-calibration

A Hytale plugin that records what a **real client** actually sends and receives, so the simulated
player can be matched against it rather than guessed at. Not published.

This module exists because guessing was expensive: the simulated player spent a long time sending
plausible-looking movement that a real client never sends.

## Not built yet: the test recorder for modders

**Wanted, not done.** Tracked here rather than left implicit, the same way every `@Uncalibrated`
marker tracks what has not been measured.

A modder should be able to record a test instead of hand-writing one: play the scenario in-game and
get back the `player.movement()…` / `player.interaction()…` calls that reproduce it. Hand-writing a
bot script means learning the send surface before you can express an intention, which is backwards
for a consumer.

Half of it is here already. This module captures a real client's traffic and renders it, so what is
missing is a renderer from captured packets *to testkit calls* — the inverse of the tier-1 sends:
`ClientMovement` back to `movement().walkTo(...)`, a `MouseInteraction` pair back to
`interaction().breakBlock(...)`.

Two constraints for whoever builds it:

- **It must not depend on the auth override above.** That is repo-only and stays repo-only. A modder
  records against *their own ordinary server* with a recorder plugin on it, never against a HyUnit
  test server a retail client joins. Only the rendering half is shared with this module.
- **Rendering is lossy, and the output should admit it.** A capture is packets; a testkit call is
  intent. Several packets collapse into one semantic action, and anything with no modelled send has
  to fall back to `player.send(packet)`. A comment at that point beats output that looks
  hand-written and is not.

Calibration is not a prerequisite for building it, but it bounds how good it can be: an
uncalibrated send renders code that compiles and may not reproduce what the modder actually did.

## Why the auth override lives here

A retail client refuses a server in `insecure` mode, and a simulated player cannot perform the
authenticated login, which needs a session token only the official launcher mints. `RealClientAccess`
installs `AuthModeTransformer`, which routes the two auth-mode reads in `InitialPacketHandler`
through `BotConnections`: connections presenting the simulated player's identity token take the
development path, everything else takes the mode the server started with. Boot with
`-Dhyunit.authMode=authenticated` and a real client and bots share one world.

**This is deliberately not in the published artifacts.** `hyunit-testkit` installs only the `World`
transform, so a released HyUnit boots `insecure` servers that no retail client will
join — which is what the published README tells consumers. Anything that needs a real client in the
loop, this module included, depends on having the repo. Connections admitted this way are **not
authenticated**: the server accepts the uuid and username they claim, exactly as `insecure` mode
already does, and it only ever applies to a server this process booted itself.

## Using it

```
./gradlew :hyunit-calibration:calibrationServer
```

Join with a real client, then in chat:

```
/hyunit calibrate interaction breaking-a-block     ← starts recording
   … break blocks, for as long as it takes …
/hyunit calibrate interaction breaking-a-block     ← stops, and writes it
```

**An area, then a name within it.** One area takes several recordings — `interaction` is breaking,
placing and attacking, not one action — so captures accumulate as files inside a directory per area:

```
calibration/
  interaction/
    breaking-a-block.txt
    placing-a-block.txt
    attacking.txt
  movement/
    walking.txt
    sprinting.txt
```

The area must match the `@Uncalibrated(area = …)` marker it is evidence for. The name within it is
yours to choose.

**The command is a toggle, not a timer.** The second call writes the file and prints the path. How
long an action takes is not something the person performing it can predict in advance, and a fixed
window that expired mid-action produced a capture certifying half of one.

**Nothing is capped.** The log is appended as packets arrive, for as long as you record. The old cap
kept the *earliest* packets, which on an open-ended recording would have been spent walking to where
the action was.

One capture runs at a time. Starting a different one while a recording is open is refused, naming
what is already running, rather than silently ending it — a mistyped name should not cost you a
session. Both replies go to your chat as well as the server console, which matters when the server
was started in the background and has no console you can see. If the server stops with a recording
still open it is written on the way out rather than lost.

**A capture no longer retires an area on its own.** While an area was one file, its arrival meant the
area was covered, and `CalibrationStatusTest` demanded the annotations come off. With several
recordings per area the first one says nothing about the rest, so that rule is gone: retiring an area
is your judgement about coverage. The ratchet still stops the count rising afterwards, and an unmarked
send still needs a capture.

**Or write it straight where it belongs.** `-Dhyunit.captureDir=<path>` names the directory instead,
and it is the same property the guards read to decide whether an area has a capture. Pointing a run
at `hyunit-testkit-junit5/src/test/resources/calibration` therefore leaves the file exactly where
`CalibrationStatusTest` already looks, with no copy step to forget:

```
./gradlew :hyunit-calibration:calibrationServer -PcaptureDir=<repo>/hyunit-testkit-junit5/src/test/resources/calibration
```

**The name matters.** It is the calibration *area*, and it is what retires the `@Uncalibrated`
markers on the testkit's send methods. Commit the capture to
`hyunit-testkit-junit5/src/test/resources/calibration/` under that exact name and
`CalibrationStatusTest` starts demanding the annotations for that area come off. Which areas are
waiting, and how many members each holds, is the table in
[`hyunit-testkit`](../hyunit-testkit/README.md#calibration-status--what-uncalibrated-means) — the
same test generates it from the annotations, so it is never out of date. Every area is waiting:
nothing has been calibrated yet.

The capture is **not filtered by packet type**. Which packets make up an action is exactly what a
calibration is for, so naming the action and capturing everything beats guessing a filter — an
action spanning several packet types comes out whole.

## Starting a test from in-game

Every command lives under `/hyunit`, and the other one holds a test until you are watching it:

```
./gradlew :hyunit-testkit-junit5:test --tests "*PlayerActionsTest" \
    -PauthMode=authenticated -PawaitIngameStart
```

The server boots, each test runs its setup, and then stops. Join with a client, look at whatever
the test arranged, and run:

```
/hyunit start
```

That releases one test. The next one sets up and waits again, so a gated run is stepped through a
test at a time rather than flashing past. `-PingameStartTimeoutSeconds` bounds the wait, default
600.

A start signal typed early is remembered rather than missed, so there is no race between joining
and the test reaching the gate. Without `-PawaitIngameStart` nothing waits and the suite runs
normally — the extension is registered for every test and does nothing at all until asked.

`-PauthMode=authenticated` is what makes the server joinable, and it is what pulls in the transform
above. Both are repo-only, so this workflow does not exist for anyone consuming the published
artifacts.

## What the report contains

- a chronological log, each line tagged `C>S` (client sent) or `S>C` (server sent back), with every
  field of every packet
- per-type totals and median gap, which is how the ~16.7ms movement cadence was found
- **per-field population counts** — the most useful part. A field that never appears is one the mock
  should leave null, which is how `wishMovement` and `relativePosition` were found to be unused

Fields are dumped reflectively, one level into nested protocol objects, so packets nobody has
written code for are covered and it survives Hytale renaming things.

## Redaction

Captures are **committed to the repository** — that is the point of them, since a calibration is
only useful if the test that consumes it can be re-read and re-checked later. A reflective dump of
every field of every packet would commit live credentials along with them: `Connect.identityToken`
and `referralData`, `AuthToken.accessToken` and `serverAuthorizationGrant`, `PasswordResponse.hash`,
and the joining account's uuid.

So `PacketDump` renders **allowlist-or-mask by default**. Numbers, booleans and enums render freely
because they cannot carry a secret. Anything of credential-capable shape — `CharSequence`, `UUID`,
any array — renders only when its field name is on an explicit allowlist of names known to be
benign, and otherwise renders as `REDACTED`.

Mask-by-default is the whole design. A list of known-bad names only hides credentials someone has
already heard of; a credential field added by a future Hytale build would go straight into a commit.
Under this rule it is masked before anyone knows it exists, and the allowlist grows by review as
real captures show which benign strings a calibration actually needs.

The rule is applied in **both** render paths — the top-level field loop and the one-level nested
`Type{field=value}` recursion — because nested structs leak just as well as top-level ones do.

`REDACTED` is deliberately distinct from `-`, which means null. Per-field population counts are the
most useful part of a report, and they only work if "populated but withheld" and "the client never
set this" stay tellable apart. Masking loses the value and keeps the fact.

`CaptureRedactionTest` in `hyunit-testkit-junit5` reads every committed capture and fails if any of
those field names is followed by anything other than `-` or `REDACTED`, in either form. That is what
makes committing captures safe. Still read a capture before committing it.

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
