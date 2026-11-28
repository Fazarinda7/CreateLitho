package dev.createlitho.compat.jei;

import dev.createlitho.content.litho.LithoTier;
import dev.createlitho.content.litho.PhotolithographyRecipe;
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

public class PhotolithographyCategory implements IRecipeCategory<PhotolithographyRecipe> {
    private final IDrawable icon;
    private final IDrawableStatic arrow;

    public PhotolithographyCategory(IGuiHelper gui) {
        this.icon = gui.createDrawableItemStack(new ItemStack(ModItems.CONTACT_ALIGNER.get()));
        this.arrow = gui.getRecipeArrow();
    }

    @Override
    public RecipeType<PhotolithographyRecipe> getRecipeType() {
        return CreateLithoJEI.PHOTOLITHOGRAPHY;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("jei.createlitho.photolithography");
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
        return 62;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, PhotolithographyRecipe recipe, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.INPUT, 6, 10)
                .setStandardSlotBackground()
                .addIngredients(recipe.ingredient);
        builder.addSlot(RecipeIngredientRole.CATALYST, 34, 10)
                .setStandardSlotBackground()
                .addIngredients(recipe.mask)
                .addRichTooltipCallback((view, tooltip) -> tooltip.add(
                        Component.translatable("jei.createlitho.mask_not_consumed").withStyle(ChatFormatting.GOLD)));
        ItemStack machine = switch (LithoTier.byLevel(recipe.minTier)) {
            case CONTACT -> new ItemStack(ModItems.CONTACT_ALIGNER.get());
            case STEPPER -> new ItemStack(ModItems.DUV_STEPPER.get());
            case EUV -> new ItemStack(ModItems.EUV_SCANNER.get());
        };
        builder.addSlot(RecipeIngredientRole.CATALYST, 72, 10).addItemStack(machine);
        builder.addSlot(RecipeIngredientRole.OUTPUT, 130, 10)
                .setOutputSlotBackground()
                .addItemStack(recipe.result);
    }

    @Override
    public void draw(PhotolithographyRecipe recipe, IRecipeSlotsView slots, GuiGraphics g, double mouseX, double mouseY) {
        arrow.draw(g, 96, 10);
        var font = Minecraft.getInstance().font;
        LithoTier tier = LithoTier.byLevel(recipe.minTier);
        g.drawString(font, Component.translatable("jei.createlitho.mask"), 30, 30, 0xFF808080, false);
        g.drawString(font, Component.translatable("jei.createlitho.resolution",
                tier.resolutionName()), 4, 42, 0xFF404040, false);
        g.drawString(font, Component.translatable("jei.createlitho.time", recipe.processingTime), 4, 52, 0xFF606060, false);
    }
}
