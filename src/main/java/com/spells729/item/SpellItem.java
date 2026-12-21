package com.spells729.item;

import com.spells729.spell.PotionSpell;
import com.spells729.spell.SpellData;
import com.spells729.spell.SpellParameters;
import com.spells729.spell.SpellParts;
import com.spells729.spell.Spells;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

 /**
 * 完整法术物品：同一个物品用 NBT {@code SpellId} + {@code Parts} 区分不同法术与固定参数；
 * 名称与提示文本按当前语言从法术/部件 ID 动态解析，不把显示文本写死在 NBT 里。
 *
 * <p>图标按法术类型区分：火球用 {@code spell_fireball.png}、箭用 {@code spell_arrow.png}
 * （均为 32×32，美工提供并经两轮审稿通过），通过 {@code CustomModelData}（1=火球、2=箭）
 * 在 {@code models/item/spell.json} 的 overrides 里切换；NBT 键由 {@code Spells#createSpell}
 * 写入，原版物品渲染器在模型 override 匹配 {@code custom_model_data} 时直接读该 NBT 键。
  *
  * <p>图标按法术类型区分：火球用 {@code spell_fireball.png}、箭用 {@code spell_arrow.png}
  * （均为 32×32，美工提供并经两轮审稿通过）。原版物品渲染器在模型 override 匹配
  * {@code custom_model_data} 时直接读物品堆叠 NBT 的 {@code CustomModelData} 键（由
  * {@code Spells#createSpell} 按法术 ID 写入 1=火球、2=箭），故无需重写 {@code Item} 方法。
  */
public class SpellItem extends Item {
    public SpellItem(Properties properties) {
        super(properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        SpellData data = Spells.getSpellData(stack);
        return data != null ? Spells.displayName(data.spellPath()) : super.getName(stack);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return Spells.getSpellData(stack) != null;
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        SpellData data = Spells.getSpellData(stack);
        if (data != null) {
            tooltip.add(Component.translatable("tooltip.spells729.spell.type").withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.translatable("tooltip.spells729.spell." + data.spellPath())
                    .withStyle(ChatFormatting.GRAY));
            SpellParameters parameters = data.parameters();
            String path = data.spellPath();
            boolean entityStrength = Spells.HEAL.equals(path) || Spells.LEVITATION.equals(path);
            if (Spells.POTION.equals(path)) {
                tooltip.add(Component.translatable("tooltip.spells729.spell.entity",
                        SpellParts.valueName(parameters.entityId())).withStyle(ChatFormatting.GRAY));
                tooltip.add(Component.translatable("tooltip.spells729.spell.strength",
                        SpellParts.valueName(parameters.strengthId())).withStyle(ChatFormatting.GRAY));
                tooltip.add(Component.translatable("tooltip.spells729.spell.potion_effects")
                        .withStyle(ChatFormatting.GRAY));
                PotionSpell.appendEffectTooltip(parameters, tooltip);
            } else if (Spells.FLIGHT.equals(path)) {
                // 飞行只对施法者本人生效，不再有实体部件槽。
                tooltip.add(Component.translatable("tooltip.spells729.spell.strength",
                        SpellParts.valueName(parameters.strengthId())).withStyle(ChatFormatting.GRAY));
            } else if (entityStrength) {
                tooltip.add(Component.translatable("tooltip.spells729.spell.entity",
                        SpellParts.valueName(parameters.entityId())).withStyle(ChatFormatting.GRAY));
                tooltip.add(Component.translatable("tooltip.spells729.spell.strength",
                        SpellParts.valueName(parameters.strengthId())).withStyle(ChatFormatting.GRAY));
            } else {
                tooltip.add(Component.translatable("tooltip.spells729.spell.position",
                        SpellParts.valueName(parameters.positionId())).withStyle(ChatFormatting.GRAY));
                if (Spells.EXPLOSION.equals(path) || Spells.BLIZZARD.equals(path) || Spells.BARRIER.equals(path)) {
                    tooltip.add(Component.translatable("tooltip.spells729.spell.strength",
                            SpellParts.valueName(parameters.strengthId())).withStyle(ChatFormatting.GRAY));
                } else if (!Spells.LIGHTNING.equals(path)) {
                    tooltip.add(Component.translatable("tooltip.spells729.spell.direction",
                            SpellParts.valueName(parameters.directionId())).withStyle(ChatFormatting.GRAY));
                    tooltip.add(Component.translatable("tooltip.spells729.spell.count",
                            SpellParts.valueName(parameters.countId())).withStyle(ChatFormatting.GRAY));
                    tooltip.add(Component.translatable("tooltip.spells729.spell.arrangement",
                            SpellParts.valueName(parameters.arrangementId())).withStyle(ChatFormatting.GRAY));
                    if (Spells.ARROW.equals(path)) {
                        tooltip.add(Component.translatable("tooltip.spells729.spell.speed",
                                SpellParts.valueName(parameters.speedId())).withStyle(ChatFormatting.GRAY));
                    }
                }
            }
            tooltip.add(Component.translatable("tooltip.spells729.spell.install_hint").withStyle(ChatFormatting.DARK_GRAY));
        }
        super.appendHoverText(stack, level, tooltip, flag);
    }
}
