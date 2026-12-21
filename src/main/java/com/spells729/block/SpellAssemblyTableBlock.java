package com.spells729.block;

import com.spells729.block.entity.SpellAssemblyTableBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.network.NetworkHooks;

/**
 * 法术装配台方块。
 *
 * <p>完整方块（16×16×16），外观为「角落镶嵌紫水晶的锻造台」，方块性质沿用原版锻造台。
 * 右键打开装配台 GUI：初始只有中央攻击模块槽，放入火球模块后展开四个配置槽。
 * 真正把配置槽内容合成为法术的规则/产物尚未定义，这些槽目前只是可存取物品的占位容器。
 */
@SuppressWarnings("deprecation")
public class SpellAssemblyTableBlock extends Block implements EntityBlock {
    public SpellAssemblyTableBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SpellAssemblyTableBlockEntity(pos, state);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            if (level.getBlockEntity(pos) instanceof SpellAssemblyTableBlockEntity table) {
                NetworkHooks.openScreen(serverPlayer, table, pos);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public MenuProvider getMenuProvider(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof SpellAssemblyTableBlockEntity table ? table : null;
    }

    @Override
    public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof SpellAssemblyTableBlockEntity table) {
            table.dropContents();
        }
        super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock()) && !level.isClientSide) {
            if (level.getBlockEntity(pos) instanceof SpellAssemblyTableBlockEntity table) {
                table.dropContents();
            }
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }
}
