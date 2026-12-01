package net.liukrast.santa.world.level.block;

import net.liukrast.multipart.block.AbstractMultipartBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.lwjgl.system.NonnullDefault;

@NonnullDefault
public class ChristmasTreeBlock extends AbstractMultipartBlock {
    private static final VoxelShape SHAPE = box(1, 0, 1, 15, 16, 15);

    public ChristmasTreeBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void defineParts(Builder builder) {
        builder.define(0,0,0);
        builder.define(0, 1, 0);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }
}
