package com.spells729.registry;

import com.spells729.Spells729Mod;
import com.spells729.recipe.StaffSpellRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModRecipeSerializers {
    public static final DeferredRegister<RecipeSerializer<?>> REGISTRY =
            DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, Spells729Mod.MOD_ID);

    /** 工作台：法杖 + 完整法术 → 已装配法术的法杖（无序特殊合成）。 */
    public static final RegistryObject<RecipeSerializer<StaffSpellRecipe>> STAFF_SPELL_ASSEMBLY =
            REGISTRY.register("staff_spell_assembly",
                    () -> new SimpleCraftingRecipeSerializer<>(StaffSpellRecipe::new));

    private ModRecipeSerializers() {
    }
}
