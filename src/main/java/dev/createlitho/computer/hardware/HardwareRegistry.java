package dev.createlitho.computer.hardware;

import dev.createlitho.registry.GeneratedItems;
import dev.createlitho.registry.ModBlocks;
import dev.createlitho.registry.ModItems;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Maps registered items/blocks to their hardware specifications and exposes pure compatibility checks.
 *
 * <p>Populated lazily on first use (after the deferred registries have been frozen), so it is safe to query
 * during gameplay. All compatibility rules live here so the case, menu and tests share one implementation.
 */
public final class HardwareRegistry {
    private static volatile boolean loaded = false;

    private static final Map<Item, CpuSpec> CPUS = new HashMap<>();
    private static final Map<Item, MotherboardSpec> MOTHERBOARDS = new HashMap<>();
    private static final Map<Item, RamSpec> RAMS = new HashMap<>();
    private static final Map<Item, GpuSpec> GPUS = new HashMap<>();
    private static final Map<Item, HddSpec> HDDS = new HashMap<>();
    private static final Map<Item, CoolerSpec> COOLERS = new HashMap<>();
    private static final Map<Block, PsuSpec> PSUS = new HashMap<>();

    private static void load() {
        if (loaded)
            return;
        synchronized (HardwareRegistry.class) {
            if (loaded)
                return;
            // ---- CPUs: socket, generation, compute, power, heat
            CPUS.put(GeneratedItems.CPU_ZIF48_1.get(), new CpuSpec(SocketType.ZIF48, HardwareGen.WEAK, "cpu_zif48_1", 4, 6, 3));
            CPUS.put(GeneratedItems.CPU_ZIF64_1.get(), new CpuSpec(SocketType.ZIF64, HardwareGen.WEAK, "cpu_zif64_1", 8, 10, 5));
            CPUS.put(GeneratedItems.CPU_ZIF64_2.get(), new CpuSpec(SocketType.ZIF64, HardwareGen.MID, "cpu_zif64_2", 16, 18, 9));
            CPUS.put(GeneratedItems.CPU_ZIF128_2.get(), new CpuSpec(SocketType.ZIF128, HardwareGen.MID, "cpu_zif128_2", 28, 26, 13));
            CPUS.put(GeneratedItems.CPU_ZIF128_3.get(), new CpuSpec(SocketType.ZIF128, HardwareGen.NEW, "cpu_zif128_3", 48, 36, 18));
            CPUS.put(GeneratedItems.SERVER_CPU_SP6_2.get(), new CpuSpec(SocketType.SERVER_SP6, HardwareGen.MID, "server_cpu_sp6_2", 30, 40, 20));
            CPUS.put(GeneratedItems.SERVER_CPU_SP8_3.get(), new CpuSpec(SocketType.SERVER_SP8, HardwareGen.NEW, "server_cpu_sp8_3", 64, 60, 30));

            // ---- Motherboards: socket, ram slots, expansion slots, server flag, power
            MOTHERBOARDS.put(GeneratedItems.MB_ZIF48.get(), new MotherboardSpec(SocketType.ZIF48, 2, 1, false, 4));
            MOTHERBOARDS.put(GeneratedItems.MB_ZIF64.get(), new MotherboardSpec(SocketType.ZIF64, 4, 2, false, 6));
            MOTHERBOARDS.put(GeneratedItems.MB_ZIF128.get(), new MotherboardSpec(SocketType.ZIF128, 8, 3, false, 9));
            MOTHERBOARDS.put(GeneratedItems.SERVER_MB_SP6.get(), new MotherboardSpec(SocketType.SERVER_SP6, 8, 2, true, 12));
            MOTHERBOARDS.put(GeneratedItems.SERVER_MB_SP8.get(), new MotherboardSpec(SocketType.SERVER_SP8, 16, 3, true, 16));

            // ---- RAM: capacity (KB) and generation
            RAMS.put(GeneratedItems.RAM_4K.get(), new RamSpec(4, HardwareGen.WEAK));
            RAMS.put(GeneratedItems.RAM_8K.get(), new RamSpec(8, HardwareGen.WEAK));
            RAMS.put(GeneratedItems.RAM_16K.get(), new RamSpec(16, HardwareGen.MID));
            RAMS.put(GeneratedItems.RAM_32K.get(), new RamSpec(32, HardwareGen.MID));
            RAMS.put(GeneratedItems.RAM_64K.get(), new RamSpec(64, HardwareGen.NEW));

            // ---- GPUs: reuse the existing graphics-card items
            GPUS.put(GeneratedItems.MONO_TEXT_ADAPTER.get(), new GpuSpec(false, 2, 8, 4, false));
            GPUS.put(GeneratedItems.MONO_GRAPHICS_ADAPTER.get(), new GpuSpec(false, 4, 10, 5, false));
            GPUS.put(GeneratedItems.COLOUR_GRAPHICS_ADAPTER.get(), new GpuSpec(true, 8, 16, 8, false));
            GPUS.put(GeneratedItems.ACCELERATED_COLOUR_CARD.get(), new GpuSpec(true, 16, 24, 12, true));
            GPUS.put(GeneratedItems.GRAPHICS_CARD_3D.get(), new GpuSpec(true, 32, 36, 16, true));

            // ---- HDDs: reuse the existing drive items
            HDDS.put(GeneratedItems.HARD_DRIVE_525.get(), new HddSpec(64, "525"));
            HDDS.put(GeneratedItems.HARD_DRIVE_35.get(), new HddSpec(256, "35"));

            // ---- Coolers: socket, cooling, power, fan
            COOLERS.put(GeneratedItems.COOLER_ZIF48.get(), new CoolerSpec(SocketType.ZIF48, 4, 2, false));
            COOLERS.put(GeneratedItems.COOLER_ZIF64.get(), new CoolerSpec(SocketType.ZIF64, 8, 3, true));
            COOLERS.put(GeneratedItems.COOLER_ZIF128.get(), new CoolerSpec(SocketType.ZIF128, 14, 4, true));
            COOLERS.put(GeneratedItems.SERVER_COOLER_FLAT.get(), new CoolerSpec(SocketType.SERVER_SP6, 18, 5, true));

            // ---- Power supplies: block -> wattage, active cooling
            PSUS.put(ModBlocks.POWER_SUPPLY.get(), new PsuSpec(200, false));
            PSUS.put(ModBlocks.SERVER_POWER_SUPPLY.get(), new PsuSpec(600, true));

            loaded = true;
        }
    }

