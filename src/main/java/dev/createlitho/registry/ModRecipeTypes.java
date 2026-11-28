package dev.createlitho.registry;

import com.simibubi.create.content.processing.recipe.StandardProcessingRecipe;
import com.simibubi.create.foundation.recipe.IRecipeTypeInfo;
import dev.createlitho.CreateLitho;
import dev.createlitho.content.clean.AirShowerRecipe;
import dev.createlitho.content.grower.CrystalGrowingRecipe;
import dev.createlitho.content.litho.PhotolithographyRecipe;
import dev.createlitho.content.solder.SolderingRecipe;
import dev.createlitho.content.sputter.SputteringRecipe;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModRecipeTypes {
    public static final DeferredRegister<RecipeType<?>> TYPES = DeferredRegister.create(Registries.RECIPE_TYPE, CreateLitho.MOD_ID);
    public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, CreateLitho.MOD_ID);

    public static final DeferredHolder<RecipeType<?>, RecipeType<CrystalGrowingRecipe>> CRYSTAL_GROWING = type("crystal_growing");
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<CrystalGrowingRecipe>> CRYSTAL_GROWING_SERIALIZER =
            SERIALIZERS.register("crystal_growing", CrystalGrowingRecipe.Serializer::new);

    public static final DeferredHolder<RecipeType<?>, RecipeType<PhotolithographyRecipe>> PHOTOLITHOGRAPHY = type("photolithography");
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<PhotolithographyRecipe>> PHOTOLITHOGRAPHY_SERIALIZER =
            SERIALIZERS.register("photolithography", PhotolithographyRecipe.Serializer::new);

    public static final DeferredHolder<RecipeType<?>, RecipeType<SputteringRecipe>> SPUTTERING = type("sputtering");
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<SputteringRecipe>> SPUTTERING_SERIALIZER =
            SERIALIZERS.register("sputtering", SputteringRecipe.Serializer::new);

    public static final DeferredHolder<RecipeType<?>, RecipeType<SolderingRecipe>> SOLDERING = type("soldering");
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<SolderingRecipe>> SOLDERING_SERIALIZER =
            SERIALIZERS.register("soldering", SolderingRecipe.Serializer::new);

    public static final DeferredHolder<RecipeType<?>, RecipeType<AirShowerRecipe>> AIR_SHOWER = type("air_shower");
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<AirShowerRecipe>> AIR_SHOWER_SERIALIZER =
            SERIALIZERS.register("air_shower", () -> new StandardProcessingRecipe.Serializer<>(AirShowerRecipe::new));

    /** Create's processing recipes need an {@link IRecipeTypeInfo}. */
    public static final IRecipeTypeInfo AIR_SHOWER_INFO = new IRecipeTypeInfo() {
        @Override
        public ResourceLocation getId() {
            return CreateLitho.id("air_shower");
        }

        @SuppressWarnings("unchecked")
        @Override
        public <T extends RecipeSerializer<?>> T getSerializer() {
            return (T) AIR_SHOWER_SERIALIZER.get();
        }

        @SuppressWarnings("unchecked")
        @Override
        public <I extends RecipeInput, R extends Recipe<I>> RecipeType<R> getType() {
            return (RecipeType<R>) AIR_SHOWER.get();
        }
    };

    private static <T extends Recipe<?>> DeferredHolder<RecipeType<?>, RecipeType<T>> type(String name) {
        return TYPES.register(name, () -> RecipeType.simple(CreateLitho.id(name)));
    }

    public static void register(IEventBus bus) {
        TYPES.register(bus);
        SERIALIZERS.register(bus);
    }

    private ModRecipeTypes() {}
}
