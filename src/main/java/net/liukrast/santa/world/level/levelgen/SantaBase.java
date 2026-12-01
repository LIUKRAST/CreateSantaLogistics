package net.liukrast.santa.world.level.levelgen;

import com.mojang.serialization.Codec;
import net.liukrast.santa.Santa;
import net.liukrast.santa.network.protocol.game.SantaPositionUpdatePacket;
import net.liukrast.santa.world.level.block.SantaDocks;
import net.liukrast.santa.world.level.route.SantaRoute;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.core.Vec3i;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.entity.StructureBlockEntity;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.system.NonnullDefault;

import java.util.*;

@NonnullDefault
public class SantaBase extends SavedData {
    private static final BlockPos STRUCTURE_OFFSET = new BlockPos(-24, -5, -9);
    private static final int SURFACE_DEPTH = 20;
    private static final int CHANNEL_LENGTH = 112;
    private static final int CHANNEL_HALF_WIDTH = 3;
    private static final int CHANNEL_MAX_DEPTH = 40;
    private static final int CHANNEL_MAX_WIDTH = 32;
    private static final int CHANNEL_PORTAL = 12;
    private static final double CHANNEL_PORTAL_SLOPE = 1.1;
    private static final int FLOW_MARGIN = 10;
    private static final int FLOW_SPREAD = 8;
    private static final double CHANNEL_BANK_SLOPE = 0.8;
    private static final double CHANNEL_BANK_CURVE = 0.04;
    private static final int SILENT = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private static final StructureProcessor RELOCATE_BLOCK_ENTITIES = new StructureProcessor() {
        @Override
        public StructureTemplate.StructureBlockInfo process(LevelReader level, BlockPos offset, BlockPos pos, StructureTemplate.StructureBlockInfo blockInfo, StructureTemplate.StructureBlockInfo relativeBlockInfo, StructurePlaceSettings settings, @Nullable StructureTemplate t) {
            CompoundTag nbt = relativeBlockInfo.nbt();
            if(nbt == null) return relativeBlockInfo;
            CompoundTag clean = nbt.copy();
            clean.remove("Speed");
            clean.remove("Source");
            clean.remove("Network");
            for(String key : List.of("Controller", "LastKnownPos")) {
                int[] stored = clean.getIntArray(key);
                if(stored.length == 3) clean.putIntArray(key, new int[]{stored[0] + offset.getX(), stored[1] + offset.getY(), stored[2] + offset.getZ()});
            }
            return new StructureTemplate.StructureBlockInfo(relativeBlockInfo.pos(), relativeBlockInfo.state(), clean);
        }

        @Override
        protected StructureProcessorType<?> getType() {
            return StructureProcessorType.NOP;
        }
    };
    private @Nullable BlockPos pos;
    private boolean flag = false;

    public static @Nullable BlockPos getPos(ServerLevel level) {
        return get(level).pos;
    }

    public static @Nullable BlockPos getCouch(ServerLevel level) {
        BlockPos pos = getPos(level);
        if(pos == null) return null;
        return pos.offset(12, 0, 34);
    }

    public static boolean getFlag(ServerLevel level) {
        return get(level).flag;
    }

    private static SantaBase get(ServerLevel level) {
        return level.getDataStorage()
                .computeIfAbsent(new Factory<>(SantaBase::new, SantaBase::load), Santa.CONSTANTS.getModId() + "_santa_base");
    }

    public SantaBase() {}

    public void setPos(BlockPos pos) {
        this.pos = pos;
        setDirty();
    }

    public void setFlag(boolean flag) {
        this.flag = flag;
        setDirty();
    }

    private SantaBase(@Nullable BlockPos pos, boolean flag) {
        this.pos = pos;
        this.flag = flag;
    }

    public static SantaBase load(CompoundTag tag, HolderLookup.Provider registries) {
        var ops = registries.createSerializationContext(NbtOps.INSTANCE);
        var opt = BlockPos.CODEC.optionalFieldOf("pos").codec().parse(ops, tag).resultOrPartial(Santa.CONSTANTS.getLogger()::error).orElse(Optional.empty());
        var flag = Codec.BOOL.fieldOf("flag").codec().parse(ops, tag).resultOrPartial(Santa.CONSTANTS.getLogger()::error).orElse(false);
        return new SantaBase(opt.orElse(null), flag);
    }

