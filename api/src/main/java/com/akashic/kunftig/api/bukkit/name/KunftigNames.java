package com.akashic.kunftig.api.bukkit.name;

import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Team;

/**
 * The names of recent Minecraft in the tab list and over the head: any length, 24-bit colors, and the glyphs of the
 * client's resource pack. Requires the Kunftig mod on the server; players without it on their client keep seeing
 * vanilla's 16 characters and 16 colors.
 * <p>
 * Texts are formatted with {@code §}, and with {@code §x§r§r§g§g§b§b} for a 24-bit color, what
 * {@code ChatColor.of("#rrggbb")} gives in recent versions. {@code &} is not translated. The account name, the one of
 * commands and of the login, does not change and has 16 characters at most, as in recent Minecraft.
 *
 * @since API 17
 */
public final class KunftigNames {

    /** Implemented inside the mod; installed when the server starts. */
    public interface Provider {

        void setNick(Player player, String nick);

        String getNick(Player player);

        void setTabName(Player player, String name);

        String getTabName(Player player);

        void setPrefix(Team team, String prefix);

        void setSuffix(Team team, String suffix);

        boolean drawsNames(Player player);
    }

    private static volatile Provider provider;

    private KunftigNames() {}

    public static boolean isAvailable() {
        return provider != null;
    }

    /**
     * Shows {@code nick} in place of the player's name, over the head and in the tab list, between the prefix and the
     * suffix of the player's team; what comes before its first color takes the team's. It wins over the nick of
     * Essentials. Forgotten when the player leaves: set it again on join.
     *
     * @param nick the nick, or null for the player's name
     */
    public static void setNick(Player player, String nick) {
        provider().setNick(player, nick);
    }

    /** The nick set with {@link #setNick}, or null. */
    public static String getNick(Player player) {
        return provider().getNick(player);
    }

    /**
     * The player's whole line of the tab list, like recent Bukkit's {@code Player#setPlayerListName}: the team's prefix
     * and suffix and the nick are not added to it, and the name over the head stays. Forgotten when the player leaves.
     *
     * @param name the line, or null for the usual one
     */
    public static void setTabName(Player player, String name) {
        provider().setTabName(player, name);
    }

    /** The name set with {@link #setTabName}, or null. */
    public static String getTabName(Player player) {
        return provider().getTabName(player);
    }

    /** {@link Team#setPrefix} without Bukkit's limit of length. A name goes on in the color its prefix ends with. */
    public static void setPrefix(Team team, String prefix) {
        provider().setPrefix(team, prefix);
    }

    /** {@link Team#setSuffix} without Bukkit's limit of length. */
    public static void setSuffix(Team team, String suffix) {
        provider().setSuffix(team, suffix);
    }

    /** Whether the player's client draws these names (it says so a moment after joining). */
    public static boolean drawsNames(Player player) {
        return provider().drawsNames(player);
    }

    private static Provider provider() {
        Provider current = provider;
        if (current == null) {
            throw new IllegalStateException("KunftigNames is not available on this server");
        }
        return current;
    }

    /** Called by the mod. */
    public static void install(Provider implementation) {
        provider = implementation;
    }
}
