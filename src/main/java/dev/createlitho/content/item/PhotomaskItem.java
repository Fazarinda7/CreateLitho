package dev.createlitho.content.item;

import dev.createlitho.content.litho.LithoTier;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * A photomask / reticle. Inserted into a photolithograph and NOT consumed by exposures,
 * but it wears out: contact printing damages the mask on every exposure, projection tools rarely.
 */
public class PhotomaskItem extends Item {
    private final int tier;

    public PhotomaskItem(Properties properties, int tier) {
        super(properties);
        this.tier = tier;
    }

    public int getTier() {
        return tier;
    }

    @Override
    public boolean isEnchantable(ItemStack stack) {
        return false;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        Tooltips.append(getDescriptionId(), tooltip);
        LithoTier t = LithoTier.byLevel(tier);
        tooltip.add(Component.translatable("tooltip.createlitho.mask.pattern", t.resolutionName()).withStyle(ChatFormatting.GRAY));
        int left = stack.getMaxDamage() - stack.getDamageValue();
        tooltip.add(Component.translatable("tooltip.createlitho.mask.integrity", left, stack.getMaxDamage())
                .withStyle(ChatFormatting.DARK_GRAY));
    }
}
