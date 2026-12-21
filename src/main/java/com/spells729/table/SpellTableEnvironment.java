package com.spells729.table;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 法术台环境扫描：以法术台为中心扫描 5×5×3 范围内的方块，按 2026-12-20 用户给出的暂定贡献表
 * 累加各「法术属性」数值、法术台-品质影响与法术台-倾向。
 *
 * <p>规则（暂定值，正式数值待用户 / 策划确认）：
 * <ul>
 *   <li>法术属性共 8 种：物理、水、火、冰、地、自然、电、风；</li>
 *   <li>各法术属性的概率 = 该属性数值 / 全部属性数值之和（如 火3 水2 → 火60%、水40%）；</li>
 *   <li>品质影响：书架 +1、紫水晶块 +2；</li>
 *   <li>倾向：默认 2，工作台 +1、绿宝石块 +2、金块 -2、锻造台 -1；正倾向法术核心、负倾向法术部件；</li>
 *   <li>风：法术台 Y≥150 时 +10，之后每高 30 格再 +10，Y≥210 时封顶 +30（不依赖方块）。</li>
 * </ul>
 * 扫描范围沿用前一版原型的 5×5×3（dx,dz ∈ [-2,2]，dy ∈ [-1,1]，跳过法术台自身）。
 */
public final class SpellTableEnvironment {
    public static final int RADIUS_XZ = 2;
    public static final int RADIUS_Y = 1;
    /** 法术台-倾向默认值。 */
    public static final int DEFAULT_TENDENCY = 2;
    /** 风属性的起始高度与封顶高度。 */
    public static final int WIND_MIN_Y = 150;
    public static final int WIND_STEP = 30;
    public static final int WIND_MAX_BONUS = 30;

    /** 法术属性（8 种，用于法术台分类）。 */
    public enum Property {
        PHYSICAL,
        WATER,
        FIRE,
        ICE,
        EARTH,
        NATURE,
        LIGHTNING,
        WIND;

        public String translationKey() {
            return "gui.spells729.property." + name().toLowerCase(Locale.ROOT);
        }

        public Component displayName() {
            return Component.translatable(translationKey());
        }
    }

    /** 单种方块的贡献配置。 */
    private record Profile(Map<Property, Integer> properties, int quality, int tendency) {
        static Profile property(Property property, int value) {
            return new Profile(Map.of(property, value), 0, 0);
        }

        static Profile quality(int value) {
            return new Profile(Map.of(), value, 0);
        }

        static Profile tendency(int value) {
            return new Profile(Map.of(), 0, value);
        }
    }

    /**
     * 一种实际参与贡献的来源（按方块种类合并计数）。block 为 null 表示不依赖方块的高度贡献（风）。
     */
    public record Influence(Block block, int count, Map<Property, Integer> properties, int quality, int tendency) {
        public int property(Property property) {
            return properties.getOrDefault(property, 0);
        }
    }

    /** 一次扫描的累加结果。 */
    public record Result(
            Map<Property, Integer> properties,
            int quality,
            int tendency,
            List<Influence> influences) {

        public int property(Property property) {
            return properties.getOrDefault(property, 0);
        }

        public int propertyTotal() {
            int total = 0;
            for (int value : properties.values()) {
                total += value;
            }
            return total;
        }

        /** 该法术属性的概率（0..1）；全部属性数值为 0 时返回 0（全 0 时如何分配待定）。 */
        public double probability(Property property) {
            int total = propertyTotal();
            return total <= 0 ? 0.0D : (double) property(property) / (double) total;
        }

        /** 品质影响换算出的基础品质（1 + 品质影响，限制 1..10；换算方式为暂定原型）。 */
        public int baseQuality() {
            return Mth.clamp(1 + quality, 1, 10);
        }

        /** 倾向是否指向法术核心（正数倾向核心；0 在原型中暂按部件处理，策划待定）。 */
        public boolean leansToCore() {
            return tendency > 0;
        }
    }

    private static final Map<Block, Profile> BLOCK_PROFILES = new HashMap<>();
    private static final Profile LEAVES_PROFILE = Profile.property(Property.NATURE, 1);
    private static final Profile SAND_PROFILE = Profile.property(Property.PHYSICAL, 1);

