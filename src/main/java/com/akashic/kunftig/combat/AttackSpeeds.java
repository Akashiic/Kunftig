package com.akashic.kunftig.combat;

import java.util.Collection;
import java.util.Set;

import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumAction;
import net.minecraft.item.Item;
import net.minecraft.item.Item.ToolMaterial;
import net.minecraft.item.ItemAxe;
import net.minecraft.item.ItemHoe;
import net.minecraft.item.ItemPickaxe;
import net.minecraft.item.ItemSpade;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;

/**
 * The attack speed attribute of 1.9+ (attacks per second, 4 with bare hands). Computed from what both sides know (the
 * equipment and the effects) instead of registered as an attribute: 1.7.10's client is disconnected by a synced
 * attribute it does not know. An item's own {@value #ATTRIBUTE} modifier (NBT {@code AttributeModifiers} or a mod's
 * code) wins over the table by kind of tool, whose values are those of Minecraft 26.4.1.
 */
public final class AttackSpeeds {

    public static final String ATTRIBUTE = "generic.attackSpeed";
    private static final double BASE = 4.0D;
    private static final double MAX = 1024.0D;
    private static final float SWORD = -2.4F;
    private static final float PICKAXE = -2.8F;
    private static final float SHOVEL = -3.0F;
    /** The weakest sword's attack damage bonus: an item of an unknown kind that hits as hard is a weapon. */
    private static final double WEAPON_DAMAGE = 4.0D;

    private AttackSpeeds() {}

    /** The player's attack speed now. */
    public static double of(EntityPlayer player) {
        double add = BASE;
        double base = 0.0D;
        double total = 1.0D;
        for (int slot = 0; slot < 5; slot++) {
            ItemStack stack = player.getEquipmentInSlot(slot);
            if (stack == null || stack.getItem() == null) {
                continue;
            }
            Collection<AttributeModifier> own = modifiers(stack, ATTRIBUTE);
            if (own.isEmpty() && slot == 0) {
                add += byKind(stack);
            }
            for (AttributeModifier m : own) {
                switch (m.getOperation()) {
                    case 0:
                        add += m.getAmount();
                        break;
                    case 1:
                        base += m.getAmount();
                        break;
                    default:
                        total *= 1.0D + m.getAmount();
                }
            }
        }
        PotionEffect haste = player.getActivePotionEffect(Potion.digSpeed);
        if (haste != null) {
            total *= 1.0D + 0.1F * (haste.getAmplifier() + 1);
        }
        PotionEffect fatigue = player.getActivePotionEffect(Potion.digSlowdown);
        if (fatigue != null) {
            total *= 1.0D - 0.1F * (fatigue.getAmplifier() + 1);
        }
        return Math.max(0.0D, Math.min(MAX, (add + add * base) * total));
    }

    /** Ticks to a full charge with what the player holds. */
    public static float delay(EntityPlayer player) {
        return AttackCharge.delay(of(player));
    }

    @SuppressWarnings("unchecked")
    private static Collection<AttributeModifier> modifiers(ItemStack stack, String attribute) {
        return stack.getAttributeModifiers()
            .get(attribute);
    }

    /** For the item's description: the speed with it in hand, NaN when it is no tool or writes its own. */
    public static double ofTool(ItemStack stack) {
        double kind = byKind(stack);
        boolean tool = kind != 0.0D || stack.getItem() instanceof ItemHoe;
        return tool && modifiers(stack, ATTRIBUTE).isEmpty() ? BASE + kind : Double.NaN;
    }

    private static double byKind(ItemStack stack) {
        Item item = stack.getItem();
        if (item instanceof ItemSword) {
            return SWORD;
        }
        if (item instanceof ItemAxe) {
            return axe(((ItemAxe) item).func_150913_i());
        }
        if (item instanceof ItemPickaxe) {
            return PICKAXE;
        }
        if (item instanceof ItemSpade) {
            return SHOVEL;
        }
        if (item instanceof ItemHoe) {
            return hoe(((ItemHoe) item).getToolMaterialName());
        }
        // Mods' tools and weapons that extend none of them (Tinkers' Construct's, for one).
        if (item.getItemUseAction(stack) == EnumAction.block) {
            return SWORD; // every weapon that parries is a sword of sorts
        }
        Set<String> classes = item.getToolClasses(stack);
        if (classes.contains("axe")) {
            return axe(null);
        }
        if (classes.contains("pickaxe")) {
            return PICKAXE;
        }
        if (classes.contains("shovel")) {
            return SHOVEL;
        }
        for (AttributeModifier m : modifiers(
            stack,
            SharedMonsterAttributes.attackDamage.getAttributeUnlocalizedName())) {
            if (m.getOperation() == 0 && m.getAmount() >= WEAPON_DAMAGE) {
                return SWORD;
            }
        }
        return 0.0D;
    }

    static double axe(ToolMaterial material) {
        if (material == ToolMaterial.WOOD || material == ToolMaterial.STONE) {
            return -3.2F;
        }
        return material == ToolMaterial.IRON ? -3.1F : -3.0F;
    }

    static double hoe(String material) {
        switch (material) {
            case "WOOD":
            case "GOLD":
                return -3.0F;
            case "STONE":
                return -2.0F;
            case "IRON":
                return -1.0F;
            default:
                return 0.0F; // diamond and better
        }
    }
}
