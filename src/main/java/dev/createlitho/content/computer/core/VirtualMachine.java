package dev.createlitho.content.computer.core;

import java.util.Random;

/**
 * The virtual computer. It is deliberately weak: a single instruction stream, tiny memory bounded by
 * the installed RAM, and a strictly limited number of instructions executed per game tick (a "work
 * budget"). Compute throughput scales with the installed CPU(s); a global per-tick cap on the host
 * side prevents hundreds of machines from overwhelming the server.
 *
 * <p>Two program types are accepted:
 * <ul>
 *   <li>{@link ProgramImage.Type#BYTECODE} - our native assembler-style image. Only generation-1
 *       CPUs carry the runtime (project constraint: medium/new CPUs do NOT support Rust), so loading
 *       it on any other generation fails with {@link VmError#RUST_UNSUPPORTED}.</li>
 *   <li>{@link ProgramImage.Type#LUA} - a Lua subset, interpreted on every CPU.</li>
 * </ul>
 *
 * This class has no Minecraft dependency and is fully unit-testable on the JDK.
 */
public final class VirtualMachine {

    // ---- VM states ----
    public enum State { IDLE, RUNNING, HALTED, ERROR }

    // ---- syscall ids (passed in opB of SYSCALL) ----
    public static final int SYS_HALT = 0;
    public static final int SYS_PIXEL = 1;
    public static final int SYS_FILL = 2;
    public static final int SYS_PRINT = 3;
    public static final int SYS_GETKEY = 4;
    public static final int SYS_KEYDOWN = 5;
    public static final int SYS_DISK_READ = 6;
    public static final int SYS_DISK_WRITE = 7;
    public static final int SYS_TICK = 8;
    public static final int SYS_RAND = 9;
    public static final int SYS_NET_SEND = 10;
    public static final int SYS_NET_RECV = 11;
    public static final int SYS_CLEAR = 12;
    public static final int SYS_SETMODE = 13;

    // safety rails
    public static final int MAX_INSTRUCTIONS_PER_LOAD = 20_000_000;
    public static final int MAX_MEM_BYTES = 64 * 1024 * 1024; // hard ceiling regardless of RAM modules

    // registers
    private final int[] reg = new int[8];
    private int pc;
    private int sp;
    private int flags; // bit0 Z, bit1 N, bit2 LT
    private boolean halted;

    // memory (volatile RAM)
    private byte[] mem;
    private int memMask;

    State state = State.IDLE;
    VmError error;
    private final StringBuilder terminal = new StringBuilder();
    private long tickCounter;
    private final Random rng = new Random();
    /** Opaque handle for the Lua runtime session (set by {@link Lua}). */
    Object luaSession;

    // peripherals (injected by the block entity; never null after load)
    private Framebuffer fb;
    private InputState input;
    private BlockDevice disk;
    private NetworkLink net;
    private ProgramImage program;

    // --------------------------------------------------------------- interfaces
    public interface BlockDevice {
        int capacity();
        byte[] read(int offset, int len);
        void write(int offset, byte[] data);
    }

    public interface NetworkLink {
        /** Deliver a message to a port on the local rack/network. Returns true if accepted. */
        boolean send(int port, byte[] data);
        /** Non-blocking receive; returns null if nothing is queued for the port. */
        byte[] recv(int port);
    }

    public enum VmError {
        NONE,
        NO_CPU,
        RUST_UNSUPPORTED,
        BAD_PROGRAM,
        MEMORY_FAULT,
        DIVIDE_BY_ZERO,
        STACK_OVERFLOW,
        IO_FAULT,
        BUDGET_EXHAUSTED
    }

    // --------------------------------------------------------------- lifecycle
    public void reset() {
        for (int i = 0; i < reg.length; i++) reg[i] = 0;
        pc = 0; sp = 0; flags = 0; halted = false;
        state = State.IDLE; error = VmError.NONE;
        terminal.setLength(0); tickCounter = 0; program = null;
        if (mem != null) java.util.Arrays.fill(mem, (byte) 0);
    }

