package dev.createlitho.computer.cable;

/** Cable types. Each carries a different kind of signal and connects specific devices. */
public enum CableType {
    /** Delivers power from a power supply to a computer or monitor. */
    POWER,
    /** Carries the framebuffer signal from a computer's GPU to a monitor. */
    VIDEO,
    /** Peripheral link (LithLink) for keyboards and mice. */
    LITHLNK
}
