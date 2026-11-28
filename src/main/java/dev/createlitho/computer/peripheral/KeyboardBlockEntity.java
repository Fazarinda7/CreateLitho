package dev.createlitho.computer.peripheral;

import dev.createlitho.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * A keyboard. Holds a queue of key bytes that a connected computer reads over a LithLink cable. Keys are
 * queued from the keyboard's small GUI (or programmatically); the computer's VM reads them via input port 1.
 */
public class KeyboardBlockEntity extends BlockEntity implements MenuProvider {
    private final Deque<Integer> keys = new ArrayDeque<>();
    private boolean connected;

    public KeyboardBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.KEYBOARD.get(), pos, state);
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

    public void sendText(String text) {
        for (char c : text.toCharArray())
            if (c >= 0 && c <= 0xFF)
                keys.addLast((int) c);
        if (!keys.isEmpty())
            setChanged();
    }

    /** Returns the next queued key byte, or -1 when the queue is empty. */
    public int pollKey() {
        return keys.isEmpty() ? -1 : keys.pollFirst();
    }

    public int queued() {
        return keys.size();
    }

    public boolean stillValid(Player player) {
        return level != null && level.getBlockEntity(worldPosition) == this
                && player.distanceToSqr(worldPosition.getX() + .5, worldPosition.getY() + .5,
                worldPosition.getZ() + .5) <= 64;
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.createlitho.keyboard");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new KeyboardMenu(id, inv, this);
    }
}
