package dev.createlitho.content.grower;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.simibubi.create.content.processing.recipe.HeatCondition;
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
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import net.neoforged.neoforge.items.IItemHandlerModifiable;

import java.util.List;
import java.util.Optional;

/**
 * Czochralski / hydrothermal crystal growth.
 * <pre>
 * {
 *   "type": "createlitho:crystal_growing",
 *   "ingredients": [ {"item": "createlitho:polysilicon", "count": 4}, {"tag": "c:dusts/redstone"} ],
 *   "seed": {"item": "createlitho:silicon_seed_crystal"},   // optional, never consumed
 *   "heat_requirement": "superheated",                         // none | heated | superheated (Create blaze burner)
 *   "processing_time": 1200,
 *   "result": {"id": "createlitho:silicon_boule"}
 * }
 * </pre>
 */
public class CrystalGrowingRecipe implements Recipe<CrystalGrowingRecipe.Input> {
    public final List<SizedIngredient> ingredients;
    public final Optional<Ingredient> seed;
    public final HeatCondition heat;
    public final int processingTime;
    public final ItemStack result;

    public CrystalGrowingRecipe(List<SizedIngredient> ingredients, Optional<Ingredient> seed, HeatCondition heat,
                                int processingTime, ItemStack result) {
        this.ingredients = List.copyOf(ingredients);
        this.seed = seed;
        this.heat = heat;
        this.processingTime = Math.max(1, processingTime);
        this.result = result;
    }

    public record Input(List<ItemStack> items, ItemStack seed) implements RecipeInput {
        @Override
        public ItemStack getItem(int index) {
            return index < items.size() ? items.get(index) : seed;
        }

        @Override
        public int size() {
            return items.size() + 1;
        }
    }

    @Override
    public boolean matches(Input input, Level level) {
        if (seed.isPresent() && !seed.get().test(input.seed()))
            return false;
        for (SizedIngredient ingredient : ingredients) {
            int found = 0;
            for (ItemStack stack : input.items())
                if (ingredient.ingredient().test(stack))
                    found += stack.getCount();
            if (found < ingredient.count())
                return false;
        }
        return true;
    }

    /** Removes the ingredients from the given input slots. */
    public void consume(IItemHandlerModifiable inv, int firstSlot, int slotCount) {
        for (SizedIngredient ingredient : ingredients) {
            int remaining = ingredient.count();
            for (int slot = firstSlot; slot < firstSlot + slotCount && remaining > 0; slot++) {
                ItemStack stack = inv.getStackInSlot(slot);
                if (stack.isEmpty() || !ingredient.ingredient().test(stack))
                    continue;
                int take = Math.min(remaining, stack.getCount());
                ItemStack copy = stack.copy();
                copy.shrink(take);
                inv.setStackInSlot(slot, copy);
                remaining -= take;
            }
        }
    }

    public boolean acceptsAsIngredient(ItemStack stack) {
        for (SizedIngredient ingredient : ingredients)
            if (ingredient.ingredient().test(stack))
                return true;
        return false;
    }

    public boolean acceptsAsSeed(ItemStack stack) {
        return seed.isPresent() && seed.get().test(stack);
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
        ingredients.forEach(i -> list.add(i.ingredient()));
        seed.ifPresent(list::add);
        return list;
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipeTypes.CRYSTAL_GROWING_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModRecipeTypes.CRYSTAL_GROWING.get();
    }

    public static class Serializer implements RecipeSerializer<CrystalGrowingRecipe> {
        public static final MapCodec<CrystalGrowingRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                SizedIngredient.FLAT_CODEC.listOf().fieldOf("ingredients").forGetter(r -> r.ingredients),
                Ingredient.CODEC_NONEMPTY.optionalFieldOf("seed").forGetter(r -> r.seed),
                HeatCondition.CODEC.optionalFieldOf("heat_requirement", HeatCondition.NONE).forGetter(r -> r.heat),
                Codec.INT.optionalFieldOf("processing_time", 1000).forGetter(r -> r.processingTime),
                ItemStack.CODEC.fieldOf("result").forGetter(r -> r.result)
        ).apply(i, CrystalGrowingRecipe::new));

        public static final StreamCodec<RegistryFriendlyByteBuf, CrystalGrowingRecipe> STREAM_CODEC = StreamCodec.composite(
                SizedIngredient.STREAM_CODEC.apply(ByteBufCodecs.list()), r -> r.ingredients,
                ByteBufCodecs.optional(Ingredient.CONTENTS_STREAM_CODEC), r -> r.seed,
                HeatCondition.STREAM_CODEC, r -> r.heat,
                ByteBufCodecs.VAR_INT, r -> r.processingTime,
                ItemStack.STREAM_CODEC, r -> r.result,
                CrystalGrowingRecipe::new);

        @Override
        public MapCodec<CrystalGrowingRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, CrystalGrowingRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
