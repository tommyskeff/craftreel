package dev.tommyjs.craftreel.platform.v26_3;

import dev.tommyjs.craftreel.platform.MinecraftPlatform;
import dev.tommyjs.craftreel.platform.record.RecordPlatform;
import dev.tommyjs.craftreel.platform.replay.ReplayPlatform;
import dev.tommyjs.craftreel.platform.v26_3.record.ModernRecordPlatform;
import dev.tommyjs.craftreel.platform.v26_3.replay.ModernReplayPlatform;
import net.minecraft.SharedConstants;
import org.bukkit.Bukkit;
import org.jetbrains.annotations.NotNull;

public final class ModernPlatform implements MinecraftPlatform {

    private static final int PROTOCOL_VERSION = 777;
    private static final String MINECRAFT_VERSION = "26.3";

    private final RecordPlatform record = new ModernRecordPlatform();
    private final ReplayPlatform replay = new ModernReplayPlatform();

    @Override
    public boolean supportsServer() {
        try {
            return MINECRAFT_VERSION.equals(Bukkit.getMinecraftVersion())
                && SharedConstants.getProtocolVersion() == PROTOCOL_VERSION;
        } catch (LinkageError e) {
            return false;
        }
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
