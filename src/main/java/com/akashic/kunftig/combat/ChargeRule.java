package com.akashic.kunftig.combat;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.network.play.server.S3FPacketCustomPayload;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import com.akashic.kunftig.KunftigConfig;
import com.akashic.kunftig.firstperson.SneakEyes;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;

/**
 * Whether the attack charge weighs on the damage ({@code Player#attack} of 1.9+). The server decides
 * ({@code combat.attackCooldown}) and tells Kunftig clients on join, on {@link CombatWire#CHANNEL}: the client
 * needs it to predict whether a sprinting hit stops the sprint and for the weapons' descriptions. Until told, a client
 * plays by 1.7.10's rules.
 */
public final class ChargeRule {

    public static final ChargeRule INSTANCE = new ChargeRule();

    private static volatile boolean client;

    private ChargeRule() {}

    public static boolean disabled() {
        return Boolean.getBoolean("kunftig.combat.disable");
    }

    /** Client: what the server announced. */
    public static void setClient(boolean on) {
        client = on;
    }

    /** Client: whether this server weighs the charge. */
    public static boolean onClient() {
        return client;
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
        // Again, for a world of this computer opened after a server with other rules.
        WeaponDamage.apply(KunftigConfig.modernWeaponDamage);
        int rules = (KunftigConfig.attackCooldown ? CombatWire.RULE_CHARGE : 0)
            | (KunftigConfig.modernWeaponDamage ? CombatWire.RULE_DAMAGE : 0)
            | (KunftigConfig.sneakEyeHeight && !SneakEyes.disabled() ? CombatWire.RULE_SNEAK_EYES : 0);
        if (event.player instanceof EntityPlayerMP && ((EntityPlayerMP) event.player).playerNetServerHandler != null) {
            ((EntityPlayerMP) event.player).playerNetServerHandler
                .sendPacket(new S3FPacketCustomPayload(CombatWire.CHANNEL, CombatWire.rules(rules)));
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
            EntityPlayer player = (EntityPlayer) event.source.getEntity();
            AttackCharge charge = AttackCharge.of(player);
            if (charge != null && charge.isItemAttacking()) {
                charge.itemHit();
                if (applied(player) != null) {
                    event.ammount *= AttackCharge.damageFactor(charge.attackScale());
                }
            }
        }
    }
}
