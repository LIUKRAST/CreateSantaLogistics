package net.liukrast.santa;

import net.createmod.catnip.config.ui.BaseConfigScreen;
import net.createmod.ponder.foundation.PonderIndex;
import net.liukrast.santa.client.FrostburnEngineScrollValues;
import net.liukrast.santa.client.renderer.entity.SleighRenderer;
import net.liukrast.santa.registry.SantaBlockEntityTypes;
import net.liukrast.santa.registry.SantaEntityTypes;
import net.liukrast.santa.registry.SantaMenuTypes;
import net.liukrast.santa.registry.SantaParticleTypes;
import net.liukrast.santa.world.level.route.SantaRoute;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.level.GameRules;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;

@OnlyIn(Dist.CLIENT)
@Mod(value = "santa_logistics", dist = Dist.CLIENT)
public class SantaClient {

    public SantaClient(IEventBus eventBus, ModContainer container) {
        NeoForge.EVENT_BUS.register(this);
        eventBus.addListener(SantaEntityTypes::registerLayerDefinitions);
        eventBus.addListener(SantaEntityTypes::registerRenderers);
        eventBus.addListener(SantaBlockEntityTypes::registerRenderers);
        eventBus.addListener(SantaBlockEntityTypes::fmlClientSetup);
        container.registerExtensionPoint(IConfigScreenFactory.class, (modContainer, parent) -> new BaseConfigScreen(parent, modContainer.getModId()));
        eventBus.addListener(SantaMenuTypes::registerMenuScreens);
        eventBus.addListener(SantaParticleTypes::registerProviders);
        eventBus.addListener(this::fMLClientSetup);
    }

    @SubscribeEvent
    public void clientTick(ClientTickEvent.Pre event) {
        if(SantaRoute.synced() != null && Minecraft.getInstance().level == null) SantaRoute.setSynced(null);
    }

    @SubscribeEvent
    public void clientTickPost(ClientTickEvent.Post event) {
        FrostburnEngineScrollValues.tick();
    }

    @SubscribeEvent
    public void renderLevelStage(RenderLevelStageEvent event) {
        if(event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        var level = Minecraft.getInstance().level;
        assert level != null;
        float smooth = level.getGameRules().getRule(GameRules.RULE_DAYLIGHT).get() ? event.getPartialTick().getGameTimeDeltaPartialTick(true) : 0;
        MultiBufferSource source = Minecraft.getInstance().renderBuffers().bufferSource();
        SleighRenderer.render(level.dayTime() % 24000 + smooth, event.getPoseStack(), source, event.getCamera().getPosition());
    }

    private void fMLClientSetup(FMLClientSetupEvent event) {
        PonderIndex.addPlugin(new SantaPonderPlugin());
    }
}
