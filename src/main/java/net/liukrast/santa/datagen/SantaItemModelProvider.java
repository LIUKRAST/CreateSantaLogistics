package net.liukrast.santa.datagen;

import net.liukrast.santa.Santa;
import net.liukrast.santa.registry.SantaBlocks;
import net.liukrast.santa.registry.SantaItems;
import net.liukrast.santa.world.item.PresentItem;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.client.model.generators.ItemModelProvider;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import net.neoforged.neoforge.registries.DeferredItem;

import java.util.Objects;

public class SantaItemModelProvider extends ItemModelProvider {
    public SantaItemModelProvider(PackOutput output, ExistingFileHelper existingFileHelper) {
        super(output, Santa.CONSTANTS.getModId(), existingFileHelper);
    }

    @Override
    protected void registerModels() {
        basicItem(SantaItems.CRYOLITE_BUCKET.get());
        basicItem(SantaItems.MOLTEN_SUGAR_BUCKET.get());
        basicItem(SantaBlocks.SANTA_DOOR.asItem());
        simpleBlockItem(SantaBlocks.SANTA_DOCK.get());
        simpleBlockItem(SantaBlocks.ELF_CHARGE_STATION.get());
        Santa.CONSTANTS.getElements(BuiltInRegistries.ITEM).filter(i -> i instanceof SpawnEggItem).forEach(this::spawnEggItem);
        for(DeferredItem<PresentItem> box : SantaItems.PRESENTS) {
            getBuilder(box.getId().toString())
                    .parent(new ModelFile.ExistingModelFile(Santa.CONSTANTS.id("item/template_present"), existingFileHelper))
                    .texture("texture", Santa.CONSTANTS.id("item/" + box.getId().getPath()));
        }
        basicItem(SantaBlocks.CHRISTMAS_TREE.asItem());

        panelBlockItem(SantaBlocks.CRYOLITE_CLUSTER.get());
        panelBlockItem(SantaBlocks.LARGE_CRYOLITE_BUD.get());
        panelBlockItem(SantaBlocks.MEDIUM_CRYOLITE_BUD.get());
        panelBlockItem(SantaBlocks.SMALL_CRYOLITE_BUD.get());
        basicItem(SantaItems.CRYOLITE_SHARD.get());
        basicItem(SantaItems.CRYOLITE_POWDER.get());
        basicItem(SantaItems.CANDY_CANE.get());
        basicItem(SantaItems.SANTA_KEY.get());
        basicItem(SantaBlocks.SANTA_VAULT_DOOR.asItem());
    }

    private void panelBlockItem(Block block) {
        ResourceLocation item = Objects.requireNonNull(BuiltInRegistries.BLOCK.getKey(block));
        getBuilder(item.toString())
                .parent(new ModelFile.UncheckedModelFile("item/generated"))
                .texture("layer0", ResourceLocation.fromNamespaceAndPath(item.getNamespace(), "block/" + item.getPath()));
    }
}
