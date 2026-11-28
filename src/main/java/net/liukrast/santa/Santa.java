package net.liukrast.santa;

import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.resources.ResourceKey;
import com.simibubi.create.foundation.data.CreateRegistrate;
import net.liukrast.deployer.lib.helper.Constants;
import com.simibubi.create.content.kinetics.waterwheel.WaterWheelBlockEntity;
import com.simibubi.create.content.logistics.box.PackageItem;
import net.liukrast.santa.datagen.*;
import net.liukrast.santa.datagen.loot.SantaBlockLootSubProvider;
import net.liukrast.santa.datagen.loot.SantaEntityLootSubProvider;
import net.liukrast.santa.datagen.recipe.*;
import net.liukrast.santa.datagen.tags.SantaBlockTagsProvider;
import net.liukrast.santa.datagen.tags.SantaItemTagsProvider;
import net.liukrast.santa.network.protocol.game.SantaPositionUpdatePacket;
import net.liukrast.santa.registry.*;
import net.liukrast.santa.world.SantaContainer;
import net.liukrast.santa.world.entity.RoboElf;
import net.liukrast.santa.world.entity.SantaClaus;
import net.liukrast.santa.world.level.block.FrostburnEngineBlock;
import net.liukrast.santa.world.level.block.SantaDocks;
import net.liukrast.santa.world.level.block.SantaDoorBlock;
import net.liukrast.santa.world.level.block.entity.FrostburnEngineBlockEntity;
import net.liukrast.santa.world.level.block.entity.SantaDockBlockEntity;
import net.liukrast.santa.world.level.entity.SantaState;
import net.liukrast.santa.world.level.levelgen.EngineRoomGuard;
import net.liukrast.santa.world.level.levelgen.SantaBase;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.DataGenerator;
import net.minecraft.data.PackOutput;
import net.minecraft.data.loot.LootTableProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import net.neoforged.neoforge.data.event.GatherDataEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.Predicate;

@Mod("santa_logistics")
public class Santa {
    public static final Constants CONSTANTS = Constants.of("santa_logistics");
    public static final CreateRegistrate REGISTRATE = SantaRegistrate.create(CONSTANTS.getModId())
            .defaultCreativeTab((ResourceKey<CreativeModeTab>) null);

    public static final int NIGHT_START = 13000;
    public static final int NIGHT_END = 23000;
    public static final int LEAVE_DURATION = 200;
    public static final int EXIT_LENGTH = 100;
    public static final int EXIT_HEIGTH = 200;

    public Santa(IEventBus eventBus, ModContainer container) {
        Santa.REGISTRATE.registerEventListeners(eventBus);

        SantaBlockEntityTypes.init(eventBus);
        SantaMenuTypes.init(eventBus);
        SantaCreativeModeTabs.init(eventBus);
        SantaBlocks.init(eventBus);
        SantaEntityTypes.init(eventBus);
        SantaItems.init(eventBus);
        SantaAttributes.init(eventBus);
        SantaDataComponentTypes.init(eventBus);
        SantaPartialModels.init();
        SantaAttachmentTypes.init(eventBus);
        eventBus.addListener(SantaEntityTypes::entityAttributeCreation);
        NeoForge.EVENT_BUS.addListener(this::registerCommands);
        NeoForge.EVENT_BUS.addListener(this::levelTickPost);
        NeoForge.EVENT_BUS.addListener(this::loadPlayer);
        NeoForge.EVENT_BUS.addListener(this::loadLevel);
        NeoForge.EVENT_BUS.addListener(EngineRoomGuard::onChorusFruit);
        NeoForge.EVENT_BUS.addListener(EngineRoomGuard::onEnderPearl);
        eventBus.addListener(SantaContraptionMovementSettings::init);
        eventBus.register(this);
        container.registerConfig(ModConfig.Type.SERVER, SantaConfig.SPEC);
        SantaFluids.init();
        SantaRecipeTypes.init(eventBus);
        SantaRecipeSerializers.init(eventBus);
    }

    public void registerCommands(RegisterCommandsEvent event) {
        SantaCommands.register(event.getDispatcher());
    }

    private static boolean firedNightStart = false;
    private static boolean firedNightEnd = false;

