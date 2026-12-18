package com.smokebreak;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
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

/** Right-click a block to put Gallone down. Sneak + right-click on him with an empty hand to pick him up. */
public class GalloneItem extends Item {

    public GalloneItem(Item.Properties properties) {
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
        GalloneEntity mouse = ModEntities.GALLONE.get().spawn(server, stack, player, spawnPos,
                MobSpawnType.SPAWN_EGG, true, false);
        if (mouse == null) {
            return InteractionResult.FAIL;
        }

        float yaw = level.random.nextFloat() * 360.0F;
        mouse.setYRot(yaw);
        mouse.setYBodyRot(yaw);
        mouse.setYHeadRot(yaw);
        level.playSound(null, spawnPos, SoundEvents.RABBIT_AMBIENT, SoundSource.NEUTRAL, 0.8F, 1.9F);

        if (player == null || !player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.smokebreak.gallone").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.smokebreak.gallone.2").withStyle(ChatFormatting.DARK_GRAY));
    }
}
