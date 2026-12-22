package com.akashic.kunftig.client.combat;

import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiOptions;
import net.minecraft.client.gui.GuiOptionsRowList;
import net.minecraft.client.gui.GuiVideoSettings;
import net.minecraft.client.resources.I18n;
import net.minecraftforge.client.event.GuiScreenEvent;

import com.akashic.kunftig.Kunftig;
import com.akashic.kunftig.KunftigConfig;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.ReflectionHelper;

/**
 * The option "Attack Indicator": in the list of the video settings, where recent Minecraft has it. Angelica and
 * OptiFine put a screen of their own in its place; then it goes to the options screen itself.
 */
public final class IndicatorOption {

    public static final IndicatorOption INSTANCE = new IndicatorOption();
    private static final int ID = 0x4B4154;
    private static final int WIDTH = 150;
    private static final int HEIGHT = 20;

    private IndicatorOption() {}

    /** Goes to the next value when pressed, whoever asks: the rows of the video settings know only vanilla's. */
    private static final class Button extends GuiButton {

        Button(int x, int y) {
            super(ID, x, y, WIDTH, HEIGHT, text());
        }

        @Override
        public boolean mousePressed(Minecraft mc, int mouseX, int mouseY) {
            if (!super.mousePressed(mc, mouseX, mouseY)) {
                return false;
            }
            KunftigConfig.setAttackIndicator(KunftigConfig.attackIndicator.next());
            displayString = text();
            return true;
        }
    }

    private static String text() {
        return I18n.format("kunftig.options.attackIndicator") + ": " + I18n.format(KunftigConfig.attackIndicator.key);
    }

    @SubscribeEvent
    @SuppressWarnings("unchecked")
    public void onInit(GuiScreenEvent.InitGuiEvent.Post event) {
        if (event.gui instanceof GuiVideoSettings) {
            try {
                addToList((GuiVideoSettings) event.gui);
            } catch (RuntimeException e) {
                Kunftig.LOG
                    .warn("Kunftig: the attack indicator's option does not fit in this video settings screen", e);
            }
        } else if (event.gui instanceof GuiOptions && videoSettingsReplaced()) {
            addToOptions(event.gui.width, event.gui.height, (List<GuiButton>) event.buttonList);
        }
    }

    private static boolean videoSettingsReplaced() {
        return Loader.isModLoaded("angelica") || cpw.mods.fml.client.FMLClientHandler.instance()
            .hasOptifine();
    }

    @SuppressWarnings("unchecked")
    private static void addToList(GuiVideoSettings gui) {
        Object list = ReflectionHelper.getPrivateValue(GuiVideoSettings.class, gui, "optionsRowList", "field_146501_h");
        if (!(list instanceof GuiOptionsRowList)) {
            return;
        }
        List<Object> rows = ReflectionHelper
            .getPrivateValue(GuiOptionsRowList.class, (GuiOptionsRowList) list, "field_148184_k");
        int left = gui.width / 2 - 155;
        if (!rows.isEmpty()) {
            GuiOptionsRowList.Row last = (GuiOptionsRowList.Row) rows.get(rows.size() - 1);
            GuiButton first = ReflectionHelper.getPrivateValue(GuiOptionsRowList.Row.class, last, "field_148323_b");
            GuiButton second = ReflectionHelper.getPrivateValue(GuiOptionsRowList.Row.class, last, "field_148324_c");
            if (first != null && second == null) {
                rows.set(rows.size() - 1, new GuiOptionsRowList.Row(first, new Button(left + 160, 0)));
                return;
            }
        }
        rows.add(new GuiOptionsRowList.Row(new Button(left, 0), null));
    }

    /** The first free place of the screen's two columns. */
    private static void addToOptions(int width, int height, List<GuiButton> buttons) {
        int[] rows = { 42, 18, 138, 162 };
        for (int row : rows) {
            for (int column = 0; column < 2; column++) {
                int x = width / 2 - 155 + column * 160;
                int y = height / 6 + row;
                if (free(buttons, x, y)) {
                    buttons.add(new Button(x, y));
                    return;
                }
            }
        }
    }

    private static boolean free(List<GuiButton> buttons, int x, int y) {
        for (GuiButton b : buttons) {
            if (b.xPosition < x + WIDTH && x < b.xPosition + b.width
                && b.yPosition < y + HEIGHT
                && y < b.yPosition + b.height) {
                return false;
            }
        }
        return true;
    }
}
