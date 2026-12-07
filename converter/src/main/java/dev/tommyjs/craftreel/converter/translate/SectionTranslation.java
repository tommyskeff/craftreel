package dev.tommyjs.craftreel.converter.translate;

import dev.tommyjs.craftreel.converter.data.DataConverter;
import dev.tommyjs.craftreel.protocol.CraftReelProtocol;
import dev.tommyjs.craftreel.protocol.chunk.ChunkSectionBlockEntities;
import dev.tommyjs.craftreel.protocol.chunk.ChunkSectionBlockEntityDelta;
import dev.tommyjs.craftreel.protocol.chunk.ChunkSectionContent;
import dev.tommyjs.craftreel.protocol.chunk.ChunkSectionContentDelta;
import dev.tommyjs.craftreel.protocol.chunk.ChunkSectionMeta;
import dev.tommyjs.reel.replay.update.EntityUpdate;
import dev.tommyjs.reel.replay.update.TrackUpdate;
import dev.tommyjs.reel.track.TrackHandle;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

public final class SectionTranslation extends EntityTranslation {

    private int[] sourceStates;
    private Map<Integer, byte[]> sourceEntities = new HashMap<>();
    private int[] targetStates;
    private Map<Integer, byte[]> targetEntities;
    private int[] convertedStates;
    private Map<Integer, byte[]> convertedEntities = new HashMap<>();

    public SectionTranslation(@NotNull TranslationContext context) {
        super(context, CraftReelProtocol.Entities.CHUNK_SECTION);
    }

    @Override
    protected void translate(@NotNull EntityUpdate update) {
        for (TrackUpdate<ChunkSectionMeta, Void> step : updates(update, CraftReelProtocol.Tracks.CHUNK_SECTION_META)) {
            if (step instanceof TrackUpdate.Snapshot<ChunkSectionMeta, Void> snapshot
                && !context.target().hasSection(snapshot.state().y())) {
                context.report().warn("dropped a chunk section at section y " + snapshot.state().y() + " that "
                    + context.target().displayName() + " cannot hold");
                drop();
                return;
            }
            copy(CraftReelProtocol.Tracks.CHUNK_SECTION_META, step);
        }
        List<ChunkSectionContentDelta> contentChanges = new ArrayList<>();
        TreeSet<Integer> entityChanges = new TreeSet<>();
        boolean contentSnapshot = readContent(update, contentChanges);
        boolean entitiesSnapshot = readEntities(update, entityChanges);
        for (TrackHandle<?, ?> track : update.getTracks()) {
            if (!track.equals(CraftReelProtocol.Tracks.CHUNK_SECTION_META)
                && !track.equals(CraftReelProtocol.Tracks.CHUNK_SECTION_CONTENT)
                && !track.equals(CraftReelProtocol.Tracks.CHUNK_SECTION_BLOCK_ENTITIES)) {
                copyTrack(update, track);
            }
        }
        if (sourceStates == null) {
            return;
        }
        if (contentSnapshot || entitiesSnapshot || targetStates == null) {
            for (ChunkSectionContentDelta change : contentChanges) {
                for (ChunkSectionContentDelta.BlockDelta block : blocks(change)) {
                    sourceStates[ChunkSectionContent.index(block.x(), block.y(), block.z())] = block.after();
                }
            }
            recordAll(contentSnapshot, entitiesSnapshot);
        } else {
            recordChanges(contentChanges, entityChanges);
        }
    }

    private boolean readContent(EntityUpdate update, List<ChunkSectionContentDelta> changes) {
        boolean snapshot = false;
        for (TrackUpdate<ChunkSectionContent, ChunkSectionContentDelta> step
            : updates(update, CraftReelProtocol.Tracks.CHUNK_SECTION_CONTENT)) {
            switch (step) {
                case TrackUpdate.Snapshot<ChunkSectionContent, ChunkSectionContentDelta> state -> {
                    sourceStates = state.state().states().clone();
                    changes.clear();
                    snapshot = true;
                }
                case TrackUpdate.Delta<ChunkSectionContent, ChunkSectionContentDelta> delta -> changes.add(delta.delta());
                case TrackUpdate.Event<ChunkSectionContent, ChunkSectionContentDelta> ignored -> {
                }
            }
        }
        return snapshot;
    }

    private boolean readEntities(EntityUpdate update, TreeSet<Integer> changed) {
        boolean snapshot = false;
        for (TrackUpdate<ChunkSectionBlockEntities, ChunkSectionBlockEntityDelta> step
            : updates(update, CraftReelProtocol.Tracks.CHUNK_SECTION_BLOCK_ENTITIES)) {
            switch (step) {
                case TrackUpdate.Snapshot<ChunkSectionBlockEntities, ChunkSectionBlockEntityDelta> state -> {
                    sourceEntities = new HashMap<>(state.state().entries());
                    snapshot = true;
                }
                case TrackUpdate.Delta<ChunkSectionBlockEntities, ChunkSectionBlockEntityDelta> delta -> {
                    ChunkSectionBlockEntityDelta change = delta.delta();
                    if (change.after() == null) {
                        sourceEntities.remove(change.index());
                    } else {
                        sourceEntities.put(change.index(), change.after());
                    }
                    changed.add(change.index());
                }
                case TrackUpdate.Event<ChunkSectionBlockEntities, ChunkSectionBlockEntityDelta> ignored -> {
                }
            }
        }
        return snapshot;
    }

