package dev.createlitho.content.computer.core;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Shared input model fed by a connected keyboard/mouse over the LinkBus and consumed by the VM.
 * Kept JDK-only so input routing can be reasoned about without Minecraft.
 */
public final class InputState {
    /** Keys currently held (by unicode code point). */
    private final java.util.Set<Integer> held = new java.util.HashSet<>();
    /** FIFO of typed characters for the VM's read_key syscall. */
    private final Deque<Integer> typed = new ArrayDeque<>();
    public int mouseX, mouseY;
    public boolean mouseLeft, mouseRight;

    public synchronized void keyDown(int codePoint) {
        held.add(codePoint);
        if (typed.size() < 256) typed.addLast(codePoint);
    }

    public synchronized void keyUp(int codePoint) {
        held.remove(codePoint);
    }

    public synchronized boolean isHeld(int codePoint) {
        return held.contains(codePoint);
    }

    public synchronized int pollTyped() {
        return typed.isEmpty() ? -1 : typed.pollFirst();
    }

    public synchronized void clear() {
        held.clear();
        typed.clear();
        mouseLeft = mouseRight = false;
    }

    public int heldCount() { return held.size(); }
}
