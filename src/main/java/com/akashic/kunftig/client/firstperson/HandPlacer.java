package com.akashic.kunftig.client.firstperson;

import java.nio.FloatBuffer;
import java.util.Arrays;

import net.minecraft.block.Block;
import net.minecraft.block.BlockBasePressurePlate;
import net.minecraft.block.BlockCarpet;
import net.minecraft.block.BlockDaylightDetector;
import net.minecraft.block.BlockSnow;
import net.minecraft.block.BlockTrapDoor;
import net.minecraft.client.entity.EntityClientPlayerMP;
import net.minecraft.client.renderer.GLAllocation;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.item.EnumAction;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraftforge.client.IItemRenderer;
import net.minecraftforge.client.IItemRenderer.ItemRenderType;
import net.minecraftforge.client.IItemRenderer.ItemRendererHelper;
import net.minecraftforge.client.MinecraftForgeClient;

import org.lwjgl.opengl.GL11;

import com.akashic.kunftig.KunftigConfig;
import com.akashic.kunftig.firstperson.HandTransform;
import com.akashic.kunftig.firstperson.HandTransform.Shape;
import com.akashic.kunftig.firstperson.HandTransform.Use;
import com.akashic.kunftig.firstperson.Matrix;

/** Which of 1.21.1's displays a held stack takes, and its transform on the screen. Client thread. */
public final class HandPlacer {

    private static final FloatBuffer BUFFER = GLAllocation.createDirectFloatBuffer(16);
    /** {@code block/thin_block}: 4.2 pixels up, in the units of a block drawn at 0.4. */
    private static final double THIN_LIFT = 4.2D / 16.0D / 0.4D;

    /** Of 1.7.10's plate, in its block. */
    private static final double PLATE_BOTTOM = 0.375D;

    private HandPlacer() {}

    public static boolean on() {
        return KunftigConfig.firstPersonHand;
    }

    public static void multiply(Matrix matrix) {
        BUFFER.clear();
        BUFFER.put(matrix.columns())
            .flip();
        GL11.glMultMatrix(BUFFER);
    }

    /** What to apply right before the stack is drawn; null to leave it where it is. */
    public static Matrix place(EntityClientPlayerMP player, ItemStack stack, float partial) {
        if (!on() || stack == null || stack.getItem() == null) {
            return null;
        }
        Item item = stack.getItem();
        Shape shape = Shape.FLAT;
        double yaw = 0.0D;
        double lift = 0.0D;
        IItemRenderer custom = MinecraftForgeClient.getItemRenderer(stack, ItemRenderType.EQUIPPED_FIRST_PERSON);
        if (custom != null) {
            if (!drawsFlat(custom, stack)) {
                return null; // it was placed by hand, for 1.7.10's hand
            }
        } else if (stack.getItemSpriteNumber() == 0 && item instanceof ItemBlock) {
            Block block = Block.getBlockFromItem(item);
            if (RenderBlocks.renderItemIn3d(block.getRenderType())) {
                shape = Shape.BLOCK;
                yaw = yaw(block, stack.getItemDamage());
                lift = lift(block);
            }
        }
        boolean turned = item.shouldRotateAroundWhenRendering();
        if (turned && shape == Shape.FLAT) {
            shape = Shape.ROD;
        }
        Use use = Use.NOTHING;
        double drawn = 0.0D;
        if (player.getItemInUseCount() > 0) {
            EnumAction action = stack.getItemUseAction();
            use = action == EnumAction.block ? Use.BLOCK : action == EnumAction.bow ? Use.BOW : Use.HOLD;
            drawn = stack.getMaxItemUseDuration() - (player.getItemInUseCount() - partial + 1.0D);
        }
        Matrix matrix = HandTransform.item(shape, use, player.getSwingProgress(partial), drawn, turned, yaw, lift);
        if (shape == Shape.BLOCK && Block.getBlockFromItem(item) instanceof BlockBasePressurePlate) {
            // 1.21.1's plate is a pixel high and a pixel in from each side; 1.7.10's is 4 high and as wide as a block.
            matrix.translate(0.0D, -0.5D, 0.0D)
                .scale(0.875D, 0.25D, 0.875D)
                .translate(0.0D, 0.5D - PLATE_BOTTOM, 0.0D);
        }
        return matrix;
    }

    private static boolean drawsFlat(IItemRenderer renderer, ItemStack stack) {
        return Arrays.asList(KunftigConfig.flatItemRenderers)
            .contains(
                renderer.getClass()
                    .getName())
            && !renderer
                .shouldUseRenderHelper(ItemRenderType.EQUIPPED_FIRST_PERSON, stack, ItemRendererHelper.EQUIPPED_BLOCK);
    }

    /** Thin blocks are held higher; 1.7.10 draws some of them in the middle of their block and not at its floor. */
    private static double lift(Block block) {
        boolean thin = block instanceof BlockCarpet || block instanceof BlockBasePressurePlate
            || block instanceof BlockTrapDoor
            || block instanceof BlockSnow
            || block instanceof BlockDaylightDetector;
        if (!thin) {
            return 0.0D;
        }
        if (block instanceof BlockBasePressurePlate) {
            return THIN_LIFT; // its shape is changed too, from its floor
        }
        block.setBlockBoundsForItemRender();
        return THIN_LIFT - block.getBlockBoundsMinY();
    }

    /** The turn between 1.7.10's drawing of a block and 1.21.1's model, which shows its front. */
    private static double yaw(Block block, int meta) {
        switch (block.getRenderType()) {
            case 0:
            case 16: // pistons
            case 26: // end portal frames
            case 31: // logs
            case 39: // quartz
                // 1.7.10 turns these a quarter; 1.21.1's front is on the north and 1.7.10's on the south.
                return hasFront(block, meta) ? 180.0D : -90.0D;
            case 10: // stairs
                return -90.0D;
            case 21: // fence gates
                return 90.0D;
            case 22: // chests
                return 180.0D;
            default:
                return 0.0D;
        }
    }

    private static boolean hasFront(Block block, int meta) {
        try {
            IIcon front = block.getIcon(3, meta);
            return front != block.getIcon(2, meta) && front != block.getIcon(4, meta)
                && front != block.getIcon(5, meta);
        } catch (RuntimeException e) {
            return false; // a mod's block that cannot tell
        }
    }
}
