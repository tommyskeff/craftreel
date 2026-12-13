package dev.tommyjs.craftreel.protocol.marker;

import dev.tommyjs.craftreel.util.ByteBufUtil;
import dev.tommyjs.reel.track.codec.Codec;
import io.netty.buffer.ByteBuf;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

public class MarkerListCodec implements Codec<MarkerList> {

    @Override
    public void encode(@NotNull ByteBuf buffer, @NotNull MarkerList value) {
        ByteBufUtil.writeVarInt(buffer, value.markers().size());
        value.markers().forEach(marker -> MarkerCodec.write(buffer, marker));
    }

    @Override
    public @NotNull MarkerList decode(@NotNull ByteBuf buffer) {
        int count = ByteBufUtil.readVarInt(buffer);
        List<Marker> markers = new ArrayList<>(count);
        for (int index = 0; index < count; index++) {
            markers.add(MarkerCodec.read(buffer));
        }
        return new MarkerList(markers);
    }

}
