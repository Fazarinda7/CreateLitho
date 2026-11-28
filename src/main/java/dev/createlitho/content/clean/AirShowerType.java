package dev.createlitho.content.clean;

import com.simibubi.create.content.kinetics.fan.processing.FanProcessingType;
import com.simibubi.create.foundation.recipe.RecipeApplier;
import dev.createlitho.registry.ModBlocks;
import dev.createlitho.registry.ModRecipeTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

/** Bulk processing type of Create's Encased Fan when the air passes a HEPA Filter Screen. */
public class AirShowerType implements FanProcessingType {
    @Override
    public boolean isValidAt(Level level, BlockPos pos) {
        return level.getBlockState(pos).is(ModBlocks.FILTER_SCREEN.get());
    }

    @Override
    public int getPriority() {
        return 450;
    }

    private Optional<RecipeHolder<AirShowerRecipe>> find(ItemStack stack, Level level) {
        return level.getRecipeManager().getRecipeFor(ModRecipeTypes.AIR_SHOWER.get(), new SingleRecipeInput(stack), level);
    }

    @Override
    public boolean canProcess(ItemStack stack, Level level) {
        return find(stack, level).isPresent();
    }

    @Override
    @Nullable
    public List<ItemStack> process(ItemStack stack, Level level) {
        return find(stack, level).map(h -> RecipeApplier.applyRecipeOn(level, stack, h.value(), true)).orElse(null);
    }

    @Override
    public void spawnProcessingParticles(Level level, Vec3 pos) {
        if (level.random.nextInt(6) != 0)
            return;
        level.addParticle(ParticleTypes.WHITE_ASH, pos.x + (level.random.nextFloat() - .5f) * .5f, pos.y + .5f,
                pos.z + (level.random.nextFloat() - .5f) * .5f, 0, 1 / 8f, 0);
    }

    @Override
    public void morphAirFlow(AirFlowParticleAccess particleAccess, RandomSource random) {
        particleAccess.setColor(random.nextBoolean() ? 0xE8FBFF : 0xC8F0FF);
        particleAccess.setAlpha(0.6f);
        if (random.nextFloat() < 1 / 48f)
            particleAccess.spawnExtraParticle(ParticleTypes.WHITE_ASH, .125f);
    }

    @Override
    public void affectEntity(Entity entity, Level level) {}
}
