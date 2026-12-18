package com.smokebreak;

import com.smokebreak.client.SmokingPose;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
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
import java.util.function.Supplier;

/**
 * An unlit cigarette or joint. Right-click (with a lighter or flint and steel somewhere in the inventory) starts
 * the lighting animation: the cigarette goes to the mouth, a lighter appears in the other hand, the lid flips
 * open, the wheel sparks, the flame touches the tip, the lighter closes and goes away.
 * Sneak + right-click throws it away instead.
 * <p>
 * Timeline (ticks): 0-10 hands come up, 10 lid opens, 17 spark and flame, 34 flame out, 36 lid closes, 40 lit.
 * The first-person animation lives in the client package and uses the same numbers.
 */
public class CigaretteItem extends Item {
    public static final int LIGHT_DURATION = 40;
    public static final int T_LID_OPEN = 10;
    public static final int T_FLAME_ON = 17;
    public static final int T_FLAME_OFF = 34;
    public static final int T_LID_CLOSE = 36;

    private final Supplier<? extends Item> litItem;

    public CigaretteItem(Item.Properties properties, Supplier<? extends Item> litItem) {
        super(properties);
        this.litItem = litItem;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.TOOT_HORN;
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return LIGHT_DURATION;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (player.isShiftKeyDown()) {
            return CigaretteThrowing.throwOne(level, player, hand);
        }
        if (!LighterItem.hasLight(player)) {
            if (!level.isClientSide) {
                player.displayClientMessage(Component.translatable("message.smokebreak.need_light"), true);
            }
            return InteractionResultHolder.fail(stack);
        }
        return ItemUtils.startUsingInstantly(level, player, hand);
    }

    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remaining) {
        int t = LIGHT_DURATION - remaining;
        Vec3 look = entity.getLookAngle();
        Vec3 tip = entity.getEyePosition().add(look.scale(0.5)).subtract(0, 0.2, 0);

        if (level.isClientSide) {
            // Flame between spark and the lid closing, plus the cigarette tip starting to glow.
            if (t >= T_FLAME_ON && t < T_FLAME_OFF && t % 2 == 0) {
                level.addParticle(ParticleTypes.SMALL_FLAME, tip.x, tip.y, tip.z, 0.0, 0.004, 0.0);
            }
            if (t > T_FLAME_ON + 8 && t < T_FLAME_OFF + 2 && t % 3 == 0) {
                level.addParticle(ParticleTypes.SMOKE, tip.x, tip.y + 0.05, tip.z, 0.0, 0.01, 0.0);
            }
            return;
        }

        // Sounds on the server, so everyone nearby hears them.
        if (t == T_LID_OPEN) {
            level.playSound(null, entity.blockPosition(), SoundEvents.IRON_TRAPDOOR_OPEN,
                    SoundSource.PLAYERS, 0.35F, 2.0F);
        } else if (t == T_FLAME_ON) {
            level.playSound(null, entity.blockPosition(), SoundEvents.FLINTANDSTEEL_USE,
                    SoundSource.PLAYERS, 0.8F, 1.3F);
        } else if (t == T_FLAME_ON + 9) {
            level.playSound(null, entity.blockPosition(), SoundEvents.CAMPFIRE_CRACKLE,
                    SoundSource.PLAYERS, 0.4F, 1.6F);
        } else if (t == T_LID_CLOSE) {
            level.playSound(null, entity.blockPosition(), SoundEvents.IRON_TRAPDOOR_CLOSE,
                    SoundSource.PLAYERS, 0.35F, 2.2F);
        }
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!(entity instanceof Player player)) {
            return stack;
        }
        boolean creative = player.getAbilities().instabuild;

        if (!level.isClientSide) {
            if (!LighterItem.consumeLight(player)) {
                return stack;       // lighter vanished during the animation
            }
        }

        ItemStack lit = new ItemStack(litItem.get());
        if (!creative) {
            stack.shrink(1);
        }
        if (!creative && stack.isEmpty()) {
            return lit;             // the lit one takes the place of the one in hand
        }
        if (!level.isClientSide) {
            if (!player.getInventory().add(lit)) {
                player.drop(lit, false);
            }
        }
        return stack;
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(SmokingPose.INSTANCE);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.smokebreak.cigarette").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.smokebreak.throw").withStyle(ChatFormatting.DARK_GRAY));
    }
}
