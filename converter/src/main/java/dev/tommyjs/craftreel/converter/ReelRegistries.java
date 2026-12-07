package dev.tommyjs.craftreel.converter;

import dev.tommyjs.craftreel.converter.legacy.LegacyChunkSectionContentCodec;
import dev.tommyjs.craftreel.converter.legacy.LegacyChunkSectionContentDeltaCodec;
import dev.tommyjs.craftreel.converter.legacy.LegacyEntityEquipmentDeltaCodec;
import dev.tommyjs.craftreel.converter.legacy.LegacyEntityEquipmentStateCodec;
import dev.tommyjs.craftreel.converter.legacy.LegacyEntityMetadataDeltaCodec;
import dev.tommyjs.craftreel.converter.legacy.LegacyEntityMetadataStateCodec;
import dev.tommyjs.craftreel.converter.legacy.LegacyParticleEventCodec;
import dev.tommyjs.craftreel.protocol.CraftReelProtocol;
import dev.tommyjs.craftreel.protocol.chunk.ChunkSectionContentModel;
import dev.tommyjs.craftreel.protocol.entity.EntityEquipmentModel;
import dev.tommyjs.craftreel.protocol.entity.EntityMetadataModel;
import dev.tommyjs.craftreel.protocol.world.ParticleEventModel;
import dev.tommyjs.reel.track.RegisteredTrack;
import dev.tommyjs.reel.track.TrackHandle;
import dev.tommyjs.reel.track.TrackModel;
import dev.tommyjs.reel.track.TrackRegistry;
import dev.tommyjs.reel.track.codec.Codec;
import org.jetbrains.annotations.NotNull;

import java.util.Set;

public final class ReelRegistries {

    private static final int CODEC_VERSION = 1;
    private static final Set<String> CHANGED_TRACKS = Set.of(
        CraftReelProtocol.Tracks.CHUNK_SECTION_CONTENT.identifier(),
        CraftReelProtocol.Tracks.ENTITY_EQUIPMENT.identifier(),
        CraftReelProtocol.Tracks.ENTITY_METADATA.identifier(),
        CraftReelProtocol.Tracks.PARTICLE.identifier()
    );

    public static final ReelRegistries DEFAULT = new ReelRegistries(CraftReelProtocol.defaultTrackRegistry().build());

    private final TrackRegistry current;
    private final TrackRegistry legacy;

    private ReelRegistries(@NotNull TrackRegistry current) {
        this.current = current;
        this.legacy = buildLegacy(current);
    }

    public static @NotNull ReelRegistries with(@NotNull TrackRegistry tracks) {
        TrackRegistry defaults = DEFAULT.current;
        TrackRegistry.Builder builder = TrackRegistry.builder();
        for (String trackId : defaults.trackIds()) {
            copy(builder, defaults.get(trackId));
        }
        for (String trackId : tracks.trackIds()) {
            if (defaults.get(trackId) == null) {
                copy(builder, tracks.get(trackId));
            }
        }
        return new ReelRegistries(builder.build());
    }

    public @NotNull TrackRegistry current() {
        return current;
    }

    public @NotNull TrackRegistry legacy() {
        return legacy;
    }

    private static TrackRegistry buildLegacy(TrackRegistry registry) {
        TrackRegistry.Builder builder = TrackRegistry.builder();
        for (String trackId : registry.trackIds()) {
            if (CHANGED_TRACKS.contains(trackId) || trackId.equals(CraftReelProtocol.Tracks.RECORDING_META.identifier())) {
                continue;
            }
            copy(builder, registry.get(trackId));
        }
        return builder
            .register(CraftReelProtocol.Tracks.CHUNK_SECTION_CONTENT, CODEC_VERSION, new ChunkSectionContentModel(),
                new LegacyChunkSectionContentCodec(), new LegacyChunkSectionContentDeltaCodec())
            .register(CraftReelProtocol.Tracks.ENTITY_EQUIPMENT, CODEC_VERSION, new EntityEquipmentModel(),
                new LegacyEntityEquipmentStateCodec(), new LegacyEntityEquipmentDeltaCodec())
            .register(CraftReelProtocol.Tracks.ENTITY_METADATA, CODEC_VERSION, new EntityMetadataModel(),
                new LegacyEntityMetadataStateCodec(), new LegacyEntityMetadataDeltaCodec())
            .register(CraftReelProtocol.Tracks.PARTICLE, CODEC_VERSION, new ParticleEventModel(),
                new LegacyParticleEventCodec())
            .build();
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void copy(TrackRegistry.Builder builder, RegisteredTrack<?, ?> track) {
        RegisteredTrack raw = track;
        TrackHandle handle = raw.handle();
        TrackModel model = raw.model();
        Codec stateCodec = raw.stateCodec(CODEC_VERSION);
        Codec deltaCodec = raw.deltaCodec(CODEC_VERSION);
        builder.register(handle, CODEC_VERSION, model, stateCodec, deltaCodec);
    }

}
