package dev.tommyjs.craftreel.replay.base.actor;

import com.github.retrooper.packetevents.manager.server.ServerVersion;
import com.github.retrooper.packetevents.wrapper.PacketWrapper;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerClearTitles;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerSetTitleSubtitle;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerSetTitleText;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerSetTitleTimes;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerTitle;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerTitle.TitleAction;
import dev.tommyjs.craftreel.protocol.title.Title;
import dev.tommyjs.craftreel.protocol.title.TitleUpdate;
import dev.tommyjs.craftreel.replay.TestPacketEvents;
import net.kyori.adventure.text.Component;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TitleActorTest {

    private static final Component SUBTITLE = Component.text("Fight!");

    @Test
    void sendsASubtitleOnItsOwn() {
        PacketWrapper<?> modern = only(packets(new TitleUpdate.Subtitle(SUBTITLE), ServerVersion.V_26_3));
        assertEquals(SUBTITLE, assertInstanceOf(WrapperPlayServerSetTitleSubtitle.class, modern).getSubtitle());

        WrapperPlayServerTitle legacy = assertInstanceOf(WrapperPlayServerTitle.class,
            only(packets(new TitleUpdate.Subtitle(SUBTITLE), ServerVersion.V_1_8_8)));
        assertEquals(TitleAction.SET_SUBTITLE, legacy.getAction());
        assertEquals(SUBTITLE, legacy.getSubtitle());
    }

    @Test
    void sendsTimesOnTheirOwn() {
        WrapperPlayServerSetTitleTimes modern = assertInstanceOf(WrapperPlayServerSetTitleTimes.class,
            only(packets(new TitleUpdate.Times(5, 40, 10), ServerVersion.V_26_3)));
        assertEquals(5, modern.getFadeInTicks());
        assertEquals(40, modern.getStayTicks());
        assertEquals(10, modern.getFadeOutTicks());

        WrapperPlayServerTitle legacy = assertInstanceOf(WrapperPlayServerTitle.class,
            only(packets(new TitleUpdate.Times(5, 40, 10), ServerVersion.V_1_8_8)));
        assertEquals(TitleAction.SET_TIMES_AND_DISPLAY, legacy.getAction());
        assertEquals(40, legacy.getStayTicks());
    }

    @Test
    void sendsATitleOnItsOwn() {
        Component title = Component.text("Round 2");
        assertEquals(title, assertInstanceOf(WrapperPlayServerSetTitleText.class,
            only(packets(new TitleUpdate.Text(title), ServerVersion.V_26_3))).getTitle());
        WrapperPlayServerTitle legacy = assertInstanceOf(WrapperPlayServerTitle.class,
            only(packets(new TitleUpdate.Text(title), ServerVersion.V_1_8_8)));
        assertEquals(TitleAction.SET_TITLE, legacy.getAction());
        assertEquals(title, legacy.getTitle());
    }

    @Test
    void clearsAndResets() {
        assertFalse(assertInstanceOf(WrapperPlayServerClearTitles.class,
            only(packets(new TitleUpdate.Clear(false), ServerVersion.V_26_3))).getReset());
        assertTrue(assertInstanceOf(WrapperPlayServerClearTitles.class,
            only(packets(new TitleUpdate.Clear(true), ServerVersion.V_26_3))).getReset());
        assertEquals(TitleAction.HIDE, assertInstanceOf(WrapperPlayServerTitle.class,
            only(packets(new TitleUpdate.Clear(false), ServerVersion.V_1_8_8))).getAction());
        assertEquals(TitleAction.RESET, assertInstanceOf(WrapperPlayServerTitle.class,
            only(packets(new TitleUpdate.Clear(true), ServerVersion.V_1_8_8))).getAction());
    }

    @Test
    void keepsSendingWholeTitles() {
        Title title = new Title(Component.text("Win"), SUBTITLE, 1, 2, 3);
        List<PacketWrapper<?>> modern = packets(title, ServerVersion.V_26_3);
        assertEquals(List.of(WrapperPlayServerSetTitleTimes.class, WrapperPlayServerSetTitleSubtitle.class,
            WrapperPlayServerSetTitleText.class), modern.stream().map(Object::getClass).toList());
        List<PacketWrapper<?>> legacy = packets(title, ServerVersion.V_1_8_8);
        assertEquals(List.of(TitleAction.SET_TIMES_AND_DISPLAY, TitleAction.SET_SUBTITLE, TitleAction.SET_TITLE),
            legacy.stream().map(packet -> ((WrapperPlayServerTitle) packet).getAction()).toList());
    }

    private static List<PacketWrapper<?>> packets(TitleUpdate update, ServerVersion version) {
        TestPacketEvents.use(version);
        return TitleActor.packets(update, version);
    }

    private static List<PacketWrapper<?>> packets(Title title, ServerVersion version) {
        TestPacketEvents.use(version);
        return TitleActor.packets(title, version);
    }

    private static PacketWrapper<?> only(List<PacketWrapper<?>> packets) {
        assertEquals(1, packets.size());
        return packets.get(0);
    }

}
