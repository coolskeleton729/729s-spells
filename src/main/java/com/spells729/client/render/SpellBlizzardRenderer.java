package com.spells729.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.spells729.entity.SpellBlizzardEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/** 暴风雪区域实体本身不渲染模型，只通过服务端粒子表现范围。 */
public class SpellBlizzardRenderer extends EntityRenderer<SpellBlizzardEntity> {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath("minecraft", "textures/particle/particles.png");

    public SpellBlizzardRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(SpellBlizzardEntity entity, float entityYaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
    }

    @Override
    public ResourceLocation getTextureLocation(SpellBlizzardEntity entity) {
        return TEXTURE;
    }
}
