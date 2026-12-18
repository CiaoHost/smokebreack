package com.smokebreak.client;

import com.smokebreak.GalloneEntity;
import com.smokebreak.SmokeBreak;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.util.Mth;

/**
 * GENERATED geometry by tools/gen_v2.py, hand-written animation.
 * Walking: scurrying legs, swaying tail. Eating: sits up on its hind legs, paws to the mouth, nibbles.
 */
public class GalloneModel extends EntityModel<GalloneEntity> {
    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(new ResourceLocation(SmokeBreak.MODID, "gallone"), "main");

    private final ModelPart root;
    private final ModelPart upper;
    private final ModelPart head;
    private final ModelPart earL;
    private final ModelPart earR;
    private final ModelPart whiskerL;
    private final ModelPart whiskerR;
    private final ModelPart tail1;
    private final ModelPart tail2;
    private final ModelPart tail3;
    private final ModelPart legFL;
    private final ModelPart legFR;
    private final ModelPart legHL;
    private final ModelPart legHR;

    public GalloneModel(ModelPart root) {
        this.root = root;
        this.upper = root.getChild("upper");
        this.head = upper.getChild("head");
        this.earL = head.getChild("earL");
        this.earR = head.getChild("earR");
        this.whiskerL = head.getChild("whiskerL");
        this.whiskerR = head.getChild("whiskerR");
        this.tail1 = upper.getChild("tail1");
        this.tail2 = tail1.getChild("tail2");
        this.tail3 = tail2.getChild("tail3");
        this.legFL = upper.getChild("legFL");
        this.legFR = upper.getChild("legFR");
        this.legHL = root.getChild("legHL");
        this.legHR = root.getChild("legHR");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_upper = root.addOrReplaceChild("upper", CubeListBuilder.create().texOffs(0, 0).addBox(-3.0F, -3.0F, -9.0F, 6.0F, 5.0F, 10.0F), PartPose.offset(0.0F, 20.0F, 3.0F));
        PartDefinition p_head = p_upper.addOrReplaceChild("head", CubeListBuilder.create().texOffs(32, 0).addBox(-2.5F, -2.5F, -5.0F, 5.0F, 5.0F, 5.0F).texOffs(52, 0).addBox(-1.5F, -0.5F, -7.0F, 3.0F, 2.0F, 2.0F), PartPose.offset(0.0F, -0.5F, -9.0F));
        PartDefinition p_earL = p_head.addOrReplaceChild("earL", CubeListBuilder.create().texOffs(0, 15).addBox(-3.0F, -3.0F, -0.5F, 3.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(-2.5F, -2.5F, -2.0F, 0.0F, 0.2F, -0.2F));
        PartDefinition p_earR = p_head.addOrReplaceChild("earR", CubeListBuilder.create().texOffs(8, 15).addBox(0.0F, -3.0F, -0.5F, 3.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(2.5F, -2.5F, -2.0F, 0.0F, -0.2F, 0.2F));
        PartDefinition p_whiskerL = p_head.addOrReplaceChild("whiskerL", CubeListBuilder.create().texOffs(16, 15).addBox(-4.0F, 0.0F, -0.5F, 4.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(-1.5F, 0.5F, -6.0F, 0.0F, 0.15F, 0.0F));
        PartDefinition p_whiskerR = p_head.addOrReplaceChild("whiskerR", CubeListBuilder.create().texOffs(26, 15).addBox(0.0F, 0.0F, -0.5F, 4.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(1.5F, 0.5F, -6.0F, 0.0F, -0.15F, 0.0F));
        PartDefinition p_tail1 = p_upper.addOrReplaceChild("tail1", CubeListBuilder.create().texOffs(36, 15).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 5.0F), PartPose.offset(0.0F, -0.5F, 1.0F));
        PartDefinition p_tail2 = p_tail1.addOrReplaceChild("tail2", CubeListBuilder.create().texOffs(48, 15).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 5.0F), PartPose.offset(0.0F, 0.0F, 5.0F));
        PartDefinition p_tail3 = p_tail2.addOrReplaceChild("tail3", CubeListBuilder.create().texOffs(0, 21).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 4.0F), PartPose.offset(0.0F, 0.0F, 5.0F));
        PartDefinition p_legFL = p_upper.addOrReplaceChild("legFL", CubeListBuilder.create().texOffs(10, 21).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 2.0F, 2.0F), PartPose.offset(-2.0F, 2.0F, -7.0F));
        PartDefinition p_legFR = p_upper.addOrReplaceChild("legFR", CubeListBuilder.create().texOffs(18, 21).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 2.0F, 2.0F), PartPose.offset(2.0F, 2.0F, -7.0F));
        PartDefinition p_legHL = root.addOrReplaceChild("legHL", CubeListBuilder.create().texOffs(26, 21).addBox(-1.0F, 0.0F, -2.0F, 2.0F, 2.0F, 3.0F), PartPose.offset(-2.5F, 22.0F, 2.0F));
        PartDefinition p_legHR = root.addOrReplaceChild("legHR", CubeListBuilder.create().texOffs(36, 21).addBox(-1.0F, 0.0F, -2.0F, 2.0F, 2.0F, 3.0F), PartPose.offset(2.5F, 22.0F, 2.0F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(GalloneEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks,
                          float netHeadYaw, float headPitch) {
        float partial = ageInTicks - entity.tickCount;
        float eat = entity.getEatBlend(partial);
        float swing = limbSwing * 1.6F;
        float amt = Math.min(limbSwingAmount * 1.4F, 1.0F);

        // Scurrying: diagonal pairs of legs, with a little bounce in the body.
        legHL.xRot = Mth.cos(swing) * 1.3F * amt;
        legHR.xRot = Mth.cos(swing + Mth.PI) * 1.3F * amt;
        legFL.xRot = Mth.cos(swing + Mth.PI) * 1.1F * amt;
        legFR.xRot = Mth.cos(swing) * 1.1F * amt;
        upper.xRot = Mth.sin(swing * 2.0F) * 0.05F * amt;
        upper.y = 20.0F - Math.abs(Mth.sin(swing)) * 0.5F * amt;

        // Head follows where it looks, with a constant little nose twitch.
        float twitch = Mth.sin(ageInTicks * 2.3F) * 0.05F;
        head.xRot = headPitch * Mth.DEG_TO_RAD + twitch;
        head.yRot = Mth.clamp(netHeadYaw, -40.0F, 40.0F) * Mth.DEG_TO_RAD;

        // Eating: sit up, paws in front of the mouth, nibble nibble.
        if (eat > 0.001F) {
            float nibble = Mth.sin(ageInTicks * 1.9F);
            upper.xRot = Mth.lerp(eat, upper.xRot, -0.95F);
            upper.y = Mth.lerp(eat, upper.y, 20.5F);
            head.xRot = Mth.lerp(eat, head.xRot, 0.75F + nibble * 0.16F);
            head.yRot = Mth.lerp(eat, head.yRot, 0.0F);
            legFL.xRot = Mth.lerp(eat, legFL.xRot, -1.15F + Mth.sin(ageInTicks * 1.9F + 1.0F) * 0.12F);
            legFR.xRot = Mth.lerp(eat, legFR.xRot, -1.15F + Mth.sin(ageInTicks * 1.9F + 2.2F) * 0.12F);
            legHL.xRot = Mth.lerp(eat, legHL.xRot, -0.5F);
            legHR.xRot = Mth.lerp(eat, legHR.xRot, -0.5F);
        }

        // Ears and whiskers twitch, the tail swishes.
        earL.zRot = -0.2F + Mth.sin(ageInTicks * 0.33F) * 0.06F;
        earR.zRot = 0.2F - Mth.sin(ageInTicks * 0.33F + 1.4F) * 0.06F;
        whiskerL.yRot = 0.15F + Mth.sin(ageInTicks * 2.3F) * 0.08F;
        whiskerR.yRot = -0.15F - Mth.sin(ageInTicks * 2.3F) * 0.08F;

        float sway = Mth.sin(ageInTicks * 0.14F) * 0.22F + Mth.cos(swing) * 0.4F * amt;
        tail1.yRot = sway;
        tail2.yRot = sway * 0.9F + Mth.sin(ageInTicks * 0.14F - 0.8F) * 0.15F;
        tail3.yRot = sway * 0.8F + Mth.sin(ageInTicks * 0.14F - 1.6F) * 0.2F;
        tail1.xRot = -0.25F + eat * 0.5F;
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight,
                               int packedOverlay, float red, float green, float blue, float alpha) {
        root.render(poseStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
    }
}
