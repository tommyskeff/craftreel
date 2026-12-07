package dev.tommyjs.craftreel.platform.v26_3.record;

import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.protocol.entity.data.EntityData;
import com.github.retrooper.packetevents.wrapper.PacketWrapper;
import dev.tommyjs.craftreel.platform.packet.EntityDataCodec;
import dev.tommyjs.craftreel.platform.v26_3.NmsCodecs;
import io.netty.buffer.Unpooled;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.syncher.SynchedEntityData;
import org.jetbrains.annotations.NotNull;

import java.nio.ByteBuffer;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class MetadataEncoder {

    private static final int TERMINATOR = 0xFF;
    private static final int CACHE_SIZE = 4096;

    private final Map<ByteBuffer, byte[]> cache = new LinkedHashMap<>(CACHE_SIZE, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<ByteBuffer, byte[]> eldest) {
            return size() > CACHE_SIZE;
        }
    };

    synchronized @NotNull Map<Integer, byte[]> encode(@NotNull List<SynchedEntityData.DataValue<?>> values) {
        Map<Integer, byte[]> entries = new LinkedHashMap<>();
        for (SynchedEntityData.DataValue<?> value : values) {
            byte[] raw = raw(value);
            ByteBuffer key = ByteBuffer.wrap(raw);
            byte[] entry = cache.get(key);
            if (entry == null) {
                entry = reencode(raw, value.id());
                if (entry == null) {
                    continue;
                }
                cache.put(key, entry);
            }
            entries.put(value.id(), entry);
        }
        return entries;
    }

    private static byte[] raw(SynchedEntityData.DataValue<?> value) {
        RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), NmsCodecs.registries());
        try {
            value.write(buffer);
            byte[] bytes = new byte[buffer.readableBytes()];
            buffer.readBytes(bytes);
            return bytes;
        } finally {
            buffer.release();
        }
    }

    private static byte[] reencode(byte[] raw, int index) {
        io.netty.buffer.ByteBuf buffer = Unpooled.buffer(raw.length + 1);
        try {
            buffer.writeBytes(raw);
            buffer.writeByte(TERMINATOR);
            PacketWrapper<?> wrapper = PacketWrapper.createUniversalPacketWrapper(buffer,
                PacketEvents.getAPI().getServerManager().getVersion());
            List<EntityData<?>> data = wrapper.readEntityMetadata();
            if (data.size() != 1) {
                return null;
            }
            return EntityDataCodec.encode(data).get(index);
        } catch (RuntimeException e) {
            return null;
        } finally {
            buffer.release();
        }
    }

}
