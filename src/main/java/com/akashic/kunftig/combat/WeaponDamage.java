package com.akashic.kunftig.combat;

import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemSword;
import net.minecraft.item.ItemTool;

import cpw.mods.fml.relauncher.ReflectionHelper;

/**
 * The attack damage of the game's own weapons and tools in Minecraft 1.21.1 (an iron sword 6 and not 7, an iron axe 9
 * and not 6). Mods' are left alone, and so is one of the game's that another mod has changed.
 */
public final class WeaponDamage {

    private WeaponDamage() {}

    /** Gives them 1.21.1's damage, or 1.7.10's back. The numbers are the bonus over the bare hand's 1. */
    public static synchronized void apply(boolean modern) {
        // wood, stone, iron, gold, diamond: 1.7.10's, then 1.21.1's
        sword(modern, Items.wooden_sword, 4.0F, 3.0F);
        sword(modern, Items.stone_sword, 5.0F, 4.0F);
        sword(modern, Items.iron_sword, 6.0F, 5.0F);
        sword(modern, Items.golden_sword, 4.0F, 3.0F);
        sword(modern, Items.diamond_sword, 7.0F, 6.0F);
        tool(modern, Items.wooden_axe, 3.0F, 6.0F);
        tool(modern, Items.stone_axe, 4.0F, 8.0F);
        tool(modern, Items.iron_axe, 5.0F, 8.0F);
        tool(modern, Items.golden_axe, 3.0F, 6.0F);
        tool(modern, Items.diamond_axe, 6.0F, 8.0F);
        tool(modern, Items.wooden_pickaxe, 2.0F, 1.0F);
        tool(modern, Items.stone_pickaxe, 3.0F, 2.0F);
        tool(modern, Items.iron_pickaxe, 4.0F, 3.0F);
        tool(modern, Items.golden_pickaxe, 2.0F, 1.0F);
        tool(modern, Items.diamond_pickaxe, 5.0F, 4.0F);
        tool(modern, Items.wooden_shovel, 1.0F, 1.5F);
        tool(modern, Items.stone_shovel, 2.0F, 2.5F);
        tool(modern, Items.iron_shovel, 3.0F, 3.5F);
        tool(modern, Items.golden_shovel, 1.0F, 1.5F);
        tool(modern, Items.diamond_shovel, 4.0F, 4.5F);
    }

    private static void sword(boolean modern, Item item, float before, float after) {
        if (item instanceof ItemSword) {
            set(ItemSword.class, (ItemSword) item, modern, before, after, "field_150934_a");
        }
    }

    private static void tool(boolean modern, Item item, float before, float after) {
        if (item instanceof ItemTool) {
            set(ItemTool.class, (ItemTool) item, modern, before, after, "damageVsEntity", "field_77865_bY");
        }
    }

    private static <T extends Item> void set(Class<? super T> type, T item, boolean modern, float before, float after,
        String... field) {
        float now = ReflectionHelper.<Float, T>getPrivateValue(type, item, field);
        if (now == (modern ? before : after)) {
            ReflectionHelper.setPrivateValue(type, item, modern ? after : before, field);
        }
    }
}
