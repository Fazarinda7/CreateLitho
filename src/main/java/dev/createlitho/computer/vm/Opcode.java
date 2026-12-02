package dev.createlitho.computer.vm;

/**
 * Bytecode opcodes for the Create: Lithography virtual machine.
 *
 * <p>Every instruction is encoded as {@code [opcode, a, b, c]}. Arithmetic operates on 32-bit signed integers;
 * memory access is byte-addressed within the installed RAM. I/O is syscall-style through {@link VmIO}.
 * {@link #LDI}/{@link #STI} provide register-indirect addressing for pointer-style code.
 */
public enum Opcode {
    NOP(0, 0, "nop"),
    HALT(1, 0, "halt"),
    LOADI(2, 2, "loadi"),      // rd, imm
    LOADM(3, 2, "loadm"),      // rd, addr
    STOREM(4, 2, "storem"),    // addr, rd
    LOADB(5, 2, "loadb"),      // rd, addr
    STOREB(6, 2, "storeb"),    // addr, rd
    ADD(7, 3, "add"),          // rd, ra, rb
    SUB(8, 3, "sub"),
    MUL(9, 3, "mul"),
    DIV(10, 3, "div"),
    MOD(11, 3, "mod"),
    AND(12, 3, "and"),
    OR(13, 3, "or"),
    XOR(14, 3, "xor"),
    SHL(15, 3, "shl"),
    SHR(16, 3, "shr"),
    NEG(17, 2, "neg"),         // rd, ra
    CMP(18, 2, "cmp"),         // ra, rb -> sets flags
    JMP(19, 1, "jmp"),         // target (instruction index)
    JEQ(20, 1, "jeq"),
    JNE(21, 1, "jne"),
    JLT(22, 1, "jlt"),
    JGT(23, 1, "jgt"),
    JLE(24, 1, "jle"),
    JGE(25, 1, "jge"),
    CALL(26, 1, "call"),       // target
    RET(27, 0, "ret"),
    PUSH(28, 1, "push"),       // ra
    POP(29, 1, "pop"),         // rd
    IN(30, 2, "in"),           // rd, port
    OUT(31, 2, "out"),         // port, rd
    CLR(32, 0, "clr"),         // clear framebuffer
    LDI(33, 2, "ldi"),         // rd, regAddr  -> rd = mem[regs[regAddr]]
    STI(34, 2, "sti");         // regAddr, rd  -> mem[regs[regAddr]] = rd

    public final int id;
    public final int operands;
    public final String mnemonic;

    Opcode(int id, int operands, String mnemonic) {
        this.id = id;
        this.operands = operands;
        this.mnemonic = mnemonic;
    }

    public static Opcode byId(int id) {
        for (Opcode o : values())
            if (o.id == id)
                return o;
        throw new IllegalArgumentException("Unknown opcode: " + id);
    }
}
