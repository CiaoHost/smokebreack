package com.smokebreak;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * A cigarette (or butt) flicked away by a player. A lit one can start a fire on flammable blocks,
 * and it is put out by water. Whatever happens, a butt is left on the ground: don't litter!
 */
public class ThrownCigarette extends ThrowableItemProjectile {

    public ThrownCigarette(EntityType<? extends ThrownCigarette> type, Level level) {
        super(type, level);
    }

    public ThrownCigarette(Level level, LivingEntity owner) {
        super(ModEntities.THROWN_CIGARETTE.get(), owner, level);
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.CIGARETTE_BUTT.get();
    }

    private boolean isLitStack() {
        return getItem().is(ModItems.LIT_CIGARETTE.get()) || getItem().is(ModItems.LIT_JOINT.get());
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (level().isClientSide) {
            return;
        }

        boolean lit = isLitStack() && !isInWater();
        Vec3 loc = result.getLocation();

        if (lit && result.getType() == HitResult.Type.BLOCK) {
            BlockHitResult hit = (BlockHitResult) result;
            BlockPos pos = hit.getBlockPos();
            BlockPos firePos = pos.relative(hit.getDirection());
            BlockState state = level().getBlockState(pos);

            if (state.isFlammable(level(), pos, hit.getDirection())
                    && random.nextFloat() < 0.35F
                    && BaseFireBlock.canBePlacedAt(level(), firePos, hit.getDirection())) {
                level().setBlockAndUpdate(firePos, BaseFireBlock.getState(level(), firePos));
            }
        }

        if (level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.SMOKE, loc.x, loc.y, loc.z, 5, 0.05, 0.02, 0.05, 0.01);
            if (isLitStack()) {
                server.playSound(null, loc.x, loc.y, loc.z, SoundEvents.FIRE_EXTINGUISH,
                        SoundSource.BLOCKS, 0.3F, 2.0F);
            }
        }

        // The litter.
        spawnAtLocation(ModItems.CIGARETTE_BUTT.get());
        discard();
    }
}
