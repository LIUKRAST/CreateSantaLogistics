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
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.util.Mth;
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
    private static final int SILENT = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private static final StructureProcessor RELOCATE_BLOCK_ENTITIES = new StructureProcessor() {
        @Override
        public StructureTemplate.StructureBlockInfo processBlock(LevelReader level, BlockPos offset, BlockPos pos, StructureTemplate.StructureBlockInfo blockInfo, StructureTemplate.StructureBlockInfo relativeBlockInfo, StructurePlaceSettings settings) {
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
        changed.addAll(digChannel(level, origin, 1, corner.getX() + template.getSize().getX() - origin.getX()));
        changed.addAll(digChannel(level, origin, -1, origin.getX() - corner.getX() + 1));
        removeUnsupported(level, changed, structure);
        AABB area = new AABB(corner.getX() - CHANNEL_LENGTH, level.getMinBuildHeight(), corner.getZ(), corner.getX() + template.getSize().getX() + CHANNEL_LENGTH, level.getMaxBuildHeight(), corner.getZ() + template.getSize().getZ());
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

    private static List<BlockPos> digChannel(ServerLevel level, BlockPos origin, int direction, int start) {
        List<BlockPos> dug = new ArrayList<>();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for(int distance = start; distance < start + CHANNEL_LENGTH; distance++) {
            int floor = origin.getY() + Mth.floor(SantaRoute.minimumAltitude(distance - 1));
            int x = origin.getX() + direction * distance;
            for(int z = origin.getZ() - CHANNEL_HALF_WIDTH; z <= origin.getZ() + CHANNEL_HALF_WIDTH; z++) {
                int surface = level.getChunk(SectionPos.blockToSectionCoord(x), SectionPos.blockToSectionCoord(z)).getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
                if(surface - floor > CHANNEL_MAX_DEPTH) continue;
                for(int y = surface; y >= floor; y--) {
                    pos.set(x, y, z);
                    if(level.getBlockState(pos).isAir()) continue;
                    level.setBlock(pos, Blocks.AIR.defaultBlockState(), SILENT);
                    dug.add(pos.immutable());
                }
            }
        }
        return dug;
    }

    private static void removeUnsupported(ServerLevel level, Set<BlockPos> changed, Set<BlockPos> structure) {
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
            for(Direction direction : Direction.values()) {
                BlockPos next = pos.relative(direction);
                if(!structure.contains(next)) pending.add(next);
            }
        }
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
                    Holder<Biome> biome = level.getBiome(chunkPos.getMiddleBlockPosition(level.getSeaLevel()));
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
            if (isGenerated(level, new ChunkPos(pos.x + x, pos.z + 1))) return false;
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
