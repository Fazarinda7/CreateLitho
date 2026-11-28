package dev.createlitho.client.ponder;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import dev.createlitho.content.clean.FanFilterUnitBlockEntity;
import dev.createlitho.content.sputter.SputterChamberBlockEntity;
import dev.createlitho.registry.GeneratedItems;
import dev.createlitho.registry.ModItems;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.element.ElementLink;
import net.createmod.ponder.api.element.EntityElement;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Ponder storyboards. The English texts here are the lang defaults; tools/ponder_data.py holds the same texts
 * (plus Russian) and gen_data.py checks that both stay in sync.
 */
public final class LithoScenes {
    public static void cleanRoom(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("clean_room", "Building a Clean Room");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        BlockPos machine = util.grid().at(2, 1, 2);
        BlockPos ffu = util.grid().at(2, 4, 2);
        Selection machineSel = util.select().fromTo(2, 1, 2, 2, 1, 3);
        Selection ffuSel = util.select().fromTo(2, 4, 2, 2, 5, 2);
        scene.idle(10);
        scene.world().showSection(machineSel, Direction.DOWN);
        scene.idle(15);
        scene.overlay().showText(80).attachKeyFrame()
                .text("Dust ruins chips: lithography, crystal growing and sputtering need filtered air")
                .pointAt(util.vector().topOf(machine)).placeNearTarget();
        scene.idle(90);
        scene.world().setKineticSpeed(util.select().position(ffu), 0);
        scene.world().showSection(ffuSel, Direction.DOWN);
        scene.idle(15);
        scene.overlay().showText(80).attachKeyFrame()
                .text("A Fan Filter Unit blows filtered air down onto machines up to 6 blocks below it")
                .pointAt(util.vector().blockSurface(ffu, Direction.WEST)).placeNearTarget();
        scene.idle(90);
        scene.world().setKineticSpeed(util.select().position(ffu), 32);
        scene.effects().rotationDirectionIndicator(ffu.above());
        scene.overlay().showText(50)
                .text("It is powered by rotation from above")
                .pointAt(util.vector().topOf(ffu.above())).placeNearTarget();
        scene.idle(60);
        ItemStack hepa = new ItemStack(GeneratedItems.HEPA_FILTER.get());
        scene.overlay().showControls(util.vector().blockSurface(ffu, Direction.NORTH), Pointing.RIGHT, 40).rightClick()
                .withItem(hepa);
        scene.idle(10);
        scene.world().modifyBlockEntity(ffu, FanFilterUnitBlockEntity.class, be -> be.setFilter(hepa.copy()));
        scene.effects().indicateSuccess(ffu);
        scene.overlay().showText(80).attachKeyFrame().colored(PonderPalette.BLUE)
                .text("Insert a filter: HEPA makes the zone Clean, ULPA makes it Ultra-clean")
                .pointAt(util.vector().blockSurface(ffu, Direction.NORTH)).placeNearTarget();
        scene.idle(90);
        scene.overlay().showText(60)
                .text("Filters slowly wear out while the unit is running")
                .pointAt(util.vector().blockSurface(ffu, Direction.NORTH)).placeNearTarget();
        scene.idle(70);
        scene.overlay().showOutline(PonderPalette.GREEN, "zone", util.select().fromTo(1, 1, 1, 3, 3, 3), 90);
        scene.overlay().showText(90).attachKeyFrame()
                .text("Contact aligners and the crystal grower need Clean air, steppers and EUV scanners need Ultra-clean air")
                .pointAt(util.vector().topOf(machine)).placeNearTarget();
        scene.idle(100);
        scene.overlay().showControls(util.vector().blockSurface(machine, Direction.WEST), Pointing.LEFT, 70)
                .withItem(new ItemStack(ModItems.LAB_COAT.get()));
        scene.overlay().showText(90).attachKeyFrame().colored(PonderPalette.RED)
                .text("People are the main source of dust: a player without a lab coat nearby lowers the air by one class")
                .pointAt(util.vector().blockSurface(machine, Direction.WEST)).placeNearTarget();
        scene.idle(100);
        ElementLink<EntityElement> scrap = scene.world().createItemEntity(util.vector().blockSurface(machine, Direction.NORTH),
                util.vector().of(0, 0.2, -0.1), new ItemStack(GeneratedItems.SCRAP_SUBSTRATE.get()));
        scene.overlay().showText(70)
                .text("Contaminated products are thrown out of the front as scrap")
                .pointAt(util.vector().blockSurface(machine, Direction.NORTH)).placeNearTarget();
        scene.idle(80);
        scene.world().modifyEntity(scrap, Entity::discard);
    }

