package com.akashic.kunftig.bukkit.names;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.bukkit.plugin.Plugin;

import com.akashic.kunftig.Kunftig;
import com.akashic.kunftig.common.text.ColorMode;
import com.akashic.kunftig.common.text.LegacyRenderer;
import com.akashic.kunftig.common.text.Style;
import com.akashic.kunftig.common.text.TextColor;
import com.akashic.kunftig.common.text.TextDecoration;

/**
 * What the plugin TAB (5.x) means to show each player. On 1.7.10 it cuts prefixes and suffixes to 16 characters and
 * rounds its colors to the 16 as it writes the packet, and it has no way to send a tab list name; the whole texts stay
 * in its memory, updated before each packet, and are read from there without compiling against it. Any thread.
 */
final class TabPlugin {

    private static final String SHARED = "me.neznamy.tab.shared.";

    /** The handles into one load of the plugin; all of them take and give plain objects. */
    private static final class Access {

        final MethodHandle instance;
        final MethodHandle player;
        final MethodHandle scoreboard;
        final MethodHandle tabList;
        final Class<?> safeScoreboard;
        final Field teams;
        final MethodHandle prefix;
        final MethodHandle suffix;
        final Class<?> trackedTabList;
        final MethodHandle displayNames;
        final MethodHandle modifier;
        final MethodHandle extra;
        final Class<?> textComponent;
        final MethodHandle text;
        final MethodHandle color;
        final MethodHandle rgb;
        final MethodHandle[] decorations = new MethodHandle[TextDecoration.all().length];

        Access(ClassLoader loader) throws ReflectiveOperationException {
            Class<?> tab = type(loader, "TAB");
            Class<?> tabPlayer = type(loader, "platform.TabPlayer");
            Class<?> component = type(loader, "chat.component.TabComponent");
            Class<?> style = type(loader, "chat.TabStyle");
            Class<?> textColor = type(loader, "chat.TabTextColor");
            Class<?> team = type(loader, "platform.decorators.SafeScoreboard$Team");
            MethodHandles.Lookup lookup = MethodHandles.publicLookup();
            instance = lookup.findStatic(tab, "getInstance", MethodType.methodType(tab))
                .asType(MethodType.methodType(Object.class));
            player = lookup.findVirtual(tab, "getPlayer", MethodType.methodType(tabPlayer, UUID.class))
                .asType(MethodType.methodType(Object.class, Object.class, UUID.class));
            scoreboard = getter(tabPlayer, "getScoreboard", type(loader, "platform.Scoreboard"));
            tabList = getter(tabPlayer, "getTabList", type(loader, "platform.TabList"));
            safeScoreboard = type(loader, "platform.decorators.SafeScoreboard");
            teams = safeScoreboard.getDeclaredField("teams");
            teams.setAccessible(true);
            prefix = getter(team, "getPrefix", component);
            suffix = getter(team, "getSuffix", component);
            trackedTabList = type(loader, "platform.decorators.TrackedTabList");
            displayNames = getter(trackedTabList, "getForcedDisplayNames", Map.class);
            modifier = getter(component, "getModifier", style);
            extra = getter(component, "getExtra", List.class);
            textComponent = type(loader, "chat.component.TabTextComponent");
            text = getter(textComponent, "getText", String.class);
            color = getter(style, "getColor", textColor);
            rgb = getter(textColor, "getRgb", int.class);
            for (TextDecoration decoration : TextDecoration.all()) {
                decorations[decoration.ordinal()] = getter(style, name(decoration), Boolean.class);
            }
        }

        private static String name(TextDecoration decoration) {
            switch (decoration) {
                case BOLD:
                    return "getBold";
                case ITALIC:
                    return "getItalic";
                case UNDERLINED:
                    return "getUnderlined";
                case STRIKETHROUGH:
                    return "getStrikethrough";
                default:
                    return "getObfuscated";
            }
        }

