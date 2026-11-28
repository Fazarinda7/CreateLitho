package dev.createlitho.computer.peripheral;

import com.simibubi.create.foundation.block.IBE;
import dev.createlitho.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.phys.BlockHitResult;

/** A keyboard block. Right-click to open the typing GUI. */
public class KeyboardBlock extends Block implements IBE<KeyboardBlockEntity> {
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 8, 16);

    public KeyboardBlock(Properties properties) {
        super(properties);
    }

    @Override
    public Class<KeyboardBlockEntity> getBlockEntityClass() {
        return KeyboardBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends KeyboardBlockEntity> getBlockEntityType() {
        return ModBlockEntities.KEYBOARD.get();
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, BlockEntity blockEntity) {
        super.tick(state, level, pos, blockEntity);
        if (blockEntity instanceof KeyboardBlockEntity be)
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
        if (be instanceof KeyboardBlockEntity kbe)
            player.openMenu(kbe);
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
