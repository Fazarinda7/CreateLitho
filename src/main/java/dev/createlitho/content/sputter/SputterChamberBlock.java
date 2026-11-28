package dev.createlitho.content.sputter;

import com.simibubi.create.content.kinetics.base.IRotate.SpeedLevel;
import dev.createlitho.content.machine.HorizontalKineticMachineBlock;
import dev.createlitho.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public class SputterChamberBlock extends HorizontalKineticMachineBlock<SputterChamberBlockEntity> {
    public SputterChamberBlock(Properties properties) {
        super(properties);
    }

    @Override
    public SpeedLevel getMinimumRequiredSpeedLevel() {
        return SpeedLevel.MEDIUM;
    }

    @Override
    public Class<SputterChamberBlockEntity> getBlockEntityClass() {
        return SputterChamberBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends SputterChamberBlockEntity> getBlockEntityType() {
        return ModBlockEntities.SPUTTER_CHAMBER.get();
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty())
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        SputterChamberBlockEntity be = getBlockEntity(level, pos);
        if (be == null)
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        if (stack.getItem() instanceof SputterTargetItem) {
            if (!level.isClientSide) {
                ItemStack old = be.getTarget().copy();
                be.getInventory().setStackInSlot(SputterChamberBlockEntity.TARGET_SLOT, stack.copyWithCount(1));
                stack.shrink(1);
                if (!old.isEmpty())
                    player.getInventory().placeItemBackInInventory(old);
                level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, .6f, .8f);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        ItemStack remainder = be.insertSubstrate(stack, true);
        if (remainder.getCount() == stack.getCount())
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        if (!level.isClientSide) {
            player.setItemInHand(hand, be.insertSubstrate(stack.copy(), false));
            level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, .5f, 1f);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        SputterChamberBlockEntity be = getBlockEntity(level, pos);
        if (be == null)
            return InteractionResult.PASS;
        if (level.isClientSide)
            return InteractionResult.SUCCESS;
        boolean took = be.giveToPlayer(player, SputterChamberBlockEntity.OUTPUT_SLOT);
        if (!took && player.isShiftKeyDown())
            took = be.giveToPlayer(player, SputterChamberBlockEntity.TARGET_SLOT);
        if (!took)
            took = be.giveToPlayer(player, SputterChamberBlockEntity.INPUT_SLOT);
        if (took)
            level.playSound(null, pos, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, .5f, 1f);
        return took ? InteractionResult.SUCCESS : InteractionResult.PASS;
    }
}
