package com.spells729;

import com.mojang.logging.LogUtils;
import com.spells729.registry.ModBlockEntities;
import com.spells729.registry.ModBlocks;
import com.spells729.registry.ModCreativeTabs;
import com.spells729.registry.ModEntities;
import com.spells729.registry.ModItems;
import com.spells729.registry.ModMenuTypes;
import com.spells729.registry.ModRecipeSerializers;
import com.spells729.spell.FlightSpell;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

/**
 * 729's Spells — mod entry point.
 *
 * <p>当前阶段：基础物品 / 方块 + 以原版附魔台为基底修改的法术台 GUI（#4a0769 紫色面板）。
 * 法术台已接入按周围方块环境生成的真实三行候补（暂定原型规则），产物为四种法术核心与七类法术部件；
 * 完整的「法术是函数」逻辑体系、性质与品质成长等尚未实现。
 */
@Mod(Spells729Mod.MOD_ID)
public final class Spells729Mod {
    public static final String MOD_ID = "spells729";
    public static final Logger LOGGER = LogUtils.getLogger();

    public Spells729Mod(FMLJavaModLoadingContext context) {
        IEventBus modEventBus = context.getModEventBus();

        // Blocks must be registered before the block items / block entities that reference them.
        ModBlocks.REGISTRY.register(modEventBus);
        ModBlockEntities.REGISTRY.register(modEventBus);
        ModEntities.REGISTRY.register(modEventBus);
        ModItems.REGISTRY.register(modEventBus);
        ModMenuTypes.REGISTRY.register(modEventBus);
        ModRecipeSerializers.REGISTRY.register(modEventBus);
        ModCreativeTabs.REGISTRY.register(modEventBus);

        modEventBus.addListener(Spells729Mod::onCommonSetup);
        MinecraftForge.EVENT_BUS.register(FlightSpell.class);
    }

    private static void onCommonSetup(final FMLCommonSetupEvent event) {
        LOGGER.info("[{}] Loaded: staff, spell table, assembly table and basic fireball spell.", MOD_ID);
    }
}
