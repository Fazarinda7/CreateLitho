package dev.createlitho.content.grower;

import dev.createlitho.content.clean.Cleanliness;
import dev.createlitho.registry.GeneratedItems;

import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import com.simibubi.create.content.processing.recipe.HeatCondition;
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

import java.util.ArrayList;
import java.util.List;

/**
 * Crystal grower (Czochralski puller). Needs rotation (pull & rotate the seed) and heat from a Create
 * blaze burner placed directly below. Inputs are melted in the crucible, the seed crystal is dipped in and slowly
 * pulled out while rotating, growing a monocrystal boule. The seed crystal is never consumed.
 */
public class CrystalGrowerBlockEntity extends ProcessingMachineBlockEntity {
    public static final int INPUT_SLOTS = 4;
    public static final int SEED_SLOT = 4;
    public static final int OUTPUT_SLOT = 5;

    private ResourceLocation recipeId;
    private RecipeHolder<CrystalGrowingRecipe> cachedRecipe;
    /** Result being grown - used by the renderer to pick the crystal look. */
    private ItemStack growing = ItemStack.EMPTY;
    private HeatCondition requiredHeat = HeatCondition.NONE;
    private final IItemHandler automation = new AutomationHandler();

    public CrystalGrowerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CRYSTAL_GROWER.get(), pos, state, 6);
    }

    @Override
    protected int getSlotLimit(int slot) {
        return slot == SEED_SLOT ? 1 : 64;
    }

    @Override
    public IItemHandler getAutomationHandler() {
        return automation;
    }

    public ItemStack getGrowingResult() {
        return growing;
    }

    public ItemStack getSeed() {
        return inventory.getStackInSlot(SEED_SLOT);
    }

    public HeatLevel getHeatLevel() {
        return level == null ? HeatLevel.NONE : BasinBlockEntity.getHeatLevelOf(level.getBlockState(worldPosition.below()));
    }

    private CrystalGrowingRecipe.Input makeInput() {
        List<ItemStack> items = new ArrayList<>(INPUT_SLOTS);
        for (int i = 0; i < INPUT_SLOTS; i++)
            items.add(inventory.getStackInSlot(i));
        return new CrystalGrowingRecipe.Input(items, inventory.getStackInSlot(SEED_SLOT));
    }

    @Nullable
    private RecipeHolder<CrystalGrowingRecipe> currentRecipe() {
        if (recipeId == null || level == null)
            return null;
        if (cachedRecipe == null || !cachedRecipe.id().equals(recipeId)) {
            cachedRecipe = null;
            for (RecipeHolder<CrystalGrowingRecipe> h : level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.CRYSTAL_GROWING.get()))
                if (h.id().equals(recipeId))
                    cachedRecipe = h;
        }
        return cachedRecipe;
    }

    @Override
    public Cleanliness requiredCleanliness() {
        return Cleanliness.CLEAN;
    }

    @Override
    protected void serverTick() {
        if (!active) {
            if (recipeCheckCooldown-- > 0)
                return;
            recipeCheckCooldown = 10;
            tryStart();
            if (!active)
                setRunning(false, Status.IDLE);
            return;
        }

        RecipeHolder<CrystalGrowingRecipe> holder = currentRecipe();
        CrystalGrowingRecipe.Input input = makeInput();
        if (holder == null || !holder.value().matches(input, level)) {
            reset();
            return;
        }
        CrystalGrowingRecipe recipe = holder.value();

        Status st = kineticStatus();
        if (st == null && !recipe.heat.testBlazeBurner(getHeatLevel()))
            st = Status.NO_HEAT;
        if (st == null && !canOutput(OUTPUT_SLOT, recipe.result))
            st = Status.OUTPUT_FULL;
        setRunning(st == null, st == null ? Status.WORKING : st);
        if (!running)
            return;

        progress += getWorkPerTick();
        if (progress >= processingTime) {
            recipe.consume(inventory, 0, INPUT_SLOTS);
            if (rollContamination())
                rejectContaminated(new ItemStack(GeneratedItems.SCRAP_BOULE.get()));
            else
                addOutput(OUTPUT_SLOT, recipe.assemble(input, level.registryAccess()));
            level.playSound(null, worldPosition, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.BLOCKS, 0.6f, 1.2f);
            reset();
            recipeCheckCooldown = 0;
        }
    }

    private void tryStart() {
        if (level == null)
            return;
        CrystalGrowingRecipe.Input input = makeInput();
        for (RecipeHolder<CrystalGrowingRecipe> h : level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.CRYSTAL_GROWING.get())) {
            if (!h.value().matches(input, level))
                continue;
            recipeId = h.id();
            cachedRecipe = h;
            active = true;
            progress = 0;
            processingTime = h.value().processingTime;
            growing = h.value().result.copy();
            requiredHeat = h.value().heat;
            sendData();
            return;
        }
    }

    private void reset() {
        active = false;
        running = false;
        progress = 0;
        recipeId = null;
        cachedRecipe = null;
        growing = ItemStack.EMPTY;
        requiredHeat = HeatCondition.NONE;
        status = Status.IDLE;
        sendData();
    }

    // ------------------------------------------------------------------ item validity
    public boolean isValidSeed(ItemStack stack) {
        if (level == null || stack.isEmpty())
            return false;
        for (RecipeHolder<CrystalGrowingRecipe> h : level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.CRYSTAL_GROWING.get()))
            if (h.value().acceptsAsSeed(stack))
                return true;
        return false;
    }

    public boolean isValidIngredient(ItemStack stack) {
        if (level == null || stack.isEmpty())
            return false;
        for (RecipeHolder<CrystalGrowingRecipe> h : level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.CRYSTAL_GROWING.get()))
            if (h.value().acceptsAsIngredient(stack))
                return true;
        return false;
    }

    /** Inserts as much of the stack as possible (used by players and automation). Returns the remainder. */
    public ItemStack insert(ItemStack stack, boolean simulate) {
        ItemStack remainder = stack;
        for (int i = 0; i < automation.getSlots() && !remainder.isEmpty(); i++)
            remainder = automation.insertItem(i, remainder, simulate);
        return remainder;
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
            return CrystalGrowerBlockEntity.this.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            if (slot == SEED_SLOT)
                return isValidSeed(stack);
            if (slot >= INPUT_SLOTS)
                return false;
            if (!isValidIngredient(stack))
                return false;
            // each item type may only occupy one input slot, so different ingredients (e.g. dopant) always fit
            for (int i = 0; i < INPUT_SLOTS; i++) {
                if (i == slot)
                    continue;
                if (ItemStack.isSameItemSameComponents(inventory.getStackInSlot(i), stack))
                    return false;
            }
            return true;
        }
    }

    // ------------------------------------------------------------------ sync
    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        if (recipeId != null)
            tag.putString("Recipe", recipeId.toString());
        if (!growing.isEmpty())
            tag.put("Growing", growing.save(registries));
        tag.putString("Heat", requiredHeat.getSerializedName());
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        recipeId = tag.contains("Recipe") ? ResourceLocation.tryParse(tag.getString("Recipe")) : null;
        growing = tag.contains("Growing") ? ItemStack.parseOptional(registries, tag.getCompound("Growing")) : ItemStack.EMPTY;
        requiredHeat = HeatCondition.NONE;
        for (HeatCondition c : HeatCondition.values())
            if (c.getSerializedName().equals(tag.getString("Heat")))
                requiredHeat = c;
    }

    // ------------------------------------------------------------------ goggles
    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        tooltip.add(indent(0).append(Component.translatable("block.createlitho.crystal_grower")));
        addStatusLines(tooltip);
        if (active && !growing.isEmpty())
            addStackLine(tooltip, "goggles.createlitho.growing", growing);
        if (active && requiredHeat != HeatCondition.NONE)
            tooltip.add(indent(1).append(Component.translatable("goggles.createlitho.heat_required")
                    .withStyle(ChatFormatting.GRAY)).append(" ")
                    .append(Component.translatable("goggles.createlitho.heat." + requiredHeat.getSerializedName())
                            .withStyle(requiredHeat.testBlazeBurner(getHeatLevel()) ? ChatFormatting.GREEN : ChatFormatting.RED)));
        for (int i = 0; i < INPUT_SLOTS; i++)
            addStackLine(tooltip, "goggles.createlitho.input", inventory.getStackInSlot(i));
        addStackLine(tooltip, "goggles.createlitho.seed", inventory.getStackInSlot(SEED_SLOT));
        addStackLine(tooltip, "goggles.createlitho.output", inventory.getStackInSlot(OUTPUT_SLOT));
        tooltip.add(Component.empty());
        super.addToGoggleTooltip(tooltip, isPlayerSneaking);
        return true;
    }
}
