package dev.tommyjs.craftreel.replay.base;

import dev.tommyjs.craftreel.protocol.recording.RecordingMeta;
import dev.tommyjs.craftreel.replay.handler.SpectatorRegistry;
import dev.tommyjs.craftreel.replay.reference.ContextGroup;
import dev.tommyjs.craftreel.replay.reference.ReplayPlayer;
import dev.tommyjs.craftreel.replay.reference.Viewable;
import dev.tommyjs.craftreel.replay.reference.ViewerContext;
import dev.tommyjs.craftreel.replay.reference.WorldContext;
import dev.tommyjs.craftreel.util.Identifier;
import dev.tommyjs.reel.scene.SceneResourceKey;

import java.util.UUID;
import java.util.function.IntSupplier;

public final class BaseResources {

    public static final SceneResourceKey<String, RecordingMeta> RECORDING = SceneResourceKey.of("recording");
    public static final SceneResourceKey<Identifier, WorldContext> WORLD = SceneResourceKey.of("world");
    public static final SceneResourceKey<Identifier, ViewerContext> SIDEBAR = SceneResourceKey.of("sidebar");
    public static final SceneResourceKey<Identifier, ViewerContext> TAB_HEADER = SceneResourceKey.of("tab_header");
    public static final SceneResourceKey<Identifier, ContextGroup> TAB_LIST = SceneResourceKey.of("tab_list");
    public static final SceneResourceKey<UUID, UUID> TAB_ENTRY = SceneResourceKey.of("tab_entry");
    public static final SceneResourceKey<Identifier, ContextGroup> SCOREBOARD = SceneResourceKey.of("scoreboard");
    public static final SceneResourceKey<Identifier, ContextGroup> TEAM = SceneResourceKey.of("team");
    public static final SceneResourceKey<UUID, IntSupplier> ENTITY_ID = SceneResourceKey.of("entity_id");
    public static final SceneResourceKey<UUID, ReplayPlayer> PLAYER = SceneResourceKey.of("player");
    public static final SceneResourceKey<Identifier, ViewerContext> CHAT = SceneResourceKey.of("chat");
    public static final SceneResourceKey<Identifier, ViewerContext> TITLE = SceneResourceKey.of("title");
    public static final SceneResourceKey<Identifier, Viewable> EFFECTS = SceneResourceKey.of("effects");
    public static final SceneResourceKey<String, SpectatorRegistry> SPECTATORS = SceneResourceKey.of("spectators");
    public static final SceneResourceKey<String, EntityOverrides> ENTITY_OVERRIDES =
        SceneResourceKey.of("entity_overrides");
    public static final SceneResourceKey<Identifier, ViewerContext> VIEWER = SceneResourceKey.of("viewer");
    public static final SceneResourceKey<Identifier, ViewerContext> MARKERS = SceneResourceKey.of("markers");
    public static final SceneResourceKey<String, ReplayMarkers> REPLAY_MARKERS = SceneResourceKey.of("replay_markers");

    private BaseResources() {
    }

}
