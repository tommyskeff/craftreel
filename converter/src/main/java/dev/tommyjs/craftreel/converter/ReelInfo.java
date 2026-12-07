package dev.tommyjs.craftreel.converter;

import dev.tommyjs.craftreel.converter.data.PacketEventsRuntime;
import dev.tommyjs.craftreel.protocol.CraftReelProtocol;
import dev.tommyjs.craftreel.protocol.entity.EntityMeta;
import dev.tommyjs.reel.replay.ReplayCursor;
import dev.tommyjs.reel.replay.update.EntityUpdate;
import dev.tommyjs.reel.replay.update.TrackUpdate;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

public record ReelInfo(@NotNull SourceReel source, @NotNull Map<String, Integer> entityTypes,
                       @NotNull Map<String, Integer> minecraftEntityTypes) {

    private static final int TICKS_PER_SECOND = 20;

    public static @NotNull ReelInfo read(@NotNull Path path) throws IOException {
        PacketEventsRuntime.start();
        SourceReel source = SourceReel.open(path, ReelRegistries.DEFAULT);
        Map<String, Integer> entityTypes = new TreeMap<>();
        Map<String, Integer> minecraftEntityTypes = new TreeMap<>();
        Set<Long> seen = new HashSet<>();
        Set<Long> typed = new HashSet<>();
        try (ReplayCursor cursor = source.cursor()) {
            cursor.addListener(update -> {
                for (EntityUpdate entity : update.getEntities()) {
                    if (seen.add(entity.getEntityId())) {
                        entityTypes.merge(entity.getEntityType().identifier(), 1, Integer::sum);
                    }
                    for (TrackUpdate<EntityMeta, Void> step : entity.getUpdatesFor(CraftReelProtocol.Tracks.ENTITY_META)) {
                        if (step instanceof TrackUpdate.Snapshot<EntityMeta, Void> snapshot
                            && typed.add(entity.getEntityId())) {
                            minecraftEntityTypes.merge(snapshot.state().type(), 1, Integer::sum);
                        }
                    }
                }
            });
            for (long frame = 0; frame < source.totalFrames(); frame++) {
                cursor.seek(frame);
            }
        }
        return new ReelInfo(source, entityTypes, minecraftEntityTypes);
    }

    public @NotNull String duration() {
        long seconds = source.totalFrames() / TICKS_PER_SECOND;
        return String.format("%d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60);
    }

}
