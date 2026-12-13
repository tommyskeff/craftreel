package dev.tommyjs.craftreel.protocol;

import dev.tommyjs.craftreel.protocol.block.BlockBreakProgress;
import dev.tommyjs.craftreel.protocol.block.BlockBreakProgressCodec;
import dev.tommyjs.craftreel.protocol.block.BlockBreakProgressModel;
import dev.tommyjs.craftreel.protocol.block.BlockOverlayChange;
import dev.tommyjs.craftreel.protocol.block.BlockOverlayChangeCodec;
import dev.tommyjs.craftreel.protocol.block.BlockOverlayMeta;
import dev.tommyjs.craftreel.protocol.block.BlockOverlayMetaCodec;
import dev.tommyjs.craftreel.protocol.block.BlockOverlayMetaModel;
import dev.tommyjs.craftreel.protocol.block.BlockOverlays;
import dev.tommyjs.craftreel.protocol.block.BlockOverlaysModel;
import dev.tommyjs.craftreel.protocol.block.BlockOverlaysStateCodec;
import dev.tommyjs.craftreel.protocol.chat.ChatLine;
import dev.tommyjs.craftreel.protocol.chat.ChatLineCodec;
import dev.tommyjs.craftreel.protocol.chat.ChatLineModel;
import dev.tommyjs.craftreel.protocol.chunk.ChunkSectionBlockEntities;
import dev.tommyjs.craftreel.protocol.chunk.ChunkSectionBlockEntitiesModel;
import dev.tommyjs.craftreel.protocol.chunk.ChunkSectionBlockEntitiesStateCodec;
import dev.tommyjs.craftreel.protocol.chunk.ChunkSectionBlockEntityDelta;
import dev.tommyjs.craftreel.protocol.chunk.ChunkSectionBlockEntityDeltaCodec;
import dev.tommyjs.craftreel.protocol.chunk.ChunkSectionContent;
import dev.tommyjs.craftreel.protocol.chunk.ChunkSectionContentDelta;
import dev.tommyjs.craftreel.protocol.chunk.ChunkSectionContentDeltaCodec;
import dev.tommyjs.craftreel.protocol.chunk.ChunkSectionContentModel;
import dev.tommyjs.craftreel.protocol.chunk.ChunkSectionContentStateCodec;
import dev.tommyjs.craftreel.protocol.chunk.ChunkSectionMeta;
import dev.tommyjs.craftreel.protocol.chunk.ChunkSectionMetaCodec;
import dev.tommyjs.craftreel.protocol.chunk.ChunkSectionMetaModel;
import dev.tommyjs.craftreel.protocol.entity.*;
import dev.tommyjs.craftreel.protocol.entity.EntityAppearance;
import dev.tommyjs.craftreel.protocol.entity.EntityAppearanceCodec;
import dev.tommyjs.craftreel.protocol.entity.EntityAppearanceModel;
import dev.tommyjs.craftreel.protocol.entity.EntityOverrideTarget;
import dev.tommyjs.craftreel.protocol.entity.EntityOverrideTargetCodec;
import dev.tommyjs.craftreel.protocol.entity.EntityOverrideTargetModel;
import dev.tommyjs.craftreel.protocol.marker.Marker;
import dev.tommyjs.craftreel.protocol.marker.MarkerCodec;
import dev.tommyjs.craftreel.protocol.marker.MarkerList;
import dev.tommyjs.craftreel.protocol.marker.MarkerListCodec;
import dev.tommyjs.craftreel.protocol.marker.MarkerListModel;
import dev.tommyjs.craftreel.protocol.marker.MarkerModel;
import dev.tommyjs.craftreel.protocol.marker.MarkersMeta;
import dev.tommyjs.craftreel.protocol.marker.MarkersMetaCodec;
import dev.tommyjs.craftreel.protocol.marker.MarkersMetaModel;
import dev.tommyjs.craftreel.protocol.recording.RecordingMeta;
import dev.tommyjs.craftreel.protocol.recording.RecordingMetaCodec;
import dev.tommyjs.craftreel.protocol.recording.RecordingMetaModel;
import dev.tommyjs.craftreel.protocol.scoreboard.ObjectiveInfo;
import dev.tommyjs.craftreel.protocol.scoreboard.ObjectiveInfoCodec;
import dev.tommyjs.craftreel.protocol.scoreboard.ObjectiveInfoModel;
import dev.tommyjs.craftreel.protocol.scoreboard.ObjectiveMeta;
import dev.tommyjs.craftreel.protocol.scoreboard.ObjectiveMetaCodec;
import dev.tommyjs.craftreel.protocol.scoreboard.ObjectiveMetaModel;
import dev.tommyjs.craftreel.protocol.scoreboard.ObjectiveScoreDelta;
import dev.tommyjs.craftreel.protocol.scoreboard.ObjectiveScoreDeltaCodec;
import dev.tommyjs.craftreel.protocol.scoreboard.ObjectiveScores;
import dev.tommyjs.craftreel.protocol.scoreboard.ObjectiveScoresCodec;
import dev.tommyjs.craftreel.protocol.scoreboard.ObjectiveScoresModel;
import dev.tommyjs.craftreel.protocol.scoreboard.ScoreboardMeta;
import dev.tommyjs.craftreel.protocol.scoreboard.ScoreboardMetaCodec;
import dev.tommyjs.craftreel.protocol.scoreboard.ScoreboardMetaModel;
import dev.tommyjs.craftreel.protocol.sidebar.SidebarDelta;
import dev.tommyjs.craftreel.protocol.sidebar.SidebarDeltaCodec;
import dev.tommyjs.craftreel.protocol.sidebar.SidebarMeta;
import dev.tommyjs.craftreel.protocol.sidebar.SidebarMetaCodec;
import dev.tommyjs.craftreel.protocol.sidebar.SidebarMetaModel;
import dev.tommyjs.craftreel.protocol.sidebar.SidebarModel;
import dev.tommyjs.craftreel.protocol.sidebar.SidebarState;
import dev.tommyjs.craftreel.protocol.sidebar.SidebarStateCodec;
import dev.tommyjs.craftreel.protocol.tab.TabEntryMeta;
import dev.tommyjs.craftreel.protocol.tab.TabEntryMetaCodec;
import dev.tommyjs.craftreel.protocol.tab.TabEntryMetaModel;
import dev.tommyjs.craftreel.protocol.tab.TabEntryState;
import dev.tommyjs.craftreel.protocol.tab.TabEntryStateCodec;
import dev.tommyjs.craftreel.protocol.tab.TabEntryStateModel;
import dev.tommyjs.craftreel.protocol.tab.TabHeader;
import dev.tommyjs.craftreel.protocol.tab.TabHeaderCodec;
import dev.tommyjs.craftreel.protocol.tab.TabHeaderMeta;
import dev.tommyjs.craftreel.protocol.tab.TabHeaderMetaCodec;
import dev.tommyjs.craftreel.protocol.tab.TabHeaderMetaModel;
import dev.tommyjs.craftreel.protocol.tab.TabHeaderModel;
import dev.tommyjs.craftreel.protocol.tab.TabListMeta;
import dev.tommyjs.craftreel.protocol.tab.TabListMetaCodec;
import dev.tommyjs.craftreel.protocol.tab.TabListMetaModel;
import dev.tommyjs.craftreel.protocol.team.TeamInfo;
import dev.tommyjs.craftreel.protocol.team.TeamInfoCodec;
import dev.tommyjs.craftreel.protocol.team.TeamInfoModel;
import dev.tommyjs.craftreel.protocol.team.TeamMembers;
import dev.tommyjs.craftreel.protocol.team.TeamMembersCodec;
import dev.tommyjs.craftreel.protocol.team.TeamMembersDelta;
import dev.tommyjs.craftreel.protocol.team.TeamMembersDeltaCodec;
import dev.tommyjs.craftreel.protocol.team.TeamMembersModel;
import dev.tommyjs.craftreel.protocol.team.TeamMeta;
import dev.tommyjs.craftreel.protocol.team.TeamMetaCodec;
import dev.tommyjs.craftreel.protocol.team.TeamMetaModel;
import dev.tommyjs.craftreel.protocol.team.TeamsMeta;
import dev.tommyjs.craftreel.protocol.team.TeamsMetaCodec;
import dev.tommyjs.craftreel.protocol.team.TeamsMetaModel;
import dev.tommyjs.craftreel.protocol.text.TextContext;
import dev.tommyjs.craftreel.protocol.text.TextContextCodec;
import dev.tommyjs.craftreel.protocol.text.TextContextModel;
import dev.tommyjs.craftreel.protocol.title.Title;
import dev.tommyjs.craftreel.protocol.title.TitleCodec;
import dev.tommyjs.craftreel.protocol.title.TitleModel;
import dev.tommyjs.craftreel.protocol.title.TitleUpdate;
import dev.tommyjs.craftreel.protocol.title.TitleUpdateCodec;
import dev.tommyjs.craftreel.protocol.title.TitleUpdateModel;
import dev.tommyjs.craftreel.protocol.viewer.ActionBar;
import dev.tommyjs.craftreel.protocol.viewer.ActionBarCodec;
import dev.tommyjs.craftreel.protocol.viewer.ActionBarModel;
import dev.tommyjs.craftreel.protocol.viewer.BossBarState;
import dev.tommyjs.craftreel.protocol.viewer.BossBarStateCodec;
import dev.tommyjs.craftreel.protocol.viewer.BossBarStateModel;
import dev.tommyjs.craftreel.protocol.viewer.ViewerEnvironment;
import dev.tommyjs.craftreel.protocol.viewer.ViewerEnvironmentCodec;
import dev.tommyjs.craftreel.protocol.viewer.ViewerEnvironmentModel;
import dev.tommyjs.craftreel.protocol.viewer.ViewerMeta;
import dev.tommyjs.craftreel.protocol.viewer.ViewerMetaCodec;
import dev.tommyjs.craftreel.protocol.viewer.ViewerMetaModel;
import dev.tommyjs.craftreel.protocol.viewer.ViewerSound;
import dev.tommyjs.craftreel.protocol.viewer.ViewerSoundCodec;
import dev.tommyjs.craftreel.protocol.viewer.ViewerSoundModel;
import dev.tommyjs.craftreel.protocol.world.EnvironmentState;
import dev.tommyjs.craftreel.protocol.world.EnvironmentStateCodec;
import dev.tommyjs.craftreel.protocol.world.EnvironmentStateModel;
import dev.tommyjs.craftreel.protocol.world.ExplosionEvent;
import dev.tommyjs.craftreel.protocol.world.ExplosionEventCodec;
import dev.tommyjs.craftreel.protocol.world.ExplosionEventModel;
import dev.tommyjs.craftreel.protocol.world.ParticleEvent;
import dev.tommyjs.craftreel.protocol.world.ParticleEventCodec;
import dev.tommyjs.craftreel.protocol.world.ParticleEventModel;
import dev.tommyjs.craftreel.protocol.world.SoundEvent;
import dev.tommyjs.craftreel.protocol.world.SoundEventCodec;
import dev.tommyjs.craftreel.protocol.world.SoundEventModel;
import dev.tommyjs.craftreel.protocol.world.WorldBorderState;
import dev.tommyjs.craftreel.protocol.world.WorldBorderStateCodec;
import dev.tommyjs.craftreel.protocol.world.WorldBorderStateModel;
import dev.tommyjs.craftreel.protocol.world.WorldEvent;
import dev.tommyjs.craftreel.protocol.world.WorldEventCodec;
import dev.tommyjs.craftreel.protocol.world.WorldEventModel;
import dev.tommyjs.craftreel.protocol.world.WorldMeta;
import dev.tommyjs.craftreel.protocol.world.WorldMetaCodec;
import dev.tommyjs.craftreel.protocol.world.WorldMetaModel;
import dev.tommyjs.craftreel.util.Identifier;
import dev.tommyjs.reel.track.EntityTypeHandle;
import dev.tommyjs.reel.track.TrackHandle;
import dev.tommyjs.reel.track.TrackRegistry;

