package com.akashic.kunftig;

import java.io.File;

import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.common.config.Property;

import com.akashic.kunftig.combat.IndicatorPosition;
import com.akashic.kunftig.fishing.FishingProfile;

/** {@code config/kunftig.cfg}. Plain Forge configuration: Kunftig has no library dependency. */
public final class KunftigConfig {

    public enum ColorModeSetting {
        /** RGB when Angelica's font renderer runs with RGB colors enabled, 16 colors otherwise. */
        AUTO,
        /** Always send {@code §x} colors (for a renderer that understands them but is not detected). */
        RGB,
        /** Always reduce colors to the 16 legacy colors. */
        LEGACY
    }

    public static boolean nametagEnabled = true;
    public static boolean nametagVisibility = true;
    public static boolean modernTabList = true;
    public static boolean hexText = true;
    public static boolean longNames = true;
    public static boolean tabPluginNames = true;
    public static boolean essentialsNicks = true;
    public static ColorModeSetting nametagColorMode = ColorModeSetting.AUTO;

    public static IndicatorPosition attackIndicator = IndicatorPosition.CROSSHAIR;
    public static boolean attackCooldown = true;
    public static boolean sweepAttack = true;
    public static boolean attackEffects = true;
    public static boolean modernWeaponDamage = true;

    public static boolean debug = false;

    public static boolean fishingEnabled = true;
    public static FishingProfile fishingProfile = FishingProfile.VANILLA_1_7_10;
    public static boolean fishingLava = false;
    public static boolean fishingCatchAim = false;
    public static boolean fishingModernBobber = false;

    public static boolean chatSuggestions = true;

    public static boolean firstPersonCamera = true;
    public static boolean firstPersonHand = true;
    public static float damageTilt = 1.0F;
    public static String[] flatItemRenderers = {};
    public static boolean sneakEyeHeight = true;

    private static Configuration file;

    private KunftigConfig() {}

    private static Property indicator(Configuration config) {
        return config.get(
            "combat",
            "attackIndicator",
            IndicatorPosition.CROSSHAIR.name(),
            "Client side. Where the attack indicator is drawn (the option of the video settings).",
            new String[] { "OFF", "CROSSHAIR", "HOTBAR" });
    }

    /** The option of the video settings, kept in the file. */
    public static void setAttackIndicator(IndicatorPosition position) {
        attackIndicator = position;
        indicator(file).set(position.name());
        file.save();
    }

    /** The option of the chat settings screen, kept in the file. */
    public static void setChatSuggestions(boolean on) {
        chatSuggestions = on;
        file.get("chat", "autoSuggestions", true)
            .set(on);
        file.save();
    }

