package com.akashic.kunftig.mixin.mixins.combat;

import net.minecraft.client.multiplayer.PlayerControllerMP;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.akashic.kunftig.client.combat.AttackIndicator;

/** An attack, or a block let go before it broke, restarts the charge ({@code MultiPlayerGameMode} of 1.9+). */
@Mixin(PlayerControllerMP.class)
public abstract class PlayerControllerMPChargeMixin {

    @Shadow
    private boolean isHittingBlock;

    @Inject(method = "attackEntity", at = @At("RETURN"))
    private void kunftig$attackRestartsCharge(EntityPlayer player, Entity target, CallbackInfo ci) {
        AttackIndicator.restart();
    }

    @Inject(method = "resetBlockRemoving", at = @At("HEAD"))
    private void kunftig$stopRestartsCharge(CallbackInfo ci) {
        if (isHittingBlock) {
            AttackIndicator.restart();
        }
    }
}
