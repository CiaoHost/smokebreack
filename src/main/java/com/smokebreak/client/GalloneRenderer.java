package com.smokebreak.client;

import com.smokebreak.GalloneEntity;
import com.smokebreak.SmokeBreak;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class GalloneRenderer extends MobRenderer<GalloneEntity, GalloneModel> {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(SmokeBreak.MODID, "textures/entity/gallone.png");

    public GalloneRenderer(EntityRendererProvider.Context context) {
        super(context, new GalloneModel(context.bakeLayer(GalloneModel.LAYER_LOCATION)), 0.22F);
    }

    @Override
    public ResourceLocation getTextureLocation(GalloneEntity entity) {
        return TEXTURE;
    }
}
