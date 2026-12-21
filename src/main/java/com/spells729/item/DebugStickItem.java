package com.spells729.item;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * 调试棒：拿在主手或副手并对准法术台时，屏幕左上角显示法术台的环境影响
 * （各法术属性数值与概率、品质影响、倾向及各来源方块明细）。仅用于查看，不改变方块。
 */
public class DebugStickItem extends Item {
    public DebugStickItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.spells729.debug_stick").withStyle(ChatFormatting.GRAY));
    }
}
