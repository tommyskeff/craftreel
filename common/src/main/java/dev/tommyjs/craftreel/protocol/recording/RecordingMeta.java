package dev.tommyjs.craftreel.protocol.recording;

import org.jetbrains.annotations.NotNull;

public record RecordingMeta(int protocolVersion, @NotNull String minecraftVersion) {
}
