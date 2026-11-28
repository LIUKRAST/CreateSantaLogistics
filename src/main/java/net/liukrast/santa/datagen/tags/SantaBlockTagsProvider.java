package net.liukrast.santa.datagen.tags;

import com.simibubi.create.AllTags;
import net.liukrast.deployer.lib.registry.DeployerTags;
import net.liukrast.santa.SantaConstants;
import net.liukrast.santa.registry.SantaBlocks;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.tags.BlockTags;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.data.BlockTagsProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.system.NonnullDefault;

import java.util.concurrent.CompletableFuture;

@NonnullDefault
public class SantaBlockTagsProvider extends BlockTagsProvider {
    public SantaBlockTagsProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookupProvider, @Nullable ExistingFileHelper existingFileHelper) {
        super(output, lookupProvider, SantaConstants.MOD_ID, existingFileHelper);
    }

    @Override
    protected void addTags(HolderLookup.Provider provider) {
        var axe = tag(BlockTags.MINEABLE_WITH_AXE);
        var pick = tag(BlockTags.MINEABLE_WITH_PICKAXE);
        axe.add(SantaBlocks.SANTA_DOOR.get());
        axe.add(SantaBlocks.CHRISTMAS_TREE.get());
        pick.add(SantaBlocks.SANTA_DOCK.get());
        pick.add(SantaBlocks.ELF_CHARGE_STATION.get());
        pick.add(SantaBlocks.CRYOLITE_BLOCK.get());
        pick.add(SantaBlocks.BUDDING_CRYOLITE.get());
        pick.add(SantaBlocks.CRYOLITE_CLUSTER.get());
        pick.add(SantaBlocks.LARGE_CRYOLITE_BUD.get());
        pick.add(SantaBlocks.MEDIUM_CRYOLITE_BUD.get());
        pick.add(SantaBlocks.SMALL_CRYOLITE_BUD.get());
        this.tag(BlockTags.CRYSTAL_SOUND_BLOCKS).add(SantaBlocks.CRYOLITE_BLOCK.get(), SantaBlocks.BUDDING_CRYOLITE.get());
        this.tag(BlockTags.VIBRATION_RESONATORS).add(SantaBlocks.CRYOLITE_BLOCK.get());
        tag(Tags.Blocks.BUDDING_BLOCKS).add(SantaBlocks.BUDDING_CRYOLITE.get());
        tag(Tags.Blocks.CLUSTERS).add(SantaBlocks.CRYOLITE_CLUSTER.get());
        pick.add(SantaBlocks.SANTA_VAULT_DOOR.get());
        pick.add(SantaBlocks.FROSTBURN_ENGINE.get());
        // Pipes and pumps reach the engine's fluid tank even if a server turns off Deployer's blockCapabilityFix
        tag(DeployerTags.Blocks.OVERRIDE_BLOCK_CAPABILITY_FIX).add(SantaBlocks.FROSTBURN_ENGINE.get());
        // The Frostburn Engine room in Santa's base is closed by these blocks: the vault door is the only way in
        tag(BlockTags.WITHER_IMMUNE).add(SantaBlocks.SHIELDED_STONE.get(), SantaBlocks.PRIME_CRYOLITE_BLOCK.get(), SantaBlocks.SANTA_VAULT_DOOR.get());
        tag(BlockTags.DRAGON_IMMUNE).add(SantaBlocks.SHIELDED_STONE.get(), SantaBlocks.PRIME_CRYOLITE_BLOCK.get(), SantaBlocks.SANTA_VAULT_DOOR.get());
        // Create drills and contraptions only check the base hardness, which the vault door shares with iron blocks
        tag(AllTags.AllBlockTags.NON_BREAKABLE.tag).add(SantaBlocks.SANTA_VAULT_DOOR.get());
        tag(AllTags.AllBlockTags.NON_MOVABLE.tag).add(SantaBlocks.SANTA_VAULT_DOOR.get());
    }
}
