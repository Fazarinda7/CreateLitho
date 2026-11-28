package dev.createlitho.computer.monitor;

import dev.createlitho.computer.chassis.ComputerCaseBlockEntity;
import dev.createlitho.computer.cable.CableBlockEntity;
import dev.createlitho.computer.cable.CableType;
import dev.createlitho.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A monitor. Holds a 320x240 framebuffer (one palette index per pixel) and a text overlay buffer. It is fed by
 * the GPU of a connected computer over a video cable. If the connected graphics card cannot do colour, the
 * monitor forces monochrome (16 grey levels); a colour card enables the 128-colour palette.
 *
 * <p>The framebuffer is volatile (like a real screen) and is not persisted; it starts blank on load.
 */
public class MonitorBlockEntity extends BlockEntity {
    public static final int WIDTH = 320;
    public static final int HEIGHT = 240;
    public static final int COLOUR_PALETTE = 128;
    public static final int GREY_LEVELS = 16;
    private static final int MAX_TEXT = 480;

    private final byte[] framebuffer = new byte[WIDTH * HEIGHT];
    private final StringBuilder text = new StringBuilder();
    private int currentColour;
    private boolean colourMode;
    private boolean connected;
    private int frameVersion;
    private int lastSyncedVersion = -1;

    public MonitorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.MONITOR.get(), pos, state);
    }

    public void serverTick() {
        if (level == null || level.isClientSide)
            return;
        refreshConnection();
        if (frameVersion != lastSyncedVersion) {
            lastSyncedVersion = frameVersion;
            sendData();
        }
    }

    /** Sends the current frame to clients (triggers the block-entity update packet). */
    public void sendData() {
        if (level != null && !level.isClientSide)
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState());
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        tag.putByteArray("fb", framebuffer);
        tag.putString("text", text.toString());
        tag.putBoolean("colour", colourMode);
        tag.putBoolean("connected", connected);
        tag.putInt("ver", frameVersion);
        return tag;
    }

    @Override
    public void onDataPacket(HolderLookup.Provider registries, ClientboundBlockEntityDataPacket packet) {
        super.onDataPacket(registries, packet);
        CompoundTag tag = packet.getTag();
        byte[] fb = tag.getByteArray("fb");
        if (fb.length == framebuffer.length)
            System.arraycopy(fb, 0, framebuffer, 0, fb.length);
        text.setLength(0);
        text.append(tag.getString("text"));
        colourMode = tag.getBoolean("colour");
        connected = tag.getBoolean("connected");
        frameVersion = tag.getInt("ver");
        lastSyncedVersion = frameVersion;
    }

    private void refreshConnection() {
        boolean was = connected;
        boolean hasColour = false;
        connected = false;
        for (Direction dir : Direction.values()) {
            BlockEntity be = level.getBlockEntity(worldPosition.relative(dir));
            if (be instanceof CableBlockEntity cable && cable.cableType() == CableType.VIDEO) {
                ComputerCaseBlockEntity computer = cable.farDeviceAs(dir, ComputerCaseBlockEntity.class);
                if (computer != null) {
                    connected = true;
                    hasColour = computer.hasColourGpu();
                }
            }
        }
        boolean newMode = connected && hasColour;
        if (connected != was || newMode != colourMode) {
            colourMode = newMode;
            if (!connected)
                clearFramebuffer();
            sendData();
        }
    }

    public boolean isConnectedTo(BlockPos computer) {
        if (level == null)
            return false;
        for (Direction dir : Direction.values()) {
            BlockEntity be = level.getBlockEntity(worldPosition.relative(dir));
            if (be instanceof CableBlockEntity cable && cable.cableType() == CableType.VIDEO) {
                if (cable.farDevice(dir) != null && cable.farDevice(dir).getBlockPos().equals(computer))
                    return true;
            }
        }
        return false;
    }

    public boolean isConnected() {
        return connected;
    }

    public boolean isColourMode() {
        return colourMode;
    }

    public void drawPixel(int x, int y) {
        if (x < 0 || y < 0 || x >= WIDTH || y >= HEIGHT)
            return;
        int idx = y * WIDTH + x;
        int colour = currentColour;
        if (!colourMode)
            colour %= GREY_LEVELS;
        else
            colour &= 0x7F;
        if (framebuffer[idx] != (byte) colour) {
            framebuffer[idx] = (byte) colour;
            frameVersion++;
        }
    }

    public void setColour(int colour) {
        currentColour = colour;
    }

    public int getCurrentColour() {
        return currentColour;
    }

    public void writeText(char ch) {
        if (text.length() >= MAX_TEXT)
            return;
        text.append(ch);
        frameVersion++;
    }

    public void clearFramebuffer() {
        java.util.Arrays.fill(framebuffer, (byte) 0);
        text.setLength(0);
        frameVersion++;
    }

    public byte[] framebuffer() {
        return framebuffer;
    }

    public String text() {
        return text.toString();
    }

    public int frameVersion() {
        return frameVersion;
    }
}
