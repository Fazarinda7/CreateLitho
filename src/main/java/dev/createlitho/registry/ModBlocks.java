package dev.createlitho.registry;

import dev.createlitho.CreateLitho;
import dev.createlitho.content.clean.FanFilterUnitBlock;
import dev.createlitho.content.clean.FilterScreenBlock;
import dev.createlitho.content.grower.CrystalGrowerBlock;
import dev.createlitho.content.computer.PcCaseBlock;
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
    public static final DeferredBlock<PcCaseBlock> PC_CASE = BLOCKS.register("pc_case",
            () -> new PcCaseBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_GRAY).strength(2.5f, 5.0f)
                    .sound(SoundType.METAL).noOcclusion().isRedstoneConductor((s, l, p) -> false)));

    static {
        for (ModFluids.FluidEntry f : ModFluids.ALL)
            f.createBlockAndBucket();
    }

    private ModBlocks() {}

}