    public void levelTickPost(LevelTickEvent.Post event) {
        if (event.getLevel().isClientSide || event.getLevel().dimension() != ServerLevel.OVERWORLD) return;

        ServerLevel level = (ServerLevel) event.getLevel();
        SantaDocks docks = SantaDocks.get(level);
        Map<BlockPos, String> map = docks.blockPosMap();

        BlockPos origin = SantaBase.getPos(level);
        if(origin == null) return;
        long dayTimeRaw = level.getDayTime();
        int time = (int) (dayTimeRaw % 24000);
        if(time > Santa.NIGHT_START-Santa.LEAVE_DURATION && time < Santa.NIGHT_END+Santa.LEAVE_DURATION) {
            if(!firedNightStart) {
                firedNightStart = true;
                List<Map.Entry<BlockPos, String>> ordered = map.entrySet().stream()
                        .sorted(Comparator.comparingDouble(e -> e.getKey().distSqr(origin)))
                        .toList();
                PacketDistributor.sendToAllPlayers(new SantaPositionUpdatePacket(origin, ordered.stream().map(Map.Entry::getKey).toList()));
                SantaDocks.get(level).updateQueuedDocks();
                BlockPos door = origin.offset(-2,0,5);
                BlockState state = level.getBlockState(door);
                if(state.is(SantaBlocks.SANTA_DOOR)) {
                    level.gameEvent(null, GameEvent.BLOCK_CLOSE, door);
                    level.setBlock(door, level.getBlockState(door).setValue(SantaDoorBlock.OPEN, false), 2);
                }
            }
        } else firedNightStart = false;
        if(time > Santa.NIGHT_END+Santa.LEAVE_DURATION || time < Santa.NIGHT_START-Santa.LEAVE_DURATION) {
            if(!firedNightEnd) {
                firedNightEnd = true;
                SantaDocks.get(level).updateQueuedDocks();
                BlockPos door = origin.offset(-2,0,5);
                BlockState state = level.getBlockState(door);
                if(state.is(SantaBlocks.SANTA_DOOR)) {
                    level.gameEvent(null, GameEvent.BLOCK_OPEN, door);
                    level.setBlock(door, level.getBlockState(door).setValue(SantaDoorBlock.OPEN, true), 2);
                }

                boolean shouldSpawn = !SantaState.isSantaSpawned(level);
                if(shouldSpawn) {
                    SantaClaus claus = SantaEntityTypes.SANTA_CLAUS.get().create(level);
                    assert claus != null;
                    claus.setPos(origin.getCenter());
                    level.addFreshEntity(claus);
                    SantaState.setState(level, true);
                }

                List<BlockPos> offsets = List.of(
                        new BlockPos(-11, 0, 14),
                        new BlockPos(-11, 0, 18),
                        new BlockPos(9, 6, 14)
                );

                for(BlockPos waterWheel : offsets) {
                    waterWheel = origin.offset(waterWheel.getX(), waterWheel.getY(), waterWheel.getZ());
                    if(level.getBlockEntity(waterWheel) instanceof WaterWheelBlockEntity be) {
                        be.updateGeneratedRotation();
                    }
                }
            }
        } else firedNightEnd = false;
        if (time < Santa.NIGHT_START || time > Santa.NIGHT_END) return;
        int size = map.size();
        if (size == 0) return;
        int step = (Santa.NIGHT_END - Santa.NIGHT_START) / (size + 1);
        int t = time - Santa.NIGHT_START;
        if (t <= 0 || t % step != 0) return;
        int k = (t / step) - 1;
        List<Map.Entry<BlockPos, String>> ordered = map.entrySet().stream()
                .sorted(Comparator.comparingDouble(e -> e.getKey().distSqr(origin)))
                .toList();
        if (k < 0 || k >= ordered.size()) return;
        Map.Entry<BlockPos, String> target = ordered.get(k);
        BlockPos pos = target.getKey();
        String address = target.getValue();
        // A dock broken during the night stays in the list until morning: something else may stand there now
        if (!(level.getBlockEntity(pos) instanceof SantaDockBlockEntity blockEntity)) return;
        var container = SantaContainer.get(level);
        int max = SantaConfig.MAX_PACKAGES_PER_DELIVERY.get();
        // Deliver: Santa's packages for this address go into the dock
        movePackages(container, blockEntity, max, stack -> PackageItem.getAddress(stack).equals(address));
        // Collect: everything addressed elsewhere goes back to Santa
        movePackages(blockEntity, container, max, stack -> !PackageItem.getAddress(stack).equals(address));
    }

    /**
     * Moves up to {@code max} non-empty stacks matching {@code filter} from {@code from} into empty slots of {@code to}.
     * A stack leaves {@code from} only once a free slot for it is found, so nothing is lost when {@code to} is full.
     */
    private static void movePackages(Container from, Container to, int max, Predicate<ItemStack> filter) {
        int moved = 0;
        int freeSlot = 0;
        for (int i = 0; i < from.getContainerSize() && moved < max; i++) {
            ItemStack stack = from.getItem(i);
            if (stack.isEmpty() || !filter.test(stack)) continue;
            while (freeSlot < to.getContainerSize() && !to.getItem(freeSlot).isEmpty()) freeSlot++;
            if (freeSlot >= to.getContainerSize()) break;
            to.setItem(freeSlot, from.removeItemNoUpdate(i));
            moved++;
        }
        if (moved > 0) {
            from.setChanged();
            to.setChanged();
        }
    }

    public void loadPlayer(PlayerEvent.PlayerLoggedInEvent event) {
        ServerLevel level = (ServerLevel) event.getEntity().level();
        SantaDocks docks = SantaDocks.get(level);
        Map<BlockPos, String> map = docks.blockPosMap();
        if(SantaBase.getFlag(level)) {
            notifyPlayersError(level);
        }
        BlockPos origin = SantaBase.getPos(level);
        if(origin == null) return;
        List<Map.Entry<BlockPos, String>> ordered = map.entrySet().stream()
                .sorted(Comparator.comparingDouble(e -> e.getKey().distSqr(origin)))
                .toList();
        PacketDistributor.sendToPlayer((ServerPlayer) event.getEntity(), new SantaPositionUpdatePacket(origin, ordered.stream().map(Map.Entry::getKey).toList()));
    }

