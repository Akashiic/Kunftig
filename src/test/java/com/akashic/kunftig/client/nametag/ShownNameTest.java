package com.akashic.kunftig.client.nametag;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import com.akashic.kunftig.common.text.ColorMode;
import com.akashic.kunftig.common.text.LegacyParser;

class ShownNameTest {

    private static String compose(String prefix, String nick, String suffix) {
        return ShownName.compose(prefix, LegacyParser.parseRelative(nick), suffix, ColorMode.RGB);
    }

    @Test
    void aNickWithoutColorTakesTheTeams() {
        assertEquals(
            "\u00a75VIP \u00a79\u00a7r\u00a79Apelido Longo Demais *",
            compose("\u00a75VIP \u00a79", "Apelido Longo Demais", " *"));
    }

    @Test
    void theSuffixDoesNotTakeTheNicksColor() {
        assertEquals("\u00a79\u00a7r\u00a7cApelido\u00a79 *", compose("\u00a79", "\u00a7cApelido", " *"));
    }

    @Test
    void withoutATeamTheNickStandsAlone() {
        assertEquals("\u00a7cApelido", compose("", "\u00a7cApelido", ""));
    }

    @Test
    void tabColumnsAreAsWideAsTheNamesAndStayOnTheScreen() {
        assertEquals(1, TabLayout.columns(20, 20));
        assertEquals(2, TabLayout.columns(21, 20));
        assertEquals(11, TabLayout.rows(21, 2));
        assertEquals(4, TabLayout.columns(80, 20));
        assertEquals(9 + 200 + 13, TabLayout.columnWidth(1, 200, 0, 427));
        assertEquals((427 - 50) / 4, TabLayout.columnWidth(4, 200, 0, 427));
    }

    @Test
    void theRenderersCodesAreAnsweredWithTheWholeColor() {
        int[] palette = new int[32];
        for (int i = 0; i < 32; i++) {
            palette[i] = i;
        }
        HexColors hex = new HexColors();
        hex.begin("\u00a7ca\u00a7l\u00a7x\u00a7f\u00a7f\u00a78\u00a70\u00a70\u00a70b\u00a7r\u00a79c\u00a7");
        assertEquals(12, hex.color(palette, 12));
        for (int i = 0; i < 7; i++) {
            assertEquals(0xFF8000, hex.color(palette, 15));
        }
        assertEquals(9, hex.color(palette, 9));
        hex.begin("\u00a7x\u00a7f\u00a7f\u00a78\u00a70\u00a70\u00a70b");
        assertEquals(0x3F2000, hex.color(palette, 31));
    }
}
