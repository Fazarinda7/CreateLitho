package dev.createlitho.content.computer.core;

import java.util.Locale;

/**
 * Physical CPU socket / form factor.
 *
 * <p>A motherboard exposes exactly one {@link SocketType}; a CPU is only installable when its
 * socket matches. This mirrors real PCs: you cannot drop a modern desktop CPU into a server
 * socket or a legacy 8-bit chip into a modern board.</p>
 */
public enum SocketType {
    /** Legacy 8/16-bit desktop socket (generation 1 CPUs). */
    SOCKET_A("Socket A"),
    /** 32/64-bit consumer desktop socket (generation 2/3 CPUs). */
    SOCKET_B("Socket B"),
    /** Long server socket for Xeon/EPYC-style processors (advanced server board). */
    SOCKET_SERVER("Server Socket");

    public final String label;

    SocketType(String label) {
        this.label = label;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
