package com.akashic.kunftig.dev;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.gui.GuiOptions;
import net.minecraft.client.gui.GuiVideoSettings;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ScreenShotHelper;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;

import com.akashic.kunftig.Kunftig;
import com.akashic.kunftig.KunftigConfig;
import com.akashic.kunftig.combat.AttackCharge;
import com.akashic.kunftig.combat.IndicatorPosition;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * Development-only check of the attack charge (never in the release jar): {@code ataque} in the file
 * {@code kunftig-rod-harness} hits a cow in a flat world with the real click, logs the damage next to 26.4.1's formula
 * and saves {@code screenshots/ataque-*.png}, then quits.
 */
public final class AttackHarness {

    private static final String WORLD = "kunftig-ataque";

    private final List<Integer> waits = new ArrayList<>();
    private final List<Runnable> actions = new ArrayList<>();
    private int last = 60;
    private boolean launched;
    private int menuTicks;
    private int ticks;
    private int next;
    private String shot;
    private EntityCow cow;
    /** Next to it, for the sweep. */
    private EntityCow beside;
    private int failures;

    private AttackHarness() {
        Minecraft mc = Minecraft.getMinecraft();
        after(
            0,
            () -> onServer = () -> server().playerNetServerHandler.setPlayerLocation(0.5D, 4.0D, 0.5D, 0.0F, 25.0F));
        // Once its chunk is sent: a cow that never moves is not offered again to a player who was not there yet.
        after(40, () -> onServer = this::spawnCow);
        after(20, () -> hold(new ItemStack(Items.iron_sword)));
        after(30, () -> shot("mira-cheia"));
        after(1, () -> hand("carga cheia", 1.0F, 1.0F));
        hit(4, "espada cheia", 6.0F, 1.0F);
        after(1, () -> shot("varredura"));
        after(4, () -> hand("espada, 5 ticks", 0.05F, 0.25F));
        after(1, () -> {
            float lost = 1000.0F - beside.getHealth();
            failures += lost == 1.0F ? 0 : 1;
            Kunftig.LOG.info("ATTACK HARNESS: {} beside the target: {} of damage", lost == 1.0F ? "ok" : "WRONG", lost);
        });
        after(0, () -> shot("mira-espada-carregando"));
        hit(3, "espada, 9 ticks", 6.0F, 9.5F / 12.5F);
        hit(3, "espada, clique seguido", 6.0F, 3.5F / 12.5F);
        after(20, () -> hold(new ItemStack(Items.diamond_axe)));
        after(8, () -> shot("mira-machado-trocado"));
        hit(20, "machado cheio", 9.0F, 1.0F);
        hit(10, "machado na metade", 9.0F, 10.5F / 20.0F);
        after(4, () -> shot("coracoes"));
        after(26, () -> mc.thePlayer.jump());
        hit(9, "crítico cheio", 9.0F * 1.5F, 1.0F);
        after(3, () -> mc.thePlayer.jump());
        hit(9, "sem crítico, 12 ticks", 9.0F, 12.5F / 20.0F);
        after(10, () -> {
            ItemStack sharp = new ItemStack(Items.iron_sword);
            sharp.addEnchantment(net.minecraft.enchantment.Enchantment.sharpness, 4); // +5 (1.7.10)
            hold(sharp);
        });
        hit(25, "afiação cheia", 6.0F, 1.0F, 5.0F);
        hit(6, "afiação, 6 ticks", 6.0F, 6.5F / 12.5F, 5.0F);
        after(10, () -> hold(new ItemStack(Items.diamond_axe)));
        after(30, () -> KunftigConfig.attackIndicator = IndicatorPosition.HOTBAR);
        hit(10, "machado cheio", 9.0F, 1.0F);
        after(3, () -> shot("barra-comeco"));
        after(9, () -> shot("barra-meio"));
        after(6, () -> shot("barra-fim"));
        after(4, () -> {
            KunftigConfig.attackIndicator = IndicatorPosition.CROSSHAIR;
            mc.thePlayer.rotationPitch = -60.0F;
            for (net.minecraft.item.Item item : new net.minecraft.item.Item[] { Items.iron_sword, Items.iron_axe,
                Items.stone_shovel, Items.stone_hoe, Items.diamond, Items.bow }) {
                Kunftig.LOG.info("ATTACK HARNESS: tooltip {}", new ItemStack(item).getTooltip(mc.thePlayer, false));
            }
        });
        after(20, () -> {
            click();
            charge("clique no ar");
        });
        after(6, () -> shot("mira-clique-no-ar"));
        after(20, () -> { mc.displayGuiScreen(new GuiVideoSettings(null, mc.gameSettings)); });
        after(2, () -> {
            for (int i = 0; i < 40; i++) {
                scroll();
            }
        });
        after(4, () -> shot("opcao-video"));
        after(4, () -> mc.displayGuiScreen(new GuiOptions(null, mc.gameSettings)));
        after(4, () -> shot("opcoes"));
        after(10, () -> {
            Kunftig.LOG.info("ATTACK HARNESS: {} failures", failures);
            mc.shutdown();
        });
    }

    static void install() {
        AttackHarness harness = new AttackHarness();
        FMLCommonHandler.instance()
            .bus()
            .register(harness);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(harness);
        Kunftig.LOG.warn("Kunftig DEV ATTACK HARNESS enabled: this client will take screenshots and quit");
    }

    private void after(int wait, Runnable action) {
        waits.add(wait);
        actions.add(action);
    }

    private void shot(String name) {
        shot = name;
    }

    private static EntityPlayerMP server() {
        return (EntityPlayerMP) MinecraftServer.getServer()
            .getConfigurationManager().playerEntityList.get(0);
    }

