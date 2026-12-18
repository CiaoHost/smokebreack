package com.smokebreak;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * A lit joint. Same handling as the lit cigarette (drag, exhale, burns down, goes out in water,
 * can be thrown), but with a different "high": you slow down and get hungry.
 */
public class LitJointItem extends LitCigaretteItem {

    public LitJointItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    protected void applyEffects(Player player, int held) {
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20 * 20, 0));
        player.addEffect(new MobEffectInstance(MobEffects.HUNGER, 20 * 10, 0));
        if (held >= 50 && player.getRandom().nextFloat() < 0.4F) {
            player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 20 * 8, 0));
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.smokebreak.lit_joint").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.smokebreak.throw").withStyle(ChatFormatting.DARK_GRAY));
    }
}