        private static Class<?> type(ClassLoader loader, String name) throws ClassNotFoundException {
            return Class.forName(SHARED + name, false, loader);
        }

        private static MethodHandle getter(Class<?> of, String name, Class<?> type)
            throws ReflectiveOperationException {
            return MethodHandles.publicLookup()
                .findVirtual(of, name, MethodType.methodType(type))
                .asType(MethodType.methodType(Object.class, Object.class));
        }
    }

    /** The plugin {@link #access} is of: another one after a reload. */
    private Plugin of;
    private volatile Access access;

    /** The whole prefix and suffix of a team that TAB made for this viewer, or null. */
    String[] team(UUID viewer, String team) {
        Access a = access();
        if (a == null) {
            return null;
        }
        try {
            Object player = player(a, viewer);
            Object scoreboard = player == null ? null : a.scoreboard.invoke(player);
            if (!a.safeScoreboard.isInstance(scoreboard)) {
                return null;
            }
            Object found = ((Map<?, ?>) a.teams.get(scoreboard)).get(team);
            return found == null ? null
                : new String[] { legacy(a, a.prefix.invoke(found)), legacy(a, a.suffix.invoke(found)) };
        } catch (Throwable e) {
            failed(e);
            return null;
        }
    }

    /** The name TAB gave a player in this viewer's tab list, or null. */
    String tabName(UUID viewer, UUID player) {
        Access a = access();
        if (a == null) {
            return null;
        }
        try {
            Object to = player(a, viewer);
            Object list = to == null ? null : a.tabList.invoke(to);
            if (!a.trackedTabList.isInstance(list)) {
                return null;
            }
            Object name = ((Map<?, ?>) a.displayNames.invoke(list)).get(player);
            return name == null ? null : legacy(a, name);
        } catch (Throwable e) {
            failed(e);
            return null;
        }
    }

    private static Object player(Access a, UUID id) throws Throwable {
        Object tab = a.instance.invoke();
        return tab == null ? null : a.player.invoke(tab, id);
    }

    private Access access() {
        Plugin plugin = BukkitNameBridge.running("TAB");
        if (plugin == null) {
            return null;
        }
        if (plugin != of) {
            synchronized (this) {
                if (plugin != of) {
                    access = null;
                    try {
                        access = new Access(
                            plugin.getClass()
                                .getClassLoader());
                        Kunftig.LOG
                            .info("Kunftig names: TAB's prefixes and suffixes are sent whole, with their colors");
                    } catch (ReflectiveOperationException | LinkageError e) {
                        failed(e);
                    }
                    of = plugin;
                }
            }
        }
        return access;
    }

    private void failed(Throwable e) {
        access = null;
        Kunftig.LOG.warn("Kunftig names: this version of TAB could not be read; its names stay cut to 16", e);
    }

    // ------------------------------------------------------------------ its components

    private static String legacy(Access a, Object component) throws Throwable {
        LegacyRenderer out = new LegacyRenderer(ColorMode.RGB);
        append(a, component, Style.EMPTY, out);
        return out.toString();
    }

    /** (Runs without text count too: the format a prefix ends with is the name's.) */
    private static void append(Access a, Object component, Style parent, LegacyRenderer out) throws Throwable {
        Object modifier = a.modifier.invoke(component);
        Object color = a.color.invoke(modifier);
        Style style = Style.EMPTY.withColor(color == null ? null : TextColor.rgb((Integer) a.rgb.invoke(color)));
        for (TextDecoration decoration : TextDecoration.all()) {
            style = style.withDecoration(decoration, (Boolean) a.decorations[decoration.ordinal()].invoke(modifier));
        }
        style = style.inheritFrom(parent);
        out.applyStyle(style);
        if (a.textComponent.isInstance(component)) {
            out.appendRun((String) a.text.invoke(component), style);
        }
        List<?> extra = (List<?>) a.extra.invoke(component);
        if (extra != null) {
            for (Object child : extra) {
                append(a, child, style, out);
            }
        }
    }
}
