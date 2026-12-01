package net.liukrast.santa.world.entity.attachment;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.liukrast.santa.SantaConfig;
import net.liukrast.santa.registry.SantaAttachmentTypes;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

import java.util.HashMap;
import java.util.Map;

public record TradeFatigue(long day, Map<ResourceLocation, Integer> trades) {
    public static final TradeFatigue EMPTY = new TradeFatigue(0, Map.of());

    public static final Codec<TradeFatigue> CODEC = RecordCodecBuilder.create(inst -> inst.group(
            Codec.LONG.fieldOf("day").forGetter(TradeFatigue::day),
            Codec.unboundedMap(ResourceLocation.CODEC, Codec.INT).fieldOf("trades").forGetter(TradeFatigue::trades)
    ).apply(inst, TradeFatigue::new));

    public static final StreamCodec<ByteBuf, TradeFatigue> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_LONG, TradeFatigue::day,
            ByteBufCodecs.map(HashMap::new, ResourceLocation.STREAM_CODEC, ByteBufCodecs.VAR_INT), TradeFatigue::trades,
            TradeFatigue::new
    );

    public static long day(Player player) {
        return player.level().getDayTime() / 24000L;
    }

    public static int tradesToday(Player player, ResourceLocation recipe) {
        TradeFatigue fatigue = player.getData(SantaAttachmentTypes.TRADE_FATIGUE);
        if(fatigue.day() != day(player)) return 0;
        return fatigue.trades().getOrDefault(recipe, 0);
    }

    public static int gain(int base, int tradesToday) {
        int full = SantaConfig.ELF_FULL_TRUST_TRADES.getAsInt();
        if(base <= 0 || tradesToday < full) return base;
        int h = tradesToday - full + 1;
        return h >= 31 ? 0 : base >> h;
    }

    public static int record(Player player, ResourceLocation recipe, int base) {
        long today = day(player);
        TradeFatigue fatigue = player.getData(SantaAttachmentTypes.TRADE_FATIGUE);
        Map<ResourceLocation, Integer> trades = fatigue.day() == today ? new HashMap<>(fatigue.trades()) : new HashMap<>();
        int done = trades.getOrDefault(recipe, 0);
        trades.put(recipe, done + 1);
        player.setData(SantaAttachmentTypes.TRADE_FATIGUE, new TradeFatigue(today, trades));
        return gain(base, done);
    }
}
