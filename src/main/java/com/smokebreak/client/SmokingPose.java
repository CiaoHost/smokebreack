package com.smokebreak.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

/**
 * First-person animation of the smoking hand: the cigarette (joint, vape) rises to the mouth, during a drag it
 * comes a little closer and tilts, with a slight breathing sway, then it is lowered smoothly after you let go.
 */
public class SmokingPose implements IClientItemExtensions {
    public static final SmokingPose INSTANCE = new SmokingPose();

    @Override
    public boolean applyForgeHandTransform(PoseStack poseStack, LocalPlayer player, HumanoidArm arm,
                                           ItemStack stack, float partialTick, float equipProcess,
                                           float swingProcess) {
        float p = SmokeAnimState.get(partialTick);
        if (p <= 0.001F) {
            return false;                       // vanilla pose
        }
        p = p * p * (3.0F - 2.0F * p);          // smoothstep

        boolean using = player.isUsingItem() && SmokeAnimState.isSmokeItem(player.getUseItem());
        float t = using ? SmokeAnimState.usedTicks(player, partialTick) : 0.0F;
        // Extra "drag" movement after the arm is up: a bit closer to the face, head-on.
        float drag = using ? Mth.clamp((t - 6.0F) / 12.0F, 0.0F, 1.0F) : 0.0F;
        float sway = using ? Mth.sin(t * 0.18F) * 0.004F : 0.0F;

        int side = arm == HumanoidArm.RIGHT ? 1 : -1;

        // Same starting point as the vanilla item transform...
        poseStack.translate(side * 0.56F, -0.52F + equipProcess * -0.6F, -0.72F);
        // ...up to the mouth...
        poseStack.translate(side * -0.42F * p, 0.32F * p + sway, 0.22F * p);
        poseStack.mulPose(Axis.XP.rotationDegrees(-25.0F * p));
        poseStack.mulPose(Axis.YP.rotationDegrees(side * -30.0F * p));
        poseStack.mulPose(Axis.ZP.rotationDegrees(side * 20.0F * p));
        // ...and in for the drag.
        poseStack.translate(side * -0.03F * drag, 0.015F * drag, 0.05F * drag);
        poseStack.mulPose(Axis.XP.rotationDegrees(-8.0F * drag));
        return true;
    }
}
