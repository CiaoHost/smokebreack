package com.smokebreak;

import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Gallone, a small grey mouse with one passion: cigarette butts.
 * <p>
 * He notices butts lying on the ground from far away, runs to them, sits up on his hind legs, nibbles and finally
 * swallows them. He follows players who hold a butt, squeaks when you right-click him, takes a butt from your hand,
 * and can be picked up again with sneak + right-click (empty hand).
 */
public class GalloneEntity extends PathfinderMob {
    public static final int EAT_DURATION = 46;

    private static final EntityDataAccessor<Integer> EAT_TIME =
            SynchedEntityData.defineId(GalloneEntity.class, EntityDataSerializers.INT);

    private float eatBlend;
    private float eatBlendO;
    @Nullable
    private ItemEntity eatTarget;
    private int buttsEaten;

    public GalloneEntity(EntityType<? extends GalloneEntity> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
        this.setMaxUpStep(0.6F);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 8.0)
                .add(Attributes.MOVEMENT_SPEED, 0.30)
                .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(EAT_TIME, 0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new EatButtGoal(this));
        this.goalSelector.addGoal(2, new PanicGoal(this, 1.8D));
        this.goalSelector.addGoal(3, new TemptGoal(this, 1.15D, Ingredient.of(ModItems.CIGARETTE_BUTT.get()), false));
        this.goalSelector.addGoal(4, new WaterAvoidingRandomStrollGoal(this, 0.8D));
        this.goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 6.0F));
        this.goalSelector.addGoal(6, new RandomLookAroundGoal(this));
    }

    // ---------------------------------------------------------------- eating

    public boolean isEating() {
        return this.entityData.get(EAT_TIME) > 0;
    }

    public int getEatTime() {
        return this.entityData.get(EAT_TIME);
    }

    /** 0..1, smoothed, how far into the "sitting up and nibbling" pose the mouse is. Client side. */
    public float getEatBlend(float partialTick) {
        return Mth.lerp(partialTick, eatBlendO, eatBlend);
    }

    public int getButtsEaten() {
        return buttsEaten;
    }

    /** Starts eating. {@code target} is the butt on the ground, or null if it was handed over by a player. */
    public void startEating(@Nullable ItemEntity target) {
        this.eatTarget = target;
        this.entityData.set(EAT_TIME, EAT_DURATION);
        this.getNavigation().stop();
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            eatBlendO = eatBlend;
            eatBlend += ((isEating() ? 1.0F : 0.0F) - eatBlend) * 0.3F;
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide && isEating()) {
            tickEating();
        }
    }

    private void tickEating() {
        int t = getEatTime();
        this.getNavigation().stop();

        if (eatTarget != null) {
            if (!eatTarget.isAlive() || distanceToSqr(eatTarget) > 6.0) {
                // The butt was taken or kicked away.
                eatTarget = null;
                this.entityData.set(EAT_TIME, 0);
                return;
            }
            getLookControl().setLookAt(eatTarget, 30.0F, 30.0F);
        }

        this.entityData.set(EAT_TIME, t - 1);

        if (t % 7 == 0 && level() instanceof ServerLevel server) {
            // Nibble: little crumbs and a tiny munch.
            Vec3 look = getLookAngle();
            server.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(ModItems.CIGARETTE_BUTT.get())),
                    getX() + look.x * 0.2, getY() + 0.3, getZ() + look.z * 0.2, 4, 0.04, 0.04, 0.04, 0.02);
            playSound(SoundEvents.GENERIC_EAT, 0.45F, 1.9F + random.nextFloat() * 0.2F);
        }
        if (t == 1) {
            swallow();
        }
    }

    private void swallow() {
        if (eatTarget != null && eatTarget.isAlive()) {
            ItemStack stack = eatTarget.getItem();
            if (stack.is(ModItems.CIGARETTE_BUTT.get())) {
                stack.shrink(1);
                if (stack.isEmpty()) {
                    eatTarget.discard();
                } else {
                    eatTarget.setItem(stack);
                }
            }
        }
        eatTarget = null;
        buttsEaten++;

        // Gulp, and a satisfied little burp.
        level().playSound(null, blockPosition(), SoundEvents.PLAYER_BURP, SoundSource.NEUTRAL, 0.35F, 2.0F);
        if (level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + 0.4, getZ(), 3, 0.15, 0.1, 0.15, 0.0);
            server.sendParticles(ParticleTypes.POOF, getX(), getY() + 0.25, getZ(), 2, 0.1, 0.05, 0.1, 0.01);
        }
        heal(1.0F);
    }

    // ------------------------------------------------------------ interaction

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);

        // Sneak + empty hand: pick the mouse up again.
        if (player.isSecondaryUseActive() && held.isEmpty()) {
            if (!level().isClientSide) {
                ItemStack item = new ItemStack(ModItems.GALLONE.get());
                if (!player.getInventory().add(item)) {
                    player.drop(item, false);
                }
                playSound(getAmbientSound(), 0.8F, getVoicePitch());
                discard();
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }

        // Feeding him a butt by hand.
        if (held.is(ModItems.CIGARETTE_BUTT.get())) {
            if (isEating()) {
                return InteractionResult.PASS;
            }
            if (!level().isClientSide) {
                if (!player.getAbilities().instabuild) {
                    held.shrink(1);
                }
                startEating(null);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }

        if (!level().isClientSide) {
            playSound(getAmbientSound(), 0.8F, getVoicePitch());
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    // ----------------------------------------------------------------- misc

    @Override
    protected float getStandingEyeHeight(Pose pose, EntityDimensions dimensions) {
        return dimensions.height * 0.8F;
    }

    @Override
    public float getVoicePitch() {
        return 1.8F + (random.nextFloat() - random.nextFloat()) * 0.1F;
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.RABBIT_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.RABBIT_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.RABBIT_DEATH;
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("ButtsEaten", buttsEaten);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        buttsEaten = tag.getInt("ButtsEaten");
    }
}
