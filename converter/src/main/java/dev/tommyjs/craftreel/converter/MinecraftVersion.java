package dev.tommyjs.craftreel.converter;

import com.github.retrooper.packetevents.manager.server.ServerVersion;
import com.github.retrooper.packetevents.protocol.player.ClientVersion;
import dev.tommyjs.craftreel.protocol.recording.RecordingMeta;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public enum MinecraftVersion {

    V1_8("1.8", "1.8.8", ServerVersion.V_1_8_8, 0, 15, 6.0E7),
    V26_3("26.3", "26.3", ServerVersion.V_26_3, -4, 19, 5.9999968E7);

    private final String name;
    private final String minecraftVersion;
    private final ServerVersion serverVersion;
    private final int minSectionY;
    private final int maxSectionY;
    private final double maxBorderDiameter;

    MinecraftVersion(String name, String minecraftVersion, ServerVersion serverVersion, int minSectionY,
                     int maxSectionY, double maxBorderDiameter) {
        this.name = name;
        this.minecraftVersion = minecraftVersion;
        this.serverVersion = serverVersion;
        this.minSectionY = minSectionY;
        this.maxSectionY = maxSectionY;
        this.maxBorderDiameter = maxBorderDiameter;
    }

    public static @Nullable MinecraftVersion byName(@NotNull String name) {
        for (MinecraftVersion version : values()) {
            if (version.name.equals(name) || version.minecraftVersion.equals(name)) {
                return version;
            }
        }
        return null;
    }

    public static @Nullable MinecraftVersion byProtocol(int protocolVersion) {
        for (MinecraftVersion version : values()) {
            if (version.protocolVersion() == protocolVersion) {
                return version;
            }
        }
        return null;
    }

    public @NotNull String displayName() {
        return name;
    }

    public @NotNull String minecraftVersion() {
        return minecraftVersion;
    }

    public int protocolVersion() {
        return serverVersion.getProtocolVersion();
    }

    public @NotNull ServerVersion serverVersion() {
        return serverVersion;
    }

    public @NotNull ClientVersion clientVersion() {
        return serverVersion.toClientVersion();
    }

    public boolean hasSection(int sectionY) {
        return sectionY >= minSectionY && sectionY <= maxSectionY;
    }

    public double clampBorderDiameter(double diameter) {
        return Math.min(diameter, maxBorderDiameter);
    }

    public @NotNull RecordingMeta recordingMeta() {
        return new RecordingMeta(protocolVersion(), minecraftVersion);
    }

}
