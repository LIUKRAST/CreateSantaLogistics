package net.liukrast.santa.datagen;

import net.liukrast.santa.Santa;
import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.client.model.generators.BlockModelProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

public class SantaBlockModelProvider  extends BlockModelProvider {
    public SantaBlockModelProvider(PackOutput output, ExistingFileHelper existingFileHelper) {
        super(output, Santa.CONSTANTS.getModId(), existingFileHelper);
    }

    @Override
    protected void registerModels() {
        
    }
}
