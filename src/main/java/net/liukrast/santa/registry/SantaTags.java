package net.liukrast.santa.registry;

import net.liukrast.santa.Santa;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.biome.Biome;

public class SantaTags {

    public static class Items {
        public static final TagKey<Item> SANTA_FOOD_A = create("santa_food_a");
        public static final TagKey<Item> SANTA_FOOD_B = create("santa_food_b");

        private static TagKey<Item> create(String name) {
            return TagKey.create(Registries.ITEM, Santa.CONSTANTS.id(name));
        }
    }

    public static class Biomes {
        public static final TagKey<Biome> SPAWNS_ROBO_ELF = create("spawns_robo_elf");

        @SuppressWarnings("SameParameterValue")
        private static TagKey<Biome> create(String name) {
            return TagKey.create(Registries.BIOME, Santa.CONSTANTS.id(name));
        }
    }
}
