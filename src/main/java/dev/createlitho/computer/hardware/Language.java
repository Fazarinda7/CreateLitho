package dev.createlitho.computer.hardware;

/** Languages a program can be written in. Assembly is always available; Rust/Lua depend on the CPU generation. */
public enum Language {
    ASSEMBLY("asm"),
    RUST("rust"),
    LUA("lua");

    public final String id;

    Language(String id) {
        this.id = id;
    }

    public static Language byId(String id) {
        for (Language l : values())
            if (l.id.equals(id))
                return l;
        return ASSEMBLY;
    }
}