public final class CraftReelProtocol {

    public static final String NAMESPACE = "craftreel";

    private CraftReelProtocol() {
    }

    private static String namespaced(String category, String name) {
        return NAMESPACE + ":" + category + "/" + name;
    }

    private static String entity(String name) {
        return namespaced("entity", name);
    }

    private static String track(String name) {
        return namespaced("track", name);
    }

    public static final class Entities {

        public static final EntityTypeHandle RECORDING = EntityTypeHandle.of(entity("recording"));
        public static final EntityTypeHandle WORLD = EntityTypeHandle.of(entity("world"));
        public static final EntityTypeHandle CHUNK_SECTION = EntityTypeHandle.of(entity("chunk_section"));
        public static final EntityTypeHandle TEXT = EntityTypeHandle.of(entity("text"));
        public static final EntityTypeHandle SIDEBAR = EntityTypeHandle.of(entity("sidebar"));
        public static final EntityTypeHandle TAB_HEADER = EntityTypeHandle.of(entity("tab_header"));
        public static final EntityTypeHandle TAB_LIST = EntityTypeHandle.of(entity("tab_list"));
        public static final EntityTypeHandle TAB_ENTRY = EntityTypeHandle.of(entity("tab_entry"));
        public static final EntityTypeHandle SCOREBOARD = EntityTypeHandle.of(entity("scoreboard"));
        public static final EntityTypeHandle OBJECTIVE = EntityTypeHandle.of(entity("objective"));
        public static final EntityTypeHandle TEAMS = EntityTypeHandle.of(entity("teams"));
        public static final EntityTypeHandle TEAM = EntityTypeHandle.of(entity("team"));
        public static final EntityTypeHandle ENTITY = EntityTypeHandle.of(entity("entity"));
        public static final EntityTypeHandle PLAYER = EntityTypeHandle.of(entity("player"));
        public static final EntityTypeHandle VIEWER = EntityTypeHandle.of(entity("viewer"));
        public static final EntityTypeHandle MARKERS = EntityTypeHandle.of(entity("markers"));
        public static final EntityTypeHandle ENTITY_OVERRIDE = EntityTypeHandle.of(entity("entity_override"));
        public static final EntityTypeHandle BLOCK_OVERLAY = EntityTypeHandle.of(entity("block_overlay"));

