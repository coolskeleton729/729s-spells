package com.spells729.item;

import com.spells729.spell.SpellParts;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * 法术部件物品（位置/方向/数量/排布方式四类基础物品共用）。
 * 同一个基础物品通过 NBT {@code PartId} 表示该类别的不同已注册测试部件；
 * 名称按 PartId 所指的注册定义动态翻译。旧版没有 NBT 的物品回退到该类别默认部件名。
 */
public class SpellPartItem extends Item {
    public SpellPartItem(Properties properties) {
        super(properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        SpellParts.PartDefinition definition = SpellParts.getDefinition(stack);
        return definition != null ? definition.itemName() : super.getName(stack);
    }
}
