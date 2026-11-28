package dev.createlitho.content.machine;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

import dev.createlitho.content.clean.CleanRoom;
import dev.createlitho.content.clean.Cleanliness;

import java.util.List;

/**
 * Shared logic of the mod's kinetic processing machines:
 * an internal inventory, work progress driven by rotation speed, client-side progress prediction
 * for smooth animations and Create goggle information.
 */
public abstract class ProcessingMachineBlockEntity extends KineticBlockEntity {
    protected final ItemStackHandler inventory;
    protected float progress;
    protected int processingTime = 1;
    /** A recipe is loaded and being processed (may be paused). */
    protected boolean active;
    /** Work is actually advancing this tick (speed, heat, output ok). Synced for animations. */
    protected boolean running;
    protected int recipeCheckCooldown;
    protected Status status = Status.IDLE;
    /** Evaluated air cleanliness around the machine (synced for goggles / renderers). */
    protected Cleanliness cleanliness = Cleanliness.NONE;
    protected int ungownedPeople;
    private int cleanCheckTimer;

    public enum Status {
        IDLE(ChatFormatting.GRAY), WORKING(ChatFormatting.GREEN), NO_ROTATION(ChatFormatting.RED),
        TOO_SLOW(ChatFormatting.GOLD), NO_HEAT(ChatFormatting.GOLD), OUTPUT_FULL(ChatFormatting.GOLD),
        NO_MASK(ChatFormatting.GOLD), NO_TARGET(ChatFormatting.GOLD), RESOLUTION_TOO_LOW(ChatFormatting.RED), INVALID(ChatFormatting.RED);

        public final ChatFormatting color;

        Status(ChatFormatting color) {
            this.color = color;
        }
    }

