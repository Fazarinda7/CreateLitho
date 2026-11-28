package dev.createlitho.computer.hardware;

/**
 * Physical CPU sockets. A CPU, its cooler and the motherboard socket must all agree on this type.
 * The names evoke real-world packages (ZIF = Zero Insertion Force) without claiming an exact pinout.
 */
public enum SocketType {
    ZIF48,
    ZIF64,
    ZIF128,
    SERVER_SP6,
    SERVER_SP8
}
