package dev.createlitho.content.sputter;

import dev.createlitho.content.item.Tooltips;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** Sputtering target: slowly eroded by the plasma, one point per coated part. */
public class SputterTargetItem extends Item {
    public SputterTargetItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean isEnchantable(ItemStack stack) {
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        Tooltips.append(getDescriptionId(), tooltip);
        tooltip.add(Component.translatable("tooltip.createlitho.target.left", stack.getMaxDamage() - stack.getDamageValue())
                .withStyle(ChatFormatting.DARK_GRAY));
    }
}
