package dev.createlitho.computer.vm;

/**
 * A safe, bounded interpreter for {@link Program}s.
 *
 * <p>Safety properties (enforced here, not trusted to the program):
 * <ul>
 *   <li>memory is a fixed byte array sized to the program's memory request (capped by {@link Program#MAX_MEMORY_KB});</li>
 *   <li>the call stack is bounded ({@link #MAX_STACK});</li>
 *   <li>each {@link #execute(int)} call runs at most {@code budget} instructions;</li>
 *   <li>division by zero, out-of-range memory and bad jumps raise {@link VmFault}, which the VM catches and
 *       turns into a clean halt — it never reaches the host.</li>
 * </ul>
 * Programs interact with the world only through the {@link VmIO} port interface.
 */
public final class Vm {
    public static final int REG_COUNT = 8;
    public static final int MAX_STACK = 64;

    private final Program program;
    private final byte[] memory;
    private final int[] regs = new int[REG_COUNT];
    private final int[] stack = new int[MAX_STACK];
    private final VmIO io;

    private int sp;
    private int ip;
    private boolean eq, lt, gt;
    private boolean halted;
    private String fault;
    private long executed;

    public Vm(Program program, VmIO io) {
        this.program = program;
        this.io = io;
        this.memory = new byte[program.memoryKb() * 1024];
        reset();
    }

    public Program program() {
        return program;
    }

    public void reset() {
        for (int i = 0; i < regs.length; i++)
            regs[i] = 0;
        sp = 0;
        ip = program.entry();
        eq = lt = gt = false;
        halted = false;
        fault = null;
        executed = 0;
        java.util.Arrays.fill(memory, (byte) 0);
    }

    public boolean isHalted() {
        return halted;
    }

    public String faultMessage() {
        return fault;
    }

    public long executed() {
        return executed;
    }

    /** Runs at most {@code budget} instructions. Returns the number actually executed. */
    public int execute(int budget) {
        if (halted)
            return 0;
        long start = executed;
        int budgetLeft = budget;
        while (budgetLeft > 0 && !halted && ip >= 0 && ip < program.size()) {
            Instruction in = program.at(ip);
            try {
                dispatch(in);
            } catch (VmFault f) {
                fault = f.getMessage();
                halted = true;
                break;
            }
            if (isControlFlow(in.op())) {
                // jumps set ip themselves; non-taken conditionals fall through
                if (!isTakenJump(in))
                    ip++;
            } else {
                ip++;
            }
            budgetLeft--;
            executed++;
        }
        return (int) (executed - start);
    }

    private static boolean isControlFlow(Opcode op) {
        return op == Opcode.JMP || op == Opcode.JEQ || op == Opcode.JNE || op == Opcode.JLT
                || op == Opcode.JGT || op == Opcode.JLE || op == Opcode.JGE || op == Opcode.CALL
                || op == Opcode.RET || op == Opcode.HALT;
    }

    private boolean isTakenJump(Instruction in) {
        return switch (in.op()) {
            case JMP, CALL, RET, HALT -> true;
            case JEQ -> eq;
            case JNE -> !eq;
            case JLT -> lt;
            case JGT -> gt;
            case JLE -> lt || eq;
            case JGE -> gt || eq;
            default -> false;
        };
    }

    private void dispatch(Instruction in) {
        Opcode op = in.op();
        switch (op) {
            case NOP -> {
            }
            case HALT -> halted = true;
            case LOADI -> regs[in.a() & 7] = in.b();
            case LOADM -> regs[in.a() & 7] = memGet(in.b());
            case STOREM -> memSet(in.a(), (byte) regs[in.b() & 7]);
            case LOADB -> regs[in.a() & 7] = memGet(in.b());
            case STOREB -> memSet(in.a(), (byte) regs[in.b() & 7]);
            case ADD -> regs[in.a() & 7] = regs[in.b() & 7] + regs[in.c() & 7];
            case SUB -> regs[in.a() & 7] = regs[in.b() & 7] - regs[in.c() & 7];
            case MUL -> regs[in.a() & 7] = regs[in.b() & 7] * regs[in.c() & 7];
            case DIV -> {
                int b = regs[in.c() & 7];
                if (b == 0)
                    throw new VmFault("division by zero");
                regs[in.a() & 7] = regs[in.b() & 7] / b;
            }
            case MOD -> {
                int b = regs[in.c() & 7];
                if (b == 0)
                    throw new VmFault("modulo by zero");
                regs[in.a() & 7] = regs[in.b() & 7] % b;
            }
            case AND -> regs[in.a() & 7] = regs[in.b() & 7] & regs[in.c() & 7];
            case OR -> regs[in.a() & 7] = regs[in.b() & 7] | regs[in.c() & 7];
            case XOR -> regs[in.a() & 7] = regs[in.b() & 7] ^ regs[in.c() & 7];
            case SHL -> regs[in.a() & 7] = regs[in.b() & 7] << (regs[in.c() & 7] & 31);
            case SHR -> regs[in.a() & 7] = regs[in.b() & 7] >>> (regs[in.c() & 7] & 31);
            case NEG -> regs[in.a() & 7] = -regs[in.b() & 7];
            case CMP -> {
                int a = regs[in.a() & 7], b = regs[in.b() & 7];
                eq = a == b;
                lt = a < b;
                gt = a > b;
            }
            case JMP -> ip = jumpTarget(in.a());
            case JEQ -> { if (eq) ip = jumpTarget(in.a()); }
            case JNE -> { if (!eq) ip = jumpTarget(in.a()); }
            case JLT -> { if (lt) ip = jumpTarget(in.a()); }
            case JGT -> { if (gt) ip = jumpTarget(in.a()); }
            case JLE -> { if (lt || eq) ip = jumpTarget(in.a()); }
            case JGE -> { if (gt || eq) ip = jumpTarget(in.a()); }
            case CALL -> {
                push(ip + 1);
                ip = jumpTarget(in.a());
            }
            case RET -> ip = pop();
            case PUSH -> push(regs[in.a() & 7]);
            case POP -> regs[in.a() & 7] = pop();
            case IN -> regs[in.a() & 7] = io.in(in.b());
            case OUT -> io.out(in.a(), regs[in.b() & 7]);
            case CLR -> io.out(0, 0);
            case LDI -> regs[in.a() & 7] = memGet(regs[in.b() & 7]);
            case STI -> memSet(regs[in.a() & 7], (byte) regs[in.b() & 7]);
        }
    }

    private int jumpTarget(int target) {
        if (target < 0 || target >= program.size())
            throw new VmFault("jump out of range: " + target);
        return target;
    }

    private int memGet(int addr) {
        if (addr < 0 || addr >= memory.length)
            throw new VmFault("memory read out of range: " + addr);
        return memory[addr] & 0xFF;
    }

    private void memSet(int addr, byte value) {
        if (addr < 0 || addr >= memory.length)
            throw new VmFault("memory write out of range: " + addr);
        memory[addr] = value;
    }

    private void push(int value) {
        if (sp >= MAX_STACK)
            throw new VmFault("stack overflow");
        stack[sp++] = value;
    }

    private int pop() {
        if (sp <= 0)
            throw new VmFault("stack underflow");
        return stack[--sp];
    }
}
