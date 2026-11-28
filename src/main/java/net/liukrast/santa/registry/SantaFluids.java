package net.liukrast.santa.registry;

import net.liukrast.santa.Santa;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class SantaFluids {
    private SantaFluids() {}

    private static final DeferredRegister<Fluid> REGISTER = DeferredRegister.create(BuiltInRegistries.FLUID, Santa.CONSTANTS.getModId());

    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> CRYOLITE = REGISTER.register("cryolite", () -> new BaseFlowingFluid.Source(cryolite()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_CRYOLITE = REGISTER.register("flowing_cryolite", () -> new BaseFlowingFluid.Flowing(cryolite()));

    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> MOLTEN_SUGAR = REGISTER.register("molten_sugar", () -> new BaseFlowingFluid.Source(moltenSugar()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_MOLTEN_SUGAR = REGISTER.register("flowing_molten_sugar", () -> new BaseFlowingFluid.Flowing(moltenSugar()));

    private static BaseFlowingFluid.Properties cryolite() {
        return new BaseFlowingFluid.Properties(SantaFluidTypes.CRYOLITE, CRYOLITE, FLOWING_CRYOLITE)
                .block(SantaBlocks.CRYOLITE)
                .bucket(SantaItems.CRYOLITE_BUCKET)
                .levelDecreasePerBlock(2).tickRate(25).slopeFindDistance(3).explosionResistance(300f);
    }

    private static BaseFlowingFluid.Properties moltenSugar() {
        return new BaseFlowingFluid.Properties(SantaFluidTypes.MOLTEN_SUGAR, MOLTEN_SUGAR, FLOWING_MOLTEN_SUGAR)
                .block(SantaBlocks.MOLTEN_SUGAR)
                .bucket(SantaItems.MOLTEN_SUGAR_BUCKET)
                .levelDecreasePerBlock(2).tickRate(25).slopeFindDistance(3).explosionResistance(300f);
    }

    public static void register(IEventBus eventBus) {
        REGISTER.register(eventBus);
    }
}
