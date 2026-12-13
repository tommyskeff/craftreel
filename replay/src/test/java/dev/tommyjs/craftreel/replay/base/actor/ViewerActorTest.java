package dev.tommyjs.craftreel.replay.base.actor;

import com.github.retrooper.packetevents.manager.server.ServerVersion;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerActionBar;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerChatMessage;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerInitializeWorldBorder;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerWorldBorder;
import dev.tommyjs.craftreel.protocol.viewer.ViewerBorder;
import net.kyori.adventure.text.Component;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

class ViewerActorTest {

    @Test
    void actionBarsUseThePacketOfTheServerVersion() {
        Component text = Component.text("+1 kill");
        WrapperPlayServerActionBar modern = assertInstanceOf(WrapperPlayServerActionBar.class,
            ViewerActor.actionBar(text, ServerVersion.V_26_3));
        assertEquals(text, modern.getActionBarText());
        assertInstanceOf(WrapperPlayServerChatMessage.class, ViewerActor.actionBar(text, ServerVersion.V_1_16_5));
        assertInstanceOf(WrapperPlayServerChatMessage.class, ViewerActor.actionBar(text, ServerVersion.V_1_8_8));
    }

    @Test
    void bordersUseThePacketOfTheServerVersion() {
        ViewerBorder border = new ViewerBorder(10, -20, 64);
        WrapperPlayServerInitializeWorldBorder modern = assertInstanceOf(WrapperPlayServerInitializeWorldBorder.class,
            ViewerActor.border(border, ServerVersion.V_26_3));
        assertEquals(10, modern.getX());
        assertEquals(64, modern.getNewDiameter());
        WrapperPlayServerWorldBorder legacy = assertInstanceOf(WrapperPlayServerWorldBorder.class,
            ViewerActor.border(border, ServerVersion.V_1_8_8));
        assertEquals(-20, legacy.getCenterZ());
        assertEquals(64, legacy.getNewRadius());
    }

}
