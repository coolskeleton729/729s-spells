package com.spells729.registry;

import com.spells729.Spells729Mod;
import com.spells729.entity.SpellBlizzardEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** 模组实体类型注册：当前只有暴风雪的持续区域实体。 */
public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> REGISTRY =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, Spells729Mod.MOD_ID);

    public static final RegistryObject<EntityType<SpellBlizzardEntity>> BLIZZARD =
            REGISTRY.register("blizzard", () -> EntityType.Builder
                    .<SpellBlizzardEntity>of(SpellBlizzardEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F)
                    .clientTrackingRange(10)
                    .updateInterval(10)
                    .build("spells729:blizzard"));

    private ModEntities() {
    }
}