        private Entities() {
        }

    }

    public static final class Tracks {

        public static final TrackHandle<RecordingMeta, Void> RECORDING_META =
            TrackHandle.of(track("recording_meta"), RecordingMeta.class, Void.class);
        public static final TrackHandle<WorldMeta, Void> WORLD_META =
            TrackHandle.of(track("world_meta"), WorldMeta.class, Void.class);

        public static final TrackHandle<EnvironmentState, Void> WORLD_ENVIRONMENT =
            TrackHandle.of(track("world_environment"), EnvironmentState.class, Void.class);

        public static final TrackHandle<WorldBorderState, Void> WORLD_BORDER =
            TrackHandle.of(track("world_border"), WorldBorderState.class, Void.class);

        public static final TrackHandle<ChunkSectionMeta, Void> CHUNK_SECTION_META =
            TrackHandle.of(track("chunk_section_meta"), ChunkSectionMeta.class, Void.class);

        public static final TrackHandle<ChunkSectionContent, ChunkSectionContentDelta> CHUNK_SECTION_CONTENT =
            TrackHandle.of(track("chunk_section_content"), ChunkSectionContent.class, ChunkSectionContentDelta.class);

        public static final TrackHandle<ChunkSectionBlockEntities, ChunkSectionBlockEntityDelta> CHUNK_SECTION_BLOCK_ENTITIES =
            TrackHandle.of(track("chunk_section_block_entities"), ChunkSectionBlockEntities.class, ChunkSectionBlockEntityDelta.class);

