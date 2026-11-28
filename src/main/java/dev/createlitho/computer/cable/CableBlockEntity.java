package dev.createlitho.computer.cable;

import dev.createlitho.computer.chassis.ComputerCaseBlockEntity;
import dev.createlitho.computer.monitor.MonitorBlockEntity;
import dev.createlitho.computer.peripheral.KeyboardBlockEntity;
import dev.createlitho.computer.peripheral.MouseBlockEntity;
import dev.createlitho.computer.power.PowerSupplyBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.EnumSet;
import java.util.Set;

/**
 * Base for the three cable types. A cable is a thin block that connects the devices on opposite sides; it
 * tracks which sides are attached so it can render a sagging strand between connected devices. Devices query
 * a cable's {@link #farDevice(Direction)} to find what is on the other end.
 */
public class CableBlockEntity extends BlockEntity {
    private final CableType type;
    private Set<Direction> connected = EnumSet.noneOf(Direction.class);

    public CableBlockEntity(CableType type, net.minecraft.world.level.block.entity.BlockEntityType<?> type_,
                            BlockPos pos, BlockState state) {
        super(type_, pos, state);
        this.type = type;
    }

    public CableType cableType() {
        return type;
    }

    @Override
    public void tick() {
        if (level == null)
            return;
        if (level.isClientSide)
            return;
        Set<Direction> now = EnumSet.noneOf(Direction.class);
        for (Direction dir : Direction.values()) {
            if (isDevice(level.getBlockEntity(worldPosition.relative(dir))))
                now.add(dir);
        }
        if (!now.equals(connected)) {
            connected = now;
            setChanged();
        }
    }

    private static boolean isDevice(BlockEntity be) {
        return be instanceof ComputerCaseBlockEntity || be instanceof MonitorBlockEntity
                || be instanceof PowerSupplyBlockEntity || be instanceof KeyboardBlockEntity
                || be instanceof MouseBlockEntity;
    }

    public Set<Direction> connectedSides() {
        return connected;
    }

    /** The block entity on the far side of this cable in the given direction (the direction *from* the cable). */
    public BlockEntity farDevice(Direction fromCable) {
        if (level == null)
            return null;
        return level.getBlockEntity(worldPosition.relative(fromCable));
    }

    /** Whether the far side in {@code fromCable} is a device of the expected class. */
    public <T> T farDeviceAs(Direction fromCable, Class<T> clazz) {
        BlockEntity be = farDevice(fromCable);
        return clazz.isInstance(be) ? clazz.cast(be) : null;
    }

    /** The direction from this cable towards the given target block position, or null if not adjacent. */
    public Direction directionTo(BlockPos target) {
        Direction dir = Direction.getNearest(target.getX() - worldPosition.getX(),
                target.getY() - worldPosition.getY(), target.getZ() - worldPosition.getZ());
        return worldPosition.relative(dir).equals(target) ? dir : null;
    }
}
