package com.spells729.table;

import com.spells729.spell.SpellParts;
import com.spells729.spell.Spells;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/**
 * 真实法术台候补生成（起步原型）：按环境扫描结果构造候选池，再随机抽出三行候补。
 *
 * <p>当前规则（具体换算与数值仍待用户 / 策划确认）：
 * <ul>
 *   <li>候选池包含 10 个法术核心与七类共 22 个已注册部件变体；</li>
 *   <li>法术台-倾向 &gt; 0 时优先出法术核心：按各「法术属性」数值比例分配概率
 *       （如 火 3 水 2 → 火 60%、水 40%）；某个属性下有多条法术时平分该属性的份额
 *       （现行 火 → 火球 + 爆炸，物理 → 箭，水 → 药水，冰 → 暴风雪，地 → 障碍，
 *       自然 → 治疗，电 → 闪电，风 → 飞行 + 漂浮）；若没有任何可产出的核心，
 *       则退回全部 10 个现有核心等权（仍属于出法术核心）；</li>
 *   <li>法术台-倾向 ≤ 0 时只出法术部件（22 个变体等权）；倾向为 0 暂按部件处理（策划待定）；</li>
 *   <li>三行从池中按权重不放回抽取，池被抽空后重新放回继续抽，因此池不足三项时会重复出现；</li>
 *   <li>三行品质按「环境基础品质 -1 / 0 / +1」递增并限制在 1..10；</li>
 *   <li>三行分别消耗玩家 1 / 2 / 3 级经验（创造模式不扣）。</li>
 * </ul>
 */
public final class SpellTableOffers {
    public static final int ROW_COUNT = 3;
    /** 第一 / 二 / 三行候补消耗的玩家经验等级。 */
    public static final int[] ROW_COSTS = {1, 2, 3};
    private static final int[] ROW_QUALITY_OFFSETS = {-1, 0, 1};

    private record Candidate(SpellTableOffer.Kind kind, String id, double weight) {
    }

    private SpellTableOffers() {
    }

    public static List<SpellTableOffer> create(ServerLevel level, BlockPos pos) {
        SpellTableEnvironment.Result environment = SpellTableEnvironment.scan(level, pos);
        List<Candidate> pool = buildPool(environment);
        RandomSource random = level.getRandom();
        int baseQuality = environment.baseQuality();
        List<Candidate> remaining = new ArrayList<>(pool);
        List<SpellTableOffer> offers = new ArrayList<>(ROW_COUNT);
        for (int row = 0; row < ROW_COUNT; row++) {
            if (remaining.isEmpty()) {
                remaining.addAll(pool);
            }
            Candidate picked = pickWeighted(remaining, random);
            if (picked == null) {
                break;
            }
            int quality = Mth.clamp(baseQuality + ROW_QUALITY_OFFSETS[row], 1, 10);
            offers.add(new SpellTableOffer(picked.kind(), picked.id(), quality, ROW_COSTS[row]));
            remaining.remove(picked);
        }
        return List.copyOf(offers);
    }

    /**
     * 按法术台-倾向决定出核心还是部件，返回带权重的候选列表。
     * 倾向 &gt; 0 一定出法术核心：若环境没有可产出核心的法术属性（属性全 0），
     * 退回全部 10 个现有法术核心等权；倾向 ≤ 0 只出法术部件。
     */
    private static List<Candidate> buildPool(SpellTableEnvironment.Result environment) {
        if (environment.leansToCore()) {
            List<Candidate> corePool = buildCorePool(environment);
            if (!corePool.isEmpty()) {
                return corePool;
            }
            return buildFallbackCorePool();
        }
        return buildPartPool();
    }

    /** 倾向为正但环境属性无法对应到任何现有核心时，全部现有法术核心等权。 */
    private static List<Candidate> buildFallbackCorePool() {
        List<Candidate> pool = new ArrayList<>();
        for (String core : List.of(Spells.FIREBALL, Spells.ARROW, Spells.EXPLOSION, Spells.POTION,
                Spells.BLIZZARD, Spells.BARRIER, Spells.HEAL, Spells.LIGHTNING,
                Spells.FLIGHT, Spells.LEVITATION)) {
            pool.add(new Candidate(SpellTableOffer.Kind.CORE, core, 1.0D));
        }
        return pool;
    }

    /**
     * 核心池：概率按各法术属性数值占比分配；同一属性下的多条核心平分该属性份额。
     * 现行映射：火 → {火球, 爆炸}、物理 → {箭}、水 → {药水}、冰 → {暴风雪}、地 → {障碍}、
     * 自然 → {治疗}、电 → {闪电}、风 → {飞行, 漂浮}。
     */
    private static List<Candidate> buildCorePool(SpellTableEnvironment.Result environment) {
        List<Candidate> pool = new ArrayList<>();
        addCoreForProperty(pool, environment, SpellTableEnvironment.Property.FIRE,
                List.of(Spells.FIREBALL, Spells.EXPLOSION));
        addCoreForProperty(pool, environment, SpellTableEnvironment.Property.PHYSICAL,
                List.of(Spells.ARROW));
        addCoreForProperty(pool, environment, SpellTableEnvironment.Property.WATER,
                List.of(Spells.POTION));
        addCoreForProperty(pool, environment, SpellTableEnvironment.Property.ICE,
                List.of(Spells.BLIZZARD));
        addCoreForProperty(pool, environment, SpellTableEnvironment.Property.EARTH,
                List.of(Spells.BARRIER));
        addCoreForProperty(pool, environment, SpellTableEnvironment.Property.NATURE,
                List.of(Spells.HEAL));
        addCoreForProperty(pool, environment, SpellTableEnvironment.Property.LIGHTNING,
                List.of(Spells.LIGHTNING));
        addCoreForProperty(pool, environment, SpellTableEnvironment.Property.WIND,
                List.of(Spells.FLIGHT, Spells.LEVITATION));
        return pool;
    }

    private static void addCoreForProperty(
            List<Candidate> pool,
            SpellTableEnvironment.Result environment,
            SpellTableEnvironment.Property property,
            List<String> cores) {
        int score = environment.property(property);
        if (score <= 0 || cores.isEmpty()) {
            return;
        }
        double each = (double) score / (double) cores.size();
        for (String core : cores) {
            pool.add(new Candidate(SpellTableOffer.Kind.CORE, core, each));
        }
    }

    private static List<Candidate> buildPartPool() {
        List<Candidate> pool = new ArrayList<>();
        for (SpellParts.PartDefinition definition : SpellParts.allDefinitions()) {
            pool.add(new Candidate(SpellTableOffer.Kind.PART, definition.id().toString(), 1.0D));
        }
        return pool;
    }

    private static Candidate pickWeighted(List<Candidate> candidates, RandomSource random) {
        double total = 0.0D;
        for (Candidate candidate : candidates) {
            total += candidate.weight();
        }
        if (total <= 0.0D) {
            return null;
        }
        double roll = random.nextDouble() * total;
        for (Candidate candidate : candidates) {
            roll -= candidate.weight();
            if (roll < 0.0D) {
                return candidate;
            }
        }
        return candidates.get(candidates.size() - 1);
    }
}
