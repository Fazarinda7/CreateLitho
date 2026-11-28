package dev.createlitho.gametest;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import dev.createlitho.CreateLitho;
import dev.createlitho.content.clean.Cleanliness;
import dev.createlitho.content.clean.FanFilterUnitBlockEntity;
import dev.createlitho.content.grower.CrystalGrowerBlockEntity;
import dev.createlitho.content.litho.PhotolithographBlockEntity;
import dev.createlitho.content.machine.HorizontalKineticMachineBlock;
import dev.createlitho.content.machine.ProcessingMachineBlockEntity;
import dev.createlitho.content.machine.ProcessingMachineBlockEntity.Status;
import dev.createlitho.content.solder.SolderingStationBlockEntity;
import dev.createlitho.content.sputter.SputterChamberBlockEntity;
import dev.createlitho.registry.GeneratedItems;
import dev.createlitho.registry.ModBlocks;
import dev.createlitho.registry.ModItems;
import dev.createlitho.registry.ModRecipeTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Server-side functional tests: real Create kinetics (creative motor), real blaze burner heat, real recipes.
 * Run with {@code ./gradlew runGameTestServer}.
 */
@GameTestHolder(CreateLitho.MOD_ID)
@PrefixGameTestTemplate(false)
public class LithoGameTests {
    private static final String EMPTY = "empty";
    /** Number of JSON recipes shipped in data/createlitho/recipe (see tools/gen_data.py). */
    private static final int EXPECTED_RECIPES = 212;
    private static final int SPUTTERING = 3, SOLDERING = 18, AIR_SHOWER = 6;

    private static final BlockPos MACHINE = new BlockPos(2, 2, 2);

    // ------------------------------------------------------------------ helpers
    /** Places a machine facing north with a creative motor behind it (south, driving the back shaft). */
    private static void placeMachine(GameTestHelper helper, Block machine, int rpm) {
        helper.setBlock(MACHINE, machine.defaultBlockState().setValue(HorizontalKineticMachineBlock.FACING, Direction.NORTH));
        helper.setBlock(MACHINE.south(), AllBlocks.CREATIVE_MOTOR.getDefaultState()
                .setValue(DirectionalKineticBlock.FACING, Direction.NORTH));
        helper.runAfterDelay(2, () -> {
            CreativeMotorBlockEntity motor = helper.getBlockEntity(MACHINE.south());
            motor.generatedSpeed.setValue(rpm);
        });
    }

    /** Builds a Fan Filter Unit two blocks above the machine, driven from the top by a creative motor. */
    private static void cleanRoom(GameTestHelper helper, ItemStack filter) {
        BlockPos ffu = MACHINE.above(2);
        helper.setBlock(ffu, ModBlocks.FAN_FILTER_UNIT.get().defaultBlockState());
        helper.setBlock(ffu.above(), AllBlocks.CREATIVE_MOTOR.getDefaultState()
                .setValue(DirectionalKineticBlock.FACING, Direction.DOWN));
        FanFilterUnitBlockEntity be = helper.getBlockEntity(ffu);
        be.setFilter(filter);
        helper.runAfterDelay(2, () -> {
            CreativeMotorBlockEntity motor = helper.getBlockEntity(ffu.above());
            motor.generatedSpeed.setValue(64);
        });
    }

    private static void hepa(GameTestHelper helper) {
        cleanRoom(helper, new ItemStack(GeneratedItems.HEPA_FILTER.get()));
    }

    private static void ulpa(GameTestHelper helper) {
        cleanRoom(helper, new ItemStack(GeneratedItems.ULPA_FILTER.get()));
    }

    /** Machines re-evaluate the air once a second: give the FFU time to spin up before feeding them. */
    private static final int AIR_SETTLE = 30;

    private static void placeCreativeBurner(GameTestHelper helper, BlazeBurnerBlock.HeatLevel level) {
        BlockPos pos = MACHINE.below();
        helper.setBlock(pos, AllBlocks.BLAZE_BURNER.getDefaultState().setValue(BlazeBurnerBlock.HEAT_LEVEL, level));
        BlockEntity be = helper.getBlockEntity(pos);
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("isCreative", true);
        be.loadWithComponents(tag, helper.getLevel().registryAccess());
    }

