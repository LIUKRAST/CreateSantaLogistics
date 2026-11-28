package net.liukrast.santa.client.renderer.block;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.liukrast.santa.Santa;
import net.liukrast.santa.client.model.IModel;
import net.liukrast.santa.client.model.SantaDoorModel;
import net.liukrast.santa.client.model.SantaVaultDoorModel;
import net.liukrast.santa.registry.SantaBlocks;
import net.liukrast.santa.world.level.block.SantaDoorBlock;
import net.liukrast.santa.world.level.block.entity.SantaDoorBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import org.lwjgl.system.NonnullDefault;

import java.util.Map;

@NonnullDefault
public class SantaDoorBlockEntityRenderer implements BlockEntityRenderer<SantaDoorBlockEntity> {
    private static final Map<Block, IModel> MODEL_MAP = Map.of(
            SantaBlocks.SANTA_DOOR.get(), new SantaDoorModel(),
            SantaBlocks.SANTA_VAULT_DOOR.get(), new SantaVaultDoorModel()
    );


    public SantaDoorBlockEntityRenderer(BlockEntityRendererProvider.Context ignored) {}

    @Override
    public void render(SantaDoorBlockEntity blockEntity, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        var model = MODEL_MAP.get(blockEntity.getBlockState().getBlock());
        if(model == null) {
            Santa.CONSTANTS.getLogger().error("Unable to locate renderer for {}", blockEntity.getBlockState());
            return;
        }
        var facing = blockEntity.getBlockState().getValue(SantaDoorBlock.FACING);
        poseStack.scale(-1, -1, 1);
        poseStack.translate(facing.getStepZ() == 0 ? -0.5 : facing.getStepZ() < 0 ? -1 : 0, -1.5, facing.getStepX() == 0 ? 0.5 : facing.getStepX() > 0 ? 1 : 0);
        poseStack.mulPose(Axis.YP.rotationDegrees(180 + facing.toYRot()));
        poseStack.translate(0.5, 0, 0);
        boolean flag = blockEntity.getBlockState().getValue(SantaDoorBlock.OPEN);

        long gameTime = blockEntity.getLevel() == null ? 0 : blockEntity.getLevel().getGameTime();
        int animDuration = 100;
        if(blockEntity.lastStateTime < 0) {
            blockEntity.lastState = flag;
            blockEntity.lastStateTime = 0;
        }
        if(blockEntity.lastState != flag) {
            blockEntity.lastStateTime = gameTime- animDuration + (Mth.clamp(gameTime - blockEntity.lastStateTime, 0, animDuration));
            blockEntity.lastState = flag;
        }
        float xProgress = Mth.clamp(Mth.clamp(gameTime - blockEntity.lastStateTime, 0, animDuration) + partialTick, 0, animDuration)/animDuration;
        float progress = (flag ? 1-Mth.cos(xProgress*Mth.PI) : 1+Mth.cos(xProgress*Mth.PI)) /2f;
        model.setupAnim(blockEntity, partialTick, progress);
        model.render(poseStack, model.getConsumer(blockEntity, bufferSource), packedLight, packedOverlay);
    }

    @Override
    public AABB getRenderBoundingBox(SantaDoorBlockEntity blockEntity) {
        var model = MODEL_MAP.get(blockEntity.getBlockState().getBlock());
        var state = blockEntity.getBlockState();
        var dir = state.getValue(SantaDoorBlock.FACING);
        return model.getRenderBound(BlockEntityRenderer.super.getRenderBoundingBox(blockEntity), blockEntity, state, dir);
    }
}
