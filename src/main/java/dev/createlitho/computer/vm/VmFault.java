package dev.createlitho.computer.vm;

/** Raised when a program misbehaves. The VM catches it and halts safely; it never propagates to the host. */
public class VmFault extends RuntimeException {
    public VmFault(String message) {
        super(message);
    }
}
