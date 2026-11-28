package dev.createlitho.content.litho;

import dev.createlitho.content.item.PhotomaskItem;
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

public class PhotolithographBlock extends HorizontalKineticMachineBlock<PhotolithographBlockEntity> {
    public final LithoTier tier;

    public PhotolithographBlock(Properties properties, LithoTier tier) {
        super(properties);
        this.tier = tier;
    }

    @Override
    public SpeedLevel getMinimumRequiredSpeedLevel() {
        return tier.minimumSpeed;
    }

    @Override
    public Class<PhotolithographBlockEntity> getBlockEntityClass() {
        return PhotolithographBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends PhotolithographBlockEntity> getBlockEntityType() {
        return ModBlockEntities.PHOTOLITHOGRAPH.get();
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty())
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        PhotolithographBlockEntity be = getBlockEntity(level, pos);
        if (be == null)
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;

        // masks: insert or swap
        if (stack.getItem() instanceof PhotomaskItem) {
            if (level.isClientSide)
                return ItemInteractionResult.SUCCESS;
            ItemStack old = be.getMask().copy();
            ItemStack single = stack.copyWithCount(1);
            be.getInventory().setStackInSlot(PhotolithographBlockEntity.MASK_SLOT, single);
            stack.shrink(1);
            if (!old.isEmpty())
                player.getInventory().placeItemBackInInventory(old);
            level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, .6f, 1.3f);
            return ItemInteractionResult.SUCCESS;
        }

        ItemStack remainder = be.insertWafers(stack, true);
        if (remainder.getCount() == stack.getCount())
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        if (!level.isClientSide) {
            remainder = be.insertWafers(stack.copy(), false);
            player.setItemInHand(hand, remainder);
            level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, .5f, 1f);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        PhotolithographBlockEntity be = getBlockEntity(level, pos);
        if (be == null)
            return InteractionResult.PASS;
        if (level.isClientSide)
            return InteractionResult.SUCCESS;
        boolean took = be.giveToPlayer(player, PhotolithographBlockEntity.OUTPUT_SLOT);
        if (!took && player.isShiftKeyDown())
            took = be.giveToPlayer(player, PhotolithographBlockEntity.MASK_SLOT);
        if (!took)
            took = be.giveToPlayer(player, PhotolithographBlockEntity.INPUT_SLOT);
        if (took)
            level.playSound(null, pos, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, .5f, 1f);
        return took ? InteractionResult.SUCCESS : InteractionResult.PASS;
    }
}
