package com.smokebreak;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.FlintAndSteelItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * The lighter works like flint and steel (it can light blocks too),
 * and it is what you need to light a cigarette.
 */
public class LighterItem extends FlintAndSteelItem {

    public LighterItem(Item.Properties properties) {
        super(properties);
    }

    private static boolean isLightSource(ItemStack stack) {
        return stack.is(ModItems.LIGHTER.get()) || stack.is(Items.FLINT_AND_STEEL);
    }

    /** Pure check, safe on both client and server. */
    public static boolean hasLight(Player player) {
        if (player.getAbilities().instabuild) {
            return true;
        }
        Inventory inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (isLightSource(inv.getItem(i))) {
                return true;
            }
        }
        return false;
    }

    /** Uses up one charge of the first lighter / flint and steel found. Server side only. */
    public static boolean consumeLight(Player player) {
        boolean creative = player.getAbilities().instabuild;
        Inventory inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (isLightSource(stack)) {
                if (!creative) {
                    stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(InteractionHand.MAIN_HAND));
                }
                player.level().playSound(null, player.blockPosition(), SoundEvents.FLINTANDSTEEL_USE,
                        SoundSource.PLAYERS, 1.0F, player.getRandom().nextFloat() * 0.4F + 0.8F);
                return true;
            }
        }
        if (creative) {
            player.level().playSound(null, player.blockPosition(), SoundEvents.FLINTANDSTEEL_USE,
                    SoundSource.PLAYERS, 1.0F, 1.0F);
            return true;
        }
        return false;
    }
}
