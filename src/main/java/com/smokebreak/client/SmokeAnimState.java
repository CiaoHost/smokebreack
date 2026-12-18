package com.smokebreak.client;

import com.smokebreak.CigaretteItem;
import com.smokebreak.LitCigaretteItem;
import com.smokebreak.SmokeBreak;
import com.smokebreak.VapeItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Client-side state of the "hand to the mouth" animation. It ramps up quickly while you smoke and ramps down
 * slowly when you stop, so the cigarette is lowered smoothly instead of snapping back.
 */
@Mod.EventBusSubscriber(modid = SmokeBreak.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class SmokeAnimState {
    private static float prev;
    private static float current;

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        prev = current;
        boolean smoking = mc.player != null && mc.player.isUsingItem() && isSmokeItem(mc.player.getUseItem());
        current = Mth.clamp(current + (smoking ? 0.22F : -0.12F), 0.0F, 1.0F);
    }

    public static float get(float partialTick) {
        return Mth.lerp(partialTick, prev, current);
    }

    public static boolean isSmokeItem(ItemStack stack) {
        Item item = stack.getItem();
        return item instanceof CigaretteItem || item instanceof LitCigaretteItem || item instanceof VapeItem;
    }

    /** Ticks the player has been using the current item, with partial tick precision. */
    public static float usedTicks(LocalPlayer player, float partialTick) {
        return player.getUseItem().getUseDuration() - (player.getUseItemRemainingTicks() - partialTick + 1.0F);
    }
}
