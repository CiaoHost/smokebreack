package com.smokebreak;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * A small drivable city car.
 * <p>
 * W / S = gas and brake / reverse, A / D = steer. Right-click to get in (two seats: the first one is the driver),
 * hit it to pick it back up as a key.
 * <p>
 * The driving is simulated by the driver's own client (same idea as horses and pigs), and the server follows.
 */
public class CarEntity extends Mob {
    private static final double MAX_FORWARD = 0.50;   // blocks per tick (~10 blocks/s)
    private static final double MAX_REVERSE = 0.16;
    private static final double ACCEL = 0.020;
    private static final double BRAKE = 0.045;
    private static final float TURN_RATE = 4.2F;      // degrees per tick at full grip

    public CarEntity(EntityType<? extends CarEntity> type, Level level) {
        super(type, level);
        this.setMaxUpStep(1.0F);          // drive up slabs and stairs
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 40.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    // ------------------------------------------------------------------ seats

    @Nullable
    @Override
    public LivingEntity getControllingPassenger() {
        Entity first = getFirstPassenger();
        return first instanceof Player player ? player : null;
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return getPassengers().size() < 2;
    }

    @Override
    protected void positionRider(Entity passenger, Entity.MoveFunction callback) {
        if (!hasPassenger(passenger)) {
            return;
        }
        float yaw = getYRot() * Mth.DEG_TO_RAD;
        Vec3 forward = new Vec3(-Mth.sin(yaw), 0.0, Mth.cos(yaw));
        Vec3 right = new Vec3(-Mth.cos(yaw), 0.0, -Mth.sin(yaw));

        boolean driver = getPassengers().indexOf(passenger) == 0;
        double side = driver ? -0.47 : 0.47;       // driver sits on the left, on the front seat
        Vec3 pos = position().add(right.scale(side)).add(forward.scale(0.25));
        callback.accept(passenger, pos.x, getY() + 0.54 + passenger.getMyRidingOffset(), pos.z);
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (player.isSecondaryUseActive()) {
            return InteractionResult.PASS;
        }
        if (!level().isClientSide) {
            if (player.startRiding(this)) {
                level().playSound(null, blockPosition(), SoundEvents.IRON_DOOR_CLOSE,
                        SoundSource.NEUTRAL, 0.6F, 1.4F);
            }
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    // ---------------------------------------------------------------- driving

    @Override
    public void travel(Vec3 input) {
        LivingEntity driver = getControllingPassenger();

        if (!isAlive() || driver == null) {
            // Nobody at the wheel: let it coast to a stop under normal physics.
            setDeltaMovement(getDeltaMovement().multiply(0.85, 1.0, 0.85));
            super.travel(Vec3.ZERO);
            return;
        }

        if (isControlledByLocalInstance()) {
            float throttle = driver.zza;
            float steer = driver.xxa;

            Vec3 vel = getDeltaMovement();
            float yawRad = getYRot() * Mth.DEG_TO_RAD;
            Vec3 forward = new Vec3(-Mth.sin(yawRad), 0.0, Mth.cos(yawRad));
            double speed = vel.x * forward.x + vel.z * forward.z;

            if (throttle > 0) {
                speed += ACCEL * throttle;
            } else if (throttle < 0) {
                speed += (speed > 0 ? BRAKE : ACCEL * 0.7) * throttle;   // brake first, then reverse
            } else {
                speed *= onGround() ? 0.95 : 0.995;                      // engine braking
                if (Math.abs(speed) < 0.004) {
                    speed = 0.0;
                }
            }
            if (isInWater()) {
                speed *= 0.6;
            }
            speed = Mth.clamp(speed, -MAX_REVERSE, MAX_FORWARD);

            // Steering only works while rolling, and flips in reverse like a real car.
            float grip = Mth.clamp((float) Math.abs(speed) / 0.15F, 0.0F, 1.0F) * (speed >= 0 ? 1.0F : -1.0F);
            float yaw = getYRot() - steer * TURN_RATE * grip;
            setYRot(yaw);
            setXRot(0.0F);
            yBodyRot = yaw;
            yHeadRot = yaw;

            float newRad = yaw * Mth.DEG_TO_RAD;
            Vec3 heading = new Vec3(-Mth.sin(newRad), 0.0, Mth.cos(newRad));

            double vy = vel.y;
            if (isInWater()) {
                vy = vy * 0.8 - 0.005;
            } else {
                vy = (vy - 0.08) * 0.98;
            }
            setDeltaMovement(heading.x * speed, vy, heading.z * speed);
            move(MoverType.SELF, getDeltaMovement());
        } else {
            // The driver's client is in charge; the server just follows its position updates.
            setDeltaMovement(Vec3.ZERO);
        }

        calculateEntityAnimation(false);
        tryCheckInsideBlocks();
    }

    @Override
    public void tick() {
        super.tick();

        if (level().isClientSide || getControllingPassenger() == null) {
            return;
        }
        // The server does not simulate the driving, so measure how fast the car actually moved.
        double dx = getX() - xo;
        double dz = getZ() - zo;
        double speed = Math.sqrt(dx * dx + dz * dz);

        if (speed > 0.04 && tickCount % 6 == 0) {
            level().playSound(null, blockPosition(), SoundEvents.PISTON_CONTRACT, SoundSource.NEUTRAL,
                    0.25F, (float) Mth.clamp(0.5 + speed * 1.6, 0.5, 1.4));
        }
        if (speed > 0.02 && tickCount % 4 == 0 && level() instanceof ServerLevel server) {
            float yawRad = getYRot() * Mth.DEG_TO_RAD;
            double bx = getX() + Mth.sin(yawRad) * 1.3;      // behind the car
            double bz = getZ() - Mth.cos(yawRad) * 1.3;
            server.sendParticles(ParticleTypes.SMOKE, bx, getY() + 0.3, bz, 1, 0.05, 0.02, 0.05, 0.005);
        }
    }

    // ----------------------------------------------------------------- misc

    /** Hitting the car folds it back into a key. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (isInvulnerableTo(source)) {
            return false;
        }
        if (source.getEntity() instanceof Player) {
            if (!level().isClientSide) {
                ejectPassengers();
                spawnAtLocation(new ItemStack(ModItems.CAR_KEY.get()));
                discard();
            }
            return true;
        }
        if (source.is(DamageTypes.FELL_OUT_OF_WORLD)) {
            return super.hurt(source, amount);
        }
        return false;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }
}
