package com.smokebreak;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Right-click a block to park the car there. */
public class CarKeyItem extends Item {

    public CarKeyItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (!(level instanceof ServerLevel server)) {
            return InteractionResult.SUCCESS;
        }

        ItemStack stack = context.getItemInHand();
        BlockPos clicked = context.getClickedPos();
        Direction face = context.getClickedFace();
        BlockState state = level.getBlockState(clicked);
        BlockPos spawnPos = state.getCollisionShape(level, clicked).isEmpty() ? clicked : clicked.relative(face);

        Player player = context.getPlayer();
        CarEntity car = ModEntities.CAR.get().spawn(server, stack, player, spawnPos,
                MobSpawnType.SPAWN_EGG, true, false);
        if (car == null) {
            return InteractionResult.FAIL;
        }

        float yaw = player != null ? player.getYRot() : 0.0F;
        car.setYRot(yaw);
        car.setYBodyRot(yaw);
        car.setYHeadRot(yaw);

        if (player == null || !player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.smokebreak.car_key.1").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.smokebreak.car_key.2").withStyle(ChatFormatting.DARK_GRAY));
    }
}
