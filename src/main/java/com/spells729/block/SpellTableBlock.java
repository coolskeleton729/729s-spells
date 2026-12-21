package com.spells729.block;

import com.spells729.block.entity.SpellTableBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.network.NetworkHooks;

/**
 * 法术台方块。
 *
 * <p>外形与碰撞箱沿用原版附魔台（16×12×16 矮台），贴图为换色版本。右键打开以原版附魔台 GUI
 * 为基底的法术台界面：左侧唯一槽位可放空白模板，右侧三行候补由周围 5×5×3 环境扫描真实生成
 * （{@code SpellTableEnvironment} / {@code SpellTableOffers}），选定后消耗模板与经验等级，
 * 成品落在左侧槽位等待取走。
 */
// In 1.20.1 these BlockBehaviour hooks are annotated @Deprecated in the official mappings, but
// overriding them is still the intended way (vanilla EnchantmentTableBlock does the same).
@SuppressWarnings("deprecation")
public class SpellTableBlock extends Block implements EntityBlock {
    /** 与附魔台一致的台面轮廓：宽 16、高 12、深 16 像素。 */
    private static final VoxelShape SHAPE = Block.box(0.0D, 0.0D, 0.0D, 16.0D, 12.0D, 16.0D);

    public SpellTableBlock(Properties properties) {
        super(properties);
    }

    @Override
    public boolean useShapeForLightOcclusion(BlockState state) {
        return true;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public boolean isPathfindable(BlockState state, BlockGetter level, BlockPos pos, PathComputationType type) {
        return false;
    }

    // ------------------------------------------------------------------
    // Block entity + GUI
    // ------------------------------------------------------------------

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SpellTableBlockEntity(pos, state);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            if (level.getBlockEntity(pos) instanceof SpellTableBlockEntity table) {
                // Forge menu factory needs the block position written into the open-screen payload.
                NetworkHooks.openScreen(serverPlayer, table, pos);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public MenuProvider getMenuProvider(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof SpellTableBlockEntity table ? table : null;
    }

    @Override
    public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof SpellTableBlockEntity table) {
            // Drop the template / finished result before the block entity is discarded.
            table.dropDialContents();
        }
        super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock()) && !level.isClientSide) {
            if (level.getBlockEntity(pos) instanceof SpellTableBlockEntity table) {
                // Covers removal paths that do not go through playerWillDestroy (pistons, /setblock, ...).
                table.dropDialContents();
            }
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }
}
