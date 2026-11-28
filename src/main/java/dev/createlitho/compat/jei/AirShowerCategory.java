package dev.createlitho.compat.jei;

import com.simibubi.create.content.processing.recipe.ProcessingOutput;
import dev.createlitho.content.clean.AirShowerRecipe;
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

public class AirShowerCategory extends BaseCategory<AirShowerRecipe> {
    public AirShowerCategory(IGuiHelper gui) {
        super(gui, CreateLithoJEI.AIR_SHOWER, "air_shower", ModItems.FILTER_SCREEN.get(), 160, 50);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, AirShowerRecipe recipe, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.INPUT, 4, 8).setStandardSlotBackground().addIngredients(recipe.getIngredients().get(0));
        builder.addSlot(RecipeIngredientRole.CATALYST, 40, 8).setStandardSlotBackground()
                .addItemStack(com.simibubi.create.AllBlocks.ENCASED_FAN.asStack());
        builder.addSlot(RecipeIngredientRole.CATALYST, 58, 8).setStandardSlotBackground()
                .addItemStack(ModItems.FILTER_SCREEN.get().getDefaultInstance());
        int i = 0;
        for (ProcessingOutput out : recipe.getRollableResults()) {
            float chance = out.getChance();
            builder.addSlot(RecipeIngredientRole.OUTPUT, 116 + (i % 2) * 19, 4 + (i / 2) * 19).setOutputSlotBackground()
                    .addItemStack(out.getStack())
                    .addRichTooltipCallback((view, tooltip) -> {
                        if (chance < 1f)
                            tooltip.add(Component.literal(Math.round(chance * 100) + "%").withStyle(ChatFormatting.GOLD));
                    });
            if (++i >= 4)
                break;
        }
    }

    @Override
    public void draw(AirShowerRecipe recipe, IRecipeSlotsView slots, GuiGraphics g, double mouseX, double mouseY) {
        arrow.draw(g, 84, 9);
        g.drawString(Minecraft.getInstance().font, Component.translatable("jei.createlitho.air_shower.info"), 4, 36,
                0xFF606060, false);
    }
}