    public static void sputterChamber(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("sputter_chamber", "Thin Films in the Sputter Chamber");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        BlockPos chamber = util.grid().at(2, 1, 2);
        BlockPos ffu = util.grid().at(2, 3, 2);
        scene.world().modifyBlockEntity(ffu, FanFilterUnitBlockEntity.class,
                be -> be.setFilter(new ItemStack(GeneratedItems.HEPA_FILTER.get())));
        scene.world().setKineticSpeed(util.select().position(chamber), 0);
        scene.idle(10);
        scene.world().showSection(util.select().position(chamber), Direction.DOWN);
        scene.idle(15);
        scene.overlay().showText(70).attachKeyFrame()
                .text("The Sputter Chamber coats wafers, glass and platters with thin films")
                .pointAt(util.vector().topOf(chamber)).placeNearTarget();
        scene.idle(80);
        ItemStack target = new ItemStack(GeneratedItems.MAGNETIC_ALLOY_TARGET.get());
        scene.overlay().showControls(util.vector().topOf(chamber), Pointing.DOWN, 40).rightClick().withItem(target);
        scene.idle(10);
        scene.world().modifyBlockEntity(chamber, SputterChamberBlockEntity.class,
                be -> be.getInventory().setStackInSlot(SputterChamberBlockEntity.TARGET_SLOT, target.copy()));
        scene.overlay().showText(70).attachKeyFrame()
                .text("Insert a sputter target first: it wears out, but is not consumed")
                .pointAt(util.vector().topOf(chamber)).placeNearTarget();
        scene.idle(80);
        ItemStack wafer = new ItemStack(ModItems.OXIDIZED_SILICON_WAFER.get());
        scene.overlay().showControls(util.vector().blockSurface(chamber, Direction.NORTH), Pointing.RIGHT, 40).rightClick()
                .withItem(wafer);
        scene.idle(10);
        scene.world().modifyBlockEntity(chamber, SputterChamberBlockEntity.class,
                be -> be.getInventory().setStackInSlot(SputterChamberBlockEntity.INPUT_SLOT, wafer.copy()));
        scene.overlay().showText(50)
                .text("Then insert the part to be coated")
                .pointAt(util.vector().blockSurface(chamber, Direction.NORTH)).placeNearTarget();
        scene.idle(60);
        scene.world().showSection(util.select().position(chamber.south()), Direction.NORTH);
        scene.world().showSection(util.select().fromTo(2, 3, 2, 2, 4, 2), Direction.DOWN);
        scene.idle(10);
        scene.world().setKineticSpeed(util.select().position(chamber), 64);
        scene.effects().indicateSuccess(chamber);
        scene.overlay().showText(70).attachKeyFrame().colored(PonderPalette.GREEN)
                .text("It needs at least medium speed and Clean air")
                .pointAt(util.vector().blockSurface(chamber, Direction.SOUTH)).placeNearTarget();
        scene.idle(80);
        scene.world().modifyBlockEntity(chamber, SputterChamberBlockEntity.class, be -> {
            be.getInventory().setStackInSlot(SputterChamberBlockEntity.INPUT_SLOT, ItemStack.EMPTY);
            be.getInventory().setStackInSlot(SputterChamberBlockEntity.OUTPUT_SLOT,
                    new ItemStack(GeneratedItems.MAGNETIC_FILM_WAFER.get()));
        });
        scene.overlay().showControls(util.vector().blockSurface(chamber, Direction.WEST), Pointing.LEFT, 50)
                .withItem(new ItemStack(GeneratedItems.MAGNETIC_FILM_WAFER.get()));
        scene.overlay().showText(70)
                .text("Automation can insert from any side, but only coated parts come out")
                .pointAt(util.vector().blockSurface(chamber, Direction.WEST)).placeNearTarget();
        scene.idle(80);
    }

