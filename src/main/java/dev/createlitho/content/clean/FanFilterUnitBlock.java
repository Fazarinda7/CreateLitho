package dev.createlitho.content.clean;

import com.simibubi.create.content.kinetics.base.KineticBlock;
import com.simibubi.create.foundation.block.IBE;
import dev.createlitho.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Fan Filter Unit: ceiling module that blows filtered air down into a clean zone.
 * Driven by a shaft from above, needs a filter cartridge.
 */
public class FanFilterUnitBlock extends KineticBlock implements IBE<FanFilterUnitBlockEntity> {
    public FanFilterUnitBlock(Properties properties) {
        super(properties);
    }

    @Override
    public Direction.Axis getRotationAxis(BlockState state) {
        return Direction.Axis.Y;
    }

    @Override
    public boolean hasShaftTowards(LevelReader world, BlockPos pos, BlockState state, Direction face) {
        return face == Direction.UP;
    }

    @Override
    public Class<FanFilterUnitBlockEntity> getBlockEntityClass() {
        return FanFilterUnitBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends FanFilterUnitBlockEntity> getBlockEntityType() {
        return ModBlockEntities.FAN_FILTER_UNIT.get();
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        if (!(stack.getItem() instanceof FilterItem))
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        FanFilterUnitBlockEntity be = getBlockEntity(level, pos);
        if (be == null)
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        if (!level.isClientSide) {
            ItemStack old = be.getFilter().copy();
            be.setFilter(stack.copyWithCount(1));
            stack.shrink(1);
            if (!old.isEmpty())
                player.getInventory().placeItemBackInInventory(old);
            level.playSound(null, pos, SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.BLOCKS, 0.8f, 1.2f);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!player.isShiftKeyDown())
            return InteractionResult.PASS;
        FanFilterUnitBlockEntity be = getBlockEntity(level, pos);
        if (be == null || be.getFilter().isEmpty())
            return InteractionResult.PASS;
        if (!level.isClientSide) {
            player.getInventory().placeItemBackInInventory(be.getFilter().copy());
            be.setFilter(ItemStack.EMPTY);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
