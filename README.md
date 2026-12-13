# CraftReel

A library for recording and replaying live Minecraft gameplay to a compact,
seekable `.reel` file. It supports Spigot or Paper 1.8.8 and Paper 26.3.

CraftReel ties [Reel](https://github.com/tommyskeff/reel)'s game-agnostic
record/replay format to Minecraft. It captures a running world — blocks,
entities, players, sounds, particles, explosions, weather, chat, titles,
sidebars, and the tab header — into the layered, compressed `.reel` format, then
replays it back to spectators inside a throwaway void world using client-side
packet entities. Nothing in a replay touches the real
server: viewers are dropped into a generated world and everything they see is
sent as packets, so playback is cheap and never interferes with live gameplay.

Recordings seek in any direction, loop, and play at arbitrary speed, because the
underlying `.reel` format is chunked and layered rather than a linear event log.

## Installation

Gradle or Maven, from `https://repo.tommyjs.dev/repository/maven-releases/`.
CraftReel is split into modules:

- `craftreel-common`: track models and codecs, free of any Bukkit dependency. Depend on this to read or write `.reel` files off-server.
- `craftreel-record`: server-side recording.
- `craftreel-replay`: server-side replay.
- `craftreel-all`: pulls in `record` and `replay` together.
- `craftreel-platform-v1_8` and `craftreel-platform-v26_3`: the code for one Minecraft version. Add the one for your server.
- `craftreel-converter`: the `reel-convert` command line tool (see [Converting recordings](#converting-recordings)).

```kotlin
dependencies {
    implementation("dev.tommyjs:craftreel-all:0.10.0")
    implementation("dev.tommyjs:craftreel-platform-v26_3:0.10.0")
}
```

| Server | Platform module | Java | Notes |
|---|---|---|---|
| Spigot or Paper 1.8.8 | `craftreel-platform-v1_8` | 17 | Relocate `io.netty` in your plugin jar, because the server's netty is too old. |
| Paper 26.3 | `craftreel-platform-v26_3` | 25 | Uses [mcv](https://github.com/arcade-mc/mcv) pooled void worlds for replays. |

CraftReel uses [packetevents](https://github.com/retrooper/packetevents) 2.14.0
for packet I/O; install it on the server as a plugin. It also pulls in `reel` and
[Adventure](https://github.com/KyoriPowered/adventure) for text.

A recording stores the protocol version of the server it was recorded on, and
replays only on a server with the same protocol version. Convert it first to
watch it on another version.

## Recording

Start a recording, point it at a `.reel` writer, then attach recorders for the
parts of the game you want to capture. `MinecraftRecording.builder()` builds a
`MinecraftRecording`; the default track registry covers the full protocol, so you
normally only configure the writer.

```java
MinecraftRecording recording = MinecraftRecording.builder()
    .setPlugin(this)
    .setReelWriter(w -> w
        .setFile(new File(getDataFolder(), "match.reel"))
        .setLayerStrategy(new LayerStrategy(new long[]{1, 4, 16})))
    .build();

recording.start();
```

A recording is just a frame clock — recorders attach to it and write tracks each
tick. The `WorldRecorder` captures a rectangle of chunks (and the entities,
blocks, sounds, and explosions inside it). Bounds can move while recording, so
you can follow a player around:

```java
int cx = player.getLocation().getBlockX() >> 4;
int cz = player.getLocation().getBlockZ() >> 4;

WorldRecorder worldRecorder = WorldRecorder.attach(recording,
    Identifier.random("world"), player.getWorld(),
    cx - 1, cz - 1, cx + 2, cz + 2,
    player.getLocation().toVector());

recording.addTickListener(() -> {
    int x = player.getLocation().getBlockX() >> 4;
    int z = player.getLocation().getBlockZ() >> 4;
    worldRecorder.setBounds(x - 1, z - 1, x + 2, z + 2);
});
```

Cancel `EntityRecordEvent` to keep an entity out of the recording when it is
first seen. To drop one that is already being recorded, such as a player who
has just become a spectator, release it; it leaves the replay at that frame:

```java
worldRecorder.release(player);
```

Each recorded entity gets a random recorded id, which the reel uses instead of
the entity's UUID. A replay finds the entity by that id, for example through
`ReplayPlayer.id()` or the `BaseResources.ENTITY_ID` resource. To store your
own data about an entity, such as a player's team, key it by the recorded id:
`EntityRecordStartEvent` gives the id when the entity starts being recorded, and
`worldRecorder.recordedId(entity)` looks it up while the entity is recorded. An
entity that is released and captured again gets a new id.

The world recorder also captures sounds, particles, world events, block break
progress and explosions. On 26.3 it reads them from the packets that players in
the world receive, so an effect that a plugin sends to one player or one team is
captured too. On 1.8 it captures the effects that the world plays for everyone
nearby, and explosions from `ExplosionPrimeEvent`.

Cancel `EffectCaptureEvent` to leave an effect out. `getRecipient()` is the
player the packet was sent to (`null` on 1.8), and `getEffect()` is a
`SoundEvent`, `ParticleEvent`, `WorldEvent`, `BlockBreakProgress` or
`ExplosionEvent`. The event fires once for each player who receives the effect,
and the effect is recorded once if any of those copies is kept:

```java
@EventHandler
public void onEffectCapture(EffectCaptureEvent event) {
    Player recipient = event.getRecipient();
    if (recipient != null && hiddenTeam.contains(recipient)) {
        event.setCancelled(true);
    }
}
```

To record effects only by hand, turn capture off with
`worldRecorder.setCapturingEffects(false)` and call `recordSound`,
`recordParticle`, `recordWorldEvent` and `recordExplosion`. Use
`recordExplosion` for an explosion that has no `ExplosionPrimeEvent` on 1.8,
such as one from a custom explosion implementation. On 26.3, call it only for
explosions that send no explosion packet, or the explosion is recorded twice.

The text-layer recorders capture HUD elements as Adventure components. Each has
an `attachDefault(recording)` for the common single-instance case:

```java
TextRecorder text = TextRecorder.attachDefault(recording);
text.title(Component.text("Round start", NamedTextColor.GREEN), Component.empty(), 10, 40, 10);
text.chat(Component.text("GG!"));

SidebarRecorder.attachDefault(recording).recordSidebar(lines);
TabHeaderRecorder.attachDefault(recording).recordHeader(header, footer);
```

Minecraft sends a title's text, subtitle and times as separate packets, and a
plugin often changes only one of them. Record each part on its own with
`recordTitle(title)`, `recordSubtitle(subtitle)` and
`recordTitleTimes(fadeIn, stay, fadeOut)`, and record a cleared or reset title
with `recordClearTitle()` and `recordResetTitle()`. The replay sends each part
to viewers as it was recorded. These parts use their own track, so CraftReel
0.10.2 and earlier skip them when they play a newer reel.

Some things a plugin shows only to the players watching a game, rather than in
the world. `ViewerRecorder` records them for whoever watches the replay: the
boss bar, action bars, a time of day and world border set only for viewers, and
sounds played at the viewer. Record the state as it changes, and the replay
shows it to every viewer:

```java
ViewerRecorder viewer = ViewerRecorder.attachDefault(recording);
viewer.recordBossBar(BossBarState.shown(Component.text("Round 2"), 0.5f, BossBar.Color.RED));
viewer.recordActionBar(Component.text("+1 kill", NamedTextColor.GOLD));
viewer.recordEnvironment(ViewerEnvironment.NONE.withTime(OptionalLong.of(18000)));
viewer.recordSound("minecraft:entity.player.levelup", 1, 1);
```

To mark a moment, such as the start of a round, record a marker with a name and
optional JSON data. Each marker keeps the frame it was recorded at:

```java
MarkerRecorder.attachDefault(recording).recordMarker("round_start", Optional.of("{\"round\":2}"));
```

To change how a recorded entity looks in the replay, such as a name or glow a
plugin showed only to spectators, record an `EntityAppearance` for its recorded
id. The replay layers it over the entity as an `EntityOverride` (see
[Replaying](#replaying)). Recording `EntityAppearance.NONE` removes it.
`EntityAppearanceRecorder.item` turns a Bukkit item into the recording's format:

```java
EntityAppearanceRecorder appearances = EntityAppearanceRecorder.attachDefault(recording);
appearances.recordAppearance(recordedId, EntityAppearance.NONE
    .withGlowing(Optional.of(true))
    .withName(Optional.of(Component.text("Red team", NamedTextColor.RED)))
    .withEquipment(EntityEquipment.HELMET, Optional.of(EntityAppearanceRecorder.item(redHelmet))));
```

To record blocks a plugin showed in place of the real ones, attach a
`BlockOverlayRecorder` for the world. Block states use the recording's version
format, like `WorldContext.setBlockOverlay`:

```java
BlockOverlayRecorder overlays = BlockOverlayRecorder.attach(recording, worldId);
overlays.setBlock(x, y, z, glassState);
overlays.removeBlock(x, y, z);
```

These use their own tracks, so CraftReel 0.10.3 and earlier skip them when they
play a newer reel.

When you're finished, `stop()` flushes and closes the file. `getCurrentFrame()`
reports how many frames were written.

```java
long frames = recording.getCurrentFrame();
recording.stop();
```

Errors from tick, post-tick and stop listeners, from writing a frame, from
closing the file, and from the world recorder's block, entity and effect capture
go to the recording's error listeners as a `RecordingError` with the stage it
came from. Without an error listener, CraftReel logs the first error of each
stage. `setStopOnError(true)` on the builder stops the recording at the first
error. Your own recorders can pass their errors in with `reportError`:

```java
recording.addErrorListener(error ->
    getLogger().log(Level.WARNING, "recording failed in " + error.stage(), error.cause()));
```

To see what a recording costs, `getTickNanos()` gives the total time spent in
the recording's tick (listeners and frame writing), and `getTotalNanos()` adds
the time each `WorldRecorder`'s world hook spent in its packet listener, its
task and its block and entity callbacks. A world hook is shared by every
recording of the same world, so each of them counts its time.
`WorldRecorder.getEntityCount()` gives the number of entities being recorded.
Add your own figures to the total with `addTimingSource`.

## Replaying

`MinecraftReplay.builder()` builds a `MinecraftReplay` from a `.reel` reader.
`addDefaultHandlers()` wires up the standard scene handlers (world, entities,
text, controls, spectator protection); add viewers and they're teleported into
the replay world to watch.

```java
MinecraftReplay replay = MinecraftReplay.builder()
    .setPlugin(this)
    .addDefaultHandlers()
    .setReelReader(r -> r.setFile(new File(getDataFolder(), "match.reel")))
    .setLooping(false)
    .setSpeed(1.0)
    .build();

replay.start();
replay.addViewer(player);
```

Each viewer is a spectator in a throwaway void world; the replay
rebuilds blocks and entities from the recording and shows them client-side.
Removing a viewer returns them to where they were, and `close()` tears down the
world:

```java
replay.removeViewer(player);
replay.close();
```

To show a different block at a position, such as marking a capture point or
hiding a block that only some players could see, set a block overlay on the
world context. Each world context replays into its own server world, so the
overlay reaches all of its viewers in the chunks and block updates the server
sends. Recorded changes at that position, including after a seek, are kept
behind the overlay, and removing the overlay puts the recorded block and its
block entity back. `recordedBlock` reads the replayed block at a position, with
or without an overlay. Block states use the format of the recording's version:
`id << 4 | data` on 1.8 and the block state id on 26.3.

```java
WorldContext world = replay.getScene().getResourceManager()
    .require(BaseResources.WORLD, worldId);
world.setBlockOverlay(x, y, z, glassState);
int recorded = world.recordedBlock(x, y, z);
world.removeBlockOverlay(x, y, z);
```

To customise playback, swap out handlers (`removeHandlers` / `replaceHandlers` /
`addHandler`) or reach the lower-level `reel` APIs through `setReplayScene` and
`setReplayCursor`. The default handlers freeze world ticking, pin spectators, and
expose replay controls (play/pause, seek, speed) — see
[`replay/base`](replay/src/main/java/dev/tommyjs/craftreel/replay/base).

To change how a replayed entity looks, such as making the players of one team
glow or giving a mob a name, layer an `EntityOverride` over it. Look the entity
up by its recorded id (see [Recording](#recording)). The entity's actor merges
the override into every metadata and equipment packet it sends, so recorded
changes keep their own values: a glowing override leaves the recorded sneaking
and burning flags as they were. Overrides last for the whole replay, including
after a seek, until you clear them. Clearing a value that was never recorded
respawns the entity for its viewers so the client drops it.

```java
EntityOverrides overrides = EntityOverrides.of(replay);
overrides.update(recordedId, override -> override
    .withGlowing(true)
    .withCustomName(Component.text("Red team", NamedTextColor.RED))
    .withCustomNameVisible(true)
    .withEquipment(EquipmentSlot.HELMET, redHelmet));

overrides.clear(recordedId);
```

`withFlag` sets any bit of the entity flags byte, `withMetadata` sets any other
metadata value, and `withCustomName` and `withCustomNameVisible` use the server
version's format.

The default handlers show what `ViewerRecorder`, `EntityAppearanceRecorder` and
`BlockOverlayRecorder` recorded, and post a chat line to viewers at each marker.
To use markers in your own code, `ReplayMarkers` lists the markers playback has
passed and tells listeners when playback reaches one. `ReplayMarkers.read` lists
every marker in a file, for example to build a timeline before playback starts:

```java
ReplayMarkers markers = ReplayMarkers.of(replay);
markers.addListener(marker -> getLogger().info("Reached " + marker.name() + " at frame " + marker.frame()));
List<Marker> all = ReplayMarkers.read(file.toPath());
```

## Converting recordings

`reel-convert` converts a recording between 1.8 and 26.3, and upgrades
recordings made by CraftReel 0.9 and earlier to the current format. It converts
blocks, block entities and items with the
[mcv](https://github.com/arcade-mc/mcv) mappings, plus sounds, particles, entity
types and the entity metadata that matters for playback, and prints a summary of
anything it approximated or dropped.

```sh
./gradlew :craftreel-converter:installDist
converter/build/install/reel-convert/bin/reel-convert info match.reel
converter/build/install/reel-convert/bin/reel-convert convert match.reel match-26.3.reel --to 26.3
```

To convert inside your own code, depend on `craftreel-converter`. Register your own
tracks so they are copied into the converted reel, and give a translator for any
of them that holds version-specific data:

```java
ReelConverter.builder(MinecraftVersion.V26_3)
    .tracks(myTrackRegistry)
    .translator(MY_SOUND_TRACK, new MySoundTranslator())
    .build()
    .convert(input, output);
```

## How it works

CraftReel models each recordable concern as a `reel` entity carrying typed
tracks, defined in
[`CraftReelProtocol`](common/src/main/java/dev/tommyjs/craftreel/protocol/CraftReelProtocol.java):
the recording's protocol version, world metadata and environment, chunk-section
content (the recorded version's block state ids), per-entity pose / metadata /
equipment / animations / velocity / potion effects, plus world events (sound,
particle, explosion, block break), the text layers (chat, title, sidebar, tab
header), what viewers see on top of the world (boss bar, action bar, viewer time,
border and sounds), markers, entity appearances and block overlays. Items, block entities and entity metadata are stored in the recorded
version's own format.

Everything that differs between Minecraft versions sits behind the interfaces in
[`platform`](platform/src/main/java/dev/tommyjs/craftreel/platform). Block
changes are captured as they happen: on 1.8 by registering a world access
listener with the server, and on 26.3 by wrapping each loaded chunk section.

## Example

A runnable plugin lives under [example/](example). Its commands
`/reelrecord [name]` and `/reelplay [name]` record the 4×4 chunk area around you
and play it back on a loop. `./gradlew :craftreel-example:build` builds
`craftreel-example-1.8.jar` and `craftreel-example-26.3.jar`:
[CraftReelExamplePlugin.java](example/src/main/java/dev/tommyjs/craftreelexample/CraftReelExamplePlugin.java).
