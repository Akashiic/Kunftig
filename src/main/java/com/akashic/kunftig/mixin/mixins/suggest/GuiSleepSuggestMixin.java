package com.akashic.kunftig.mixin.mixins.suggest;

import net.minecraft.client.gui.GuiSleepMP;

import org.lwjgl.input.Keyboard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.akashic.kunftig.client.suggest.SuggestingScreen;

/** The chat of a player in bed: Esc closes the open list before it gets the player up, as in recent Minecraft. */
@Mixin(GuiSleepMP.class)
public abstract class GuiSleepSuggestMixin {

    @Inject(method = "keyTyped", at = @At("HEAD"), cancellable = true)
    private void kunftig$escape(char typed, int key, CallbackInfo ci) {
        if (key == Keyboard.KEY_ESCAPE && ((SuggestingScreen) this).kunftig$suggestionKey(key)) {
            ci.cancel();
        }
    }
}