        public static final TrackHandle<TextContext, Void> TEXT_META =
            TrackHandle.of(track("text_meta"), TextContext.class, Void.class);

        public static final TrackHandle<SidebarMeta, Void> SIDEBAR_META =
            TrackHandle.of(track("sidebar_meta"), SidebarMeta.class, Void.class);

        public static final TrackHandle<SidebarState, SidebarDelta> SIDEBAR =
            TrackHandle.of(track("sidebar"), SidebarState.class, SidebarDelta.class);

        public static final TrackHandle<TabHeaderMeta, Void> TAB_HEADER_META =
            TrackHandle.of(track("tab_header_meta"), TabHeaderMeta.class, Void.class);

        public static final TrackHandle<TabHeader, Void> TAB_HEADER =
            TrackHandle.of(track("tab_header"), TabHeader.class, Void.class);

        public static final TrackHandle<TabListMeta, Void> TAB_LIST_META =
            TrackHandle.of(track("tab_list_meta"), TabListMeta.class, Void.class);

        public static final TrackHandle<TabEntryMeta, Void> TAB_ENTRY_META =
            TrackHandle.of(track("tab_entry_meta"), TabEntryMeta.class, Void.class);

        public static final TrackHandle<TabEntryState, Void> TAB_ENTRY_STATE =
            TrackHandle.of(track("tab_entry_state"), TabEntryState.class, Void.class);

