package com.smokebreak;

import com.smokebreak.client.SmokingPose;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Consumer;

/**
 * A reusable vape. Its durability is the e-liquid left in the tank: it never breaks,
 * and you refill it in an anvil with E-Liquid.
 */
public class VapeItem extends Item {

    public VapeItem(Item.Properties properties) {
        super(properties);
    }

    private static boolean isEmpty(ItemStack stack) {
        return stack.getDamageValue() >= stack.getMaxDamage() - 1;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.TOOT_HORN;
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 30;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (isEmpty(stack)) {
            if (!level.isClientSide) {
                player.displayClientMessage(Component.translatable("message.smokebreak.vape_empty"), true);
            }
            return InteractionResultHolder.fail(stack);
        }
        if (!level.isClientSide) {
            level.playSound(null, player.blockPosition(), SoundEvents.BREWING_STAND_BREW,
                    SoundSource.PLAYERS, 0.5F, 1.8F);
        }
        return ItemUtils.startUsingInstantly(level, player, hand);
    }

    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remaining) {
        if (level.isClientSide && remaining % 5 == 0) {
            Vec3 mouth = entity.getEyePosition().add(entity.getLookAngle().scale(0.45)).subtract(0, 0.12, 0);
            level.addParticle(ParticleTypes.SMOKE, mouth.x, mouth.y, mouth.z, 0.0, 0.01, 0.0);
        }
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (entity instanceof Player player) {
            player.awardStat(Stats.ITEM_USED.get(this));
            player.getCooldowns().addCooldown(this, 15);

            if (!level.isClientSide) {
                player.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 20 * 15, 0));

                Vec3 mouth = player.getEyePosition().add(player.getLookAngle().scale(0.5)).subtract(0, 0.12, 0);
                level.playSound(null, player.blockPosition(), SoundEvents.FIRE_EXTINGUISH,
                        SoundSource.PLAYERS, 0.4F, 1.3F);
                if (level instanceof ServerLevel server) {
                    // Big, fluffy vape cloud.
                    server.sendParticles(ParticleTypes.CLOUD, mouth.x, mouth.y, mouth.z,
                            25, 0.25, 0.12, 0.25, 0.02);
                    server.sendParticles(ParticleTypes.POOF, mouth.x, mouth.y, mouth.z,
                            6, 0.2, 0.1, 0.2, 0.01);
                }
            }
            if (!player.getAbilities().instabuild) {
                stack.setDamageValue(Math.min(stack.getDamageValue() + 1, stack.getMaxDamage() - 1));
            }
        }
        return stack;
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(SmokingPose.INSTANCE);
    }

    @Override
    public boolean isValidRepairItem(ItemStack toRepair, ItemStack repair) {
        return repair.is(ModItems.E_LIQUID.get());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        int left = stack.getMaxDamage() - 1 - stack.getDamageValue();
        tooltip.add(Component.translatable("tooltip.smokebreak.vape_puffs", left).withStyle(ChatFormatting.GRAY));
    }
}
