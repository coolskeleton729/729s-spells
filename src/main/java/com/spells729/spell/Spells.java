package com.spells729.spell;

import com.spells729.Spells729Mod;
import com.spells729.item.StaffItem;
import com.spells729.registry.ModItems;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * 完整法术的数据定义与读写（参考工程师对铁魔法卷轴 NBT 方案的分析）。
 *
 * <p>只注册一个 {@code spells729:spell} 物品，具体法术与固定参数由物品堆叠 NBT 决定：
 * <ul>
 *   <li>{@code SpellId}：法术资源位置字符串，如 {@code spells729:fireball}；</li>
 *   <li>{@code Schema}：数据格式版本号（当前为 2）；</li>
 *   <li>{@code Parts}：五个参数槽所选部件的资源位置 ID（Position/Direction/Count/Arrangement/Speed；
 *       火球忽略 Speed，箭使用它）。</li>
 * </ul>
 * 旧版 {@code Schema=1} 的火球没有 Parts，读取时按“施法者 / 视线方向 / 1 个 / 并列”默认值兼容。
 * 名称/提示文本不写进 NBT，而是按法术 ID 与部件 ID 现场查表翻译；未知法术 ID 或未知 Schema
 * 一律安全回退为无效（不会当成某个已知法术施放），参数槽缺失/未知则回退该槽默认部件。
 *
 * <p>法杖上保存的是装配时完整法术 NBT 的副本（{@code InstalledSpell} 复合标签），因此以后
 * 法术参数扩展会自动随装配复制到法杖并在施放时解析；旧版仅存字符串的已装配法杖仍按默认参数兼容。
 */
public final class Spells {
    public static final int SCHEMA_VERSION = 2;
    public static final int LEGACY_SCHEMA_VERSION = 1;
    public static final String TAG_SPELL_ID = "SpellId";
    public static final String TAG_SCHEMA = "Schema";
    public static final String TAG_PARTS = "Parts";
    /** 装配到法杖后的完整法术数据（复合标签：SpellId/Schema/Parts）；旧版是字符串。 */
    public static final String TAG_INSTALLED_SPELL = "InstalledSpell";
    /** 仅旧版（schema 1）法杖使用，新版写入复合标签后不再使用。 */
    public static final String TAG_INSTALLED_SCHEMA = "InstalledSpellSchema";

    /** 当前已实现的法术路径（资源位置 {@code spells729:<path>}）。 */
    public static final String FIREBALL = "fireball";
    public static final String ARROW = "arrow";
    public static final String EXPLOSION = "explosion";
    public static final String POTION = "potion";
    public static final String BLIZZARD = "blizzard";
    public static final String BARRIER = "barrier";
    public static final String HEAL = "heal";
    public static final String LIGHTNING = "lightning";
    public static final String FLIGHT = "flight";
    public static final String LEVITATION = "levitation";
    public static final List<String> KNOWN_SPELLS = List.of(
            FIREBALL, ARROW, EXPLOSION, POTION, BLIZZARD, BARRIER, HEAL, LIGHTNING, FLIGHT, LEVITATION);

    /** 完整法术物品的 {@code CustomModelData} 值（写进 NBT 同名键，供模型 overrides 切换贴图）：火球=1、箭=2、爆炸=3、药水=4、暴风雪=5、障碍=6、治疗=7、闪电=8、飞行=9、漂浮=10。 */
    public static final String TAG_CUSTOM_MODEL_DATA = "CustomModelData";
    public static final int CUSTOM_MODEL_DATA_FIREBALL = 1;
    public static final int CUSTOM_MODEL_DATA_ARROW = 2;
    public static final int CUSTOM_MODEL_DATA_EXPLOSION = 3;
    public static final int CUSTOM_MODEL_DATA_POTION = 4;
    public static final int CUSTOM_MODEL_DATA_BLIZZARD = 5;
    public static final int CUSTOM_MODEL_DATA_BARRIER = 6;
    public static final int CUSTOM_MODEL_DATA_HEAL = 7;
    public static final int CUSTOM_MODEL_DATA_LIGHTNING = 8;
    public static final int CUSTOM_MODEL_DATA_FLIGHT = 9;
    public static final int CUSTOM_MODEL_DATA_LEVITATION = 10;

