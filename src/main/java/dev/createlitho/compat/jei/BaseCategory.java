package dev.createlitho.compat.jei;

import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.drawable.IDrawableStatic;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.item.ItemStack;

/** Shared boilerplate for the simple v0.2 categories. */
abstract class BaseCategory<T> implements IRecipeCategory<T> {
    private final RecipeType<T> type;
    private final Component title;
    private final IDrawable icon;
    protected final IDrawableStatic arrow;
    private final int width, height;

    BaseCategory(IGuiHelper gui, RecipeType<T> type, String key, ItemLike icon, int width, int height) {
        this.type = type;
        this.title = Component.translatable("jei.createlitho." + key);
        this.icon = gui.createDrawableItemStack(new ItemStack(icon));
        this.arrow = gui.getRecipeArrow();
        this.width = width;
        this.height = height;
    }

    @Override
    public RecipeType<T> getRecipeType() {
        return type;
    }

    @Override
    public Component getTitle() {
        return title;
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public int getWidth() {
        return width;
    }

    @Override
    public int getHeight() {
        return height;
    }
}
