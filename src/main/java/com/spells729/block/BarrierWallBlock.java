package com.spells729.block;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;

/**
 * 法术核心：障碍（地）生成的临时土墙方块。
 *
 * <p>由法术放置时用 {@code level.scheduleTick(pos, this, 强度×3×20)} 安排到时消失；
 * 到时后直接移除为空气，不产生掉落物。方块本身 noLootTable 且重写 getDrops 为空，
 * 因此玩家挖掘、爆炸、活塞/其他方式破坏也都不留掉落物。
 * 没有对应物品，不出现在创造页签；外观模型借用原版泥土贴图。
 */
public class BarrierWallBlock extends Block {
    public BarrierWallBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.getBlockState(pos).is(this)) {
            level.removeBlock(pos, false);
        }
    }

    @Override
    public List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        return List.of();
    }

    @Override
    public ItemStack getCloneItemStack(BlockGetter level, BlockPos pos, BlockState state) {
        return ItemStack.EMPTY;
    }
}
