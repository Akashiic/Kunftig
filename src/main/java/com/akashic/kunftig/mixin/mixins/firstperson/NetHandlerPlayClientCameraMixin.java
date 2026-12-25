package com.akashic.kunftig.mixin.mixins.firstperson;

import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.network.play.server.S01PacketJoinGame;
import net.minecraft.network.play.server.S3FPacketCustomPayload;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.akashic.kunftig.client.firstperson.CameraMotion;
import com.akashic.kunftig.firstperson.CameraWire;

/** Client: what the server tells the camera ({@link CameraWire}). */
@Mixin(NetHandlerPlayClient.class)
public abstract class NetHandlerPlayClientCameraMixin {

    @Inject(method = "handleJoinGame", at = @At("HEAD"))
    private void kunftig$cameraJoinGame(S01PacketJoinGame packet, CallbackInfo ci) {
        CameraMotion.joined();
    }

    @Inject(method = "handleCustomPayload", at = @At("HEAD"), cancellable = true)
    private void kunftig$cameraPayload(S3FPacketCustomPayload packet, CallbackInfo ci) {
        if (CameraWire.CHANNEL.equals(packet.func_149169_c())) {
            CameraMotion.receive(packet.func_149168_d());
            ci.cancel();
        }
    }
}
