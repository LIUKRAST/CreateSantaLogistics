package net.liukrast.santa.world.level.entity;

import net.liukrast.santa.Santa;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.system.NonnullDefault;

import java.util.UUID;

@NonnullDefault
public class SantaState extends SavedData {
    private boolean state = false;
    private ItemStack held = ItemStack.EMPTY;
    private @Nullable UUID heldOwner = null;

    public SantaState() {
    }

    public static void setState(ServerLevel level, boolean flag) {
        var storage = get(level);
        storage.state = flag;
        storage.setDirty();
    }

    public static boolean isSantaSpawned(ServerLevel level) {
        return get(level).state;
    }

    public static void storeHeld(ServerLevel level, ItemStack stack, @Nullable UUID owner) {
        var storage = get(level);
        storage.held = stack.copy();
        storage.heldOwner = stack.isEmpty() ? null : owner;
        storage.setDirty();
    }

    public static ItemStack takeHeld(ServerLevel level) {
        var storage = get(level);
        ItemStack stack = storage.held;
        storage.held = ItemStack.EMPTY;
        storage.setDirty();
        return stack;
    }

    public static @Nullable UUID heldOwner(ServerLevel level) {
        return get(level).heldOwner;
    }

    private static SantaState get(ServerLevel level) {
        return level.getDataStorage()
                .computeIfAbsent(new Factory<>(SantaState::new, SantaState::load), Santa.CONSTANTS.getModId() + "_santa_state");
    }

    public static SantaState load(CompoundTag tag, HolderLookup.Provider registries) {
        SantaState state = new SantaState();
        state.state = tag.getBoolean("State");
        state.held = ItemStack.parseOptional(registries, tag.getCompound("Held"));
        if(tag.hasUUID("HeldOwner")) state.heldOwner = tag.getUUID("HeldOwner");
        return state;
    }

    @Override
    public CompoundTag save(CompoundTag compoundTag, HolderLookup.Provider provider) {
        compoundTag.putBoolean("State", state);
        if(!held.isEmpty()) compoundTag.put("Held", held.save(provider));
        if(heldOwner != null) compoundTag.putUUID("HeldOwner", heldOwner);
        return compoundTag;
    }
}
