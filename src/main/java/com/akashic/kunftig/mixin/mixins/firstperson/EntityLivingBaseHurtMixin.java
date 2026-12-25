package com.akashic.kunftig.mixin.mixins.firstperson;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.play.server.S3FPacketCustomPayload;
import net.minecraft.util.DamageSource;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.akashic.kunftig.firstperson.CameraWire;

/**
 * Server: tells a hurt player which side the hit came from, as {@code ServerPlayer#indicateDamage} of 1.21.1 does; the
 * server always worked it out and 1.7.10 never sent it.
 */
@Mixin(EntityLivingBase.class)
public abstract class EntityLivingBaseHurtMixin {

    @Shadow
    public float attackedAtYaw;

    @Inject(
        method = "attackEntityFrom",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/entity/EntityLivingBase;knockBack(Lnet/minecraft/entity/Entity;FDD)V"),
        require = 0)
    private void kunftig$tellSide(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof EntityPlayerMP) {
            EntityPlayerMP player = (EntityPlayerMP) (Object) this;
            if (player.playerNetServerHandler != null) {
                player.playerNetServerHandler
                    .sendPacket(new S3FPacketCustomPayload(CameraWire.CHANNEL, CameraWire.hurt(attackedAtYaw)));
            }
        }
    }
}
