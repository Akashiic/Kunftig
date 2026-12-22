package com.akashic.kunftig.client.nametag;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class HexColorsTest {

    private static final String RED = "\u00a7x\u00a7f\u00a7f\u00a70\u00a70\u00a70\u00a70";
    private static final String BLUE = "\u00a7x\u00a70\u00a70\u00a70\u00a70\u00a7f\u00a7f";

    private static String filtered(String text) {
        return HexColors.keeping(text, part -> part.isEmpty() ? "" : "<" + part + ">");
    }

    @Test
    void theColorsPassUntouchedAndTheRestIsFiltered() {
        assertEquals("<a>" + RED + "<b>" + BLUE, filtered("a" + RED + "b" + BLUE));
        assertEquals("<plain>", filtered("plain"));
    }

    @Test
    void theOtherModsOwnCodesAreLeftToIt() {
        assertEquals("<\u00a7u" + RED + "a>" + BLUE + "<b>", filtered("\u00a7u" + RED + "a" + BLUE + "b"));
        assertEquals("<\u00a7g" + RED + BLUE + "a>" + BLUE, filtered("\u00a7g" + RED + BLUE + "a" + BLUE));
    }

    @Test
    void eachCodeOfAColorAnswersWithIt() {
        int[] palette = new int[32];
        palette[4] = 0xAA0000;
        HexColors colors = new HexColors();
        colors.begin(RED + "a\u00a7l\u00a74b");
        for (int code = 0; code < 7; code++) {
            assertEquals(0xFF0000, colors.color(palette, 15));
        }
        assertEquals(0xAA0000, colors.color(palette, 4));
    }
}
