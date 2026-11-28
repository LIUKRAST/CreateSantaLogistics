package net.liukrast.santa.datagen.recipe;

import com.simibubi.create.api.data.recipe.CrushingRecipeGen;
import net.liukrast.santa.Santa;
import net.liukrast.santa.registry.SantaBlocks;
import net.liukrast.santa.registry.SantaItems;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;

import java.util.concurrent.CompletableFuture;

public class SantaCrushingRecipeGen extends CrushingRecipeGen {

    public SantaCrushingRecipeGen(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries, Santa.CONSTANTS.getModId());

        create(() -> SantaBlocks.CRYOLITE_BLOCK, b -> b.duration(150)
                .output(SantaItems.CRYOLITE_SHARD, 3)
                .output(.5f, SantaItems.CRYOLITE_SHARD));
        create(() -> SantaBlocks.CRYOLITE_CLUSTER, b -> b.duration(150)
                .output(SantaItems.CRYOLITE_SHARD, 7)
                .output(.5f, SantaItems.CRYOLITE_SHARD));
    }
}
