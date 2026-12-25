package com.akashic.kunftig.firstperson;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.play.server.S3FPacketCustomPayload;

import com.akashic.kunftig.KunftigConfig;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * The server's side of the lower sneaking eyes. What a player aims at is worked out on both sides, so both must lower
 * the eyes or neither: the server says it can ({@code CameraWire.RULE_SNEAK_EYES}), and does it only for the clients
 * that answer.
 */
public final class SneakEyes {

    public static final SneakEyes INSTANCE = new SneakEyes();

    /** Implemented by the connection, which outlives the player's entity. */
    public interface Peer {

        boolean kunftig$lowersEyes();
    }

    private SneakEyes() {}

    public static boolean disabled() {
        return Boolean.getBoolean("kunftig.firstPerson.disable");
    }

    /** Whether the player's pose is 1.21.1's crouch. */
    public static boolean crouches(EntityPlayer player) {
        return player.isSneaking() && !player.capabilities.isFlying && !player.isRiding() && !player.isPlayerSleeping();
    }

    /** Sets what the player's eyes are raised (or, below 0, lowered) by. */
    public static void raise(EntityPlayer player, float by) {
        if (player instanceof EyeDrop.Holder) {
            EyeDrop drop = ((EyeDrop.Holder) player).kunftig$eyeDrop();
            if (drop.added() != by) {
                player.eyeHeight = drop.apply(player.eyeHeight, by);
            }
        }
    }

    @SubscribeEvent
    public void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (KunftigConfig.sneakEyeHeight && event.player instanceof EntityPlayerMP
            && ((EntityPlayerMP) event.player).playerNetServerHandler != null) {
            ((EntityPlayerMP) event.player).playerNetServerHandler.sendPacket(
                new S3FPacketCustomPayload(CameraWire.CHANNEL, CameraWire.rules(CameraWire.RULE_SNEAK_EYES)));
        }
    }

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof EntityPlayerMP) {
            Object connection = ((EntityPlayerMP) event.player).playerNetServerHandler;
            boolean lowers = KunftigConfig.sneakEyeHeight && connection instanceof Peer
                && ((Peer) connection).kunftig$lowersEyes();
            raise(event.player, lowers && crouches(event.player) ? -EyeDrop.SNEAKING : 0.0F);
        }
    }
}
