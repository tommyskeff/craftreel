package dev.tommyjs.craftreel.converter;

import com.github.retrooper.packetevents.manager.server.ServerVersion;
import com.github.retrooper.packetevents.protocol.entity.data.EntityData;
import com.github.retrooper.packetevents.protocol.entity.data.EntityDataTypes;
import com.github.retrooper.packetevents.protocol.entity.pose.EntityPose;
import dev.tommyjs.arcade.mcv.mappings.nbt.NbtCompound;
import dev.tommyjs.arcade.mcv.mappings.nbt.NbtList;
import dev.tommyjs.arcade.mcv.mappings.nbt.NbtWriter;
import dev.tommyjs.arcade.mcv.mappings.registry.BlockStateRegistry;
import dev.tommyjs.craftreel.converter.data.PacketData;
import dev.tommyjs.craftreel.converter.data.PacketEventsRuntime;
import dev.tommyjs.craftreel.protocol.CraftReelProtocol;
import dev.tommyjs.craftreel.protocol.block.BlockState;
import dev.tommyjs.craftreel.protocol.chunk.ChunkSectionBlockEntities;
import dev.tommyjs.craftreel.protocol.chunk.ChunkSectionContent;
import dev.tommyjs.craftreel.protocol.chunk.ChunkSectionContentDelta;
import dev.tommyjs.craftreel.protocol.chunk.ChunkSectionMeta;
import dev.tommyjs.craftreel.protocol.entity.EntityEquipment;
import dev.tommyjs.craftreel.protocol.entity.EntityEquipmentDelta;
import dev.tommyjs.craftreel.protocol.entity.EntityMetadata;
import dev.tommyjs.craftreel.protocol.entity.EntityMetadataValue;
import dev.tommyjs.craftreel.protocol.entity.EntityPresence;
import dev.tommyjs.craftreel.protocol.entity.PlayerMeta;
import dev.tommyjs.craftreel.protocol.item.ItemStack;
import dev.tommyjs.craftreel.protocol.world.Environment;
import dev.tommyjs.craftreel.protocol.world.SoundEvent;
import dev.tommyjs.craftreel.protocol.world.WorldBorderState;
import dev.tommyjs.craftreel.protocol.world.WorldMeta;
import dev.tommyjs.craftreel.util.Identifier;
import dev.tommyjs.craftreel.util.Vec3;
import dev.tommyjs.reel.recorder.EntityRecorder;
import dev.tommyjs.reel.recorder.ReelRecorder;
import dev.tommyjs.reel.track.TrackRegistry;

import java.io.IOException;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

final class TestReels {

    static final Identifier WORLD_ID = Identifier.of("test", "world");
    static final UUID PLAYER_ID = UUID.fromString("8f0a6a3c-0d37-4c4e-9c1a-2d7b3c6f1a01");
    static final int SECTION_Y = 4;
    static final int MODERN_DROPPED_SECTION_Y = -2;
    static final int STONE_INDEX = ChunkSectionContent.index(0, 0, 0);
    static final int PLANKS_INDEX = ChunkSectionContent.index(1, 0, 0);
    static final int STAIRS_INDEX = ChunkSectionContent.index(2, 0, 0);
    static final int CHEST_INDEX = ChunkSectionContent.index(3, 0, 0);
    static final int CHANGED_INDEX = ChunkSectionContent.index(4, 0, 0);
    static final long BLOCK_FRAME = 3;
    static final long EQUIPMENT_FRAME = 5;
    static final long SOUND_FRAME = 7;
    static final long TOTAL_FRAMES = 10;

    static final int LEGACY_STONE = BlockState.legacy(1, 0);
    static final int LEGACY_PLANKS = BlockState.legacy(5, 0);
    static final int LEGACY_STAIRS_NORTH = BlockState.legacy(53, 3);
    static final int LEGACY_CHEST_NORTH = BlockState.legacy(54, 2);
    static final String LEGACY_SOUND = "random.bow";
    static final String MODERN_SOUND = "minecraft:entity.arrow.shoot";
    static final double LEGACY_BORDER_DIAMETER = 6.0E7;

    private TestReels() {
    }

    static void writeLegacy09(Path file) throws IOException {
        writeLegacy(file, ReelRegistries.DEFAULT.legacy(), false);
    }

    static void writeLegacy18(Path file) throws IOException {
        writeLegacy(file, ReelRegistries.DEFAULT.current(), true);
    }

