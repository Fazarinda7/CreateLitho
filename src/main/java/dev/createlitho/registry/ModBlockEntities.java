package dev.createlitho.registry;

import dev.createlitho.CreateLitho;
import dev.createlitho.computer.chassis.ComputerCaseBlockEntity;
import dev.createlitho.computer.cable.CableBlockEntity;
import dev.createlitho.computer.cable.CableType;
import dev.createlitho.computer.monitor.MonitorBlockEntity;
import dev.createlitho.computer.peripheral.KeyboardBlockEntity;
import dev.createlitho.computer.peripheral.MouseBlockEntity;
import dev.createlitho.computer.power.PowerCableBlockEntity;
import dev.createlitho.computer.power.PowerSupplyBlockEntity;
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

    // ---------------------------------------------------------------- computers
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ComputerCaseBlockEntity>> COMPUTER_CASE =
            BLOCK_ENTITIES.register("computer_case", () -> BlockEntityType.Builder.of(ComputerCaseBlockEntity::new,
                    ModBlocks.COMPUTER_CASE.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MonitorBlockEntity>> MONITOR =
            BLOCK_ENTITIES.register("monitor", () -> BlockEntityType.Builder.of(MonitorBlockEntity::new,
                    ModBlocks.MONITOR.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<KeyboardBlockEntity>> KEYBOARD =
            BLOCK_ENTITIES.register("keyboard", () -> BlockEntityType.Builder.of(KeyboardBlockEntity::new,
                    ModBlocks.KEYBOARD.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MouseBlockEntity>> MOUSE =
            BLOCK_ENTITIES.register("mouse", () -> BlockEntityType.Builder.of(MouseBlockEntity::new,
                    ModBlocks.MOUSE.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PowerSupplyBlockEntity>> POWER_SUPPLY =
            BLOCK_ENTITIES.register("power_supply", () -> BlockEntityType.Builder.of(PowerSupplyBlockEntity::new,
                    ModBlocks.POWER_SUPPLY.get(), ModBlocks.SERVER_POWER_SUPPLY.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PowerCableBlockEntity>> POWER_CABLE =
            BLOCK_ENTITIES.register("power_cable", () -> BlockEntityType.Builder.of(
                    (pos, state) -> new PowerCableBlockEntity(ModBlockEntities.POWER_CABLE.get(), pos, state),
                    ModBlocks.POWER_CABLE.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CableBlockEntity>> VIDEO_CABLE =
            BLOCK_ENTITIES.register("video_cable", () -> BlockEntityType.Builder.of(
                    (pos, state) -> new CableBlockEntity(CableType.VIDEO, ModBlockEntities.VIDEO_CABLE.get(), pos, state),
                    ModBlocks.VIDEO_CABLE.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CableBlockEntity>> LITHLNK_CABLE =
            BLOCK_ENTITIES.register("lithlink_cable", () -> BlockEntityType.Builder.of(
                    (pos, state) -> new CableBlockEntity(CableType.LITHLNK, ModBlockEntities.LITHLNK_CABLE.get(), pos, state),
                    ModBlocks.LITHLNK_CABLE.get()).build(null));

    private ModBlockEntities() {}
}
