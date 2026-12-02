package dev.createlitho.computer.hardware;

/** Power supply unit. {@code wattage} is the maximum continuous power it can deliver. */
public record PsuSpec(int wattage, boolean activeCooling) {
}
