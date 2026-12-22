package com.akashic.kunftig.client.combat;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.List;
import java.util.Locale;

import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.EnumCreatureAttribute;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;

import com.akashic.kunftig.combat.AttackSpeeds;
import com.akashic.kunftig.combat.ChargeRule;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/**
 * A weapon's description as {@code ItemStack#addAttributeTooltips} of Minecraft 1.21.1 writes it: the whole damage and
 * the attack speed, in place of 1.7.10's "+5 Attack Damage". Only where the charge counts.
 */
public final class WeaponTooltip {

    public static final WeaponTooltip INSTANCE = new WeaponTooltip();

    private static final String DAMAGE = SharedMonsterAttributes.attackDamage.getAttributeUnlocalizedName();
    private static final DecimalFormat NUMBER = new DecimalFormat(
        "#.##",
        DecimalFormatSymbols.getInstance(Locale.ROOT));

    private WeaponTooltip() {}

    @SubscribeEvent(priority = EventPriority.HIGH)
    public void onTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.itemStack;
        if (!ChargeRule.onClient() || stack == null || stack.getItem() == null) {
            return;
        }
        double speed = AttackSpeeds.ofTool(stack);
        if (Double.isNaN(speed)) {
            return;
        }
        List<String> lines = event.toolTip;
        String header = EnumChatFormatting.GRAY + StatCollector.translateToLocal("kunftig.combat.mainhand");
        String speedLine = line(speed, AttackSpeeds.ATTRIBUTE);
        for (Object o : stack.getAttributeModifiers()
            .get(DAMAGE)) {
            AttributeModifier modifier = (AttributeModifier) o;
            int at = modifier.getOperation() == 0 ? lines.indexOf(vanillaLine(stack, modifier)) : -1;
            if (at >= 0) {
                lines.set(at, header);
                lines.add(at + 1, line(modifier.getAmount() + 1.0D, DAMAGE));
                lines.add(at + 2, speedLine);
                return;
            }
        }
        // One with no damage of its own to show: a hoe, Tinkers' weapons.
        lines.add("");
        lines.add(header);
        lines.add(speedLine);
    }

    /** What 1.7.10 wrote for it, sharpness included. */
    private static String vanillaLine(ItemStack stack, AttributeModifier modifier) {
        double amount = modifier.getAmount() + EnchantmentHelper.func_152377_a(stack, EnumCreatureAttribute.UNDEFINED);
        return EnumChatFormatting.BLUE + StatCollector.translateToLocalFormatted(
            "attribute.modifier.plus.0",
            ItemStack.field_111284_a.format(amount),
            StatCollector.translateToLocal("attribute.name." + DAMAGE));
    }

    private static String line(double value, String attribute) {
        return EnumChatFormatting.DARK_GREEN + " "
            + StatCollector.translateToLocalFormatted(
                "kunftig.combat.equals",
                NUMBER.format(value),
                StatCollector.translateToLocal("attribute.name." + attribute));
    }
}
