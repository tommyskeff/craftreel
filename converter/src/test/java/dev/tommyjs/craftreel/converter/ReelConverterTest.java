package dev.tommyjs.craftreel.converter;

import com.github.retrooper.packetevents.manager.server.ServerVersion;
import com.github.retrooper.packetevents.protocol.entity.data.EntityData;
import com.github.retrooper.packetevents.protocol.entity.pose.EntityPose;
import dev.tommyjs.arcade.mcv.mappings.ConversionReport;
import dev.tommyjs.arcade.mcv.mappings.nbt.NbtCompound;
import dev.tommyjs.arcade.mcv.mappings.registry.BlockStateRegistry;
import dev.tommyjs.craftreel.converter.data.PacketData;
import dev.tommyjs.craftreel.protocol.CraftReelProtocol;
import dev.tommyjs.craftreel.protocol.chunk.ChunkSectionBlockEntities;
import dev.tommyjs.craftreel.protocol.chunk.ChunkSectionContent;
import dev.tommyjs.craftreel.protocol.chunk.ChunkSectionContentDelta;
import dev.tommyjs.craftreel.protocol.entity.EntityEquipment;
import dev.tommyjs.craftreel.protocol.entity.EntityEquipmentDelta;
import dev.tommyjs.craftreel.protocol.entity.EntityMetadata;
import dev.tommyjs.craftreel.protocol.entity.EntityMetadataValue;
import dev.tommyjs.craftreel.protocol.item.ItemStack;
import dev.tommyjs.craftreel.protocol.recording.RecordingMeta;
import dev.tommyjs.craftreel.protocol.world.SoundEvent;
import dev.tommyjs.craftreel.protocol.world.WorldBorderState;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReelConverterTest {

    private final BlockStateRegistry registry = BlockStateRegistry.instance();

    @TempDir
    Path directory;

    @Test
    void convertsLegacy09ToLegacy18WithoutLoss() throws IOException {
        Path legacy = directory.resolve("legacy09.reel");
        Path expected = directory.resolve("expected18.reel");
        Path converted = directory.resolve("converted18.reel");
        TestReels.writeLegacy09(legacy);
        TestReels.writeLegacy18(expected);

        ConversionReport report = new ConversionReport();
        SourceReel source = new ReelConverter(MinecraftVersion.V1_8, report).convert(legacy, converted);

        assertTrue(source.legacy());
        assertEquals(List.of(), report.warnings());
        ReelDump want = ReelDump.read(expected);
        ReelDump got = ReelDump.read(converted);
        assertRecording(got, MinecraftVersion.V1_8);
        assertEquals(want.totalFrames(), got.totalFrames());
        assertArrayEquals(content(want).states(), content(got).states());
        assertArrayEquals(blockEntities(want).entries().get(TestReels.CHEST_INDEX),
            blockEntities(got).entries().get(TestReels.CHEST_INDEX));
        assertEquals(equipment(want).items(), equipment(got).items());
        assertEquals(metadata(want).values(), metadata(got).values());
        assertEquals(want.changes(CraftReelProtocol.Entities.PLAYER, CraftReelProtocol.Tracks.ENTITY_EQUIPMENT),
            got.changes(CraftReelProtocol.Entities.PLAYER, CraftReelProtocol.Tracks.ENTITY_EQUIPMENT));
        assertEquals(want.changes(CraftReelProtocol.Entities.WORLD, CraftReelProtocol.Tracks.SOUND),
            got.changes(CraftReelProtocol.Entities.WORLD, CraftReelProtocol.Tracks.SOUND));
        ChunkSectionContentDelta.BlockDelta change = blockChange(got);
        assertEquals(TestReels.LEGACY_PLANKS, change.before());
        assertEquals(TestReels.LEGACY_STONE, change.after());
    }

    @Test
    void convertsLegacy18ToModern() throws IOException {
        Path legacy = directory.resolve("legacy18.reel");
        Path converted = directory.resolve("modern.reel");
        TestReels.writeLegacy18(legacy);

        ConversionReport report = new ConversionReport();
        new ReelConverter(MinecraftVersion.V26_3, report).convert(legacy, converted);

        ReelDump got = ReelDump.read(converted);
        assertRecording(got, MinecraftVersion.V26_3);
        assertEquals(TestReels.TOTAL_FRAMES, got.totalFrames());
        int[] states = content(got).states();
        assertEquals(registry.defaultState("minecraft:stone"), states[TestReels.STONE_INDEX]);
        assertEquals(registry.defaultState("minecraft:oak_planks"), states[TestReels.PLANKS_INDEX]);
        assertEquals("minecraft:oak_stairs", registry.blockName(states[TestReels.STAIRS_INDEX]));
        assertEquals("north", registry.property(states[TestReels.STAIRS_INDEX], "facing"));
        assertEquals("bottom", registry.property(states[TestReels.STAIRS_INDEX], "half"));
        assertEquals("minecraft:chest", registry.blockName(states[TestReels.CHEST_INDEX]));
        assertEquals("north", registry.property(states[TestReels.CHEST_INDEX], "facing"));

        NbtCompound chest = PacketData.readMcv(blockEntities(got).entries().get(TestReels.CHEST_INDEX));
        assertEquals("minecraft:chest", chest.getString("id"));
        NbtCompound diamond = chest.getList("Items").getCompound(0);
        assertEquals("minecraft:diamond", diamond.getString("id"));
        assertEquals(1, diamond.getInt("count", 0));
        assertEquals(0, diamond.getInt("Slot", -1));

        ChunkSectionContentDelta.BlockDelta change = blockChange(got);
        assertEquals(registry.defaultState("minecraft:oak_planks"), change.before());
        assertEquals(registry.defaultState("minecraft:stone"), change.after());

        WorldBorderState border = got.state(CraftReelProtocol.Entities.WORLD, CraftReelProtocol.Tracks.WORLD_BORDER);
        assertEquals(5.9999968E7, border.diameter());
        assertEquals(5.9999968E7, border.targetDiameter());

        Map<Integer, ItemStack> items = equipment(got).items();
        assertEquals("minecraft:diamond_sword", itemId(items.get(EntityEquipment.MAIN_HAND)));
        assertEquals("minecraft:iron_helmet", itemId(items.get(EntityEquipment.HELMET)));
        ReelDump.Timed<EntityEquipmentDelta> swap = only(got.changes(CraftReelProtocol.Entities.PLAYER,
            CraftReelProtocol.Tracks.ENTITY_EQUIPMENT));
        assertEquals(TestReels.EQUIPMENT_FRAME, swap.frame());
        assertEquals("minecraft:golden_apple", itemId(swap.value().after()));

        Map<Integer, EntityMetadataValue> values = metadata(got).values();
        assertEquals((byte) 0x02, modernValue(values, 0));
        assertEquals(Optional.empty(), modernValue(values, 2));
        assertEquals(EntityPose.CROUCHING, modernValue(values, 6));
        assertEquals(20f, modernValue(values, 9));
        assertEquals((byte) 0x7F, modernValue(values, 16));

        ReelDump.Timed<SoundEvent> sound = only(got.changes(CraftReelProtocol.Entities.WORLD,
            CraftReelProtocol.Tracks.SOUND));
        assertEquals(TestReels.SOUND_FRAME, sound.frame());
        assertEquals(TestReels.MODERN_SOUND, sound.value().sound());
    }

    @Test
    void convertsModernToLegacy18() throws IOException {
        Path modern = directory.resolve("modern.reel");
        Path converted = directory.resolve("legacy18.reel");
        TestReels.writeModern(modern, TestReels.MODERN_SOUND);

        ConversionReport report = new ConversionReport();
        new ReelConverter(MinecraftVersion.V1_8, report).convert(modern, converted);

        ReelDump got = ReelDump.read(converted);
        assertRecording(got, MinecraftVersion.V1_8);
        assertEquals(TestReels.TOTAL_FRAMES, got.totalFrames());
        List<ReelDump.Step> sections = got.steps(CraftReelProtocol.Entities.CHUNK_SECTION,
            CraftReelProtocol.Tracks.CHUNK_SECTION_META);
        assertEquals(1, sections.size());
        assertEquals(TestReels.SECTION_Y, got.state(CraftReelProtocol.Entities.CHUNK_SECTION,
            CraftReelProtocol.Tracks.CHUNK_SECTION_META).y());
        assertTrue(report.warnings().stream().anyMatch(warning -> warning.contains("section y "
            + TestReels.MODERN_DROPPED_SECTION_Y)));
        assertTrue(report.warnings().stream().anyMatch(warning -> warning.contains("off-hand")));

        int[] states = content(got).states();
        assertEquals(TestReels.LEGACY_STONE, states[TestReels.STONE_INDEX]);
        assertEquals(TestReels.LEGACY_PLANKS, states[TestReels.PLANKS_INDEX]);
        assertEquals(TestReels.LEGACY_STAIRS_NORTH, states[TestReels.STAIRS_INDEX]);
        assertEquals(TestReels.LEGACY_CHEST_NORTH, states[TestReels.CHEST_INDEX]);

        NbtCompound chest = PacketData.readMcv(blockEntities(got).entries().get(TestReels.CHEST_INDEX));
        assertEquals("Chest", chest.getString("id"));
        NbtCompound diamond = chest.getList("Items").getCompound(0);
        assertEquals("minecraft:diamond", diamond.getString("id"));
        assertEquals(1, diamond.getInt("Count", 0));
        assertEquals(0, diamond.getInt("Slot", -1));

        ChunkSectionContentDelta.BlockDelta change = blockChange(got);
        assertEquals(TestReels.LEGACY_PLANKS, change.before());
        assertEquals(TestReels.LEGACY_STONE, change.after());

        Map<Integer, ItemStack> items = equipment(got).items();
        assertFalse(items.containsKey(EntityEquipment.OFF_HAND));
        assertEquals(TestReels.legacyItemStack("minecraft:diamond_sword", 0), items.get(EntityEquipment.MAIN_HAND));
        assertEquals(TestReels.legacyItemStack("minecraft:iron_helmet", 0), items.get(EntityEquipment.HELMET));
        ReelDump.Timed<EntityEquipmentDelta> swap = only(got.changes(CraftReelProtocol.Entities.PLAYER,
            CraftReelProtocol.Tracks.ENTITY_EQUIPMENT));
        assertEquals(TestReels.EQUIPMENT_FRAME, swap.frame());
        assertEquals(TestReels.legacyItemStack("minecraft:golden_apple", 0), swap.value().after());

        Map<Integer, EntityMetadataValue> values = metadata(got).values();
        assertEquals((byte) 0x02, legacyValue(values, 0));
        assertEquals("", legacyValue(values, 2));
        assertEquals(20f, legacyValue(values, 6));
        assertEquals((byte) 0x7F, legacyValue(values, 10));

        ReelDump.Timed<SoundEvent> sound = only(got.changes(CraftReelProtocol.Entities.WORLD,
            CraftReelProtocol.Tracks.SOUND));
        assertEquals(TestReels.SOUND_FRAME, sound.frame());
        assertEquals(TestReels.LEGACY_SOUND, sound.value().sound());
    }

    @Test
    void printsInfoAndConvertsFromTheCommandLine() throws IOException {
        Path legacy = directory.resolve("legacy09.reel");
        Path converted = directory.resolve("modern.reel");
        TestReels.writeLegacy09(legacy);
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        PrintStream out = new PrintStream(output, true, StandardCharsets.UTF_8);

        assertEquals(0, ReelConverterCommand.run(new String[]{"info", legacy.toString()}, out, out));
        assertEquals(0, ReelConverterCommand.run(new String[]{"convert", legacy.toString(), converted.toString(),
            "--to", "26.3"}, out, out));
        assertEquals(0, ReelConverterCommand.run(new String[]{"info", converted.toString()}, out, out));
        assertEquals(2, ReelConverterCommand.run(new String[]{"convert", legacy.toString(), converted.toString(),
            "--to", "1.12"}, out, out));

        String printed = output.toString(StandardCharsets.UTF_8);
        assertTrue(printed.contains("format: CraftReel 0.9"), printed);
        assertTrue(printed.contains("protocol: 47 (Minecraft 1.8.8)"), printed);
        assertTrue(printed.contains("frames: " + TestReels.TOTAL_FRAMES), printed);
        assertTrue(printed.lines().anyMatch(line -> line.matches("\\s+craftreel:entity/player\\s+1")), printed);
        assertTrue(printed.contains("format: current"), printed);
        assertTrue(printed.contains("(Minecraft 26.3)"), printed);
    }

    private static void assertRecording(ReelDump dump, MinecraftVersion version) {
        ReelDump.Step first = dump.steps().getFirst();
        assertEquals(CraftReelProtocol.Entities.RECORDING, first.type());
        assertEquals(0, first.entityId());
        RecordingMeta meta = dump.state(CraftReelProtocol.Entities.RECORDING, CraftReelProtocol.Tracks.RECORDING_META);
        assertEquals(version.recordingMeta(), meta);
        assertEquals(1, dump.steps(CraftReelProtocol.Entities.RECORDING, CraftReelProtocol.Tracks.RECORDING_META)
            .size());
    }

    private static ChunkSectionContent content(ReelDump dump) {
        return dump.state(CraftReelProtocol.Entities.CHUNK_SECTION, CraftReelProtocol.Tracks.CHUNK_SECTION_CONTENT);
    }

    private static ChunkSectionBlockEntities blockEntities(ReelDump dump) {
        return dump.state(CraftReelProtocol.Entities.CHUNK_SECTION,
            CraftReelProtocol.Tracks.CHUNK_SECTION_BLOCK_ENTITIES);
    }

    private static EntityEquipment equipment(ReelDump dump) {
        return dump.state(CraftReelProtocol.Entities.PLAYER, CraftReelProtocol.Tracks.ENTITY_EQUIPMENT);
    }

    private static EntityMetadata metadata(ReelDump dump) {
        return dump.state(CraftReelProtocol.Entities.PLAYER, CraftReelProtocol.Tracks.ENTITY_METADATA);
    }

    private static ChunkSectionContentDelta.BlockDelta blockChange(ReelDump dump) {
        ReelDump.Timed<ChunkSectionContentDelta> change = only(dump.changes(CraftReelProtocol.Entities.CHUNK_SECTION,
            CraftReelProtocol.Tracks.CHUNK_SECTION_CONTENT));
        assertEquals(TestReels.BLOCK_FRAME, change.frame());
        ChunkSectionContentDelta.BlockDelta block = (ChunkSectionContentDelta.BlockDelta) change.value();
        assertEquals(TestReels.CHANGED_INDEX, ChunkSectionContent.index(block.x(), block.y(), block.z()));
        return block;
    }

    private static <D> ReelDump.Timed<D> only(List<ReelDump.Timed<D>> changes) {
        assertEquals(1, changes.size(), changes.toString());
        return changes.getFirst();
    }

    private static String itemId(ItemStack item) {
        assertNotNull(item);
        return PacketData.readMcv(item.nbt()).getString("id");
    }

    private static Object modernValue(Map<Integer, EntityMetadataValue> values, int index) {
        return value(ServerVersion.V_26_3, values, index);
    }

    private static Object legacyValue(Map<Integer, EntityMetadataValue> values, int index) {
        return value(ServerVersion.V_1_8_8, values, index);
    }

    private static Object value(ServerVersion version, Map<Integer, EntityMetadataValue> values, int index) {
        EntityMetadataValue value = values.get(index);
        assertNotNull(value, "metadata index " + index + " is missing from " + values.keySet());
        EntityData<?> data = PacketData.decodeEntry(version, value.entry());
        assertEquals(index, data.getIndex());
        return data.getValue();
    }

}
