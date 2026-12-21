package com.spells729.client;

import com.spells729.Spells729Mod;
import com.spells729.client.gui.SpellAssemblyTableScreen;
import com.spells729.client.gui.SpellTableScreen;
import com.spells729.registry.ModMenuTypes;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/**
 * Client-only setup: binds each menu to its Screen.
 */
@Mod.EventBusSubscriber(modid = Spells729Mod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientEvents {
    private ClientEvents() {
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(ModMenuTypes.SPELL_TABLE.get(), SpellTableScreen::new);
            MenuScreens.register(ModMenuTypes.SPELL_ASSEMBLY_TABLE.get(), SpellAssemblyTableScreen::new);
        });
    }

    @SubscribeEvent
    public static void onRegisterGuiOverlays(RegisterGuiOverlaysEvent event) {
        event.registerAboveAll("debug_stick_info", DebugStickOverlay::render);
    }
}
