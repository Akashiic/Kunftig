package com.akashic.kunftig.client.nametag;

import java.util.Arrays;
import java.util.function.UnaryOperator;

import com.akashic.kunftig.common.text.LegacyText;

/**
 * Spigot's {@code §x§r§r§g§g§b§b} for the game's own font renderer. It reads the seven codes as seven colors, one
 * after the other: {@code §x}, unknown, as white, and each digit as one of the 16. So the last of them is answered with
 * the 24-bit color instead, and the letters after it are drawn in it. One text is drawn at a time, on the client's
 * thread.
 */
public final class HexColors {

    private static volatile boolean works;

    /** For each color code of the text being drawn, in order: the color to use, or -1 for the renderer's own. */
    private int[] colors = new int[16];
    private int count;
    private int next;

    /** Whether the game's font renderer went through here: another one may have replaced it. */
    public static boolean works() {
        return works;
    }

    /** A text starts being drawn. */
    public void begin(String s) {
        next = 0;
        count = 0;
        if (s.indexOf(LegacyText.SECTION) < 0) {
            return;
        }
        for (int i = 0; i + 1 < s.length(); i++) {
            if (s.charAt(i) != LegacyText.SECTION) {
                continue;
            }
            if (LegacyText.isHexSequence(s, i)) {
                int rgb = 0;
                for (int digit = 0; digit < 6; digit++) {
                    rgb = rgb << 4 | Character.digit(s.charAt(i + 3 + digit * 2), 16);
                }
                for (int code = 0; code < 7; code++) {
                    add(rgb);
                }
                i += LegacyText.HEX_SEQUENCE_LENGTH - 1;
            } else {
                // the codes from k to o and r are formats; everything else is a color, or white when it is unknown
                if ("klmnor".indexOf(Character.toLowerCase(s.charAt(i + 1))) < 0) {
                    add(-1);
                }
                i++;
            }
        }
    }

    private void add(int color) {
        if (count == colors.length) {
            colors = Arrays.copyOf(colors, count * 2);
        }
        colors[count++] = color;
    }

    /** The color of the text's next color code, where the renderer reads its own from {@code palette[index]}. */
    public int color(int[] palette, int index) {
        works = true;
        int color = next < count ? colors[next] : -1;
        next++;
        if (color < 0) {
            return palette[index];
        }
        return index >= 16 ? (color & 0xFCFCFC) >> 2 : color; // the second half of the palette is the shadows'
    }

    /**
     * A text through another mod's filter, except for its 24-bit colors, which stay as they are: Hodgepodge changes
     * each
     * into the nearest of the 16 when Angelica is not there. Those of its own codes ({@code §u}, a shadow's color, and
     * {@code §g}, a gradient's two) are left to it.
     */
    public static String keeping(String text, UnaryOperator<String> filter) {
        StringBuilder out = new StringBuilder(text.length());
        int from = 0;
        int i = 0;
        while (i + 1 < text.length()) {
            if (LegacyText.isHexSequence(text, i)) {
                out.append(filter.apply(text.substring(from, i)))
                    .append(text, i, i + LegacyText.HEX_SEQUENCE_LENGTH);
                i += LegacyText.HEX_SEQUENCE_LENGTH;
                from = i;
                continue;
            }
            char c = text.charAt(i);
            char code = c == LegacyText.SECTION || c == '&' ? Character.toLowerCase(text.charAt(i + 1)) : 0;
            int own = code == 'g' ? 2 : code == 'u' ? 1 : 0;
            i += own > 0 ? 2 : 1;
            for (; own > 0 && LegacyText.isHexSequence(text, i); own--) {
                i += LegacyText.HEX_SEQUENCE_LENGTH;
            }
        }
        return out.append(filter.apply(text.substring(from)))
            .toString();
    }
}
