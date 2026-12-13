package dev.tommyjs.craftreel.replay.base;

import dev.tommyjs.craftreel.protocol.CraftReelProtocol.Entities;
import dev.tommyjs.craftreel.protocol.CraftReelProtocol.Tracks;
import dev.tommyjs.craftreel.protocol.scoreboard.ScoreboardMeta;
import dev.tommyjs.craftreel.protocol.tab.TabListMeta;
import dev.tommyjs.craftreel.protocol.team.TeamsMeta;
import dev.tommyjs.craftreel.replay.base.actor.*;
import dev.tommyjs.craftreel.replay.base.handler.DefaultContextSpectatorHandler;
import dev.tommyjs.craftreel.replay.base.handler.RecordingVersionHandler;
import dev.tommyjs.craftreel.replay.base.handler.SpectatorIsolationHandler;
import dev.tommyjs.craftreel.replay.base.handler.SpectatorProtectionHandler;
import dev.tommyjs.craftreel.replay.base.handler.SpectatorRegistryHandler;
import dev.tommyjs.craftreel.replay.base.handler.SpectatorTrackerFlushHandler;
import dev.tommyjs.craftreel.replay.base.handler.SpectatorVoidHandler;
import dev.tommyjs.craftreel.replay.base.handler.SpectatorWorldSelectionHandler;
import dev.tommyjs.craftreel.replay.base.handler.WorldFreezeHandler;
import dev.tommyjs.craftreel.replay.base.handler.WorldTickHandler;
import dev.tommyjs.craftreel.replay.base.handler.controls.ReplayControlsHandler;
import dev.tommyjs.craftreel.replay.base.handler.navigation.SpectatorNavigationHandler;
import dev.tommyjs.reel.scene.ActorHandler;
import dev.tommyjs.reel.scene.SceneHandler;

import java.util.ArrayList;
import java.util.List;

public final class DefaultHandlers {

    public static List<SceneHandler> create() {
        List<SceneHandler> handlers = new ArrayList<>(scene());
        handlers.addAll(controls());
        return List.copyOf(handlers);
    }

    public static List<SceneHandler> scene() {
        return List.of(
        new RecordingVersionHandler(),
        ActorHandler.create(Entities.WORLD, WorldActor::new).consumes(BaseResources.RECORDING)
            .provides(BaseResources.WORLD),
        ActorHandler.create(Entities.CHUNK_SECTION, ChunkSectionActor::new).consumes(BaseResources.WORLD),
        ActorHandler.create(Entities.SIDEBAR, SidebarActor::new).provides(BaseResources.SIDEBAR),
        ActorHandler.create(Entities.TAB_HEADER, TabHeaderActor::new).provides(BaseResources.TAB_HEADER),
        ActorHandler.create(Entities.TAB_LIST, () -> new ContextGroupActor<>(
            Tracks.TAB_LIST_META, TabListMeta::id, BaseResources.TAB_LIST)).provides(BaseResources.TAB_LIST),
        ActorHandler.create(Entities.TAB_ENTRY, TabEntryActor::new).consumes(BaseResources.TAB_LIST).provides(BaseResources.TAB_ENTRY),
        ActorHandler.create(Entities.SCOREBOARD, () -> new ContextGroupActor<>(
            Tracks.SCOREBOARD_META, ScoreboardMeta::id, BaseResources.SCOREBOARD)).provides(BaseResources.SCOREBOARD),
        ActorHandler.create(Entities.OBJECTIVE, ObjectiveActor::new).consumes(BaseResources.SCOREBOARD),
        ActorHandler.create(Entities.TEAMS, () -> new ContextGroupActor<>(
            Tracks.TEAMS_META, TeamsMeta::id, BaseResources.TEAM)).provides(BaseResources.TEAM),
        ActorHandler.create(Entities.TEAM, TeamActor::new).consumes(BaseResources.TEAM),
        new EntityPlaybackHandler(),
        ActorHandler.create(Entities.TEXT, ChatActor::new).provides(BaseResources.CHAT),
        ActorHandler.create(Entities.TEXT, TitleActor::new).provides(BaseResources.TITLE),
        ActorHandler.create(Entities.WORLD, EffectsActor::new).consumes(BaseResources.WORLD).provides(BaseResources.EFFECTS),
        ActorHandler.create(Entities.VIEWER, ViewerActor::new).provides(BaseResources.VIEWER),
        ActorHandler.create(Entities.MARKERS, MarkerActor::new).provides(BaseResources.MARKERS),
        ActorHandler.create(Entities.ENTITY_OVERRIDE, EntityAppearanceActor::new),
        ActorHandler.create(Entities.BLOCK_OVERLAY, BlockOverlayActor::new).consumes(BaseResources.WORLD),
        new WorldTickHandler(),
        new SpectatorRegistryHandler(),
        new WorldFreezeHandler(),
        new SpectatorWorldSelectionHandler(),
        new DefaultContextSpectatorHandler(),
        new SpectatorTrackerFlushHandler(),
        new SpectatorProtectionHandler(),
        new SpectatorVoidHandler(),
        new SpectatorIsolationHandler()
        );
    }

    public static List<SceneHandler> controls() {
        return List.of(new ReplayControlsHandler());
    }

    public static List<SceneHandler> navigation() {
        return List.of(new SpectatorNavigationHandler());
    }

    private DefaultHandlers() {
    }

}
