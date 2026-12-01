package net.liukrast.santa.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.liukrast.santa.Santa;
import net.liukrast.santa.world.entity.RoboElf;
import net.minecraft.client.model.ArmedModel;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import org.lwjgl.system.NonnullDefault;

@NonnullDefault
public class RoboElfModel extends EntityModel<RoboElf> implements ArmedModel {
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(Santa.CONSTANTS.id("robo_elf"), "main");
    private final ModelPart right_leg;
    private final ModelPart left_leg;
    private final ModelPart body;
    private final ModelPart hat;
    private final ModelPart hat_1;
    private final ModelPart hat_2;
    private final ModelPart hat_3;
    private final ModelPart right_arm;
    private final ModelPart left_arm;
    private final ModelPart wind;

    public RoboElfModel(ModelPart root) {
        this.right_leg = root.getChild("right_leg");
        this.left_leg = root.getChild("left_leg");
        this.body = root.getChild("body");
        this.hat = this.body.getChild("hat");
        this.hat_1 = this.hat.getChild("hat_1");
        this.hat_2 = this.hat_1.getChild("hat_2");
        this.hat_3 = this.hat_2.getChild("hat_3");
        this.right_arm = this.body.getChild("right_arm");
        this.left_arm = this.body.getChild("left_arm");
        this.wind = this.body.getChild("wind");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition meshdefinition = new MeshDefinition();
        PartDefinition partdefinition = meshdefinition.getRoot();

        partdefinition.addOrReplaceChild("right_leg", CubeListBuilder.create()
                .texOffs(32, 49).addBox(-2, -1, -2, 4, 8, 4)
                .texOffs(16, 49).addBox(-2, -1, -2, 4, 8, 4, new CubeDeformation(0.3F))
                .texOffs(48, 52).addBox(-2, 4, -6, 4, 3, 4),
                PartPose.offset(-4, 17, 0.5F)
        );

        partdefinition.addOrReplaceChild("left_leg", CubeListBuilder.create().mirror()
                .texOffs(32, 49).addBox(-2, -1, -2, 4, 8, 4)
                .texOffs(16, 49).addBox(-2, -1, -2, 4, 8, 4, new CubeDeformation(0.3F))
                .texOffs(48, 52).addBox(-2, 4, -6, 4, 3, 4),
                PartPose.offset(4, 17, 0.5F)
        );

        PartDefinition body = partdefinition.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 16).addBox(-5, -16, -5, 10, 8, 10)
                .texOffs(48, 8).addBox(-2, -13, -8, 4, 4, 4),
                PartPose.offset(0, 25, 0)
        );

        PartDefinition hat = body.addOrReplaceChild("hat", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-6, -2, -6, 12, 4, 12),
                PartPose.offset(0, -16, 0)
        );

        PartDefinition hat_1 = hat.addOrReplaceChild("hat_1", CubeListBuilder.create()
                .texOffs(0, 34).addBox(-5, -5, -5, 10, 5, 10),
                PartPose.offset(0, 0, 0)
        );

        PartDefinition hat_2 = hat_1.addOrReplaceChild("hat_2", CubeListBuilder.create()
                .texOffs(36, 0).addBox(-2, -2, -2, 7, 4, 4),
                PartPose.offset(1, -6, 0)
        );

        hat_2.addOrReplaceChild("hat_3", CubeListBuilder.create()
                .texOffs(40, 34).addBox(0, -4, -3, 6, 6, 6),
                PartPose.offset(3, -2, 0)
        );

        body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(60, 28).addBox(-2, -2, 0, 1, 11, 1)
                .texOffs(40, 28).addBox(-3, 9, -1, 3, 3, 3)
                .texOffs(30, 34).addBox(-3, -2, -1, 3, 3, 3),
                PartPose.offset(-5, -13, -1)
        );

        body.addOrReplaceChild("left_arm", CubeListBuilder.create().mirror()
                .texOffs(60, 28).addBox(1, -2, 0, 1, 11, 1)
                .texOffs(40, 28).addBox(0, 9, -1, 3, 3, 3)
                .texOffs(30, 34).addBox(0, -2, -1, 3, 3, 3),
                PartPose.offset(5, -13, -1)
        );

        body.addOrReplaceChild("wind", CubeListBuilder.create()
                .texOffs(40, 4).addBox(0, -6, 0, 0, 12, 12),
                PartPose.offset(0, -12, 5)
        );

        body.addOrReplaceChild("right_ear", CubeListBuilder.create()
                .texOffs(0, 49).addBox(-4, -5, 0, 5, 6, 0),
                PartPose.offsetAndRotation(-5, -12, -3, 0.1828F, 0.346F, 0.0475F)
        );

        body.addOrReplaceChild("left_ear", CubeListBuilder.create().mirror()
                .texOffs(0, 49).addBox(-1, -5, 0, 5, 6, 0),
                PartPose.offsetAndRotation(5, -12, -3, 0.1828F, -0.346F, -0.0475F)
        );

        return LayerDefinition.create(meshdefinition, 64, 64);
    }

    @Override
    public void setupAnim(RoboElf entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        float animTime = limbSwing*1.75f;
        boolean holding = !entity.getMainHandItem().isEmpty();
        boolean off = entity.getCharge() == 0 || !entity.getOxidation().isActive();
        body.xRot = off ? 0.5f : 0;
        body.z = off ? 5f : 0;

        right_arm.zRot = holding ? -0.1f : off ? 0.1f : 0.3f;
        right_arm.xRot = holding ? -0.7f : off ? -0.5f : -Mth.sin(animTime)*limbSwingAmount;
        right_leg.xRot = -Mth.clamp(-Mth.cos(animTime),0,1)*limbSwingAmount;
        right_leg.z = Mth.cos(animTime)*limbSwingAmount*4f+0.5f;
        right_leg.y = 17-Mth.sin(animTime)*limbSwingAmount*2f;

        left_arm.zRot = holding ? 0.1f : off ? -0.1f : -0.3f;
        left_arm.xRot = holding ? -0.7f : off ? -0.5f : Mth.sin(animTime)*limbSwingAmount;
        left_leg.xRot = -Mth.clamp(Mth.cos(animTime)*limbSwingAmount,0,1);
        left_leg.z = -Mth.cos(animTime)*limbSwingAmount*4f+0.5f;
        left_leg.y = 17+Mth.sin(animTime)*limbSwingAmount*2f;

        body.y = 25-Mth.sin(animTime*2)*limbSwingAmount;

        int st = entity.getStress();
        float size = st > 70 ? 2 : st > 40 ? 1 : 0;
        body.yRot = netHeadYaw * (float) (Math.PI / 180.0) + (off ? 0 : size*Mth.cos(ageInTicks*size)/10);
        body.zRot = off ? 0 : size*Mth.cos(ageInTicks*size)/100;
        hat.xRot = -0.2173615597F;
        hat.yRot = 0.0188652639f;
        hat.zRot = 0.0852087194f;

        hat_1.xRot = -0.0193190495f;
        hat_1.yRot = -0.2173231625f;
        hat_1.zRot = 0.0852087194f + Mth.sin(animTime*2)*0.05f;

        hat_2.yRot = -0.261799f;
        hat_2.zRot = 0.08520871941f + Mth.cos(animTime*2)*0.05f;

        hat_3.yRot = -0.3926991f;
        hat_3.zRot = 0.523599f;

        wind.zRot = entity.getCharge()/2f;
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay, int color) {
        right_leg.render(poseStack, vertexConsumer, packedLight, packedOverlay, color);
        left_leg.render(poseStack, vertexConsumer, packedLight, packedOverlay, color);
        body.render(poseStack, vertexConsumer, packedLight, packedOverlay, color);
    }

    @Override
    public void translateToHand(HumanoidArm side, PoseStack poseStack) {
        this.body.translateAndRotate(poseStack);
        poseStack.mulPose(Axis.XP.rotation(this.right_arm.xRot));
        poseStack.scale(2F, 2F, 2F);
        poseStack.translate(0.07, -0.6f, -0.3f);
    }
}
