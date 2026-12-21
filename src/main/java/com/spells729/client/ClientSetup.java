package com.spells729.client;

import com.spells729.Spells729Mod;
import com.spells729.client.render.SpellBlizzardRenderer;
import com.spells729.registry.ModEntities;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** 客户端渲染器注册。 */
@Mod.EventBusSubscriber(modid = Spells729Mod.MOD_ID, value = Dist.CLIENT,
        bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ClientSetup {
    private ClientSetup() {
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.BLIZZARD.get(), SpellBlizzardRenderer::new);
    }
}
