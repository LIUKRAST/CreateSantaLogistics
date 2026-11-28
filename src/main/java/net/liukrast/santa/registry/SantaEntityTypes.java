package net.liukrast.santa.registry;

import net.liukrast.santa.Santa;
import net.liukrast.santa.client.model.RoboElfModel;
import net.liukrast.santa.client.model.SantaClausModel;
import net.liukrast.santa.client.renderer.entity.RoboElfRenderer;
import net.liukrast.santa.client.renderer.entity.SantaClausRenderer;
import net.liukrast.santa.world.entity.RoboElf;
import net.liukrast.santa.world.entity.SantaClaus;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class SantaEntityTypes {
    private SantaEntityTypes() {}

    private static final DeferredRegister<EntityType<?>> REGISTER = DeferredRegister.create(BuiltInRegistries.ENTITY_TYPE, Santa.CONSTANTS.getModId());

    public static final DeferredHolder<EntityType<?>, EntityType<RoboElf>> ROBO_ELF = REGISTER.register("robo_elf", () -> EntityType.Builder.of(RoboElf::new, MobCategory.CREATURE).sized(0.8f, 1f).build("robo_elf"));
    public static final DeferredHolder<EntityType<?>, EntityType<SantaClaus>> SANTA_CLAUS = REGISTER.register("santa_claus", () -> EntityType.Builder.of(SantaClaus::new, MobCategory.CREATURE).sized(2, 2.8f).build("santa_claus"));

    public static void register(IEventBus eventBus) {
        REGISTER.register(eventBus);
    }

    @OnlyIn(Dist.CLIENT)
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ROBO_ELF.get(), RoboElfRenderer::new);
        event.registerEntityRenderer(SANTA_CLAUS.get(), SantaClausRenderer::new);
    }

    @OnlyIn(Dist.CLIENT)
    public static void registerLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(RoboElfModel.LAYER_LOCATION, RoboElfModel::createBodyLayer);
        event.registerLayerDefinition(SantaClausModel.LAYER_LOCATION, SantaClausModel::createBodyLayer);
    }

    public static void entityAttributeCreation(EntityAttributeCreationEvent event) {
        event.put(ROBO_ELF.get(), RoboElf.createRoboElfAttributes().build());
        event.put(SANTA_CLAUS.get(), SantaClaus.createSantaAttributes().build());
    }
}