        public static final TrackHandle<ScoreboardMeta, Void> SCOREBOARD_META =
            TrackHandle.of(track("scoreboard_meta"), ScoreboardMeta.class, Void.class);

        public static final TrackHandle<ObjectiveMeta, Void> OBJECTIVE_META =
            TrackHandle.of(track("objective_meta"), ObjectiveMeta.class, Void.class);

        public static final TrackHandle<ObjectiveInfo, Void> OBJECTIVE_INFO =
            TrackHandle.of(track("objective_info"), ObjectiveInfo.class, Void.class);

        public static final TrackHandle<ObjectiveScores, ObjectiveScoreDelta> OBJECTIVE_SCORES =
            TrackHandle.of(track("objective_scores"), ObjectiveScores.class, ObjectiveScoreDelta.class);

        public static final TrackHandle<TeamsMeta, Void> TEAMS_META =
            TrackHandle.of(track("teams_meta"), TeamsMeta.class, Void.class);

        public static final TrackHandle<TeamMeta, Void> TEAM_META =
            TrackHandle.of(track("team_meta"), TeamMeta.class, Void.class);

        public static final TrackHandle<TeamInfo, Void> TEAM_INFO =
            TrackHandle.of(track("team_info"), TeamInfo.class, Void.class);

        public static final TrackHandle<TeamMembers, TeamMembersDelta> TEAM_MEMBERS =
            TrackHandle.of(track("team_members"), TeamMembers.class, TeamMembersDelta.class);

        public static final TrackHandle<EntityMeta, Void> ENTITY_META =
            TrackHandle.of(track("entity_meta"), EntityMeta.class, Void.class);

        public static final TrackHandle<PlayerMeta, Void> PLAYER_META =
            TrackHandle.of(track("player_meta"), PlayerMeta.class, Void.class);

        public static final TrackHandle<EntityPose, EntityPoseDelta> ENTITY_POSE =
            TrackHandle.of(track("entity_pose"), EntityPose.class, EntityPoseDelta.class);

        public static final TrackHandle<EntityMetadata, EntityMetadataDelta> ENTITY_METADATA =
            TrackHandle.of(track("entity_metadata"), EntityMetadata.class, EntityMetadataDelta.class);

