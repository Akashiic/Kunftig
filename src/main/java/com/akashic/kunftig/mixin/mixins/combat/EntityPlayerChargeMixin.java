package com.akashic.kunftig.mixin.mixins.combat;

import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.DamageSource;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.akashic.kunftig.combat.AttackCharge;
import com.akashic.kunftig.combat.AttackSpeeds;
import com.akashic.kunftig.combat.ChargeRule;
import com.akashic.kunftig.combat.ModernHit;

/**
 * The attack charge of 1.9+: every player has one, and while {@link ChargeRule} is on, vanilla's attack weighs it as
 * {@code Player#attack} of Minecraft 26.4.1 does. The weapon's damage is scaled by its square and the enchantments'
 * by itself; the critical hit and the sprint's knockback need it full, and a sprinting hit is never critical.
 */
@Mixin(EntityPlayer.class)
public abstract class EntityPlayerChargeMixin implements AttackCharge.Holder {

    @Unique
    private final AttackCharge kunftig$charge = new AttackCharge();

    @Override
    public AttackCharge kunftig$attackCharge() {
        return kunftig$charge;
    }

    @Unique
    private EntityPlayer kunftig$self() {
        return (EntityPlayer) (Object) this;
    }

    @Inject(method = "attackTargetEntityWithCurrentItem", at = @At("HEAD"))
    private void kunftig$beginAttack(Entity target, CallbackInfo ci) {
        // The client restarts its charge in PlayerControllerMP#attackEntity, after this.
        float health = target instanceof EntityLivingBase ? ((EntityLivingBase) target).getHealth() : 0.0F;
        kunftig$charge.beginAttack(AttackSpeeds.delay(kunftig$self()), !kunftig$self().worldObj.isRemote, health);
    }

    @Inject(method = "attackTargetEntityWithCurrentItem", at = @At("RETURN"))
    private void kunftig$endAttack(Entity target, CallbackInfo ci) {
        ModernHit.afterItemHit(kunftig$self(), target, kunftig$charge);
        kunftig$charge.endAttack();
    }

    /** The sword's sweep, the sounds and the hearts of 1.21.1 come with the hit. */
    @Redirect(
        method = "attackTargetEntityWithCurrentItem",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/entity/Entity;attackEntityFrom(Lnet/minecraft/util/DamageSource;F)Z"))
    private boolean kunftig$modernHit(Entity target, DamageSource source, float damage) {
        return ModernHit.hit(kunftig$self(), target, source, damage);
    }

    @Inject(
        method = "attackTargetEntityWithCurrentItem",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/item/Item;onLeftClickEntity(Lnet/minecraft/item/ItemStack;Lnet/minecraft/entity/player/EntityPlayer;Lnet/minecraft/entity/Entity;)Z",
            remap = false))
    private void kunftig$beforeItemAttack(Entity target, CallbackInfo ci) {
        kunftig$charge.setItemAttacking(true);
    }

    @Inject(
        method = "attackTargetEntityWithCurrentItem",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;canAttackWithItem()Z"))
    private void kunftig$afterItemAttack(Entity target, CallbackInfo ci) {
        kunftig$charge.setItemAttacking(false);
    }

    // Redirects, not @ModifyVariable: the game as shipped has no names for its local variables, and there it does
    // nothing.

    @Redirect(
        method = "attackTargetEntityWithCurrentItem",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/entity/ai/attributes/IAttributeInstance;getAttributeValue()D"))
    private double kunftig$chargeDamage(IAttributeInstance attackDamage) {
        double damage = attackDamage.getAttributeValue();
        AttackCharge charge = ChargeRule.applied(kunftig$self());
        return charge == null ? damage : (float) damage * AttackCharge.damageFactor(charge.attackScale());
    }

    @Redirect(
        method = "attackTargetEntityWithCurrentItem",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/enchantment/EnchantmentHelper;getEnchantmentModifierLiving(Lnet/minecraft/entity/EntityLivingBase;Lnet/minecraft/entity/EntityLivingBase;)F"))
    private float kunftig$chargeEnchantments(EntityLivingBase attacker, EntityLivingBase target) {
        float damage = EnchantmentHelper.getEnchantmentModifierLiving(attacker, target);
        AttackCharge charge = ChargeRule.applied(kunftig$self());
        return charge == null ? damage : damage * charge.attackScale();
    }

    @Redirect(
        method = "attackTargetEntityWithCurrentItem",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/player/EntityPlayer;isSprinting()Z"))
    private boolean kunftig$chargeKnockback(EntityPlayer player) {
        AttackCharge charge = ChargeRule.applied(player);
        return player.isSprinting() && (charge == null || AttackCharge.isFull(charge.attackScale()));
    }

    @Redirect(
        method = "attackTargetEntityWithCurrentItem",
        at = @At(value = "FIELD", target = "Lnet/minecraft/entity/player/EntityPlayer;fallDistance:F"))
    private float kunftig$chargeCritical(EntityPlayer player) {
        AttackCharge charge = ChargeRule.applied(player);
        boolean can = charge == null || AttackCharge.isFull(charge.attackScale()) && !player.isSprinting();
        return can ? player.fallDistance : 0.0F;
    }

    @Inject(method = "dropOneItem", at = @At("RETURN"))
    private void kunftig$dropRestarts(boolean all, CallbackInfoReturnable<EntityItem> cir) {
        if (!kunftig$self().worldObj.isRemote) {
            kunftig$charge.reset();
        }
    }
}
