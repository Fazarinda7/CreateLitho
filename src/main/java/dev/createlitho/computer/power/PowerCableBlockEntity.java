package dev.createlitho.computer.power;

import dev.createlitho.computer.cable.CableBlockEntity;
import dev.createlitho.computer.cable.CableType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** The power cable: carries power from a PSU to a computer. */
public class PowerCableBlockEntity extends CableBlockEntity {
    public PowerCableBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(CableType.POWER, type, pos, state);
    }
}
