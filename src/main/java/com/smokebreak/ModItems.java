package com.smokebreak;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, SmokeBreak.MODID);
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, SmokeBreak.MODID);

    /** Unlit cigarette. */
    public static final RegistryObject<Item> CIGARETTE = ITEMS.register("cigarette",
            () -> new CigaretteItem(new Item.Properties().stacksTo(64), () -> ModItems.LIT_CIGARETTE.get()));

    /** Lit cigarette: durability = number of drags left. */
    public static final RegistryObject<Item> LIT_CIGARETTE = ITEMS.register("lit_cigarette",
            () -> new LitCigaretteItem(new Item.Properties().durability(8)));

    /** Unlit joint. */
    public static final RegistryObject<Item> JOINT = ITEMS.register("joint",
            () -> new CigaretteItem(new Item.Properties().stacksTo(64), () -> ModItems.LIT_JOINT.get()));

    public static final RegistryObject<Item> LIT_JOINT = ITEMS.register("lit_joint",
            () -> new LitJointItem(new Item.Properties().durability(6)));

    public static final RegistryObject<Item> DRIED_HERB = ITEMS.register("dried_herb",
            () -> new Item(new Item.Properties().stacksTo(64)));

    public static final RegistryObject<Item> CIGARETTE_BUTT = ITEMS.register("cigarette_butt",
            () -> new CigaretteButtItem(new Item.Properties().stacksTo(64)));

    public static final RegistryObject<Item> CIGARETTE_PACK = ITEMS.register("cigarette_pack",
            () -> new CigarettePackItem(new Item.Properties().stacksTo(16)));

    public static final RegistryObject<Item> LIGHTER = ITEMS.register("lighter",
            () -> new LighterItem(new Item.Properties().durability(128)));

    public static final RegistryObject<Item> VAPE = ITEMS.register("vape",
            () -> new VapeItem(new Item.Properties().durability(200)));

    public static final RegistryObject<Item> E_LIQUID = ITEMS.register("e_liquid",
            () -> new Item(new Item.Properties().stacksTo(16)));

    public static final RegistryObject<Item> CAR_KEY = ITEMS.register("car_key",
            () -> new CarKeyItem(new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> GALLONE = ITEMS.register("gallone",
            () -> new GalloneItem(new Item.Properties().stacksTo(16)));

    public static final RegistryObject<CreativeModeTab> MAIN_TAB = TABS.register("main",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.smokebreak"))
                    .icon(() -> CIGARETTE.get().getDefaultInstance())
                    .displayItems((params, output) -> {
                        output.accept(CIGARETTE.get());
                        output.accept(CIGARETTE_PACK.get());
                        output.accept(DRIED_HERB.get());
                        output.accept(JOINT.get());
                        output.accept(LIGHTER.get());
                        output.accept(VAPE.get());
                        output.accept(E_LIQUID.get());
                        output.accept(CIGARETTE_BUTT.get());
                        output.accept(GALLONE.get());
                        output.accept(CAR_KEY.get());
                    })
                    .build());
}