    static void writeModern(Path file, String sound) throws IOException {
        PacketEventsRuntime.start();
        BlockStateRegistry registry = BlockStateRegistry.instance();
        int stone = registry.defaultState("minecraft:stone");
        int planks = registry.defaultState("minecraft:oak_planks");
        int stairs = registry.withProperty(registry.defaultState("minecraft:oak_stairs"), "facing", "north");
        int chest = registry.withProperty(registry.defaultState("minecraft:chest"), "facing", "north");
        NbtCompound chestEntity = new NbtCompound().putString("id", "minecraft:chest");
        NbtList chestItems = new NbtList();
        chestItems.add(new NbtCompound().putByte("Slot", 0).putString("id", "minecraft:diamond").putInt("count", 1));
        chestEntity.put("Items", chestItems);
        Map<Integer, EntityMetadataValue> metadata = new LinkedHashMap<>();
        metadata.put(0, modernEntry(new EntityData<>(0, EntityDataTypes.BYTE, (byte) 0x02)));
        metadata.put(2, modernEntry(new EntityData<>(2, EntityDataTypes.OPTIONAL_ADV_COMPONENT, Optional.empty())));
        metadata.put(6, modernEntry(new EntityData<>(6, EntityDataTypes.ENTITY_POSE, EntityPose.CROUCHING)));
        metadata.put(9, modernEntry(new EntityData<>(9, EntityDataTypes.FLOAT, 20f)));
        metadata.put(16, modernEntry(new EntityData<>(16, EntityDataTypes.BYTE, (byte) 0x7F)));
        try (ReelRecorder recorder = recorder(file, ReelRegistries.DEFAULT.current())) {
            recorder.createEntity(CraftReelProtocol.Entities.RECORDING)
                .recordState(CraftReelProtocol.Tracks.RECORDING_META, MinecraftVersion.V26_3.recordingMeta());
            EntityRecorder world = world(recorder);
            EntityRecorder hidden = recorder.createEntity(CraftReelProtocol.Entities.CHUNK_SECTION);
            hidden.recordState(CraftReelProtocol.Tracks.CHUNK_SECTION_META,
                new ChunkSectionMeta(WORLD_ID, 0, MODERN_DROPPED_SECTION_Y, 0));
            hidden.recordState(CraftReelProtocol.Tracks.CHUNK_SECTION_CONTENT, filled(stone));
            hidden.recordState(CraftReelProtocol.Tracks.CHUNK_SECTION_BLOCK_ENTITIES,
                new ChunkSectionBlockEntities(Map.of()));
            EntityRecorder section = section(recorder, stone, planks, stairs, chest,
                Map.of(CHEST_INDEX, NbtWriter.write(chestEntity)));
            Map<Integer, ItemStack> equipment = new LinkedHashMap<>();
            equipment.put(EntityEquipment.MAIN_HAND, modernItem("minecraft:diamond_sword"));
            equipment.put(EntityEquipment.HELMET, modernItem("minecraft:iron_helmet"));
            equipment.put(EntityEquipment.OFF_HAND, modernItem("minecraft:shield"));
            EntityRecorder player = player(recorder, equipment, metadata);
            play(recorder, section, planks, stone, player, modernItem("minecraft:diamond_sword"),
                modernItem("minecraft:golden_apple"), world, sound);
        }
    }

    private static void writeLegacy(Path file, TrackRegistry registry, boolean recordingMeta) throws IOException {
        PacketEventsRuntime.start();
        NbtCompound chestEntity = new NbtCompound().putString("id", "Chest");
        NbtList chestItems = new NbtList();
        chestItems.add(legacyItem("minecraft:diamond", 0).putByte("Slot", 0));
        chestEntity.put("Items", chestItems);
        Map<Integer, EntityMetadataValue> metadata = new LinkedHashMap<>();
        metadata.put(0, legacyEntry(new EntityData<>(0, EntityDataTypes.BYTE, (byte) 0x02)));
        metadata.put(2, legacyEntry(new EntityData<>(2, EntityDataTypes.STRING, "")));
        metadata.put(6, legacyEntry(new EntityData<>(6, EntityDataTypes.FLOAT, 20f)));
        metadata.put(10, legacyEntry(new EntityData<>(10, EntityDataTypes.BYTE, (byte) 0x7F)));
        try (ReelRecorder recorder = recorder(file, registry)) {
            if (recordingMeta) {
                recorder.createEntity(CraftReelProtocol.Entities.RECORDING)
                    .recordState(CraftReelProtocol.Tracks.RECORDING_META, MinecraftVersion.V1_8.recordingMeta());
            }
            EntityRecorder world = world(recorder);
            EntityRecorder section = section(recorder, LEGACY_STONE, LEGACY_PLANKS, LEGACY_STAIRS_NORTH,
                LEGACY_CHEST_NORTH, Map.of(CHEST_INDEX, NbtWriter.write(chestEntity)));
            Map<Integer, ItemStack> equipment = new LinkedHashMap<>();
            equipment.put(EntityEquipment.MAIN_HAND, legacyItemStack("minecraft:diamond_sword", 0));
            equipment.put(EntityEquipment.HELMET, legacyItemStack("minecraft:iron_helmet", 0));
            EntityRecorder player = player(recorder, equipment, metadata);
            play(recorder, section, LEGACY_PLANKS, LEGACY_STONE, player, legacyItemStack("minecraft:diamond_sword", 0),
                legacyItemStack("minecraft:golden_apple", 0), world, LEGACY_SOUND);
        }
    }