    // ------------------------------------------------------------------ data
    @GameTest(template = EMPTY)
    public static void allRecipesParse(GameTestHelper helper) {
        var rm = helper.getLevel().getRecipeManager();
        long ours = rm.getRecipes().stream().filter(h -> h.id().getNamespace().equals(CreateLitho.MOD_ID)).count();
        helper.assertTrue(ours == EXPECTED_RECIPES, "Expected " + EXPECTED_RECIPES + " createlitho recipes, loaded " + ours
                + " (a JSON failed to parse - see log)");
        helper.assertTrue(rm.getAllRecipesFor(ModRecipeTypes.CRYSTAL_GROWING.get()).size() == 2, "crystal_growing recipes");
        helper.assertTrue(rm.getAllRecipesFor(ModRecipeTypes.PHOTOLITHOGRAPHY.get()).size() == 12, "photolithography recipes");
        helper.assertTrue(rm.getAllRecipesFor(ModRecipeTypes.SPUTTERING.get()).size() == SPUTTERING, "sputtering recipes");
        helper.assertTrue(rm.getAllRecipesFor(ModRecipeTypes.SOLDERING.get()).size() == SOLDERING, "soldering recipes");
        helper.assertTrue(rm.getAllRecipesFor(ModRecipeTypes.AIR_SHOWER.get()).size() == AIR_SHOWER, "air shower recipes");
        helper.succeed();
    }

