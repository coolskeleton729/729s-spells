package com.spells729.spell;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;

/**
 * 药水核心储存在完整法术 NBT 中的一条原始药水效果。
 *
 * <p>{@code amplifier} 为原版 0 起始的增益等级（I 级 = 0、II 级 = 1……）；
 * {@code duration} 为药水瓶上写明的原始持续时间（tick），滞留药水已按瓶面显示的 1/4 时间记录。
 * 强度部件的增强在施放时按公式现算，不写死到 NBT。
 */
public record PotionEffectData(ResourceLocation effectId, int amplifier, int duration) {
    public static final String TAG_ID = "Id";
    public static final String TAG_AMPLIFIER = "Amplifier";
    public static final String TAG_DURATION = "Duration";

    public CompoundTag toTag() {
        CompoundTag tag = new CompoundTag();
        tag.putString(TAG_ID, effectId.toString());
        tag.putInt(TAG_AMPLIFIER, amplifier);
        tag.putInt(TAG_DURATION, duration);
        return tag;
    }

    /** @return 解析出的效果数据；缺少/损坏效果 ID 时返回 null。 */
    public static PotionEffectData fromTag(CompoundTag tag) {
        ResourceLocation id = ResourceLocation.tryParse(tag.getString(TAG_ID));
        if (id == null) {
            return null;
        }
        return new PotionEffectData(id, Math.max(0, tag.getInt(TAG_AMPLIFIER)), tag.getInt(TAG_DURATION));
    }
}
