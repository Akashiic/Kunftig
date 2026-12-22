package com.akashic.kunftig.client.suggest;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.resources.I18n;

import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

import com.akashic.kunftig.KunftigConfig;
import com.akashic.kunftig.suggest.ChatSuggestions;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.Message;
import com.mojang.brigadier.suggestion.Suggestions;

/** {@link ChatSuggestions} on a chat screen: its keys, its mouse and the drawing. */
public final class ChatSuggestionScreen implements ChatSuggestions.Host<Object>, DecoratedField.Decor {

    private final GuiScreen screen;
    private final GuiTextField field;
    private final FontRenderer font;
    private final ChatSuggestions<Object> suggestions;

    public ChatSuggestionScreen(GuiScreen screen, GuiTextField field, FontRenderer font) {
        this.screen = screen;
        this.field = field;
        this.font = font;
        SuggestClient.INSTANCE.onChatOpened();
        this.suggestions = new ChatSuggestions<>(this);
        ((DecoratedField) field).kunftig$decorate(this);
    }

    public void poll() {
        suggestions.poll();
    }

    public void fromHistory() {
        suggestions.fromHistory();
    }

    /** A key before the chat sees it; true when it was for the suggestions. */
    public boolean key(int key) {
        poll();
        switch (key) {
            case Keyboard.KEY_TAB:
                suggestions.tab(GuiScreen.isShiftKeyDown());
                return true;
            case Keyboard.KEY_UP:
                return suggestions.up();
            case Keyboard.KEY_DOWN:
                return suggestions.down();
            case Keyboard.KEY_ESCAPE:
                return suggestions.escape();
            default:
                return false;
        }
    }

    public boolean click(int x, int y, int button) {
        return button == 0 && suggestions.click(x, y);
    }

    /** The mouse event being handled, when it is the wheel's. */
    public boolean wheel() {
        int wheel = Mouse.getEventDWheel();
        Minecraft mc = Minecraft.getMinecraft();
        return wheel != 0 && suggestions.scroll(
            Mouse.getEventX() * screen.width / mc.displayWidth,
            screen.height - Mouse.getEventY() * screen.height / mc.displayHeight - 1,
            Integer.signum(wheel));
    }

    /** Over the finished chat screen. {@code tooltip}: draws lines at the mouse, as the screen does. */
    public void draw(int mouseX, int mouseY, BiConsumer<List<String>, FontRenderer> tooltip) {
        ChatSuggestions<Object>.Popup popup = suggestions.popup();
        if (popup == null) {
            int y = screen.height - 27;
            int x = suggestions.usageX();
            for (String line : suggestions.usage()) {
                rect(x - 1, y, x + suggestions.usageWidth() + 1, y + ChatSuggestions.LINE, ChatSuggestions.BACKGROUND);
                font.drawStringWithShadow(line, x, y + 2, -1);
                y -= ChatSuggestions.LINE;
            }
            return;
        }
        boolean hovered = popup.hover(mouseX, mouseY);
        int x = popup.x, y = popup.y, right = popup.x + popup.width, bottom = popup.y + popup.height;
        int lines = Math.min(popup.list.size(), ChatSuggestions.LIMIT);
        boolean above = popup.offset() > 0;
        boolean below = popup.list.size() > popup.offset() + lines;
        if (above || below) {
            rect(x, y - 1, right, y, ChatSuggestions.BACKGROUND);
            rect(x, bottom, right, bottom + 1, ChatSuggestions.BACKGROUND);
            for (int i = 0; i < popup.width; i += 2) {
                if (above) {
                    rect(x + i, y - 1, x + i + 1, y, -1);
                }
                if (below) {
                    rect(x + i, bottom, x + i + 1, bottom + 1, -1);
                }
            }
        }
        for (int i = 0; i < lines; i++) {
            int top = y + ChatSuggestions.LINE * i;
            rect(x, top, right, top + ChatSuggestions.LINE, ChatSuggestions.BACKGROUND);
            font.drawStringWithShadow(
                popup.list.get(i + popup.offset())
                    .getText(),
                x + 1,
                top + 2,
                i + popup.offset() == popup.current() ? ChatSuggestions.SELECTED : ChatSuggestions.UNSELECTED);
        }
        Message text = hovered ? popup.list.get(popup.current())
            .getTooltip() : null;
        if (text != null) {
            tooltip.accept(
                Arrays.asList(
                    text.getString()
                        .split("\n")),
                font);
            GL11.glDisable(GL11.GL_LIGHTING); // the tooltip leaves it on
        }
    }

    private static void rect(int left, int top, int right, int bottom, int color) {
        Gui.drawRect(left, top, right, bottom, color);
        GL11.glColor4f(1, 1, 1, 1);
    }

    // ---- what the text field draws

    @Override
    public String format(String part, int offset) {
        return suggestions.format(part, offset);
    }

    @Override
    public String ghost() {
        return suggestions.ghost();
    }

    // ---- ChatSuggestions.Host

    @Override
    public String text() {
        return field.getText();
    }

    @Override
    public int cursor() {
        return field.getCursorPosition();
    }

    @Override
    public void setText(String text, int cursor) {
        field.setText(text);
        field.setCursorPosition(cursor);
    }

    @Override
    public int fontWidth(String s) {
        return font.getStringWidth(s);
    }

    @Override
    public int fieldX() {
        return field.xPosition;
    }

    @Override
    public int fieldWidth() {
        return field.getWidth();
    }

    @Override
    public int screenHeight() {
        return screen.height;
    }

    @Override
    public CommandDispatcher<Object> commands() {
        return SuggestClient.INSTANCE.commands();
    }

    @Override
    public Object source() {
        return this;
    }

    @Override
    public Collection<String> names() {
        return SuggestClient.INSTANCE.playerNames();
    }

    @Override
    public CompletableFuture<Suggestions> askServer(String text) {
        return SuggestClient.INSTANCE.ask(text);
    }

    @Override
    public boolean opensByItself() {
        return KunftigConfig.chatSuggestions;
    }

    @Override
    public String unknownCommand() {
        return I18n.format("kunftig.command.unknown.command");
    }

    @Override
    public String incorrectArgument() {
        return I18n.format("kunftig.command.unknown.argument");
    }

    @Override
    public String separatorExpected() {
        return I18n.format("kunftig.command.expected.separator");
    }

    @Override
    public String errorAt(String message, int position, String context) {
        return I18n.format("kunftig.command.context.parse_error", message, position, context);
    }
}
