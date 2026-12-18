package com.smokebreak;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, SmokeBreak.MODID);

    public static final RegistryObject<EntityType<ThrownCigarette>> THROWN_CIGARETTE =
            ENTITY_TYPES.register("thrown_cigarette",
                    () -> EntityType.Builder.<ThrownCigarette>of(ThrownCigarette::new, MobCategory.MISC)
                            .sized(0.25F, 0.25F)
                            .clientTrackingRange(4)
                            .updateInterval(10)
                            .build("thrown_cigarette"));

    public static final RegistryObject<EntityType<CarEntity>> CAR =
            ENTITY_TYPES.register("car",
                    () -> EntityType.Builder.<CarEntity>of(CarEntity::new, MobCategory.MISC)
                            .sized(2.2F, 2.2F)
                            .clientTrackingRange(10)
                            .updateInterval(1)
                            .build("car"));

    public static final RegistryObject<EntityType<GalloneEntity>> GALLONE =
            ENTITY_TYPES.register("gallone",
                    () -> EntityType.Builder.<GalloneEntity>of(GalloneEntity::new, MobCategory.CREATURE)
                            .sized(0.45F, 0.45F)
                            .clientTrackingRange(8)
                            .build("gallone"));
}
