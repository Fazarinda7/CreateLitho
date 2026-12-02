package dev.createlitho.computer.storage;

import dev.createlitho.computer.vm.Program;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.ByteArrayTag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * A hard drive that carries an operating-system program and a small block file system in its NBT.
 * Data lives on the item, so drives keep their contents across world unload, transfer and server restart.
 *
 * <p>The file system is deliberately minimal: a list of files, each a name plus a raw byte array. It is not
 * a full POSIX filesystem — just enough for programs and the OS installer to store and load code.
 */
public class HardDriveItem extends Item {
    public static final String TAG_KEY = "createlitho:hdd";
    private static final String OS_KEY = "os";
    private static final String FILES_KEY = "files";
    private static final String NAME_KEY = "name";
    private static final String DATA_KEY = "data";

    private final int capacityKb;

    public HardDriveItem(Properties properties, int capacityKb) {
        super(properties);
        this.capacityKb = capacityKb;
    }

    public int capacityKb() {
        return capacityKb;
    }

    @Nullable
    private CompoundTag tag(ItemStack stack) {
        CompoundTag root = stack.getTag();
        if (root == null || !root.contains(TAG_KEY))
            return null;
        return root.getCompound(TAG_KEY);
    }

    @Nullable
    public Optional<Program> os(ItemStack stack) {
        CompoundTag t = tag(stack);
        return t == null || !t.contains(OS_KEY) ? Optional.empty() : Optional.of(Program.fromTag(t.getCompound(OS_KEY)));
    }

    public void setOs(ItemStack stack, Program program) {
        CompoundTag t = ensure(stack);
        t.put(OS_KEY, program.toTag());
    }

    public boolean hasOs(ItemStack stack) {
        CompoundTag t = tag(stack);
        return t != null && t.contains(OS_KEY);
    }

    public List<String> listFiles(ItemStack stack) {
        List<String> names = new ArrayList<>();
        CompoundTag t = tag(stack);
        if (t == null)
            return names;
        ListTag files = t.getList(FILES_KEY, CompoundTag.TAG_COMPOUND);
        for (Tag in : files) {
            CompoundTag f = (CompoundTag) in;
            names.add(f.getString(NAME_KEY));
        }
        return names;
    }

    @Nullable
    public byte[] readFile(ItemStack stack, String name) {
        CompoundTag t = tag(stack);
        if (t == null)
            return null;
        ListTag files = t.getList(FILES_KEY, CompoundTag.TAG_COMPOUND);
        for (Tag in : files) {
            CompoundTag f = (CompoundTag) in;
                if (f.getString(NAME_KEY).equals(name))
                    return f.getByteArray(DATA_KEY);
        }
        return null;
    }

    public void writeFile(ItemStack stack, String name, byte[] data) {
        CompoundTag t = ensure(stack);
        ListTag files = t.getList(FILES_KEY, CompoundTag.TAG_COMPOUND);
        for (Tag in : files) {
            CompoundTag f = (CompoundTag) in;
            if (f.getString(NAME_KEY).equals(name)) {
                f.put(DATA_KEY, new ByteArrayTag(data));
                return;
            }
        }
        CompoundTag f = new CompoundTag();
        f.putString(NAME_KEY, name);
        f.put(DATA_KEY, new ByteArrayTag(data));
        files.add(f);
        t.put(FILES_KEY, files);
    }

    /** Total bytes currently used by the OS program and all files. */
    public int usedKb(ItemStack stack) {
        int used = 0;
        CompoundTag t = tag(stack);
        if (t == null)
            return 0;
        if (t.contains(OS_KEY))
            used += t.getCompound(OS_KEY).getIntArray("code").length * 4 / 1024 + 1;
        ListTag files = t.getList(FILES_KEY, CompoundTag.TAG_COMPOUND);
        for (Tag in : files) {
            used += ((CompoundTag) in).getByteArray(DATA_KEY).length / 1024;
        }
        return used;
    }

    public Map<String, byte[]> snapshot(ItemStack stack) {
        Map<String, byte[]> out = new LinkedHashMap<>();
        for (String name : listFiles(stack)) {
            byte[] data = readFile(stack, name);
            if (data != null)
                out.put(name, data);
        }
        return out;
    }

    private CompoundTag ensure(ItemStack stack) {
        CompoundTag t = tag(stack);
        if (t == null) {
            t = new CompoundTag();
            stack.getOrCreateTag().put(TAG_KEY, t);
        }
        return t;
    }
}
