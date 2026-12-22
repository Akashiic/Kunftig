package com.akashic.kunftig.dev;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityClientPlayerMP;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.renderer.EntityRenderer;
import net.minecraft.client.renderer.ItemRenderer;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MouseHelper;
import net.minecraft.util.ScreenShotHelper;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;

import org.lwjgl.opengl.Display;

import com.akashic.kunftig.Kunftig;
import com.akashic.kunftig.KunftigConfig;
import com.akashic.kunftig.client.firstperson.CameraMotion;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.ReflectionHelper;

/**
 * Development-only check of 1.21.1's first person (never in the release jar): {@code mao} in the file
 * {@code kunftig-rod-harness} holds a list of things in a flat world, still, swung at a fixed point and in use, saves
 * {@code screenshots/mao-*.png} ({@code mao antes}: with 1.7.10's hand and camera, {@code antes-*.png}), checks the
 * sneaking eyes on both sides and the side of a hit, then quits.
 */
public final class HandHarness {

    private final String prefix;
    private final List<Integer> waits = new ArrayList<>();
    private final List<Runnable> actions = new ArrayList<>();
    private int last = 60;
    private boolean launched;
    private int menuTicks;
    private int ticks;
    private int next;
    private String shot;
    private int failures;
    /** The swing drawn whatever the player does, or below 0. */
    private float swing = -1.0F;
    /** Ticks the item has been in use, or below 0. */
    private int used = -1;
    private volatile Runnable onServer;

    private HandHarness(boolean before) {
        prefix = before ? "antes" : "mao";
        KunftigConfig.firstPersonHand = !before;
        KunftigConfig.firstPersonCamera = !before;
        Minecraft mc = Minecraft.getMinecraft();
        after(0, () -> onServer = () -> {
            server().worldObj.setWorldTime(6000L);
            server().worldObj.getGameRules()
                .setOrCreateGameRule("doMobSpawning", "false");
            server().playerNetServerHandler.setPlayerLocation(0.5D, 4.0D, 0.5D, 0.0F, 0.0F);
        });
        after(20, () -> {});
        still("vazia", null);
        still("espada", new ItemStack(Items.diamond_sword));
        for (int i = 1; i < 6; i++) {
            swung("espada-golpe-" + i, i / 6.0F);
        }
        used("espada-bloqueio", 10);
        still("arco", new ItemStack(Items.bow));
        used("arco-puxado", 25);
        still("maca", new ItemStack(Items.apple));
        used("maca-comendo", 14);
        still("vara", new ItemStack(Items.fishing_rod));
        still("mapa", new ItemStack(Items.filled_map));
        swung("mapa-golpe", 0.3F);
        after(4, () -> mc.thePlayer.rotationPitch = 60.0F);
        after(6, () -> shot("mapa-baixo"));
        after(1, () -> mc.thePlayer.rotationPitch = 0.0F);
        still("pedra", new ItemStack(Blocks.stone));
        swung("pedra-golpe", 0.3F);
        still("fornalha", new ItemStack(Blocks.furnace));
        still("abobora", new ItemStack(Blocks.pumpkin));
        still("bau", new ItemStack(Blocks.chest));
        still("escada", new ItemStack(Blocks.oak_stairs));
        still("portao", new ItemStack(Blocks.fence_gate));
        still("cerca", new ItemStack(Blocks.fence));
        still("bigorna", new ItemStack(Blocks.anvil));
        still("tapete", new ItemStack(Blocks.carpet, 1, 14));
        still("placa", new ItemStack(Blocks.stone_pressure_plate));
        still("alcapao", new ItemStack(Blocks.trapdoor));
        still("tocha", new ItemStack(Blocks.torch));
        still("bancada", new ItemStack(Blocks.crafting_table));
        still("botao", new ItemStack(Blocks.stone_button));
        still("ejetor", new ItemStack(Blocks.dispenser));
        still("tronco", new ItemStack(Blocks.log));
        still("neve", new ItemStack(Blocks.snow_layer));
        still("laje", new ItemStack(Blocks.stone_slab));
        still("vidraca", new ItemStack(Blocks.glass_pane));
        still("sensor", new ItemStack(Blocks.daylight_detector));
        still("encantamento", new ItemStack(Blocks.enchanting_table));

        if (Loader.isModLoaded("backhand")) {
            after(0, () -> offHand(new ItemStack(Items.diamond_sword)));
            still("segunda-mao", new ItemStack(Blocks.stone));
            after(0, () -> offHand(null));
        }
        if (Loader.isModLoaded("TConstruct")) {
            for (String tool : new String[] { "broadsword", "pickaxe" }) {
                still("tinkers-" + tool, tinkers(tool));
                swung("tinkers-" + tool + "-golpe", 0.3F);
            }
        }
        after(0, () -> hold(new ItemStack(Items.snowball, 16)));
        after(20, () -> mc.playerController.sendUseItem(mc.thePlayer, mc.theWorld, mc.thePlayer.getHeldItem()));
        after(
            1,
            () -> check("swing of a snowball", mc.thePlayer.isSwingInProgress ? 1.0F : 0.0F, before ? 0.0F : 1.0F));

        after(10, () -> cinematic(true));
        after(60, () -> {
            float turn = mc.gameSettings.mouseSensitivity * 0.6F + 0.2F;
            float whole = 200.0F * turn * turn * turn * 8.0F * 0.15F;
            check("cinematic turn", (mc.thePlayer.rotationYaw - yawBefore) / whole, before ? 0.65F : 0.95F); // 3
                                                                                                             // seconds
                                                                                                             // at one a
            // second: 1 - e^-3
            cinematic(false);
            mc.thePlayer.rotationYaw = 0.0F;
        });

        after(0, () -> onServer = () -> server().worldObj.setBlock(0, 5, 0, Blocks.lava, 0, 2));
        after(5, () -> {
            check("field of view in lava", fov(), before ? 70.0F : 60.0F);
            shot("lava");
        });
        after(1, () -> onServer = () -> {
            server().worldObj.setBlockToAir(0, 5, 0);
            server().extinguish();
            server().setHealth(20.0F);
        });
        after(40, () -> hold(new ItemStack(Items.fishing_rod)));
        after(20, () -> mc.playerController.sendUseItem(mc.thePlayer, mc.theWorld, mc.thePlayer.getHeldItem()));
        after(30, () -> shot("linha"));
        after(1, () -> mc.playerController.sendUseItem(mc.thePlayer, mc.theWorld, mc.thePlayer.getHeldItem()));

        after(5, () -> hold(null));
        after(10, () -> shot("em-pe"));
        after(1, () -> sneak(true));
        for (int i = 0; i < 4; i++) {
            after(1, () -> eyes("agachando", 0));
        }
        after(12, () -> eyes("agachado", 1.27F));
        after(1, () -> shot("agachado"));
        after(1, () -> sneak(false));
        after(12, () -> eyes("de pé", 1.62F));

        // The zombie stands to the left and ahead (looking south): 1.21.1 tilts the view toward it.
        after(1, () -> onServer = () -> {
            EntityZombie zombie = new EntityZombie(server().worldObj);
            zombie.setPosition(server().posX + 2.0D, server().posY, server().posZ + 2.0D);
            server().attackEntityFrom(DamageSource.causeMobDamage(zombie), 1.0F);
        });
        after(3, () -> shot("dano-esquerda"));
        after(1, () -> {
            float yaw = CameraMotion.hurtYaw(mc.thePlayer, -1000.0F);
            check("side of the hit", yaw, before ? -1000.0F : 45.0F);
        });
        after(20, () -> {
            Kunftig.LOG.info("HAND HARNESS: {} failures", failures);
            mc.shutdown();
        });
    }

