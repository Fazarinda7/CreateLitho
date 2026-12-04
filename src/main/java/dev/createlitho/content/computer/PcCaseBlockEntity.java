package dev.createlitho.content.computer;

import dev.createlitho.content.computer.core.ComponentDef;
import dev.createlitho.content.computer.core.ComputerSpecs;
import dev.createlitho.content.computer.core.FloppyData;
import dev.createlitho.content.computer.core.Framebuffer;
import dev.createlitho.content.computer.core.InputState;
import dev.createlitho.content.computer.core.PartType;
import dev.createlitho.content.computer.core.ProgramImage;
import dev.createlitho.content.computer.core.SocketType;
import dev.createlitho.content.computer.core.VirtualMachine;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * The assembled PC. Every installed part feeds {@link ComputerSpecs}; the VM runs with a per-tick
 * instruction budget derived from the installed CPU(s) (halved while thermally throttled) and can
 * only start when the build is runnable (sockets, slots, power, cooling all validated).
 *
 * <p>Boot device: a floppy in either drive whose payload parses as a {@link ProgramImage}
 * (installer floppies or program disks). No OS is preinstalled anywhere.</p>
 */
public class PcCaseBlockEntity extends BlockEntity implements MenuProvider {

    // ---- slot layout -------------------------------------------------
    public static final int MB = 0, CPU = 1, COOLERS = 2, COOLERS_COUNT = 3, PSU = 5;
    public static final int RAM = 6, RAM_COUNT = 8;
    public static final int GPU = 14, GPU_COUNT = 3;
    public static final int EXPANSION = 17, EXPANSION_COUNT = 3;
    public static final int STORAGE = 20, STORAGE_COUNT = 4;
    public static final int DRIVE = 24, DRIVE_COUNT = 2; // 24 = 5.25", 25 = 3.5"
    public static final int SIZE = 26;

