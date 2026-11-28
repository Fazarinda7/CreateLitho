package dev.createlitho.computer.power;

import dev.createlitho.computer.hardware.HardwareRegistry;
import dev.createlitho.computer.hardware.PsuSpec;
import dev.createlitho.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Optional;

/** Power supply block entity: exposes its wattage and cooling to the cable network and spins its fan. */
public class PowerSupplyBlockEntity extends BlockEntity {
    private float fanAngle;

    public PowerSupplyBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.POWER_SUPPLY.get(), pos, state);
    }

    private Optional<PsuSpec> spec() {
        return HardwareRegistry.psu(getBlockState().getBlock());
    }

    public int wattage() {
        return spec().map(PsuSpec::wattage).orElse(0);
    }

    public boolean activeCooling() {
        return spec().map(PsuSpec::activeCooling).orElse(false);
    }

    @Override
    public void tick() {
        if (level != null && !level.isClientSide && activeCooling())
            fanAngle += 0.3f;
        else if (level != null && level.isClientSide)
            fanAngle += 0.15f;
    }

    public float getFanAngle() {
        return fanAngle;
    }
}