    static void load(File file) {
        Configuration config = new Configuration(file);
        KunftigConfig.file = config;
        config.load();

        String category = "nametag";
        config.setCategoryComment(
            category,
            "Names of any length and 24-bit colors in the tab list and over the head, as in recent Minecraft.");
        nametagEnabled = config.getBoolean(
            "enabled",
            category,
            true,
            "Announce Kunftig to servers and apply the nametag/tab styles they send.");
        nametagVisibility = config.getBoolean(
            "visibility",
            category,
            true,
            "Apply the nametag visibility (never / hideForOtherTeams / hideForOwnTeam) sent by the server.");
        String mode = config.getString(
            "colorMode",
            category,
            ColorModeSetting.AUTO.name(),
            "AUTO: 24-bit colors when Angelica's font renderer has RGB enabled, or when hexText below works, else the "
                + "nearest of the 16 colors. "
                + "RGB: always 24-bit (only if your font renderer understands the Spigot \u00a7x format). "
                + "LEGACY: always 16 colors.",
            new String[] { "AUTO", "RGB", "LEGACY" });
        nametagColorMode = ColorModeSetting.valueOf(mode);
        hexText = config.getBoolean(
            "hexText",
            category,
            true,
            "Client side. The game's own font renderer draws Spigot's \u00a7x 24-bit colors, everywhere there is text. "
                + "Angelica's font renderer replaces it and has its own option.");
        modernTabList = config.getBoolean(
            "modernTabList",
            category,
            true,
            "Client side. The tab list of recent Minecraft: columns as wide as the longest name, and the players' "
                + "heads. NecroTempus' tab list, when it is on, is drawn instead.");
        longNames = config.getBoolean(
            "longNames",
            category,
            true,
            "Server side. Tell the clients with Kunftig the whole prefixes, suffixes, nicks and tab list names. The "
                + "others always get what vanilla can read.");
        tabPluginNames = config.getBoolean(
            "tabPlugin",
            category,
            true,
            "Server side. Read the whole prefixes, suffixes and tab list names from the plugin TAB, which cuts them to "
                + "16 characters and 16 colors for 1.7.10.");
        essentialsNicks = config.getBoolean(
            "essentialsNicks",
            category,
            true,
            "Server side. Show the nick of Essentials' /nick in place of the name over the head and in the tab list "
                + "(on its own, Essentials only shows it in the chat).");

        category = "combat";
        config.setCategoryComment(category, "The attack charge of 1.9+ and its indicator.");
        attackIndicator = IndicatorPosition.valueOf(indicator(config).getString());
        attackCooldown = config.getBoolean(
            "attackCooldown",
            category,
            true,
            "Server side. An attack before the charge is full does less damage (down to 20%), and only one above 90% "
                + "can be critical or knock back for sprinting, as in 1.9+. false: 1.7.10's combat; the indicator is "
                + "still drawn.");
        sweepAttack = config.getBoolean(
            "sweepAttack",
            category,
            true,
            "Server side, with attackCooldown. A full hit with a sword, on the ground and not sprinting, also hits what "
                + "is beside the target for 1 of damage.");
        attackEffects = config.getBoolean(
            "attackEffects",
            category,
            true,
            "Server side. The attack sounds of 1.9+, the sweep's particle and the hearts a strong hit takes out.");
        modernWeaponDamage = config.getBoolean(
            "modernWeaponDamage",
            category,
            true,
            "Server side. The game's own weapons and tools do 1.21.1's damage (iron sword 6, iron axe 9). false: "
                + "1.7.10's (7 and 6). Mods' weapons are never changed.");

        category = "firstPerson";
        config.setCategoryComment(category, "The camera, the hand and the held items of 1.21.1 in the first person.");
        firstPersonCamera = config.getBoolean(
            "camera",
            category,
            true,
            "Client side. The camera of 1.21.1: bobbing, smooth sneaking, tilt toward the side of the damage, field of "
                + "view in lava, cinematic camera. false: 1.7.10's.");
        firstPersonHand = config.getBoolean(
            "hand",
            category,
            true,
            "Client side. Items, blocks, the bow and the map are held and swung as in 1.21.1. false: as in 1.7.10.");
        damageTilt = config.getFloat(
            "damageTilt",
            category,
            1.0F,
            0.0F,
            1.0F,
            "Client side. How much the camera tilts when the player is hurt (the option Damage Tilt of 1.21.1).");
        flatItemRenderers = config.getStringList(
            "flatItemRenderers",
            category,
            new String[] { "tconstruct.client.FlexibleToolRenderer" },
            "Client side. Classes of mods' item renderers that draw a flat icon where the game would, and so are held as "
                + "in 1.21.1. The other renderers keep the place their mod gave them.");
        sneakEyeHeight = config.getBoolean(
            "sneakEyeHeight",
            category,
            true,
            "Server side. The eyes of a sneaking player come down 0.35 of a block as in 1.21.1, for aiming too. Only for "
                + "clients with this mod.");

        category = "fishing";
        config.setCategoryComment(
            category,
            "Server side. The 1.21.1 fishing cycle and its Bukkit API (KunftigFishEvent, ModernFishHook).");
        fishingEnabled = config.getBoolean(
            "enabled",
            category,
            true,
            "Run the bite cycle in Kunftig's engine and fire the 1.21.1 events. false: vanilla code, no events.");
        String profile = config.getString(
            "profile",
            category,
            FishingProfile.VANILLA_1_7_10.name(),
            "Initial settings of every hook (plugins can change them per hook). VANILLA_1_7_10: identical to vanilla. "
                + "MODERN_1_21_1: 1.21.1's timings and treasure only in open water.",
            new String[] { FishingProfile.VANILLA_1_7_10.name(), FishingProfile.MODERN_1_21_1.name() });
        fishingProfile = FishingProfile.valueOf(profile);
        fishingLava = config.getBoolean(
            "lava",
            category,
            false,
            "Let every hook float and catch fish in lava (plugins can enable it per hook with setLavaFishing).");
        fishingCatchAim = config.getBoolean(
            "catchAim",
            category,
            false,
            "Aim caught items at the angler: vanilla's arc falls short when the angler stands above the water "
                + "(plugins can set it per hook with setCatchAimedAtAngler).");
        fishingModernBobber = config.getBoolean(
            "modernBobber",
            category,
            false,
            "Bobber physics of 1.16+: brakes when it hits the water (no deep dive) and floats at the drawn surface "
                + "with a gentle bob. Kunftig clients are told on join and predict the same motion.");

        category = "chat";
        config.setCategoryComment(category, "Client side. The command suggestions of recent Minecraft in the chat.");
        chatSuggestions = config.getBoolean(
            "autoSuggestions",
            category,
            true,
            "Open the list of suggestions while a command is typed (the option Command Suggestions of the chat "
                + "settings). false: only when Tab is pressed.");

        debug = config
            .getBoolean("debug", Configuration.CATEGORY_GENERAL, false, "Log every Kunftig protocol message.");

        if (config.hasChanged()) {
            config.save();
        }
    }
}