    /**
     * Load a program. Resolves language support from the provided specs.
     * @return true if loaded and ready to run.
     */
    public boolean load(ProgramImage image, ComputerSpecs specs, int ramKb,
                        Framebuffer fb, InputState input, BlockDevice disk, NetworkLink net) {
        reset();
        this.fb = fb; this.input = input; this.disk = disk; this.net = net;
        this.program = image;
        if (!specs.hasCpu) { state = State.ERROR; error = VmError.NO_CPU; return false; }
        if (image.type == ProgramImage.Type.BYTECODE && !specs.rustCapable) {
            state = State.ERROR; error = VmError.RUST_UNSUPPORTED; return false;
        }
        int bytes = Math.max(1024, Math.min(ramKb * 1024, MAX_MEM_BYTES));
        if (mem == null || mem.length < bytes) mem = new byte[bytes];
        else java.util.Arrays.fill(mem, 0, bytes, (byte) 0);
        if (image.type == ProgramImage.Type.BYTECODE && image.data != null) {
            int n = Math.min(image.data.length, bytes);
            System.arraycopy(image.data, 0, mem, 0, n);
        }
        memMask = bytes - 1;
        sp = bytes; // stack grows down from the top
        state = State.RUNNING;
        return true;
    }

    public State state() { return state; }
    public VmError error() { return error; }
    public String terminalText() { return terminal.toString(); }
    public long ticks() { return tickCounter; }

    // --------------------------------------------------------------- execution
    /**
     * Run at most {@code budget} instructions. The caller (block entity) computes the budget from
     * the installed CPU speed and enforces a real-time deadline. Returns the resulting state.
     */
    public State tick(int budget) {
        if (state != State.RUNNING) return state;
        tickCounter++;
        if (program.type == ProgramImage.Type.LUA) {
            // Lua programs are interpreted by Lua.java against this VM's peripherals.
            return Lua.run(this, program.data, budget);
        }
        int executed = 0;
        while (executed < budget && !halted && state == State.RUNNING) {
            step();
            executed++;
            if (executed >= MAX_INSTRUCTIONS_PER_LOAD) { state = State.ERROR; error = VmError.BUDGET_EXHAUSTED; break; }
        }
        if (halted && state == State.RUNNING) { state = State.HALTED; } // don't mask MEMORY_FAULT etc.
        return state;
    }

    private void step() {
        int op = nextByte() & 0xFF;
        int a = nextByte() & 0xFF;
        int b = nextByte() & 0xFF;
        int c = nextByte() & 0xFF;
        switch (op) {
            case 0: break; // NOP
            case 1: reg[a & 7] = (short) ((b << 8) | c); break; // LOADI reg, imm16
            case 2: reg[a & 7] = reg[b & 7]; break;             // LOADR dst, src
            case 3: reg[a & 7] += reg[b & 7]; break;
            case 4: reg[a & 7] -= reg[b & 7]; break;
            case 5: reg[a & 7] *= reg[b & 7]; break;
            case 6: { int d = reg[b & 7]; reg[a & 7] = d == 0 ? 0 : reg[a & 7] / d; break; }
            case 7: { int d = reg[b & 7]; reg[a & 7] = d == 0 ? 0 : reg[a & 7] % d; break; }
            case 8: reg[a & 7] &= reg[b & 7]; break;
            case 9: reg[a & 7] |= reg[b & 7]; break;
            case 10: reg[a & 7] ^= reg[b & 7]; break;
            case 11: reg[a & 7] <<= (reg[b & 7] & 31); break;
            case 12: reg[a & 7] >>>= (reg[b & 7] & 31); break;
            case 13: { int r = reg[a & 7] - reg[b & 7]; setFlags(r); break; } // CMP
            case 14: pc = (b << 8) | c; break;                 // JMP imm16
            case 15: if ((flags & 1) != 0) pc = (b << 8) | c; break; // JZ
            case 16: if ((flags & 1) == 0) pc = (b << 8) | c; break; // JNZ
            case 17: if ((flags & 4) != 0) pc = (b << 8) | c; break; // JL
            case 18: { sp -= 4; put32(sp, reg[a & 7]); break; } // PUSH
            case 19: { reg[a & 7] = get32(sp); sp += 4; break; } // POP
            case 20: { sp -= 4; put32(sp, pc); pc = (b << 8) | c; break; } // CALL
            case 21: { pc = get32(sp); sp += 4; break; }        // RET
            case 22: reg[a & 7] = get32(reg[b & 7]); break;     // LD reg, [addrReg]
            case 23: put32(reg[a & 7], reg[b & 7]); break;      // ST [addrReg], reg
            case 24: syscall(b); break;                        // SYSCALL imm
            case 25: halted = true; break;                     // HALT
            default: state = State.ERROR; error = VmError.BAD_PROGRAM; halted = true; break;
        }
    }

    private void setFlags(int r) {
        flags = 0;
        if (r == 0) flags |= 1;
        if (r < 0) flags |= 2;
        if (r < 0) flags |= 4;
    }

