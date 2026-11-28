package dev.createlitho.content.grower;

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

public class CrystalGrowerBlock extends HorizontalKineticMachineBlock<CrystalGrowerBlockEntity> {
    public CrystalGrowerBlock(Properties properties) {
        super(properties);
    }

    @Override
    public Class<CrystalGrowerBlockEntity> getBlockEntityClass() {
        return CrystalGrowerBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends CrystalGrowerBlockEntity> getBlockEntityType() {
        return ModBlockEntities.CRYSTAL_GROWER.get();
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty())
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        CrystalGrowerBlockEntity be = getBlockEntity(level, pos);
        if (be == null)
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        ItemStack remainder = be.insert(stack, true);
        if (remainder.getCount() == stack.getCount())
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        if (!level.isClientSide) {
            remainder = be.insert(stack.copy(), false);
            player.setItemInHand(hand, remainder);
            level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, .5f, 1f);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        CrystalGrowerBlockEntity be = getBlockEntity(level, pos);
        if (be == null)
            return InteractionResult.PASS;
        if (level.isClientSide)
            return InteractionResult.SUCCESS;
        boolean took = be.giveToPlayer(player, CrystalGrowerBlockEntity.OUTPUT_SLOT);
        if (!took && player.isShiftKeyDown())
            took = be.giveToPlayer(player, CrystalGrowerBlockEntity.SEED_SLOT);
        for (int i = CrystalGrowerBlockEntity.INPUT_SLOTS - 1; i >= 0 && !took; i--)
            took = be.giveToPlayer(player, i);
        if (took)
            level.playSound(null, pos, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, .5f, 1f);
        return took ? InteractionResult.SUCCESS : InteractionResult.PASS;
    }
}
