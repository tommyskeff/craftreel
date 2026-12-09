package dev.tommyjs.craftreel.replay.base.actor;

import com.github.retrooper.packetevents.protocol.player.ClientVersion;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SidebarBoardTest {

    @Test
    void picksLegacyLinesForClientsBefore1203() {
        assertTrue(SidebarBoard.legacyClient(ClientVersion.V_1_8));
        assertTrue(SidebarBoard.legacyClient(ClientVersion.V_1_12_2));
        assertTrue(SidebarBoard.legacyClient(ClientVersion.V_1_20_2));
        assertTrue(SidebarBoard.legacyClient(ClientVersion.UNKNOWN));
        assertTrue(SidebarBoard.legacyClient(null));
        assertFalse(SidebarBoard.legacyClient(ClientVersion.V_1_20_3));
        assertFalse(SidebarBoard.legacyClient(ClientVersion.getLatest()));
    }

    @Test
    void shortLinesStayInThePrefix() {
        assertArrayEquals(new String[]{"\u00a7aKills: 3", ""}, PacketSidebarBoard.splitLegacy("\u00a7aKills: 3"));
        assertArrayEquals(new String[]{"", ""}, PacketSidebarBoard.splitLegacy(""));
    }

    @Test
    void longLinesCarryTheirColourIntoTheSuffix() {
        String[] parts = PacketSidebarBoard.splitLegacy("\u00a7e\u00a7lRed Team: \u00a7a12 alive");
        assertEquals("\u00a7e\u00a7lRed Team: \u00a7a", parts[0]);
        assertEquals("\u00a7a12 alive", parts[1]);
    }

    @Test
    void carriesBoldIntoTheSuffix() {
        String[] parts = PacketSidebarBoard.splitLegacy("\u00a7b\u00a7lMap: Sandstorm Valley");
        assertEquals("\u00a7b\u00a7lMap: Sandsto", parts[0]);
        assertEquals("\u00a7b\u00a7lrm Valley", parts[1]);
    }

    @Test
    void neverSplitsAColourCode() {
        String[] parts = PacketSidebarBoard.splitLegacy("abcdefghijklmno\u00a7bpqrs");
        assertEquals("abcdefghijklmno", parts[0]);
        assertEquals("\u00a7bpqrs", parts[1]);
        for (String part : parts) {
            assertTrue(part.length() <= 16);
            assertFalse(part.endsWith("\u00a7"));
        }
    }

    @Test
    void suffixIsCappedAt16Characters() {
        String[] parts = PacketSidebarBoard.splitLegacy("\u00a7c" + "x".repeat(40));
        assertEquals(16, parts[0].length());
        assertEquals("\u00a7c" + "x".repeat(14), parts[1]);
    }

    @Test
    void lastColorsKeepsFormattingAfterTheColour() {
        assertEquals("\u00a7a\u00a7l", PacketSidebarBoard.lastColors("\u00a7cfoo \u00a7abar\u00a7lbaz"));
        assertEquals("\u00a7r", PacketSidebarBoard.lastColors("\u00a7lfoo\u00a7r"));
        assertEquals("", PacketSidebarBoard.lastColors("plain"));
    }

    @Test
    void legacyEntriesAreUniqueAndInvisible() {
        Set<String> entries = new HashSet<>();
        for (int line = 0; line < 32; line++) {
            String entry = PacketSidebarBoard.legacyEntry(line);
            assertTrue(entries.add(entry), entry);
            assertTrue(entry.length() <= 40);
            assertTrue(entry.replaceAll("\u00a7.", "").isEmpty(), entry);
        }
    }

}
