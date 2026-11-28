package dev.createlitho.computer.peripheral;

import dev.createlitho.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * A wired mouse. Records relative movement events that a connected computer reads over a LithLink cable
 * (input port 2: x delta, then y delta as two separate reads; -1 when there is no pending movement).
 */
public class MouseBlockEntity extends BlockEntity implements MenuProvider {
    private final Deque<Integer> movement = new ArrayDeque<>();
    private int x;
    private int y;
    private boolean connected;

    public MouseBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.MOUSE.get(), pos, state);
    }

    public void serverTick() {
        if (level == null || level.isClientSide)
            return;
        boolean was = connected;
        connected = false;
        for (Direction dir : Direction.values()) {
            BlockEntity be = level.getBlockEntity(worldPosition.relative(dir));
            if (be instanceof dev.createlitho.computer.cable.CableBlockEntity cable
                    && cable.cableType() == dev.createlitho.computer.cable.CableType.LITHLNK
                    && cable.farDevice(dir) instanceof dev.createlitho.computer.chassis.ComputerCaseBlockEntity) {
                connected = true;
                break;
            }
        }
        if (connected != was)
            sendData();
    }

    /** Sends the current state to clients (triggers the block-entity update packet). */
    public void sendData() {
        if (level != null && !level.isClientSide)
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState());
    }

    public boolean isConnectedTo(BlockPos computer) {
        if (level == null)
            return false;
        for (Direction dir : Direction.values()) {
            BlockEntity be = level.getBlockEntity(worldPosition.relative(dir));
            if (be instanceof dev.createlitho.computer.cable.CableBlockEntity cable
                    && cable.cableType() == dev.createlitho.computer.cable.CableType.LITHLNK) {
                BlockEntity far = cable.farDevice(dir);
                if (far != null && far.getBlockPos().equals(computer))
                    return true;
            }
        }
        return false;
    }

    public void addMovement(int dx, int dy) {
        movement.addLast(dx);
        movement.addLast(dy);
        x += dx;
        y += dy;
        if (!movement.isEmpty())
            setChanged();
    }

    public int pollX() {
        return movement.isEmpty() ? -1 : movement.pollFirst();
    }

    public int pollY() {
        return movement.isEmpty() ? -1 : movement.pollFirst();
    }

    public int x() {
        return x;
    }

    public int y() {
        return y;
    }

    public boolean stillValid(Player player) {
        return level != null && level.getBlockEntity(worldPosition) == this
                && player.distanceToSqr(worldPosition.getX() + .5, worldPosition.getY() + .5,
                worldPosition.getZ() + .5) <= 64;
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.createlitho.mouse");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new MouseMenu(id, inv, this);
    }
}
