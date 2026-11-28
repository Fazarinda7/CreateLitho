package dev.createlitho.computer.storage;

import dev.createlitho.computer.vm.Program;
import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

/**
 * A floppy disk that carries a program (or file) in its NBT. Because the data lives on the item, a floppy
 * can be carried between computers and keep its contents across world unload, item transfer and server restart.
 */
public class FloppyDiskItem extends Item {
    private final String format;
    private final int capacityKb;

    public FloppyDiskItem(Properties properties, String format, int capacityKb) {
        super(properties);
        this.format = format;
        this.capacityKb = capacityKb;
    }

    public String format() {
        return format;
    }

    public int capacityKb() {
        return capacityKb;
    }

    public static final String TAG_KEY = "createlitho:floppy";

    private static @Nullable CompoundTag subTag(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null || !tag.contains(TAG_KEY) ? null : tag.getCompound(TAG_KEY);
    }

    @Nullable
    public Optional<Program> program(ItemStack stack) {
        CompoundTag tag = subTag(stack);
        return tag == null ? Optional.empty() : Optional.of(Program.fromTag(tag));
    }

    public void setProgram(ItemStack stack, Program program, HolderLookup.Provider registries) {
        stack.getOrCreateTag().put(TAG_KEY, program.toTag());
    }

    public boolean isEmpty(ItemStack stack) {
        return subTag(stack) == null;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        Optional<Program> p = program(stack);
        if (p.isEmpty()) {
            tooltip.add(Component.translatable("tooltip.createlitho.floppy.empty").withStyle(ChatFormatting.GRAY));
            return;
        }
        Program program = p.get();
        tooltip.add(Component.translatable("tooltip.createlitho.floppy.program", program.name(), program.language().id)
                .withStyle(ChatFormatting.GREEN));
        tooltip.add(Component.translatable("tooltip.createlitho.floppy.size", program.size(), program.memoryKb())
                .withStyle(ChatFormatting.DARK_GRAY));
    }
}
