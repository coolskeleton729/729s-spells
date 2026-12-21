package com.spells729.registry;

import com.spells729.Spells729Mod;
import com.spells729.block.entity.SpellAssemblyTableBlockEntity;
import com.spells729.block.entity.SpellTableBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> REGISTRY =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, Spells729Mod.MOD_ID);

    public static final RegistryObject<BlockEntityType<SpellTableBlockEntity>> SPELL_TABLE =
            REGISTRY.register("spell_table", () -> BlockEntityType.Builder
                    .of(SpellTableBlockEntity::new, ModBlocks.SPELL_TABLE.get())
                    .build(null));

    public static final RegistryObject<BlockEntityType<SpellAssemblyTableBlockEntity>> SPELL_ASSEMBLY_TABLE =
            REGISTRY.register("spell_assembly_table", () -> BlockEntityType.Builder
                    .of(SpellAssemblyTableBlockEntity::new, ModBlocks.SPELL_ASSEMBLY_TABLE.get())
                    .build(null));

    private ModBlockEntities() {
    }
}
