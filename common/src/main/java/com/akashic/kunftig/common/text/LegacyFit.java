package com.akashic.kunftig.common.text;

/**
 * Fits a long or 24-bit team prefix or suffix into the few characters a client without Kunftig reads (16 in
 * vanilla 1.7.10, which disconnects on more): colors go to the nearest of the 16, the text is cut without splitting a
 * code, and a prefix keeps the formatting it leaves for the name.
 */
public final class LegacyFit {

    private LegacyFit() {}

    /** Whether vanilla 1.7.10 can take {@code s} as it is. */
    public static boolean fits(String s, int maxChars) {
        return s.length() <= maxChars && !hasHex(s);
    }

    public static boolean hasHex(String s) {
        for (int i = s.indexOf(LegacyText.SECTION); i >= 0; i = s.indexOf(LegacyText.SECTION, i + 1)) {
            if (LegacyText.isHexSequence(s, i)) {
                return true;
            }
        }
        return false;
    }

    public static String prefix(String s, int maxChars) {
        if (fits(s, maxChars)) {
            return s;
        }
        LegacyParser.Parsed parsed = LegacyParser.parse(s, Style.EMPTY);
        String text = LegacyRenderer.render(parsed.component, ColorMode.LEGACY);
        String tail = new LegacyRenderer(ColorMode.LEGACY).assumeUnknownStyle()
            .applyStyle(parsed.endStyle)
            .toString();
        if (parsed.endStyle.color() != null) {
            tail = tail.substring(2); // the color ends the decorations by itself: no reset before it
        }
        // Formatting that the kept text already ends with is not repeated.
        if (text.length() <= maxChars && LegacyParser.parse(text, Style.EMPTY).endStyle.equals(legacy(parsed.endStyle))) {
            return text;
        }
        if (tail.length() > maxChars) {
            tail = tail.substring(0, maxChars / 2 * 2);
        }
        return LegacyText.truncate(text, maxChars - tail.length()) + tail;
    }

    public static String suffix(String s, int maxChars) {
        if (fits(s, maxChars)) {
            return s;
        }
        return LegacyText.truncate(LegacyRenderer.render(LegacyParser.parse(s, Style.EMPTY).component, ColorMode.LEGACY), maxChars);
    }

    private static Style legacy(Style style) {
        return style.color() == null ? style : style.withColor(style.color().nearestLegacy());
    }
}
