package dev.createlitho.content.clean;

import dev.createlitho.CreateLitho;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;

/**
 * Evaluates the cleanliness of the air around a position.
 * <ul>
 *     <li>Working Fan Filter Units up to {@value #FFU_RANGE_UP} blocks above (and one block to each side)
 *     define the zone: HEPA filter = clean, ULPA filter = ultra-clean.</li>
 *     <li>People are the main source of particles: any player within {@value #PEOPLE_RANGE} blocks
 *     not wearing cleanroom garments (lab coat) lowers the zone by one class.</li>
 * </ul>
 */
public final class CleanRoom {
    public static final int FFU_RANGE_UP = 6;
    public static final int PEOPLE_RANGE = 5;
    public static final TagKey<Item> GARMENTS = TagKey.create(Registries.ITEM, CreateLitho.id("cleanroom_garments"));

    public record Result(Cleanliness cleanliness, Cleanliness filtered, int ungownedPeople) {
        public static final Result NONE = new Result(Cleanliness.NONE, Cleanliness.NONE, 0);
    }

    public static Result evaluate(Level level, BlockPos pos) {
        Cleanliness best = Cleanliness.NONE;
        for (int dy = 1; dy <= FFU_RANGE_UP; dy++)
            for (int dx = -1; dx <= 1; dx++)
                for (int dz = -1; dz <= 1; dz++) {
                    BlockPos p = pos.offset(dx, dy, dz);
                    if (!level.isLoaded(p))
                        continue;
                    BlockEntity be = level.getBlockEntity(p);
                    if (be instanceof FanFilterUnitBlockEntity ffu) {
                        Cleanliness c = ffu.getProvidedCleanliness();
                        if (c.ordinal() > best.ordinal())
                            best = c;
                    }
                }
        if (best == Cleanliness.NONE)
            return Result.NONE;
        int people = 0;
        for (Player p : level.getEntitiesOfClass(Player.class, new AABB(pos).inflate(PEOPLE_RANGE)))
            if (!p.isSpectator() && !isGowned(p))
                people++;
        return new Result(people > 0 ? best.lower() : best, best, people);
    }

    public static boolean isGowned(Player player) {
        return player.getItemBySlot(EquipmentSlot.CHEST).is(GARMENTS);
    }

    private CleanRoom() {}
}
