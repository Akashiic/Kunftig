package com.akashic.kunftig.mixin.mixins.firstperson;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerControllerMP;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.akashic.kunftig.client.firstperson.UseSwing;

/** The hand swings when an item or an entity is used ({@code Minecraft#startUseItem} of 1.21.1). */
@Mixin(PlayerControllerMP.class)
public abstract class PlayerControllerMPSwingMixin {

    @Shadow
    @Final
    private Minecraft mc;

    @Inject(method = "sendUseItem", at = @At("RETURN"), require = 0)
    private void kunftig$itemUsed(EntityPlayer player, World world, ItemStack stack,
        CallbackInfoReturnable<Boolean> cir) {
        UseSwing.item(mc, player, stack, cir.getReturnValueZ());
    }

    @Inject(method = "interactWithEntitySendPacket", at = @At("RETURN"), require = 0)
    private void kunftig$entityUsed(EntityPlayer player, Entity target, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ()) {
            UseSwing.swing(mc, player);
        }
    }
}
