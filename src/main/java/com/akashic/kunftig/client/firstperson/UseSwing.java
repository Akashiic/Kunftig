package com.akashic.kunftig.client.firstperson;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemEgg;
import net.minecraft.item.ItemEnderEye;
import net.minecraft.item.ItemExpBottle;
import net.minecraft.item.ItemPotion;
import net.minecraft.item.ItemSnowball;
import net.minecraft.item.ItemStack;

/**
 * The swing of 1.21.1 after using something. Only on this screen: 1.7.10's packet for it is the one of an attack, and
 * plugins would see a left click.
 */
public final class UseSwing {

    private UseSwing() {}

    /** @param changed whether the stack changed, all that 1.7.10 tells (never in creative, where nothing is spent) */
    public static void item(Minecraft mc, EntityPlayer player, ItemStack stack, boolean changed) {
        if (player.isUsingItem()) {
            return; // eating, drawing a bow: the item's own animation
        }
        boolean thrown = !changed && player.capabilities.isCreativeMode && isThrown(stack);
        if (changed || thrown) {
            swing(mc, player);
        }
        if (thrown && HandPlacer.on()) {
            mc.entityRenderer.itemRenderer.resetEquippedProgress2();
        }
    }

    private static boolean isThrown(ItemStack stack) {
        Item item = stack.getItem();
        return item instanceof ItemSnowball || item instanceof ItemEgg
            || item instanceof ItemExpBottle
            || item instanceof ItemEnderEye
            || item instanceof ItemPotion && ItemPotion.isSplash(stack.getItemDamage());
    }

    public static void swing(Minecraft mc, EntityPlayer player) {
        // A mod's off hand acts with another slot selected: that swing is not the main hand's.
        if (HandPlacer.on() && player == mc.thePlayer
            && player.inventory.currentItem < InventoryPlayer.getHotbarSize()
            && !player.isSwingInProgress) {
            player.swingProgressInt = -1;
            player.isSwingInProgress = true;
        }
    }
}