    // ------------------------------------------------------------------ crystal grower
    @GameTest(template = EMPTY, timeoutTicks = 600)
    public static void growerGrowsSiliconBoule(GameTestHelper helper) {
        hepa(helper);
        placeCreativeBurner(helper, BlazeBurnerBlock.HeatLevel.KINDLED);
        placeMachine(helper, ModBlocks.CRYSTAL_GROWER.get(), 256);
        CrystalGrowerBlockEntity be = helper.getBlockEntity(MACHINE);
        helper.runAfterDelay(AIR_SETTLE, () -> {
            helper.assertTrue(be.getCleanliness() == Cleanliness.CLEAN, "HEPA zone expected, got " + be.getCleanliness());
            helper.assertTrue(be.insert(new ItemStack(ModItems.SILICON_SEED_CRYSTAL.get()), false).isEmpty(), "seed rejected");
            helper.assertTrue(be.insert(new ItemStack(ModItems.POLYSILICON.get(), 4), false).isEmpty(), "polysilicon rejected");
            helper.assertTrue(be.insert(new ItemStack(Items.REDSTONE), false).isEmpty(), "dopant rejected");
        });
        helper.succeedWhen(() -> {
            ItemStack out = be.getInventory().getStackInSlot(CrystalGrowerBlockEntity.OUTPUT_SLOT);
            helper.assertTrue(out.is(ModItems.SILICON_BOULE.get()), "no boule yet, status " + be.getStatus());
            helper.assertTrue(be.getSeed().is(ModItems.SILICON_SEED_CRYSTAL.get()), "seed must not be consumed");
        });
    }

    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void growerRequiresHeat(GameTestHelper helper) {
        placeMachine(helper, ModBlocks.CRYSTAL_GROWER.get(), 256);
        CrystalGrowerBlockEntity be = helper.getBlockEntity(MACHINE);
        be.insert(new ItemStack(ModItems.SILICON_SEED_CRYSTAL.get()), false);
        be.insert(new ItemStack(ModItems.POLYSILICON.get(), 4), false);
        be.insert(new ItemStack(Items.REDSTONE), false);
        helper.runAfterDelay(100, () -> {
            helper.assertTrue(be.getStatus() == Status.NO_HEAT, "expected NO_HEAT, got " + be.getStatus());
            helper.assertTrue(be.getInventory().getStackInSlot(CrystalGrowerBlockEntity.OUTPUT_SLOT).isEmpty(), "grew without heat");
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------ photolithographs
    private static PhotolithographBlockEntity litho(GameTestHelper helper, Block machine, int rpm, ItemStack mask, int wafers) {
        placeMachine(helper, machine, rpm);
        PhotolithographBlockEntity be = helper.getBlockEntity(MACHINE);
        helper.runAfterDelay(AIR_SETTLE, () -> {
            var handler = be.getAutomationHandler();
            helper.assertTrue(handler.insertItem(PhotolithographBlockEntity.MASK_SLOT, mask, false).isEmpty(), "mask rejected");
            helper.assertTrue(be.insertWafers(new ItemStack(ModItems.COATED_SILICON_WAFER.get(), wafers), false).isEmpty(),
                    "wafers rejected");
        });
        return be;
    }

    @GameTest(template = EMPTY, timeoutTicks = 400)
    public static void contactAlignerExposesDipWafers(GameTestHelper helper) {
        hepa(helper);
        PhotolithographBlockEntity be = litho(helper, ModBlocks.CONTACT_ALIGNER.get(), 256,
                new ItemStack(ModItems.DIP_PHOTOMASK.get()), 2);
        helper.succeedWhen(() -> {
            ItemStack out = be.getOutput();
            helper.assertTrue(out.is(ModItems.EXPOSED_WAFER_DIP.get()) && out.getCount() == 2,
                    "output " + out + ", status " + be.getStatus());
            // contact printing wears the mask on every exposure
            helper.assertTrue(be.getMask().getDamageValue() == 2, "mask damage " + be.getMask().getDamageValue());
        });
    }

    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void contactAlignerRejectsEuvReticle(GameTestHelper helper) {
        PhotolithographBlockEntity be = litho(helper, ModBlocks.CONTACT_ALIGNER.get(), 256,
                new ItemStack(ModItems.CPU_EUV_RETICLE.get()), 1);
        helper.runAfterDelay(AIR_SETTLE + 40, () -> {
            helper.assertTrue(be.getStatus() == Status.RESOLUTION_TOO_LOW, "expected RESOLUTION_TOO_LOW, got " + be.getStatus());
            helper.assertTrue(be.getOutput().isEmpty(), "exposed with a too old machine");
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY, timeoutTicks = 400)
    public static void stepperRunsOlderRecipesAndMemory(GameTestHelper helper) {
        ulpa(helper);
        PhotolithographBlockEntity be = litho(helper, ModBlocks.DUV_STEPPER.get(), 128,
                new ItemStack(ModItems.MEMORY_RETICLE.get()), 1);
        helper.succeedWhen(() -> helper.assertTrue(be.getOutput().is(ModItems.EXPOSED_WAFER_MEMORY.get()),
                "output " + be.getOutput() + ", status " + be.getStatus()));
    }

    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void euvScannerNeedsFastRotation(GameTestHelper helper) {
        PhotolithographBlockEntity be = litho(helper, ModBlocks.EUV_SCANNER.get(), 32,
                new ItemStack(ModItems.CPU_EUV_RETICLE.get()), 1);
        helper.runAfterDelay(AIR_SETTLE + 50, () -> {
            helper.assertTrue(be.getStatus() == Status.TOO_SLOW, "expected TOO_SLOW, got " + be.getStatus());
            helper.assertTrue(be.getOutput().isEmpty(), "worked below minimum speed");
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY, timeoutTicks = 400)
    public static void euvScannerExposesCpuWafer(GameTestHelper helper) {
        ulpa(helper);
        PhotolithographBlockEntity be = litho(helper, ModBlocks.EUV_SCANNER.get(), 256,
                new ItemStack(ModItems.CPU_EUV_RETICLE.get()), 1);
        helper.succeedWhen(() -> helper.assertTrue(be.getOutput().is(ModItems.EXPOSED_WAFER_CPU.get()),
                "output " + be.getOutput() + ", status " + be.getStatus()));
    }

    // ------------------------------------------------------------------ clean air (v0.2)
    private static void assertAir(GameTestHelper helper, ProcessingMachineBlockEntity be, Cleanliness air, float chance) {
        helper.assertTrue(be.getCleanliness() == air, "air " + be.getCleanliness() + ", expected " + air);
        helper.assertTrue(Math.abs(be.getContaminationChance() - chance) < 1e-4,
                "contamination " + be.getContaminationChance() + ", expected " + chance);
    }

    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void unfilteredAirRisksContamination(GameTestHelper helper) {
        placeMachine(helper, ModBlocks.CONTACT_ALIGNER.get(), 256);
        PhotolithographBlockEntity be = helper.getBlockEntity(MACHINE);
        helper.runAfterDelay(AIR_SETTLE, () -> {
            assertAir(helper, be, Cleanliness.NONE, 0.5f);      // contact printing needs a clean zone: one class short
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void hepaIsNotEnoughForStepper(GameTestHelper helper) {
        hepa(helper);
        placeMachine(helper, ModBlocks.DUV_STEPPER.get(), 128);
        PhotolithographBlockEntity be = helper.getBlockEntity(MACHINE);
        helper.runAfterDelay(AIR_SETTLE + 10, () -> {
            assertAir(helper, be, Cleanliness.CLEAN, 0.5f);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void stepperWithoutFfuAlmostAlwaysFails(GameTestHelper helper) {
        placeMachine(helper, ModBlocks.DUV_STEPPER.get(), 128);
        PhotolithographBlockEntity be = helper.getBlockEntity(MACHINE);
        helper.runAfterDelay(AIR_SETTLE, () -> {
            assertAir(helper, be, Cleanliness.NONE, 0.9f);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void ffuWithoutFilterDoesNothing(GameTestHelper helper) {
        cleanRoom(helper, ItemStack.EMPTY);
        placeMachine(helper, ModBlocks.CONTACT_ALIGNER.get(), 256);
        PhotolithographBlockEntity be = helper.getBlockEntity(MACHINE);
        helper.runAfterDelay(AIR_SETTLE + 10, () -> {
            assertAir(helper, be, Cleanliness.NONE, 0.5f);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void ulpaGivesUltracleanAir(GameTestHelper helper) {
        ulpa(helper);
        placeMachine(helper, ModBlocks.EUV_SCANNER.get(), 256);
        PhotolithographBlockEntity be = helper.getBlockEntity(MACHINE);
        helper.runAfterDelay(AIR_SETTLE + 10, () -> {
            assertAir(helper, be, Cleanliness.ULTRACLEAN, 0f);
            FanFilterUnitBlockEntity ffu = helper.getBlockEntity(MACHINE.above(2));
            helper.assertTrue(ffu.isWorking(), "FFU should be running");
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------ sputter chamber (v0.2)
    @GameTest(template = EMPTY, timeoutTicks = 400)
    public static void sputterChamberDepositsMagneticFilm(GameTestHelper helper) {
        hepa(helper);
        placeMachine(helper, ModBlocks.SPUTTER_CHAMBER.get(), 128);
        SputterChamberBlockEntity be = helper.getBlockEntity(MACHINE);
        helper.runAfterDelay(AIR_SETTLE, () -> {
            var handler = be.getAutomationHandler();
            helper.assertTrue(handler.insertItem(SputterChamberBlockEntity.TARGET_SLOT,
                    new ItemStack(GeneratedItems.MAGNETIC_ALLOY_TARGET.get()), false).isEmpty(), "target rejected");
            helper.assertTrue(be.insertSubstrate(new ItemStack(ModItems.OXIDIZED_SILICON_WAFER.get(), 2), false).isEmpty(),
                    "substrate rejected");
        });
        helper.succeedWhen(() -> {
            ItemStack out = be.getOutput();
            helper.assertTrue(out.is(GeneratedItems.MAGNETIC_FILM_WAFER.get()) && out.getCount() == 2,
                    "output " + out + ", status " + be.getStatus());
            helper.assertTrue(be.getTarget().getDamageValue() == 2, "target wear " + be.getTarget().getDamageValue());
        });
    }

    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void sputterChamberNeedsTarget(GameTestHelper helper) {
        hepa(helper);
        placeMachine(helper, ModBlocks.SPUTTER_CHAMBER.get(), 128);
        SputterChamberBlockEntity be = helper.getBlockEntity(MACHINE);
        helper.runAfterDelay(AIR_SETTLE, () ->
                be.insertSubstrate(new ItemStack(ModItems.OXIDIZED_SILICON_WAFER.get()), false));
        helper.runAfterDelay(AIR_SETTLE + 40, () -> {
            helper.assertTrue(be.getStatus() == Status.NO_TARGET, "expected NO_TARGET, got " + be.getStatus());
            helper.assertTrue(be.getOutput().isEmpty(), "sputtered without a target");
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------ soldering station (v0.2)
    private static SolderingStationBlockEntity loadedStation(GameTestHelper helper) {
        helper.setBlock(MACHINE, ModBlocks.SOLDERING_STATION.get().defaultBlockState());
        SolderingStationBlockEntity be = helper.getBlockEntity(MACHINE);
        var inv = be.inventory;
        inv.setStackInSlot(SolderingStationBlockEntity.BASE, new ItemStack(ModItems.BARE_BLUE_PCB.get()));
        ItemStack[] parts = {new ItemStack(GeneratedItems.STACKED_VRAM_CHIP.get()), new ItemStack(GeneratedItems.STACKED_VRAM_CHIP.get()),
                new ItemStack(GeneratedItems.GRAPHICS_CHIP.get()), new ItemStack(GeneratedItems.HEATSINK.get()),
                new ItemStack(ModItems.CRYSTAL_OSCILLATOR.get()), new ItemStack(ModItems.CAPACITOR.get()),
                new ItemStack(ModItems.CAPACITOR.get()), new ItemStack(GeneratedItems.CARD_BRACKET.get())};
        for (int i = 0; i < parts.length; i++)
            inv.setStackInSlot(SolderingStationBlockEntity.PARTS_START + i, parts[i]);
        inv.setStackInSlot(SolderingStationBlockEntity.SOLDER, new ItemStack(ModItems.SOLDER.get(), 4));
        inv.setStackInSlot(SolderingStationBlockEntity.IRON, new ItemStack(ModItems.SOLDERING_IRON.get()));
        return be;
    }

    private static final ResourceLocation CARD_RECIPE = CreateLitho.id("soldering/accelerated_colour_card");

    @GameTest(template = EMPTY)
    public static void solderingStationBuildsCard(GameTestHelper helper) {
        SolderingStationBlockEntity be = loadedStation(helper);
        var h = SolderingStationBlockEntity.findRecipe(helper.getLevel(), be.inventory);
        helper.assertTrue(h != null && h.id().equals(CARD_RECIPE), "recipe not matched: " + (h == null ? null : h.id()));
        be.finishSoldering(helper.makeMockPlayer(GameType.SURVIVAL), CARD_RECIPE, 0);
        var inv = be.inventory;
        helper.assertTrue(inv.getStackInSlot(SolderingStationBlockEntity.OUTPUT).is(GeneratedItems.ACCELERATED_COLOUR_CARD.get()),
                "output " + inv.getStackInSlot(SolderingStationBlockEntity.OUTPUT));
        helper.assertTrue(inv.getStackInSlot(SolderingStationBlockEntity.BASE).isEmpty(), "board not consumed");
        helper.assertTrue(inv.getStackInSlot(SolderingStationBlockEntity.SOLDER).getCount() == 1, "solder must drop 4 -> 1");
        helper.assertTrue(inv.getStackInSlot(SolderingStationBlockEntity.IRON).getDamageValue() == 1, "iron must wear");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void solderingAllJointsBurntGivesScrap(GameTestHelper helper) {
        SolderingStationBlockEntity be = loadedStation(helper);
        be.finishSoldering(helper.makeMockPlayer(GameType.SURVIVAL), CARD_RECIPE, 20);
        helper.assertTrue(be.inventory.getStackInSlot(SolderingStationBlockEntity.OUTPUT).is(GeneratedItems.ELECTRONIC_SCRAP.get()),
                "output " + be.inventory.getStackInSlot(SolderingStationBlockEntity.OUTPUT));
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void solderingRejectsWrongRecipeId(GameTestHelper helper) {
        SolderingStationBlockEntity be = loadedStation(helper);
        be.finishSoldering(helper.makeMockPlayer(GameType.SURVIVAL), CreateLitho.id("soldering/ccfl_lamp"), 0);
        helper.assertTrue(be.inventory.getStackInSlot(SolderingStationBlockEntity.OUTPUT).isEmpty(), "crafted a mismatched recipe");
        helper.assertTrue(!be.inventory.getStackInSlot(SolderingStationBlockEntity.BASE).isEmpty(), "consumed inputs");
        helper.succeed();
    }
}
