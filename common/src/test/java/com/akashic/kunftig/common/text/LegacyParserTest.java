package com.akashic.kunftig.common.text;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class LegacyParserTest {

    private static final String HEX = "\u00a7x\u00a71\u00a72\u00a7a\u00a7B\u00a7c\u00a7d";

    @Test
    void colorsEndDecorationsAndResetEndsEverything() {
        LegacyParser.Parsed p = LegacyParser.parse("\u00a75\u00a7lOB\u00a79EL\u00a7rISK\u00a7o", Style.EMPTY);
        assertEquals("OBELISK", p.component.plainText());
        assertEquals(Style.of(TextColor.legacy('5'), TextDecoration.BOLD), p.component.children().get(0).style());
        assertEquals(Style.of(TextColor.legacy('9')), p.component.children().get(1).style());
        assertEquals(Style.EMPTY, p.component.children().get(2).style());
        assertEquals(Style.of(null, TextDecoration.ITALIC), p.endStyle);
    }

    @Test
    void readsTwentyFourBitColorsAndTheStyleLeftForTheName() {
        LegacyParser.Parsed p = LegacyParser.parse("A" + HEX, Style.EMPTY);
        assertEquals(Component.text("A"), p.component);
        assertEquals(0x12ABCD, p.endStyle.color().value());
    }

    @Test
    void goesOnFromTheGivenStyle() {
        Style start = Style.of(TextColor.rgb(0x123456), TextDecoration.BOLD);
        assertEquals(Component.text(" x", start), LegacyParser.parse(" x", start).component);
    }

    @Test
    void aRelativeTextInheritsUntilItsFirstColor() {
        Component nick = LegacyParser.parseRelative("a\u00a7cb\u00a7rc");
        Component parent = Component.of(
            "",
            Style.of(TextColor.legacy('9'), TextDecoration.BOLD),
            java.util.Collections.singletonList(nick));
        assertEquals(
            "\u00a79\u00a7la\u00a7r\u00a7cb\u00a79\u00a7lc",
            LegacyRenderer.render(parent, ColorMode.RGB));
    }

    @Test
    void whatItReadsIsWrittenBackTheSame() {
        String s = HEX.toLowerCase() + "\u00a7lLongo \u00a7r\u00a7cnome \ue001\ud83d\ude00";
        assertEquals(s, LegacyRenderer.render(LegacyParser.parse(s, Style.EMPTY).component, ColorMode.RGB));
    }

    @Test
    void danglingAndUnknownCodesAreDropped() {
        assertEquals(Component.text("ab"), LegacyParser.parse("a\u00a7zb\u00a7", Style.EMPTY).component);
    }

    @Test
    void aShortTextFitsAsItIs() {
        assertEquals("\u00a75\u00a7lOBELISK\u00a79", LegacyFit.prefix("\u00a75\u00a7lOBELISK\u00a79", 16));
    }

    @Test
    void aLongPrefixIsCutButStillColorsTheName() {
        String cut = LegacyFit.prefix("\u00a76[Administrador Geral] \u00a7b\u00a7l", 16);
        assertEquals("\u00a76[Administr\u00a7b\u00a7l", cut);
        assertEquals(
            Style.of(TextColor.legacy('b'), TextDecoration.BOLD),
            LegacyParser.parse(cut, Style.EMPTY).endStyle);
    }

    @Test
    void twentyFourBitColorsAreRoundedForVanilla() {
        assertEquals("\u00a7cVIP \u00a7a", LegacyFit.prefix("\u00a7x\u00a7f\u00a7f\u00a75\u00a70\u00a75\u00a70VIP \u00a7a", 16));
        String suffix = LegacyFit.suffix(" " + HEX + "um sufixo bem comprido", 16);
        assertTrue(suffix.length() <= 16 && !LegacyFit.hasHex(suffix), suffix);
    }

    @Test
    void whateverIsCutFits() {
        String s = HEX + "\u00a7k\u00a7l\u00a7m\u00a7n\u00a7oabc \ud83d\ude00\ud83d\ude00\u00a7c\u00a7lxyz " + HEX + "\u00a7k\u00a7l\u00a7m\u00a7n\u00a7o";
        for (int from = 0; from < s.length(); from++) {
            for (int to = from; to <= s.length(); to++) {
                assertTrue(LegacyFit.prefix(s.substring(from, to), 16).length() <= 16);
                assertTrue(LegacyFit.suffix(s.substring(from, to), 16).length() <= 16);
            }
        }
    }
}
