package com.akashic.kunftig.bukkit.suggest;

import org.bukkit.Bukkit;

import com.akashic.kunftig.suggest.SuggestServer;

/**
 * The chat suggestions on Thermos/Crucible: a plugin's command hides the mod's or vanilla's of the same name, whose
 * usage must not be shown for it. Loaded reflectively, only where Bukkit exists.
 */
public final class BukkitSuggestBridge {

    private BukkitSuggestBridge() {}

    /** Called reflectively by the mod at start-up. */
    public static void install() {
        SuggestServer.INSTANCE.setPluginCommands(name -> Bukkit.getPluginCommand(name) != null);
    }
}
