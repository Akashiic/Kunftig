package com.akashic.kunftig.combat;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.network.play.server.S3FPacketCustomPayload;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import com.akashic.kunftig.KunftigConfig;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;

/**
 * Whether the attack charge weighs on the damage ({@code Player#attack} of 1.9+). The server decides
 * ({@code combat.attackCooldown}) and tells Kunftig clients on join, with one byte on {@link #CHANNEL}: the client
 * needs it only to predict whether a sprinting hit stops the sprint. Until told, a client plays by 1.7.10's rules.
 */
public final class ChargeRule {

    public static final ChargeRule INSTANCE = new ChargeRule();
    public static final String CHANNEL = "kunftig:combat";
    private static final byte ON = 1;

    private static volatile boolean client;

    private ChargeRule() {}

    public static boolean disabled() {
        return Boolean.getBoolean("kunftig.combat.disable");
    }

    /** Client: a new connection starts with 1.7.10's rules. */
    public static void resetClient() {
        client = false;
    }

    /** Client: the server's announcement. */
    public static void receive(byte[] payload) {
        client = payload != null && payload.length >= 1 && payload[0] == ON;
    }

    /** The charge of the player's attack under way when the rule applies to it; null when 1.7.10's rules do. */
    public static AttackCharge applied(EntityPlayer player) {
        boolean on = player.worldObj != null && player.worldObj.isRemote ? client : KunftigConfig.attackCooldown;
        return on ? AttackCharge.of(player) : null;
    }

    /** The end of the player's tick, on either side. */
    public static void tick(EntityPlayer player) {
        AttackCharge charge = AttackCharge.of(player);
        if (charge != null) {
            ItemStack held = player.getCurrentEquippedItem();
            boolean wears = held == null || held.isItemStackDamageable() || !held.getHasSubtypes();
            charge.tick(held == null ? null : held.getItem(), wears ? 0 : held.getItemDamage());
        }
    }

    @SubscribeEvent
    public void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (KunftigConfig.attackCooldown && event.player instanceof EntityPlayerMP
            && ((EntityPlayerMP) event.player).playerNetServerHandler != null) {
            ((EntityPlayerMP) event.player).playerNetServerHandler
                .sendPacket(new S3FPacketCustomPayload(CHANNEL, new byte[] { ON }));
        }
    }

    /**
     * A weapon that does its own damage in {@code onLeftClickEntity} (Tinkers' Construct) never reaches vanilla's
     * formula: what it deals is scaled here.
     */
    @SubscribeEvent
    public void onHurt(LivingHurtEvent event) {
        if (event.source.getEntity() instanceof EntityPlayerMP
            && event.source.getSourceOfDamage() == event.source.getEntity()) {
            AttackCharge charge = applied((EntityPlayer) event.source.getEntity());
            if (charge != null && charge.isItemAttacking()) {
                event.ammount *= AttackCharge.damageFactor(charge.attackScale());
            }
        }
    }
}
