package dev.sterner.guardvillagers;

import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Properties;

/**
 * Settings for Guard Villagers. Same options and defaults as the original (which used MidnightLib),
 * stored in config/guardvillagers.properties. The file is created with the defaults on first start;
 * missing or invalid entries fall back to the default and the file is rewritten with every option.
 * Lists (mobBlackList) are comma-separated entity ids.
 */
public class GuardVillagersConfig {
    private static final Logger LOGGER = LoggerFactory.getLogger("guardvillagers");

    public static int reputationRequirementToBeAttacked = -100;
    public static int reputationRequirement = 15;
    public static boolean guardEntitysRunFromPolarBears = false;
    public static boolean guardEntitysOpenDoors = true;
    public static boolean guardEntityFormation = true;
    public static boolean clericHealing = true;
    public static boolean armorerRepairGuardEntityArmor = true;
    public static boolean attackAllMobs = true;
    public static boolean guardAlwaysShield = false;
    public static boolean friendlyFire = true;
    // Creepers are left alone by default, like iron golems do, so guards don't blow up villages.
    public static List<String> mobBlackList = new ArrayList<>(List.of("minecraft:creeper"));
    public static float amountOfHealthRegenerated = 1F;
    public static boolean followHero = true;
    // Twice a villager's 20 health (Jack, 2026-12-08).
    public static double healthModifier = 40D;
    public static double speedModifier = 0.5D;
    // Emerald upgrade shop (sneak + right-click a guard while holding an emerald).
    public static boolean upgradeShopEnabled = true;
    public static int armorUpgradeCostChainmail = 8;
    public static int armorUpgradeCostIron = 16;
    public static int armorUpgradeCostDiamond = 32;
    public static int weaponUpgradeCostTier1 = 12;
    public static int weaponUpgradeCostTier2 = 24;
    public static double followRangeModifier = 20D;
    public static boolean giveGuardStuffHotv = false;
    public static boolean setGuardPatrolHotv = false;
    public static float chanceToDropEquipment = 100F;
    public static boolean useSteveModel = true;
    public static boolean raidAnimals = false;
    public static boolean witchesVillager = true;
    public static boolean blackSmithHealing = true;
    public static boolean convertVillagerIfHaveHotv = false;
    public static double guardVillagerHelpRange = 50;
    public static boolean illagersRunFromPolarBears = true;
    public static boolean villagersRunFromPolarBears = true;
    public static boolean guardArrowsHurtVillagers = true;
    public static float spawnChancePerVillager = 0.5f;

    public static void load() {
        Path file = FabricLoader.getInstance().getConfigDir().resolve("guardvillagers.properties");
        Properties props = new Properties();
        if (Files.exists(file)) {
            try (Reader r = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                props.load(r);
            } catch (IOException e) {
                LOGGER.warn("[guardvillagers] Could not read {}: {}; using defaults", file, e.toString());
            }
        }
        Properties out = new Properties();
        for (Field f : options()) {
            String key = f.getName();
            String raw = props.getProperty(key);
            try {
                if (raw != null) set(f, raw.trim());
            } catch (RuntimeException e) {
                LOGGER.warn("[guardvillagers] Bad value for {}: '{}'; using the default", key, raw);
            }
            out.setProperty(key, get(f));
        }
        try {
            Files.createDirectories(file.getParent());
            try (Writer w = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
                out.store(w, "Guard Villagers settings (mobBlackList: comma-separated entity ids, e.g. minecraft:creeper)");
            }
        } catch (IOException e) {
            LOGGER.warn("[guardvillagers] Could not write {}: {}", file, e.toString());
        }
    }

    private static List<Field> options() {
        List<Field> list = new ArrayList<>();
        for (Field f : GuardVillagersConfig.class.getDeclaredFields()) {
            int m = f.getModifiers();
            if (Modifier.isPublic(m) && Modifier.isStatic(m) && !Modifier.isFinal(m)) list.add(f);
        }
        return list;
    }

    private static void set(Field f, String v) {
        try {
            Class<?> t = f.getType();
            if (t == int.class) f.setInt(null, Integer.parseInt(v));
            else if (t == float.class) f.setFloat(null, Float.parseFloat(v));
            else if (t == double.class) f.setDouble(null, Double.parseDouble(v));
            else if (t == boolean.class) {
                if (!v.equalsIgnoreCase("true") && !v.equalsIgnoreCase("false")) throw new IllegalArgumentException(v);
                f.setBoolean(null, Boolean.parseBoolean(v));
            } else if (t == List.class) {
                List<String> l = new ArrayList<>();
                for (String s : v.split(",")) if (!s.isBlank()) l.add(s.trim());
                f.set(null, l);
            }
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String get(Field f) {
        try {
            Object o = f.get(null);
            if (o instanceof List<?> l) return String.join(",", l.stream().map(String::valueOf).toList());
            return String.valueOf(o);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }
}
