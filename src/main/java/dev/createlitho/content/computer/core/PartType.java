package dev.createlitho.content.computer.core;

import java.util.Locale;

/** Kind of a computer component. Drives which slot it occupies and how it contributes to specs. */
public enum PartType {
    MOTHERBOARD,
    CPU,
    RAM,
    STORAGE,
    DISK_DRIVE,
    GPU,
    PSU,
    FAN,
    KEYBOARD,
    MOUSE;

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Whether this part physically occupies an internal slot of a case/motherboard. */
    public boolean isInternal() {
        return this != KEYBOARD && this != MOUSE;
    }
}
