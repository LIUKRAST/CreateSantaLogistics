package net.liukrast.santa.registry;

import com.mojang.serialization.Codec;
import net.liukrast.santa.Santa;
import net.liukrast.santa.world.entity.attachment.SantaTradeProgress;
import net.liukrast.santa.world.entity.attachment.TradeFatigue;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.Optional;
import java.util.function.Supplier;

public class SantaAttachmentTypes {
    private SantaAttachmentTypes() {}

    private static final DeferredRegister<AttachmentType<?>> REGISTER = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, Santa.CONSTANTS.getModId());

    public static final Supplier<AttachmentType<Integer>> TRUST = REGISTER.register(
            "trust", () -> AttachmentType.builder(() -> 0)
                    .serialize(Codec.intRange(-1_000_000_000, 1_000_000_000))
                    .sync(ByteBufCodecs.INT).copyOnDeath().build()
    );

    public static final Supplier<AttachmentType<Optional<SantaTradeProgress>>> SANTA_TRADE_PROGRESS = REGISTER.register(
            "santa_trade_progress", () -> AttachmentType.<Optional<SantaTradeProgress>>builder(Optional::empty)
                    .serialize(SantaTradeProgress.OPTIONAL_CODEC)
                    .sync(SantaTradeProgress.OPTIONAL_STREAM_CODEC)
                    .copyOnDeath()
                    .build()
    );

    public static final Supplier<AttachmentType<TradeFatigue>> TRADE_FATIGUE = REGISTER.register(
            "trade_fatigue", () -> AttachmentType.builder(() -> TradeFatigue.EMPTY)
                    .serialize(TradeFatigue.CODEC)
                    .sync(TradeFatigue.STREAM_CODEC)
                    .copyOnDeath()
                    .build()
    );

    public static void register(IEventBus eventBus) {
        REGISTER.register(eventBus);
    }

    public static void setTrust(Player player, int trust) {
        player.setData(TRUST, Mth.clamp(trust, -1_000_000_000, 1_000_000_000));
    }

    public static void trust(Player player, int amount) {
        setTrust(player, player.getData(TRUST) + amount);
    }
}
