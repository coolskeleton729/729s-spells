package com.spells729.registry;

import com.spells729.Spells729Mod;
import com.spells729.menu.SpellAssemblyTableMenu;
import com.spells729.menu.SpellTableMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class ModMenuTypes {
    public static final DeferredRegister<MenuType<?>> REGISTRY =
            DeferredRegister.create(Registries.MENU, Spells729Mod.MOD_ID);

    public static final RegistryObject<MenuType<SpellTableMenu>> SPELL_TABLE =
            REGISTRY.register("spell_table", () -> IForgeMenuType.create(SpellTableMenu::new));

    public static final RegistryObject<MenuType<SpellAssemblyTableMenu>> SPELL_ASSEMBLY_TABLE =
            REGISTRY.register("spell_assembly_table", () -> IForgeMenuType.create(SpellAssemblyTableMenu::new));

    private ModMenuTypes() {
    }
}
