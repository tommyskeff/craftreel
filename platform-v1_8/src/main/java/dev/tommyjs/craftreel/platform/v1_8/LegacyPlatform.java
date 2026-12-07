package dev.tommyjs.craftreel.platform.v1_8;

import dev.tommyjs.craftreel.platform.MinecraftPlatform;
import dev.tommyjs.craftreel.platform.record.RecordPlatform;
import dev.tommyjs.craftreel.platform.replay.ReplayPlatform;
import dev.tommyjs.craftreel.platform.v1_8.record.LegacyRecordPlatform;
import dev.tommyjs.craftreel.platform.v1_8.replay.LegacyReplayPlatform;
import org.bukkit.Bukkit;
import org.jetbrains.annotations.NotNull;

public final class LegacyPlatform implements MinecraftPlatform {

    private static final int PROTOCOL_VERSION = 47;
    private static final String MINECRAFT_VERSION = "1.8.8";
    private static final String CRAFTBUKKIT_PACKAGE = "org.bukkit.craftbukkit.v1_8_R3";

    private final RecordPlatform record = new LegacyRecordPlatform();
    private final ReplayPlatform replay = new LegacyReplayPlatform();

    @Override
    public boolean supportsServer() {
        return Bukkit.getServer().getClass().getPackage().getName().equals(CRAFTBUKKIT_PACKAGE);
    }

    @Override
    public int protocolVersion() {
        return PROTOCOL_VERSION;
    }

    @Override
    public @NotNull String minecraftVersion() {
        return MINECRAFT_VERSION;
    }

    @Override
    public @NotNull RecordPlatform record() {
        return record;
    }

    @Override
    public @NotNull ReplayPlatform replay() {
        return replay;
    }

}
