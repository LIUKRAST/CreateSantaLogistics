package net.liukrast.santa.world.level.levelgen;

import net.liukrast.santa.registry.SantaBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;

/**
 * Keeps chorus fruits and ender pearls from teleporting players into the Frostburn Engine room of Santa's base,
 * which is meant to be entered only through the vault door.
 */
public final class EngineRoomGuard {
    private EngineRoomGuard() {}

    // Offsets from the base origin. The santa_base template is placed at origin + (-24, -5, -9);
    // the room spans template x 2..15, y 2..10, z 32..44 and the engine block entity sits at template (8, 5, 38)
    private static final BlockPos ROOM_MIN = new BlockPos(-22, -3, 23);
    private static final BlockPos ROOM_MAX = new BlockPos(-9, 5, 35);
    private static final BlockPos ENGINE = new BlockPos(-16, 0, 29);

    public static void onChorusFruit(EntityTeleportEvent.ChorusFruit event) {
        guard(event);
    }

    public static void onEnderPearl(EntityTeleportEvent.EnderPearl event) {
        guard(event);
    }

    private static void guard(EntityTeleportEvent event) {
        if (!(event.getEntity().level() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD) return;
        BlockPos origin = SantaBase.getPos(level);
        if (origin == null) return;
        AABB room = AABB.encapsulatingFullBlocks(origin.offset(ROOM_MIN), origin.offset(ROOM_MAX));
        if (!room.contains(event.getTarget()) || room.contains(event.getPrev())) return;
        // A base placed manually by command has no generated room. The target is next to the engine, so its chunk is loaded
        BlockPos engine = origin.offset(ENGINE);
        if (level.isLoaded(engine) && level.getBlockState(engine).is(SantaBlocks.FROSTBURN_ENGINE))
            event.setCanceled(true);
    }
}