    private Spells() {
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(Spells729Mod.MOD_ID, path);
    }

    /** 判断字符串是否为已知的、属于本模组的法术资源位置。 */
    public static String parseKnownPath(String raw) {
        ResourceLocation location = ResourceLocation.tryParse(raw);
        if (location == null || !Spells729Mod.MOD_ID.equals(location.getNamespace())
                || !KNOWN_SPELLS.contains(location.getPath())) {
            return null;
        }
        return location.getPath();
    }

    public static ItemStack createSpell(String path) {
        return createSpell(path, SpellParameters.defaults());
    }

    /** 创建一张指定法术的完整法术物品堆（写入 SpellId + Schema=2 + Parts）。 */
    public static ItemStack createSpell(String path, SpellParameters parameters) {
        if (!KNOWN_SPELLS.contains(path)) {
            throw new IllegalArgumentException("Unknown spell: " + path);
        }
        ItemStack stack = new ItemStack(ModItems.SPELL.get());
        CompoundTag tag = stack.getOrCreateTag();
        tag.putString(TAG_SPELL_ID, id(path).toString());
        tag.putInt(TAG_SCHEMA, SCHEMA_VERSION);
        tag.put(TAG_PARTS, parameters.toNbt());
        tag.putInt(TAG_CUSTOM_MODEL_DATA, customModelData(path));
        return stack;
    }

    public static ItemStack createFireball() {
        return createSpell(FIREBALL, SpellParameters.defaults());
    }

    public static ItemStack createFireball(SpellParameters parameters) {
        return createSpell(FIREBALL, parameters);
    }

    public static ItemStack createArrow() {
        return createSpell(ARROW, SpellParameters.defaults());
    }

    public static ItemStack createArrow(SpellParameters parameters) {
        return createSpell(ARROW, parameters);
    }

    public static ItemStack createExplosion() {
        return createSpell(EXPLOSION, SpellParameters.defaults());
    }

    public static ItemStack createExplosion(SpellParameters parameters) {
        return createSpell(EXPLOSION, parameters);
    }

    public static ItemStack createPotion() {
        return createSpell(POTION, SpellParameters.defaults());
    }

    public static ItemStack createPotion(SpellParameters parameters) {
        return createSpell(POTION, parameters);
    }

    public static ItemStack createBlizzard(SpellParameters parameters) {
        return createSpell(BLIZZARD, parameters);
    }

    public static ItemStack createBarrier(SpellParameters parameters) {
        return createSpell(BARRIER, parameters);
    }

    public static ItemStack createHeal(SpellParameters parameters) {
        return createSpell(HEAL, parameters);
    }

    public static ItemStack createLightning(SpellParameters parameters) {
        return createSpell(LIGHTNING, parameters);
    }

    public static ItemStack createFlight(SpellParameters parameters) {
        return createSpell(FLIGHT, parameters);
    }

    public static ItemStack createLevitation(SpellParameters parameters) {
        return createSpell(LEVITATION, parameters);
    }

    private static SpellData parseSpellData(CompoundTag tag) {
        if (tag == null) {
            return null;
        }
        String spellPath = parseKnownPath(tag.getString(TAG_SPELL_ID));
        if (spellPath == null) {
            return null;
        }
        int schema = tag.getInt(TAG_SCHEMA);
        SpellParameters parameters;
        if (schema == LEGACY_SCHEMA_VERSION) {
            parameters = SpellParameters.defaults();
        } else if (schema == SCHEMA_VERSION) {
            parameters = SpellParameters.fromNbt(tag.getCompound(TAG_PARTS));
        } else {
            return null;
        }
        return new SpellData(spellPath, parameters);
    }

