package dev.tommyjs.craftreel.converter.data;

import com.github.retrooper.packetevents.manager.server.ServerVersion;
import com.github.retrooper.packetevents.protocol.color.Color;
import com.github.retrooper.packetevents.protocol.particle.data.ParticleBlockStateData;
import com.github.retrooper.packetevents.protocol.particle.data.ParticleColorData;
import com.github.retrooper.packetevents.protocol.particle.data.ParticleData;
import com.github.retrooper.packetevents.protocol.particle.data.ParticleDustData;
import com.github.retrooper.packetevents.protocol.particle.data.ParticleItemStackData;
import com.github.retrooper.packetevents.protocol.particle.data.ParticleSpellData;
import com.github.retrooper.packetevents.protocol.particle.type.ParticleType;
import com.github.retrooper.packetevents.protocol.particle.type.ParticleTypes;
import com.github.retrooper.packetevents.protocol.player.ClientVersion;
import com.github.retrooper.packetevents.protocol.world.states.WrappedBlockState;
import com.github.retrooper.packetevents.wrapper.PacketWrapper;
import dev.tommyjs.arcade.mcv.mappings.ConversionReport;
import dev.tommyjs.craftreel.converter.legacy.LegacyItem;
import dev.tommyjs.craftreel.protocol.world.ParticleEvent;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class ParticleConversion {

    private static final String NAMESPACE = "minecraft:";
    private static final int WHITE = 0xFFFFFFFF;

    private final ConversionReport report;
    private final ItemConversion items;
    private final BlockConversion blocks;

    public ParticleConversion(@NotNull ConversionReport report, @NotNull ItemConversion items,
                              @NotNull BlockConversion blocks) {
        this.report = report;
        this.items = items;
        this.blocks = blocks;
    }

    public @Nullable ParticleEvent upgrade(@NotNull ParticleEvent event) {
        LegacyParticle legacy = LegacyParticle.byName(event.particle());
        String modernName = legacy == null ? null : legacy.modernName();
        ParticleType<?> type = modernName == null ? null : ParticleTypes.getByName(NAMESPACE + modernName);
        if (type == null) {
            report.warn("dropped 1.8 particle " + event.particle() + " that 26.3 does not have");
            return null;
        }
        int[] arguments = legacy.arguments(event.particle());
        ParticleEvent moved = event;
        ParticleData data = switch (modernName) {
            case "item" -> itemData(arguments);
            case "block" -> new ParticleBlockStateData(WrappedBlockState.getByGlobalId(ClientVersion.V_26_3,
                blocks.upgradeCombined(arguments[0]), false));
            case "dust" -> {
                moved = withoutColourOffsets(event);
                yield dustData(event);
            }
            case "entity_effect" -> {
                moved = withoutColourOffsets(event);
                yield new ParticleColorData(colour(event) | 0xFF000000);
            }
            case "effect", "instant_effect" -> new ParticleSpellData(new Color(WHITE), 1);
            default -> null;
        };
        if (data == null && legacy.argumentCount() > 0) {
            report.warn("dropped 1.8 particle " + event.particle() + " whose data could not be converted");
            return null;
        }
        byte[] encoded = data == null ? null : encode(type, data);
        if (data != null && encoded == null) {
            report.warn("dropped 1.8 particle " + event.particle() + " that packetevents could not write");
            return null;
        }
        return new ParticleEvent(NAMESPACE + modernName, encoded == null || encoded.length == 0 ? null : encoded,moved.x(), moved.y(), moved.z(),
            moved.offsetX(), moved.offsetY(), moved.offsetZ(), moved.speed(), moved.count());
    }

    public @Nullable ParticleEvent downgrade(@NotNull ParticleEvent event) {
        String name = event.particle().startsWith(NAMESPACE) ? event.particle().substring(NAMESPACE.length())
            : event.particle();
        LegacyParticle legacy = LegacyParticle.byModernName(name);
        ParticleType<?> type = ParticleTypes.getByName(NAMESPACE + name);
        if (legacy == null || type == null) {
            report.warn("dropped 26.3 particle " + event.particle() + " that 1.8 does not have");
            return null;
        }
        ParticleData data = event.data() == null ? null : decode(type, event.data());
        if (legacy.argumentCount() == 0) {
            if (data instanceof ParticleDustData dust) {
                report.warn("moved the colour of a 26.3 dust particle into its offsets for 1.8");
                return new ParticleEvent(legacy.legacyName(), null, event.x(), event.y(), event.z(),
                    dust.getRed(), dust.getGreen(), dust.getBlue(), 1, 0);
            }
            if (data instanceof ParticleColorData colour && event.count() <= 1) {
                int rgb = colour.getColor();
                return new ParticleEvent(legacy.legacyName(), null, event.x(), event.y(), event.z(),
                    (rgb >> 16 & 0xFF) / 255f, (rgb >> 8 & 0xFF) / 255f, (rgb & 0xFF) / 255f, 1, 0);
            }
            return new ParticleEvent(legacy.legacyName(), null, event.x(), event.y(), event.z(),
                event.offsetX(), event.offsetY(), event.offsetZ(), event.speed(), event.count());
        }
        int[] arguments = switch (data) {
            case ParticleItemStackData item -> itemArguments(item);
            case ParticleBlockStateData block -> new int[]{blocks.downgradeCombined(block.getBlockState()
                .getGlobalId())};
            case null, default -> null;
        };
        if (arguments == null) {
            report.warn("dropped 26.3 particle " + event.particle() + " whose data could not be converted");
            return null;
        }
        return new ParticleEvent(legacy.legacyName(arguments), null, event.x(), event.y(), event.z(),
            event.offsetX(), event.offsetY(), event.offsetZ(), event.speed(), event.count());
    }

    private @Nullable ParticleData itemData(int[] arguments) {
        LegacyItem legacy = new LegacyItem(arguments[0], 1, arguments[1], null);
        com.github.retrooper.packetevents.protocol.item.ItemStack modern = items.upgrade(legacy.toPacketEvents());
        return modern.isEmpty() ? null : new ParticleItemStackData(modern);
    }

    private int @Nullable [] itemArguments(ParticleItemStackData data) {
        com.github.retrooper.packetevents.protocol.item.ItemStack legacy = items.downgrade(data.getItemStack());
        if (legacy.isEmpty()) {
            return null;
        }
        LegacyItem item = LegacyItem.of(legacy);
        return new int[]{item.id(), item.data()};
    }

    private ParticleData dustData(ParticleEvent event) {
        if (event.count() != 0) {
            report.warn("used red for a 1.8 dust particle without a colour");
            return new ParticleDustData(1, 1, 0, 0);
        }
        return new ParticleDustData(1, event.offsetX() == 0 ? 1 : event.offsetX(), event.offsetY(),
            event.offsetZ());
    }

    private static int colour(ParticleEvent event) {
        if (event.count() != 0) {
            return WHITE;
        }
        int red = Math.round(Math.clamp(event.offsetX(), 0, 1) * 255);
        int green = Math.round(Math.clamp(event.offsetY(), 0, 1) * 255);
        int blue = Math.round(Math.clamp(event.offsetZ(), 0, 1) * 255);
        return red << 16 | green << 8 | blue;
    }

    private static ParticleEvent withoutColourOffsets(ParticleEvent event) {
        if (event.count() != 0) {
            return event;
        }
        return new ParticleEvent(event.particle(), null, event.x(), event.y(), event.z(), 0, 0, 0, 0, 1);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static byte @Nullable [] encode(ParticleType type, ParticleData data) {
        ByteBuf buffer = Unpooled.buffer();
        try {
            PacketWrapper<?> wrapper = PacketWrapper.createUniversalPacketWrapper(buffer, ServerVersion.V_26_3);
            type.writeData(wrapper, data);
            byte[] bytes = new byte[buffer.readableBytes()];
            buffer.readBytes(bytes);
            return bytes;
        } catch (RuntimeException exception) {
            return null;
        } finally {
            buffer.release();
        }
    }

    private @Nullable ParticleData decode(ParticleType<?> type, byte[] data) {
        ByteBuf buffer = Unpooled.wrappedBuffer(data);
        try {
            PacketWrapper<?> wrapper = PacketWrapper.createUniversalPacketWrapper(buffer, ServerVersion.V_26_3);
            return type.readData(wrapper);
        } catch (RuntimeException exception) {
            report.warn("could not read the data of 26.3 particle " + type.getName());
            return null;
        } finally {
            buffer.release();
        }
    }

}
