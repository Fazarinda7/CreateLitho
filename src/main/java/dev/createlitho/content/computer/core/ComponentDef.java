package dev.createlitho.content.computer.core;

import java.util.Locale;

/**
 * Immutable description of one computer part. The Minecraft item for a part references a
 * {@link ComponentDef} by its {@link #id} (the item's registry path, namespaced).
 *
 * <p>Keeping the definition JDK-only (no Minecraft imports) lets the spec / compatibility /
 * power / virtual-machine logic be unit-tested without the game classes.</p>
 */
public final class ComponentDef {

    // ---- identity ----
    public final String id;            // e.g. "createlitho:cpu_8086"
    public final PartType type;
    public final String displayName;

    // ---- motherboard-only ----
    public final SocketType socket;        // motherboards: accepted CPU socket; cpus: their socket
    public final int cpuSockets;           // motherboards: number of CPU sockets (1 or 2)
    public final int ramSlots;             // motherboards: number of DIMM slots
    public final int maxRamPerSlotKb;      // motherboards: largest module a single slot accepts
    public final int gpuSlots;             // motherboards: number of full-length GPU/expansion slots
    public final int expansionSlots;       // motherboards: extra half-height expansion slots
    public final boolean server;           // server-class board (used in racks)

    // ---- cpu-only ----
    public final CpuGeneration generation; // determines Rust/Lua support
    public final int speed;                // abstract compute units (MHz-ish); higher = faster
    public final int heatW;                // thermal design power dissipated by this part

    // ---- ram / storage ----
    public final int capacityKb;           // RAM: addressable KB; Storage: persistent KB

    // ---- gpu-only ----
    public final boolean color;            // GPU: supports the 128-colour palette (else 16 grey)

    // ---- psu-only ----
    public final int powerBudgetW;         // PSU: total watts it can deliver to the system

    // ---- fan-only ----
    public final int coolingW;             // cooler: watts it can dissipate
    public final boolean active;           // fan: has a spinning fan (true) vs passive (false)

    // ---- generic ----
    public final int powerW;               // idle/active power draw contributed to the system budget

    private ComponentDef(Builder b) {
        this.id = b.id;
        this.type = b.type;
        this.displayName = b.displayName;
        this.socket = b.socket;
        this.cpuSockets = b.cpuSockets;
        this.ramSlots = b.ramSlots;
        this.maxRamPerSlotKb = b.maxRamPerSlotKb;
        this.gpuSlots = b.gpuSlots;
        this.expansionSlots = b.expansionSlots;
        this.server = b.server;
        this.generation = b.generation;
        this.speed = b.speed;
        this.heatW = b.heatW;
        this.capacityKb = b.capacityKb;
        this.color = b.color;
        this.powerBudgetW = b.powerBudgetW;
        this.coolingW = b.coolingW;
        this.active = b.active;
        this.powerW = b.powerW;
    }

    public String shortId() {
        int i = id.indexOf(':');
        return i >= 0 ? id.substring(i + 1) : id;
    }

    public boolean isCpu() { return type == PartType.CPU; }
    public boolean isMotherboard() { return type == PartType.MOTHERBOARD; }
    public boolean isPsu() { return type == PartType.PSU; }
    public boolean isGpu() { return type == PartType.GPU; }
    public boolean isRam() { return type == PartType.RAM; }
    public boolean isStorage() { return type == PartType.STORAGE; }
    public boolean isFan() { return type == PartType.FAN; }

    /**
     * CPU generation. The project constraint is explicit: <b>medium (GEN2) and new (GEN3) CPUs
     * do NOT support Rust</b>. Only GEN1 (the classic generation) carries the Rust runtime/ABI;
     * every generation can run the interpreted Lua subset. Server chips are GEN3-class for
     * language purposes (Lua only).
     */
    public enum CpuGeneration {
        GEN1(1, true),   // classic 8/16-bit: Rust + Lua
        GEN2(2, false),  // 32-bit: Lua only
        GEN3(3, false),  // modern: Lua only
        SERVER(3, false);// Xeon/EPYC-class: Lua only
        ;

        public final int tier;
        public final boolean rustSupported;

        CpuGeneration(int tier, boolean rustSupported) {
            this.tier = tier;
            this.rustSupported = rustSupported;
        }
    }

    public static Builder motherboard(String id, SocketType socket) {
        return new Builder(id, PartType.MOTHERBOARD).socket(socket);
    }

    public static Builder cpu(String id, SocketType socket, CpuGeneration gen) {
        return new Builder(id, PartType.CPU).socket(socket).generation(gen);
    }

    public static Builder ram(String id, int kb) {
        return new Builder(id, PartType.RAM).capacityKb(kb);
    }

    public static Builder storage(String id, int kb) {
        return new Builder(id, PartType.STORAGE).capacityKb(kb);
    }

    public static Builder gpu(String id, boolean color) {
        return new Builder(id, PartType.GPU).color(color);
    }

    public static Builder psu(String id, int budgetW) {
        return new Builder(id, PartType.PSU).powerBudgetW(budgetW);
    }

    public static Builder fan(String id, int coolingW, boolean active) {
        return new Builder(id, PartType.FAN).coolingW(coolingW).active(active);
    }

    public static Builder drive(String id) {
        return new Builder(id, PartType.DISK_DRIVE);
    }

    public static Builder peripheral(String id, PartType t) {
        return new Builder(id, t);
    }

    public static final class Builder {
        private final String id;
        private final PartType type;
        private String displayName;
        private SocketType socket = SocketType.SOCKET_A;
        private int cpuSockets = 1;
        private int ramSlots = 2;
        private int maxRamPerSlotKb = 1024;
        private int gpuSlots = 1;
        private int expansionSlots = 2;
        private boolean server = false;
        private CpuGeneration generation = CpuGeneration.GEN1;
        private int speed = 1;
        private int heatW = 0;
        private int capacityKb = 0;
        private boolean color = false;
        private int powerBudgetW = 0;
        private int coolingW = 0;
        private boolean active = false;
        private int powerW = 0;

        private Builder(String id, PartType type) {
            this.id = id.toLowerCase(Locale.ROOT);
            this.type = type;
            this.displayName = id;
        }

        public Builder displayName(String s) { this.displayName = s; return this; }
        public Builder socket(SocketType s) { this.socket = s; return this; }
        public Builder cpuSockets(int n) { this.cpuSockets = n; return this; }
        public Builder ramSlots(int n) { this.ramSlots = n; return this; }
        public Builder maxRamPerSlotKb(int n) { this.maxRamPerSlotKb = n; return this; }
        public Builder gpuSlots(int n) { this.gpuSlots = n; return this; }
        public Builder expansionSlots(int n) { this.expansionSlots = n; return this; }
        public Builder server(boolean b) { this.server = b; return this; }
        public Builder generation(CpuGeneration g) { this.generation = g; return this; }
        public Builder speed(int n) { this.speed = n; return this; }
        public Builder heatW(int n) { this.heatW = n; return this; }
        public Builder capacityKb(int n) { this.capacityKb = n; return this; }
        public Builder color(boolean b) { this.color = b; return this; }
        public Builder powerBudgetW(int n) { this.powerBudgetW = n; return this; }
        public Builder coolingW(int n) { this.coolingW = n; return this; }
        public Builder active(boolean b) { this.active = b; return this; }
        public Builder powerW(int n) { this.powerW = n; return this; }

        public ComponentDef build() {
            return new ComponentDef(this);
        }
    }
}
