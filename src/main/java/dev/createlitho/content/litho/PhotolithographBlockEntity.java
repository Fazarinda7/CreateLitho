package dev.createlitho.content.litho;

import dev.createlitho.content.clean.Cleanliness;
import dev.createlitho.registry.GeneratedItems;

import dev.createlitho.content.item.PhotomaskItem;
import dev.createlitho.content.machine.ProcessingMachineBlockEntity;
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

/**
 * Photolithograph of any technology tier. Exposes resist-coated wafers through the inserted photomask.
 * The tier decides which recipes are possible, how fast exposures run and how quickly masks wear out.
 */
public class PhotolithographBlockEntity extends ProcessingMachineBlockEntity {
    public static final int INPUT_SLOT = 0;
    public static final int MASK_SLOT = 1;
    public static final int OUTPUT_SLOT = 2;

    private ResourceLocation recipeId;
    private RecipeHolder<PhotolithographyRecipe> cachedRecipe;
    /** Number of finished exposures - used by renderers for small visual variations. */
    private int exposureCount;
    private final IItemHandler automation = new AutomationHandler();

    public PhotolithographBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.PHOTOLITHOGRAPH.get(), pos, state, 3);
    }

    public LithoTier getTier() {
        return getBlockState().getBlock() instanceof PhotolithographBlock b ? b.tier : LithoTier.CONTACT;
    }

    @Override
    public Cleanliness requiredCleanliness() {
        return getTier().cleanliness;
    }

    @Override
    protected float getSpeedMultiplier() {
        return getTier().speedMultiplier;
    }

    @Override
    protected int getSlotLimit(int slot) {
        return switch (slot) {
            case INPUT_SLOT -> 16;
            case MASK_SLOT -> 1;
            default -> 64;
        };
    }

    @Override
    public IItemHandler getAutomationHandler() {
        return automation;
    }

    public ItemStack getWafer() {
        return inventory.getStackInSlot(INPUT_SLOT);
    }

    public ItemStack getMask() {
        return inventory.getStackInSlot(MASK_SLOT);
    }

    public ItemStack getOutput() {
        return inventory.getStackInSlot(OUTPUT_SLOT);
    }

    public int getExposureCount() {
        return exposureCount;
    }

    private PhotolithographyRecipe.Input makeInput() {
        return new PhotolithographyRecipe.Input(inventory.getStackInSlot(INPUT_SLOT), inventory.getStackInSlot(MASK_SLOT));
    }

    @Nullable
    private RecipeHolder<PhotolithographyRecipe> currentRecipe() {
        if (recipeId == null || level == null)
            return null;
        if (cachedRecipe == null || !cachedRecipe.id().equals(recipeId)) {
            cachedRecipe = null;
            for (RecipeHolder<PhotolithographyRecipe> h : level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.PHOTOLITHOGRAPHY.get()))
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

        RecipeHolder<PhotolithographyRecipe> holder = currentRecipe();
        PhotolithographyRecipe.Input input = makeInput();
        if (holder == null || !holder.value().matches(input, level) || holder.value().minTier > getTier().level) {
            reset();
            return;
        }
        PhotolithographyRecipe recipe = holder.value();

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

    private void finish(PhotolithographyRecipe recipe, PhotolithographyRecipe.Input input) {
        ItemStack result = recipe.assemble(input, level.registryAccess());
        ItemStack wafer = inventory.getStackInSlot(INPUT_SLOT).copy();
        wafer.shrink(1);
        inventory.setStackInSlot(INPUT_SLOT, wafer);
        if (rollContamination())
            rejectContaminated(new ItemStack(GeneratedItems.SCRAP_SUBSTRATE.get()));
        else
            addOutput(OUTPUT_SLOT, result);

        // mask wear: contact printing damages the mask every time, projection tools only occasionally
        ItemStack mask = inventory.getStackInSlot(MASK_SLOT);
        if (mask.isDamageableItem() && level.random.nextFloat() < getTier().maskWearChance) {
            ItemStack worn = mask.copy();
            worn.setDamageValue(worn.getDamageValue() + 1);
            if (worn.getDamageValue() >= worn.getMaxDamage()) {
                worn = ItemStack.EMPTY;
                level.playSound(null, worldPosition, SoundEvents.GLASS_BREAK, SoundSource.BLOCKS, 0.7f, 1.4f);
            }
            inventory.setStackInSlot(MASK_SLOT, worn);
        }
        exposureCount++;
        float pitch = switch (getTier()) {
            case CONTACT -> 0.8f;
            case STEPPER -> 1.2f;
            case EUV -> 1.7f;
        };
        level.playSound(null, worldPosition, SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 0.2f, pitch);
        reset();
        recipeCheckCooldown = 0;
    }

    /** Finds a recipe and starts it. Returns the reason if nothing could be started. */
    private Status tryStart() {
        if (level == null)
            return Status.IDLE;
        ItemStack wafer = inventory.getStackInSlot(INPUT_SLOT);
        if (wafer.isEmpty())
            return Status.IDLE;
        if (inventory.getStackInSlot(MASK_SLOT).isEmpty())
            return Status.NO_MASK;
        PhotolithographyRecipe.Input input = makeInput();
        boolean tierTooLow = false;
        for (RecipeHolder<PhotolithographyRecipe> h : level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.PHOTOLITHOGRAPHY.get())) {
            if (!h.value().matches(input, level))
                continue;
            if (h.value().minTier > getTier().level) {
                tierTooLow = true;
                continue;
            }
            recipeId = h.id();
            cachedRecipe = h;
            active = true;
            progress = 0;
            processingTime = h.value().processingTime;
            sendData();
            return Status.WORKING;
        }
        return tierTooLow ? Status.RESOLUTION_TOO_LOW : Status.INVALID;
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

    // ------------------------------------------------------------------ item validity
    public boolean isValidWafer(ItemStack stack) {
        if (level == null || stack.isEmpty() || stack.getItem() instanceof PhotomaskItem)
            return false;
        for (RecipeHolder<PhotolithographyRecipe> h : level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.PHOTOLITHOGRAPHY.get()))
            if (h.value().ingredient.test(stack))
                return true;
        return false;
    }

    public boolean isValidMask(ItemStack stack) {
        if (level == null || stack.isEmpty())
            return false;
        if (stack.getItem() instanceof PhotomaskItem)
            return true;
        for (RecipeHolder<PhotolithographyRecipe> h : level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.PHOTOLITHOGRAPHY.get()))
            if (h.value().mask.test(stack))
                return true;
        return false;
    }

    public ItemStack insertWafers(ItemStack stack, boolean simulate) {
        return automation.insertItem(INPUT_SLOT, stack, simulate);
    }

    private class AutomationHandler implements IItemHandler {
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
            return PhotolithographBlockEntity.this.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return switch (slot) {
                case INPUT_SLOT -> isValidWafer(stack);
                case MASK_SLOT -> isValidMask(stack);
                default -> false;
            };
        }
    }

    // ------------------------------------------------------------------ sync
    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        if (recipeId != null)
            tag.putString("Recipe", recipeId.toString());
        tag.putInt("Exposures", exposureCount);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        recipeId = tag.contains("Recipe") ? ResourceLocation.tryParse(tag.getString("Recipe")) : null;
        exposureCount = tag.getInt("Exposures");
    }

    // ------------------------------------------------------------------ goggles
    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        LithoTier tier = getTier();
        tooltip.add(indent(0).append(Component.translatable(tier.machineTranslationKey())));
        tooltip.add(indent(1).append(Component.translatable("goggles.createlitho.technology." + tier.id)
                .withStyle(tier.chatColor)));
        addStatusLines(tooltip);
        addStackLine(tooltip, "goggles.createlitho.input", getWafer());
        ItemStack mask = getMask();
        if (!mask.isEmpty()) {
            addStackLine(tooltip, "goggles.createlitho.mask", mask);
            if (mask.isDamageableItem())
                tooltip.add(indent(2).append(Component.translatable("tooltip.createlitho.mask.integrity",
                        mask.getMaxDamage() - mask.getDamageValue(), mask.getMaxDamage()).withStyle(ChatFormatting.DARK_GRAY)));
        }
        addStackLine(tooltip, "goggles.createlitho.output", getOutput());
        tooltip.add(Component.empty());
        super.addToGoggleTooltip(tooltip, isPlayerSneaking);
        return true;
    }
}
