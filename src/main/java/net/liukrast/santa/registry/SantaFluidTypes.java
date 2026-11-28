package net.liukrast.santa.registry;

import com.simibubi.create.AllFluids;
import net.createmod.catnip.theme.Color;
import net.liukrast.santa.Santa;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import org.joml.Vector3f;

import java.util.function.Supplier;

public class SantaFluidTypes {
    private SantaFluidTypes() {}

    private static final DeferredRegister<FluidType> REGISTER = DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, Santa.CONSTANTS.getModId());

    public static final DeferredHolder<FluidType, FluidType> CRYOLITE = register("cryolite", 0x249fde, () -> 1/8f);
    public static final DeferredHolder<FluidType, FluidType> MOLTEN_SUGAR = register("molten_sugar", 0xa51e2a, () -> 1/8f);

    private static DeferredHolder<FluidType, FluidType> register(String name, int fogColor, Supplier<Float> fogDistance) {
        return REGISTER.register(name, () -> new SolidRenderedPlaceableFluidType(
                FluidType.Properties.create()
                        .viscosity(2000)
                        .density(1400)
                        .descriptionId("fluid." + Santa.CONSTANTS.getModId() + "." + name),
                Santa.CONSTANTS.id("fluid/" + name + "_still"),
                Santa.CONSTANTS.id("fluid/" + name + "_flow"),
                fogColor, fogDistance));
    }

    public static void register(IEventBus eventBus) {
        REGISTER.register(eventBus);
    }

    private static class SolidRenderedPlaceableFluidType extends AllFluids.TintedFluidType {

        private final Vector3f fogColor;
        private final Supplier<Float> fogDistance;

        private SolidRenderedPlaceableFluidType(Properties properties, ResourceLocation stillTexture, ResourceLocation flowingTexture,
                                                int fogColor, Supplier<Float> fogDistance) {
            super(properties, stillTexture, flowingTexture);
            this.fogColor = new Color(fogColor, false).asVectorF();
            this.fogDistance = fogDistance;
        }

        @Override
        protected int getTintColor(FluidStack stack) {
            return NO_TINT;
        }

        /*
         * Removing alpha from tint prevents optifine from forcibly applying biome
         * colors to modded fluids (this workaround only works for fluids in the solid
         * render layer)
         */
        @Override
        public int getTintColor(FluidState state, BlockAndTintGetter world, BlockPos pos) {
            return 0x00ffffff;
        }

        @Override
        protected Vector3f getCustomFogColor() {
            return fogColor;
        }

        @Override
        protected float getFogDistanceModifier() {
            return fogDistance.get();
        }
    }
}
