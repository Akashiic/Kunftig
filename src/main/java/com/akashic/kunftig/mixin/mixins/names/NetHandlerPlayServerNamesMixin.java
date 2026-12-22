package com.akashic.kunftig.mixin.mixins.names;

import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.network.Packet;
import net.minecraft.network.play.client.C17PacketCustomPayload;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.akashic.kunftig.common.protocol.KnpProtocol;
import com.akashic.kunftig.names.NameServer;

/** The names channel on the server, and the team packets on their way out, whoever sends them. */
@Mixin(NetHandlerPlayServer.class)
public abstract class NetHandlerPlayServerNamesMixin {

    @Inject(method = "processVanilla250Packet", at = @At("HEAD"), cancellable = true)
    private void kunftig$namesPayload(C17PacketCustomPayload packet, CallbackInfo ci) {
        if (KnpProtocol.CHANNEL.equals(packet.func_149559_c())) {
            NameServer.INSTANCE.onPayload((NetHandlerPlayServer) (Object) this, packet.func_149558_e());
            ci.cancel();
        }
    }

    @Inject(method = "sendPacket", at = @At("HEAD"))
    private void kunftig$teamPacket(Packet packet, CallbackInfo ci) {
        NameServer.INSTANCE.onSend((NetHandlerPlayServer) (Object) this, packet);
    }
}
