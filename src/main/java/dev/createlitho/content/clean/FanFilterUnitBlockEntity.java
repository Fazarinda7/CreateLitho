package dev.createlitho.content.clean;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

public class FanFilterUnitBlockEntity extends KineticBlockEntity {
    /** Ticks of operation per point of filter wear. */
    public static final int WEAR_INTERVAL = 100;

    private ItemStack filter = ItemStack.EMPTY;
    private int wearTimer;

    public FanFilterUnitBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public ItemStack getFilter() {
        return filter;
    }

    public void setFilter(ItemStack stack) {
        this.filter = stack;
        setChanged();
        sendData();
    }

    public boolean isWorking() {
        return getSpeed() != 0 && !isOverStressed() && filter.getItem() instanceof FilterItem;
    }

    public Cleanliness getProvidedCleanliness() {
        if (!isWorking())
            return Cleanliness.NONE;
        return ((FilterItem) filter.getItem()).provides;
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null || level.isClientSide || !isWorking())
            return;
        if (++wearTimer < WEAR_INTERVAL)
            return;
        wearTimer = 0;
        ItemStack worn = filter.copy();
        worn.setDamageValue(worn.getDamageValue() + 1);
        setFilter(worn.getDamageValue() >= worn.getMaxDamage() ? ItemStack.EMPTY : worn);
    }

    @Override
    public void destroy() {
        super.destroy();
        if (level != null && !filter.isEmpty())
            Containers.dropItemStack(level, worldPosition.getX() + .5, worldPosition.getY() + .5, worldPosition.getZ() + .5, filter.copy());
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        if (!filter.isEmpty())
            tag.put("Filter", filter.save(registries));
        tag.putInt("WearTimer", wearTimer);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        filter = tag.contains("Filter") ? ItemStack.parseOptional(registries, tag.getCompound("Filter")) : ItemStack.EMPTY;
        wearTimer = tag.getInt("WearTimer");
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        tooltip.add(Component.literal("    ").append(Component.translatable("block.createlitho.fan_filter_unit")
                .withStyle(ChatFormatting.WHITE)));
        if (filter.isEmpty())
            tooltip.add(Component.literal("    ").append(Component.translatable("goggles.createlitho.ffu.no_filter")
                    .withStyle(ChatFormatting.GOLD)));
        else {
            tooltip.add(Component.literal("    ").append(Component.translatable("goggles.createlitho.ffu.zone")
                    .withStyle(ChatFormatting.GRAY)).append(" ").append(getProvidedCleanliness().displayName()));
            int left = filter.getMaxDamage() - filter.getDamageValue();
            tooltip.add(Component.literal("    ").append(Component.translatable("goggles.createlitho.ffu.filter_life",
                    filter.getHoverName(), left * WEAR_INTERVAL / 1200).withStyle(ChatFormatting.DARK_GRAY)));
        }
        super.addToGoggleTooltip(tooltip, isPlayerSneaking);
        return true;
    }
}
