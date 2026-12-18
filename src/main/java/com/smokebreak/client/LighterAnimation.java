package com.smokebreak.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.smokebreak.CigaretteItem;
import com.smokebreak.ModItems;
import com.smokebreak.SmokeBreak;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Draws the lighter in the player's free hand while a cigarette/joint is being lit.
 * <p>
 * The lighter comes up from below, the lid opens, the flame appears, it is held to the tip, the flame goes out,
 * the lid closes and the lighter goes down again. The three looks of the lighter (closed / open / flame) are
 * item model overrides driven by the "anim" tag on the stack, see {@link ClientSetup}.
 * <p>
 * If the lighter does not line up with the cigarette tip on your screen, tweak the TARGET_* constants.
 */
@Mod.EventBusSubscriber(modid = SmokeBreak.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class LighterAnimation {
    // Where the lighter ends up (camera space, for a right-handed cigarette; mirrored for left-handed).
    private static final float TARGET_X = 0.02F;
    private static final float TARGET_Y = -0.27F;
    private static final float TARGET_Z = -0.55F;
    // Where it starts: low and off to the side, out of view.
    private static final float START_X = 0.62F;
    private static final float START_Y = -1.05F;
    private static final float START_Z = -0.70F;

    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        if (event.getHand() != InteractionHand.MAIN_HAND) {
            return;                                   // once per frame is enough
        }
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || !player.isUsingItem()
                || !(player.getUseItem().getItem() instanceof CigaretteItem)) {
            return;
        }

        float t = SmokeAnimState.usedTicks(player, event.getPartialTick());

        // Which hand holds the cigarette? The lighter is in the other one.
        HumanoidArm cigArm = player.getUsedItemHand() == InteractionHand.MAIN_HAND
                ? player.getMainArm() : player.getMainArm().getOpposite();
        int sc = cigArm == HumanoidArm.RIGHT ? 1 : -1;
        int sl = -sc;

        float rise = ease(Mth.clamp(t / 10.0F, 0.0F, 1.0F));
        float lower = ease(Mth.clamp((t - 36.0F) / 4.0F, 0.0F, 1.0F));
        float pos = rise * (1.0F - lower);

        float x = Mth.lerp(pos, sl * START_X, sc * TARGET_X);
        float y = Mth.lerp(pos, START_Y, TARGET_Y);
        float z = Mth.lerp(pos, START_Z, TARGET_Z);
        // Small hand tremor while the flame is on.
        float flameOn = t >= CigaretteItem.T_FLAME_ON && t < CigaretteItem.T_FLAME_OFF ? 1.0F : 0.0F;
        x += Mth.sin(t * 0.9F) * 0.003F * flameOn;
        y += Mth.cos(t * 0.7F) * 0.003F * flameOn;

        int anim = 0;
        if (t >= CigaretteItem.T_LID_OPEN && t < CigaretteItem.T_LID_CLOSE) {
            anim = 1;
        }
        if (t >= CigaretteItem.T_FLAME_ON && t < CigaretteItem.T_FLAME_OFF) {
            anim = 2;
        }

        ItemStack lighter = new ItemStack(ModItems.LIGHTER.get());
        lighter.getOrCreateTag().putInt("anim", anim);

        PoseStack ps = event.getPoseStack();
        ps.pushPose();
        ps.translate(x, y, z);
        ps.mulPose(Axis.YP.rotationDegrees(sl * 18.0F * pos));
        ps.mulPose(Axis.ZP.rotationDegrees(sl * -12.0F * pos));
        ps.mulPose(Axis.XP.rotationDegrees(-15.0F * pos));
        ps.scale(0.9F, 0.9F, 0.9F);

        boolean leftHand = sl < 0;
        mc.getItemRenderer().renderStatic(player, lighter,
                leftHand ? ItemDisplayContext.FIRST_PERSON_LEFT_HAND : ItemDisplayContext.FIRST_PERSON_RIGHT_HAND,
                leftHand, ps, event.getMultiBufferSource(), player.level(),
                event.getPackedLight(), OverlayTexture.NO_OVERLAY, 0);
        ps.popPose();
    }

    private static float ease(float x) {
        return x * x * (3.0F - 2.0F * x);
    }
}
