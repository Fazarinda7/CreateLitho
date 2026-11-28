package dev.createlitho.computer.hardware;

/**
 * Hardware generations. The ordering is internal only; players see named technologies, never numbers.
 *
 * <p>Language support follows the project's stated limitation: <b>mid and new CPU/GPU do not support Rust</b>
 * (and Lua is only for weak processors). This class is the single source of truth for that mapping and is
 * intentionally not "flipped":
 * <ul>
 *   <li>{@link #WEAK} (oldest) — assembly + Rust + Lua.</li>
 *   <li>{@link #MID} — assembly only.</li>
 *   <li>{@link #NEW} — assembly only.</li>
 * </ul>
 * GPUs never run programs at all (they accelerate rendering), so they are not part of this mapping.
 */
public enum HardwareGen {
    WEAK(1),
    MID(2),
    NEW(3);

    /** Internal ordering only - never shown to players. */
    public final int level;

    HardwareGen(int level) {
        this.level = level;
    }

    public boolean supportsAssembly() {
        return true;
    }

    /** Rust is only available on the oldest generation (mid/new do not support it). */
    public boolean supportsRust() {
        return this == WEAK;
    }

    /** Lua is only available on weak processors. */
    public boolean supportsLua() {
        return this == WEAK;
    }

    public boolean supportsLanguage(Language lang) {
        return switch (lang) {
            case ASSEMBLY -> supportsAssembly();
            case RUST -> supportsRust();
            case LUA -> supportsLua();
        };
    }

    public static HardwareGen byLevel(int level) {
        for (HardwareGen g : values())
            if (g.level == level)
                return g;
        return level <= 1 ? WEAK : NEW;
    }
}
