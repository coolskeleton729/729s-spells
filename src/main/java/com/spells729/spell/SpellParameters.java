package com.spells729.spell;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;

/**
 * 完整法术携带的固定参数。每个槽保存一个已注册法术部件的资源位置 ID：
 * 位置/方向/数量/排布方式是所有法术共有的基础槽，初速目前由箭矢使用（火球读取时忽略），
 * 强度由爆炸与药水使用，实体由药水使用；药水核心另保存原始药水效果列表。
 * 参数在装配时从放入装配台的法术部件/药水瓶复制到完整法术 NBT，之后不再依赖那些物品。
 */
public record SpellParameters(
        ResourceLocation positionId,
        ResourceLocation directionId,
        ResourceLocation countId,
        ResourceLocation arrangementId,
        ResourceLocation speedId,
        ResourceLocation strengthId,
        ResourceLocation entityId,
        List<PotionEffectData> potionEffects) {

    public static final String TAG_POSITION = "Position";
    public static final String TAG_DIRECTION = "Direction";
    public static final String TAG_COUNT = "Count";
    public static final String TAG_ARRANGEMENT = "Arrangement";
    public static final String TAG_SPEED = "Speed";
    public static final String TAG_STRENGTH = "Strength";
    public static final String TAG_ENTITY = "Entity";
    public static final String TAG_POTION_EFFECTS = "PotionEffects";

    public SpellParameters {
        potionEffects = potionEffects == null ? List.of() : List.copyOf(potionEffects);
    }

    /** 旧版火球（没有参数 NBT）与缺省测试部件的默认值：施法者、视线方向、1 个、并列、一级速度、施法者实体、无药水效果。 */
    public static SpellParameters defaults() {
        return new SpellParameters(
                SpellParts.POSITION_CASTER,
                SpellParts.DIRECTION_LOOK,
                SpellParts.COUNT_ONE,
                SpellParts.ARRANGEMENT_PARALLEL,
                SpellParts.SPEED_ONE,
                SpellParts.STRENGTH_ONE,
                SpellParts.ENTITY_CASTER,
                List.of());
    }

    public CompoundTag toNbt() {
        CompoundTag tag = new CompoundTag();
        tag.putString(TAG_POSITION, positionId.toString());
        tag.putString(TAG_DIRECTION, directionId.toString());
        tag.putString(TAG_COUNT, countId.toString());
        tag.putString(TAG_ARRANGEMENT, arrangementId.toString());
        tag.putString(TAG_SPEED, speedId.toString());
        tag.putString(TAG_STRENGTH, strengthId.toString());
        tag.putString(TAG_ENTITY, entityId.toString());
        if (!potionEffects.isEmpty()) {
            ListTag effects = new ListTag();
            for (PotionEffectData effect : potionEffects) {
                effects.add(effect.toTag());
            }
            tag.put(TAG_POTION_EFFECTS, effects);
        }
        return tag;
    }

    /** 读取参数；缺失/未知/类别错误的槽位安全回退到该槽的默认部件，缺失药水效果则为空列表。 */
    public static SpellParameters fromNbt(CompoundTag tag) {
        List<PotionEffectData> effects = new ArrayList<>();
        if (tag.contains(TAG_POTION_EFFECTS, Tag.TAG_LIST)) {
            ListTag list = tag.getList(TAG_POTION_EFFECTS, Tag.TAG_COMPOUND);
            for (int i = 0; i < list.size(); i++) {
                PotionEffectData effect = PotionEffectData.fromTag(list.getCompound(i));
                if (effect != null) {
                    effects.add(effect);
                }
            }
        }
        return new SpellParameters(
                SpellParts.validateOrDefault(SpellParts.Category.POSITION, tag.getString(TAG_POSITION)),
                SpellParts.validateOrDefault(SpellParts.Category.DIRECTION, tag.getString(TAG_DIRECTION)),
                SpellParts.validateOrDefault(SpellParts.Category.COUNT, tag.getString(TAG_COUNT)),
                SpellParts.validateOrDefault(SpellParts.Category.ARRANGEMENT, tag.getString(TAG_ARRANGEMENT)),
                SpellParts.validateOrDefault(SpellParts.Category.SPEED, tag.getString(TAG_SPEED)),
                SpellParts.validateOrDefault(SpellParts.Category.STRENGTH, tag.getString(TAG_STRENGTH)),
                SpellParts.validateOrDefault(SpellParts.Category.ENTITY, tag.getString(TAG_ENTITY)),
                effects);
    }
}
