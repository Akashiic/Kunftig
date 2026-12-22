package com.akashic.kunftig.combat;

import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import net.minecraft.network.play.server.S3FPacketCustomPayload;
import net.minecraft.potion.Potion;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;

import com.akashic.kunftig.KunftigConfig;

/**
 * What a player's hit does besides its damage in {@code Player#attack} of Minecraft 1.21.1, on the server: the
 * sword's sweep, the sounds and the hearts it takes out.
 */
public final class ModernHit {

    /** Declared in Kunftig's own sounds.json: one in {@code assets/minecraft} of a mod hides the game's. */
    private static final String SOUND = "kunftig:entity.player.attack.";
    /** Vanilla's distance for a particle sent by the server. */
    private static final double PARTICLE_RANGE = 32.0D;
    private static final double SWEEP_REACH_SQ = 9.0D;

    private ModernHit() {}

    /** Vanilla's {@code target.attackEntityFrom(source, damage)} in the player's attack. */
    public static boolean hit(EntityPlayer player, Entity target, DamageSource source, float damage) {
        if (player.worldObj.isRemote) {
            return target.attackEntityFrom(source, damage);
        }
        AttackCharge charge = ChargeRule.applied(player);
        boolean living = target instanceof EntityLivingBase;
        boolean full = charge == null || AttackCharge.isFull(charge.attackScale());
        boolean sprint = player.isSprinting() && full;
        // With the rule on a sprinting hit is never critical.
        boolean critical = full && living && !(charge != null && player.isSprinting()) && falling(player);
        // 1.21.1 also asks for less ground covered in the tick than a walk's; its client sends the hit before the
        // tick's movement, so there it holds for anyone who does not sprint.
        boolean sweep = KunftigConfig.sweepAttack && charge != null
            && full
            && !critical
            && !sprint
            && player.onGround
            && holdsSword(player);

        if (sprint) {
            sound(player, "knockback");
        }
        float health = living ? ((EntityLivingBase) target).getHealth() : 0.0F;
        if (!target.attackEntityFrom(source, damage)) {
            sound(player, "nodamage");
            return false;
        }
        if (sweep) {
            sweep(player, target, source, charge.attackScale());
            sound(player, "sweep");
        }
        if (critical) {
            sound(player, "crit");
        }
        if (!critical && !sweep) {
            sound(player, full ? "strong" : "weak");
        }
        if (living) {
            hearts((EntityLivingBase) target, health);
        }
        return true;
    }

    /** The end of an attack whose item did the damage itself (Tinkers' Construct): how it sounds and looks. */
    public static void afterItemHit(EntityPlayer player, Entity target, AttackCharge charge) {
        if (!charge.hasItemHit() || player.worldObj.isRemote) {
            return;
        }
        boolean full = ChargeRule.applied(player) == null || AttackCharge.isFull(charge.attackScale());
        sound(player, full ? "strong" : "weak");
        if (target instanceof EntityLivingBase) {
            hearts((EntityLivingBase) target, charge.healthBefore());
        }
    }

    private static boolean falling(EntityPlayer player) {
        return player.fallDistance > 0.0F && !player.onGround
            && !player.isOnLadder()
            && !player.isInWater()
            && !player.isPotionActive(Potion.blindness)
            && player.ridingEntity == null;
    }

    private static boolean holdsSword(EntityPlayer player) {
        ItemStack held = player.getCurrentEquippedItem();
        return held != null && held.getItem() instanceof ItemSword;
    }

    private static void sweep(EntityPlayer player, Entity target, DamageSource source, float scale) {
        float yaw = player.rotationYaw * (float) Math.PI / 180.0F;
        double sin = MathHelper.sin(yaw);
        double cos = MathHelper.cos(yaw);
        int fire = EnchantmentHelper.getFireAspectModifier(player);
        for (Object near : player.worldObj
            .getEntitiesWithinAABB(EntityLivingBase.class, target.boundingBox.expand(1.0D, 0.25D, 1.0D))) {
            EntityLivingBase other = (EntityLivingBase) near;
            if (other == player || other == target
                || player.isOnSameTeam(other)
                || player.getDistanceSqToEntity(other) >= SWEEP_REACH_SQ) {
                continue;
            }
            // Hurt first and pushed only if it was: a protected region's creatures do not move.
            float damage = (1.0F + EnchantmentHelper.getEnchantmentModifierLiving(player, other)) * scale;
            if (other.attackEntityFrom(source, damage)) {
                other.knockBack(player, 0.4F, sin, -cos);
                EnchantmentHelper.func_151384_a(other, player);
                EnchantmentHelper.func_151385_b(player, other);
                if (fire > 0) {
                    other.setFire(fire * 4);
                }
            }
        }
        if (KunftigConfig.attackEffects) {
            show(player, CombatWire.sweep(player.posX - sin, player.posY + player.height * 0.5D, player.posZ + cos));
        }
    }

    private static void hearts(EntityLivingBase target, float before) {
        float lost = before - target.getHealth();
        if (KunftigConfig.attackEffects && lost > 2.0F) {
            show(
                target,
                CombatWire.hearts(target.posX, target.posY + target.height * 0.5D, target.posZ, (int) (lost * 0.5D)));
        }
    }

    private static void sound(EntityPlayer player, String name) {
        if (KunftigConfig.attackEffects) {
            player.worldObj.playSoundEffect(player.posX, player.posY, player.posZ, SOUND + name, 1.0F, 1.0F);
        }
    }

    private static void show(Entity at, byte[] message) {
        for (Object o : at.worldObj.playerEntities) {
            if (o instanceof EntityPlayerMP && ((EntityPlayerMP) o).playerNetServerHandler != null
                && ((EntityPlayerMP) o).getDistanceSqToEntity(at) < PARTICLE_RANGE * PARTICLE_RANGE) {
                ((EntityPlayerMP) o).playerNetServerHandler
                    .sendPacket(new S3FPacketCustomPayload(CombatWire.CHANNEL, message));
            }
        }
    }
}
