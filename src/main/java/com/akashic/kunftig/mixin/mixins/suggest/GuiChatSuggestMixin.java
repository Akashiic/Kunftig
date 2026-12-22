package com.akashic.kunftig.mixin.mixins.suggest;

import net.minecraft.client.gui.GuiChat;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.akashic.kunftig.client.suggest.ChatSuggestionScreen;
import com.akashic.kunftig.client.suggest.SuggestingScreen;

/** The chat's suggestions of recent Minecraft: they see each key and click first and are drawn over the screen. */
@Mixin(GuiChat.class)
public abstract class GuiChatSuggestMixin extends GuiScreen implements SuggestingScreen {

    @Shadow
    protected GuiTextField inputField;

    @Shadow
    private int sentHistoryCursor;

    @Unique
    private ChatSuggestionScreen kunftig$suggestions;

    @Unique
    private int kunftig$historyBefore;

    @Inject(method = "initGui", at = @At("TAIL"))
    private void kunftig$init(CallbackInfo ci) {
        kunftig$suggestions = new ChatSuggestionScreen(this, inputField, fontRendererObj);
    }

    @Override
    public boolean kunftig$suggestionKey(int key) {
        return kunftig$suggestions != null && kunftig$suggestions.key(key);
    }

    @Inject(method = "keyTyped", at = @At("HEAD"), cancellable = true)
    private void kunftig$key(char typed, int key, CallbackInfo ci) {
        if (kunftig$suggestionKey(key)) {
            ci.cancel();
        }
    }

    @Inject(method = "keyTyped", at = @At("RETURN"))
    private void kunftig$keyDone(char typed, int key, CallbackInfo ci) {
        if (kunftig$suggestions != null) {
            kunftig$suggestions.poll();
        }
    }

    @Inject(method = "getSentHistory", at = @At("HEAD"))
    private void kunftig$history(int by, CallbackInfo ci) {
        kunftig$historyBefore = sentHistoryCursor;
    }

    @Inject(method = "getSentHistory", at = @At("RETURN"))
    private void kunftig$historyDone(int by, CallbackInfo ci) {
        if (kunftig$suggestions == null || sentHistoryCursor == kunftig$historyBefore) {
            return;
        }
        kunftig$suggestions.poll();
        if (sentHistoryCursor != mc.ingameGUI.getChatGUI()
            .getSentMessages()
            .size()) {
            kunftig$suggestions.fromHistory();
        }
    }

    @Inject(method = "handleMouseInput", at = @At("HEAD"), cancellable = true)
    private void kunftig$wheel(CallbackInfo ci) {
        if (kunftig$suggestions != null && kunftig$suggestions.wheel()) {
            ci.cancel();
        }
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void kunftig$click(int x, int y, int button, CallbackInfo ci) {
        if (kunftig$suggestions != null && kunftig$suggestions.click(x, y, button)) {
            ci.cancel();
        }
    }

    @Inject(method = "drawScreen", at = @At("HEAD"))
    private void kunftig$beforeDraw(int mouseX, int mouseY, float partialTicks, CallbackInfo ci) {
        if (kunftig$suggestions != null) {
            kunftig$suggestions.poll();
        }
    }

    @Inject(method = "drawScreen", at = @At("TAIL"))
    private void kunftig$draw(int mouseX, int mouseY, float partialTicks, CallbackInfo ci) {
        if (kunftig$suggestions != null) {
            kunftig$suggestions.draw(mouseX, mouseY, (lines, font) -> drawHoveringText(lines, mouseX, mouseY, font));
        }
    }
}
