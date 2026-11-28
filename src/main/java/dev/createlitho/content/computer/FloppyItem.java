package dev.createlitho.content.computer;

import com.mojang.serialization.Codec;
import dev.createlitho.content.computer.core.FloppyData;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * A 5.25" or 3.5" floppy disk. Carries a {@link FloppyData} payload in the item's
 * {@link DataComponents#CUSTOM_DATA}, so data survives world unload, item transfer and restart.
 */
public class FloppyItem extends Item {

    public static final String TAG_TITLE = "title";
    public static final String TAG_DATA = "data";

    public FloppyItem(Properties properties) {
        super(properties);
    }

    private static CompoundTag custom(ItemStack stack) {
        var cd = stack.get(DataComponents.CUSTOM_DATA);
        return cd == null ? new CompoundTag() : cd.copyTag();
    }

    private static void setCustom(ItemStack stack, CompoundTag tag) {
        stack.set(DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.of(tag));
    }

    /** @return the payload stored on this disk (never null; empty = blank disk). */
    public static FloppyData getData(ItemStack stack) {
        CompoundTag tag = custom(stack);
        String title = tag.contains(TAG_TITLE) ? tag.getString(TAG_TITLE) : "";
        byte[] data = tag.contains(TAG_DATA) ? tag.getByteArray(TAG_DATA) : new byte[0];
        return new FloppyData(title, data);
    }

    /** Writes (or replaces) the payload; clamps to the disk capacity like the core class. */
    public static void setData(ItemStack stack, FloppyData data) {
        CompoundTag tag = custom(stack);
        tag.putString(TAG_TITLE, data.title == null ? "" : data.title);
        tag.putByteArray(TAG_DATA, data.data == null ? new byte[0] : data.data);
        setCustom(stack, tag);
    }

    public static boolean isBlank(ItemStack stack) {
        FloppyData d = getData(stack);
        return d.data.length == 0;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        FloppyData d = getData(stack);
        if (d.data.length == 0) {
            tooltip.add(Component.translatable("tooltip.createlitho.floppy.blank").withStyle(ChatFormatting.DARK_GRAY));
        } else {
            tooltip.add(Component.translatable("tooltip.createlitho.floppy.label", d.title.isEmpty() ? "-" : d.title)
                    .withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.translatable("tooltip.createlitho.floppy.bytes", d.data.length).withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
