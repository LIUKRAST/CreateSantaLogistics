package net.liukrast.santa.mixin;

import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueRenderer;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * Only an invoker: other mods (Create: Train Parts) overwrite {@code ScrollValueRenderer.tick()},
 * and an injection into an overwritten method fails to apply. See {@link net.liukrast.santa.client.FrostburnEngineScrollValues}.
 */
@Mixin(ScrollValueRenderer.class)
public interface ScrollValueRendererAccessor {
    @Invoker("addBox")
    static void santa$addBox(ClientLevel world, BlockPos pos, Direction face, ScrollValueBehaviour behaviour, boolean highlight) {
        throw new AssertionError("Mixin injection failed");
    }
}
