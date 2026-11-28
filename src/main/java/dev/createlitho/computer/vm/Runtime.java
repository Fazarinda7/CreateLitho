package dev.createlitho.computer.vm;

import dev.createlitho.computer.hardware.Language;

import java.util.List;

/**
 * Built-in runtime routines linked into high-level (Rust/Lua subset) programs.
 *
 * <p>These are written in the same assembly the {@link Assembler} accepts, so they are real, inspectable
 * bytecode rather than host-side stubs. {@link #printInt()} prints a signed integer in R0 to the text output
 * port (port 2) and returns via {@code RET}; the {@link SourceCompiler} appends it after user code and calls
 * it with {@code CALL}.
 *
 * <p>Memory layout used by the routine (within the program's requested memory): digit buffer at byte 256,
 * growing upward. The routine only needs ~16 KB of memory.
 */
public final class Runtime {
    private static final String PRINT_INT_ASM = """
            MEMORY 16
            print_int:
            LOADI R3, 0
            LOADI R4, 48
            LOADI R5, 10
            LOADI R6, 45
            LOADI R7, 256
            CMP R0, R3
            JGE pos
            LOADI R1, R6
            OUT 2, R1
            NEG R0, R0
            pos:
            CMP R0, R3
            JEQ zero
            loop:
            DIV R1, R0, R5
            MOD R2, R0, R5
            ADD R2, R2, R4
            STI R7, R2
            LOADI R2, 1
            ADD R7, R7, R2
            ADD R0, R1, R3
            CMP R0, R3
            JNE loop
            rev:
            LOADI R2, 1
            SUB R7, R7, R2
            LDI R2, R7
            OUT 2, R2
            LOADI R2, 256
            CMP R7, R2
            JNE rev
            RET
            zero:
            LOADI R2, 48
            OUT 2, R2
            RET
            """;

    private static final List<Instruction> PRINT_INT;

    static {
        Program p = Assembler.assemble("runtime.print_int", PRINT_INT_ASM);
        PRINT_INT = p.code();
    }

    private Runtime() {
    }

    public static List<Instruction> printInt() {
        return PRINT_INT;
    }

    /** A standalone program that is just the print routine (used by tests). */
    public static Program printIntProgram() {
        return new Program("runtime.print_int", Language.ASSEMBLY, 16, 0, PRINT_INT);
    }
}
