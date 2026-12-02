package dev.createlitho.computer.hardware;

/** Hard drive. {@code capacityKb} is the persistent storage the drive provides. {@code format} is "525" or "35". */
public record HddSpec(int capacityKb, String format) {
}