    private void spawnCow() {
        cow = cow(0.5D);
        beside = cow(1.6D);
    }

    private static EntityCow cow(double x) {
        EntityPlayerMP player = server();
        EntityCow cow = new EntityCow(player.worldObj);
        cow.getEntityAttribute(SharedMonsterAttributes.maxHealth)
            .setBaseValue(1000.0D);
        cow.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
            .setBaseValue(0.0D);
        cow.getEntityAttribute(SharedMonsterAttributes.knockbackResistance)
            .setBaseValue(1.0D);
        cow.setHealth(1000.0F);
        cow.setLocationAndAngles(x, 4.0D, 2.5D, 90.0F, 0.0F);
        player.worldObj.spawnEntityInWorld(cow);
        return cow;
    }

    private void hold(ItemStack stack) {
        server().inventory.setInventorySlotContents(server().inventory.currentItem, stack);
    }

    private static void click() {
        try {
            Method m = Minecraft.class.getDeclaredMethod("func_147116_af");
            m.setAccessible(true);
            m.invoke(Minecraft.getMinecraft());
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void scroll() {
        try {
            Object list = cpw.mods.fml.relauncher.ReflectionHelper.getPrivateValue(
                GuiVideoSettings.class,
                (GuiVideoSettings) Minecraft.getMinecraft().currentScreen,
                "optionsRowList",
                "field_146501_h");
            ((net.minecraft.client.gui.GuiSlot) list).scrollBy(20);
        } catch (RuntimeException e) {
            Kunftig.LOG.error("ATTACK HARNESS: no list", e);
        }
    }

    /** Hits the cow with the real click and compares its lost health some ticks later. */
    private void hit(int wait, String name, float damage, float scale) {
        hit(wait, name, damage, scale, 0.0F);
    }

    private void hit(int wait, String name, float damage, float scale, float enchantments) {
        after(wait, () -> {
            float before = cow.getHealth();
            cow.hurtResistantTime = 0;
            Kunftig.LOG.info("ATTACK HARNESS: {}: aiming at {}", name, Minecraft.getMinecraft().pointedEntity);
            click();
            charge(name);
            pending = () -> {
                float lost = before - cow.getHealth();
                float expected = damage * AttackCharge.damageFactor(scale) + enchantments * scale;
                // One tick of slack: client and server do not tick together.
                float slack = damage * (AttackCharge.damageFactor(Math.min(1.0F, scale + 0.1F))
                    - AttackCharge.damageFactor(Math.max(0.0F, scale - 0.1F)));
                boolean good = Math.abs(lost - expected) <= slack / 2 + enchantments * 0.1F + 0.01F;
                failures += good ? 0 : 1;
                Kunftig.LOG.info(
                    "ATTACK HARNESS: {} {}: {} of damage, {} expected",
                    good ? "ok" : "WRONG",
                    name,
                    lost,
                    expected);
            };
            pendingAt = ticks + 3;
        });
    }

    /** What must run in the server's thread. */
    private volatile Runnable onServer;

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        Runnable task = onServer;
        if (event.phase == TickEvent.Phase.END && task != null) {
            onServer = null;
            task.run();
        }
    }

    private void hand(String name, float min, float max) {
        float height = cpw.mods.fml.relauncher.ReflectionHelper.getPrivateValue(
            net.minecraft.client.renderer.ItemRenderer.class,
            Minecraft.getMinecraft().entityRenderer.itemRenderer,
            "equippedProgress",
            "field_78454_c");
        boolean good = height >= min && height <= max;
        failures += good ? 0 : 1;
        Kunftig.LOG.info("ATTACK HARNESS: {} hand, {}: {}", good ? "ok" : "WRONG", name, height);
    }

    @SubscribeEvent
    public void onSound(net.minecraftforge.client.event.sound.PlaySoundEvent17 event) {
        if (event.result == null) {
            failures++;
        }
        if (event.result == null || event.name.contains("attack")) {
            Kunftig.LOG.info("ATTACK HARNESS: sound {}, {}", event.name, event.result == null ? "silent" : "played");
        }
    }

    private Runnable pending;
    private int pendingAt;

    private void charge(String name) {
        float now = AttackCharge.of(Minecraft.getMinecraft().thePlayer)
            .scale(0.0F, 20.0F);
        failures += now == 0.0F ? 0 : 1;
        Kunftig.LOG.info("ATTACK HARNESS: {} client charge after {}: {}", now == 0.0F ? "ok" : "WRONG", name, now);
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
            mc.launchIntegratedServer(
                WORLD,
                WORLD,
                new WorldSettings(1L, WorldSettings.GameType.SURVIVAL, false, false, WorldType.FLAT).enableCommands());
            return;
        }
        if (mc.thePlayer == null || mc.theWorld == null) {
            return;
        }
        ticks++;
        if (pending != null && ticks >= pendingAt
            || pending != null && next < waits.size() && ticks - last >= waits.get(next)) {
            pending.run();
            pending = null;
        }
        // One a tick, each counted from the one before: the ticks the game catches up in a burst count too.
        if (next < waits.size() && ticks - last >= waits.get(next) && shot == null) {
            last = ticks;
            actions.get(next++)
                .run();
        }
    }

    @SubscribeEvent
    public void onRender(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.END || shot == null) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        ScreenShotHelper.saveScreenshot(
            mc.mcDataDir,
            String.format("ataque-%02d-%s.png", next, shot),
            mc.displayWidth,
            mc.displayHeight,
            mc.getFramebuffer());
        shot = null;
    }
}
