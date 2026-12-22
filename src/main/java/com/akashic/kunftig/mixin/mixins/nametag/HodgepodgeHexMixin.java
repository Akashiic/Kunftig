package com.akashic.kunftig.mixin.mixins.nametag;

import java.util.function.Function;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.akashic.kunftig.KunftigConfig;
import com.akashic.kunftig.client.nametag.HexColors;

/**
 * Hodgepodge, without Angelica, changes every 24-bit color of a text into one of the 16 before the game's font renderer
 * sees it. That renderer draws them now, so they go through.
 */
@Pseudo
@Mixin(targets = "com.mitchej123.hodgepodge.util.LegacyColorFallback", remap = false)
public abstract class HodgepodgeHexMixin {

    @Unique
    private boolean kunftig$inside;

    @Inject(
        method = "apply(Ljava/lang/String;)Ljava/lang/String;",
        at = @At("HEAD"),
        cancellable = true,
        remap = false,
        require = 0)
    @SuppressWarnings("unchecked")
    private void kunftig$keepHex(String text, CallbackInfoReturnable<String> cir) {
        if (kunftig$inside || text == null || !KunftigConfig.hexText || text.indexOf("\u00a7x") < 0) {
            return;
        }
        kunftig$inside = true;
        try {
            cir.setReturnValue(HexColors.keeping(text, ((Function<String, String>) (Object) this)::apply));
        } finally {
            kunftig$inside = false;
        }
    }
}
