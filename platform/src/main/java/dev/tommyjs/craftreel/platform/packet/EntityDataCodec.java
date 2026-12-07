package dev.tommyjs.craftreel.platform.packet;

import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.manager.server.ServerVersion;
import com.github.retrooper.packetevents.netty.buffer.ByteBufHelper;
import com.github.retrooper.packetevents.netty.buffer.UnpooledByteBufAllocationHelper;
import com.github.retrooper.packetevents.protocol.entity.data.EntityData;
import com.github.retrooper.packetevents.wrapper.PacketWrapper;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class EntityDataCodec {

    private static final int LEGACY_TERMINATOR = 0x7F;
    private static final int TERMINATOR = 0xFF;

    private EntityDataCodec() {
    }

    public static @NotNull Map<Integer, byte[]> encode(@NotNull List<EntityData<?>> data) {
        Map<Integer, byte[]> entries = new LinkedHashMap<>();
        for (EntityData<?> value : data) {
            Object buffer = UnpooledByteBufAllocationHelper.buffer();
            try {
                PacketWrapper<?> wrapper = PacketWrapper.createUniversalPacketWrapper(buffer, serverVersion());
                wrapper.writeEntityMetadata(List.of(value));
                byte[] bytes = new byte[ByteBufHelper.readableBytes(buffer) - 1];
                ByteBufHelper.readBytes(buffer, bytes);
                entries.put(value.getIndex(), bytes);
            } finally {
                ByteBufHelper.release(buffer);
            }
        }
        return entries;
    }

    public static @NotNull List<EntityData<?>> decode(@NotNull Collection<byte[]> entries) {
        List<EntityData<?>> data = new ArrayList<>(entries.size());
        for (byte[] entry : entries) {
            Object buffer = UnpooledByteBufAllocationHelper.buffer(entry.length + 1);
            try {
                ByteBufHelper.writeBytes(buffer, entry);
                ByteBufHelper.writeByte(buffer,
                    serverVersion().isOlderThan(ServerVersion.V_1_9) ? LEGACY_TERMINATOR : TERMINATOR);
                PacketWrapper<?> wrapper = PacketWrapper.createUniversalPacketWrapper(buffer, serverVersion());
                data.addAll(wrapper.readEntityMetadata());
            } finally {
                ByteBufHelper.release(buffer);
            }
        }
        return data;
    }

    private static ServerVersion serverVersion() {
        return PacketEvents.getAPI().getServerManager().getVersion();
    }

}
