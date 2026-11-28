package dev.createlitho.content.sputter;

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

/**
 * Magnetron sputtering: atoms knocked out of a target by a plasma deposit as a thin film on the substrate.
 * The target is not consumed by a single run but wears out.
 * <pre>{"type":"createlitho:sputtering","ingredient":{..},"target":{..},"processing_time":300,"result":{"id":".."}}</pre>
 */
public class SputteringRecipe implements Recipe<SputteringRecipe.Input> {
    public final Ingredient ingredient;
    public final Ingredient target;
    public final int processingTime;
    public final ItemStack result;

    public SputteringRecipe(Ingredient ingredient, Ingredient target, int processingTime, ItemStack result) {
        this.ingredient = ingredient;
        this.target = target;
        this.processingTime = processingTime;
        this.result = result;
    }

    public record Input(ItemStack substrate, ItemStack target) implements RecipeInput {
        @Override
        public ItemStack getItem(int index) {
            return index == 0 ? substrate : target;
        }

        @Override
        public int size() {
            return 2;
        }
    }

    @Override
    public boolean matches(Input input, Level level) {
        return ingredient.test(input.substrate()) && target.test(input.target());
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
        return NonNullList.of(Ingredient.EMPTY, ingredient, target);
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipeTypes.SPUTTERING_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModRecipeTypes.SPUTTERING.get();
    }

    public static class Serializer implements RecipeSerializer<SputteringRecipe> {
        public static final MapCodec<SputteringRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter(r -> r.ingredient),
                Ingredient.CODEC_NONEMPTY.fieldOf("target").forGetter(r -> r.target),
                Codec.INT.optionalFieldOf("processing_time", 300).forGetter(r -> r.processingTime),
                ItemStack.CODEC.fieldOf("result").forGetter(r -> r.result)
        ).apply(i, SputteringRecipe::new));

        public static final StreamCodec<RegistryFriendlyByteBuf, SputteringRecipe> STREAM_CODEC = StreamCodec.composite(
                Ingredient.CONTENTS_STREAM_CODEC, r -> r.ingredient,
                Ingredient.CONTENTS_STREAM_CODEC, r -> r.target,
                ByteBufCodecs.VAR_INT, r -> r.processingTime,
                ItemStack.STREAM_CODEC, r -> r.result,
                SputteringRecipe::new);

        @Override
        public MapCodec<SputteringRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, SputteringRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
