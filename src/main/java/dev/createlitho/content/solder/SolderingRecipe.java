package dev.createlitho.content.solder;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.createlitho.registry.ModRecipeTypes;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

/**
 * Soldering: a base part plus components joined with solder. Done at the Soldering Station
 * (interactive: every joint has to be heated properly) or - if {@code hand} is true - with a hand-held
 * soldering iron (base in the off hand, components and solder taken from the inventory).
 * <pre>{"type":"createlitho:soldering","base":{..},"components":[{..},..],"solder":2,"joints":6,"hand":false,"result":{"id":".."}}</pre>
 */
public class SolderingRecipe implements Recipe<SolderingRecipe.Input> {
    public final Ingredient base;
    public final List<Ingredient> components;
    public final int solder;
    public final int joints;
    public final boolean hand;
    public final ItemStack result;

    public SolderingRecipe(Ingredient base, List<Ingredient> components, int solder, int joints, boolean hand, ItemStack result) {
        this.base = base;
        this.components = List.copyOf(components);
        this.solder = solder;
        this.joints = Math.max(1, Math.min(24, joints));
        this.hand = hand;
        this.result = result;
    }

    /** Base + loose component stacks (order independent). Solder is checked separately. */
    public record Input(ItemStack base, List<ItemStack> parts) implements RecipeInput {
        @Override
        public ItemStack getItem(int index) {
            return index == 0 ? base : parts.get(index - 1);
        }

        @Override
        public int size() {
            return parts.size() + 1;
        }
    }

    /** Exact match for the station: every non-empty part slot is used by exactly one component. */
    @Override
    public boolean matches(Input input, Level level) {
        if (!base.test(input.base()))
            return false;
        List<ItemStack> parts = new ArrayList<>();
        for (ItemStack s : input.parts())
            if (!s.isEmpty())
                parts.add(s);
        if (parts.size() != components.size())
            return false;
        return assign(parts, new boolean[parts.size()], 0);
    }

    private boolean assign(List<ItemStack> parts, boolean[] used, int ci) {
        if (ci == components.size())
            return true;
        for (int i = 0; i < parts.size(); i++) {
            if (used[i] || !components.get(ci).test(parts.get(i)))
                continue;
            used[i] = true;
            if (assign(parts, used, ci + 1))
                return true;
            used[i] = false;
        }
        return false;
    }

    @Override
    public ItemStack assemble(Input input, HolderLookup.Provider registries) {
        return result.copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return result;
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        NonNullList<Ingredient> list = NonNullList.create();
        list.add(base);
        list.addAll(components);
        return list;
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipeTypes.SOLDERING_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModRecipeTypes.SOLDERING.get();
    }

    public static class Serializer implements RecipeSerializer<SolderingRecipe> {
        public static final MapCodec<SolderingRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Ingredient.CODEC_NONEMPTY.fieldOf("base").forGetter(r -> r.base),
                Ingredient.CODEC_NONEMPTY.listOf().optionalFieldOf("components", List.of()).forGetter(r -> r.components),
                Codec.INT.optionalFieldOf("solder", 1).forGetter(r -> r.solder),
                Codec.INT.optionalFieldOf("joints", 4).forGetter(r -> r.joints),
                Codec.BOOL.optionalFieldOf("hand", false).forGetter(r -> r.hand),
                ItemStack.CODEC.fieldOf("result").forGetter(r -> r.result)
        ).apply(i, SolderingRecipe::new));

        public static final StreamCodec<RegistryFriendlyByteBuf, SolderingRecipe> STREAM_CODEC = StreamCodec.composite(
                Ingredient.CONTENTS_STREAM_CODEC, r -> r.base,
                Ingredient.CONTENTS_STREAM_CODEC.apply(ByteBufCodecs.list()), r -> r.components,
                ByteBufCodecs.VAR_INT, r -> r.solder,
                ByteBufCodecs.VAR_INT, r -> r.joints,
                ByteBufCodecs.BOOL, r -> r.hand,
                ItemStack.STREAM_CODEC, r -> r.result,
                SolderingRecipe::new);

        @Override
        public MapCodec<SolderingRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, SolderingRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