    public final ItemStackHandler inventory = new ItemStackHandler(SIZE) {
        @Override
        protected void onContentsChanged(int slot) {
            specsDirty = true;
            bootDirty = true;
            setChanged();
            if (level != null && !level.isClientSide && !loadingNbt && !inventory.getStackInSlot(slot).isEmpty())
                click(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            ComponentDef d = ComputerParts.defFor(stack);
            if (d == null)
                return slot == DRIVE || slot == DRIVE + 1
                        ? stack.getItem() instanceof FloppyItem && !isPartType(slot)
                        : false;
            ComponentDef mb = ComputerParts.defFor(inventory.getStackInSlot(MB));
            switch (d.type) {
                case MOTHERBOARD -> { return slot == MB; }
                case CPU -> {
                    return slot == CPU && mb != null && d.socket == mb.socket;
                }
                case FAN -> {
                    if (slot < COOLERS || slot >= COOLERS + COOLERS_COUNT)
                        return false;
                    boolean tower = d.id.endsWith("socket_a") || d.id.endsWith("socket_b");
                    if (tower)
                        return mb != null && (d.id.endsWith("socket_a") ? mb.socket == SocketType.SOCKET_A : mb.socket == SocketType.SOCKET_B);
                    return mb != null && mb.server;
                }
                case PSU -> { return slot == PSU; }
                case RAM -> {
                    if (slot < RAM || slot >= RAM + RAM_COUNT || mb == null)
                        return false;
                    int used = countSlots(RAM, RAM_COUNT);
                    return used < mb.ramSlots;
                }
                case GPU -> {
                    if (slot < GPU || slot >= GPU + GPU_COUNT || mb == null)
                        return false;
                    return countSlots(GPU, GPU_COUNT) < mb.gpuSlots;
                }
                case STORAGE -> {
                    if (slot < STORAGE || slot >= STORAGE + STORAGE_COUNT)
                        return false;
                    // expansion cards would use expansion slots; storage goes in physical bays.
                    // Expansion cards are future work (PartType.EXPANSION not in the registry yet).
                    return true;
                }
                case DISK_DRIVE -> {
                    if (stack.getItem() instanceof FloppyItem) return false;
                    return d.id.endsWith("525") ? slot == DRIVE : slot == DRIVE + 1;
                }
                default -> { return false; }
            }
        }

        private boolean isPartType(int slot) {
            return ComputerParts.defFor(inventory.getStackInSlot(slot)) != null;
        }
    };

    // ---- runtime -----------------------------------------------------
    private final Framebuffer fb = new Framebuffer();
    public final InputState input = new InputState();
    private final VirtualMachine vm = new VirtualMachine();
    private final Map<Integer, byte[]> diskSectors = new HashMap<>(); // sparse: sector -> 512 bytes
    private ComputerSpecs specs;
    private boolean specsDirty = true;
    private boolean bootDirty = true;
    @Nullable
    private ProgramImage bootProgram;
    private boolean loadingNbt; // suppress install clicks while deserializing

    public PcCaseBlockEntity(BlockPos pos, BlockState state) {
        super(dev.createlitho.registry.ModBlockEntities.PC_CASE.get(), pos, state);
    }

    // ------------------------------------------------------------------ specs
    public ComputerSpecs specs() {
        if (specsDirty || specs == null) {
            ComputerSpecs.Configuration cfg = new ComputerSpecs.Configuration();
            cfg.motherboard = ComputerParts.defFor(inventory.getStackInSlot(MB));
            cfg.cpus.add(ComputerParts.defFor(inventory.getStackInSlot(CPU)));
            cfg.cpus.removeIf(java.util.Objects::isNull);
            for (int i = 0; i < COOLERS_COUNT; i++)
                add(cfg.fans, inventory.getStackInSlot(COOLERS + i));
            cfg.psu = ComputerParts.defFor(inventory.getStackInSlot(PSU));
            for (int i = 0; i < RAM_COUNT; i++)
                add(cfg.rams, inventory.getStackInSlot(RAM + i));
            for (int i = 0; i < GPU_COUNT; i++)
                add(cfg.gpus, inventory.getStackInSlot(GPU + i));
            for (int i = 0; i < EXPANSION_COUNT; i++)
                add(cfg.expansions, inventory.getStackInSlot(EXPANSION + i));
            for (int i = 0; i < STORAGE_COUNT; i++)
                add(cfg.storages, inventory.getStackInSlot(STORAGE + i));
            for (int i = 0; i < DRIVE_COUNT; i++)
                add(cfg.drives, inventory.getStackInSlot(DRIVE + i));
            specs = ComputerSpecs.compute(cfg);
            specsDirty = false;
            bootDirty = true; // power/cooling may have invalidated the running machine
        }
        return specs;
    }

    private static void add(java.util.List<ComponentDef> list, ItemStack stack) {
        ComponentDef d = ComputerParts.defFor(stack);
        if (d != null)
            list.add(d);
    }

    private int countSlots(int start, int count) {
        int n = 0;
        for (int i = 0; i < count; i++)
            if (!inventory.getStackInSlot(start + i).isEmpty())
                n++;
        return n;
    }

    // ------------------------------------------------------------------ ticking
    public void serverTick(Level level) {
        ComputerSpecs s = specs();
        if (bootDirty) {
            bootProgram = findBootProgram();
            bootDirty = false;
            if (vm.state() != VirtualMachine.State.IDLE)
                vm.reset(); // config changed -> machine stops (power cycle on parts change)
        }
        boolean runnable = s.isRunnable() && bootProgram != null;
        if (runnable && vm.state() == VirtualMachine.State.IDLE) {
            boolean ok = vm.load(bootProgram, s, s.ramKb, fb, input, blockDevice(s), null);
            if (ok && level != null)
                level.playSound(null, worldPosition, SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.BLOCKS, 0.4f, 1.2f);
        }
        if (vm.state() == VirtualMachine.State.RUNNING) {
            int budget = Math.max(1, Math.min(400, s.computeUnits * 4));
            if (s.throttled)
                budget = Math.max(1, budget / 2);
            vm.tick(budget);
        }
    }

    /** First inserted floppy (3.5" preferred) whose payload parses as a program image. */
    @Nullable
    private ProgramImage findBootProgram() {
        for (int drive = DRIVE + 1; drive >= DRIVE; drive--) {
            ItemStack stack = inventory.getStackInSlot(drive);
            if (stack.isEmpty() || !(stack.getItem() instanceof FloppyItem))
                continue;
            FloppyData data = FloppyItem.getData(stack);
            try {
                ProgramImage img = ProgramImage.fromBytes(data.data);
                if (img != null)
                    return img;
            } catch (Exception ignored) {
                // data disk, not bootable
            }
        }
        return null;
    }

    /** Persistent, capacity-limited block device backed by a sparse sector map. */
    private VirtualMachine.BlockDevice blockDevice(ComputerSpecs s) {
        int capacity = Math.max(0, s.storageKb) * 1024;
        return new VirtualMachine.BlockDevice() {
            @Override
            public int capacity() {
                return capacity;
            }

            @Override
            public byte[] read(int offset, int len) {
                byte[] out = new byte[Math.max(0, len)];
                int sectorSize = 512;
                for (int i = 0; i < out.length; i++) {
                    int addr = offset + i;
                    if (addr < 0 || addr >= capacity)
                        continue;
                    int sector = addr / sectorSize;
                    byte[] sec = diskSectors.get(sector);
                    if (sec != null)
                        out[i] = sec[addr % sectorSize];
                }
                return out;
            }

            @Override
            public void write(int offset, byte[] data) {
                int sectorSize = 512;
                for (int i = 0; i < data.length; i++) {
                    int addr = offset + i;
                    if (addr < 0 || addr >= capacity)
                        continue;
                    int sector = addr / sectorSize;
                    byte[] sec = diskSectors.computeIfAbsent(sector, k -> new byte[sectorSize]);
                    sec[addr % sectorSize] = data[i];
                }
                setChanged();
            }
        };
    }

    // ------------------------------------------------------------------ floppy I/O (used by menu/network later)
    /** Inserts a floppy into the given drive slot; returns true on success (plays the clunk). */
    public boolean insertFloppy(int slot, ItemStack floppy) {
        if (slot < DRIVE || slot >= DRIVE + DRIVE_COUNT || !(floppy.getItem() instanceof FloppyItem))
            return false;
        if (!inventory.getStackInSlot(slot).isEmpty())
            return false;
        inventory.setStackInSlot(slot, floppy.copyWithCount(1));
        click(slot);
        return true;
    }

    /** Ejects the floppy (with the click) and returns it. */
    public ItemStack ejectFloppy(int slot) {
        if (slot < DRIVE || slot >= DRIVE + DRIVE_COUNT)
            return ItemStack.EMPTY;
        ItemStack stack = inventory.getStackInSlot(slot);
        if (stack.isEmpty())
            return ItemStack.EMPTY;
        inventory.setStackInSlot(slot, ItemStack.EMPTY);
        click(slot);
        return stack;
    }

    private void click(int slot) {
        if (level == null)
            return;
        level.playSound(null, worldPosition, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.5f, 1.5f);
    }

    // ------------------------------------------------------------------ misc
    public void dropContents() {
        if (level == null)
            return;
        for (int i = 0; i < SIZE; i++)
            Containers.dropItemStack(level, worldPosition.getX() + .5, worldPosition.getY() + .5, worldPosition.getZ() + .5,
                    inventory.getStackInSlot(i).copy());
    }

    public boolean stillValid(Player player) {
        return level != null && level.getBlockEntity(worldPosition) == this
                && player.distanceToSqr(worldPosition.getX() + .5, worldPosition.getY() + .5, worldPosition.getZ() + .5) <= 64;
    }

    public VirtualMachine vm() {
        return vm;
    }

    public Framebuffer fb() {
        return fb;
    }

    @Nullable
    public ProgramImage bootProgram() {
        return bootProgram;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Inventory", inventory.serializeNBT(registries));
        ListTag sectors = new ListTag();
        int saved = 0;
        for (Map.Entry<Integer, byte[]> e : diskSectors.entrySet()) {
            boolean empty = true;
            for (byte b : e.getValue())
                if (b != 0) { empty = false; break; }
            if (empty || saved >= 4096)
                continue;
            CompoundTag s = new CompoundTag();
            s.putInt("i", e.getKey());
            s.putByteArray("d", e.getValue());
            sectors.add(s);
            saved++;
        }
        tag.put("Disk", sectors);
        // Framebuffer is deliberately not persisted: a real PC forgets the screen content on power-off,
        // and running programs redraw it within a tick. RAM is volatile for the same reason.
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        loadingNbt = true;
        try {
            inventory.deserializeNBT(registries, tag.getCompound("Inventory"));
            diskSectors.clear();
            ListTag sectors = tag.getList("Disk", Tag.TAG_COMPOUND);
            for (int i = 0; i < sectors.size(); i++) {
                CompoundTag s = sectors.getCompound(i);
                byte[] d = s.getByteArray("d");
                if (d.length == 512)
                    diskSectors.put(s.getInt("i"), d);
            }
        } finally {
            loadingNbt = false;
        }
        specsDirty = true;
        bootDirty = true;
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.createlitho.pc_case");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new PcCaseMenu(id, inv, this);
    }
}
