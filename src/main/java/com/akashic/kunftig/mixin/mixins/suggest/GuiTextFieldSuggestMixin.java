package com.akashic.kunftig.mixin.mixins.suggest;

import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiTextField;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.akashic.kunftig.client.suggest.DecoratedField;
import com.akashic.kunftig.suggest.ChatSuggestions;

/** What recent Minecraft's text field draws and this one does not: formatted text and a suggestion after it. */
@Mixin(GuiTextField.class)
public abstract class GuiTextFieldSuggestMixin extends Gui implements DecoratedField {

    @Unique
    private static final String DRAW = "Lnet/minecraft/client/gui/FontRenderer;drawStringWithShadow(Ljava/lang/String;III)I";

    @Shadow
    @Final
    private FontRenderer field_146211_a;

    @Shadow
    private String text;

    @Shadow
    private int maxStringLength;

    @Shadow
    private int lineScrollOffset;

    @Shadow
    private int cursorPosition;

    @Shadow
    public int xPosition;

    @Shadow
    public int yPosition;

    @Unique
    private Decor kunftig$decor;

    @Override
    public void kunftig$decorate(Decor decor) {
        kunftig$decor = decor;
    }

    /** The text up to the cursor. */
    @ModifyArg(method = "drawTextBox", at = @At(value = "INVOKE", target = DRAW, ordinal = 0), index = 0)
    private String kunftig$head(String part) {
        return kunftig$decor == null ? part : kunftig$decor.format(part, lineScrollOffset);
    }

    /** The text after the cursor. */
    @ModifyArg(method = "drawTextBox", at = @At(value = "INVOKE", target = DRAW, ordinal = 1), index = 0)
    private String kunftig$tail(String part) {
        return kunftig$decor == null ? part : kunftig$decor.format(part, cursorPosition);
    }

    @Inject(method = "drawTextBox", at = @At(value = "INVOKE", target = DRAW, ordinal = 0, shift = At.Shift.AFTER))
    private void kunftig$ghost(CallbackInfo ci) {
        String ghost = kunftig$decor == null ? null : kunftig$decor.ghost();
        if (ghost != null && cursorPosition == text.length() && text.length() < maxStringLength) {
            // (the chat's field has no background, so its text begins at its corner)
            int x = xPosition + field_146211_a.getStringWidth(text.substring(lineScrollOffset));
            field_146211_a.drawStringWithShadow(ghost, x, yPosition, ChatSuggestions.GHOST);
        }
    }
}
