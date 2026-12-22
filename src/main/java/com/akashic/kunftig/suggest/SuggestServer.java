package com.akashic.kunftig.suggest;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.WeakHashMap;
import java.util.function.Predicate;
import java.util.regex.Pattern;

import net.minecraft.command.ICommand;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.network.play.server.S3FPacketCustomPayload;
import net.minecraft.server.MinecraftServer;

import com.akashic.kunftig.Kunftig;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * The server's side of the chat suggestions: the commands a player may use, with their usages, and the completions of
 * a text, both from {@code MinecraftServer#getPossibleCompletions}, the same method as vanilla's Tab (so permissions,
 * plugins' completers and their events apply). As in 1.13+, a player gets at most one answer per tick, to his newest
 * question. Server thread only.
 */
public final class SuggestServer {

    public static final SuggestServer INSTANCE = new SuggestServer();

    /** Ticks between two lists of commands for one player: it goes over all of them. */
    private static final int LIST_INTERVAL = 20;
    /** (Minecraft's own ways of removing these are only in the client's jar.) */
    private static final Pattern COLORS = Pattern.compile("\u00a7.?");

    private static final class Asked {

        SuggestWire.Ask ask;
        Long list;
        int listedAt = -LIST_INTERVAL;
    }

    private final Map<NetHandlerPlayServer, Asked> asked = new WeakHashMap<>();
    private Predicate<String> pluginCommand = name -> false;
    private int tick;

    private SuggestServer() {}

    /** On Bukkit servers: whether a plugin owns the command of that name. */
    public void setPluginCommands(Predicate<String> test) {
        pluginCommand = test;
    }

    /** A message on {@link SuggestWire#CHANNEL} from a client. */
    public void onPayload(NetHandlerPlayServer player, byte[] data) {
        SuggestWire.Ask ask = SuggestWire.readAsk(data);
        Long list = SuggestWire.readList(data);
        if (ask == null && list == null) {
            return;
        }
        Asked a = asked.computeIfAbsent(player, p -> new Asked());
        if (ask != null) {
            a.ask = ask;
        } else {
            a.list = list;
        }
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        tick++;
        for (Map.Entry<NetHandlerPlayServer, Asked> e : asked.entrySet()) {
            NetHandlerPlayServer connection = e.getKey();
            Asked a = e.getValue();
            if (!connection.func_147362_b()
                .isChannelOpen()) {
                continue; // gone: the map forgets the connection by itself
            }
            if (a.list != null && tick - a.listedAt >= LIST_INTERVAL) {
                long known = a.list;
                a.list = null;
                a.listedAt = tick;
                Map<String, String> commands = commands(connection.playerEntity);
                if (SuggestWire.hash(commands) == known) {
                    send(connection, SuggestWire.same());
                } else {
                    for (byte[] part : SuggestWire.commands(commands)) {
                        send(connection, part);
                    }
                }
            }
            if (a.ask != null) {
                SuggestWire.Ask ask = a.ask;
                a.ask = null;
                List<SuggestWire.Entry> entries = new ArrayList<>();
                for (String s : complete(connection.playerEntity, ask.text)) {
                    entries.add(new SuggestWire.Entry(s, null));
                }
                send(connection, SuggestWire.answer(ask.id, ask.text.lastIndexOf(' ') + 1, ask.text.length(), entries));
            }
        }
    }

    private static void send(NetHandlerPlayServer connection, byte[] data) {
        connection.sendPacket(new S3FPacketCustomPayload(SuggestWire.CHANNEL, data));
    }

    private static List<String> complete(EntityPlayerMP player, String text) {
        List<String> out = new ArrayList<>();
        try {
            List<?> found = MinecraftServer.getServer()
                .getPossibleCompletions(player, text);
            for (Object o : found == null ? Collections.emptyList() : found) {
                String s = o == null ? ""
                    : COLORS.matcher(o.toString())
                        .replaceAll("");
                if (!s.isEmpty()) {
                    out.add(s);
                }
            }
        } catch (RuntimeException | LinkageError e) { // a mod's or a plugin's completer
            // without the text: it is the client's, and 1.7.10's log4j expands what it finds in one
            Kunftig.LOG.error("Kunftig: a command failed to complete for {}", player.getCommandSenderName(), e);
        }
        return out;
    }

    /** The commands the player may use, sorted, each with its usage ("" for a plugin's or an unknown one). */
    private Map<String, String> commands(EntityPlayerMP player) {
        Map<?, ?> forge = MinecraftServer.getServer()
            .getCommandManager()
            .getCommands();
        Map<String, String> out = new LinkedHashMap<>();
        for (String s : new TreeSet<>(complete(player, "/"))) {
            String name = s.startsWith("/") ? s.substring(1) : s;
            if (name.isEmpty() || name.indexOf(' ') >= 0) {
                continue;
            }
            String usage = null;
            Object command = forge.get(name);
            if (command instanceof ICommand && !pluginCommand.test(name)) {
                try {
                    usage = ((ICommand) command).getCommandUsage(player);
                } catch (RuntimeException | LinkageError e) {
                    Kunftig.LOG.debug("Kunftig: /{} has no usage", name, e);
                }
            }
            out.put(name, usage == null ? "" : usage);
        }
        return out;
    }
}
