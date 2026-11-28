package dev.createlitho.computer.vm;

import dev.createlitho.computer.hardware.Language;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A tiny two-pass assembler for the VM bytecode.
 *
 * <p>Grammar (one instruction per line, {@code //} or {@code #} comments, labels end with {@code :}):
 * <pre>
 *   loop:        LOADI   R0, 10
 *               SUB      R0, R0, R1
 *               JNE      loop
 *               HALT
 *   MEMORY 32    // directive: request 32 KB of VM memory
 * </pre>
 * Operands are registers ({@code R0}-{@code R7}), decimal/hex immediates or labels. This is the fully
 * supported, lowest-level way to write programs and the baseline the higher-level subsets compile down to.
 */
public final class Assembler {
    private static final Map<String, Opcode> MNEMONICS = new HashMap<>();
    private static final Pattern LABEL = Pattern.compile("^([A-Za-z_][A-Za-z0-9_]*):\\s*(.*)$");

    static {
        for (Opcode o : Opcode.values())
            MNEMONICS.put(o.mnemonic, o);
    }

    private Assembler() {
    }

    public static Program assemble(String name, String source) {
        List<String> lines = new ArrayList<>();
        for (String raw : source.split("\n")) {
            String line = stripComment(raw).trim();
            if (!line.isEmpty())
                lines.add(line);
        }

        int memoryKb = 16;
        int entry = 0;
        int entryIndex = -1;

        // First pass: assign indices to labels, collect instructions.
        List<RawInstr> raws = new ArrayList<>();
        Map<String, Integer> labels = new HashMap<>();
        for (String line : lines) {
            String upper = line.toUpperCase(Locale.ROOT);
            if (upper.startsWith("MEMORY")) {
                memoryKb = Integer.parseInt(line.split("\\s+")[1]);
                continue;
            }
            if (upper.startsWith("ENTRY")) {
                entryIndex = raws.size();
                continue;
            }
            String labelPart = null;
            String instrPart = line;
            Matcher lm = LABEL.matcher(line);
            if (lm.matches()) {
                labelPart = lm.group(1);
                instrPart = lm.group(2).trim();
            }
            if (labelPart != null) {
                if (labels.containsKey(labelPart))
                    throw new VmFault("duplicate label: " + labelPart);
                labels.put(labelPart, raws.size());
            }
            if (instrPart.isEmpty())
                continue;
            raws.add(new RawInstr(instrPart));
        }
        if (entryIndex >= 0) {
            String entryName = raws.get(entryIndex).text.trim();
            entry = labels.getOrDefault(entryName, 0);
        }

        // Second pass: emit.
        List<Instruction> code = new ArrayList<>(raws.size());
        for (RawInstr raw : raws)
            code.add(emit(raw.text, labels));
        if (code.isEmpty())
            code.add(Instruction.of(Opcode.HALT));
        return new Program(name, Language.ASSEMBLY, memoryKb, entry, code);
    }

    private static String stripComment(String line) {
        int c = line.indexOf("//");
        if (c >= 0)
            line = line.substring(0, c);
        int h = line.indexOf('#');
        if (h >= 0)
            line = line.substring(0, h);
        return line;
    }

    private static Instruction emit(String text, Map<String, Integer> labels) {
        String[] parts = text.split("\\s+", 2);
        String mnemonic = parts[0].toUpperCase(Locale.ROOT);
        Opcode op = MNEMONICS.get(mnemonic);
        if (op == null)
            throw new VmFault("unknown mnemonic: " + mnemonic);
        String args = parts.length > 1 ? parts[1].trim() : "";
        if (args.isEmpty()) {
            if (op.operands != 0)
                throw new VmFault("missing operands for " + mnemonic);
            return Instruction.of(op);
        }
        String[] operands = args.split(",");
        for (int i = 0; i < operands.length; i++)
            operands[i] = operands[i].trim();
        switch (op) {
            case LOADI, LOADM, LOADB -> {
                return Instruction.of(op, reg(operands[0]), imm(operands[1], labels));
            }
            case STOREM, STOREB -> {
                return Instruction.of(op, imm(operands[0], labels), reg(operands[1]));
            }
            case NEG, CMP, LDI, STI -> {
                return Instruction.of(op, reg(operands[0]), reg(operands[1]));
            }
            case ADD, SUB, MUL, DIV, MOD, AND, OR, XOR, SHL, SHR -> {
                return Instruction.of(op, reg(operands[0]), reg(operands[1]), reg(operands[2]));
            }
            case JMP, JEQ, JNE, JLT, JGT, JLE, JGE, CALL -> {
                return Instruction.of(op, label(operands[0], labels));
            }
            case PUSH, POP -> {
                return Instruction.of(op, reg(operands[0]));
            }
            case IN -> {
                return Instruction.of(op, reg(operands[0]), imm(operands[1], labels));
            }
            case OUT -> {
                return Instruction.of(op, imm(operands[0], labels), reg(operands[1]));
            }
            default -> {
                return Instruction.of(op);
            }
        }
    }

    private static int reg(String s) {
        String t = s.trim().toUpperCase(Locale.ROOT);
        if (!t.startsWith("R") || t.length() < 2)
            throw new VmFault("expected register, got: " + s);
        int n = Integer.parseInt(t.substring(1));
        if (n < 0 || n >= Vm.REG_COUNT)
            throw new VmFault("register out of range: " + s);
        return n;
    }

    private static int imm(String s, Map<String, Integer> labels) {
        String t = s.trim();
        if (labels.containsKey(t))
            return labels.get(t);
        if (t.toUpperCase(Locale.ROOT).startsWith("0X"))
            return Integer.parseInt(t.substring(2), 16);
        return Integer.parseInt(t);
    }

    private static int label(String s, Map<String, Integer> labels) {
        String t = s.trim();
        if (!labels.containsKey(t))
            throw new VmFault("unknown label: " + t);
        return labels.get(t);
    }

    private record RawInstr(String text) {
    }
}
