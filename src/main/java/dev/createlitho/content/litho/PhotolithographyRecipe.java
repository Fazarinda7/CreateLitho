package dev.createlitho.content.litho;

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
 * Exposure of a resist-coated wafer through a photomask.
 * <pre>
 * {
 *   "type": "createlitho:photolithography",
 *   "ingredient": {"item": "createlitho:coated_silicon_wafer"},
 *   "mask": {"item": "createlitho:dip_photomask"},           // stays in the machine, wears out
 *   "resolution": "micron",                                           // 1 contact aligner, 2 DUV stepper, 3 EUV scanner
 *   "processing_time": 400,
 *   "result": {"id": "createlitho:exposed_wafer_dip"}
 * }
 * </pre>
 */
public class PhotolithographyRecipe implements Recipe<PhotolithographyRecipe.Input> {
    public final Ingredient ingredient;
    public final Ingredient mask;
    public final int minTier;
    public final int processingTime;
    public final ItemStack result;

    public PhotolithographyRecipe(Ingredient ingredient, Ingredient mask, int minTier, int processingTime, ItemStack result) {
        this.ingredient = ingredient;
        this.mask = mask;
        this.minTier = Math.max(1, Math.min(3, minTier));
        this.processingTime = Math.max(1, processingTime);
        this.result = result;
    }

    public record Input(ItemStack wafer, ItemStack mask) implements RecipeInput {
        @Override
        public ItemStack getItem(int index) {
            return index == 0 ? wafer : mask;
        }

        @Override
        public int size() {
            return 2;
        }
    }

    @Override
    public boolean matches(Input input, Level level) {
        return ingredient.test(input.wafer()) && mask.test(input.mask());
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
        return NonNullList.of(Ingredient.EMPTY, ingredient, mask);
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipeTypes.PHOTOLITHOGRAPHY_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModRecipeTypes.PHOTOLITHOGRAPHY.get();
    }

    public static class Serializer implements RecipeSerializer<PhotolithographyRecipe> {
        public static final MapCodec<PhotolithographyRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter(r -> r.ingredient),
                Ingredient.CODEC_NONEMPTY.fieldOf("mask").forGetter(r -> r.mask),
                Codec.STRING.xmap(n -> LithoTier.byResolution(n).level, l -> LithoTier.byLevel(l).resolution)
                        .optionalFieldOf("resolution", 1).forGetter(r -> r.minTier),
                Codec.INT.optionalFieldOf("processing_time", 400).forGetter(r -> r.processingTime),
                ItemStack.CODEC.fieldOf("result").forGetter(r -> r.result)
        ).apply(i, PhotolithographyRecipe::new));

        public static final StreamCodec<RegistryFriendlyByteBuf, PhotolithographyRecipe> STREAM_CODEC = StreamCodec.composite(
                Ingredient.CONTENTS_STREAM_CODEC, r -> r.ingredient,
                Ingredient.CONTENTS_STREAM_CODEC, r -> r.mask,
                ByteBufCodecs.VAR_INT, r -> r.minTier,
                ByteBufCodecs.VAR_INT, r -> r.processingTime,
                ItemStack.STREAM_CODEC, r -> r.result,
                PhotolithographyRecipe::new);

        @Override
        public MapCodec<PhotolithographyRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, PhotolithographyRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
