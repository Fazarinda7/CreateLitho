package dev.createlitho.content.litho;

import com.simibubi.create.content.kinetics.base.IRotate.SpeedLevel;
import dev.createlitho.content.clean.Cleanliness;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/**
 * Photolithography technologies. The player never sees numbers: each technology has a named
 * <b>resolution</b> (micron-scale, submicron, nanoscale) and masks carry the same pattern class.
 * <ul>
 *     <li>CONTACT - contact mask aligner, mercury arc lamp, 1:1 mask pressed onto the wafer.
 *     Masks are damaged by every exposure.</li>
 *     <li>STEPPER - step-and-repeat projection stepper, excimer laser, 4:1 reduction reticle,
 *     exposes one die field at a time.</li>
 *     <li>EUV - extreme ultraviolet scanner, laser-produced tin plasma, all-reflective optics in
 *     vacuum, reticle and wafer scan synchronously through an exposure slit.</li>
 * </ul>
 */
public enum LithoTier {
    CONTACT(1, "contact_aligner", "micron", 1.0f, 1.0f, SpeedLevel.NONE, 4.0, ChatFormatting.GOLD, Cleanliness.CLEAN),
    STEPPER(2, "duv_stepper", "submicron", 1.6f, 0.25f, SpeedLevel.MEDIUM, 8.0, ChatFormatting.AQUA, Cleanliness.ULTRACLEAN),
    EUV(3, "euv_scanner", "nanoscale", 2.5f, 0.10f, SpeedLevel.FAST, 16.0, ChatFormatting.LIGHT_PURPLE, Cleanliness.ULTRACLEAN);

    /** Internal ordering only - never shown to players. */
    public final int level;
    public final String id;
    /** Name of the resolution class ("micron", "submicron", "nanoscale"); also used in recipe JSON. */
    public final String resolution;
    /** Multiplier for processing speed. */
    public final float speedMultiplier;
    /** Probability that a mask loses 1 durability per exposure. */
    public final float maskWearChance;
    public final SpeedLevel minimumSpeed;
    public final double stressImpact;
    public final ChatFormatting chatColor;
    public final Cleanliness cleanliness;

    LithoTier(int level, String id, String resolution, float speedMultiplier, float maskWearChance, SpeedLevel minimumSpeed,
              double stressImpact, ChatFormatting chatColor, Cleanliness cleanliness) {
        this.level = level;
        this.id = id;
        this.resolution = resolution;
        this.speedMultiplier = speedMultiplier;
        this.maskWearChance = maskWearChance;
        this.minimumSpeed = minimumSpeed;
        this.stressImpact = stressImpact;
        this.chatColor = chatColor;
        this.cleanliness = cleanliness;
    }

    public String machineTranslationKey() {
        return "block.createlitho." + id;
    }

    /** "Micron-scale" / "Submicron" / "Nanoscale" (pattern / resolution class). */
    public MutableComponent resolutionName() {
        return Component.translatable("resolution.createlitho." + resolution).withStyle(chatColor);
    }

    public static LithoTier byLevel(int level) {
        for (LithoTier t : values())
            if (t.level == level)
                return t;
        return level <= 1 ? CONTACT : EUV;
    }

    public static LithoTier byResolution(String name) {
        for (LithoTier t : values())
            if (t.resolution.equals(name))
                return t;
        throw new IllegalArgumentException("Unknown resolution class: " + name);
    }
}
