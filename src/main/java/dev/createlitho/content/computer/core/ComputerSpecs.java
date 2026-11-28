package dev.createlitho.content.computer.core;

import java.util.ArrayList;
import java.util.List;

/**
 * Derives everything a virtual computer can do from the parts actually installed, and validates the
 * build. This is where "every installed component really changes the machine" is enforced:
 * RAM size, persistent storage, power budget, colour support, compute speed, CPU generation (and
 * therefore language support) and cooling are all read from the installed parts.
 */
public final class ComputerSpecs {

    // ---- presence / build validity ----
    public boolean hasMotherboard;
    public boolean hasPsu;
    public boolean hasCpu;
    public boolean hasRam;
    public final List<String> errors = new ArrayList<>();
    public final List<String> warnings = new ArrayList<>();

    // ---- derived resources ----
    public int ramKb;             // total addressable RAM from installed modules
    public int storageKb;         // total persistent storage from installed drives
    public int powerDrawW;        // sum of component power draw
    public int powerBudgetW;      // PSU delivery capacity
    public boolean colorSupported;// any GPU supports colour
    public int gpuCount;
    public int computeUnits;      // sum of CPU speeds -> VM throughput
    public int cpuCount;
    public int minGenTier = -1;   // lowest installed CPU generation tier (-1 = none)
    public boolean rustCapable;   // true only when every installed CPU is generation 1
    public boolean luaCapable;    // always true if any CPU present

    // ---- thermal ----
    public int heatW;             // total dissipated heat
    public int coolingW;          // total dissipation capacity
    public boolean overheated;    // severe: machine shuts down
    public boolean throttled;     // mild: compute reduced

    // ---- expansion layout ----
    public int expansionUsed;
    public int expansionMax;
    public int ramUsed;
    public int ramMax;
    public int cpuUsed;
    public int cpuMax;

    private ComputerSpecs() {}

    /** A fully-resolved build: the motherboard plus every installed part. */
    public static final class Configuration {
        public ComponentDef motherboard;
        public final List<ComponentDef> cpus = new ArrayList<>();
        public final List<ComponentDef> rams = new ArrayList<>();
        public final List<ComponentDef> storages = new ArrayList<>();
        public final List<ComponentDef> gpus = new ArrayList<>();
        public final List<ComponentDef> expansions = new ArrayList<>(); // non-GPU expansion cards
        public final List<ComponentDef> fans = new ArrayList<>();
        public final List<ComponentDef> drives = new ArrayList<>();
        public ComponentDef psu;

        public static Configuration of(ComponentDef mb) {
            Configuration c = new Configuration();
            c.motherboard = mb;
            return c;
        }
    }

