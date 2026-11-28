package dev.createlitho.compat.jei;

import dev.createlitho.content.grower.CrystalGrowingRecipe;
import dev.createlitho.registry.ModItems;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.drawable.IDrawableStatic;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.crafting.SizedIngredient;

import java.util.Arrays;

public class CrystalGrowingCategory implements IRecipeCategory<CrystalGrowingRecipe> {
    private final IDrawable icon;
    private final IDrawableStatic arrow;

    public CrystalGrowingCategory(IGuiHelper gui) {
        this.icon = gui.createDrawableItemStack(new ItemStack(ModItems.CRYSTAL_GROWER.get()));
        this.arrow = gui.getRecipeArrow();
    }

    @Override
    public RecipeType<CrystalGrowingRecipe> getRecipeType() {
        return CreateLithoJEI.CRYSTAL_GROWING;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("jei.createlitho.crystal_growing");
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public int getWidth() {
        return 160;
    }

    @Override
    public int getHeight() {
        return 64;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, CrystalGrowingRecipe recipe, IFocusGroup focuses) {
        for (int i = 0; i < recipe.ingredients.size() && i < 4; i++) {
            SizedIngredient in = recipe.ingredients.get(i);
            builder.addSlot(RecipeIngredientRole.INPUT, 4 + (i % 2) * 19, 4 + (i / 2) * 19)
                    .setStandardSlotBackground()
                    .addItemStacks(Arrays.stream(in.getItems()).toList());
        }
        recipe.seed.ifPresent(seed -> builder.addSlot(RecipeIngredientRole.CATALYST, 56, 4)
                .setStandardSlotBackground()
                .addIngredients(seed)
                .addRichTooltipCallback((view, tooltip) -> tooltip.add(
                        Component.translatable("jei.createlitho.seed_not_consumed").withStyle(ChatFormatting.GOLD))));
        builder.addSlot(RecipeIngredientRole.OUTPUT, 128, 14)
                .setOutputSlotBackground()
                .addItemStack(recipe.result);
    }

    @Override
    public void draw(CrystalGrowingRecipe recipe, IRecipeSlotsView slots, GuiGraphics g, double mouseX, double mouseY) {
        arrow.draw(g, 92, 18);
        var font = Minecraft.getInstance().font;
        g.drawString(font, Component.translatable("jei.createlitho.seed"), 52, 24, 0xFF808080, false);
        Component heat = Component.translatable("goggles.createlitho.heat." + recipe.heat.getSerializedName());
        g.drawString(font, Component.translatable("jei.createlitho.heat", heat), 4, 44, recipe.heat.getColor() | 0xFF000000, false);
        g.drawString(font, Component.translatable("jei.createlitho.time", recipe.processingTime), 4, 54, 0xFF606060, false);
    }
}
