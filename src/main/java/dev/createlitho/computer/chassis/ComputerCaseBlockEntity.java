package dev.createlitho.computer.chassis;

import dev.createlitho.computer.ComputerPrograms;
import dev.createlitho.computer.cable.CableBlockEntity;
import dev.createlitho.computer.cable.CableType;
import dev.createlitho.computer.hardware.CpuSpec;
import dev.createlitho.computer.hardware.CoolerSpec;
import dev.createlitho.computer.hardware.GpuSpec;
import dev.createlitho.computer.hardware.HardwareGen;
import dev.createlitho.computer.hardware.HardwareRegistry;
import dev.createlitho.computer.hardware.HddSpec;
import dev.createlitho.computer.hardware.Language;
import dev.createlitho.computer.hardware.MotherboardSpec;
import dev.createlitho.computer.hardware.PsuSpec;
import dev.createlitho.computer.hardware.RamSpec;
import dev.createlitho.computer.monitor.MonitorBlockEntity;
import dev.createlitho.computer.peripheral.KeyboardBlockEntity;
import dev.createlitho.computer.peripheral.MouseBlockEntity;
import dev.createlitho.computer.power.PowerCableBlockEntity;
import dev.createlitho.computer.power.PowerSupplyBlockEntity;
import dev.createlitho.computer.storage.FloppyDiskItem;
import dev.createlitho.computer.storage.HardDriveItem;
import dev.createlitho.computer.vm.Program;
import dev.createlitho.computer.vm.Vm;
import dev.createlitho.computer.vm.VmIO;
import dev.createlitho.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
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

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The brain of a computer: an internal component inventory, a power/heat model and a virtual machine.
 *
 * <p>Components are installed into fixed compartments. The motherboard selects how many RAM and expansion
 * slots are actually usable; everything else is ignored. The computer boots an OS from a hard drive (or a
 * floppy), runs the VM with a tick budget derived from the CPU, and routes the VM's I/O ports to connected
 * monitors (output) and keyboards (input). RAM is volatile and is not persisted; storage lives on the items.
 */
public class ComputerCaseBlockEntity extends BlockEntity implements MenuProvider, VmIO {
    public static final int MOTHERBOARD = 0;
    public static final int CPU = 1;
    public static final int COOLER = 2;
    public static final int RAM_START = 3;
    public static final int RAM_COUNT = 16;
    public static final int EXP_START = 19;
    public static final int EXP_COUNT = 3;
    public static final int DRIVE_START = 22;
    public static final int DRIVE_COUNT = 4;
    public static final int SIZE = 26;

    /** Instructions per tick cap, to protect the server regardless of CPU. */
    public static final int MAX_TICK_BUDGET = 1000;

