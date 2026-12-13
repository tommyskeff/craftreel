package dev.tommyjs.craftreel.replay;

import dev.tommyjs.craftreel.platform.MinecraftPlatform;
import dev.tommyjs.craftreel.platform.record.RecordPlatform;
import dev.tommyjs.craftreel.platform.replay.ReplayPlatform;
import org.jetbrains.annotations.NotNull;

import java.lang.reflect.Proxy;

public final class TestPlatform implements MinecraftPlatform {

    private static final ReplayPlatform REPLAY = (ReplayPlatform) Proxy.newProxyInstance(
        TestPlatform.class.getClassLoader(), new Class<?>[]{ReplayPlatform.class},
        (proxy, method, args) -> switch (method.getName()) {
            case "isChunkSent" -> true;
            case "healthMetadataIndex" -> 6;
            default -> throw new UnsupportedOperationException(method.getName());
        });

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
        return REPLAY;
    }

}