    static void install(boolean before) {
        FMLCommonHandler.instance()
            .bus()
            .register(new HandHarness(before));
        Kunftig.LOG.warn("Kunftig DEV HAND HARNESS enabled: this client will take screenshots and quit");
    }

    private void after(int wait, Runnable action) {
        waits.add(wait);
        actions.add(action);
    }

    private void still(String name, ItemStack stack) {
        after(1, () -> hold(stack));
        after(24, () -> shot(name));
    }

    private void swung(String name, float progress) {
        after(1, () -> swing = progress);
        after(1, () -> shot(name));
        after(1, () -> swing = -1.0F);
    }

    private void used(String name, int time) {
        after(1, () -> used = time);
        after(1, () -> shot(name));
        after(1, () -> {
            used = -1;
            Minecraft.getMinecraft().thePlayer.clearItemInUse();
        });
    }

    private void shot(String name) {
        shot = name;
    }

    private static EntityPlayerMP server() {
        return (EntityPlayerMP) MinecraftServer.getServer()
            .getConfigurationManager().playerEntityList.get(0);
    }

    private static void hold(ItemStack stack) {
        server().inventory.setInventorySlotContents(server().inventory.currentItem, stack);
    }

    private float yawBefore;

    /** A mouse that moves 200 once, then stays. */
    private void cinematic(boolean on) {
        Minecraft mc = Minecraft.getMinecraft();
        mc.gameSettings.smoothCamera = on;
        yawBefore = on ? mc.thePlayer.rotationYaw : 0.0F;
        mc.mouseHelper = !on ? new MouseHelper() : new MouseHelper() {

            private boolean moved;

            @Override
            public void mouseXYChange() {
                deltaX = moved ? 0 : 200;
                deltaY = 0;
                moved = true;
            }
        };
    }