    public final ItemStackHandler inventory = new ItemStackHandler(SIZE) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
            if (level != null && !level.isClientSide)
                sendData();
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return ComputerCaseBlockEntity.this.isItemValid(slot, stack);
        }
    };

    private boolean powered;
    private int psuWattage;
    private boolean running;
    private String programName = "";
    private float heat;
    private float fanAngle;
    private long tickBudget;

    @Nullable
    private Vm vm;
    /** Connected monitors/keyboards are resolved each tick, so no stale references are held. */
    private boolean ioDirty = true;

    public ComputerCaseBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.COMPUTER_CASE.get(), pos, state);
    }

    // ------------------------------------------------------------------ component access
    public Optional<MotherboardSpec> motherboard() {
        return HardwareRegistry.motherboard(inventory.getStackInSlot(MOTHERBOARD).getItem());
    }

    public Optional<CpuSpec> cpu() {
        ItemStack stack = inventory.getStackInSlot(CPU);
        return HardwareRegistry.cpu(stack.getItem()).filter(c -> motherboard().map(b -> HardwareRegistry.cpuFits(c, b)).orElse(false));
    }

    public Optional<CoolerSpec> cooler() {
        return HardwareRegistry.cooler(inventory.getStackInSlot(COOLER).getItem());
    }

    public List<RamSpec> ram() {
        int slots = motherboard().map(MotherboardSpec::ramSlots).orElse(0);
        List<RamSpec> out = new ArrayList<>();
        for (int i = 0; i < slots; i++) {
            ItemStack stack = inventory.getStackInSlot(RAM_START + i);
            HardwareRegistry.ram(stack.getItem()).ifPresent(out::add);
        }
        return out;
    }

    public int ramTotalKb() {
        return ram().stream().mapToInt(RamSpec::capacityKb).sum();
    }

    public List<GpuSpec> gpus() {
        int slots = motherboard().map(MotherboardSpec::expansionSlots).orElse(0);
        List<GpuSpec> out = new ArrayList<>();
        for (int i = 0; i < slots; i++) {
            ItemStack stack = inventory.getStackInSlot(EXP_START + i);
            HardwareRegistry.gpu(stack.getItem()).ifPresent(out::add);
        }
        return out;
    }

    public boolean hasColourGpu() {
        return gpus().stream().anyMatch(GpuSpec::colour);
    }

    public List<HddSpec> drives() {
        List<HddSpec> out = new ArrayList<>();
        for (int i = 0; i < DRIVE_COUNT; i++) {
            ItemStack stack = inventory.getStackInSlot(DRIVE_START + i);
            HardwareRegistry.hdd(stack.getItem()).ifPresent(out::add);
        }
        return out;
    }

    public int storageKb() {
        return drives().stream().mapToInt(HddSpec::capacityKb).sum();
    }

    public Optional<HardwareGen> generation() {
        return cpu().map(CpuSpec::gen);
    }

    public List<Language> supportedLanguages() {
        List<Language> out = new ArrayList<>();
        for (Language l : Language.values())
            if (generation().map(g -> g.supportsLanguage(l)).orElse(false))
                out.add(l);
        return out;
    }

    /** Total continuous power draw of the installed components (watts). */
    public int powerDraw() {
        int draw = motherboard().map(MotherboardSpec::powerW).orElse(0);
        cpu().ifPresent(c -> draw += c.powerW());
        cooler().ifPresent(c -> draw += c.powerW());
        for (GpuSpec g : gpus())
            draw += g.powerW();
        draw += ram().size();                 // ~1 W per RAM stick
        draw += drives().size() * 5;         // ~5 W per drive
        return draw;
    }

    public boolean hasOs() {
        for (int i = 0; i < DRIVE_COUNT; i++) {
            ItemStack stack = inventory.getStackInSlot(DRIVE_START + i);
            if (stack.getItem() instanceof HardDriveItem hdd && hdd.hasOs(stack))
                return true;
            if (stack.getItem() instanceof FloppyDiskItem floppy && !floppy.isEmpty(stack))
                return true;
        }
        return false;
    }

    /** The program to boot: an OS on a hard drive, else a floppy program. */
    @Nullable
    public Program bootProgram() {
        for (int i = 0; i < DRIVE_COUNT; i++) {
            ItemStack stack = inventory.getStackInSlot(DRIVE_START + i);
            if (stack.getItem() instanceof HardDriveItem hdd) {
                Optional<Program> os = hdd.os(stack);
                if (os.isPresent())
                    return os.get();
            }
            if (stack.getItem() instanceof FloppyDiskItem floppy) {
                Optional<Program> p = floppy.program(stack);
                if (p.isPresent())
                    return p.get();
            }
        }
        return null;
    }

    /** Install the operating system from an installer floppy onto the first hard drive. */
    public boolean installOs(Player player, ItemStack installer) {
        // An OS installer floppy carries the OS program; a plain floppy may carry a program of its own.
        Optional<Program> os;
        if (installer.getItem() instanceof FloppyDiskItem f && !f.isEmpty(installer)) {
            os = f.program(installer);
        } else if (installer.getItem() instanceof FloppyDiskItem) {
            os = Optional.of(ComputerPrograms.os());
        } else {
            os = Optional.empty();
        }
        if (os.isEmpty())
            return false;
        for (int i = 0; i < DRIVE_COUNT; i++) {
            ItemStack drive = inventory.getStackInSlot(DRIVE_START + i);
            if (drive.getItem() instanceof HardDriveItem hdd) {
                if (hdd.usedKb(drive) + os.get().size() * 4 / 1024 + 1 > hdd.capacityKb())
                    continue;
                hdd.setOs(drive, os.get());
                running = false;
                vm = null;
                setChanged();
                if (level != null) {
                    level.playSound(null, worldPosition, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.6f, 1.2f);
                }
                return true;
            }
        }
        return false;
    }

    // ------------------------------------------------------------------ panel / floppy helpers
    public void togglePanel() {
        if (level == null || level.isClientSide)
            return;
        var state = getBlockState();
        if (!state.hasProperty(ComputerCaseBlock.OPEN))
            return;
        level.setBlock(worldPosition, state.setValue(ComputerCaseBlock.OPEN, !state.getValue(ComputerCaseBlock.OPEN)), 3);
        if (level != null)
            level.playSound(null, worldPosition, SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 0.5f, 1.0f);
    }

    /** Inserts a floppy into the first drive bay that can take it (swapping out any occupant). */
    public boolean insertFloppy(ItemStack stack, Player player) {
        if (!(stack.getItem() instanceof FloppyDiskItem))
            return false;
        for (int i = 0; i < DRIVE_COUNT; i++) {
            if (inventory.getStackInSlot(DRIVE_START + i).isEmpty() || inventory.isItemValid(DRIVE_START + i, stack)) {
                ItemStack old = inventory.getStackInSlot(DRIVE_START + i).copy();
                inventory.setStackInSlot(DRIVE_START + i, stack.copyWithCount(1));
                stack.shrink(1);
                if (!old.isEmpty())
                    player.getInventory().placeItemBackInInventory(old);
                setChanged();
                if (level != null)
                    level.playSound(null, worldPosition, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.6f, 1.2f);
                return true;
            }
        }
        return false;
    }

    // ------------------------------------------------------------------ slot validity
    public boolean isItemValid(int slot, ItemStack stack) {
        if (stack.isEmpty())
            return true;
        return switch (slot) {
            case MOTHERBOARD -> HardwareRegistry.isMotherboard(stack.getItem());
            case CPU -> HardwareRegistry.isCpu(stack.getItem());
            case COOLER -> HardwareRegistry.isCooler(stack.getItem());
            default -> {
                if (slot >= RAM_START && slot < RAM_START + RAM_COUNT)
                    yield HardwareRegistry.isRam(stack.getItem());
                if (slot >= EXP_START && slot < EXP_START + EXP_COUNT)
                    yield HardwareRegistry.isGpu(stack.getItem());
                if (slot >= DRIVE_START && slot < DRIVE_START + DRIVE_COUNT) {
                    var item = stack.getItem();
                    yield HardwareRegistry.isHdd(item) || item instanceof FloppyDiskItem;
                }
                yield false;
            }
        };
    }

    // ------------------------------------------------------------------ power / connections
    private void updatePower() {
        int wattage = 0;
        if (level != null) {
            for (Direction dir : Direction.values()) {
                BlockEntity be = level.getBlockEntity(worldPosition.relative(dir));
                if (be instanceof PowerCableBlockEntity cable) {
                    PowerSupplyBlockEntity psu = cable.farDeviceAs(dir, PowerSupplyBlockEntity.class);
                    if (psu != null) {
                        wattage = psu.wattage();
                        break;
                    }
                }
            }
        }
        boolean was = powered;
        powered = wattage > 0;
        psuWattage = wattage;
        if (powered != was)
            sendData();
    }

    public boolean isPowered() {
        return powered;
    }

    public int psuWattage() {
        return psuWattage;
    }

    /** Whether the power supply can cover the current draw. */
    public boolean hasEnoughPower() {
        return powered && psuWattage >= powerDraw();
    }

    private List<MonitorBlockEntity> monitors() {
        List<MonitorBlockEntity> out = new ArrayList<>();
        if (level == null)
            return out;
        for (Direction dir : Direction.values()) {
            BlockEntity be = level.getBlockEntity(worldPosition.relative(dir));
            if (be instanceof PowerCableBlockEntity)
                continue;
            if (be instanceof CableBlockEntity cable && cable.cableType() == CableType.VIDEO) {
                MonitorBlockEntity m = cable.farDeviceAs(dir, MonitorBlockEntity.class);
                if (m != null && m.isConnectedTo(worldPosition))
                    out.add(m);
            }
        }
        return out;
    }

    private List<KeyboardBlockEntity> keyboards() {
        List<KeyboardBlockEntity> out = new ArrayList<>();
        if (level == null)
            return out;
        for (Direction dir : Direction.values()) {
            BlockEntity be = level.getBlockEntity(worldPosition.relative(dir));
            if (be instanceof CableBlockEntity cable && cable.cableType() == CableType.LITHLNK) {
                KeyboardBlockEntity k = cable.farDeviceAs(dir, KeyboardBlockEntity.class);
                if (k != null && k.isConnectedTo(worldPosition))
                    out.add(k);
            }
        }
        return out;
    }

    private List<MouseBlockEntity> mouses() {
        List<MouseBlockEntity> out = new ArrayList<>();
        if (level == null)
            return out;
        for (Direction dir : Direction.values()) {
            BlockEntity be = level.getBlockEntity(worldPosition.relative(dir));
            if (be instanceof CableBlockEntity cable && cable.cableType() == CableType.LITHLNK) {
                MouseBlockEntity m = cable.farDeviceAs(dir, MouseBlockEntity.class);
                if (m != null && m.isConnectedTo(worldPosition))
                    out.add(m);
            }
        }
        return out;
    }

    // ------------------------------------------------------------------ VmIO
    @Override
    public void out(int port, int value) {
        if (level == null || level.isClientSide)
            return;
        List<MonitorBlockEntity> monitors = monitors();
        switch (port) {
            case 0 -> monitors.forEach(MonitorBlockEntity::clearFramebuffer);
            case 1 -> monitors.forEach(m -> m.drawPixel(value & 0xFFFF, (value >>> 16) & 0xFFFF));
            case 2 -> monitors.forEach(m -> m.writeText((char) (value & 0xFF)));
            case 3 -> monitors.forEach(m -> m.setColour(value & 0x7F));
            default -> {
            }
        }
    }

    @Override
    public int in(int port) {
        if (level == null || level.isClientSide)
            return -1;
        // port 1: keyboard key byte; port 2: mouse x delta; port 3: mouse y delta
        if (port == 1) {
            for (KeyboardBlockEntity k : keyboards()) {
                int key = k.pollKey();
                if (key >= 0)
                    return key;
            }
            return -1;
        }
        if (port == 2 || port == 3) {
            for (MouseBlockEntity m : mouses()) {
                int v = port == 2 ? m.pollX() : m.pollY();
                if (v != -1)
                    return v;
            }
        }
        return -1;
    }

    // ------------------------------------------------------------------ tick
    public void serverTick() {
        if (level == null || level.isClientSide)
            return;
        updatePower();
        if (powered && motherboard().isPresent() && cpu().isPresent() && hasOs()) {
            if (vm == null || running != true)
                startVm();
            if (vm != null && !vm.isHalted()) {
                int budget = (int) Math.min(MAX_TICK_BUDGET, Math.max(20, cpu().get().compute() * 4L));
                tickBudget = budget;
                vm.execute(budget);
                // heat grows with work and GPU load, cooled by the cooler
                int cooler = cooler().map(CoolerSpec::cooling).orElse(0);
                heat = Math.max(0f, heat + (budget / 250f) + gpus().size() * 0.05f - cooler * 0.02f);
                running = true;
                if (vm.isHalted()) {
                    running = false;
                    programName = "";
                }
            } else {
                running = false;
            }
        } else {
            running = false;
            heat = Math.max(0f, heat - 0.1f);
        }
        ioDirty = true;
        if (powered)
            fanAngle += 0.15f;
    }

    /** Sends the current state to clients (triggers the block-entity update packet, which syncs saveAdditional). */
    public void sendData() {
        if (level != null && !level.isClientSide)
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState());
    }

    private void startVm() {
        Program program = bootProgram();
        if (program == null)
            return;
        int memKb = Math.max(program.memoryKb(), Math.min(ramTotalKb(), Program.MAX_MEMORY_KB));
        Program boot = program.memoryKb() == memKb ? program
                : new Program(program.name(), program.language(), memKb, program.entry(), program.code());
        vm = new Vm(boot, this);
        programName = boot.name();
        running = true;
        sendData();
        if (level != null)
            level.playSound(null, worldPosition, SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.BLOCKS, 0.4f, 0.8f);
    }

    public boolean isRunning() {
        return running;
    }

    public boolean stillValid(Player player) {
        return level != null && level.getBlockEntity(worldPosition) == this
                && player.distanceToSqr(worldPosition.getX() + .5, worldPosition.getY() + .5,
                worldPosition.getZ() + .5) <= 64;
    }

    public String programName() {
        return programName;
    }

    public float getHeat() {
        return heat;
    }

    public float getFanAngle() {
        return fanAngle;
    }

    public boolean isOverheating() {
        return heat > 100f;
    }

    /** A human-readable summary for goggles / the GUI. */
    public List<Component> summary() {
        List<Component> lines = new ArrayList<>();
        motherboard().ifPresent(b -> lines.add(Component.translatable("goggles.createlitho.computer.motherboard",
                Component.translatable("item.createlitho." + inventory.getStackInSlot(MOTHERBOARD).getItem().getDescriptionId()))));
        cpu().ifPresent(c -> lines.add(Component.translatable("goggles.createlitho.computer.cpu",
                Component.translatable("item.createlitho." + inventory.getStackInSlot(CPU).getItem().getDescriptionId()),
                c.compute())));
        lines.add(Component.translatable("goggles.createlitho.computer.ram", ramTotalKb()));
        lines.add(Component.translatable("goggles.createlitho.computer.storage", storageKb()));
        lines.add(Component.translatable("goggles.createlitho.computer.power", powerDraw(), psuWattage(), powered));
        if (running)
            lines.add(Component.translatable("goggles.createlitho.computer.running", programName));
        if (isOverheating())
            lines.add(Component.translatable("goggles.createlitho.computer.overheat").withStyle(net.minecraft.ChatFormatting.RED));
        return lines;
    }

    // ------------------------------------------------------------------ persistence
    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Inventory", inventory.serializeNBT(registries));
        tag.putBoolean("Powered", powered);
        tag.putInt("PsuWattage", psuWattage);
        tag.putBoolean("Running", running);
        tag.putString("Program", programName);
        tag.putFloat("Heat", heat);
        tag.putFloat("FanAngle", fanAngle);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        inventory.deserializeNBT(registries, tag.getCompound("Inventory"));
        powered = tag.getBoolean("Powered");
        psuWattage = tag.getInt("PsuWattage");
        running = false;                    // RAM is volatile: reboot on load
        programName = tag.getString("Program");
        heat = tag.getFloat("Heat");
        fanAngle = tag.getFloat("FanAngle");
        vm = null;
    }

    @Override
    public void setBlockState(BlockState state) {
        super.setBlockState(state);
        ioDirty = true;
    }

    public void dropContents() {
        if (level == null)
            return;
        for (int i = 0; i < SIZE; i++)
            net.minecraft.world.Containers.dropItemStack(level, worldPosition.getX() + .5, worldPosition.getY() + .5,
                    worldPosition.getZ() + .5, inventory.getStackInSlot(i).copy());
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.createlitho.computer_case");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new ComputerMenu(id, inv, this);
    }
}
