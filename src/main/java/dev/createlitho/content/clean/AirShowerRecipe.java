package dev.createlitho.content.clean;

import com.simibubi.create.content.processing.recipe.ProcessingRecipeParams;
import com.simibubi.create.content.processing.recipe.StandardProcessingRecipe;
import dev.createlitho.registry.ModRecipeTypes;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;

/** "Air showering": blowing filtered air over a part to remove particles before a contamination critical step. */
public class AirShowerRecipe extends StandardProcessingRecipe<SingleRecipeInput> {
    public AirShowerRecipe(ProcessingRecipeParams params) {
        super(ModRecipeTypes.AIR_SHOWER_INFO, params);
    }

    @Override
    public boolean matches(SingleRecipeInput inv, Level level) {
        return !inv.isEmpty() && ingredients.get(0).test(inv.getItem(0));
    }

    @Override
    protected int getMaxInputCount() {
        return 1;
    }

    @Override
    protected int getMaxOutputCount() {
        return 4;
    }
}