        public static final TrackHandle<EntityEquipment, EntityEquipmentDelta> ENTITY_EQUIPMENT =
            TrackHandle.of(track("entity_equipment"), EntityEquipment.class, EntityEquipmentDelta.class);

        public static final TrackHandle<Void, EntityAnimationType> ENTITY_ANIMATION =
            TrackHandle.of(track("entity_animation"), Void.class, EntityAnimationType.class);

        public static final TrackHandle<Void, EntityVelocity> ENTITY_VELOCITY =
            TrackHandle.of(track("entity_velocity"), Void.class, EntityVelocity.class);

        public static final TrackHandle<Void, EntityCollect> ENTITY_COLLECT =
            TrackHandle.of(track("entity_collect"), Void.class, EntityCollect.class);

        public static final TrackHandle<EntityPresence, Void> ENTITY_PRESENCE =
            TrackHandle.of(track("entity_presence"), EntityPresence.class, Void.class);

        public static final TrackHandle<EntityPotionEffectState, Void> ENTITY_POTION =
            TrackHandle.of(track("entity_potion"), EntityPotionEffectState.class, Void.class);

        public static final TrackHandle<Void, SoundEvent> SOUND =
            TrackHandle.of(track("sound"), Void.class, SoundEvent.class);

        public static final TrackHandle<Void, ParticleEvent> PARTICLE =
            TrackHandle.of(track("particle"), Void.class, ParticleEvent.class);

        public static final TrackHandle<Void, ExplosionEvent> EXPLOSION =
            TrackHandle.of(track("explosion"), Void.class, ExplosionEvent.class);

        public static final TrackHandle<Void, WorldEvent> WORLD_EVENT =
            TrackHandle.of(track("world_event"), Void.class, WorldEvent.class);

        public static final TrackHandle<Void, BlockBreakProgress> BLOCK_BREAK =
            TrackHandle.of(track("block_break"), Void.class, BlockBreakProgress.class);

        public static final TrackHandle<Void, ChatLine> CHAT_MESSAGE =
            TrackHandle.of(track("chat_message"), Void.class, ChatLine.class);

        public static final TrackHandle<Void, Title> TITLE =
            TrackHandle.of(track("title"), Void.class, Title.class);

        public static final TrackHandle<Void, TitleUpdate> TITLE_UPDATE =
            TrackHandle.of(track("title_update"), Void.class, TitleUpdate.class);

        public static final TrackHandle<ViewerMeta, Void> VIEWER_META =
            TrackHandle.of(track("viewer_meta"), ViewerMeta.class, Void.class);

        public static final TrackHandle<BossBarState, Void> BOSS_BAR =
            TrackHandle.of(track("boss_bar"), BossBarState.class, Void.class);

        public static final TrackHandle<Void, ActionBar> ACTION_BAR =
            TrackHandle.of(track("action_bar"), Void.class, ActionBar.class);

        public static final TrackHandle<ViewerEnvironment, Void> VIEWER_ENVIRONMENT =
            TrackHandle.of(track("viewer_environment"), ViewerEnvironment.class, Void.class);

        public static final TrackHandle<Void, ViewerSound> VIEWER_SOUND =
            TrackHandle.of(track("viewer_sound"), Void.class, ViewerSound.class);

        public static final TrackHandle<MarkersMeta, Void> MARKERS_META =
            TrackHandle.of(track("markers_meta"), MarkersMeta.class, Void.class);

        public static final TrackHandle<Void, Marker> MARKER =
            TrackHandle.of(track("marker"), Void.class, Marker.class);

        public static final TrackHandle<MarkerList, Void> MARKER_LIST =
            TrackHandle.of(track("marker_list"), MarkerList.class, Void.class);

        public static final TrackHandle<EntityOverrideTarget, Void> ENTITY_OVERRIDE_TARGET =
            TrackHandle.of(track("entity_override_target"), EntityOverrideTarget.class, Void.class);

        public static final TrackHandle<EntityAppearance, Void> ENTITY_APPEARANCE =
            TrackHandle.of(track("entity_appearance"), EntityAppearance.class, Void.class);

