package dev.createlitho.computer.hardware;

/** Motherboard specification. {@code ramSlots} is the physical slot count; {@code expansionSlots} the card slots. */
public record MotherboardSpec(SocketType socket, int ramSlots, int expansionSlots, boolean server, int powerW) {
}
