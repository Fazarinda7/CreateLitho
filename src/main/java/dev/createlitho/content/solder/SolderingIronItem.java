package dev.createlitho.content.solder;

import dev.createlitho.content.item.Tooltips;
import dev.createlitho.registry.GeneratedItems;
import dev.createlitho.registry.ModItems;
import dev.createlitho.registry.ModRecipeTypes;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Hand-held soldering iron. Works like Create's sand paper: hold the part in the off hand and keep using the iron.
 * Components and solder are taken from the inventory. In a Deployer the iron is a tool that is kept
 * (deploying recipes with {@code keep_held_item}).
 */
public class SolderingIronItem extends Item {
    public static final int USE_TIME = 36;

    public SolderingIronItem(Properties properties) {
        super(properties);
    }

    @Nullable
    public static RecipeHolder<SolderingRecipe> findHandRecipe(Player player) {
        ItemStack base = player.getOffhandItem();
        if (base.isEmpty())
            return null;
        for (RecipeHolder<SolderingRecipe> h : player.level().getRecipeManager().getAllRecipesFor(ModRecipeTypes.SOLDERING.get())) {
            SolderingRecipe r = h.value();
            if (r.hand && r.base.test(base) && collect(player, r, false))
                return h;
        }
        return null;
    }

    /** Checks (and optionally removes) components + solder from the main inventory. */
    private static boolean collect(Player player, SolderingRecipe r, boolean consume) {
        Inventory inv = player.getInventory();
        int[] taken = new int[inv.items.size()];
        List<Ingredient> needed = new ArrayList<>(r.components);
        for (int n = 0; n < r.solder; n++)
            needed.add(Ingredient.of(ModItems.SOLDER.get()));
        for (Ingredient ing : needed) {
            boolean found = false;
            for (int i = 0; i < inv.items.size(); i++) {
                ItemStack s = inv.items.get(i);
                if (s.getCount() - taken[i] > 0 && !(s.getItem() instanceof SolderingIronItem) && ing.test(s)) {
                    taken[i]++;
                    found = true;
                    break;
                }
            }
            if (!found)
                return false;
        }
        if (consume)
            for (int i = 0; i < taken.length; i++)
                if (taken[i] > 0)
                    inv.items.get(i).shrink(taken[i]);
        return true;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack iron = player.getItemInHand(hand);
        if (hand != InteractionHand.MAIN_HAND || findHandRecipe(player) == null)
            return InteractionResultHolder.pass(iron);
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(iron);
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return USE_TIME;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BRUSH;
    }

    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remaining) {
        if (!level.isClientSide || remaining % 3 != 0)
            return;
        Vec3 look = entity.getLookAngle();
        Vec3 side = look.cross(new Vec3(0, 1, 0)).normalize().scale(-0.35);
        Vec3 p = entity.getEyePosition().add(look.scale(0.6)).add(side).add(0, -0.35, 0);
        level.addParticle(ParticleTypes.SMOKE, p.x, p.y, p.z, 0, 0.02, 0);
        if (remaining % 9 == 0)
            level.playLocalSound(p.x, p.y, p.z, SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.08f, 2.0f, false);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!(entity instanceof Player player) || level.isClientSide)
            return stack;
        RecipeHolder<SolderingRecipe> h = findHandRecipe(player);
        if (h == null)
            return stack;
        SolderingRecipe r = h.value();
        collect(player, r, true);
        ItemStack base = player.getOffhandItem();
        base.shrink(1);
        ItemStack result = r.result.copy();
        if (base.isEmpty())
            player.setItemInHand(InteractionHand.OFF_HAND, result);
        else
            player.getInventory().placeItemBackInInventory(result);
        stack.hurtAndBreak(1, player, EquipmentSlot.MAINHAND);
        level.playSound(null, player.blockPosition(), SoundEvents.LAVA_EXTINGUISH, SoundSource.PLAYERS, 0.3f, 1.8f);
        if (level instanceof ServerLevel sl)
            sl.sendParticles(ParticleTypes.SMOKE, player.getX(), player.getEyeY() - 0.4, player.getZ(), 6, 0.2, 0.1, 0.2, 0.01);
        return stack;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        Tooltips.append(getDescriptionId(), tooltip);
    }
}
