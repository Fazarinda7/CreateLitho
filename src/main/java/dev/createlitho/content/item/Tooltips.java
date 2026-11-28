package dev.createlitho.content.item;

import net.minecraft.ChatFormatting;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;

import java.util.List;

/** Adds lore lines from lang keys {@code tooltip.createlitho.<id>.0}, {@code .1}, ... (if present). */
public final class Tooltips {
    public static void append(String descriptionId, List<Component> tooltip) {
        String base = descriptionId.replaceFirst("^(item|block)\\.", "tooltip.");
        Language lang = Language.getInstance();
        for (int i = 0; i < 6; i++) {
            String key = base + "." + i;
            if (!lang.has(key))
                break;
            tooltip.add(Component.translatable(key).withStyle(i == 0 ? ChatFormatting.GRAY : ChatFormatting.DARK_GRAY));
        }
    }

    private Tooltips() {}
}
