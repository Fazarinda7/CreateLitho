package dev.createlitho.content.computer;

import dev.createlitho.content.computer.core.ComponentDef;
import dev.createlitho.content.computer.core.Components;
import net.minecraft.world.item.ItemStack;
import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Resolves a computer part {@link ItemStack} to its JDK-core {@link ComponentDef}.
 * Convention: the item's registry path equals the def id path
 * ({@code createlitho:cpu_486} -> {@code createlitho:cpu_486}), so the mapping is identity.
 */
public final class ComputerParts {

    private static final Map<String, ComponentDef> BY_PATH = new HashMap<>();

    private ComputerParts() {}

    /** Safe to call repeatedly; populates the core registry once. */
    public static synchronized void init() {
        Components.populateDefaults();
        for (ComponentDef d : Components.all())
            BY_PATH.put(ResourceLocation.tryParse(d.id).getPath(), d);
    }

    /** @return the component definition for this stack, or null if it is not a computer part. */
    @Nullable
    public static ComponentDef defFor(ItemStack stack) {
        if (stack.isEmpty() || BY_PATH.isEmpty())
            return null;
        ResourceLocation id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem());
        String path = id.getPath();
        return id.getNamespace().equals("createlitho") ? BY_PATH.get(path) : null;
    }

    @Nullable
    public static ComponentDef byPath(String path) {
        return BY_PATH.get(path.toLowerCase(Locale.ROOT));
    }
}
