package io.github.thejackknife.jacksrealguards;

import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Properties;

/**
 * Settings, kept in config/guardvillagers.properties (the file name follows the mod id so
 * existing files keep working). Unknown keys are dropped, missing or bad values fall back to
 * the default, and the file is written back with every setting after loading.
 */
public final class JacksRealGuardsConfig {
    private static final Logger LOGGER = LoggerFactory.getLogger("JacksRealGuards");

    /** Guard health. Villagers have 20. */
    public static double healthModifier = 40.0;
    public static double speedModifier = 0.5;
    public static double followRangeModifier = 20.0;
    /** Health a guard gets back every 10 seconds. */
    public static float amountOfHealthRegenerated = 1.0F;
    /** Entity ids guards never pick as targets. Creepers by default, so guards don't blow up villages. */
    public static List<String> ignoredMobs = new ArrayList<>(List.of("minecraft:creeper"));
    /** Chance that a villager placed with a new village turns up with a guard next to it. */
    public static float spawnChancePerVillager = 0.5F;
    /** How far (blocks) a guard or a hurt villager calls other guards and iron golems from. */
    public static double helpRange = 16.0;
    public static boolean guardsOpenDoors = true;
    /** Night watch: how far from the bell (blocks) beds and job blocks count as part of the village. */
    public static int villageRadius = 40;
    /** Night watch: a bed or job block with nothing else within this many blocks is ignored. */
    public static int villageOutlierGap = 16;

    private JacksRealGuardsConfig() {
    }

    public static void load() {
        Path file = FabricLoader.getInstance().getConfigDir().resolve(JacksRealGuards.MODID + ".properties");
        Properties in = new Properties();
        if (Files.exists(file)) {
            try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                in.load(reader);
            } catch (IOException e) {
                LOGGER.warn("Could not read {}, using defaults: {}", file, e.toString());
            }
        }

        healthModifier = readDouble(in, "healthModifier", healthModifier);
        speedModifier = readDouble(in, "speedModifier", speedModifier);
        followRangeModifier = readDouble(in, "followRangeModifier", followRangeModifier);
        amountOfHealthRegenerated = (float) readDouble(in, "amountOfHealthRegenerated", amountOfHealthRegenerated);
        ignoredMobs = readList(in, "ignoredMobs", ignoredMobs);
        spawnChancePerVillager = (float) readDouble(in, "spawnChancePerVillager", spawnChancePerVillager);
        helpRange = readDouble(in, "helpRange", helpRange);
        guardsOpenDoors = readBoolean(in, "guardsOpenDoors", guardsOpenDoors);
        villageRadius = (int) readDouble(in, "villageRadius", villageRadius);
        villageOutlierGap = (int) readDouble(in, "villageOutlierGap", villageOutlierGap);

        Properties out = new Properties();
        out.setProperty("healthModifier", Double.toString(healthModifier));
        out.setProperty("speedModifier", Double.toString(speedModifier));
        out.setProperty("followRangeModifier", Double.toString(followRangeModifier));
        out.setProperty("amountOfHealthRegenerated", Float.toString(amountOfHealthRegenerated));
        out.setProperty("ignoredMobs", String.join(",", ignoredMobs));
        out.setProperty("spawnChancePerVillager", Float.toString(spawnChancePerVillager));
        out.setProperty("helpRange", Double.toString(helpRange));
        out.setProperty("guardsOpenDoors", Boolean.toString(guardsOpenDoors));
        out.setProperty("villageRadius", Integer.toString(villageRadius));
        out.setProperty("villageOutlierGap", Integer.toString(villageOutlierGap));
        try {
            Files.createDirectories(file.getParent());
            try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
                out.store(writer, "JacksRealGuards settings. ignoredMobs is a comma-separated list of entity ids.");
            }
        } catch (IOException e) {
            LOGGER.warn("Could not write {}: {}", file, e.toString());
        }
    }

    private static double readDouble(Properties p, String key, double fallback) {
        String value = p.getProperty(key);
        if (value == null) return fallback;
        try {
            return Double.parseDouble(value.trim());
        } catch (NumberFormatException e) {
            LOGGER.warn("Setting {} has a bad value '{}', using {}", key, value, fallback);
            return fallback;
        }
    }

    private static boolean readBoolean(Properties p, String key, boolean fallback) {
        String value = p.getProperty(key);
        if (value == null) return fallback;
        value = value.trim();
        if (value.equalsIgnoreCase("true")) return true;
        if (value.equalsIgnoreCase("false")) return false;
        LOGGER.warn("Setting {} has a bad value '{}', using {}", key, value, fallback);
        return fallback;
    }

    private static List<String> readList(Properties p, String key, List<String> fallback) {
        String value = p.getProperty(key);
        if (value == null) return fallback;
        List<String> list = new ArrayList<>();
        Arrays.stream(value.split(",")).map(String::trim).filter(s -> !s.isEmpty()).forEach(list::add);
        return list;
    }
}
