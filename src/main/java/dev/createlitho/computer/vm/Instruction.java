package dev.createlitho.computer.vm;

/**
 * A single decoded instruction. Storage is a uniform {@code [opcode, a, b, c]} quad so every instruction
 * decodes deterministically regardless of how many operands it logically uses.
 */
public record Instruction(Opcode op, int a, int b, int c) {

    public static Instruction of(Opcode op, int a, int b, int c) {
        return new Instruction(op, a, b, c);
    }

    public static Instruction of(Opcode op, int a, int b) {
        return new Instruction(op, a, b, 0);
    }

    public static Instruction of(Opcode op, int a) {
        return new Instruction(op, a, 0, 0);
    }

    public static Instruction of(Opcode op) {
        return new Instruction(op, 0, 0, 0);
    }
}
