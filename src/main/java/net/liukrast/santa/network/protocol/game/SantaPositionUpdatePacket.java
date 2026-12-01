package net.liukrast.santa.network.protocol.game;

import net.liukrast.santa.Santa;
import net.liukrast.santa.world.level.route.SantaRoute;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public record SantaPositionUpdatePacket(BlockPos origin, List<BlockPos> docks) implements CustomPacketPayload {
    public static final Type<SantaPositionUpdatePacket> PACKET_TYPE = new Type<>(Santa.CONSTANTS.id("santa_position_update"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SantaPositionUpdatePacket> STREAM_CODEC = StreamCodec.of(
            SantaPositionUpdatePacket::write, SantaPositionUpdatePacket::new
    );

    private SantaPositionUpdatePacket(RegistryFriendlyByteBuf buf) {
        this(buf.readBlockPos(), buf.readList(BlockPos.STREAM_CODEC));
    }

    private static void write(RegistryFriendlyByteBuf buf, SantaPositionUpdatePacket packet) {
        buf.writeBlockPos(packet.origin);
        buf.writeCollection(packet.docks, BlockPos.STREAM_CODEC);
    }

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return PACKET_TYPE;
    }

    public void handle(IPayloadContext ignored) {
        SantaRoute.setSynced(docks.isEmpty() ? null : SantaRoute.build(origin, docks));
    }
}
