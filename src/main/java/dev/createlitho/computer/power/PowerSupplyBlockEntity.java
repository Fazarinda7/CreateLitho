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

    public void serverTick() {
        if (level == null || level.isClientSide)
            return;
        if (activeCooling())
            fanAngle += 0.3f;
    }

    /** Sends the current state to clients (triggers the block-entity update packet). */
    public void sendData() {
        if (level != null && !level.isClientSide)
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState());
    }

    public float getFanAngle() {
        return fanAngle;
    }
}