        public static final TrackHandle<BlockOverlayMeta, Void> BLOCK_OVERLAY_META =
            TrackHandle.of(track("block_overlay_meta"), BlockOverlayMeta.class, Void.class);

        public static final TrackHandle<BlockOverlays, BlockOverlayChange> BLOCK_OVERLAYS =
            TrackHandle.of(track("block_overlays"), BlockOverlays.class, BlockOverlayChange.class);

        private Tracks() {
        }

    }

    public static final class Defaults {

        public static final Identifier TEXT = Identifier.of(NAMESPACE, "text/default");
        public static final Identifier SIDEBAR = Identifier.of(NAMESPACE, "sidebar/default");
        public static final Identifier TAB_HEADER = Identifier.of(NAMESPACE, "tab/default");
        public static final Identifier TAB_LIST = Identifier.of(NAMESPACE, "tab/list");
        public static final Identifier SCOREBOARD = Identifier.of(NAMESPACE, "scoreboard/default");
        public static final Identifier TEAM = Identifier.of(NAMESPACE, "team/default");
        public static final Identifier VIEWER = Identifier.of(NAMESPACE, "viewer/default");
        public static final Identifier MARKERS = Identifier.of(NAMESPACE, "markers/default");

        private Defaults() {
        }

    }

    public static TrackRegistry.Builder defaultTrackRegistry() {
        return TrackRegistry.builder()
            .register(Tracks.RECORDING_META, new RecordingMetaModel(), new RecordingMetaCodec())
            .register(Tracks.WORLD_META, new WorldMetaModel(), new WorldMetaCodec())
            .register(Tracks.CHUNK_SECTION_META, new ChunkSectionMetaModel(), new ChunkSectionMetaCodec())
            .register(Tracks.CHUNK_SECTION_CONTENT, new ChunkSectionContentModel(), new ChunkSectionContentStateCodec(), new ChunkSectionContentDeltaCodec())
            .register(Tracks.CHUNK_SECTION_BLOCK_ENTITIES, new ChunkSectionBlockEntitiesModel(), new ChunkSectionBlockEntitiesStateCodec(), new ChunkSectionBlockEntityDeltaCodec())
            .register(Tracks.TEXT_META, new TextContextModel(), new TextContextCodec())
            .register(Tracks.SIDEBAR_META, new SidebarMetaModel(), new SidebarMetaCodec())
            .register(Tracks.SIDEBAR, new SidebarModel(), new SidebarStateCodec(), new SidebarDeltaCodec())
            .register(Tracks.TAB_HEADER_META, new TabHeaderMetaModel(), new TabHeaderMetaCodec())
            .register(Tracks.TAB_HEADER, new TabHeaderModel(), new TabHeaderCodec())
            .register(Tracks.TAB_LIST_META, new TabListMetaModel(), new TabListMetaCodec())
            .register(Tracks.TAB_ENTRY_META, new TabEntryMetaModel(), new TabEntryMetaCodec())
            .register(Tracks.TAB_ENTRY_STATE, new TabEntryStateModel(), new TabEntryStateCodec())
            .register(Tracks.SCOREBOARD_META, new ScoreboardMetaModel(), new ScoreboardMetaCodec())
            .register(Tracks.OBJECTIVE_META, new ObjectiveMetaModel(), new ObjectiveMetaCodec())
            .register(Tracks.OBJECTIVE_INFO, new ObjectiveInfoModel(), new ObjectiveInfoCodec())
            .register(Tracks.OBJECTIVE_SCORES, new ObjectiveScoresModel(), new ObjectiveScoresCodec(), new ObjectiveScoreDeltaCodec())
            .register(Tracks.TEAMS_META, new TeamsMetaModel(), new TeamsMetaCodec())
            .register(Tracks.TEAM_META, new TeamMetaModel(), new TeamMetaCodec())
            .register(Tracks.TEAM_INFO, new TeamInfoModel(), new TeamInfoCodec())
            .register(Tracks.TEAM_MEMBERS, new TeamMembersModel(), new TeamMembersCodec(), new TeamMembersDeltaCodec())
            .register(Tracks.ENTITY_META, new EntityMetaModel(), new EntityMetaCodec())
            .register(Tracks.PLAYER_META, new PlayerMetaModel(), new PlayerMetaCodec())
            .register(Tracks.ENTITY_POSE, new EntityPoseModel(), new EntityPoseStateCodec(), new EntityPoseDeltaCodec())
            .register(Tracks.ENTITY_METADATA, new EntityMetadataModel(), new EntityMetadataStateCodec(), new EntityMetadataDeltaCodec())
            .register(Tracks.ENTITY_EQUIPMENT, new EntityEquipmentModel(), new EntityEquipmentStateCodec(), new EntityEquipmentDeltaCodec())
            .register(Tracks.ENTITY_ANIMATION, new EntityAnimationModel(), new EntityAnimationCodec())
            .register(Tracks.ENTITY_VELOCITY, new EntityVelocityModel(), new EntityVelocityCodec())
            .register(Tracks.ENTITY_COLLECT, new EntityCollectModel(), new EntityCollectCodec())
            .register(Tracks.ENTITY_PRESENCE, new EntityPresenceModel(), new EntityPresenceStateCodec())
            .register(Tracks.ENTITY_POTION, new EntityPotionEffectStateModel(), new EntityPotionEffectStateCodec())
            .register(Tracks.WORLD_ENVIRONMENT, new EnvironmentStateModel(), new EnvironmentStateCodec())
            .register(Tracks.WORLD_BORDER, new WorldBorderStateModel(), new WorldBorderStateCodec())
            .register(Tracks.SOUND, new SoundEventModel(), new SoundEventCodec())
            .register(Tracks.PARTICLE, new ParticleEventModel(), new ParticleEventCodec())
            .register(Tracks.EXPLOSION, new ExplosionEventModel(), new ExplosionEventCodec())
            .register(Tracks.WORLD_EVENT, new WorldEventModel(), new WorldEventCodec())
            .register(Tracks.BLOCK_BREAK, new BlockBreakProgressModel(), new BlockBreakProgressCodec())
            .register(Tracks.CHAT_MESSAGE, new ChatLineModel(), new ChatLineCodec())
            .register(Tracks.TITLE, new TitleModel(), new TitleCodec())
            .register(Tracks.TITLE_UPDATE, new TitleUpdateModel(), new TitleUpdateCodec())
            .register(Tracks.VIEWER_META, new ViewerMetaModel(), new ViewerMetaCodec())
            .register(Tracks.BOSS_BAR, new BossBarStateModel(), new BossBarStateCodec())
            .register(Tracks.ACTION_BAR, new ActionBarModel(), new ActionBarCodec())
            .register(Tracks.VIEWER_ENVIRONMENT, new ViewerEnvironmentModel(), new ViewerEnvironmentCodec())
            .register(Tracks.VIEWER_SOUND, new ViewerSoundModel(), new ViewerSoundCodec())
            .register(Tracks.MARKERS_META, new MarkersMetaModel(), new MarkersMetaCodec())
            .register(Tracks.MARKER, new MarkerModel(), new MarkerCodec())
            .register(Tracks.MARKER_LIST, new MarkerListModel(), new MarkerListCodec())
            .register(Tracks.ENTITY_OVERRIDE_TARGET, new EntityOverrideTargetModel(), new EntityOverrideTargetCodec())
            .register(Tracks.ENTITY_APPEARANCE, new EntityAppearanceModel(), new EntityAppearanceCodec())
            .register(Tracks.BLOCK_OVERLAY_META, new BlockOverlayMetaModel(), new BlockOverlayMetaCodec())
            .register(Tracks.BLOCK_OVERLAYS, new BlockOverlaysModel(), new BlockOverlaysStateCodec(), new BlockOverlayChangeCodec());
    }

}
