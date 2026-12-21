package com.spells729.registry;

import com.spells729.Spells729Mod;
import com.spells729.block.BarrierWallBlock;
import com.spells729.block.SpellAssemblyTableBlock;
import com.spells729.block.SpellTableBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Block registry.
 *
 * <p>Station blocks: the enchantment-style spell table, and the full-cube spell assembly table.
 */
public final class ModBlocks {
    public static final DeferredRegister<Block> REGISTRY =
            DeferredRegister.create(ForgeRegistries.BLOCKS, Spells729Mod.MOD_ID);

    /**
     * 法术台：性质大体照搬原版附魔台——硬度 5.0、抗爆 1200、需要镐类正确工具才掉落、发光等级 7、
     * 与附魔台相同的基于石的音效。只有基础方块行为，交互尚未实现。
     */
    public static final RegistryObject<Block> SPELL_TABLE = REGISTRY.register("spell_table",
            () -> new SpellTableBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BLUE)
                    .instrument(NoteBlockInstrument.BASEDRUM)
                    .requiresCorrectToolForDrops()
                    .lightLevel(state -> 7)
                    .strength(5.0F, 1200.0F)));

    /**
     * 法术装配台：完整方块（默认 16×16×16 碰撞箱/轮廓），外观为角落镶嵌紫水晶的锻造台。
     * 方块性质沿用原版锻造台：硬度 2.5、抗爆 2.5、木质音效、可燃，不强制正确工具（斧类加速挖掘）。
     * 装配交互/界面尚未接入，目前只能放置、挖掘并掉落自身。
     */
    public static final RegistryObject<Block> SPELL_ASSEMBLY_TABLE = REGISTRY.register("spell_assembly_table",
            () -> new SpellAssemblyTableBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_PURPLE)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(2.5F)
                    .sound(SoundType.WOOD)
                    .ignitedByLava()));

    /**
     * 法术核心：障碍（地）的临时土墙方块：无物品、无掉落表、不可被活塞推动；
     * 到时由计划刻移除为空气，任何方式破坏都不掉物品。外观模型复用原版泥土贴图。
     */
    public static final RegistryObject<Block> BARRIER_WALL = REGISTRY.register("barrier_wall",
            () -> new BarrierWallBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.DIRT)
                    .strength(0.5F)
                    .sound(SoundType.GRAVEL)
                    .noLootTable()
                    .pushReaction(PushReaction.BLOCK)));

    private ModBlocks() {
    }
}
