package com.akashic.kunftig.mixin.mixins.firstperson;

import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.network.play.client.C17PacketCustomPayload;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.akashic.kunftig.firstperson.CameraWire;
import com.akashic.kunftig.firstperson.SneakEyes;

/** Server: the client answered that it lowers its eyes to sneak. */
@Mixin(NetHandlerPlayServer.class)
public abstract class NetHandlerPlayServerEyesMixin implements SneakEyes.Peer {

    @Unique
    private boolean kunftig$lowers;

    @Override
    public boolean kunftig$lowersEyes() {
        return kunftig$lowers;
    }

    @Inject(method = "processVanilla250Packet", at = @At("HEAD"), cancellable = true)
    private void kunftig$sneakEyesPayload(C17PacketCustomPayload packet, CallbackInfo ci) {
        if (CameraWire.CHANNEL.equals(packet.func_149559_c())) {
            if (CameraWire.isSneakEyes(packet.func_149558_e())) {
                kunftig$lowers = true;
            }
            ci.cancel();
        }
    }
}
