package com.smokebreak.client;

import com.smokebreak.ModEntities;
import com.smokebreak.ModItems;
import com.smokebreak.SmokeBreak;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = SmokeBreak.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientSetup {

    @SubscribeEvent
    public static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() ->
                // The lighter model changes with the "anim" tag: 0 closed, 1 open, 2 open with a flame.
                ItemProperties.register(ModItems.LIGHTER.get(), new ResourceLocation(SmokeBreak.MODID, "anim"),
                        (stack, level, entity, seed) -> stack.hasTag() ? (float) stack.getTag().getInt("anim") : 0.0F));
    }

    @SubscribeEvent
    public static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(CarModel.LAYER_LOCATION, CarModel::createBodyLayer);
        event.registerLayerDefinition(CarModel.GLASS_LAYER_LOCATION, CarModel::createGlassLayer);
        event.registerLayerDefinition(GalloneModel.LAYER_LOCATION, GalloneModel::createBodyLayer);
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.THROWN_CIGARETTE.get(), ThrownItemRenderer::new);
        event.registerEntityRenderer(ModEntities.CAR.get(), CarRenderer::new);
        event.registerEntityRenderer(ModEntities.GALLONE.get(), GalloneRenderer::new);
    }
}