    public void loadLevel(LevelEvent.Load event) {
        if(event.getLevel().isClientSide()) return;
        if(event.getLevel() instanceof ServerLevel l && l.dimension() == ServerLevel.OVERWORLD) {
            // Static, so they would otherwise carry over to the next world opened in the same game
            firedNightStart = false;
            firedNightEnd = false;
        }
        if(!SantaConfig.AUTOMATICALLY_PLACE_SANTA_BASE.get()) return;
        ServerLevel level = (ServerLevel) event.getLevel();
        if(!level.getServer().getWorldData().worldGenOptions().generateStructures()) return;
        if(level.dimension() != ServerLevel.OVERWORLD) return;
        if(SantaBase.getPos(level) != null) return;
        if(SantaBase.getFlag(level)) {
            notifyPlayersError(level);
            return;
        }
        BlockPos pos = SantaBase.generate(level, null);
        if(pos == null) {
            notifyPlayersError(level);
        }
    }

    private static void notifyPlayersError(ServerLevel level) {
        level.players().forEach(p -> p.sendSystemMessage(Component.translatable("commands.santa.try_spawn_santa_base.failed")));
    }

    @SubscribeEvent
    public void registerPayloadHandlersEvent(RegisterPayloadHandlersEvent event) {
        SantaPackets.register(event);
    }

    @SubscribeEvent
    public void gatherData(GatherDataEvent event) {
        DataGenerator generator = event.getGenerator();
        PackOutput packOutput = generator.getPackOutput();
        ExistingFileHelper helper = event.getExistingFileHelper();
        CompletableFuture<HolderLookup.Provider> lookupProvider = event.getLookupProvider();
        generator.addProvider(event.includeClient(), new SantaLanguageProvider(packOutput));
        generator.addProvider(event.includeClient(), new SantaBlockModelProvider(packOutput, helper));
        generator.addProvider(event.includeClient(), new SantaBlockStateProvider(packOutput, helper));
        generator.addProvider(event.includeClient(), new SantaItemModelProvider(packOutput, helper));
        var blockTagProvider = new SantaBlockTagsProvider(packOutput, lookupProvider, helper);
        generator.addProvider(event.includeServer(), blockTagProvider);
        generator.addProvider(event.includeServer(), new SantaItemTagsProvider(packOutput, lookupProvider, blockTagProvider.contentsGetter(), helper));
        var dataPackProvider = new SantaDatapackBuiltinEntriesProvider(packOutput, lookupProvider);
        generator.addProvider(event.includeServer(), dataPackProvider);
        generator.addProvider(event.includeServer(), new LootTableProvider(packOutput, Collections.emptySet(),
                List.of(
                        new LootTableProvider.SubProviderEntry(SantaBlockLootSubProvider::new, LootContextParamSets.BLOCK),
                        new LootTableProvider.SubProviderEntry(SantaEntityLootSubProvider::new, LootContextParamSets.ENTITY)
                ), lookupProvider));
        generator.addProvider(event.includeServer(), new SantaRecipeProvider(packOutput, dataPackProvider.getRegistryProvider()));
        generator.addProvider(event.includeServer(), new SantaCrushingRecipeGen(packOutput, dataPackProvider.getRegistryProvider()));
        generator.addProvider(event.includeServer(), new SantaMixingRecipeGen(packOutput, dataPackProvider.getRegistryProvider()));
        generator.addProvider(event.includeServer(), new SantaMillingRecipeGen(packOutput, dataPackProvider.getRegistryProvider()));
        generator.addProvider(event.includeServer(), new SantaCompactingRecipeGen(packOutput, dataPackProvider.getRegistryProvider()));
        generator.addProvider(event.includeServer(), new SantaMechanicalCraftingRecipeGen(packOutput, dataPackProvider.getRegistryProvider()));
    }

    @SubscribeEvent
    public void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlock(
                Capabilities.FluidHandler.BLOCK,
                (level, pos, state, __, side) -> {
                    if(side != Direction.UP) return null;
                    var block = state.getBlock();
                    if(!(block instanceof FrostburnEngineBlock engine)) return null;
                    int index = state.getValue(engine.getPartsProperty());
                    if(index <= 26) return null;
                    var statePos = engine.getPositions().get(index);
                    var direction = engine.getDirection(state);
                    var origin = engine.getOrigin(pos, statePos, direction);
                    var ten = engine.getPositions().get(10);
                    if(!(level.getBlockEntity(engine.getRelative(origin, ten, direction)) instanceof FrostburnEngineBlockEntity be)) return null;
                    return be.getHandler();
                },
                SantaBlocks.FROSTBURN_ENGINE.get()
        );
    }

    @SubscribeEvent
    public void registerSpawnPlacements(RegisterSpawnPlacementsEvent event) {
        event.register(SantaEntityTypes.ROBO_ELF.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, RoboElf::checkSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }
}