    protected ProcessingMachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, int slots) {
        super(type, pos, state);
        this.inventory = new ItemStackHandler(slots) {
            @Override
            protected void onContentsChanged(int slot) {
                setChanged();
                if (level != null && !level.isClientSide) {
                    recipeCheckCooldown = 0;
                    sendData();
                }
            }

            @Override
            public int getSlotLimit(int slot) {
                return ProcessingMachineBlockEntity.this.getSlotLimit(slot);
            }
        };
    }

    protected abstract int getSlotLimit(int slot);

    public abstract IItemHandler getAutomationHandler();

    /** Work units per tick at the current speed. */
    public float getWorkPerTick() {
        float speed = Math.abs(getSpeed());
        if (speed == 0 || !isSpeedRequirementFulfilled() || isOverStressed())
            return 0;
        return Math.min(speed / 32f, 8f) * getSpeedMultiplier();
    }

    protected float getSpeedMultiplier() {
        return 1f;
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null)
            return;
        if (level.isClientSide) {
            if (active && running)
                progress = Math.min(progress + getWorkPerTick(), processingTime);
            clientTick();
            return;
        }
        updateCleanliness();
        serverTick();
    }

    // ------------------------------------------------------------------ cleanliness
    /** Cleanliness this machine needs for contamination-free products. */
    public Cleanliness requiredCleanliness() {
        return Cleanliness.NONE;
    }

    public Cleanliness getCleanliness() {
        return cleanliness;
    }

    public float getContaminationChance() {
        return Cleanliness.contaminationChance(cleanliness, requiredCleanliness());
    }

    /** Rolls whether the product that is just finishing got contaminated. */
    protected boolean rollContamination() {
        return level != null && level.random.nextFloat() < getContaminationChance();
    }

    /** Contaminated products are rejected: ejected out of the working side instead of the output slot. */
    protected void rejectContaminated(ItemStack scrap) {
        if (level == null)
            return;
        net.minecraft.core.Direction front = getBlockState().hasProperty(HorizontalKineticMachineBlock.FACING)
                ? getBlockState().getValue(HorizontalKineticMachineBlock.FACING) : net.minecraft.core.Direction.UP;
        net.minecraft.world.level.block.Block.popResourceFromFace(level, worldPosition, front, scrap);
        level.playSound(null, worldPosition, net.minecraft.sounds.SoundEvents.CHAIN_BREAK,
                net.minecraft.sounds.SoundSource.BLOCKS, 0.5f, 0.6f);
    }

    private void updateCleanliness() {
        if (requiredCleanliness() == Cleanliness.NONE || cleanCheckTimer-- > 0)
            return;
        cleanCheckTimer = 20;
        CleanRoom.Result r = CleanRoom.evaluate(level, worldPosition);
        if (r.cleanliness() != cleanliness || r.ungownedPeople() != ungownedPeople) {
            cleanliness = r.cleanliness();
            ungownedPeople = r.ungownedPeople();
            sendData();
        }
    }

    protected void addCleanlinessLines(List<Component> tooltip) {
        Cleanliness req = requiredCleanliness();
        if (req == Cleanliness.NONE)
            return;
        tooltip.add(indent(1).append(Component.translatable("goggles.createlitho.air").withStyle(ChatFormatting.GRAY))
                .append(" ").append(cleanliness.displayName()));
        if (!cleanliness.satisfies(req)) {
            tooltip.add(indent(2).append(Component.translatable("goggles.createlitho.air.required", req.displayName())
                    .withStyle(ChatFormatting.DARK_GRAY)));
            tooltip.add(indent(2).append(Component.translatable("goggles.createlitho.air.contamination",
                    Math.round(getContaminationChance() * 100)).withStyle(ChatFormatting.RED)));
        }
        if (ungownedPeople > 0)
            tooltip.add(indent(2).append(Component.translatable("goggles.createlitho.air.people", ungownedPeople)
                    .withStyle(ChatFormatting.GOLD)));
    }

    protected abstract void serverTick();

    protected void clientTick() {}

    /** Updates the synced running/status flags and notifies clients when they change. */
    protected void setRunning(boolean running, Status status) {
        if (this.running != running || this.status != status) {
            this.running = running;
            this.status = status;
            sendData();
        }
    }

    public float getProgressFraction(float partialTicks) {
        if (!active)
            return 0;
        float p = progress + (running ? getWorkPerTick() * partialTicks : 0);
        return Math.min(1f, p / Math.max(1, processingTime));
    }

    public boolean isActive() {
        return active;
    }

    public boolean isRunning() {
        return running;
    }

    public Status getStatus() {
        return status;
    }

    public ItemStackHandler getInventory() {
        return inventory;
    }

    /** Status line taking speed & stress into account. */
    protected Status kineticStatus() {
        if (getSpeed() == 0 || isOverStressed())
            return Status.NO_ROTATION;
        if (!isSpeedRequirementFulfilled())
            return Status.TOO_SLOW;
        return null;
    }

    protected boolean canOutput(int slot, ItemStack result) {
        ItemStack out = inventory.getStackInSlot(slot);
        if (out.isEmpty())
            return true;
        return ItemStack.isSameItemSameComponents(out, result)
                && out.getCount() + result.getCount() <= Math.min(out.getMaxStackSize(), getSlotLimit(slot));
    }

    protected void addOutput(int slot, ItemStack result) {
        ItemStack out = inventory.getStackInSlot(slot);
        if (out.isEmpty())
            inventory.setStackInSlot(slot, result.copy());
        else {
            ItemStack grown = out.copy();
            grown.grow(result.getCount());
            inventory.setStackInSlot(slot, grown);
        }
    }

    /** Moves an inventory slot's content into the player's inventory. Returns true if something was taken. */
    public boolean giveToPlayer(Player player, int slot) {
        ItemStack stack = inventory.getStackInSlot(slot);
        if (stack.isEmpty())
            return false;
        player.getInventory().placeItemBackInInventory(stack.copy());
        inventory.setStackInSlot(slot, ItemStack.EMPTY);
        return true;
    }

    @Override
    public void destroy() {
        super.destroy();
        if (level == null)
            return;
        for (int i = 0; i < inventory.getSlots(); i++)
            Containers.dropItemStack(level, worldPosition.getX() + .5, worldPosition.getY() + .5,
                    worldPosition.getZ() + .5, inventory.getStackInSlot(i).copy());
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.put("Inventory", inventory.serializeNBT(registries));
        tag.putFloat("Progress", progress);
        tag.putInt("ProcessingTime", processingTime);
        tag.putBoolean("Active", active);
        tag.putBoolean("Running", running);
        tag.putString("Status", status.name());
        tag.putString("Cleanliness", cleanliness.key());
        tag.putInt("UngownedPeople", ungownedPeople);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        inventory.deserializeNBT(registries, tag.getCompound("Inventory"));
        float newProgress = tag.getFloat("Progress");
        // keep the smoother client-side prediction unless the server is far off / restarted
        if (!clientPacket || Math.abs(newProgress - progress) > 40 || newProgress < progress - 1 || !tag.getBoolean("Active"))
            progress = newProgress;
        processingTime = Math.max(1, tag.getInt("ProcessingTime"));
        active = tag.getBoolean("Active");
        running = tag.getBoolean("Running");
        cleanliness = Cleanliness.byName(tag.getString("Cleanliness"));
        ungownedPeople = tag.getInt("UngownedPeople");
        try {
            status = Status.valueOf(tag.getString("Status"));
        } catch (IllegalArgumentException e) {
            status = Status.IDLE;
        }
    }

    // ------------------------------------------------------------------ goggles helpers
    protected static MutableComponent indent(int level) {
        return Component.literal("    ".repeat(Math.max(0, level)));
    }

    protected void addStatusLines(List<Component> tooltip) {
        tooltip.add(indent(1).append(Component.translatable("goggles.createlitho.status")
                .withStyle(ChatFormatting.GRAY)).append(" ")
                .append(Component.translatable("goggles.createlitho.status." + status.name().toLowerCase())
                        .withStyle(status.color)));
        addCleanlinessLines(tooltip);
        if (active)
            tooltip.add(indent(1).append(Component.translatable("goggles.createlitho.progress",
                    (int) (getProgressFraction(0) * 100)).withStyle(ChatFormatting.AQUA)));
    }

    protected void addStackLine(List<Component> tooltip, String labelKey, ItemStack stack) {
        if (stack.isEmpty())
            return;
        tooltip.add(indent(1).append(Component.translatable(labelKey).withStyle(ChatFormatting.DARK_GRAY))
                .append(Component.literal(" " + stack.getCount() + "x ").withStyle(ChatFormatting.WHITE))
                .append(stack.getHoverName().copy().withStyle(ChatFormatting.WHITE)));
    }
}
