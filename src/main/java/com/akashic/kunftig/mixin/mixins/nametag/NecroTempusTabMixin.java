package com.akashic.kunftig.mixin.mixins.nametag;

import net.minecraft.client.Minecraft;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.akashic.kunftig.client.nametag.NametagClient;

/** The names in NecroTempus' tab list, when that mod is there. */
@Pseudo
@Mixin(
    targets = "io.github.cruciblemc.necrotempus.modules.features.playertab.client.render.PlayerTabGui",
    remap = false)
public abstract class NecroTempusTabMixin {

    @Inject(method = "getFormattedPlayerName", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private static void kunftig$tabName(String entry, Minecraft minecraft, CallbackInfoReturnable<String> cir) {
        cir.setReturnValue(NametagClient.tabLine(entry));
    }
}
