package com.akashic.kunftig.suggest;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * The syntax of 1.7.10's own commands, written the way 1.13+ knows its commands (as a tree with literals), by the
 * translation key of their usage. Grammar in {@link CommandTree}.
 */
final class VanillaUsages {

    private static final Map<String, String[]> TREES = new HashMap<>();

    private VanillaUsages() {}

    /** The paths of a command whose usage is {@code key}, or null when it is not one of vanilla's. */
    static String[] of(String key) {
        return TREES.get(key);
    }

    static Map<String, String[]> all() {
        return Collections.unmodifiableMap(TREES);
    }

    private static void put(String name, String... paths) {
        TREES.put("commands." + name + ".usage", paths);
    }

    static {
        put("achievement", "give <stat_name> [<player>]");
        put("ban", "<name> [<reason...>]");
        put("banip", "<target> [<reason...>]");
        put("banlist", "[ips|players]");
        put("clear", "[<player>] [<item>] [<data>]");
        put("debug", "start|stop");
        put("defaultgamemode", "<mode>");
        put("deop", "<player>");
        put("difficulty", "<difficulty>");
        put("downfall", "");
        put("effect", "<player> clear", "<player> <effect> [<seconds>] [<amplifier>]");
        put("enchant", "<player> <enchantment> [<level>]");
        put("gamemode", "<mode> [<player>]");
        put("gamerule", "<rule> [<value>]");
        put("give", "<player> <item> [<amount>] [<data>] [<dataTag...>]");
        put("help", "[<command>]");
        put("kick", "<player> [<reason...>]");
        put("kill", "");
        put("me", "<action...>");
        put("message", "<player> <message...>");
        put("op", "<player>");
        put("players", "");
        put("playsound", "<sound> <player> [<x>] [<y>] [<z>] [<volume>] [<pitch>] [<minimumVolume>]");
        put("publish", "");
        put("save", "[flush]");
        put("save-off", "");
        put("save-on", "");
        put("say", "<message...>");
        put(
            "scoreboard",
            "objectives list",
            "objectives add <name> <criteria> [<displayName...>]",
            "objectives remove <objective>",
            "objectives setdisplay <slot> [<objective>]",
            "players set|add|remove <player> <objective> <score>",
            "players reset <player>",
            "players list [<player>]",
            "teams list [<team>]",
            "teams add <team> [<displayName...>]",
            "teams remove|empty <team>",
            "teams join <team> [<players...>]",
            "teams leave [<players...>]",
            "teams option <team> friendlyfire|color|seeFriendlyInvisibles <value>");
        put("seed", "");
        put("setblock", "<x> <y> <z> <block> [<dataValue>] [destroy|keep|replace] [<dataTag...>]");
        put("setidletimeout", "<minutes>");
        put("setworldspawn", "", "<x> <y> <z>");
        put("spawnpoint", "[<player>]", "<player> <x> <y> <z>");
        put("spreadplayers", "<x> <z> <spreadDistance> <maxRange> <respectTeams> <players...>");
        put("stop", "");
        put("summon", "<entity> [<x>] [<y>] [<z>] [<dataTag...>]");
        put("tellraw", "<player> <message...>");
        put("testfor", "<player>");
        put("testforblock", "<x> <y> <z> <block> [<dataValue>] [<dataTag...>]");
        put("time", "set day|night", "set <time>", "add <time>");
        put("tp", "<destination>", "<player> <destination>", "<x> <y> <z>", "<player> <x> <y> <z>");
        put("unban", "<name>");
        put("unbanip", "<address>");
        put("weather", "clear|rain|thunder [<duration>]");
        put("whitelist", "on|off|list|reload", "add|remove <player>");
        put("xp", "<amount> [<player>]");
    }
}
