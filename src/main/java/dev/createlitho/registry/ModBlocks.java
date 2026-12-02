package dev.createlitho.registry;

import dev.createlitho.CreateLitho;
import dev.createlitho.computer.chassis.ComputerCaseBlock;
import dev.createlitho.computer.cable.CableBlock;
import dev.createlitho.computer.cable.CableType;
import dev.createlitho.computer.monitor.MonitorBlock;
import dev.createlitho.computer.peripheral.KeyboardBlock;
import dev.createlitho.computer.peripheral.MouseBlock;
import dev.createlitho.computer.power.PowerSupplyBlock;
import dev.createlitho.content.clean.FanFilterUnitBlock;
import dev.createlitho.content.clean.FilterScreenBlock;
import dev.createlitho.content.grower.CrystalGrowerBlock;
import dev.createlitho.content.litho.LithoTier;
import dev.createlitho.content.litho.PhotolithographBlock;
import dev.createlitho.content.solder.SolderingStationBlock;
import dev.createlitho.content.sputter.SputterChamberBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(CreateLitho.MOD_ID);

    private static BlockBehaviour.Properties machine(MapColor color) {
        return BlockBehaviour.Properties.of().mapColor(color).strength(3.0f, 6.0f)
                .sound(SoundType.NETHERITE_BLOCK).requiresCorrectToolForDrops().noOcclusion()
                .isRedstoneConductor((s, l, p) -> false);
    }

    public static final DeferredBlock<CrystalGrowerBlock> CRYSTAL_GROWER = BLOCKS.register("crystal_grower",
            () -> new CrystalGrowerBlock(machine(MapColor.COLOR_ORANGE)));
    public static final DeferredBlock<PhotolithographBlock> CONTACT_ALIGNER = BLOCKS.register("contact_aligner",
            () -> new PhotolithographBlock(machine(MapColor.STONE), LithoTier.CONTACT));
    public static final DeferredBlock<PhotolithographBlock> DUV_STEPPER = BLOCKS.register("duv_stepper",
            () -> new PhotolithographBlock(machine(MapColor.COLOR_YELLOW), LithoTier.STEPPER));
    public static final DeferredBlock<PhotolithographBlock> EUV_SCANNER = BLOCKS.register("euv_scanner",
            () -> new PhotolithographBlock(machine(MapColor.COLOR_GRAY), LithoTier.EUV));
    public static final DeferredBlock<SputterChamberBlock> SPUTTER_CHAMBER = BLOCKS.register("sputter_chamber",
            () -> new SputterChamberBlock(machine(MapColor.COLOR_PURPLE)));
    public static final DeferredBlock<FanFilterUnitBlock> FAN_FILTER_UNIT = BLOCKS.register("fan_filter_unit",
            () -> new FanFilterUnitBlock(machine(MapColor.SNOW)));
    public static final DeferredBlock<FilterScreenBlock> FILTER_SCREEN = BLOCKS.register("filter_screen",
            () -> new FilterScreenBlock(BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).strength(1.5f)
                    .sound(SoundType.LANTERN).noOcclusion().isRedstoneConductor((s, l, p) -> false)
                    .isSuffocating((s, l, p) -> false).isViewBlocking((s, l, p) -> false)));
    public static final DeferredBlock<SolderingStationBlock> SOLDERING_STATION = BLOCKS.register("soldering_station",
            () -> new SolderingStationBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.0f)
                    .sound(SoundType.WOOD).noOcclusion()));

    // ---------------------------------------------------------------- computers
    public static final DeferredBlock<ComputerCaseBlock> COMPUTER_CASE = BLOCKS.register("computer_case",
            () -> new ComputerCaseBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(3.0f, 6.0f)
                    .sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion()
                    .isRedstoneConductor((s, l, p) -> false)));
    public static final DeferredBlock<MonitorBlock> MONITOR = BLOCKS.register("monitor",
            () -> new MonitorBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(2.0f)
                    .sound(SoundType.STONE).noOcclusion().isRedstoneConductor((s, l, p) -> false)));
    public static final DeferredBlock<KeyboardBlock> KEYBOARD = BLOCKS.register("keyboard",
            () -> new KeyboardBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(2.0f)
                    .sound(SoundType.WOOD).noOcclusion().isRedstoneConductor((s, l, p) -> false)));
    public static final DeferredBlock<MouseBlock> MOUSE = BLOCKS.register("mouse",
            () -> new MouseBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(2.0f)
                    .sound(SoundType.WOOD).noOcclusion().isRedstoneConductor((s, l, p) -> false)));
    public static final DeferredBlock<PowerSupplyBlock> POWER_SUPPLY = BLOCKS.register("power_supply",
            () -> new PowerSupplyBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(3.0f, 6.0f)
                    .sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion()
                    .isRedstoneConductor((s, l, p) -> false)));
    public static final DeferredBlock<PowerSupplyBlock> SERVER_POWER_SUPPLY = BLOCKS.register("server_power_supply",
            () -> new PowerSupplyBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(3.0f, 6.0f)
                    .sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion()
                    .isRedstoneConductor((s, l, p) -> false)));

    public static final DeferredBlock<CableBlock> POWER_CABLE = BLOCKS.register("power_cable",
            () -> new CableBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_YELLOW).strength(1.0f)
                    .sound(SoundType.COPPER).noOcclusion(), CableType.POWER, ModBlockEntities.POWER_CABLE.get()));
    public static final DeferredBlock<CableBlock> VIDEO_CABLE = BLOCKS.register("video_cable",
            () -> new CableBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN).strength(1.0f)
                    .sound(SoundType.COPPER).noOcclusion(), CableType.VIDEO, ModBlockEntities.VIDEO_CABLE.get()));
    public static final DeferredBlock<CableBlock> LITHLNK_CABLE = BLOCKS.register("lithlink_cable",
            () -> new CableBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GREEN).strength(1.0f)
                    .sound(SoundType.COPPER).noOcclusion(), CableType.LITHLNK, ModBlockEntities.LITHLNK_CABLE.get()));

    static {
        for (ModFluids.FluidEntry f : ModFluids.ALL)
            f.createBlockAndBucket();
    }

    private ModBlocks() {}
}
