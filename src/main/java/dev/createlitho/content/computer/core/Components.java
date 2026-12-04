package dev.createlitho.content.computer.core;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Central registry of every computer part. Populated once at mod init from {@link #populateDefaults()}.
 *
 * <p>Definitions are JDK-only so the spec / compatibility / power logic can be unit-tested without
 * Minecraft. The Minecraft side resolves an {@code ItemStack} to a {@link ComponentDef} via
 * {@link #get(String)} using the item's registry path.</p>
 */
public final class Components {

    private static final Map<String, ComponentDef> BY_ID = new LinkedHashMap<>();
    private static boolean populated = false;

    private Components() {}

    public static void register(ComponentDef def) {
        BY_ID.put(def.id, def);
    }

    public static ComponentDef get(String id) {
        return id == null ? null : BY_ID.get(id.toLowerCase(java.util.Locale.ROOT));
    }

    public static boolean has(String id) {
        return get(id) != null;
    }

    public static List<ComponentDef> all() {
        return new ArrayList<>(BY_ID.values());
    }

    public static List<ComponentDef> byType(PartType type) {
        List<ComponentDef> out = new ArrayList<>();
        for (ComponentDef d : BY_ID.values())
            if (d.type == type) out.add(d);
        return out;
    }

    /** CPUs whose socket matches and which are accepted by the given motherboard. */
    public static List<ComponentDef> cpusFor(ComponentDef motherboard) {
        List<ComponentDef> out = new ArrayList<>();
        for (ComponentDef d : BY_ID.values())
            if (d.isCpu() && d.socket == motherboard.socket) out.add(d);
        return out;
    }

    public static synchronized void populateDefaults() {
        if (populated) return;
        populated = true;

        // ---------------------------------------------------------------- motherboards
        register(ComponentDef.motherboard("createlitho:motherboard_mk1", SocketType.SOCKET_A)
                .displayName("Motherboard MK-I").cpuSockets(1).ramSlots(2).maxRamPerSlotKb(256)
                .gpuSlots(1).expansionSlots(2).powerW(4).build());
        register(ComponentDef.motherboard("createlitho:motherboard_mk2", SocketType.SOCKET_B)
                .displayName("Motherboard MK-II").cpuSockets(1).ramSlots(4).maxRamPerSlotKb(1024)
                .gpuSlots(2).expansionSlots(3).powerW(6).build());
        register(ComponentDef.motherboard("createlitho:motherboard_mk3", SocketType.SOCKET_B)
                .displayName("Motherboard MK-III").cpuSockets(1).ramSlots(8).maxRamPerSlotKb(4096)
                .gpuSlots(2).expansionSlots(3).powerW(8).build());
        register(ComponentDef.motherboard("createlitho:server_motherboard", SocketType.SOCKET_B)
                .displayName("Server Motherboard").server(true).cpuSockets(2).ramSlots(8).maxRamPerSlotKb(4096)
                .gpuSlots(2).expansionSlots(2).powerW(14).build());
        register(ComponentDef.motherboard("createlitho:advanced_server_motherboard", SocketType.SOCKET_SERVER)
                .displayName("Advanced Server Motherboard").server(true).cpuSockets(2).ramSlots(16).maxRamPerSlotKb(8192)
                .gpuSlots(2).expansionSlots(2).powerW(20).build());

        // ---------------------------------------------------------------- CPUs (generation drives Rust/Lua)
        // GEN1 — classic, carries the Rust runtime + Lua. Weak.
        register(ComponentDef.cpu("createlitho:cpu_8088", SocketType.SOCKET_A, ComponentDef.CpuGeneration.GEN1)
                .displayName("C8088 Processor").speed(1).heatW(5).powerW(5).build());
        register(ComponentDef.cpu("createlitho:cpu_8086", SocketType.SOCKET_A, ComponentDef.CpuGeneration.GEN1)
                .displayName("C8086 Processor").speed(2).heatW(6).powerW(7).build());
        // GEN2 — 32-bit, Lua only (no Rust per project constraint).
        register(ComponentDef.cpu("createlitho:cpu_386", SocketType.SOCKET_B, ComponentDef.CpuGeneration.GEN2)
                .displayName("C386 Processor").speed(4).heatW(10).powerW(10).build());
        register(ComponentDef.cpu("createlitho:cpu_486", SocketType.SOCKET_B, ComponentDef.CpuGeneration.GEN2)
                .displayName("C486 Processor").speed(8).heatW(15).powerW(18).build());
        // GEN3 — modern, Lua only.
        register(ComponentDef.cpu("createlitho:cpu_pentium", SocketType.SOCKET_B, ComponentDef.CpuGeneration.GEN3)
                .displayName("Pentium-class Processor").speed(20).heatW(30).powerW(45).build());
        register(ComponentDef.cpu("createlitho:cpu_pentium_pro", SocketType.SOCKET_B, ComponentDef.CpuGeneration.GEN3)
                .displayName("Pentium Pro-class Processor").speed(35).heatW(40).powerW(60).build());
        // Server CPUs — long Xeon/EPYC-style packages, Lua only.
        register(ComponentDef.cpu("createlitho:cpu_xeon", SocketType.SOCKET_SERVER, ComponentDef.CpuGeneration.SERVER)
                .displayName("Xeon-class Server CPU").speed(40).heatW(80).powerW(90).build());
        register(ComponentDef.cpu("createlitho:cpu_epyc", SocketType.SOCKET_SERVER, ComponentDef.CpuGeneration.SERVER)
                .displayName("EPYC-class Server CPU").speed(64).heatW(120).powerW(140).build());

        // ---------------------------------------------------------------- RAM (shared normal + server)
        register(ComponentDef.ram("createlitho:ram_64k", 64).displayName("64 KB RAM Module").powerW(1).build());
        register(ComponentDef.ram("createlitho:ram_256k", 256).displayName("256 KB RAM Module").powerW(1).build());
        register(ComponentDef.ram("createlitho:ram_1024k", 1024).displayName("1 MB RAM Module").powerW(2).build());
        register(ComponentDef.ram("createlitho:ram_4096k", 4096).displayName("4 MB RAM Module").powerW(3).build());
        register(ComponentDef.ram("createlitho:ram_16384k", 16384).displayName("16 MB RAM Module").powerW(5).build());

        // ---------------------------------------------------------------- Storage (persistent capacity)
        register(ComponentDef.storage("createlitho:hdd_5120k", 5120).displayName("5 MB Hard Disk").powerW(3).heatW(2).build());
        register(ComponentDef.storage("createlitho:hdd_20480k", 20480).displayName("20 MB Hard Disk").powerW(4).heatW(3).build());
        register(ComponentDef.storage("createlitho:hdd_81920k", 81920).displayName("80 MB Hard Disk").powerW(10).heatW(4).build());
        register(ComponentDef.storage("createlitho:ssd_327680k", 327680).displayName("320 MB Solid-State Disk").powerW(4).heatW(2).build());

        // ---------------------------------------------------------------- GPUs
        register(ComponentDef.gpu("createlitho:gpu_mono", false).displayName("Monochrome Graphics Card").speed(1).powerW(6).heatW(3).build());
        register(ComponentDef.gpu("createlitho:gpu_vga", true).displayName("VGA Colour Card").speed(2).powerW(12).heatW(6).build());
        register(ComponentDef.gpu("createlitho:gpu_svga", true).displayName("SVGA Accelerator").speed(4).powerW(18).heatW(10).build());
        register(ComponentDef.gpu("createlitho:gpu_server", true).displayName("Server Graphics Card").speed(6).powerW(35).heatW(16).build());

        // ---------------------------------------------------------------- PSUs
        register(ComponentDef.psu("createlitho:psu_150w", 150).displayName("150 W PSU (passive)").powerW(5).build());
        register(ComponentDef.psu("createlitho:psu_300w", 300).displayName("300 W PSU (active)").powerW(8).build());
        register(ComponentDef.psu("createlitho:psu_500w", 500).displayName("500 W PSU (active)").powerW(12).build());
        register(ComponentDef.psu("createlitho:psu_server_800w", 800).displayName("800 W Server PSU (active)").powerW(20).build());
        register(ComponentDef.psu("createlitho:psu_server_800w_passive", 800).displayName("800 W Server PSU (passive)").powerW(18).build());
        register(ComponentDef.psu("createlitho:psu_server_1200w", 1200).displayName("1200 W Server PSU (active)").powerW(30).build());

        // ---------------------------------------------------------------- Coolers
        register(ComponentDef.fan("createlitho:cooler_socket_a", 15, true).displayName("Socket-A Cooler").powerW(2).build());
        register(ComponentDef.fan("createlitho:cooler_socket_b", 30, true).displayName("Socket-B Cooler").powerW(4).build());
        register(ComponentDef.fan("createlitho:server_cooler_flat_1", 60, false).displayName("Server Cooler (passive, flat)").build());
        register(ComponentDef.fan("createlitho:server_cooler_flat_2", 120, true).displayName("Server Cooler (active, flat)").powerW(6).build());
        register(ComponentDef.fan("createlitho:server_cooler_flat_3", 200, true).displayName("Server Cooler (active, flat, dual)").powerW(12).build());

        // ---------------------------------------------------------------- Disk drives (functional)
        register(ComponentDef.drive("createlitho:disk_drive_525").displayName("5.25\" Disk Drive").powerW(3).build());
        register(ComponentDef.drive("createlitho:disk_drive_35").displayName("3.5\" Disk Drive").powerW(2).build());

        // ---------------------------------------------------------------- Peripherals (LinkBus)
        register(ComponentDef.peripheral("createlitho:keyboard", PartType.KEYBOARD).displayName("Keyboard").build());
        register(ComponentDef.peripheral("createlitho:mouse", PartType.MOUSE).displayName("Mouse").build());
    }
}
