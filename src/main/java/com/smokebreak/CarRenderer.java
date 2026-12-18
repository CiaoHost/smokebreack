package com.smokebreak.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.smokebreak.CarEntity;
import com.smokebreak.SmokeBreak;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

public class CarRenderer extends MobRenderer<CarEntity, CarModel<CarEntity>> {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(SmokeBreak.MODID, "textures/entity/car.png");
    private static final ResourceLocation GLASS_TEXTURE =
            new ResourceLocation(SmokeBreak.MODID, "textures/entity/car_glass.png");
    private static final ResourceLocation LIGHTS_TEXTURE =
            new ResourceLocation(SmokeBreak.MODID, "textures/entity/car_lights.png");

    public CarRenderer(EntityRendererProvider.Context context) {
        super(context, new CarModel<>(context.bakeLayer(CarModel.LAYER_LOCATION)), 1.2F);
        this.addLayer(new GlassLayer(this, new CarModel<>(context.bakeLayer(CarModel.GLASS_LAYER_LOCATION))));
        this.addLayer(new LightsLayer(this));
    }

    @Override
    public ResourceLocation getTextureLocation(CarEntity entity) {
        return TEXTURE;
    }

    /** See-through windows, so you can see the seats and who is driving. */
    private static class GlassLayer extends RenderLayer<CarEntity, CarModel<CarEntity>> {
        private final CarModel<CarEntity> glassModel;

        GlassLayer(CarRenderer renderer, CarModel<CarEntity> glassModel) {
            super(renderer);
            this.glassModel = glassModel;
        }

        @Override
        public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, CarEntity entity,
                           float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                           float netHeadYaw, float headPitch) {
            glassModel.renderToBuffer(poseStack, buffer.getBuffer(RenderType.entityTranslucent(GLASS_TEXTURE)),
                    packedLight, LivingEntityRenderer.getOverlayCoords(entity, 0.0F), 1.0F, 1.0F, 1.0F, 1.0F);
        }
    }

    /** Headlights and tail lights glow while someone is driving. */
    private static class LightsLayer extends RenderLayer<CarEntity, CarModel<CarEntity>> {
        LightsLayer(CarRenderer renderer) {
            super(renderer);
        }

        @Override
        public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, CarEntity entity,
                           float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                           float netHeadYaw, float headPitch) {
            if (entity.getControllingPassenger() == null) {
                return;
            }
            this.getParentModel().renderToBuffer(poseStack, buffer.getBuffer(RenderType.eyes(LIGHTS_TEXTURE)),
                    LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
        }
    }
}
