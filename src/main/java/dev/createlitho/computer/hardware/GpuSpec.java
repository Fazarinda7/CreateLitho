package dev.createlitho.computer.hardware;

/** Graphics card. {@code colour} is whether the card can drive a colour monitor; a false card forces mono. */
public record GpuSpec(boolean colour, int vramKb, int powerW, int heat, boolean fan) {
}
