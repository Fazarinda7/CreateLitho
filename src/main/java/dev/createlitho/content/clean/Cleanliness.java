package dev.createlitho.content.clean;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/**
 * Air cleanliness around a machine. Named classes instead of numbers:
 * unfiltered air, a clean zone (HEPA filtered) and an ultra-clean zone (ULPA filtered).
 */
public enum Cleanliness {
    NONE(ChatFormatting.RED), CLEAN(ChatFormatting.AQUA), ULTRACLEAN(ChatFormatting.LIGHT_PURPLE);

    public final ChatFormatting color;

    Cleanliness(ChatFormatting color) {
        this.color = color;
    }

    public String key() {
        return name().toLowerCase();
    }

    public MutableComponent displayName() {
        return Component.translatable("cleanliness.createlitho." + key()).withStyle(color);
    }

    public Cleanliness lower() {
        return this == NONE ? NONE : values()[ordinal() - 1];
    }

    public boolean satisfies(Cleanliness required) {
        return ordinal() >= required.ordinal();
    }

    /** Chance that a product gets contaminated when the zone is worse than required. */
    public static float contaminationChance(Cleanliness actual, Cleanliness required) {
        int missing = required.ordinal() - actual.ordinal();
        if (missing <= 0)
            return 0f;
        return missing == 1 ? 0.5f : 0.9f;
    }

    public static Cleanliness byName(String name) {
        for (Cleanliness c : values())
            if (c.key().equals(name))
                return c;
        return NONE;
    }
}
