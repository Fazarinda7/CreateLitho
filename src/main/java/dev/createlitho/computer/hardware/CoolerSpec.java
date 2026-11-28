package dev.createlitho.computer.hardware;

/** Cooler. {@code cooling} is an effectiveness score; a CPU needs a cooler whose cooling >= its heat. */
public record CoolerSpec(SocketType socket, int cooling, int powerW, boolean fan) {
}
