package net.liukrast.santa.registry;

import net.liukrast.santa.Santa;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

public class SantaCreativeModeTabs {
    private SantaCreativeModeTabs() {}
    private static final DeferredRegister<CreativeModeTab> REGISTER = DeferredRegister.create(BuiltInRegistries.CREATIVE_MODE_TAB, Santa.CONSTANTS.getModId());

    static {
        REGISTER.register("main_tab", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.santa_logistics"))
                .icon(SantaBlocks.SANTA_DOCK.asItem()::getDefaultInstance)
                .displayItems((pars, out) -> {
                    for(var entry : SantaBlocks.ITEMS.getEntries()) {
                        out.accept(entry.get());
                    }
                    for(var entry : SantaItems.REGISTER.getEntries()) {
                        out.accept(entry.get());
                    }
                    Santa.CONSTANTS.getElements(BuiltInRegistries.FLUID).forEach(f -> out.accept(f.getBucket()));
                })
                .build());
    }


    public static void register(IEventBus eventBus) {
        REGISTER.register(eventBus);
    }
}
