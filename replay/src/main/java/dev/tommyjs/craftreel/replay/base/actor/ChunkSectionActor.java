package dev.tommyjs.craftreel.replay.base.actor;

import dev.tommyjs.craftreel.protocol.CraftReelProtocol;
import dev.tommyjs.craftreel.protocol.chunk.ChunkSectionBlockEntityDelta;
import dev.tommyjs.craftreel.protocol.chunk.ChunkSectionContent;
import dev.tommyjs.craftreel.protocol.chunk.ChunkSectionContentDelta;
import dev.tommyjs.craftreel.replay.base.BaseResources;
import dev.tommyjs.craftreel.replay.reference.WorldContext;
import dev.tommyjs.reel.scene.AbstractActor;

import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class ChunkSectionActor extends AbstractActor {

    private static final int WHOLE_SUBCHUNK_THRESHOLD = 64;

    private final Set<Integer> blockEntities = new HashSet<>();

    private WorldContext owner;
    private int sectionX, sectionY, sectionZ;
    private int originX, originY, originZ;

    @Override
    protected void configure() {
        onCreate(CraftReelProtocol.Tracks.CHUNK_SECTION_META, meta -> {
            owner = scene.getResourceManager().require(BaseResources.WORLD, meta.worldId());
            sectionX = meta.x();
            sectionY = meta.y();
            sectionZ = meta.z();
            originX = sectionX << 4;
            originY = sectionY << 4;
            originZ = sectionZ << 4;
        });

        onChange(CraftReelProtocol.Tracks.CHUNK_SECTION_CONTENT, batch -> {
            int blocks = batch.reset() ? Integer.MAX_VALUE : countBlocks(batch.deltas());
            if (blocks >= WHOLE_SUBCHUNK_THRESHOLD) {
                owner.world().setSection(sectionX, sectionY, sectionZ, batch.state().states());
            } else {
                for (ChunkSectionContentDelta delta : batch.deltas()) {
                    applyDelta(delta);
                }
            }
        });

        onChange(CraftReelProtocol.Tracks.CHUNK_SECTION_BLOCK_ENTITIES, batch -> {
            Set<Integer> changed = new LinkedHashSet<>();
            if (batch.reset()) {
                changed.addAll(blockEntities);
                changed.addAll(batch.state().entries().keySet());
            } else {
                for (ChunkSectionBlockEntityDelta delta : batch.deltas()) {
                    changed.add(delta.index());
                }
            }

            for (int index : changed) {
                int x = originX + (index & 15);
                int y = originY + ((index >> 8) & 15);
                int z = originZ + ((index >> 4) & 15);
                byte[] nbt = batch.state().entries().get(index);
                if (nbt == null) {
                    owner.world().removeBlockEntity(x, y, z);
                    blockEntities.remove(index);
                } else {
                    owner.world().setBlockEntity(x, y, z, nbt);
                    blockEntities.add(index);
                }
            }
        });

        onDestroy(() -> {
            if (owner != null && owner.world().isActive()) {
                for (int index : blockEntities) {
                    owner.world().removeBlockEntity(originX + (index & 15), originY + ((index >> 8) & 15),
                        originZ + ((index >> 4) & 15));
                }
                blockEntities.clear();
                owner.world().setSection(sectionX, sectionY, sectionZ, new int[ChunkSectionContent.SECTION_SIZE]);
            }
        });
    }

    private static int countBlocks(List<ChunkSectionContentDelta> deltas) {
        int count = 0;
        for (ChunkSectionContentDelta delta : deltas) {
            if (delta instanceof ChunkSectionContentDelta.MultiBlockDelta multi) {
                count += multi.blocks().length;
            } else {
                count += 1;
            }
        }
        return count;
    }

    private void applyDelta(ChunkSectionContentDelta delta) {
        if (delta instanceof ChunkSectionContentDelta.BlockDelta block) {
            setBlock(block);
        } else if (delta instanceof ChunkSectionContentDelta.MultiBlockDelta multi) {
            for (ChunkSectionContentDelta.BlockDelta block : multi.blocks()) {
                setBlock(block);
            }
        } else {
            throw new IllegalStateException("Unknown delta: " + delta);
        }
    }

    private void setBlock(ChunkSectionContentDelta.BlockDelta block) {
        owner.world().setBlock(originX + block.x(), originY + block.y(), originZ + block.z(), block.after());
    }

}
