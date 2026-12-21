package com.spells729.recipe;

import com.spells729.item.StaffItem;
import com.spells729.registry.ModRecipeSerializers;
import com.spells729.spell.Spells;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/**
 * 工作台特殊合成：法杖 + 完整法术 → 已装配该法术的法杖。
 *
 * <p>无序（放在 2×2/3×3 任意位置均可），恰好两件物品：一根尚未装配法术的法杖、一件有效完整法术。
 * 合成消耗法杖与法术，产出一根带法术 NBT 的法杖；已有法术的法杖不匹配本配方。
 */
public class StaffSpellRecipe extends CustomRecipe {
    public StaffSpellRecipe(ResourceLocation id, CraftingBookCategory category) {
        super(id, category);
    }

    @Override
    public boolean matches(CraftingContainer container, Level level) {
        ItemStack staff = ItemStack.EMPTY;
        ItemStack spell = ItemStack.EMPTY;
        for (int i = 0; i < container.getContainerSize(); i++) {
            ItemStack stack = container.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            if (stack.getItem() instanceof StaffItem) {
                if (!staff.isEmpty()) {
                    return false;
                }
                staff = stack;
            } else if (Spells.getSpellPath(stack) != null) {
                if (!spell.isEmpty()) {
                    return false;
                }
                spell = stack;
            } else {
                return false;
            }
        }
        return !staff.isEmpty() && !spell.isEmpty() && Spells.getInstalledSpell(staff) == null;
    }

    @Override
    public ItemStack assemble(CraftingContainer container, RegistryAccess registryAccess) {
        ItemStack staff = ItemStack.EMPTY;
        ItemStack spell = ItemStack.EMPTY;
        for (int i = 0; i < container.getContainerSize(); i++) {
            ItemStack stack = container.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            if (stack.getItem() instanceof StaffItem) {
                if (!staff.isEmpty()) {
                    return ItemStack.EMPTY;
                }
                staff = stack;
            } else if (Spells.getSpellPath(stack) != null) {
                if (!spell.isEmpty()) {
                    return ItemStack.EMPTY;
                }
                spell = stack;
            } else {
                return ItemStack.EMPTY;
            }
        }
        if (staff.isEmpty() || Spells.getSpellData(spell) == null || Spells.hasInstalledSpell(staff)) {
            return ItemStack.EMPTY;
        }
        ItemStack result = staff.copy();
        result.setCount(1);
        return Spells.installOnStaff(result, spell) ? result : ItemStack.EMPTY;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public ItemStack getResultItem(RegistryAccess registryAccess) {
        return ItemStack.EMPTY;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipeSerializers.STAFF_SPELL_ASSEMBLY.get();
    }
}
