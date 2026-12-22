package com.akashic.kunftig.mixin.mixins.nametag;

import net.minecraft.client.gui.FontRenderer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.akashic.kunftig.KunftigConfig;
import com.akashic.kunftig.client.nametag.HexColors;

/**
 * 24-bit colors in the game's own font renderer. Nothing here is required: where another mod draws the text (Angelica),
 * this is never reached and the names follow what that one can do.
 */
@Mixin(FontRenderer.class)
public abstract class FontRendererHexMixin {

    @Unique
    private final HexColors kunftig$hex = new HexColors();

    @Inject(method = "renderStringAtPos", at = @At("HEAD"), require = 0)
    private void kunftig$begin(String text, boolean shadow, CallbackInfo ci) {
        kunftig$hex.begin(KunftigConfig.hexText ? text : "");
    }

    @Redirect(
        method = "renderStringAtPos",
        at = @At(value = "FIELD", target = "Lnet/minecraft/client/gui/FontRenderer;colorCode:[I", args = "array=get"),
        require = 0)
    private int kunftig$color(int[] palette, int index) {
        return kunftig$hex.color(palette, index);
    }
}
