package dev.createlitho.content.solder;

import dev.createlitho.registry.GeneratedItems;
import dev.createlitho.registry.ModItems;
import dev.createlitho.registry.ModBlockEntities;
import dev.createlitho.registry.ModRecipeTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public class SolderingStationBlockEntity extends BlockEntity implements MenuProvider {
    public static final int BASE = 0, PARTS_START = 1, PARTS = 8, SOLDER = 9, IRON = 10, OUTPUT = 11, SIZE = 12;

    public final ItemStackHandler inventory = new ItemStackHandler(SIZE) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return switch (slot) {
                case SOLDER -> stack.is(ModItems.SOLDER.get());
                case IRON -> stack.getItem() instanceof SolderingIronItem;
                case OUTPUT -> false;
                default -> true;
            };
        }
    };

    public SolderingStationBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SOLDERING_STATION.get(), pos, state);
    }

    public static SolderingRecipe.Input makeInput(ItemStackHandler inv) {
        List<ItemStack> parts = new ArrayList<>();
        for (int i = 0; i < PARTS; i++)
            parts.add(inv.getStackInSlot(PARTS_START + i));
        return new SolderingRecipe.Input(inv.getStackInSlot(BASE), parts);
    }

    /** Recipe matching the current contents (ignores solder/iron availability). */
    @Nullable
    public static RecipeHolder<SolderingRecipe> findRecipe(Level level, ItemStackHandler inv) {
        if (level == null || inv.getStackInSlot(BASE).isEmpty())
            return null;
        return level.getRecipeManager().getRecipeFor(ModRecipeTypes.SOLDERING.get(), makeInput(inv), level).orElse(null);
    }

    public static boolean canCraft(SolderingRecipe r, ItemStackHandler inv) {
        if (inv.getStackInSlot(SOLDER).getCount() < r.solder || !(inv.getStackInSlot(IRON).getItem() instanceof SolderingIronItem))
            return false;
        ItemStack out = inv.getStackInSlot(OUTPUT);
        return out.isEmpty() || (ItemStack.isSameItemSameComponents(out, r.result) && out.getCount() + r.result.getCount() <= out.getMaxStackSize());
    }

    /**
     * Called from the network handler when the player finished all joints in the screen.
     * Every burnt (overheated) joint adds its share of defect chance.
     */
    public void finishSoldering(Player player, net.minecraft.resources.ResourceLocation expected, int burnt) {
        RecipeHolder<SolderingRecipe> h = findRecipe(level, inventory);
        if (h == null || !h.id().equals(expected))
            return;
        SolderingRecipe r = h.value();
        if (!canCraft(r, inventory))
            return;
        burnt = Math.max(0, Math.min(r.joints, burnt));
        boolean defective = level.random.nextFloat() < burnt / (float) r.joints;
        ItemStack out = defective ? new ItemStack(GeneratedItems.ELECTRONIC_SCRAP.get()) : r.result.copy();
        ItemStack current = inventory.getStackInSlot(OUTPUT);
        if (!current.isEmpty() && !ItemStack.isSameItemSameComponents(current, out)) {
            player.getInventory().placeItemBackInInventory(out);
        } else {
            ItemStack grown = current.isEmpty() ? out : current.copyWithCount(current.getCount() + out.getCount());
            inventory.setStackInSlot(OUTPUT, grown);
        }
        inventory.getStackInSlot(BASE).shrink(1);
        for (int i = 0; i < PARTS; i++)
            inventory.getStackInSlot(PARTS_START + i).shrink(1);
        inventory.getStackInSlot(SOLDER).shrink(r.solder);
        ItemStack iron = inventory.getStackInSlot(IRON).copy();
        if (level instanceof ServerLevel sl)
            iron.hurtAndBreak(1, sl, null, item -> {});
        inventory.setStackInSlot(IRON, iron);
        setChanged();
        level.playSound(null, worldPosition, defective ? SoundEvents.FIRE_EXTINGUISH : SoundEvents.AMETHYST_BLOCK_CHIME,
                SoundSource.BLOCKS, 0.6f, defective ? 0.7f : 1.6f);
    }

    public void dropContents() {
        if (level == null)
            return;
        for (int i = 0; i < SIZE; i++)
            Containers.dropItemStack(level, worldPosition.getX() + .5, worldPosition.getY() + .5, worldPosition.getZ() + .5,
                    inventory.getStackInSlot(i).copy());
    }

    public boolean stillValid(Player player) {
        return level != null && level.getBlockEntity(worldPosition) == this
                && player.distanceToSqr(worldPosition.getX() + .5, worldPosition.getY() + .5, worldPosition.getZ() + .5) <= 64;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Inventory", inventory.serializeNBT(registries));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        inventory.deserializeNBT(registries, tag.getCompound("Inventory"));
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.createlitho.soldering_station");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new SolderingStationMenu(id, inv, this);
    }
}