    private static void play(ReelRecorder recorder, EntityRecorder section, int before, int after,
                             EntityRecorder player, ItemStack itemBefore, ItemStack itemAfter, EntityRecorder world,
                             String sound) {
        for (long frame = 1; frame < TOTAL_FRAMES; frame++) {
            recorder.advanceFrame();
            if (frame == BLOCK_FRAME) {
                section.recordDelta(CraftReelProtocol.Tracks.CHUNK_SECTION_CONTENT,
                    new ChunkSectionContentDelta.BlockDelta(4, 0, 0, before, after));
            }
            if (frame == EQUIPMENT_FRAME) {
                player.recordDelta(CraftReelProtocol.Tracks.ENTITY_EQUIPMENT,
                    new EntityEquipmentDelta(EntityEquipment.MAIN_HAND, itemBefore, itemAfter));
            }
            if (frame == SOUND_FRAME) {
                world.recordEvent(CraftReelProtocol.Tracks.SOUND, new SoundEvent(sound, 1.5, 70, 2.5, 1, 1));
            }
        }
    }

    private static ReelRecorder recorder(Path file, TrackRegistry registry) {
        return ReelRecorder.builder()
            .setTrackRegistry(registry)
            .setWriter(writer -> writer.setFile(file))
            .build();
    }

    private static EntityRecorder world(ReelRecorder recorder) {
        EntityRecorder world = recorder.createEntity(CraftReelProtocol.Entities.WORLD);
        world.recordState(CraftReelProtocol.Tracks.WORLD_META,
            new WorldMeta(WORLD_ID, Environment.NORMAL, new Vec3(0, 64, 0)));
        world.recordState(CraftReelProtocol.Tracks.WORLD_BORDER,
            new WorldBorderState(0, 0, LEGACY_BORDER_DIAMETER, LEGACY_BORDER_DIAMETER, 0, 5, 15));
        return world;
    }

    private static EntityRecorder section(ReelRecorder recorder, int stone, int planks, int stairs, int chest,
                                          Map<Integer, byte[]> blockEntities) {
        EntityRecorder section = recorder.createEntity(CraftReelProtocol.Entities.CHUNK_SECTION);
        section.recordState(CraftReelProtocol.Tracks.CHUNK_SECTION_META, new ChunkSectionMeta(WORLD_ID, 0, SECTION_Y, 0));
        ChunkSectionContent content = ChunkSectionContent.empty();
        content.states()[STONE_INDEX] = stone;
        content.states()[PLANKS_INDEX] = planks;
        content.states()[STAIRS_INDEX] = stairs;
        content.states()[CHEST_INDEX] = chest;
        content.states()[CHANGED_INDEX] = planks;
        section.recordState(CraftReelProtocol.Tracks.CHUNK_SECTION_CONTENT, content);
        section.recordState(CraftReelProtocol.Tracks.CHUNK_SECTION_BLOCK_ENTITIES,
            new ChunkSectionBlockEntities(blockEntities));
        return section;
    }

    private static ChunkSectionContent filled(int state) {
        ChunkSectionContent content = ChunkSectionContent.empty();
        java.util.Arrays.fill(content.states(), state);
        return content;
    }

    private static EntityRecorder player(ReelRecorder recorder, Map<Integer, ItemStack> equipment,
                                         Map<Integer, EntityMetadataValue> metadata) {
        EntityRecorder player = recorder.createEntity(CraftReelProtocol.Entities.PLAYER);
        player.recordState(CraftReelProtocol.Tracks.PLAYER_META,
            new PlayerMeta(PLAYER_ID, WORLD_ID, PLAYER_ID, "Steve", null, null));
        player.recordState(CraftReelProtocol.Tracks.ENTITY_POSE,
            new dev.tommyjs.craftreel.protocol.entity.EntityPose(0.5, 65, 0.5, 90, 0, 90));
        player.recordState(CraftReelProtocol.Tracks.ENTITY_PRESENCE, new EntityPresence(true));
        player.recordState(CraftReelProtocol.Tracks.ENTITY_EQUIPMENT, new EntityEquipment(equipment));
        player.recordState(CraftReelProtocol.Tracks.ENTITY_METADATA, new EntityMetadata(metadata));
        return player;
    }

    static NbtCompound legacyItem(String id, int damage) {
        return new NbtCompound().putString("id", id).putByte("Count", 1).putShort("Damage", damage);
    }

    static ItemStack legacyItemStack(String id, int damage) {
        return ItemStack.of(NbtWriter.write(legacyItem(id, damage)));
    }

    static ItemStack modernItem(String id) {
        return ItemStack.of(NbtWriter.write(new NbtCompound().putString("id", id).putInt("count", 1)));
    }

    static EntityMetadataValue legacyEntry(EntityData<?> data) {
        return EntityMetadataValue.of(PacketData.encodeEntry(ServerVersion.V_1_8_8, data));
    }

    static EntityMetadataValue modernEntry(EntityData<?> data) {
        return EntityMetadataValue.of(PacketData.encodeEntry(ServerVersion.V_26_3, data));
    }

}
