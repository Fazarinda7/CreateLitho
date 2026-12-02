package dev.createlitho.computer.chassis;

import com.simibubi.create.foundation.block.IBE;
import dev.createlitho.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A desktop computer case in the style of the 1990s-2000s. The side panel opens to expose the motherboard and
 * installed components; the case works with the panel on or off. The side panel comes in two variants (clear
 * or vented) and the case can be painted in the standard Minecraft dye colours.
 */
public class ComputerCaseBlock extends Block implements IBE<ComputerCaseBlockEntity> {
    public static final BooleanProperty OPEN = BooleanProperty.create("open");
    public static final EnumProperty<Panel> PANEL = EnumProperty.create("panel", Panel.class);
    /** 0..15, one of the standard Minecraft dye colours (no arbitrary mixing). */
    public static final IntegerProperty COLOR = IntegerProperty.create("color");

    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 16, 16);

    public ComputerCaseBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(OPEN, false).setValue(PANEL, Panel.VENTED).setValue(COLOR, 0));
    }

    public enum Panel implements net.minecraft.util.StringRepresentable {
        CLEAR,
        VENTED;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder.add(OPEN, PANEL, COLOR));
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
    public Class<ComputerCaseBlockEntity> getBlockEntityClass() {
        return ComputerCaseBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends ComputerCaseBlockEntity> getBlockEntityType() {
        return ModBlockEntities.COMPUTER_CASE.get();
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, BlockEntity blockEntity) {
        super.tick(state, level, pos, blockEntity);
        if (blockEntity instanceof ComputerCaseBlockEntity be)
            be.serverTick();
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof ComputerCaseBlockEntity be)
            be.dropContents();
        super.onRemove(state, level, pos, newState, moved);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        // Dye recolours the case in the standard Minecraft palette.
        if (!stack.isEmpty() && stack.getItem() instanceof net.minecraft.world.item.DyeItem dyeItem) {
            if (level.isClientSide)
                return ItemInteractionResult.SUCCESS;
            int color = dyeColorIndex(dyeItem);
            level.setBlock(pos, state.setValue(COLOR, color), 3);
            level.playSound(null, pos, net.minecraft.sounds.SoundEvents.ITEM_FRAME_ADD_ITEM,
                    net.minecraft.sounds.SoundSource.BLOCKS, 0.6f, 1.0f);
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    private static int dyeColorIndex(net.minecraft.world.item.DyeItem dye) {
        net.minecraft.world.item.DyeColor color = dye.getDyeColor();
        return color == null ? 0 : color.getId();
    }
}
