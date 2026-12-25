package com.akashic.kunftig.client.firstperson;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityClientPlayerMP;
import net.minecraft.entity.Entity;
import net.minecraft.network.play.client.C17PacketCustomPayload;

import com.akashic.kunftig.KunftigConfig;
import com.akashic.kunftig.firstperson.CameraWire;
import com.akashic.kunftig.firstperson.EyeDrop;
import com.akashic.kunftig.firstperson.SmoothDouble;
import com.akashic.kunftig.firstperson.SneakEyes;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * The state behind 1.21.1's camera ({@code Camera}, {@code GameRenderer} and {@code MouseHandler}): eyes that come down
 * smoothly to sneak, the side a hit came from, and the cinematic camera's filter. Client thread.
 */
public final class CameraMotion {

    public static final CameraMotion INSTANCE = new CameraMotion();

    /** The server lowers this player's eyes to sneak, so aiming follows the camera. */
    private static boolean serverLowers;
    private static float hurtYaw;

    private final SmoothDouble smoothYaw = new SmoothDouble();
    private final SmoothDouble smoothPitch = new SmoothDouble();
    private long lastTurn;

    private Entity viewer;
    private float drop;
    private float prevDrop;
    /** {@code ySize} of the tick before: 1.7.10's own lowering, already in the player's place. */
    private float prevSize;

    private CameraMotion() {}

    public static boolean on() {
        return KunftigConfig.firstPersonCamera;
    }

    /** A new connection: 1.7.10's eyes until the server says otherwise. */
    public static void joined() {
        hurtYaw = 0.0F;
        serverLowersEyes(false);
    }

    /** The server's words on {@link CameraWire#CHANNEL}. */
    public static void receive(byte[] payload) {
        CameraWire.Message message = CameraWire.read(payload);
        if (message == null) {
            return;
        }
        if (message.op == CameraWire.RULES) {
            serverLowersEyes((message.rules & CameraWire.RULE_SNEAK_EYES) != 0);
        } else {
            hurtYaw = message.yaw;
        }
    }

    private static void serverLowersEyes(boolean lowers) {
        serverLowers = lowers;
        EntityClientPlayerMP player = Minecraft.getMinecraft().thePlayer;
        if (serverLowers && player != null) {
            player.sendQueue.addToSendQueue(new C17PacketCustomPayload(CameraWire.CHANNEL, CameraWire.sneakEyes()));
        }
    }

    /** Where the last hit on the local player came from; 1.7.10's client always has 0 for it. */
    public static float hurtYaw(Entity viewer, float vanilla) {
        return on() && viewer == Minecraft.getMinecraft().thePlayer ? hurtYaw : vanilla;
    }

    private static float dropOf(EntityClientPlayerMP player) {
        if (!SneakEyes.crouches(player)) {
            return 0.0F;
        }
        return serverLowers ? EyeDrop.SNEAKING : EyeDrop.OLD_SNEAKING;
    }

    /** Once a tick, before the player moves: {@code Camera#tick}. */
    public void tick() {
        EntityClientPlayerMP player = Minecraft.getMinecraft().thePlayer;
        if (player == null) {
            viewer = null;
            return;
        }
        float target = dropOf(player);
        if (viewer != player) {
            viewer = player;
            drop = target;
        }
        prevDrop = drop;
        drop += (target - drop) * 0.5F;
        prevSize = player.ySize;
    }

    /** How much lower than 1.7.10's the camera is. */
    public float lower(Entity viewed, float partial) {
        if (viewed != viewer || !on() && !serverLowers) {
            return 0.0F;
        }
        return prevDrop + (drop - prevDrop) * partial - (prevSize + (viewed.ySize - prevSize) * partial);
    }

    /** What 1.7.10's place for the eyes lacks to be 1.21.1's, for what is not smoothed: aiming, the fishing line. */
    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (event.phase == TickEvent.Phase.END && event.player == mc.thePlayer) {
            SneakEyes.raise(event.player, serverLowers ? event.player.ySize - dropOf(mc.thePlayer) : 0.0F);
        }
    }

    /**
     * The cinematic camera's turn for this frame.
     *
     * @param yaw   the mouse's own turn, sensitivity included
     * @param pitch the same
     */
    public double[] cinematic(double yaw, double pitch) {
        long now = System.nanoTime();
        double seconds = (now - lastTurn) / 1.0E9D;
        if (seconds > 0.5D) {
            // It was off (or the game was in a screen): nothing is left to turn.
            smoothYaw.reset();
            smoothPitch.reset();
            seconds = 0.0D;
        }
        lastTurn = now;
        double sensitivity = Minecraft.getMinecraft().gameSettings.mouseSensitivity * 0.6D + 0.2D;
        double share = Math.min(1.0D, seconds * sensitivity * sensitivity * sensitivity * 8.0D);
        return new double[] { smoothYaw.next(yaw, share), smoothPitch.next(pitch, share) };
    }
}
