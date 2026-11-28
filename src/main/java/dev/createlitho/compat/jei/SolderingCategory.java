package dev.createlitho.compat.jei;

import dev.createlitho.content.solder.SolderingRecipe;
import dev.createlitho.registry.ModItems;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public class SolderingCategory extends BaseCategory<SolderingRecipe> {
    public SolderingCategory(IGuiHelper gui) {
        super(gui, CreateLithoJEI.SOLDERING, "soldering", ModItems.SOLDERING_STATION.get(), 160, 84);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, SolderingRecipe recipe, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.INPUT, 4, 4).setStandardSlotBackground().addIngredients(recipe.base);
        for (int i = 0; i < recipe.components.size() && i < 8; i++)
            builder.addSlot(RecipeIngredientRole.INPUT, 28 + (i % 4) * 18, 4 + (i / 4) * 18).setStandardSlotBackground()
                    .addIngredients(recipe.components.get(i));
        builder.addSlot(RecipeIngredientRole.INPUT, 4, 26).setStandardSlotBackground()
                .addItemStack(new ItemStack(ModItems.SOLDER.get(), recipe.solder));
        builder.addSlot(RecipeIngredientRole.CATALYST, 4, 48).setStandardSlotBackground()
                .addItemStack(new ItemStack(ModItems.SOLDERING_IRON.get()));
        builder.addSlot(RecipeIngredientRole.OUTPUT, 136, 13).setOutputSlotBackground().addItemStack(recipe.result);
    }

    @Override
    public void draw(SolderingRecipe recipe, IRecipeSlotsView slots, GuiGraphics g, double mouseX, double mouseY) {
        arrow.draw(g, 106, 13);
        var font = Minecraft.getInstance().font;
        g.drawString(font, Component.translatable("jei.createlitho.soldering.solder", recipe.solder), 28, 46, 0xFF606060, false);
        g.drawString(font, Component.translatable("jei.createlitho.soldering.joints", recipe.joints), 28, 57, 0xFF606060, false);
        if (recipe.hand)
            g.drawString(font, Component.translatable("jei.createlitho.soldering.hand"), 4, 72, 0xFF2E7D32, false);
    }
}
