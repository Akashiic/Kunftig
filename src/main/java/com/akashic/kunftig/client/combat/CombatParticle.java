package com.akashic.kunftig.client.combat;

import java.util.Random;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.EntityFX;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;

import org.lwjgl.opengl.GL11;

/** The two particles of a hit in Minecraft 1.21.1, each with its own picture (at its path there). */
abstract class CombatParticle extends EntityFX {

    /** 1.7.10's layer for particles that bind their own texture. */
    private static final int OWN_TEXTURE = 3;

    private CombatParticle(World world, double x, double y, double z) {
        super(world, x, y, z, 0.0D, 0.0D, 0.0D);
    }

    static ResourceLocation texture(String name) {
        return new ResourceLocation("textures/particle/" + name + ".png");
    }

    /** The server's sweep at a place, if the particle setting lets it through. */
    static void sweep(double x, double y, double z) {
        Minecraft mc = Minecraft.getMinecraft();
        if (wanted(mc)) {
            mc.effectRenderer.addEffect(new Sweep(mc.theWorld, x, y, z));
        }
    }

    static void hearts(double x, double y, double z, int count) {
        Minecraft mc = Minecraft.getMinecraft();
        Random random = mc.theWorld.rand;
        for (int i = 0; i < count; i++) {
            if (wanted(mc)) {
                mc.effectRenderer.addEffect(
                    new Heart(
                        mc.theWorld,
                        x + random.nextGaussian() * 0.1D,
                        y,
                        z + random.nextGaussian() * 0.1D,
                        random.nextGaussian() * 0.2D,
                        random.nextGaussian() * 0.2D,
                        random.nextGaussian() * 0.2D));
            }
        }
    }

    /** "Decreased" drops a third of them, "minimal" all. */
    private static boolean wanted(Minecraft mc) {
        int setting = mc.gameSettings.particleSetting;
        return setting == 0 || setting == 1 && mc.theWorld.rand.nextInt(3) != 0;
    }

    @Override
    public int getFXLayer() {
        return OWN_TEXTURE;
    }

    abstract ResourceLocation picture();

    /** Half its side, in blocks. */
    abstract float size(float partial);

    @Override
    public void renderParticle(Tessellator t, float partial, float rx, float rxz, float rz, float ryz, float rxy) {
        Minecraft.getMinecraft()
            .getTextureManager()
            .bindTexture(picture());
        float s = size(partial);
        double x = prevPosX + (posX - prevPosX) * partial - interpPosX;
        double y = prevPosY + (posY - prevPosY) * partial - interpPosY;
        double z = prevPosZ + (posZ - prevPosZ) * partial - interpPosZ;
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        GL11.glDisable(GL11.GL_LIGHTING);
        RenderHelper.disableStandardItemLighting();
        t.startDrawingQuads();
        t.setBrightness(getBrightnessForRender(partial));
        t.setColorRGBA_F(particleRed, particleGreen, particleBlue, 1.0F);
        t.addVertexWithUV(x - rx * s - ryz * s, y - rxz * s, z - rz * s - rxy * s, 1.0D, 1.0D);
        t.addVertexWithUV(x - rx * s + ryz * s, y + rxz * s, z - rz * s + rxy * s, 1.0D, 0.0D);
        t.addVertexWithUV(x + rx * s + ryz * s, y + rxz * s, z + rz * s + rxy * s, 0.0D, 0.0D);
        t.addVertexWithUV(x + rx * s - ryz * s, y - rxz * s, z + rz * s - rxy * s, 0.0D, 1.0D);
        t.draw();
        GL11.glEnable(GL11.GL_LIGHTING);
    }

    /** {@code AttackSweepParticle}: eight pictures in four ticks, always bright. */
    private static final class Sweep extends CombatParticle {

        private static final int FRAMES = 8;
        private static final ResourceLocation[] PICTURES = new ResourceLocation[FRAMES];
        static {
            for (int i = 0; i < FRAMES; i++) {
                PICTURES[i] = texture("sweep_" + i);
            }
        }

        Sweep(World world, double x, double y, double z) {
            super(world, x, y, z);
            particleMaxAge = 4;
            particleRed = particleGreen = particleBlue = rand.nextFloat() * 0.6F + 0.4F;
        }

        @Override
        public void onUpdate() {
            prevPosX = posX;
            prevPosY = posY;
            prevPosZ = posZ;
            if (particleAge++ >= particleMaxAge) {
                setDead();
            }
        }

        @Override
        ResourceLocation picture() {
            return PICTURES[Math.min(particleAge, particleMaxAge) * (FRAMES - 1) / particleMaxAge];
        }

        @Override
        float size(float partial) {
            return 1.0F;
        }

        @Override
        public int getBrightnessForRender(float partial) {
            return 0xF000F0;
        }
    }

    /** {@code CritParticle} as {@code DamageIndicatorProvider} makes it: a dark heart that jumps out and falls. */
    private static final class Heart extends CombatParticle {

        private static final ResourceLocation PICTURE = texture("damage");
        private static final double GRAVITY = 0.04D * 0.5D;
        private static final double FRICTION = 0.7D;

        Heart(World world, double x, double y, double z, double speedX, double speedY, double speedZ) {
            super(world, x, y, z);
            motionX = motionX * 0.1D + speedX * 0.4D;
            motionY = motionY * 0.1D + (speedY + 1.0D) * 0.4D;
            motionZ = motionZ * 0.1D + speedZ * 0.4D;
            particleRed = particleGreen = particleBlue = (float) (Math.random() * 0.3D + 0.6D);
            particleScale *= 0.75F;
            particleMaxAge = 20;
            noClip = true;
            onUpdate();
        }

        @Override
        public void onUpdate() {
            prevPosX = posX;
            prevPosY = posY;
            prevPosZ = posZ;
            if (particleAge++ >= particleMaxAge) {
                setDead();
            } else {
                motionY -= GRAVITY;
                moveEntity(motionX, motionY, motionZ);
                motionX *= FRICTION;
                motionY *= FRICTION;
                motionZ *= FRICTION;
            }
            particleGreen *= 0.96F;
            particleBlue *= 0.9F;
        }

        @Override
        ResourceLocation picture() {
            return PICTURE;
        }

        @Override
        float size(float partial) {
            return 0.1F * particleScale
                * MathHelper.clamp_float((particleAge + partial) / particleMaxAge * 32.0F, 0.0F, 1.0F);
        }
    }
}
