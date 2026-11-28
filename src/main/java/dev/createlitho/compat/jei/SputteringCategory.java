package dev.createlitho.compat.jei;

import dev.createlitho.content.clean.Cleanliness;
import dev.createlitho.content.sputter.SputteringRecipe;
import dev.createlitho.registry.ModItems;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

public class SputteringCategory extends BaseCategory<SputteringRecipe> {
    public SputteringCategory(IGuiHelper gui) {
        super(gui, CreateLithoJEI.SPUTTERING, "sputtering", ModItems.SPUTTER_CHAMBER.get(), 160, 62);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, SputteringRecipe recipe, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.INPUT, 4, 14).setStandardSlotBackground().addIngredients(recipe.ingredient);
        builder.addSlot(RecipeIngredientRole.CATALYST, 40, 4).setStandardSlotBackground().addIngredients(recipe.target)
                .addRichTooltipCallback((view, tooltip) -> tooltip.add(
                        Component.translatable("jei.createlitho.target_not_consumed").withStyle(ChatFormatting.GOLD)));
        builder.addSlot(RecipeIngredientRole.OUTPUT, 128, 14).setOutputSlotBackground().addItemStack(recipe.result);
    }

    @Override
    public void draw(SputteringRecipe recipe, IRecipeSlotsView slots, GuiGraphics g, double mouseX, double mouseY) {
        arrow.draw(g, 92, 18);
        var font = Minecraft.getInstance().font;
        g.drawString(font, Component.translatable("jei.createlitho.target"), 36, 24, 0xFF808080, false);
        g.drawString(font, Component.translatable("jei.createlitho.cleanliness", Cleanliness.CLEAN.displayName()), 4, 40,
                0xFF606060, false);
        g.drawString(font, Component.translatable("jei.createlitho.time", recipe.processingTime), 4, 51, 0xFF606060, false);
    }
}
