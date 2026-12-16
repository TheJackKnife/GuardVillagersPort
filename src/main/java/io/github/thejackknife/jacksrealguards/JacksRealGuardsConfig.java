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
    // Features. Each one can be switched off; a switched-off feature costs nothing.
    /** Sword guards block with a shield from their off-hand. */
    public static boolean shields = true;
    /** Hurt guards eat food from their food slot. */
    public static boolean eating = true;
    /** Before eating, hurt guards step back from the fight (behind a golem if one is near). */
    public static boolean fallBackWhenHurt = true;
    /** Guards ring the village bell when hostile mobs show up. */
    public static boolean ringBell = true;
    /** Guards gather at a bell a player rings. */
    public static boolean answerPlayerBell = true;
    /** Guards repair damaged iron golems for free. */
    public static boolean repairGolems = true;
    /** Guards with worn gear fix it for free at an anvil or a smith's workstation. */
    public static boolean repairOwnGear = true;
    /** At night, half the guards stand watch at the village edge. */
    public static boolean nightWatch = true;
    /** Guards call nearby guards and iron golems to help; a hurt villager does too. */
    public static boolean callForHelp = true;
    /** Guards go after mobs attacking villagers. */
    public static boolean defendVillagers = true;
    /** Sneak-right-click an unemployed or nitwit villager with a sword or crossbow to make a guard. */
    public static boolean convertVillagers = true;
    /** New villages come with guards. */
    public static boolean spawnInVillages = true;
    /** Right-clicking a guard opens its gear screen. */
    public static boolean gearScreen = true;
    /** Guards ignore targets more than 8 blocks above or below them (except whoever hurts them). */
    public static boolean targetHeightLimit = true;
    /** Guards never hurt a player who isn't the one they're fighting, and hold fire if one is in the way. */
    public static boolean protectInnocentPlayers = true;
    /** Tamed wolves never attack guards. */
    public static boolean wolvesIgnoreGuards = true;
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
        shields = readBoolean(in, "shields", shields);
        eating = readBoolean(in, "eating", eating);
        fallBackWhenHurt = readBoolean(in, "fallBackWhenHurt", fallBackWhenHurt);
        ringBell = readBoolean(in, "ringBell", ringBell);
        answerPlayerBell = readBoolean(in, "answerPlayerBell", answerPlayerBell);
        repairGolems = readBoolean(in, "repairGolems", repairGolems);
        repairOwnGear = readBoolean(in, "repairOwnGear", repairOwnGear);
        nightWatch = readBoolean(in, "nightWatch", nightWatch);
        callForHelp = readBoolean(in, "callForHelp", callForHelp);
        defendVillagers = readBoolean(in, "defendVillagers", defendVillagers);
        convertVillagers = readBoolean(in, "convertVillagers", convertVillagers);
        spawnInVillages = readBoolean(in, "spawnInVillages", spawnInVillages);
        gearScreen = readBoolean(in, "gearScreen", gearScreen);
        targetHeightLimit = readBoolean(in, "targetHeightLimit", targetHeightLimit);
        protectInnocentPlayers = readBoolean(in, "protectInnocentPlayers", protectInnocentPlayers);
        wolvesIgnoreGuards = readBoolean(in, "wolvesIgnoreGuards", wolvesIgnoreGuards);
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
        out.setProperty("shields", Boolean.toString(shields));
        out.setProperty("eating", Boolean.toString(eating));
        out.setProperty("fallBackWhenHurt", Boolean.toString(fallBackWhenHurt));
        out.setProperty("ringBell", Boolean.toString(ringBell));
        out.setProperty("answerPlayerBell", Boolean.toString(answerPlayerBell));
        out.setProperty("repairGolems", Boolean.toString(repairGolems));
        out.setProperty("repairOwnGear", Boolean.toString(repairOwnGear));
        out.setProperty("nightWatch", Boolean.toString(nightWatch));
        out.setProperty("callForHelp", Boolean.toString(callForHelp));
        out.setProperty("defendVillagers", Boolean.toString(defendVillagers));
        out.setProperty("convertVillagers", Boolean.toString(convertVillagers));
        out.setProperty("spawnInVillages", Boolean.toString(spawnInVillages));
        out.setProperty("gearScreen", Boolean.toString(gearScreen));
        out.setProperty("targetHeightLimit", Boolean.toString(targetHeightLimit));
        out.setProperty("protectInnocentPlayers", Boolean.toString(protectInnocentPlayers));
        out.setProperty("wolvesIgnoreGuards", Boolean.toString(wolvesIgnoreGuards));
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
