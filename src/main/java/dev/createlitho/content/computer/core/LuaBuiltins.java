package dev.createlitho.content.computer.core;

import java.util.List;

/** The standard library exposed to Lua programs (sandboxed: only the VM's own peripherals). */
final class LuaBuiltins {

    static void install(Lua.Env g) {
        g.declare("print", (Lua.LuaFunc) (ev, args) -> {
            StringBuilder sb = new StringBuilder();
            for (Object a : args) sb.append(Lua.str(a)).append("\t");
            if (sb.length() > 0) sb.setLength(sb.length() - 1);
            sb.append("\n");
            if (ev.vm != null) for (char c : sb.toString().toCharArray()) ev.vm.term(c);
            return null;
        });
        Lua.Env comp = new Lua.Env(null);
        comp.declare("pixel", (Lua.LuaFunc) (ev, a) -> { if (ev.vm.fb() != null) ev.vm.fb().set(Lua.toInt(a,0), Lua.toInt(a,1), Lua.toInt(a,2)); return null; });
        comp.declare("fill",   (Lua.LuaFunc) (ev, a) -> { if (ev.vm.fb() != null) ev.vm.fb().fillRect(Lua.toInt(a,0), Lua.toInt(a,1), Lua.toInt(a,2), Lua.toInt(a,3), Lua.toInt(a,4)); return null; });
        comp.declare("clear",  (Lua.LuaFunc) (ev, a) -> { if (ev.vm.fb() != null) ev.vm.fb().clear(); return null; });
        comp.declare("setmode",(Lua.LuaFunc) (ev, a) -> { if (ev.vm.fb() != null) ev.vm.fb().setMode(Lua.toInt(a,0) == 0 ? Framebuffer.Mode.MONO : Framebuffer.Mode.COLOR); return null; });
        comp.declare("getkey", (Lua.LuaFunc) (ev, a) -> (long) (ev.vm.input() == null ? -1 : ev.vm.input().pollTyped()));
        comp.declare("keydown",(Lua.LuaFunc) (ev, a) -> (long) (ev.vm.input() != null && ev.vm.input().isHeld(Lua.toInt(a,0)) ? 1 : 0));
        comp.declare("tick",   (Lua.LuaFunc) (ev, a) -> (long) ev.vm.ticks());
        comp.declare("rand",   (Lua.LuaFunc) (ev, a) -> (long) ev.vm.rng().nextInt());
        comp.declare("disk_read",  (Lua.LuaFunc) (ev, a) -> { if (ev.vm.disk() != null) return Lua.bytesToLong(ev.vm.disk().read(Lua.toInt(a,0), Lua.toInt(a,1))); return 0L; });
        comp.declare("disk_write", (Lua.LuaFunc) (ev, a) -> { if (ev.vm.disk() != null) ev.vm.disk().write(Lua.toInt(a,0), Lua.longToBytes(Lua.toLong(a.get(1)))); return null; });
        comp.declare("send",   (Lua.LuaFunc) (ev, a) -> (long) (ev.vm.net() != null && ev.vm.net().send(Lua.toInt(a,0), Lua.longToBytes(Lua.toLong(a.get(1)))) ? 1 : 0));
        comp.declare("recv",   (Lua.LuaFunc) (ev, a) -> { if (ev.vm.net() != null) { byte[] d = ev.vm.net().recv(Lua.toInt(a,0)); if (d != null) return Lua.bytesToLong(d); } return 0L; });
        g.declare("comp", comp);
    }
}
