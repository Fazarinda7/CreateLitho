package dev.createlitho.content.computer.core;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * The contents of a floppy disk: a human title plus a raw byte payload (the disk image). The same
 * bytes are what gets persisted to the item's NBT and, on a real disk drive, what is written to /
 * read from the physical medium. Round-trips through {@link #toBytes()}/{@link #fromBytes(byte[])}
 * so data survives unload, transfer between computers and server restart.
 */
public final class FloppyData {

    public static final int FORMAT = 1;
    /** Hard cap on payload bytes (a 3.5" disk holds ~1.4 MB; we keep it small on purpose). */
    public static final int MAX_BYTES = 1_474_560;

    public final String title;
    public final byte[] data;

    public FloppyData(String title, byte[] data) {
        this.title = title == null ? "" : title;
        this.data = data == null ? new byte[0] : data;
    }

    public static FloppyData empty(String title) {
        return new FloppyData(title, new byte[0]);
    }

    public byte[] toBytes() throws IOException {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        DataOutputStream out = new DataOutputStream(bos);
        out.writeByte(FORMAT);
        byte[] t = title.getBytes(StandardCharsets.UTF_8);
        out.writeShort(t.length);
        out.write(t);
        out.writeInt(data.length);
        out.write(data);
        out.flush();
        return bos.toByteArray();
    }

    public static FloppyData fromBytes(byte[] b) throws IOException {
        if (b == null || b.length == 0) return empty("blank");
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(b));
        int fmt = in.readByte();
        if (fmt != FORMAT) throw new IOException("Unsupported floppy format " + fmt);
        int tl = in.readUnsignedShort();
        byte[] t = new byte[tl];
        in.readFully(t);
        int dl = in.readInt();
        byte[] data = new byte[Math.min(dl, MAX_BYTES)];
        int read = in.read(data, 0, data.length);
        // tolerate truncated payloads
        if (read < data.length) {
            byte[] fixed = new byte[Math.max(0, read)];
            System.arraycopy(data, 0, fixed, 0, fixed.length);
            data = fixed;
        }
        return new FloppyData(new String(t, StandardCharsets.UTF_8), data);
    }
}
