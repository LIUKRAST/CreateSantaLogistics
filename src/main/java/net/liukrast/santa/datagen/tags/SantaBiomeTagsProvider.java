package net.liukrast.santa.datagen.tags;

import net.liukrast.santa.Santa;
import net.liukrast.santa.registry.SantaTags;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.BiomeTagsProvider;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.biome.Biomes;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.system.NonnullDefault;

import java.util.concurrent.CompletableFuture;

@NonnullDefault
public class SantaBiomeTagsProvider extends BiomeTagsProvider {
    public SantaBiomeTagsProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookupProvider, @Nullable ExistingFileHelper existingFileHelper) {
        super(output, lookupProvider, Santa.CONSTANTS.getModId(), existingFileHelper);
    }

    @Override
    protected void addTags(HolderLookup.Provider provider) {
        tag(SantaTags.Biomes.SPAWNS_ROBO_ELF)
                .addTag(Tags.Biomes.IS_SNOWY)
                .addTag(Tags.Biomes.IS_ICY)
                .add(Biomes.FROZEN_RIVER)
                .remove(Tags.Biomes.IS_OCEAN)
                .remove(BiomeTags.IS_OCEAN)
                .remove(BiomeTags.IS_DEEP_OCEAN);
    }
}
