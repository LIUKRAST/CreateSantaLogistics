package net.liukrast.santa.registry;

import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.logistics.box.PackageStyles;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.liukrast.santa.Santa;
import net.minecraft.resources.ResourceLocation;

public class SantaPartialModels {
    private SantaPartialModels() {}

    public static final PartialModel FROSTBURN_CORE = PartialModel.of(Santa.CONSTANTS.id("block/frostburn_engine/core"));
    public static final PartialModel FROSTBURN_CORE_RING = PartialModel.of(Santa.CONSTANTS.id("block/frostburn_engine/core_ring"));
    public static final PartialModel FROSTBURN_COG_SECTION_A = PartialModel.of(Santa.CONSTANTS.id("block/frostburn_engine/cog_section_a"));

    static {
        for(PackageStyles.PackageStyle style : SantaPackages.PRESENTS) {
            ResourceLocation key = Santa.CONSTANTS.id(style.type() + "_present");
            PartialModel model = PartialModel.of(Santa.CONSTANTS.id("item/" + key.getPath()));
            AllPartialModels.PACKAGES.put(key, model);
            if (!style.rare())
                AllPartialModels.PACKAGES_TO_HIDE_AS.add(model);
            AllPartialModels.PACKAGE_RIGGING.put(key, PartialModel.of(style.getRiggingModel()));
        }
    }

    public static void init() {}
}
