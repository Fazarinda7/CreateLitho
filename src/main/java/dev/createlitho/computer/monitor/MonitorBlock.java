package dev.createlitho.computer.monitor;

import com.simibubi.create.foundation.block.IBE;
import dev.createlitho.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A monitor block. The screen is rendered by {@link MonitorBlockEntity}'s block entity renderer. */
public class MonitorBlock extends Block implements IBE<MonitorBlockEntity> {
    private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 16, 15);

    public MonitorBlock(Properties properties) {
        super(properties);
    }

    @Override
    public Class<MonitorBlockEntity> getBlockEntityClass() {
        return MonitorBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends MonitorBlockEntity> getBlockEntityType() {
        return ModBlockEntities.MONITOR.get();
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, BlockEntity blockEntity) {
        super.tick(state, level, pos, blockEntity);
        if (blockEntity instanceof MonitorBlockEntity be)
            be.serverTick();
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }
}
