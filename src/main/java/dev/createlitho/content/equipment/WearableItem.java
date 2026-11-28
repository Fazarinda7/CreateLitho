package dev.createlitho.content.equipment;

import dev.createlitho.content.item.Tooltips;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** Lab coat / goggles / glasses: armor items with lore lines. */
public class WearableItem extends ArmorItem {
    public WearableItem(Holder<ArmorMaterial> material, Type type, Properties properties) {
        super(material, type, properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        Tooltips.append(getDescriptionId(), tooltip);
    }
}
