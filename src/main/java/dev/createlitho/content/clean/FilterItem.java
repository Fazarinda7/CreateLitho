package dev.createlitho.content.clean;

import dev.createlitho.content.item.Tooltips;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** Air filter cartridge for the Fan Filter Unit. Wears out while the unit is running. */
public class FilterItem extends Item {
    public final Cleanliness provides;

    public FilterItem(Properties properties, Cleanliness provides) {
        super(properties);
        this.provides = provides;
    }

    @Override
    public boolean isEnchantable(ItemStack stack) {
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        Tooltips.append(getDescriptionId(), tooltip);
        tooltip.add(Component.translatable("tooltip.createlitho.filter.provides", provides.displayName())
                .withStyle(ChatFormatting.GRAY));
        int left = stack.getMaxDamage() - stack.getDamageValue();
        tooltip.add(Component.translatable("tooltip.createlitho.filter.life", left * FanFilterUnitBlockEntity.WEAR_INTERVAL / 1200)
                .withStyle(ChatFormatting.DARK_GRAY));
    }
}
