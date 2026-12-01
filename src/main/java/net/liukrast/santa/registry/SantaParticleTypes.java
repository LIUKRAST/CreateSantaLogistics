package net.liukrast.santa.registry;

import net.liukrast.santa.Santa;
import net.liukrast.santa.client.particle.AuroraParticle;
import net.liukrast.santa.client.particle.DeliverySparkleParticle;
import net.liukrast.santa.client.particle.HoofprintParticle;
import net.liukrast.santa.client.particle.SleighFlameParticle;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class SantaParticleTypes {
    private SantaParticleTypes() {}

    private static final DeferredRegister<ParticleType<?>> REGISTER = DeferredRegister.create(BuiltInRegistries.PARTICLE_TYPE, Santa.CONSTANTS.getModId());

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> HOOFPRINT = REGISTER.register("hoofprint", () -> new SimpleParticleType(true));
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> SLEIGH_FLAME = REGISTER.register("sleigh_flame", () -> new SimpleParticleType(true));
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> AURORA = REGISTER.register("aurora", () -> new SimpleParticleType(true));
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> DELIVERY_SPARKLE = REGISTER.register("delivery_sparkle", () -> new SimpleParticleType(true));

    public static void register(IEventBus eventBus) {
        REGISTER.register(eventBus);
    }

    @OnlyIn(Dist.CLIENT)
    public static void registerProviders(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(HOOFPRINT.get(), HoofprintParticle.Provider::new);
        event.registerSpriteSet(SLEIGH_FLAME.get(), SleighFlameParticle.Provider::new);
        event.registerSpriteSet(AURORA.get(), AuroraParticle.Provider::new);
        event.registerSpriteSet(DELIVERY_SPARKLE.get(), DeliverySparkleParticle.Provider::new);
    }
}
