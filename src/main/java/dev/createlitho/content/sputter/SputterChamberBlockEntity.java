package dev.createlitho.content.sputter;

import dev.createlitho.content.clean.Cleanliness;
import dev.createlitho.content.machine.ProcessingMachineBlockEntity;
import dev.createlitho.registry.GeneratedItems;
import dev.createlitho.registry.ModBlockEntities;
import dev.createlitho.registry.ModRecipeTypes;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Magnetron sputter chamber: vacuum pump driven by rotation, plasma erodes the target onto the substrate. */
public class SputterChamberBlockEntity extends ProcessingMachineBlockEntity {
    public static final int INPUT_SLOT = 0;
    public static final int TARGET_SLOT = 1;
    public static final int OUTPUT_SLOT = 2;

    private ResourceLocation recipeId;
    private RecipeHolder<SputteringRecipe> cachedRecipe;
    private final IItemHandler automation = new Automation();

    public SputterChamberBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SPUTTER_CHAMBER.get(), pos, state, 3);
    }

    @Override
    public Cleanliness requiredCleanliness() {
        return Cleanliness.CLEAN;
    }

    @Override
    protected int getSlotLimit(int slot) {
        return switch (slot) {
            case INPUT_SLOT -> 16;
            case TARGET_SLOT -> 1;
            default -> 64;
        };
    }

    @Override
    public IItemHandler getAutomationHandler() {
        return automation;
    }

    public ItemStack getSubstrate() {
        return inventory.getStackInSlot(INPUT_SLOT);
    }

    public ItemStack getTarget() {
        return inventory.getStackInSlot(TARGET_SLOT);
    }

    public ItemStack getOutput() {
        return inventory.getStackInSlot(OUTPUT_SLOT);
    }

    private SputteringRecipe.Input makeInput() {
        return new SputteringRecipe.Input(getSubstrate(), getTarget());
    }

    @Nullable
    private RecipeHolder<SputteringRecipe> currentRecipe() {
        if (recipeId == null || level == null)
            return null;
        if (cachedRecipe == null || !cachedRecipe.id().equals(recipeId)) {
            cachedRecipe = null;
            for (RecipeHolder<SputteringRecipe> h : level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.SPUTTERING.get()))
                if (h.id().equals(recipeId))
                    cachedRecipe = h;
        }
        return cachedRecipe;
    }

    @Override
    protected void serverTick() {
        if (!active) {
            if (recipeCheckCooldown-- > 0)
                return;
            recipeCheckCooldown = 10;
            Status why = tryStart();
            if (!active)
                setRunning(false, why);
            return;
        }
        RecipeHolder<SputteringRecipe> holder = currentRecipe();
        SputteringRecipe.Input input = makeInput();
        if (holder == null || !holder.value().matches(input, level)) {
            reset();
            return;
        }
        SputteringRecipe recipe = holder.value();
        Status st = kineticStatus();
        if (st == null && !canOutput(OUTPUT_SLOT, recipe.result))
            st = Status.OUTPUT_FULL;
        setRunning(st == null, st == null ? Status.WORKING : st);
        if (!running)
            return;
        progress += getWorkPerTick();
        if (progress >= processingTime)
            finish(recipe, input);
    }

    private void finish(SputteringRecipe recipe, SputteringRecipe.Input input) {
        ItemStack result = recipe.assemble(input, level.registryAccess());
        ItemStack substrate = getSubstrate().copy();
        substrate.shrink(1);
        inventory.setStackInSlot(INPUT_SLOT, substrate);
        if (rollContamination())
            rejectContaminated(new ItemStack(GeneratedItems.SCRAP_SUBSTRATE.get()));
        else
            addOutput(OUTPUT_SLOT, result);
        ItemStack target = getTarget();
        if (target.isDamageableItem()) {
            ItemStack worn = target.copy();
            worn.setDamageValue(worn.getDamageValue() + 1);
            if (worn.getDamageValue() >= worn.getMaxDamage()) {
                worn = ItemStack.EMPTY;
                level.playSound(null, worldPosition, SoundEvents.ITEM_BREAK, SoundSource.BLOCKS, 0.6f, 0.8f);
            }
            inventory.setStackInSlot(TARGET_SLOT, worn);
        }
        level.playSound(null, worldPosition, SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), SoundSource.BLOCKS, 0.15f, 1.8f);
        reset();
        recipeCheckCooldown = 0;
    }

    private Status tryStart() {
        if (level == null || getSubstrate().isEmpty())
            return Status.IDLE;
        if (getTarget().isEmpty())
            return Status.NO_TARGET;
        SputteringRecipe.Input input = makeInput();
        for (RecipeHolder<SputteringRecipe> h : level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.SPUTTERING.get())) {
            if (!h.value().matches(input, level))
                continue;
            recipeId = h.id();
            cachedRecipe = h;
            active = true;
            progress = 0;
            processingTime = h.value().processingTime;
            sendData();
            return Status.WORKING;
        }
        return Status.INVALID;
    }

    private void reset() {
        active = false;
        running = false;
        progress = 0;
        recipeId = null;
        cachedRecipe = null;
        status = Status.IDLE;
        sendData();
    }

    public boolean isValidSubstrate(ItemStack stack) {
        if (level == null || stack.isEmpty() || stack.getItem() instanceof SputterTargetItem)
            return false;
        for (RecipeHolder<SputteringRecipe> h : level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.SPUTTERING.get()))
            if (h.value().ingredient.test(stack))
                return true;
        return false;
    }

    public boolean isValidTarget(ItemStack stack) {
        return stack.getItem() instanceof SputterTargetItem;
    }

    public ItemStack insertSubstrate(ItemStack stack, boolean simulate) {
        return automation.insertItem(INPUT_SLOT, stack, simulate);
    }

    private class Automation implements IItemHandler {
        @Override
        public int getSlots() {
            return inventory.getSlots();
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return inventory.getStackInSlot(slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (!isItemValid(slot, stack))
                return stack;
            return inventory.insertItem(slot, stack, simulate);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (slot != OUTPUT_SLOT)
                return ItemStack.EMPTY;
            return inventory.extractItem(slot, amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            return SputterChamberBlockEntity.this.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return switch (slot) {
                case INPUT_SLOT -> isValidSubstrate(stack);
                case TARGET_SLOT -> isValidTarget(stack);
                default -> false;
            };
        }
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        if (recipeId != null)
            tag.putString("Recipe", recipeId.toString());
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        recipeId = tag.contains("Recipe") ? ResourceLocation.tryParse(tag.getString("Recipe")) : null;
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        tooltip.add(indent(0).append(Component.translatable("block.createlitho.sputter_chamber")));
        addStatusLines(tooltip);
        addStackLine(tooltip, "goggles.createlitho.input", getSubstrate());
        ItemStack target = getTarget();
        if (!target.isEmpty())
            tooltip.add(indent(1).append(Component.translatable("goggles.createlitho.target").withStyle(ChatFormatting.DARK_GRAY))
                    .append(" ").append(target.getHoverName().copy().withStyle(ChatFormatting.WHITE))
                    .append(Component.literal(" (" + (target.getMaxDamage() - target.getDamageValue()) + ")").withStyle(ChatFormatting.DARK_GRAY)));
        addStackLine(tooltip, "goggles.createlitho.output", getOutput());
        super.addToGoggleTooltip(tooltip, isPlayerSneaking);
        return true;
    }
}