    @Nullable
    public static BlockPos generate(ServerLevel level, @Nullable BlockPos user) {
        SantaBase base = get(level);
        Optional<StructureTemplate> template = level.getStructureManager().get(Santa.CONSTANTS.id("santa_base"));
        if(template.isEmpty()) {
            Santa.CONSTANTS.getLogger().error("Unable to find santa base structure file");
            return null;
        }
        BlockPos origin;
        if(user != null) {
            origin = findOrigin(level, user.getX(), user.getZ(), template.get().getSize());
        } else {
            Santa.CONSTANTS.getLogger().info("Santa Logistics is looking for a valid position to place santa's base. It may take a little longer, but it is only required once per world");
            ChunkPos chunk = findBiomeChunk(level, new ChunkPos(level.getSharedSpawnPos()));
            if(chunk == null) {
                base.setFlag(true);
                Santa.CONSTANTS.getLogger().error("Unable to spawn chunk automatically. Please choose a position to place santa's base via command");
                return null;
            }
            origin = findOrigin(level, chunk.getBlockX(8), chunk.getBlockZ(19), template.get().getSize());
        }
        place(level, template.get(), origin);
        base.setPos(origin);
        base.setFlag(false);
        sendUpdate(level, origin);
        Santa.CONSTANTS.getLogger().info("Santa Logistics has placed santa's base at {}", origin);
        return origin;
    }

    private static void place(ServerLevel level, StructureTemplate template, BlockPos origin) {
        BlockPos corner = origin.offset(STRUCTURE_OFFSET);
        Set<BlockPos> structure = templatePositions(template, corner);
        StructurePlaceSettings settings = new StructurePlaceSettings()
                .setLiquidSettings(LiquidSettings.IGNORE_WATERLOGGING)
                .setKnownShape(true)
                .addProcessor(RELOCATE_BLOCK_ENTITIES);
        template.placeInWorld(level, corner, corner, settings, StructureBlockEntity.createRandom(0), SILENT);
        Set<BlockPos> changed = new HashSet<>(structure);
        changed.addAll(digChannel(level, origin, 1, corner.getX() + template.getSize().getX() - origin.getX(), structure));
        changed.addAll(digChannel(level, origin, -1, origin.getX() - corner.getX() + 1, structure));
        changed.addAll(removeUnsupported(level, changed, structure));
        sealFluids(level, changed, structure);
        sealReachingSources(level, changed, structure);
        AABB area = new AABB(corner.getX() - CHANNEL_LENGTH, level.getMinBuildHeight(), Math.min(corner.getZ(), origin.getZ() - CHANNEL_MAX_WIDTH), corner.getX() + template.getSize().getX() + CHANNEL_LENGTH, level.getMaxBuildHeight(), Math.max(corner.getZ() + template.getSize().getZ(), origin.getZ() + CHANNEL_MAX_WIDTH + 1));
        level.getEntitiesOfClass(ItemEntity.class, area).forEach(Entity::discard);
    }

    private static Set<BlockPos> templatePositions(StructureTemplate template, BlockPos corner) {
        CompoundTag tag = template.save(new CompoundTag());
        Set<BlockPos> positions = new HashSet<>();
        for(Tag entry : tag.getList("blocks", Tag.TAG_COMPOUND)) {
            ListTag pos = ((CompoundTag) entry).getList("pos", Tag.TAG_INT);
            positions.add(corner.offset(pos.getInt(0), pos.getInt(1), pos.getInt(2)));
        }
        return positions;
    }

    private static List<BlockPos> digChannel(ServerLevel level, BlockPos origin, int direction, int start, Set<BlockPos> structure) {
        List<BlockPos> dug = new ArrayList<>();
        SimplexNoise noise = new SimplexNoise(RandomSource.create(level.getSeed() ^ origin.asLong()));
        for(int distance = start - CHANNEL_PORTAL; distance < start + CHANNEL_LENGTH; distance++) {
            double floor = origin.getY() + SantaRoute.minimumAltitude(Math.max(distance, start) - 1) + Math.max(0, start - distance) * CHANNEL_PORTAL_SLOPE;
            double fade = Mth.clamp((distance - start) / 6.0, 0, 1);
            int x = origin.getX() + direction * distance;
            for(int side : new int[]{-1, 1}) {
                for(int offset = side < 0 ? 1 : 0; offset <= CHANNEL_MAX_WIDTH; offset++) {
                    int z = origin.getZ() + side * offset;
                    double lateral = Math.max(0, offset + noise.getValue(x * 0.09, z * 0.09) * 1.5 - CHANNEL_HALF_WIDTH);
                    double bank = (lateral * CHANNEL_BANK_SLOPE + lateral * lateral * CHANNEL_BANK_CURVE) / Mth.lerp(fade, 0.7, 1);
                    int bottom = Mth.floor(floor + bank);
                    if(!carveColumn(level, x, z, bottom, lateral == 0, structure, dug) && lateral > 0) break;
                }
            }
        }
        return dug;
    }

