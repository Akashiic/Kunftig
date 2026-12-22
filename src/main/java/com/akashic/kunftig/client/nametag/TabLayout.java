package com.akashic.kunftig.client.nametag;

/** The columns of recent versions' tab list (1.21.1's {@code PlayerTabOverlay#render}), with the players' heads. */
final class TabLayout {

    private static final int HEAD = 9;
    private static final int PING = 13;

    private TabLayout() {}

    static int columns(int players, int maxRows) {
        int columns = 1;
        while (rows(players, columns) > maxRows) {
            columns++;
        }
        return columns;
    }

    static int rows(int players, int columns) {
        return (players + columns - 1) / columns;
    }

    /** As wide as the widest name and score ask for, all of them within the screen less 50. */
    static int columnWidth(int columns, int nameWidth, int scoreWidth, int screenWidth) {
        return Math.min(columns * (HEAD + nameWidth + scoreWidth + PING), screenWidth - 50) / columns;
    }
}
