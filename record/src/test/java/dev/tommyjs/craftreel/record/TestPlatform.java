package dev.tommyjs.craftreel.record;

import dev.tommyjs.craftreel.platform.MinecraftPlatform;
import dev.tommyjs.craftreel.platform.record.RecordPlatform;
import dev.tommyjs.craftreel.platform.replay.ReplayPlatform;
import org.jetbrains.annotations.NotNull;

public final class TestPlatform implements MinecraftPlatform {

    @Override
    public boolean supportsServer() {
        return true;
    }

    @Override
    public int protocolVersion() {
        return 47;
    }

    @Override
    public @NotNull String minecraftVersion() {
        return "1.8.8";
    }

    @Override
    public @NotNull RecordPlatform record() {
        throw new UnsupportedOperationException();
    }

    @Override
    public @NotNull ReplayPlatform replay() {
        throw new UnsupportedOperationException();
    }

}
