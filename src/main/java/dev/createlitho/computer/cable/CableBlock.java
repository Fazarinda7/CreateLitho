package dev.createlitho.computer.cable;

import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A thin strand of cable. It connects the devices on opposite sides; the block entity tracks the
 * connections and renders a sagging strand. The shape is a low box so cables visually drape between
 * the devices they join.
 */
public class CableBlock extends Block implements IBE<CableBlockEntity> {
    private static final VoxelShape SHAPE = Block.box(6, 6, 6, 10, 10, 10);
    private final CableType cableType;
    private final BlockEntityType<? extends CableBlockEntity> entityType;

    public CableBlock(Properties properties, CableType cableType, BlockEntityType<? extends CableBlockEntity> entityType) {
        super(properties);
        this.cableType = cableType;
        this.entityType = entityType;
        registerDefaultState(defaultBlockState().setValue(BlockStateProperties.FACING, Direction.NORTH));
    }

    public CableType cableType() {
        return cableType;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder.add(BlockStateProperties.FACING));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    @Override
    public Class<CableBlockEntity> getBlockEntityClass() {
        return CableBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends CableBlockEntity> getBlockEntityType() {
        return entityType;
    }
}
