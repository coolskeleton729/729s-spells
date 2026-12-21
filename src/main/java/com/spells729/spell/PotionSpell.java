package com.spells729.spell;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.LingeringPotionItem;
import net.minecraft.world.item.PotionItem;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * 法术核心：药水的规则实现（原始数据读取、强度公式与施放结算）。
 *
 * <p>用户已确定的公式（设计设定 §3.11）：
 * <ul>
 *   <li>非瞬时效果：最终等级 = 原等级 + 强度等级 - 1；最终持续时间 = 原时间 ×（0.9 + 0.1 × 强度等级），
 *       出现小数时向上取整；</li>
 *   <li>瞬时效果：最终等级 = 原等级 + 强度等级，在施法时立即生效；</li>
 *   <li>原始等级与时间按药水瓶上写明的数值取值（滞留药水按瓶面显示的 1/4 时间作为原值）；</li>
 *   <li>最终等级/时间超过原版上限时封顶。</li>
 * </ul>
 * 原版代码没有逐效果的最大等级表，这里按原版 {@code /effect} 命令的上限封顶：
 * 等级上限 256（amplifier 255）、持续时间上限 1,000,000 秒（20,000,000 tick）。
 * 这是程序员对「原版上限」的实现口径，待用户确认。
 */
public final class PotionSpell {
    /** 原版 /effect 命令允许的最大 amplifier（对应等级 256）。 */
    public static final int MAX_EFFECT_AMPLIFIER = 255;
    /** 原版 /effect 命令允许的最大持续时间：1,000,000 秒。 */
    public static final int MAX_EFFECT_DURATION_TICKS = 1_000_000 * 20;
    /** 滞留药水瓶面显示的时间是基础药水效果的 1/4（与原版 LingeringPotionItem 提示一致）。 */
    public static final float LINGERING_DURATION_FACTOR = 0.25F;

    private PotionSpell() {
    }

    /** 是否为可装入药水核心的药水瓶：原版药水物品且实际带有至少一条药水效果。 */
    public static boolean isValidPotionBottle(ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof PotionItem)) {
            return false;
        }
        return !PotionUtils.getMobEffects(stack).isEmpty();
    }

    /** 读取药水瓶上写明的效果（含自定义效果）；滞留药水按瓶面 1/4 时间记为原值。 */
    public static List<PotionEffectData> effectsFromBottle(ItemStack stack) {
        List<PotionEffectData> effects = new ArrayList<>();
        if (!isValidPotionBottle(stack)) {
            return List.of();
        }
        float durationFactor = stack.getItem() instanceof LingeringPotionItem ? LINGERING_DURATION_FACTOR : 1.0F;
        for (MobEffectInstance instance : PotionUtils.getMobEffects(stack)) {
            ResourceLocation id = ForgeRegistries.MOB_EFFECTS.getKey(instance.getEffect());
            if (id == null) {
                continue;
            }
            int duration = instance.isInfiniteDuration() ? -1
                    : (durationFactor == 1.0F
                            ? instance.getDuration()
                            : Mth.floor((float) instance.getDuration() * durationFactor));
            effects.add(new PotionEffectData(id, Math.max(0, instance.getAmplifier()), duration));
        }
        return List.copyOf(effects);
    }

    /** 按已装配的强度部件计算最终效果列表（供施放与提示框共用）。 */
    public static List<MobEffectInstance> buildFinalEffects(SpellParameters parameters) {
        int strengthLevel = SpellParts.strengthLevelOf(parameters.strengthId());
        List<MobEffectInstance> result = new ArrayList<>();
        for (PotionEffectData data : parameters.potionEffects()) {
            MobEffect effect = ForgeRegistries.MOB_EFFECTS.getValue(data.effectId());
            if (effect == null) {
                continue;
            }
            int amplifier = finalAmplifier(effect, data.amplifier(), strengthLevel);
            int duration = effect.isInstantenous() ? 1 : finalDuration(data.duration(), strengthLevel);
            result.add(new MobEffectInstance(effect, duration, amplifier));
        }
        return result;
    }

    /**
     * 最终 amplifier（0 起始）。非瞬时：原等级 + 强度等级 - 1；瞬时：原等级 + 强度等级；
     * 结果按原版上限封顶（等级 256 / amplifier 255）。
     */
    public static int finalAmplifier(MobEffect effect, int originalAmplifier, int strengthLevel) {
        long originalLevel = Math.max(1L, (long) originalAmplifier + 1L);
        long finalLevel = effect.isInstantenous()
                ? originalLevel + strengthLevel
                : originalLevel + strengthLevel - 1L;
        finalLevel = Math.max(1L, Math.min(finalLevel, (long) MAX_EFFECT_AMPLIFIER + 1L));
        return (int) (finalLevel - 1L);
    }

    /**
     * 非瞬时效果的最终持续时间（tick）：原时间 ×（0.9 + 0.1 × 强度等级），小数向上取整。
     * 用整数运算 (原时间 × (9 + 强度等级) + 9) / 10 避免浮点误差；超过原版上限时封顶。
     */
    public static int finalDuration(int originalDuration, int strengthLevel) {
        if (originalDuration < 0) {
            return originalDuration;
        }
        long numerator = (long) originalDuration * (9L + strengthLevel);
        long roundedUp = (numerator + 9L) / 10L;
        return (int) Math.min(roundedUp, (long) MAX_EFFECT_DURATION_TICKS);
    }

    /** 把最终效果施加到目标实体；瞬时效果在施法时立即结算，其余作为状态效果添加。 */
    public static boolean apply(ServerLevel level, Player caster, LivingEntity target, SpellParameters parameters) {
        int strengthLevel = SpellParts.strengthLevelOf(parameters.strengthId());
        boolean appliedAny = false;
        for (PotionEffectData data : parameters.potionEffects()) {
            MobEffect effect = ForgeRegistries.MOB_EFFECTS.getValue(data.effectId());
            if (effect == null) {
                continue;
            }
            int amplifier = finalAmplifier(effect, data.amplifier(), strengthLevel);
            if (effect.isInstantenous()) {
                effect.applyInstantenousEffect(caster, caster, target, amplifier, 1.0D);
            } else {
                target.addEffect(new MobEffectInstance(effect, finalDuration(data.duration(), strengthLevel), amplifier));
            }
            appliedAny = true;
        }
        if (appliedAny) {
            level.playSound(null, target.getX(), target.getY(), target.getZ(),
                    SoundEvents.GENERIC_SPLASH, SoundSource.PLAYERS, 1.0F, 1.0F);
        }
        return appliedAny;
    }

    /** 在法术/法杖提示框中列出最终药水效果（名称、等级与时间由原版提示工具格式化）。 */
    public static void appendEffectTooltip(SpellParameters parameters, List<Component> tooltip) {
        List<MobEffectInstance> finalEffects = buildFinalEffects(parameters);
        if (finalEffects.isEmpty()) {
            tooltip.add(Component.translatable("tooltip.spells729.spell.no_potion_effects")
                    .withStyle(ChatFormatting.DARK_GRAY));
            return;
        }
        PotionUtils.addPotionTooltip(finalEffects, tooltip, 1.0F);
    }
}