    private static boolean carveColumn(ServerLevel level, int x, int z, int bottom, boolean core, Set<BlockPos> structure, List<BlockPos> dug) {
        ChunkAccess chunk = level.getChunk(SectionPos.blockToSectionCoord(x), SectionPos.blockToSectionCoord(z));
        int surface = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, surface, z);
        while(pos.getY() > level.getMinBuildHeight() && !isNaturalGround(chunk.getBlockState(pos))) pos.move(Direction.DOWN);
        int ground = pos.getY();
        if(bottom > ground && !core) return false;
        if(ground - bottom > CHANNEL_MAX_DEPTH) return false;
        BlockState top = chunk.getBlockState(pos);
        BlockState filler = chunk.getBlockState(pos.below());
        BlockState cover = chunk.getBlockState(pos.above());
        if(!top.is(BlockTags.DIRT) && !top.is(Blocks.SAND) && !top.is(Blocks.GRAVEL) && !top.is(Blocks.SNOW_BLOCK)) top = null;
        if(top == null || !filler.is(BlockTags.DIRT) && !filler.is(Blocks.SAND) && !filler.is(Blocks.GRAVEL)) filler = null;
        if(!cover.is(Blocks.SNOW)) cover = null;
        for(int y = surface; y >= bottom; y--) {
            pos.set(x, y, z);
            if(structure.contains(pos) || level.getBlockState(pos).isAir()) continue;
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), SILENT);
            dug.add(pos.immutable());
        }
        if(bottom > ground) return true;
        pos.set(x, bottom - 1, z);
        if(top != null && !structure.contains(pos) && isNaturalGround(level.getBlockState(pos))) {
            level.setBlock(pos, top, SILENT);
            for(int depth = 1; depth <= 3 && filler != null; depth++) {
                pos.set(x, bottom - 1 - depth, z);
                if(structure.contains(pos) || !isNaturalGround(level.getBlockState(pos))) break;
                level.setBlock(pos, filler, SILENT);
            }
            pos.set(x, bottom, z);
            if(cover != null && cover.canSurvive(level, pos)) level.setBlock(pos, cover, SILENT);
        }
        return true;
    }

    private static boolean isNaturalGround(BlockState state) {
        return state.is(BlockTags.BASE_STONE_OVERWORLD) || state.is(BlockTags.DIRT) || state.is(Tags.Blocks.ORES)
                || state.is(Blocks.GRAVEL) || state.is(Blocks.SAND) || state.is(Blocks.SNOW_BLOCK) || state.is(Blocks.CLAY);
    }

    private static Set<BlockPos> removeUnsupported(ServerLevel level, Set<BlockPos> changed, Set<BlockPos> structure) {
        Set<BlockPos> removed = new HashSet<>();
        Deque<BlockPos> pending = new ArrayDeque<>();
        for(BlockPos pos : changed) {
            for(Direction direction : Direction.values()) {
                BlockPos next = pos.relative(direction);
                if(!structure.contains(next)) pending.add(next);
            }
        }
        Set<BlockPos> visited = new HashSet<>();
        while(!pending.isEmpty()) {
            BlockPos pos = pending.poll();
            if(!visited.add(pos)) continue;
            BlockState state = level.getBlockState(pos);
            if(state.isAir()) continue;
            boolean falling = state.getBlock() instanceof FallingBlock && FallingBlock.isFree(level.getBlockState(pos.below()));
            if(!falling && state.canSurvive(level, pos)) continue;
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), SILENT);
            removed.add(pos);
            for(Direction direction : Direction.values()) {
                BlockPos next = pos.relative(direction);
                if(!structure.contains(next)) pending.add(next);
            }
        }
        return removed;
    }

    private static void sealFluids(ServerLevel level, Set<BlockPos> changed, Set<BlockPos> structure) {
        Set<BlockPos> visited = new HashSet<>();
        for(BlockPos pos : changed) {
            BlockState open = level.getBlockState(pos);
            if(!open.getFluidState().isEmpty() || !open.isAir() && !open.canBeReplaced(Fluids.WATER)) continue;
            for(Direction direction : Direction.values()) {
                BlockPos next = pos.relative(direction);
                if(structure.contains(next) || !visited.add(next)) continue;
                BlockState state = level.getBlockState(next);
                if(state.getFluidState().isEmpty()) continue;
                if(state.hasProperty(BlockStateProperties.WATERLOGGED)) {
                    level.setBlock(next, state.setValue(BlockStateProperties.WATERLOGGED, false), SILENT);
                    continue;
                }
                level.setBlock(next, sealFor(level, next, state), SILENT);
            }
        }
    }

    private static void sealReachingSources(ServerLevel level, Set<BlockPos> changed, Set<BlockPos> structure) {
        Set<BlockPos> open = new HashSet<>();
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
        for(BlockPos pos : changed) {
            if(!level.getBlockState(pos).isAir()) continue;
            open.add(pos);
            minX = Math.min(minX, pos.getX()); minY = Math.min(minY, pos.getY()); minZ = Math.min(minZ, pos.getZ());
            maxX = Math.max(maxX, pos.getX()); maxY = Math.max(maxY, pos.getY()); maxZ = Math.max(maxZ, pos.getZ());
        }
        if(open.isEmpty()) return;
        List<BlockPos> sources = new ArrayList<>();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for(int x = minX - FLOW_MARGIN; x <= maxX + FLOW_MARGIN; x++)
            for(int z = minZ - FLOW_MARGIN; z <= maxZ + FLOW_MARGIN; z++)
                for(int y = minY; y <= maxY + FLOW_MARGIN; y++) {
                    cursor.set(x, y, z);
                    if(structure.contains(cursor)) continue;
                    if(level.getFluidState(cursor).isSource()) sources.add(cursor.immutable());
                }
        for(int round = 0; round < 4 && !sources.isEmpty(); round++) {
            Set<BlockPos> reaching = new HashSet<>();
            for(BlockPos source : sources)
                if(canReach(level, source, open, structure)) reaching.add(source);
            if(reaching.isEmpty()) return;
            for(BlockPos source : reaching) level.setBlock(source, sealFor(level, source, level.getBlockState(source)), SILENT);
            sources.removeAll(reaching);
        }
    }

    private static boolean canReach(ServerLevel level, BlockPos source, Set<BlockPos> open, Set<BlockPos> structure) {
        Map<BlockPos, Integer> best = new HashMap<>();
        Deque<Map.Entry<BlockPos, Integer>> pending = new ArrayDeque<>();
        pending.add(Map.entry(source, FLOW_SPREAD));
        int steps = 0;
        while(!pending.isEmpty() && steps++ < 4096) {
            var entry = pending.poll();
            BlockPos pos = entry.getKey();
            int budget = entry.getValue();
            if(best.getOrDefault(pos, -1) >= budget) continue;
            best.put(pos, budget);
            BlockPos below = pos.below();
            if(open.contains(below)) return true;
            if(!structure.contains(below) && canFlowInto(level, below)) {
                pending.add(Map.entry(below, FLOW_SPREAD));
                continue;
            }
            if(budget <= 1) continue;
            for(Direction direction : Direction.Plane.HORIZONTAL) {
                BlockPos next = pos.relative(direction);
                if(open.contains(next)) return true;
                if(!structure.contains(next) && canFlowInto(level, next)) pending.add(Map.entry(next, budget - 1));
            }
        }
        return false;
    }

    private static boolean canFlowInto(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if(!state.getFluidState().isEmpty()) return !state.getFluidState().isSource();
        return state.isAir() || state.canBeReplaced(Fluids.WATER);
    }

    private static BlockState sealFor(ServerLevel level, BlockPos pos, BlockState fluid) {
        if(fluid.getFluidState().is(FluidTags.WATER) && level.canSeeSky(pos) && level.getBiome(pos).value().coldEnoughToSnow(pos))
            return Blocks.ICE.defaultBlockState();
        Map<BlockState, Integer> around = new HashMap<>();
        for(Direction direction : Direction.values()) {
            BlockState state = level.getBlockState(pos.relative(direction));
            if(isNaturalGround(state)) around.merge(state, 1, Integer::sum);
        }
        return around.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse(pos.getY() < 0 ? Blocks.DEEPSLATE.defaultBlockState() : Blocks.STONE.defaultBlockState());
    }

    private static BlockPos findOrigin(ServerLevel level, int x, int z, Vec3i size) {
        int minX = x + STRUCTURE_OFFSET.getX();
        int minZ = z + STRUCTURE_OFFSET.getZ();
        List<Integer> heights = new ArrayList<>();
        for(int dx = 0; dx < size.getX(); dx += 3) {
            for(int dz = 0; dz < size.getZ(); dz += 3) {
                heights.add(groundHeight(level, minX + dx, minZ + dz));
            }
        }
        Collections.sort(heights);
        int y = heights.get(heights.size() / 2) - SURFACE_DEPTH;
        int min = level.getMinBuildHeight() + 1 - STRUCTURE_OFFSET.getY();
        int max = level.getMaxBuildHeight() - size.getY() - STRUCTURE_OFFSET.getY();
        return new BlockPos(x, Mth.clamp(y, min, max), z);
    }

    private static int groundHeight(ServerLevel level, int x, int z) {
        ChunkAccess chunk = level.getChunk(SectionPos.blockToSectionCoord(x), SectionPos.blockToSectionCoord(z));
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, chunk.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
        while(pos.getY() > level.getMinBuildHeight()) {
            BlockState state = chunk.getBlockState(pos);
            if(!state.canBeReplaced() && !state.is(BlockTags.LOGS) && !state.is(BlockTags.LEAVES)) break;
            pos.move(Direction.DOWN);
        }
        return pos.getY();
    }

    public static void sendUpdate(ServerLevel level, BlockPos origin) {
        List<BlockPos> ordered = SantaRoute.order(origin, SantaDocks.get(level).blockPosMap().keySet());
        PacketDistributor.sendToAllPlayers(new SantaPositionUpdatePacket(origin, ordered));
    }
    @Nullable
    public static ChunkPos findBiomeChunk(
            ServerLevel level,
            ChunkPos center) {
        Santa.CONSTANTS.getLogger().info("Santa base finding started...");
        int minRadius = 32;
        int maxRadius = 512;
        int step = 4;
        ChunkPos backup = null;
        for (int r = minRadius; r <= maxRadius; r += step) {
            for (int dx = -r; dx <= r; dx += step) {
                for (int dz = -r; dz <= r; dz += step) {
                    if (Math.abs(dx) != r && Math.abs(dz) != r) continue;
                    ChunkPos chunkPos = new ChunkPos(center.x + dx, center.z + dz);
                    Holder<Biome> biome = level.getBiome(chunkPos.getMiddleBlockPosition(level.getChunkSource().getGenerator().getSeaLevel()));
                    if (isWet(biome)) continue;
                    if (!areChunksNotGenerated(level, chunkPos)) continue;
                    if (backup == null) backup = chunkPos;
                    if (!isSnowy(biome)) continue;
                    Santa.CONSTANTS.getLogger().info("Found potential chunk {}", chunkPos);
                    return chunkPos;
                }
            }
        }
        Santa.CONSTANTS.getLogger().info("No potential snowy chunk found, skipping to backup");
        return backup;
    }

    private static boolean areChunksNotGenerated(ServerLevel level, ChunkPos pos) {
        for (int x = -1; x <= 1; x++) {
            for (int z = 0; z <= 3; z++) {
                if (isGenerated(level, new ChunkPos(pos.x + x, pos.z + z))) return false;
            }
        }
        int channelChunks = SectionPos.blockToSectionCoord(CHANNEL_LENGTH + 32);
        for (int x = -channelChunks; x <= channelChunks; x++) {
            for (int z = -1; z <= 2; z++) {
                if (isGenerated(level, new ChunkPos(pos.x + x, pos.z + z))) return false;
            }
        }
        return true;
    }

    private static boolean isGenerated(ServerLevel level, ChunkPos cp) {
        return level.getChunkSource().hasChunk(cp.x, cp.z) || level.getChunkSource().chunkMap.read(cp).join().isPresent();
    }

    private static boolean isWet(Holder<Biome> biome) {
        return biome.is(Tags.Biomes.IS_AQUATIC) || biome.is(Tags.Biomes.IS_BEACH);
    }

    private static boolean isSnowy(Holder<Biome> biome) {
        return biome.is(Tags.Biomes.IS_SNOWY_PLAINS) || biome.is(Biomes.SNOWY_TAIGA);
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        var ops = registries.createSerializationContext(NbtOps.INSTANCE);
        BlockPos.CODEC.optionalFieldOf("pos").codec().encodeStart(ops, Optional.ofNullable(pos))
                .resultOrPartial(Santa.CONSTANTS.getLogger()::error)
                .ifPresent(encoded -> {
                    if(encoded instanceof CompoundTag compoundTag)
                        tag.merge(compoundTag);
                });
        Codec.BOOL.fieldOf("flag").codec().encodeStart(ops, flag)
                .resultOrPartial(Santa.CONSTANTS.getLogger()::error)
                .ifPresent(encoded -> {
                    if(encoded instanceof CompoundTag compoundTag)
                        tag.merge(compoundTag);
                });
        return tag;
    }
}