    private void recordAll(boolean contentSnapshot, boolean entitiesSnapshot) {
        int[] states = new int[ChunkSectionContent.SECTION_SIZE];
        Map<Integer, byte[]> entities = new HashMap<>();
        for (int index = 0; index < states.length; index++) {
            byte[] sourceEntity = sourceEntities.get(index);
            DataConverter converter = converter(index, sourceEntity);
            states[index] = converter.blockState(sourceStates[index], sourceEntity);
            byte[] entity = converter.blockEntity(sourceStates[index], states[index], sourceEntity);
            if (entity != null) {
                entities.put(index, entity);
            }
        }
        if (contentSnapshot || targetStates == null || !Arrays.equals(states, targetStates)) {
            target().recordState(CraftReelProtocol.Tracks.CHUNK_SECTION_CONTENT, new ChunkSectionContent(states.clone()));
        }
        if (entitiesSnapshot || targetEntities == null || !sameEntities(entities, targetEntities)) {
            target().recordState(CraftReelProtocol.Tracks.CHUNK_SECTION_BLOCK_ENTITIES,
                new ChunkSectionBlockEntities(entities));
        }
        targetStates = states;
        targetEntities = entities;
        convertedStates = sourceStates.clone();
        convertedEntities = new HashMap<>(sourceEntities);
    }

    private DataConverter converter(int index, byte[] sourceEntity) {
        boolean unchanged = convertedStates != null && convertedStates[index] == sourceStates[index]
            && Arrays.equals(convertedEntities.get(index), sourceEntity);
        return unchanged ? context.converter().quiet() : context.converter();
    }

    private void recordChanges(List<ChunkSectionContentDelta> contentChanges, TreeSet<Integer> entityChanges) {
        TreeSet<Integer> touched = new TreeSet<>(entityChanges);
        for (ChunkSectionContentDelta change : contentChanges) {
            List<ChunkSectionContentDelta.BlockDelta> blocks = new ArrayList<>();
            for (ChunkSectionContentDelta.BlockDelta block : blocks(change)) {
                int index = ChunkSectionContent.index(block.x(), block.y(), block.z());
                sourceStates[index] = block.after();
                touched.add(index);
                int state = convertState(index);
                blocks.add(new ChunkSectionContentDelta.BlockDelta(block.x(), block.y(), block.z(), targetStates[index],
                    state));
                targetStates[index] = state;
            }
            recordBlocks(blocks, change instanceof ChunkSectionContentDelta.MultiBlockDelta);
        }
        List<ChunkSectionContentDelta.BlockDelta> refined = new ArrayList<>();
        for (int index : entityChanges) {
            int state = convertState(index);
            if (state != targetStates[index]) {
                refined.add(new ChunkSectionContentDelta.BlockDelta(index & 15, index >> 8 & 15, index >> 4 & 15,
                    targetStates[index], state));
                targetStates[index] = state;
            }
        }
        recordBlocks(refined, refined.size() > 1);
        for (int index : touched) {
            byte[] sourceEntity = sourceEntities.get(index);
            byte[] entity = context.converter().blockEntity(sourceStates[index], targetStates[index], sourceEntity);
            convertedStates[index] = sourceStates[index];
            if (sourceEntity == null) {
                convertedEntities.remove(index);
            } else {
                convertedEntities.put(index, sourceEntity);
            }
            byte[] before = targetEntities.get(index);
            if (Arrays.equals(before, entity)) {
                continue;
            }
            target().recordDelta(CraftReelProtocol.Tracks.CHUNK_SECTION_BLOCK_ENTITIES,
                new ChunkSectionBlockEntityDelta(index, before, entity));
            if (entity == null) {
                targetEntities.remove(index);
            } else {
                targetEntities.put(index, entity);
            }
        }
    }

    private int convertState(int index) {
        return context.converter().blockState(sourceStates[index], sourceEntities.get(index));
    }

    private void recordBlocks(List<ChunkSectionContentDelta.BlockDelta> blocks, boolean multiple) {
        if (blocks.isEmpty()) {
            return;
        }
        if (multiple) {
            target().recordDelta(CraftReelProtocol.Tracks.CHUNK_SECTION_CONTENT,
                new ChunkSectionContentDelta.MultiBlockDelta(blocks.toArray(ChunkSectionContentDelta.BlockDelta[]::new)));
        } else {
            for (ChunkSectionContentDelta.BlockDelta block : blocks) {
                target().recordDelta(CraftReelProtocol.Tracks.CHUNK_SECTION_CONTENT, block);
            }
        }
    }

    private static List<ChunkSectionContentDelta.BlockDelta> blocks(ChunkSectionContentDelta delta) {
        return switch (delta) {
            case ChunkSectionContentDelta.BlockDelta block -> List.of(block);
            case ChunkSectionContentDelta.MultiBlockDelta multiple -> Arrays.asList(multiple.blocks());
        };
    }

    private static boolean sameEntities(Map<Integer, byte[]> first, Map<Integer, byte[]> second) {
        if (!first.keySet().equals(second.keySet())) {
            return false;
        }
        for (Map.Entry<Integer, byte[]> entry : first.entrySet()) {
            if (!Arrays.equals(entry.getValue(), second.get(entry.getKey()))) {
                return false;
            }
        }
        return true;
    }

}
