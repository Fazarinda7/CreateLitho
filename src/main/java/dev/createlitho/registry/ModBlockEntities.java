package dev.createlitho.registry;

import dev.createlitho.CreateLitho;
import dev.createlitho.content.computer.PcCaseBlockEntity;
import dev.createlitho.content.clean.FanFilterUnitBlockEntity;
import dev.createlitho.content.grower.CrystalGrowerBlockEntity;
import dev.createlitho.content.litho.PhotolithographBlockEntity;
import dev.createlitho.content.solder.SolderingStationBlockEntity;
import dev.createlitho.content.sputter.SputterChamberBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

@SuppressWarnings("DataFlowIssue")
public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, CreateLitho.MOD_ID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CrystalGrowerBlockEntity>> CRYSTAL_GROWER =
            BLOCK_ENTITIES.register("crystal_grower", () -> BlockEntityType.Builder.of(CrystalGrowerBlockEntity::new,
                    ModBlocks.CRYSTAL_GROWER.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PhotolithographBlockEntity>> PHOTOLITHOGRAPH =
            BLOCK_ENTITIES.register("photolithograph", () -> BlockEntityType.Builder.of(PhotolithographBlockEntity::new,
                    ModBlocks.CONTACT_ALIGNER.get(), ModBlocks.DUV_STEPPER.get(), ModBlocks.EUV_SCANNER.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SputterChamberBlockEntity>> SPUTTER_CHAMBER =
            BLOCK_ENTITIES.register("sputter_chamber", () -> BlockEntityType.Builder.of(SputterChamberBlockEntity::new,
                    ModBlocks.SPUTTER_CHAMBER.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FanFilterUnitBlockEntity>> FAN_FILTER_UNIT =
            BLOCK_ENTITIES.register("fan_filter_unit", () -> BlockEntityType.Builder.<FanFilterUnitBlockEntity>of(
                    (pos, state) -> new FanFilterUnitBlockEntity(ModBlockEntities.FAN_FILTER_UNIT.get(), pos, state),
                    ModBlocks.FAN_FILTER_UNIT.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SolderingStationBlockEntity>> SOLDERING_STATION =
            BLOCK_ENTITIES.register("soldering_station", () -> BlockEntityType.Builder.of(SolderingStationBlockEntity::new,
                    ModBlocks.SOLDERING_STATION.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PcCaseBlockEntity>> PC_CASE =
            BLOCK_ENTITIES.register("pc_case", () -> BlockEntityType.Builder.of(PcCaseBlockEntity::new,
                    ModBlocks.PC_CASE.get()).build(null));

    private ModBlockEntities() {}
}
