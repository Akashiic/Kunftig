package com.akashic.kunftig.bukkit.names;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.scoreboard.ScorePlayerTeam;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

import com.akashic.kunftig.Kunftig;
import com.akashic.kunftig.KunftigConfig;
import com.akashic.kunftig.api.bukkit.name.KunftigNames;
import com.akashic.kunftig.bukkit.fishing.CraftBridge;
import com.akashic.kunftig.names.NameServer;

/**
 * {@link KunftigNames} on Thermos/Crucible, and what the plugins there say of the names: TAB's teams and tab list
 * names, Essentials' nicks. Loaded reflectively, only where Bukkit exists.
 */
public final class BukkitNameBridge implements KunftigNames.Provider, NameServer.Platform {

    private final TabPlugin tab = new TabPlugin();
    private final EssentialsNicks essentials = new EssentialsNicks();
    private MethodHandle scoreboardHandle;

    private BukkitNameBridge() {}

    /** Called reflectively by the mod at start-up. */
    public static void install() {
        if (NameServer.disabled()) {
            return;
        }
        BukkitNameBridge bridge = new BukkitNameBridge();
        NameServer.INSTANCE.setPlatform(bridge);
        KunftigNames.install(bridge);
        Kunftig.LOG.info("Kunftig names: Bukkit API enabled (KunftigNames)");
    }

    // ------------------------------------------------------------------ KunftigNames

    private static EntityPlayerMP online(Player player) {
        Entity handle = CraftBridge.handle(player);
        if (!(handle instanceof EntityPlayerMP)) {
            throw new IllegalArgumentException("Not an online player: " + player);
        }
        return (EntityPlayerMP) handle;
    }

    @Override
    public void setNick(Player player, String nick) {
        NameServer.INSTANCE.setNick(online(player).getUniqueID(), nick);
    }

    @Override
    public String getNick(Player player) {
        return NameServer.INSTANCE.nick(player.getUniqueId());
    }

    @Override
    public void setTabName(Player player, String name) {
        NameServer.INSTANCE.setTabName(online(player).getUniqueID(), name);
    }

    @Override
    public String getTabName(Player player) {
        return NameServer.INSTANCE.tabName(player.getUniqueId());
    }

    @Override
    public void setPrefix(Team team, String prefix) {
        if (prefix == null) {
            throw new IllegalArgumentException("prefix is null");
        }
        handle(team).setNamePrefix(prefix);
    }

    @Override
    public void setSuffix(Team team, String suffix) {
        if (suffix == null) {
            throw new IllegalArgumentException("suffix is null");
        }
        handle(team).setNameSuffix(suffix);
    }

    @Override
    public boolean drawsNames(Player player) {
        return NameServer.INSTANCE.speaks(online(player));
    }

    private ScorePlayerTeam handle(Team team) {
        if (!Bukkit.isPrimaryThread()) {
            throw new IllegalStateException("KunftigNames.setPrefix and setSuffix must be used on the main thread");
        }
        Scoreboard board = team.getScoreboard();
        try {
            if (scoreboardHandle == null) {
                scoreboardHandle = MethodHandles.publicLookup()
                    .findVirtual(
                        board.getClass(),
                        "getHandle",
                        MethodType.methodType(net.minecraft.scoreboard.Scoreboard.class));
            }
            ScorePlayerTeam handle = ((net.minecraft.scoreboard.Scoreboard) scoreboardHandle.invoke(board))
                .getTeam(team.getName());
            if (handle == null) {
                throw new IllegalStateException("The team was unregistered: " + team.getName());
            }
            return handle;
        } catch (RuntimeException | Error e) {
            throw e;
        } catch (Throwable e) {
            throw new IllegalStateException("Not a Bukkit hybrid server (CraftScoreboard#getHandle missing)", e);
        }
    }

    // ------------------------------------------------------------------ NameServer.Platform

    private static Player bukkit(EntityPlayerMP player) {
        return (Player) CraftBridge.bukkitEntity(player);
    }

    @Override
    public String[] team(EntityPlayerMP viewer, String team) {
        return KunftigConfig.tabPluginNames ? tab.team(viewer.getUniqueID(), team) : null;
    }

    @Override
    public String tabName(EntityPlayerMP viewer, EntityPlayerMP player) {
        return KunftigConfig.tabPluginNames ? tab.tabName(viewer.getUniqueID(), player.getUniqueID()) : null;
    }

    @Override
    public String nick(EntityPlayerMP player) {
        return KunftigConfig.essentialsNicks ? essentials.nick(bukkit(player)) : null;
    }

    @Override
    public String entry(EntityPlayerMP player) {
        return bukkit(player).getPlayerListName();
    }

    @Override
    public boolean canSee(EntityPlayerMP viewer, EntityPlayerMP player) {
        return bukkit(viewer).canSee(bukkit(player));
    }

    /** The plugin when it is there and running. */
    static Plugin running(String name) {
        Plugin plugin = Bukkit.getPluginManager()
            .getPlugin(name);
        return plugin != null && plugin.isEnabled() ? plugin : null;
    }
}
