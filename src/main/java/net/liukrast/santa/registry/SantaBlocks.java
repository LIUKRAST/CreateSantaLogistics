package net.liukrast.santa.registry;

import net.liukrast.deployer.lib.helper.CreateHelpers;
import net.liukrast.santa.world.level.block.FreezingLiquidBlock;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.block.LiquidBlock;
import com.simibubi.create.api.stress.BlockStressValues;
import com.simibubi.create.foundation.item.ItemDescription;
import com.simibubi.create.foundation.item.KineticStats;
import com.simibubi.create.foundation.item.TooltipModifier;
import net.createmod.catnip.lang.FontHelper;
import net.liukrast.santa.Santa;
import net.liukrast.santa.world.level.block.*;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Consumer;
import java.util.function.Supplier;

public class SantaBlocks {
    private SantaBlocks() {}

    private static final DeferredRegister.Blocks REGISTER = DeferredRegister.createBlocks(Santa.CONSTANTS.getModId());
    static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Santa.CONSTANTS.getModId());

    public static final DeferredBlock<ChristmasTreeBlock> CHRISTMAS_TREE = register("christmas_tree", () -> new ChristmasTreeBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.SPRUCE_PLANKS)));
    public static final DeferredBlock<SantaDockBlock> SANTA_DOCK = register("santa_dock", () -> new SantaDockBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK)));
    public static final DeferredBlock<SantaDoorBlock> SANTA_DOOR = register("santa_door", () -> new SantaDoorBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK)));
    public static final DeferredBlock<SantaDoorBlock> SANTA_VAULT_DOOR = register("santa_vault_door", () -> new SantaVaultDoorBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).pushReaction(PushReaction.BLOCK)));
    public static final DeferredBlock<ElfChargeStationBlock> ELF_CHARGE_STATION = register("elf_charge_station", () -> new ElfChargeStationBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK)), CreateHelpers.withStressImpact(2));
    public static final DeferredBlock<AmethystBlock> CRYOLITE_BLOCK = register("cryolite_block", () -> new AmethystBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.AMETHYST_BLOCK)));
    public static final DeferredBlock<BuddingAmethystBlock> BUDDING_CRYOLITE = register("budding_cryolite", () -> new BuddingCryoliteBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.BUDDING_AMETHYST)));
    public static final DeferredBlock<AmethystClusterBlock> CRYOLITE_CLUSTER = register("cryolite_cluster", () -> new AmethystClusterBlock(7,3,BlockBehaviour.Properties.ofFullCopy(Blocks.AMETHYST_CLUSTER)));
    public static final DeferredBlock<AmethystClusterBlock> LARGE_CRYOLITE_BUD = register("large_cryolite_bud", () -> new AmethystClusterBlock(5,3,BlockBehaviour.Properties.ofFullCopy(Blocks.LARGE_AMETHYST_BUD)));
    public static final DeferredBlock<AmethystClusterBlock> MEDIUM_CRYOLITE_BUD = register("medium_cryolite_bud", () -> new AmethystClusterBlock(4,3,BlockBehaviour.Properties.ofFullCopy(Blocks.MEDIUM_AMETHYST_BUD)));
    public static final DeferredBlock<AmethystClusterBlock> SMALL_CRYOLITE_BUD = register("small_cryolite_bud", () -> new AmethystClusterBlock(3,4,BlockBehaviour.Properties.ofFullCopy(Blocks.SMALL_AMETHYST_BUD)));
    public static final DeferredBlock<FrostburnEngineBlock> FROSTBURN_ENGINE = register("frostburn_engine", () -> new FrostburnEngineBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.COPPER_BLOCK).noOcclusion()), CreateHelpers.withStressCapacity(32), BlockStressValues.setGeneratorSpeed(16));
    public static final DeferredBlock<Block> SHIELDED_STONE = register("shielded_stone", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.BEDROCK)));
    public static final DeferredBlock<Block> PRIME_CRYOLITE_BLOCK = register("prime_cryolite_block", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.BEDROCK)));
    public static final DeferredBlock<ScheduleClockBlock> SCHEDULE_CLOCK = register("schedule_clock", () -> new ScheduleClockBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.SPRUCE_PLANKS)));

    public static final DeferredBlock<LiquidBlock> CRYOLITE = REGISTER.register("cryolite", () -> new FreezingLiquidBlock(SantaFluids.FLOWING_CRYOLITE.get(),
            BlockBehaviour.Properties.ofFullCopy(Blocks.WATER).noLootTable().mapColor(MapColor.COLOR_LIGHT_BLUE).lightLevel(state -> 4)));
    public static final DeferredBlock<LiquidBlock> MOLTEN_SUGAR = REGISTER.register("molten_sugar", () -> new LiquidBlock(SantaFluids.FLOWING_MOLTEN_SUGAR.get(),
            BlockBehaviour.Properties.ofFullCopy(Blocks.WATER).noLootTable().mapColor(MapColor.COLOR_RED)));

    @SafeVarargs
    private static <T extends Block> DeferredBlock<T> register(String name, Supplier<T> supplier, Consumer<Block>... applications) {
        return register(name, supplier, true, applications);
    }

    @SafeVarargs
    private static <T extends Block> DeferredBlock<T> register(String name, Supplier<T> supplier, @SuppressWarnings("SameParameterValue") boolean withItem, Consumer<Block>... applications) {
        var defBlock = REGISTER.register(name, () -> {
            var block = supplier.get();
            for (Consumer<Block> application : applications) application.accept(block);
            return block;
        });
        if(withItem) ITEMS.register(name, () -> {
            var item = new BlockItem(defBlock.get(), new Item.Properties());
            var modifier = new ItemDescription.Modifier(item, FontHelper.Palette.STANDARD_CREATE)
                    .andThen(TooltipModifier.mapNull(KineticStats.create(item)));
            TooltipModifier.REGISTRY.register(item, modifier);
            return item;
        });
        return defBlock;
    }

    public static void register(IEventBus eventBus) {
        REGISTER.register(eventBus);
        ITEMS.register(eventBus);
    }
}