    private HardwareRegistry() {
    }

    // ------------------------------------------------------------------ lookups
    public static Optional<CpuSpec> cpu(Item item) {
        load();
        return Optional.ofNullable(CPUS.get(item));
    }

    public static Optional<MotherboardSpec> motherboard(Item item) {
        load();
        return Optional.ofNullable(MOTHERBOARDS.get(item));
    }

    public static Optional<RamSpec> ram(Item item) {
        load();
        return Optional.ofNullable(RAMS.get(item));
    }

    public static Optional<GpuSpec> gpu(Item item) {
        load();
        return Optional.ofNullable(GPUS.get(item));
    }

    public static Optional<HddSpec> hdd(Item item) {
        load();
        return Optional.ofNullable(HDDS.get(item));
    }

    public static Optional<CoolerSpec> cooler(Item item) {
        load();
        return Optional.ofNullable(COOLERS.get(item));
    }

    public static Optional<PsuSpec> psu(Block block) {
        load();
        return Optional.ofNullable(PSUS.get(block));
    }

    public static boolean isCpu(Item item) {
        return cpu(item).isPresent();
    }

    public static boolean isMotherboard(Item item) {
        return motherboard(item).isPresent();
    }

    public static boolean isRam(Item item) {
        return ram(item).isPresent();
    }

    public static boolean isGpu(Item item) {
        return gpu(item).isPresent();
    }

    public static boolean isHdd(Item item) {
        return hdd(item).isPresent();
    }

    public static boolean isCooler(Item item) {
        return cooler(item).isPresent();
    }

    // ------------------------------------------------------------------ compatibility
    /** A CPU fits a motherboard when the socket types match. */
    public static boolean cpuFits(CpuSpec cpu, MotherboardSpec board) {
        return cpu.socket() == board.socket();
    }

    /** A cooler fits a CPU when the socket matches and its cooling can handle the CPU's heat. */
    public static boolean coolerFits(CoolerSpec cooler, CpuSpec cpu) {
        return cooler.socket() == cpu.socket() && cooler.cooling() >= cpu.heat();
    }

    /** RAM generation must not exceed the motherboard's generation (older boards cannot run newer RAM). */
    public static boolean ramFits(RamSpec ram, MotherboardSpec board, HardwareGen boardGen) {
        return ram.gen().level <= boardGen.level;
    }

    public static Map<Item, CpuSpec> allCpus() {
        load();
        return Collections.unmodifiableMap(CPUS);
    }

    public static Map<Item, MotherboardSpec> allMotherboards() {
        load();
        return Collections.unmodifiableMap(MOTHERBOARDS);
    }
}
