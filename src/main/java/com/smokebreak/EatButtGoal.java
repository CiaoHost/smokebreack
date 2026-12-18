package com.smokebreak;

import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;

/**
 * Finds the closest cigarette butt lying on the ground, runs to it and eats it.
 */
public class EatButtGoal extends Goal {
    private static final double SEARCH_RADIUS = 20.0;
    private static final double GIVE_UP_DISTANCE_SQR = 28.0 * 28.0;
    private static final int GIVE_UP_TICKS = 20 * 25;

    private final GalloneEntity mouse;
    @Nullable
    private ItemEntity target;
    private int repathDelay;
    private int ticksChasing;

    public EatButtGoal(GalloneEntity mouse) {
        this.mouse = mouse;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (mouse.isEating() || mouse.isPassenger()) {
            return false;
        }
        target = findClosestButt();
        return target != null;
    }

    @Override
    public boolean canContinueToUse() {
        if (mouse.isEating()) {
            return true;       // let the eating animation finish
        }
        return target != null
                && target.isAlive()
                && target.getItem().is(ModItems.CIGARETTE_BUTT.get())
                && mouse.distanceToSqr(target) < GIVE_UP_DISTANCE_SQR
                && ticksChasing < GIVE_UP_TICKS;
    }

    @Override
    public void start() {
        repathDelay = 0;
        ticksChasing = 0;
        if (target != null) {
            mouse.getNavigation().moveTo(target, 1.5D);
        }
    }

    @Override
    public void stop() {
        target = null;
        if (!mouse.isEating()) {
            mouse.getNavigation().stop();
        }
    }

    @Override
    public void tick() {
        if (target == null) {
            return;
        }
        mouse.getLookControl().setLookAt(target, 30.0F, 30.0F);
        if (mouse.isEating()) {
            return;
        }
        ticksChasing++;

        if (mouse.distanceToSqr(target) < 1.5) {
            mouse.startEating(target);
            return;
        }
        if (--repathDelay <= 0) {
            repathDelay = 10;
            mouse.getNavigation().moveTo(target, 1.5D);
        }
    }

    @Nullable
    private ItemEntity findClosestButt() {
        List<ItemEntity> butts = mouse.level().getEntitiesOfClass(ItemEntity.class,
                mouse.getBoundingBox().inflate(SEARCH_RADIUS, 6.0, SEARCH_RADIUS),
                item -> item.isAlive() && item.getItem().is(ModItems.CIGARETTE_BUTT.get()));
        return butts.stream()
                .min(Comparator.comparingDouble(mouse::distanceToSqr))
                .orElse(null);
    }
}
