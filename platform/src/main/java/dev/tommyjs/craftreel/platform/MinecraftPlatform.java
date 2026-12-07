package dev.tommyjs.craftreel.platform;

import dev.tommyjs.craftreel.platform.record.RecordPlatform;
import dev.tommyjs.craftreel.platform.replay.ReplayPlatform;
import org.jetbrains.annotations.NotNull;

public interface MinecraftPlatform {

    static @NotNull MinecraftPlatform get() {
        return MinecraftPlatforms.current();
    }

    boolean supportsServer();

    int protocolVersion();

    @NotNull String minecraftVersion();

    @NotNull RecordPlatform record();

    @NotNull ReplayPlatform replay();

}
