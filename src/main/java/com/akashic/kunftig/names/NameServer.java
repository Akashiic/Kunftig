package com.akashic.kunftig.names;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S3EPacketTeams;
import net.minecraft.network.play.server.S3FPacketCustomPayload;
import net.minecraft.server.MinecraftServer;

import com.akashic.kunftig.Kunftig;
import com.akashic.kunftig.KunftigConfig;
import com.akashic.kunftig.Tags;
import com.akashic.kunftig.common.protocol.KnpCodec;
import com.akashic.kunftig.common.protocol.KnpDecodeException;
import com.akashic.kunftig.common.protocol.KnpMessage;
import com.akashic.kunftig.common.protocol.KnpProtocol;
import com.akashic.kunftig.common.text.LegacyFit;
import com.akashic.kunftig.mixin.mixins.names.S3EPacketTeamsAccessor;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * The server's side of the long, 24-bit names of recent versions, in the tab list and over the head. Vanilla's team
 * packet carries 16 characters of prefix and of suffix and 16 colors; a client with Kunftig is told the whole texts
 * just before each of those packets (the Kunftig Nametag Protocol), and everybody else still gets a packet he can read
 * ({@link #fitPrefix}). It also tells each client the nicks and the tab list names.
 * <p>
 * Teams are followed at the connection, whoever writes them: vanilla's scoreboard, Bukkit's, or a plugin that sends
 * its own packets (TAB), from any thread.
 */
public final class NameServer {

    public static final NameServer INSTANCE = new NameServer();

    /** Ticks between two looks at who is called what. */
    private static final int INTERVAL = 5;
    /** What vanilla's client reads of a prefix or suffix; more than that disconnects it. */
    private static final int VANILLA_LIMIT = 16;
    /** NecroTempus 2.2 raised it on both sides, and requires itself on both. */
    private static final int NECROTEMPUS_LIMIT = 32;
    private static final int NAME_CACHE = 512;

    private static volatile int limit;

    /** What only a Bukkit server knows. */
    public interface Platform {

        /** The whole prefix and suffix that a plugin meant for a team of this viewer, or null: what the packet says. */
        default String[] team(EntityPlayerMP viewer, String team) {
            return null;
        }

        /** The name a plugin gave the player in this viewer's tab list, or null. */
        default String tabName(EntityPlayerMP viewer, EntityPlayerMP player) {
            return null;
        }

        /** The player's nick from a plugin, or null. */
        default String nick(EntityPlayerMP player) {
            return null;
        }

        /** The name the player's tab list entry is sent with. */
        default String entry(EntityPlayerMP player) {
            return player.getCommandSenderName();
        }

        default boolean canSee(EntityPlayerMP viewer, EntityPlayerMP player) {
            return true;
        }
    }

    /** What one connection was told, or will be when its client says it has Kunftig. */
    private static final class Viewer {

        boolean speaks;
        final Map<String, KnpMessage.TeamStyle> teams = new LinkedHashMap<>();
        final Map<String, KnpMessage.PlayerName> names = new HashMap<>();
    }

    private final Map<NetHandlerPlayServer, Viewer> viewers = new WeakHashMap<>();
    private final Map<UUID, String> nicks = new ConcurrentHashMap<>();
    private final Map<UUID, String> tabNames = new ConcurrentHashMap<>();
    /** Server thread only. */
    private final Map<String, String> json = new LinkedHashMap<String, String>(64, 0.75f, true) {

        private static final long serialVersionUID = 1L;

        @Override
        protected boolean removeEldestEntry(Map.Entry<String, String> eldest) {
            return size() > NAME_CACHE;
        }
    };
    private volatile Platform platform = new Platform() {};
    private int tick;

    private NameServer() {}

    public static boolean disabled() {
        return Boolean.getBoolean("kunftig.names.disable");
    }

    public void setPlatform(Platform platform) {
        this.platform = platform;
    }

    // ------------------------------------------------------------------ what plugins set

    public void setNick(UUID player, String nick) {
        put(nicks, player, nick);
    }

    public String nick(UUID player) {
        return nicks.get(player);
    }

    public void setTabName(UUID player, String name) {
        put(tabNames, player, name);
    }

    public String tabName(UUID player) {
        return tabNames.get(player);
    }

    private static void put(Map<UUID, String> map, UUID player, String value) {
        if (value == null) {
            map.remove(player);
        } else {
            map.put(player, value);
        }
    }

    /** Whether the player's client said it draws these names. */
    public boolean speaks(EntityPlayerMP player) {
        Viewer viewer = viewer(player.playerNetServerHandler, false);
        return viewer != null && viewer.speaks;
    }

    // ------------------------------------------------------------------ vanilla's packet

    /** The prefix as the packet can carry it (called while it is written, on the network's threads). */
    public static String fitPrefix(String prefix) {
        return LegacyFit.prefix(prefix, limit());
    }

    public static String fitSuffix(String suffix) {
        return LegacyFit.suffix(suffix, limit());
    }

    private static int limit() {
        int l = limit;
        if (l == 0) {
            l = NameServer.class.getClassLoader()
                .getResource(
                    "io/github/cruciblemc/necrotempus/modules/mixin/mixins/minecraft/S3EPacketTeamsMixin.class")
                == null ? VANILLA_LIMIT : NECROTEMPUS_LIMIT;
            limit = l;
        }
        return l;
    }

    // ------------------------------------------------------------------ the connection

    private Viewer viewer(NetHandlerPlayServer connection, boolean create) {
        synchronized (viewers) {
            Viewer viewer = viewers.get(connection);
            if (viewer == null && create) {
                viewer = new Viewer();
                viewers.put(connection, viewer);
            }
            return viewer;
        }
    }

    /** Called before every packet of a connection, on whatever thread sends it. */
    public void onSend(NetHandlerPlayServer connection, Packet packet) {
        if (!(packet instanceof S3EPacketTeams) || !KunftigConfig.longNames) {
            return;
        }
        S3EPacketTeamsAccessor p = (S3EPacketTeamsAccessor) packet;
        int mode = p.kunftig$mode();
        if (mode < 0 || mode > 2) {
            return; // members joining and leaving
        }
        try {
            String team = p.kunftig$team();
            KnpMessage.TeamStyle style = mode == 1 ? null : style(connection.playerEntity, team, p);
            Viewer viewer = viewer(connection, true);
            synchronized (viewer) {
                KnpMessage.TeamStyle old = style == null ? viewer.teams.remove(team) : viewer.teams.put(team, style);
                if (!viewer.speaks || (style == null ? old == null : style.equals(old))) {
                    return;
                }
                send(connection, style == null ? new KnpMessage.TeamStyleRemove(team) : style);
            }
        } catch (RuntimeException | LinkageError e) { // never the packet's own way
            Kunftig.LOG.error("Kunftig: could not tell the whole style of a team", e);
        }
    }

    /** The whole style of a team, or null when vanilla's packet already says it all. */
    private KnpMessage.TeamStyle style(EntityPlayerMP viewer, String team, S3EPacketTeamsAccessor packet) {
        String prefix = packet.kunftig$prefix();
        String suffix = packet.kunftig$suffix();
        String[] whole = platform.team(viewer, team);
        if (whole != null) {
            prefix = whole[0];
            suffix = whole[1];
        }
        if (team.length() > KnpProtocol.MAX_TEAM_NAME
            || (LegacyFit.fits(prefix, VANILLA_LIMIT) && LegacyFit.fits(suffix, VANILLA_LIMIT))) {
            return null;
        }
        return NameText.team(team, prefix, suffix);
    }

    /** A message on the protocol's channel from a client. */
    public void onPayload(NetHandlerPlayServer connection, byte[] data) {
        if (!KunftigConfig.longNames || data == null) {
            return;
        }
        KnpMessage.Serverbound message;
        try {
            message = KnpCodec.decodeServerbound(data);
        } catch (KnpDecodeException e) {
            Kunftig.LOG.debug("Kunftig: ignoring a malformed names message", e);
            return;
        }
        if (!(message instanceof KnpMessage.Hello)) {
            return;
        }
        int version = KnpProtocol
            .negotiate(((KnpMessage.Hello) message).minVersion, ((KnpMessage.Hello) message).maxVersion);
        if (version < 0) {
            return;
        }
        String mine = Kunftig.NAME + "/" + Tags.VERSION;
        Viewer viewer = viewer(connection, true);
        synchronized (viewer) {
            viewer.speaks = true;
            // The client forgets everything on this answer, so all of it is said again.
            send(
                connection,
                new KnpMessage.HelloAck(
                    version,
                    mine.substring(0, Math.min(mine.length(), KnpProtocol.MAX_VERSION_STRING))));
            for (KnpMessage.TeamStyle style : viewer.teams.values()) {
                send(connection, style);
            }
            for (KnpMessage.PlayerName name : viewer.names.values()) {
                send(connection, name);
            }
        }
    }

    private static void send(NetHandlerPlayServer connection, KnpMessage.Clientbound message) {
        connection.sendPacket(new S3FPacketCustomPayload(KnpProtocol.CHANNEL, KnpCodec.encode(message)));
    }

    // ------------------------------------------------------------------ nicks and tab list names

    @SubscribeEvent
    public void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        nicks.remove(event.player.getUniqueID());
        tabNames.remove(event.player.getUniqueID());
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !KunftigConfig.longNames || ++tick % INTERVAL != 0) {
            return;
        }
        List<EntityPlayerMP> players = new ArrayList<>();
        for (Object o : MinecraftServer.getServer()
            .getConfigurationManager().playerEntityList) {
            players.add((EntityPlayerMP) o);
        }
        try {
            tellNames(players);
        } catch (RuntimeException | LinkageError e) {
            if (tick % (INTERVAL * 1200) == INTERVAL) {
                Kunftig.LOG.error("Kunftig: could not tell the players' names", e);
            }
        }
    }

    private void tellNames(List<EntityPlayerMP> players) {
        List<KnpMessage.PlayerName> common = new ArrayList<>(players.size());
        for (EntityPlayerMP player : players) {
            String nick = nicks.get(player.getUniqueID());
            if (nick == null) {
                nick = platform.nick(player);
            }
            common.add(message(player, json(nick), json(tabNames.get(player.getUniqueID()))));
        }
        for (EntityPlayerMP to : players) {
            NetHandlerPlayServer connection = to.playerNetServerHandler;
            Viewer viewer = connection == null ? null : viewer(connection, false);
            if (viewer == null || !viewer.speaks) {
                continue; // told when his client says hello: this comes back in a few ticks
            }
            Map<String, KnpMessage.PlayerName> now = new HashMap<>();
            for (int i = 0; i < players.size(); i++) {
                EntityPlayerMP player = players.get(i);
                KnpMessage.PlayerName name = common.get(i);
                String own = platform.tabName(to, player);
                if (own != null) {
                    name = message(player, name.nickJson, json(own));
                }
                if (!name.isEmpty() && (player == to || platform.canSee(to, player))) {
                    now.put(name.player, name);
                }
            }
            synchronized (viewer) {
                for (Iterator<String> it = viewer.names.keySet()
                    .iterator(); it.hasNext();) {
                    String player = it.next();
                    if (!now.containsKey(player)) {
                        it.remove();
                        send(connection, new KnpMessage.PlayerName(player, null, null, null));
                    }
                }
                for (KnpMessage.PlayerName name : now.values()) {
                    if (!name.equals(viewer.names.put(name.player, name))) {
                        send(connection, name);
                    }
                }
            }
        }
    }

    private KnpMessage.PlayerName message(EntityPlayerMP player, String nickJson, String tabJson) {
        String name = player.getCommandSenderName();
        String entry = platform.entry(player);
        if (entry == null || entry.equals(name) || entry.length() > KnpProtocol.MAX_PLAYER_NAME) {
            entry = null;
        }
        return new KnpMessage.PlayerName(name, nickJson, tabJson, entry);
    }

    private String json(String legacy) {
        return legacy == null ? null : json.computeIfAbsent(legacy, NameText::name);
    }
}
