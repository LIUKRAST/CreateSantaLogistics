package net.liukrast.santa.client;

import com.simibubi.create.AllItems;
import com.simibubi.create.AllKeys;
import com.simibubi.create.CreateClient;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.BulkScrollValueBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;
import com.simibubi.create.foundation.utility.CreateLang;
import net.createmod.catnip.outliner.Outliner;
import net.liukrast.santa.mixin.ScrollValueBehaviourAccessor;
import net.liukrast.santa.mixin.ScrollValueRendererAccessor;
import net.liukrast.santa.registry.SantaBlocks;
import net.liukrast.santa.world.level.block.FrostburnEngineBlock;
import net.liukrast.santa.world.level.block.entity.FrostburnEngineBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import java.util.ArrayList;
import java.util.List;

/**
 * Shows the value boxes of the Frostburn Engine when looking at the parts that carry its settings.
 * Create's {@code ScrollValueRenderer.tick()} only handles blocks with their own block entity,
 * and those parts have none, so this runs from our own client tick instead of a mixin into that method.
 */
public final class FrostburnEngineScrollValues {
    private FrostburnEngineScrollValues() {}

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        LocalPlayer player = mc.player;
        if (level == null || player == null) return;
        if (!(mc.hitResult instanceof BlockHitResult result) || result.getType() != BlockHitResult.Type.BLOCK) return;

        BlockPos pos = result.getBlockPos();
        BlockState state = level.getBlockState(pos);
        if (!state.is(SantaBlocks.FROSTBURN_ENGINE)) return;

        FrostburnEngineBlock b = SantaBlocks.FROSTBURN_ENGINE.get();
        int index = state.getValue(b.getPartsProperty());
        if (index != 12 && index != 22 && index != 4 && index != 14) return;

        Direction face = result.getDirection();
        var statePos = b.getPositions().get(index);
        var direction = b.getDirection(state);
        BlockPos origin = b.getOrigin(pos, statePos, direction);
        BlockPos ten = b.getPositions().get(10);

        if (!(level.getBlockEntity(b.getRelative(origin, ten, direction)) instanceof FrostburnEngineBlockEntity febe)) return;

        boolean highlightFound = false;
        for (BlockEntityBehaviour blockEntityBehaviour : febe.getAllBehaviours()) {
            if (!(blockEntityBehaviour instanceof ScrollValueBehaviour behaviour))
                continue;

            if (!behaviour.isActive()) {
                Outliner.getInstance().remove(behaviour);
                continue;
            }

            ItemStack mainhandItem = player.getItemInHand(InteractionHand.MAIN_HAND);
            boolean clipboard = behaviour.bypassesInput(mainhandItem);
            if (((ScrollValueBehaviourAccessor) behaviour).getNeedsWrench() && !AllItems.WRENCH.isIn(mainhandItem) && !clipboard)
                continue;
            boolean highlight = behaviour.testHit(result.getLocation()
                    .add(statePos.getX(), -statePos.getY(), -statePos.getZ())
                    .add(-ten.getX(), ten.getY(), ten.getZ())
            ) && !clipboard && !highlightFound;

            if (behaviour instanceof BulkScrollValueBehaviour bulkScrolling && AllKeys.ctrlDown()) {
                for (SmartBlockEntity smartBlockEntity : bulkScrolling.getBulk()) {
                    ScrollValueBehaviour other = smartBlockEntity.getBehaviour(ScrollValueBehaviour.TYPE);
                    if (other != null)
                        ScrollValueRendererAccessor.santa$addBox(level, smartBlockEntity.getBlockPos(), face, other, highlight);
                }
            } else
                ScrollValueRendererAccessor.santa$addBox(level, pos, face, behaviour, highlight);

            if (!highlight)
                continue;

            highlightFound = true;
            List<MutableComponent> tip = new ArrayList<>();
            tip.add(behaviour.label.copy());
            tip.add(CreateLang.translateDirect("gui.value_settings.hold_to_edit"));
            CreateClient.VALUE_SETTINGS_HANDLER.showHoverTip(tip);
        }
    }
}