    /** @return 完整法术物品解析出的数据；不是法术物品/缺少或损坏 NBT/版本不支持返回 null。 */
    public static SpellData getSpellData(ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof com.spells729.item.SpellItem)) {
            return null;
        }
        return parseSpellData(stack.getTag());
    }

    public static String getSpellPath(ItemStack stack) {
        SpellData data = getSpellData(stack);
        return data == null ? null : data.spellPath();
    }

    public static Component displayName(String path) {
        return Component.translatable("spell.spells729." + path);
    }

    /** @return 法术对应的 {@code CustomModelData} 值（未知路径回退火球）。 */
    public static int customModelData(String path) {
        return switch (path) {
            case ARROW -> CUSTOM_MODEL_DATA_ARROW;
            case EXPLOSION -> CUSTOM_MODEL_DATA_EXPLOSION;
            case POTION -> CUSTOM_MODEL_DATA_POTION;
            case BLIZZARD -> CUSTOM_MODEL_DATA_BLIZZARD;
            case BARRIER -> CUSTOM_MODEL_DATA_BARRIER;
            case HEAL -> CUSTOM_MODEL_DATA_HEAL;
            case LIGHTNING -> CUSTOM_MODEL_DATA_LIGHTNING;
            case FLIGHT -> CUSTOM_MODEL_DATA_FLIGHT;
            case LEVITATION -> CUSTOM_MODEL_DATA_LEVITATION;
            default -> CUSTOM_MODEL_DATA_FIREBALL;
        };
    }

    /**
     * @return 该完整法术物品当前携带的 {@code CustomModelData}（读时按 {@code SpellId} 校正写回 NBT）；
     *         非法术物品或无法解析时返回火球的默认值 1。
     */
    public static int customModelData(ItemStack stack) {
        SpellData data = getSpellData(stack);
        int value = data == null ? CUSTOM_MODEL_DATA_FIREBALL : customModelData(data.spellPath());
        CompoundTag tag = stack.getTag();
        if (tag != null && tag.getInt(TAG_CUSTOM_MODEL_DATA) != value) {
            tag.putInt(TAG_CUSTOM_MODEL_DATA, value);
        }
        return value;
    }

    // ------------------------------------------------------------------
    // 法杖上的已装配法术
    // ------------------------------------------------------------------

    /**
     * 读取法杖上已装配的完整法术数据：
     * <ul>
     *   <li>新版：{@code InstalledSpell} 为复合标签，内容同完整法术 NBT（含 Parts）；</li>
     *   <li>旧版兼容：{@code InstalledSpell} 为法术 ID 字符串且 InstalledSpellSchema=1，按默认参数。</li>
     * </ul>
     *
     * @return 已装配的已知法术数据；未装配/数据损坏返回 null。
     */
    public static SpellData getInstalledSpellData(ItemStack staff) {
        if (staff.isEmpty() || !(staff.getItem() instanceof StaffItem)) {
            return null;
        }
        CompoundTag tag = staff.getTag();
        if (tag == null || !tag.contains(TAG_INSTALLED_SPELL)) {
            return null;
        }
        if (tag.contains(TAG_INSTALLED_SPELL, Tag.TAG_COMPOUND)) {
            return parseSpellData(tag.getCompound(TAG_INSTALLED_SPELL));
        }
        if (tag.contains(TAG_INSTALLED_SPELL, Tag.TAG_STRING)
                && tag.getInt(TAG_INSTALLED_SCHEMA) == LEGACY_SCHEMA_VERSION) {
            String path = parseKnownPath(tag.getString(TAG_INSTALLED_SPELL));
            return path == null ? null : new SpellData(path, SpellParameters.defaults());
        }
        return null;
    }

    /** @return 法杖上已装配的已知法术路径；未装配/数据损坏返回 null。 */
    public static String getInstalledSpell(ItemStack staff) {
        SpellData data = getInstalledSpellData(staff);
        return data == null ? null : data.spellPath();
    }

    public static boolean hasInstalledSpell(ItemStack staff) {
        return getInstalledSpellData(staff) != null;
    }

    /**
     * 把一张完整法术的完整 NBT（法术 ID、Schema、四参数）复制装配到法杖上。
     * 调用者负责保证法杖原本未装配法术并消耗输入的完整法术物品。
     *
     * @return 是否装配成功
     */
    public static boolean installOnStaff(ItemStack staff, ItemStack spell) {
        SpellData data = getSpellData(spell);
        if (data == null) {
            return false;
        }
        CompoundTag tag = staff.getOrCreateTag();
        tag.put(TAG_INSTALLED_SPELL, spell.getTag().copy());
        tag.remove(TAG_INSTALLED_SCHEMA);
        return true;
    }
}
