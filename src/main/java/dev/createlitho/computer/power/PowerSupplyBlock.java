package dev.createlitho.computer.power;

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

/** A power supply unit. Different blocks have different wattage and cooling (see {@link PowerSupplyBlockEntity}). */
public class PowerSupplyBlock extends Block implements IBE<PowerSupplyBlockEntity> {
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 16, 16);

    public PowerSupplyBlock(Properties properties) {
        super(properties);
    }

    @Override
    public Class<PowerSupplyBlockEntity> getBlockEntityClass() {
        return PowerSupplyBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends PowerSupplyBlockEntity> getBlockEntityType() {
        return ModBlockEntities.POWER_SUPPLY.get();
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, BlockEntity blockEntity) {
        super.tick(state, level, pos, blockEntity);
        if (blockEntity instanceof PowerSupplyBlockEntity be)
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