    public static void solderingStation(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("soldering_station", "Soldering Circuit Boards");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        BlockPos station = util.grid().at(2, 1, 2);
        Vec3 top = util.vector().topOf(station);
        scene.idle(10);
        scene.world().showSection(util.select().position(station), Direction.DOWN);
        scene.idle(15);
        scene.overlay().showText(70).attachKeyFrame()
                .text("The Soldering Station assembles boards, memory sticks, graphics cards and drives")
                .pointAt(top).placeNearTarget();
        scene.idle(80);
        scene.overlay().showControls(top, Pointing.DOWN, 60).rightClick().withItem(new ItemStack(ModItems.BARE_BLUE_PCB.get()));
        scene.overlay().showText(70)
                .text("Put in the bare board, the components, solder and a soldering iron")
                .pointAt(top).placeNearTarget();
        scene.idle(30);
        scene.overlay().showControls(util.vector().blockSurface(station, Direction.WEST), Pointing.LEFT, 40)
                .withItem(new ItemStack(ModItems.SOLDER.get()));
        scene.idle(50);
        scene.overlay().showText(90).attachKeyFrame().colored(PonderPalette.GREEN)
                .text("Then solder every joint in the board view: hold the iron on a pad until the solder flows")
                .pointAt(top).placeNearTarget();
        scene.idle(100);
        scene.overlay().showText(80).colored(PonderPalette.RED)
                .text("Holding it too long burns the joint, and every burnt joint adds a chance of a defective board")
                .pointAt(top).placeNearTarget();
        scene.idle(90);
        scene.overlay().showControls(util.vector().blockSurface(station, Direction.NORTH), Pointing.RIGHT, 70)
                .withItem(new ItemStack(ModItems.SOLDERING_IRON.get()));
        scene.overlay().showText(80).attachKeyFrame()
                .text("Simple parts can be soldered by hand: hold the part in the off hand and use the soldering iron")
                .pointAt(util.vector().blockSurface(station, Direction.NORTH)).placeNearTarget();
        scene.idle(90);
    }

    public static void airShower(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("air_shower", "Air Shower");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        BlockPos fan = util.grid().at(3, 1, 2);
        BlockPos screen = util.grid().at(2, 1, 2);
        scene.idle(10);
        ElementLink<EntityElement> dirty = scene.world().createItemEntity(util.vector().centerOf(1, 1, 2), Vec3.ZERO,
                new ItemStack(GeneratedItems.RUBBED_COUNTER_GLASS.get()));
        scene.overlay().showText(60).attachKeyFrame()
                .text("Some parts must be cleaned before a critical step")
                .pointAt(util.vector().centerOf(1, 1, 2)).placeNearTarget();
        scene.idle(70);
        scene.world().setKineticSpeed(util.select().position(fan), 0);
        scene.world().showSection(util.select().fromTo(3, 1, 2, 4, 1, 2), Direction.DOWN);
        scene.idle(10);
        scene.world().showSection(util.select().position(screen), Direction.DOWN);
        scene.idle(15);
        scene.world().setKineticSpeed(util.select().position(fan), -64);
        scene.overlay().showText(70).attachKeyFrame()
                .text("An Encased Fan blowing through a Filter Screen creates an air shower")
                .pointAt(util.vector().topOf(screen)).placeNearTarget();
        scene.idle(80);
        scene.world().modifyEntity(dirty, Entity::discard);
        scene.world().createItemEntity(util.vector().centerOf(1, 1, 2), Vec3.ZERO,
                new ItemStack(GeneratedItems.CLEAN_COUNTER_GLASS.get()));
        scene.effects().indicateSuccess(util.grid().at(1, 1, 2));
        scene.overlay().showText(70).colored(PonderPalette.GREEN)
                .text("Items in the air stream behind the screen get cleaned")
                .pointAt(util.vector().centerOf(1, 1, 2)).placeNearTarget();
        scene.idle(80);
    }

    private LithoScenes() {}
}
