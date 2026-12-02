package dev.createlitho.computer.hardware;

/** CPU specification. {@code compute} is a relative, dimensionless throughput score. */
public record CpuSpec(SocketType socket, HardwareGen gen, String id, int compute, int powerW, int heat) {
}
