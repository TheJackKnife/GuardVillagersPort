package io.github.thejackknife.jacksrealguards.entity;

import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBiomeTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.entity.npc.villager.VillagerType;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.biome.Biome;

import java.util.Map;

/**
 * Guard looks per biome. A variant picks the skin (textures/entity/guard/guard_steve_N.png)
 * and the dye colours of the guard's leather armour.
 */
public final class GuardVariants {
    public static final int PLAINS = 0;
    public static final int DESERT = 1;
    public static final int SAVANNA = 2;
    public static final int SWAMP = 3;
    public static final int JUNGLE = 4;
    public static final int TAIGA = 5;
    public static final int SNOW = 6;
    public static final int COUNT = 7;

    private static final Map<ResourceKey<VillagerType>, Integer> BY_VILLAGER_TYPE = Map.of(
            VillagerType.DESERT, DESERT,
            VillagerType.SAVANNA, SAVANNA,
            VillagerType.SWAMP, SWAMP,
            VillagerType.JUNGLE, JUNGLE,
            VillagerType.TAIGA, TAIGA,
            VillagerType.SNOW, SNOW);

    /** Terralith biomes whose convention tags don't match how they look (checked against Terralith 2.6.5). */
    private static final Map<String, Integer> TERRALITH = Map.ofEntries(
            Map.entry("terralith:alpine_highlands", TAIGA),
            Map.entry("terralith:cloud_forest", TAIGA),
            Map.entry("terralith:lush_valley", TAIGA),
            Map.entry("terralith:shield_clearing", TAIGA),
            Map.entry("terralith:windswept_spires", TAIGA),
            Map.entry("terralith:yellowstone", TAIGA),
            Map.entry("terralith:yosemite_cliffs", TAIGA),
            Map.entry("terralith:yosemite_lowlands", TAIGA),
            Map.entry("terralith:brushland", SAVANNA),
            Map.entry("terralith:hot_shrubland", SAVANNA),
            Map.entry("terralith:shrubland", SAVANNA),
            Map.entry("terralith:volcanic_crater", SAVANNA),
            Map.entry("terralith:volcanic_peaks", SAVANNA),
            Map.entry("terralith:savanna_badlands", SAVANNA),
            Map.entry("terralith:alpha_islands_winter", SNOW),
            Map.entry("terralith:skylands_winter", SNOW),
            Map.entry("terralith:warped_mesa", DESERT),
            Map.entry("terralith:cave/underground_jungle", JUNGLE));

    /** Leather dye colours per variant: chestplate, leggings, boots. */
    private static final int[][] ARMOUR_COLOURS = {
            {0x704E34, 0x46703A, 0x3E2C1E}, // plains: brown coat, green leggings
            {0xC48446, 0xB6422C, 0x78502E}, // desert: sand coat, red leggings
            {0xA8462C, 0xDEAC46, 0x603A24}, // savanna: rust coat, gold leggings
            {0x3E523A, 0x764680, 0x2C2E26}, // swamp: murky green coat, purple leggings
            {0x547834, 0xC4A046, 0x46341E}, // jungle: leaf green coat, straw leggings
            {0x4C3C2E, 0x3A4C7E, 0x30261E}, // taiga: dark brown coat, blue leggings
            {0xD6DEE6, 0x4270A4, 0x6E6054}, // snow: white coat, blue leggings
    };

    private GuardVariants() {
    }

    public static int forBiome(LevelAccessor level, BlockPos pos) {
        Holder<Biome> biome = level.getBiome(pos);
        Integer fromVillagers = BY_VILLAGER_TYPE.get(VillagerType.byBiome(biome));
        if (fromVillagers != null) return fromVillagers;

        // Biome mods usually land on plains above, so look at the shared convention tags they add.
        Integer listed = biome.unwrapKey().map(key -> TERRALITH.get(key.identifier().toString())).orElse(null);
        if (listed != null) return listed;
        if (biome.is(ConventionalBiomeTags.IS_SNOWY) || biome.is(ConventionalBiomeTags.IS_ICY)) return SNOW;
        if (biome.is(ConventionalBiomeTags.IS_DESERT) || biome.is(ConventionalBiomeTags.IS_BADLANDS)) return DESERT;
        if (biome.is(ConventionalBiomeTags.IS_JUNGLE)) return JUNGLE;
        if (biome.is(ConventionalBiomeTags.IS_SAVANNA)) return SAVANNA;
        if (biome.is(ConventionalBiomeTags.IS_SWAMP)) return SWAMP;
        if (biome.is(ConventionalBiomeTags.IS_TAIGA)) return TAIGA;
        return PLAINS;
    }

    public static int clamp(int variant) {
        return variant >= 0 && variant < COUNT ? variant : PLAINS;
    }

    public static ItemStack dyedArmour(Item item, int variant, int piece) {
        ItemStack stack = new ItemStack(item);
        stack.set(DataComponents.DYED_COLOR, new DyedItemColor(ARMOUR_COLOURS[clamp(variant)][piece]));
        return stack;
    }
}
