package com.akashic.kunftig.mixin.mixins.combat;

import net.minecraft.entity.player.EntityPlayerMP;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.akashic.kunftig.combat.ChargeRule;

/**
 * The attack charge counts the server's ticks, not the client's movement packets ({@code EntityPlayer#onUpdate}): a
 * client that sends more of them would charge faster.
 */
@Mixin(EntityPlayerMP.class)
public abstract class EntityPlayerMPChargeMixin {

    @Inject(method = "onUpdate", at = @At("HEAD"))
    private void kunftig$chargeTick(CallbackInfo ci) {
        ChargeRule.tick((EntityPlayerMP) (Object) this);
    }
}
