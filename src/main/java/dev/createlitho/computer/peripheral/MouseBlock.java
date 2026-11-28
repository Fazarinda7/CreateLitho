package dev.createlitho.computer.peripheral;

import com.simibubi.create.foundation.block.IBE;
import dev.createlitho.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A wired mouse block. Right-click opens a small GUI to report movement. */
public class MouseBlock extends Block implements IBE<MouseBlockEntity> {
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 6, 12);

    public MouseBlock(Properties properties) {
        super(properties);
    }

    @Override
    public Class<MouseBlockEntity> getBlockEntityClass() {
        return MouseBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends MouseBlockEntity> getBlockEntityType() {
        return ModBlockEntities.MOUSE.get();
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, BlockEntity blockEntity) {
        super.tick(state, level, pos, blockEntity);
        if (blockEntity instanceof MouseBlockEntity be)
            be.serverTick();
    }

    @Override
    public MenuProvider getMenuProvider(BlockState state, Level level, BlockPos pos) {
        BlockEntity be = level.getBlockEntity(pos);
        return be instanceof MenuProvider mp ? mp : null;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide)
            return InteractionResult.SUCCESS;
        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof MenuProvider mp)
            player.openMenu(mp);
        return InteractionResult.sidedSuccess(level.isClientSide);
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
