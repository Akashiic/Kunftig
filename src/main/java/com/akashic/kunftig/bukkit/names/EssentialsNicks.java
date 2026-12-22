package com.akashic.kunftig.bukkit.names;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import com.akashic.kunftig.Kunftig;

/** The nicks of Essentials' {@code /nick}, read from the plugin without compiling against it. Server thread only. */
final class EssentialsNicks {

    /** The plugin the handles are of: another one after a reload. */
    private Plugin of;
    private MethodHandle getUser;
    private MethodHandle getNickname;

    String nick(Player player) {
        Plugin plugin = BukkitNameBridge.running("Essentials");
        if (plugin == null) {
            return null;
        }
        try {
            if (plugin != of) {
                of = plugin;
                getUser = null;
                Class<?> user = Class.forName(
                    "com.earth2me.essentials.User",
                    false,
                    plugin.getClass()
                        .getClassLoader());
                MethodHandles.Lookup lookup = MethodHandles.publicLookup();
                getNickname = lookup.findVirtual(user, "getNickname", MethodType.methodType(String.class))
                    .asType(MethodType.methodType(String.class, Object.class));
                getUser = lookup.findVirtual(plugin.getClass(), "getUser", MethodType.methodType(user, Player.class))
                    .asType(MethodType.methodType(Object.class, Object.class, Player.class));
                Kunftig.LOG.info("Kunftig names: Essentials' nicks are shown over the head and in the tab list");
            }
            if (getUser == null) {
                return null;
            }
            Object user = (Object) getUser.invokeExact((Object) plugin, player);
            return user == null ? null : (String) getNickname.invokeExact(user);
        } catch (Throwable e) {
            getUser = null;
            Kunftig.LOG.warn("Kunftig names: this Essentials' nicks could not be read", e);
            return null;
        }
    }
}