    static {
        // 火
        PROFILE(Blocks.MAGMA_BLOCK, Profile.property(Property.FIRE, 1));
        PROFILE(Blocks.NETHERRACK, Profile.property(Property.FIRE, 1));
        PROFILE(Blocks.LAVA_CAULDRON, Profile.property(Property.FIRE, 2));
        // 水
        PROFILE(Blocks.WATER_CAULDRON, Profile.property(Property.WATER, 1));
        PROFILE(Blocks.LAPIS_BLOCK, Profile.property(Property.WATER, 2));
        // 冰
        PROFILE(Blocks.PACKED_ICE, Profile.property(Property.ICE, 1));
        PROFILE(Blocks.BLUE_ICE, Profile.property(Property.ICE, 2));
        // 电
        PROFILE(Blocks.COPPER_BLOCK, Profile.property(Property.LIGHTNING, 1));
        PROFILE(Blocks.REDSTONE_BLOCK, Profile.property(Property.LIGHTNING, 2));
        // 自然（树叶经 BlockTags.LEAVES 在扫描时匹配）
        PROFILE(Blocks.BONE_BLOCK, Profile.property(Property.NATURE, 2));
        // 物理（沙子经 BlockTags.SAND 在扫描时匹配）
        PROFILE(Blocks.IRON_BLOCK, Profile.property(Property.PHYSICAL, 2));
        // 地
        PROFILE(Blocks.DEEPSLATE, Profile.property(Property.EARTH, 1));
        PROFILE(Blocks.OBSIDIAN, Profile.property(Property.EARTH, 2));
        // 品质影响
        PROFILE(Blocks.BOOKSHELF, Profile.quality(1));
        PROFILE(Blocks.AMETHYST_BLOCK, Profile.quality(2));
        // 倾向
        PROFILE(Blocks.CRAFTING_TABLE, Profile.tendency(1));
        PROFILE(Blocks.EMERALD_BLOCK, Profile.tendency(2));
        PROFILE(Blocks.GOLD_BLOCK, Profile.tendency(-2));
        PROFILE(Blocks.SMITHING_TABLE, Profile.tendency(-1));
    }

    private SpellTableEnvironment() {
    }

    private static void PROFILE(Block block, Profile profile) {
        BLOCK_PROFILES.put(block, profile);
    }

    private static Profile profileFor(BlockState state) {
        Profile profile = BLOCK_PROFILES.get(state.getBlock());
        if (profile != null) {
            return profile;
        }
        if (state.is(BlockTags.LEAVES)) {
            return LEAVES_PROFILE;
        }
        if (state.is(BlockTags.SAND)) {
            return SAND_PROFILE;
        }
        return null;
    }

    /**
     * 高度带来的风属性贡献：Y &lt; 150 为 0；Y ≥ 150 为 +10，每高 30 格再 +10，Y ≥ 210 时封顶 +30。
     */
    public static int windBonus(int blockY) {
        if (blockY < WIND_MIN_Y) {
            return 0;
        }
        int steps = (blockY - WIND_MIN_Y) / WIND_STEP;
        return Math.min(10 + steps * 10, WIND_MAX_BONUS);
    }

    public static Result scan(Level level, BlockPos center) {
        EnumMap<Property, Integer> totals = new EnumMap<>(Property.class);
        for (Property property : Property.values()) {
            totals.put(property, 0);
        }
        int quality = 0;
        int tendency = DEFAULT_TENDENCY;
        Map<Block, Integer> counts = new LinkedHashMap<>();

        for (int dy = -RADIUS_Y; dy <= RADIUS_Y; dy++) {
            for (int dx = -RADIUS_XZ; dx <= RADIUS_XZ; dx++) {
                for (int dz = -RADIUS_XZ; dz <= RADIUS_XZ; dz++) {
                    if (dx == 0 && dy == 0 && dz == 0) {
                        continue;
                    }
                    BlockState state = level.getBlockState(center.offset(dx, dy, dz));
                    Profile profile = profileFor(state);
                    if (profile == null) {
                        continue;
                    }
                    counts.merge(state.getBlock(), 1, Integer::sum);
                    for (Map.Entry<Property, Integer> entry : profile.properties().entrySet()) {
                        totals.merge(entry.getKey(), entry.getValue(), Integer::sum);
                    }
                    quality += profile.quality();
                    tendency += profile.tendency();
                }
            }
        }

        int windBonus = windBonus(center.getY());
        if (windBonus > 0) {
            totals.merge(Property.WIND, windBonus, Integer::sum);
        }

        List<Influence> influences = new ArrayList<>();
        for (Map.Entry<Block, Integer> entry : counts.entrySet()) {
            Block block = entry.getKey();
            int count = entry.getValue();
            Profile profile = profileFor(block.defaultBlockState());
            if (profile == null) {
                continue;
            }
            Map<Property, Integer> scaled = new EnumMap<>(Property.class);
            for (Map.Entry<Property, Integer> propertyEntry : profile.properties().entrySet()) {
                scaled.put(propertyEntry.getKey(), propertyEntry.getValue() * count);
            }
            influences.add(new Influence(block, count, Map.copyOf(scaled),
                    profile.quality() * count, profile.tendency() * count));
        }
        if (windBonus > 0) {
            influences.add(new Influence(null, 1, Map.of(Property.WIND, windBonus), 0, 0));
        }

        return new Result(Map.copyOf(totals), quality, tendency, List.copyOf(influences));
    }
}