    /** Xvfb has no window manager, so the window never has the focus on its own. */
    private static void focus(Minecraft mc) {
        try {
            Field display = Display.class.getDeclaredField("display_impl");
            display.setAccessible(true);
            Field focused = display.get(null)
                .getClass()
                .getDeclaredField("focused");
            focused.setAccessible(true);
            focused.setBoolean(display.get(null), true);
            mc.inGameHasFocus = true;
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static float fov() {
        try {
            Method method = ReflectionHelper.findMethod(
                EntityRenderer.class,
                Minecraft.getMinecraft().entityRenderer,
                new String[] { "getFOVModifier", "func_78481_a" },
                float.class,
                boolean.class);
            return (Float) method.invoke(Minecraft.getMinecraft().entityRenderer, 1.0F, true);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static ItemStack tinkers(String name) {
        try {
            Item tool = (Item) Class.forName("tconstruct.tools.TinkerTools")
                .getField(name)
                .get(null);
            Item[] parts = new Item[3];
            String[] names = name.equals("broadsword") ? new String[] { "swordBlade", "toolRod", "wideGuard" }
                : new String[] { "pickaxeHead", "toolRod", "binding" };
            for (int i = 0; i < 3; i++) {
                parts[i] = (Item) Class.forName("tconstruct.tools.TinkerTools")
                    .getField(names[i])
                    .get(null);
            }
            Object builder = Class.forName("tconstruct.library.crafting.ToolBuilder")
                .getField("instance")
                .get(null);
            return (ItemStack) builder.getClass()
                .getMethod("buildTool", ItemStack.class, ItemStack.class, ItemStack.class, String.class)
                .invoke(
                    builder,
                    new ItemStack(parts[0], 1, 2),
                    new ItemStack(parts[1], 1, 0),
                    new ItemStack(parts[2], 1, 2),
                    tool.getUnlocalizedName());
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Backhand's off hand. */
    private static void offHand(ItemStack stack) {
        for (EntityPlayer player : new EntityPlayer[] { server(), Minecraft.getMinecraft().thePlayer }) {
            try {
                Class.forName("xonin.backhand.api.core.BackhandUtils")
                    .getMethod("setPlayerOffhandItem", EntityPlayer.class, ItemStack.class)
                    .invoke(null, player, stack);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        }
    }

    private static void sneak(boolean down) {
        KeyBinding.setKeyBindState(Minecraft.getMinecraft().gameSettings.keyBindSneak.getKeyCode(), down);
    }

    private void check(String name, float value, float expected) {
        boolean good = Math.abs(value - expected) < 0.01F;
        failures += good ? 0 : 1;
        Kunftig.LOG.info("HAND HARNESS: {} {}: {}, expected {}", good ? "ok" : "WRONG", name, value, expected);
    }

    /** The eyes over the feet: the camera's, and what each side aims from. */
    private void eyes(String name, float expected) {
        EntityClientPlayerMP player = Minecraft.getMinecraft().thePlayer;
        double feet = player.boundingBox.minY;
        float camera = (float) (player.posY - feet) - CameraMotion.INSTANCE.lower(player, 1.0F);
        float aim = (float) (player.getPosition(1.0F).yCoord - feet);
        EntityPlayer server = server();
        Kunftig.LOG.info("HAND HARNESS: {}: camera {}, aim {}, server {}", name, camera, aim, server.getEyeHeight());
        if (expected > 0) {
            check(name + " camera", camera, expected);
            check(name + " aim", aim, expected);
        }
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        Runnable task = onServer;
        if (event.phase == TickEvent.Phase.END && task != null) {
            onServer = null;
            task.run();
        }
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (event.phase != TickEvent.Phase.START) {
            return;
        }
        if (!launched && mc.theWorld == null
            && (mc.currentScreen instanceof GuiMainMenu || mc.currentScreen != null && ++menuTicks > 60)) {
            launched = true;
            mc.gameSettings.pauseOnLostFocus = false;
            mc.gameSettings.guiScale = 2;
            mc.gameSettings.clouds = false;
            mc.launchIntegratedServer(
                "kunftig-mao",
                "kunftig-mao",
                new WorldSettings(1L, WorldSettings.GameType.SURVIVAL, false, false, WorldType.FLAT).enableCommands());
            return;
        }
        if (mc.thePlayer == null || mc.theWorld == null) {
            return;
        }
        ticks++;
        if (next < waits.size() && ticks - last >= waits.get(next) && shot == null) {
            last = ticks;
            actions.get(next++)
                .run();
        }
    }

    @SubscribeEvent
    public void onRender(TickEvent.RenderTickEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (event.phase == TickEvent.Phase.START) {
            if (mc.gameSettings.smoothCamera) {
                focus(mc);
            }
            EntityClientPlayerMP player = mc.thePlayer;
            ItemStack held = player == null ? null : player.getHeldItem();
            if (swing >= 0.0F && player != null) {
                player.swingProgress = swing;
                player.prevSwingProgress = swing;
            }
            if (used >= 0 && held != null) {
                player.setItemInUse(held, held.getMaxItemUseDuration() - used);
            }
            if (swing >= 0.0F || used >= 0) {
                for (String[] field : new String[][] { { "equippedProgress", "field_78454_c" },
                    { "prevEquippedProgress", "field_78451_d" } }) {
                    ReflectionHelper
                        .setPrivateValue(ItemRenderer.class, mc.entityRenderer.itemRenderer, 1.0F, field[0], field[1]);
                }
            }
            return;
        }
        if (shot == null) {
            return;
        }
        ScreenShotHelper.saveScreenshot(
            mc.mcDataDir,
            String.format("%s-%s.png", prefix, shot),
            mc.displayWidth,
            mc.displayHeight,
            mc.getFramebuffer());
        shot = null;
    }
}