    public static ComputerSpecs compute(Configuration cfg) {
        ComputerSpecs s = new ComputerSpecs();
        ComponentDef mb = cfg.motherboard;
        s.hasMotherboard = mb != null;
        s.hasPsu = cfg.psu != null;
        s.ramMax = mb == null ? 0 : mb.ramSlots;
        s.cpuMax = mb == null ? 0 : mb.cpuSockets;
        s.expansionMax = mb == null ? 0 : mb.expansionSlots;

        if (!s.hasMotherboard) {
            s.errors.add("no_motherboard");
            return s; // nothing else is meaningful without a board
        }
        if (!s.hasPsu) s.errors.add("no_psu");

        // ---- CPUs: socket + count + generation ----
        s.cpuCount = cfg.cpus.size();
        s.cpuUsed = s.cpuCount;
        s.hasCpu = s.cpuCount > 0;
        if (s.cpuCount == 0) s.errors.add("no_cpu");
        if (s.cpuCount > s.cpuMax) s.errors.add("too_many_cpus");
        boolean allGen1 = true;
        for (ComponentDef cpu : cfg.cpus) {
            if (cpu.socket != mb.socket) s.errors.add("cpu_socket_mismatch:" + cpu.shortId());
            s.computeUnits += cpu.speed;
            s.heatW += cpu.heatW;
            s.powerDrawW += cpu.powerW;
            if (cpu.generation.tier > s.minGenTier) s.minGenTier = cpu.generation.tier;
            if (!cpu.generation.rustSupported) allGen1 = false;
        }
        s.rustCapable = s.hasCpu && allGen1;
        s.luaCapable = s.hasCpu;

        // ---- RAM: count + per-slot capacity ----
        s.ramUsed = cfg.rams.size();
        s.hasRam = !cfg.rams.isEmpty();
        if (s.ramUsed > s.ramMax) s.errors.add("too_many_ram");
        for (ComponentDef r : cfg.rams) {
            if (r.capacityKb > mb.maxRamPerSlotKb)
                s.errors.add("ram_too_large:" + r.shortId());
            s.ramKb += r.capacityKb;
            s.powerDrawW += r.powerW;
        }
        if (!s.hasRam) s.errors.add("no_ram");

        // ---- Storage ----
        for (ComponentDef d : cfg.storages) {
            s.storageKb += d.capacityKb;
            s.powerDrawW += d.powerW;
            s.heatW += d.heatW;
        }
        if (s.storageKb == 0) s.warnings.add("no_persistent_storage");

        // ---- GPUs / colour ----
        s.gpuCount = cfg.gpus.size();
        if (s.gpuCount > mb.gpuSlots) s.errors.add("too_many_gpus");
        for (ComponentDef g : cfg.gpus) {
            if (g.color) s.colorSupported = true;
            s.computeUnits += g.speed; // GPU assists certain workloads
            s.powerDrawW += g.powerW;
            s.heatW += g.heatW;
        }

        // ---- other expansion cards ----
        s.expansionUsed = cfg.expansions.size();
        if (s.expansionUsed > s.expansionMax) s.errors.add("too_many_expansion");

        // ---- power ----
        s.powerBudgetW = cfg.psu == null ? 0 : cfg.psu.powerBudgetW;
        if (cfg.psu != null) s.powerDrawW += cfg.psu.powerW; // PSU self-consumption
        for (ComponentDef dr : cfg.drives) { s.powerDrawW += dr.powerW; }
        if (s.hasPsu && s.powerDrawW > s.powerBudgetW) s.errors.add("insufficient_power");

        // ---- cooling / thermal ----
        s.coolingW = 8; // base case convection
        for (ComponentDef f : cfg.fans) { s.coolingW += f.coolingW; s.powerDrawW += f.powerW; }
        if (s.heatW > s.coolingW) {
            s.overheated = true;
            s.errors.add("overheating");
        } else if (s.heatW > s.coolingW * 0.75) {
            s.throttled = true;
            s.warnings.add("thermal_throttling");
        }

        return s;
    }

    /** A fatal config error blocks booting entirely. */
    public boolean hasFatalError() {
        for (String e : errors) {
            if (e.equals("no_motherboard") || e.equals("no_cpu") || e.equals("no_ram")
                    || e.equals("no_psu") || e.equals("overheating")
                    || e.equals("too_many_cpus") || e.equals("too_many_ram")
                    || e.equals("too_many_gpus") || e.equals("too_many_expansion")
                    || e.startsWith("cpu_socket_mismatch") || e.startsWith("ram_too_large")
                    || e.equals("insufficient_power")) {
                return true;
            }
        }
        return false;
    }

    public boolean isRunnable() {
        return hasMotherboard && hasCpu && hasRam && hasPsu && !overheated && !errors.contains("insufficient_power")
                && !errors.contains("too_many_cpus") && !errors.contains("too_many_ram")
                && !errors.contains("too_many_gpus") && !errors.contains("too_many_expansion")
                && !errors.stream().anyMatch(e -> e.startsWith("cpu_socket_mismatch"))
                && !errors.stream().anyMatch(e -> e.startsWith("ram_too_large"));
    }
}
