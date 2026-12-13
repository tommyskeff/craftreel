package dev.tommyjs.craftreel.record;

import dev.tommyjs.craftreel.platform.MinecraftPlatform;
import dev.tommyjs.craftreel.platform.record.PlayerProfile;
import dev.tommyjs.craftreel.platform.record.RecordPlatform;
import dev.tommyjs.craftreel.platform.replay.ReplayPlatform;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Map;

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
        return TestServer.stub(RecordPlatform.class, (method, args) -> switch (method) {
            case "readProfile" -> {
                Player player = (Player) args[0];
                yield new PlayerProfile(player.getUniqueId(), player.getName(), null, null);
            }
            case "readMetadata", "readEquipment" -> Map.of();
            case "readPotionEffects" -> List.of();
            default -> throw new UnsupportedOperationException(method);
        });
    }

    @Override
    public @NotNull ReplayPlatform replay() {
        throw new UnsupportedOperationException();
    }

}
