package dev.createlitho.content.computer.core;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * A loadable program for the virtual machine.
 *
 * <p>Two kinds exist:
 * <ul>
 *   <li>{@link Type#BYTECODE} - the assembler-style low-level image (our native "Rust" target).
 *       Only generation-1 CPUs carry the runtime that executes it (project constraint: medium and
 *       new CPUs do not support Rust).</li>
 *   <li>{@link Type#LUA} - a Lua-subset source, interpreted on every CPU (the weak-CPU language).</li>
 * </ul>
 * The image is fully serialisable to/from a byte array so it can live on a floppy disk, a hard disk
 * or an item NBT tag and survive world unload, item transfer and server restart.</p>
 */
public final class ProgramImage {

    public enum Type { BYTECODE, LUA }

    public static final int FORMAT = 1;

    public final Type type;
    /** Minimum CPU generation tier required (1 = GEN1, 2, 3). 0 means "any". */
    public final int requiredGenTier;
    public final String name;
    public final byte[] data;

    public ProgramImage(Type type, int requiredGenTier, String name, byte[] data) {
        this.type = type;
        this.requiredGenTier = requiredGenTier;
        this.name = name == null ? "" : name;
        this.data = data == null ? new byte[0] : data;
    }

    /** True when the given CPU generation is allowed to run this image. */
    public boolean compatibleWith(ComponentDef.CpuGeneration gen) {
        if (requiredGenTier <= 0) return true;
        return gen.tier >= requiredGenTier;
    }

    public byte[] toBytes() throws IOException {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        DataOutputStream out = new DataOutputStream(bos);
        out.writeByte(FORMAT);
        out.writeByte(type == Type.BYTECODE ? 0 : 1);
        out.writeByte(requiredGenTier);
        byte[] nm = name.getBytes(StandardCharsets.UTF_8);
        out.writeShort(nm.length);
        out.write(nm);
        out.writeInt(data.length);
        out.write(data);
        out.flush();
        return bos.toByteArray();
    }

    public static ProgramImage fromBytes(byte[] b) throws IOException {
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(b));
        int fmt = in.readByte();
        if (fmt != FORMAT) throw new IOException("Unsupported program format " + fmt);
        int t = in.readByte();
        int req = in.readByte();
        int nl = in.readUnsignedShort();
        byte[] nm = new byte[nl];
        in.readFully(nm);
        int dl = in.readInt();
        byte[] data = new byte[dl];
        in.readFully(data);
        Type type = (t == 0) ? Type.BYTECODE : Type.LUA;
        return new ProgramImage(type, req, new String(nm, StandardCharsets.UTF_8), data);
    }

    public static ProgramImage rust(String name, byte[] bytecode) {
        return new ProgramImage(Type.BYTECODE, 1, name, bytecode);
    }

    public static ProgramImage lua(String name, byte[] source) {
        return new ProgramImage(Type.LUA, 0, name, source);
    }
}
