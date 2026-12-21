package com.spells729.registry;

import com.spells729.Spells729Mod;
import com.spells729.spell.Spells;
import com.spells729.spell.SpellParts;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

/**
 * Creative-mode tab listing the player-obtainable basics, including the first real
 * attack module item (Attack Module: Fireball) and the spell assembly table.
 */
public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> REGISTRY =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Spells729Mod.MOD_ID);

    public static final RegistryObject<CreativeModeTab> MAIN = REGISTRY.register("main",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup." + Spells729Mod.MOD_ID + ".main"))
                    .icon(() -> new ItemStack(ModItems.APPRENTICE_STAFF.get()))
                    .displayItems((parameters, output) -> {
                        output.accept(ModItems.APPRENTICE_STAFF.get());
                        output.accept(ModItems.SPELL_TABLE.get());
                        output.accept(ModItems.SPELL_ASSEMBLY_TABLE.get());
                        output.accept(ModItems.DEBUG_STICK.get());
                        output.accept(ModItems.BLANK_TEMPLATE.get());
                        output.accept(ModItems.ATTACK_MODULE_FIREBALL.get());
                        output.accept(ModItems.ATTACK_MODULE_ARROW.get());
                        output.accept(ModItems.ATTACK_MODULE_EXPLOSION.get());
                        output.accept(ModItems.ATTACK_MODULE_POTION.get());
                        output.accept(ModItems.ATTACK_MODULE_BLIZZARD.get());
                        output.accept(ModItems.ATTACK_MODULE_BARRIER.get());
                        output.accept(ModItems.ATTACK_MODULE_HEAL.get());
                        output.accept(ModItems.ATTACK_MODULE_LIGHTNING.get());
                        output.accept(ModItems.ATTACK_MODULE_FLIGHT.get());
                        output.accept(ModItems.ATTACK_MODULE_LEVITATION.get());
                        for (SpellParts.PartDefinition definition : SpellParts.allDefinitions()) {
                            output.accept(SpellParts.create(definition.id()));
                        }
                        output.accept(Spells.createFireball());
                        output.accept(Spells.createArrow());
                        output.accept(Spells.createExplosion());
                    })
                    .build());

    private ModCreativeTabs() {
    }
}
