package dev.createlitho.computer.vm;

import dev.createlitho.computer.hardware.Language;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntList;

import java.util.ArrayList;
import java.util.List;

/**
 * A compiled program: an ordered list of instructions plus the memory it is allowed to use.
 *
 * <p>Programs are stored on floppies and hard drives as NBT. The code is a flat {@link IntList} of
 * {@code [opcode, a, b]} triples, so it serializes compactly and deterministically.
 */
public final class Program {
    /** Hard cap on program length (instructions) to keep storage and execution bounded. */
    public static final int MAX_INSTRUCTIONS = 4096;
    /** Hard cap on VM working memory (KB) for server safety; documented balance limit. */
    public static final int MAX_MEMORY_KB = 128;

    private final String name;
    private final Language language;
    private final int memoryKb;
    private final int entry;
    private final List<Instruction> code;

    public Program(String name, Language language, int memoryKb, int entry, List<Instruction> code) {
        if (code.size() > MAX_INSTRUCTIONS)
            throw new VmFault("Program too long: " + code.size() + " > " + MAX_INSTRUCTIONS);
        this.name = name;
        this.language = language;
        this.memoryKb = Math.max(1, Math.min(memoryKb, MAX_MEMORY_KB));
        this.entry = Math.max(0, Math.min(entry, Math.max(0, code.size() - 1)));
        this.code = List.copyOf(code);
    }

    public String name() {
        return name;
    }

    public Language language() {
        return language;
    }

    public int memoryKb() {
        return memoryKb;
    }

    public int entry() {
        return entry;
    }

    public List<Instruction> code() {
        return code;
    }

    public int size() {
        return code.size();
    }

    public Instruction at(int index) {
        return code.get(index);
    }

    // ------------------------------------------------------------------ serialization
    public CompoundTag toTag() {
        CompoundTag tag = new CompoundTag();
        tag.putString("name", name);
        tag.putString("lang", language.id);
        tag.putInt("memKb", memoryKb);
        tag.putInt("entry", entry);
        int[] flat = new int[code.size() * 4];
        for (int i = 0; i < code.size(); i++) {
            Instruction in = code.get(i);
            flat[i * 4] = in.op().id;
            flat[i * 4 + 1] = in.a();
            flat[i * 4 + 2] = in.b();
            flat[i * 4 + 3] = in.c();
        }
        tag.putIntList("code", IntList.of(flat));
        return tag;
    }

    public static Program fromTag(CompoundTag tag) {
        String name = tag.getString("name");
        Language lang = Language.byId(tag.getString("lang"));
        int memKb = tag.getInt("memKb");
        int entry = tag.getInt("entry");
        IntList flat = tag.getIntList("code");
        List<Instruction> code = new ArrayList<>(flat.size() / 4);
        for (int i = 0; i + 3 < flat.size(); i += 4) {
            Opcode op = Opcode.byId(flat.get(i));
            code.add(new Instruction(op, flat.get(i + 1), flat.get(i + 2), flat.get(i + 3)));
        }
        return new Program(name, lang, memKb, entry, code);
    }

    /** Convenience: build a program from a flat {@code [op, a, b, c]} array. */
    public static Program fromFlat(String name, Language language, int memoryKb, int entry, int[] flat) {
        List<Instruction> code = new ArrayList<>(flat.length / 4);
        for (int i = 0; i + 3 < flat.length; i += 4)
            code.add(new Instruction(Opcode.byId(flat[i]), flat[i + 1], flat[i + 2], flat[i + 3]));
        return new Program(name, language, memoryKb, entry, code);
    }
}
