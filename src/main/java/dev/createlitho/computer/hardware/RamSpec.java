package dev.createlitho.computer.hardware;

/** RAM module. {@code capacityKb} is the usable virtual memory the module adds to a computer. */
public record RamSpec(int capacityKb, HardwareGen gen) {
}
