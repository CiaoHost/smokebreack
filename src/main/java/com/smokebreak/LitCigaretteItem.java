package com.smokebreak;

import org.joml.Vector3f;
import com.smokebreak.client.SmokingPose;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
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
 * A lit cigarette. Hold right-click to inhale, release to exhale: the longer the drag, the bigger the cloud.
 * It burns down by itself, is put out by water, and ends up as a butt.
 * Its durability is the number of drags left (the item model gets shorter as it burns).
 */
public class LitCigaretteItem extends Item {
    /** Minimum drag, in ticks, for it to count. */
    private static final int MIN_DRAG = 8;
    /** A drag this long is a deep one and may make you cough. */
    private static final int DEEP_DRAG = 50;
    /** How often (ticks) the cigarette burns down on its own. */
    private static final int BURN_INTERVAL = 160;

    public LitCigaretteItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.TOOT_HORN;
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 72000;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (player.isShiftKeyDown()) {
            return CigaretteThrowing.throwOne(level, player, hand);
        }
        if (!level.isClientSide) {
            level.playSound(null, player.blockPosition(), SoundEvents.CAMPFIRE_CRACKLE,
                    SoundSource.PLAYERS, 0.4F, 1.4F);
        }
        return ItemUtils.startUsingInstantly(level, player, hand);
    }

    /** While inhaling the ember glows at the tip. */
    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remaining) {
        int held = getUseDuration(stack) - remaining;
        if (!level.isClientSide && held > 0 && held % 14 == 0) {
            level.playSound(null, entity.blockPosition(), SoundEvents.CAMPFIRE_CRACKLE,
                    SoundSource.PLAYERS, 0.25F, 1.7F);
        }
        if (level.isClientSide && held % 2 == 0) {
            Vec3 tip = entity.getEyePosition().add(entity.getLookAngle().scale(0.55)).subtract(0, 0.15, 0);
            level.addParticle(new DustParticleOptions(new Vector3f(1.0F, 0.45F, 0.1F), 0.6F),
                    tip.x, tip.y, tip.z, 0.0, 0.0, 0.0);
        }
    }

    /** Releasing the button = exhaling. */
    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeLeft) {
        if (!(entity instanceof Player player)) {
            return;
        }
        int held = getUseDuration(stack) - timeLeft;
        if (held < MIN_DRAG) {
            return;
        }
        player.awardStat(Stats.ITEM_USED.get(this));
        if (level.isClientSide) {
            return;
        }

        float strength = Mth.clamp(held / 40.0F, 0.3F, 1.5F);
        exhale(level, player, strength);

        applyEffects(player, held);
        player.getCooldowns().addCooldown(this, 10);

        burnDown(stack, level, player, player.getUsedItemHand());
    }

    /** What a drag does to the player. Overridden by the joint. */
    protected void applyEffects(Player player, int held) {
        // Nicotine buzz, and sometimes a cough after a deep drag.
        player.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 20 * 10, 0));
        if (held >= DEEP_DRAG && player.getRandom().nextFloat() < 0.35F) {
            player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 20 * 5, 0));
            player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_BREATH,
                    SoundSource.PLAYERS, 1.0F, 0.7F);
        }
    }

    private static void exhale(Level level, Player player, float strength) {
        Vec3 look = player.getLookAngle();
        Vec3 mouth = player.getEyePosition().add(look.scale(0.4)).subtract(0, 0.12, 0);
        level.playSound(null, player.blockPosition(), SoundEvents.FIRE_EXTINGUISH,
                SoundSource.PLAYERS, 0.25F, 1.5F);

        if (level instanceof ServerLevel server) {
            RandomSourceHelper rnd = new RandomSourceHelper(player);
            int puffs = 6 + (int) (strength * 10);
            for (int i = 0; i < puffs; i++) {
                // count = 0 means the offsets are used as the particle's velocity.
                double vx = look.x * 0.12 * strength + rnd.spread(0.03);
                double vy = look.y * 0.05 * strength + 0.01 + rnd.spread(0.01);
                double vz = look.z * 0.12 * strength + rnd.spread(0.03);
                server.sendParticles(i % 3 == 0 ? ParticleTypes.LARGE_SMOKE : ParticleTypes.SMOKE,
                        mouth.x, mouth.y, mouth.z, 0, vx, vy, vz, 1.0);
            }
            if (strength >= 0.9F) {
                smokeRing(server, mouth.add(look.scale(0.2)), look);
            }
        }
    }

    /** A ring of smoke that drifts away from the mouth after a long drag. */
    private static void smokeRing(ServerLevel server, Vec3 center, Vec3 look) {
        Vec3 right = look.cross(new Vec3(0.0, 1.0, 0.0));
        if (right.lengthSqr() < 1.0E-4) {
            right = new Vec3(1.0, 0.0, 0.0);
        }
        right = right.normalize();
        Vec3 up = right.cross(look).normalize();
        int points = 16;
        for (int i = 0; i < points; i++) {
            double a = i * (Math.PI * 2.0 / points);
            Vec3 radial = right.scale(Math.cos(a)).add(up.scale(Math.sin(a)));
            Vec3 pos = center.add(radial.scale(0.07));
            Vec3 vel = look.scale(0.06).add(radial.scale(0.010));
            server.sendParticles(ParticleTypes.SMOKE, pos.x, pos.y, pos.z, 0, vel.x, vel.y, vel.z, 1.0);
        }
    }

    /** Uses up one drag. When nothing is left, the cigarette becomes a butt. */
    private static void burnDown(ItemStack stack, Level level, Player player, InteractionHand hand) {
        if (player.getAbilities().instabuild) {
            return;
        }
        int damage = stack.getDamageValue() + 1;
        if (damage >= stack.getMaxDamage()) {
            player.setItemInHand(hand, new ItemStack(ModItems.CIGARETTE_BUTT.get()));
            level.playSound(null, player.blockPosition(), SoundEvents.FIRE_EXTINGUISH,
                    SoundSource.PLAYERS, 0.3F, 2.0F);
        } else {
            stack.setDamageValue(damage);
        }
    }

    /** Burns down on its own in the inventory, smokes when held, and is put out by water. */
    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected) {
        if (!(entity instanceof Player player)) {
            return;
        }
        boolean inHand = isSelected || slotId == Inventory.SLOT_OFFHAND;

        if (level.isClientSide) {
            if (inHand && !player.isUsingItem() && level.random.nextInt(10) == 0) {
                Vec3 tip = player.getEyePosition()
                        .add(player.getLookAngle().scale(0.6)).subtract(0, 0.55, 0);
                level.addParticle(ParticleTypes.SMOKE, tip.x, tip.y, tip.z, 0.0, 0.02, 0.0);
            }
            return;
        }

        if (player.isUsingItem()) {
            return;
        }

        if (player.isInWaterOrRain()) {
            // Soaked: it goes out.
            player.getInventory().setItem(slotId, new ItemStack(ModItems.CIGARETTE_BUTT.get()));
            level.playSound(null, player.blockPosition(), SoundEvents.FIRE_EXTINGUISH,
                    SoundSource.PLAYERS, 0.4F, 1.8F);
            return;
        }

        if (!player.getAbilities().instabuild && level.getGameTime() % BURN_INTERVAL == 0) {
            int damage = stack.getDamageValue() + 1;
            if (damage >= stack.getMaxDamage()) {
                player.getInventory().setItem(slotId, new ItemStack(ModItems.CIGARETTE_BUTT.get()));
            } else {
                stack.setDamageValue(damage);
            }
        }
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(SmokingPose.INSTANCE);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.smokebreak.lit_cigarette").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.smokebreak.throw").withStyle(ChatFormatting.DARK_GRAY));
    }

    /** Tiny helper so the exhale code reads cleanly. */
    private record RandomSourceHelper(Player player) {
        double spread(double amount) {
            return (player.getRandom().nextDouble() - 0.5) * 2.0 * amount;
        }
    }
}
