package dev.createlitho.compat.jei;

import dev.createlitho.CreateLitho;
import dev.createlitho.content.clean.AirShowerRecipe;
import dev.createlitho.content.grower.CrystalGrowingRecipe;
import dev.createlitho.content.solder.SolderingRecipe;
import dev.createlitho.content.sputter.SputteringRecipe;
import dev.createlitho.content.litho.PhotolithographyRecipe;
import dev.createlitho.registry.ModItems;
import dev.createlitho.registry.ModRecipeTypes;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;

import java.util.Comparator;
import java.util.List;

/** Optional JEI integration for the custom machines (Create's own JEI plugin shows all Create-type recipes). */
@JeiPlugin
public class CreateLithoJEI implements IModPlugin {
    public static final RecipeType<CrystalGrowingRecipe> CRYSTAL_GROWING =
            RecipeType.create(CreateLitho.MOD_ID, "crystal_growing", CrystalGrowingRecipe.class);
    public static final RecipeType<PhotolithographyRecipe> PHOTOLITHOGRAPHY =
            RecipeType.create(CreateLitho.MOD_ID, "photolithography", PhotolithographyRecipe.class);
    public static final RecipeType<SputteringRecipe> SPUTTERING =
            RecipeType.create(CreateLitho.MOD_ID, "sputtering", SputteringRecipe.class);
    public static final RecipeType<SolderingRecipe> SOLDERING =
            RecipeType.create(CreateLitho.MOD_ID, "soldering", SolderingRecipe.class);
    public static final RecipeType<AirShowerRecipe> AIR_SHOWER =
            RecipeType.create(CreateLitho.MOD_ID, "air_shower", AirShowerRecipe.class);

    @Override
    public ResourceLocation getPluginUid() {
        return CreateLitho.id("jei_plugin");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        var gui = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(new CrystalGrowingCategory(gui), new PhotolithographyCategory(gui),
                new SputteringCategory(gui), new SolderingCategory(gui), new AirShowerCategory(gui));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        if (Minecraft.getInstance().level == null)
            return;
        RecipeManager rm = Minecraft.getInstance().level.getRecipeManager();
        List<CrystalGrowingRecipe> growing = rm.getAllRecipesFor(ModRecipeTypes.CRYSTAL_GROWING.get()).stream()
                .map(RecipeHolder::value).toList();
        List<PhotolithographyRecipe> litho = rm.getAllRecipesFor(ModRecipeTypes.PHOTOLITHOGRAPHY.get()).stream()
                .map(RecipeHolder::value).sorted(Comparator.comparingInt(r -> r.minTier)).toList();
        registration.addRecipes(CRYSTAL_GROWING, growing);
        registration.addRecipes(PHOTOLITHOGRAPHY, litho);
        registration.addRecipes(SPUTTERING, rm.getAllRecipesFor(ModRecipeTypes.SPUTTERING.get()).stream().map(RecipeHolder::value).toList());
        registration.addRecipes(SOLDERING, rm.getAllRecipesFor(ModRecipeTypes.SOLDERING.get()).stream().map(RecipeHolder::value).toList());
        registration.addRecipes(AIR_SHOWER, rm.getAllRecipesFor(ModRecipeTypes.AIR_SHOWER.get()).stream().map(RecipeHolder::value).toList());
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(ModItems.CRYSTAL_GROWER.get(), CRYSTAL_GROWING);
        registration.addRecipeCatalysts(PHOTOLITHOGRAPHY, ModItems.CONTACT_ALIGNER.get(), ModItems.DUV_STEPPER.get(),
                ModItems.EUV_SCANNER.get());
        registration.addRecipeCatalyst(ModItems.SPUTTER_CHAMBER.get(), SPUTTERING);
        registration.addRecipeCatalysts(SOLDERING, ModItems.SOLDERING_STATION.get(), ModItems.SOLDERING_IRON.get());
        registration.addRecipeCatalysts(AIR_SHOWER, com.simibubi.create.AllBlocks.ENCASED_FAN.get(), ModItems.FILTER_SCREEN.get());
    }
}