    private int nextByte() {
        if (pc < 0 || pc >= mem.length) { state = State.ERROR; error = VmError.MEMORY_FAULT; halted = true; return 0; }
        return mem[pc++] & 0xFF;
    }

    private int get32(int addr) {
        if (addr < 0 || addr + 3 >= mem.length) { state = State.ERROR; error = VmError.MEMORY_FAULT; halted = true; return 0; }
        return (mem[addr] & 0xFF) | ((mem[addr + 1] & 0xFF) << 8) | ((mem[addr + 2] & 0xFF) << 16) | ((mem[addr + 3] & 0xFF) << 24);
    }

    private void put32(int addr, int v) {
        if (addr < 0 || addr + 3 >= mem.length) { state = State.ERROR; error = VmError.MEMORY_FAULT; halted = true; return; }
        mem[addr] = (byte) v; mem[addr + 1] = (byte) (v >>> 8); mem[addr + 2] = (byte) (v >>> 16); mem[addr + 3] = (byte) (v >>> 24);
    }

    // --------------------------------------------------------------- syscalls
    private void syscall(int id) {
        switch (id) {
            case SYS_HALT: halted = true; break;
            case SYS_PIXEL:
                if (fb != null) fb.set(reg[0], reg[1], reg[2]);
                break;
            case SYS_FILL:
                if (fb != null) fb.fillRect(reg[0], reg[1], reg[2], reg[3], reg[4]);
                break;
            case SYS_PRINT:
                terminal.append((char) (reg[0] & 0xFFFF));
                break;
            case SYS_GETKEY:
                reg[0] = (input != null) ? input.pollTyped() : -1;
                break;
            case SYS_KEYDOWN:
                reg[0] = (input != null && input.isHeld(reg[1])) ? 1 : 0;
                break;
            case SYS_DISK_READ:
                if (disk != null) {
                    byte[] d = disk.read(reg[1], reg[2]);
                    int dst = reg[0];
                    for (int i = 0; i < d.length && dst + i < mem.length; i++) mem[dst + i] = d[i];
                }
                break;
            case SYS_DISK_WRITE:
                if (disk != null) {
                    int len = Math.min(reg[2], mem.length - reg[0]);
                    if (len > 0) {
                        byte[] d = new byte[len];
                        for (int i = 0; i < len; i++) d[i] = mem[reg[0] + i];
                        disk.write(reg[1], d);
                    }
                }
                break;
            case SYS_TICK: reg[0] = (int) (tickCounter & 0xFFFFFFFFL); break;
            case SYS_RAND: reg[0] = rng.nextInt(); break;
            case SYS_NET_SEND:
                if (net != null) {
                    int len = Math.min(reg[2], mem.length - reg[1]);
                    if (len > 0) {
                        byte[] d = new byte[len];
                        for (int i = 0; i < len; i++) d[i] = mem[reg[1] + i];
                        reg[0] = net.send(reg[0], d) ? 1 : 0;
                    }
                }
                break;
            case SYS_NET_RECV:
                if (net != null) {
                    byte[] d = net.recv(reg[0]);
                    if (d == null) { reg[0] = 0; break; }
                    int dst = reg[1], max = reg[2];
                    int n = Math.min(d.length, max);
                    for (int i = 0; i < n && dst + i < mem.length; i++) mem[dst + i] = d[i];
                    reg[0] = n;
                }
                break;
            case SYS_CLEAR:
                if (fb != null) fb.clear();
                break;
            case SYS_SETMODE:
                if (fb != null) fb.setMode(reg[0] == 0 ? Framebuffer.Mode.MONO : Framebuffer.Mode.COLOR);
                break;
            default: break;
        }
    }

    // --------------------------------------------------------------- helpers for assembler / tests
    /** Encode one instruction into 4 bytes (op, a, b, c). */
    public static byte[] ins(int op, int a, int b, int c) {
        return new byte[] { (byte) op, (byte) a, (byte) b, (byte) c };
    }

    public byte[] memory() { return mem; }

    // accessors used by the Lua interpreter (same peripherals as the bytecode VM)
    Framebuffer fb() { return fb; }
    InputState input() { return input; }
    BlockDevice disk() { return disk; }
    NetworkLink net() { return net; }
    void term(char c) { terminal.append(c); }
    Random rng() { return rng; }

    public void injectBytecode(byte[] code) {
        if (mem == null) mem = new byte[Math.max(1024, code.length)];
        System.arraycopy(code, 0, mem, 0, code.length);
        pc = 0;
    }
}
