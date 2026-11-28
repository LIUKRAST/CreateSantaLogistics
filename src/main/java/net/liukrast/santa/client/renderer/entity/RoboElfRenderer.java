package net.liukrast.santa.client.renderer.entity;

import net.liukrast.santa.Santa;
import net.liukrast.santa.client.model.RoboElfModel;
import net.liukrast.santa.world.entity.RoboElf;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import org.lwjgl.system.NonnullDefault;

@NonnullDefault
public class RoboElfRenderer extends MobRenderer<RoboElf, RoboElfModel> {
    private static final ResourceLocation TEXTURE = Santa.CONSTANTS.id("textures/entity/robo_elf.png");
    private static final ResourceLocation TEXTURE_EXPOSED = Santa.CONSTANTS.id("textures/entity/exposed_robo_elf.png");
    private static final ResourceLocation TEXTURE_WEATHERED = Santa.CONSTANTS.id("textures/entity/weathered_robo_elf.png");
    private static final ResourceLocation TEXTURE_OXIDIZED = Santa.CONSTANTS.id("textures/entity/oxidized_robo_elf.png");

    public RoboElfRenderer(EntityRendererProvider.Context context) {
        super(context, new RoboElfModel(context.bakeLayer(RoboElfModel.LAYER_LOCATION)), 0.5f);
        addLayer(new ElfItemInHandLayer(this, context.getItemInHandRenderer()));
    }

    @Override
    public ResourceLocation getTextureLocation(RoboElf entity) {
        return switch (entity.getOxidation()) {
            case CLEAN -> TEXTURE;
            case EXPOSED -> TEXTURE_EXPOSED;
            case WEATHERED -> TEXTURE_WEATHERED;
            case OXIDIZED -> TEXTURE_OXIDIZED;
        };
    }
}
