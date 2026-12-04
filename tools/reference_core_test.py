#!/usr/bin/env python3
"""
Reference mirror of the JDK-only computer core (src/main/java/dev/createlitho/content/computer/core/*).

This sandbox has no JDK, so the algorithms are mirrored 1:1 in Python and tested here. A green run
means the LOGIC (compatibility, power, cooling, serialization, VM limits, Lua subset semantics) is
proven; it does not compile-check the Java sources. Keep this file in sync with the Java core.

Run:  python3 tools/reference_core_test.py
"""
import struct
import sys
import time

PASS = []
FAIL = []


def check(name, cond, detail=""):
    if cond:
        PASS.append(name)
    else:
        FAIL.append(f"{name}: {detail}")
        print(f"FAIL {name}: {detail}")


# ===================================================================== registry + specs
SOCKET_A, SOCKET_B, SOCKET_SERVER = "SOCKET_A", "SOCKET_B", "SOCKET_SERVER"

GEN1 = dict(name="GEN1", tier=1, rust=True)
GEN2 = dict(name="GEN2", tier=2, rust=False)
GEN3 = dict(name="GEN3", tier=3, rust=False)
SERVER = dict(name="SERVER", tier=4, rust=False)


class Def:
    def __init__(self, id, type, **kw):
        self.id = id
        self.type = type
        self.socket = kw.get("socket")
        self.cpu_sockets = kw.get("cpu_sockets", 1)
        self.ram_slots = kw.get("ram_slots", 0)
        self.max_ram_per_slot_kb = kw.get("max_ram_per_slot_kb", 0)
        self.gpu_slots = kw.get("gpu_slots", 0)
        self.expansion_slots = kw.get("expansion_slots", 0)
        self.generation = kw.get("generation")
        self.speed = kw.get("speed", 0)
        self.heat_w = kw.get("heat_w", 0)
        self.capacity_kb = kw.get("capacity_kb", 0)
        self.color = kw.get("color", False)
        self.power_budget_w = kw.get("power_budget_w", 0)
        self.cooling_w = kw.get("cooling_w", 0)
        self.power_w = kw.get("power_w", 0)

    def short_id(self):
        return self.id.split(":")[1]


REGISTRY = {}


def register(d):
    REGISTRY[d.id] = d


def get(i):
    return REGISTRY.get(i)


def cpus_for(mb):
    return [d for d in REGISTRY.values() if d.type == "CPU" and d.socket == mb.socket]


# mirrors Components.populateDefaults()
register(Def("createlitho:motherboard_mk1", "MOTHERBOARD", socket=SOCKET_A, cpu_sockets=1, ram_slots=2,
             max_ram_per_slot_kb=1024, gpu_slots=1, expansion_slots=1, power_w=4))
register(Def("createlitho:motherboard_mk2", "MOTHERBOARD", socket=SOCKET_B, cpu_sockets=1, ram_slots=4,
             max_ram_per_slot_kb=4096, gpu_slots=1, expansion_slots=2, power_w=6))
register(Def("createlitho:motherboard_mk3", "MOTHERBOARD", socket=SOCKET_B, cpu_sockets=1, ram_slots=8,
             max_ram_per_slot_kb=16384, gpu_slots=2, expansion_slots=3, power_w=8))
register(Def("createlitho:server_motherboard", "MOTHERBOARD", socket=SOCKET_B, cpu_sockets=2, ram_slots=8,
             max_ram_per_slot_kb=16384, gpu_slots=1, expansion_slots=2, server=True, power_w=12))
register(Def("createlitho:advanced_server_motherboard", "MOTHERBOARD", socket=SOCKET_SERVER, cpu_sockets=2,
             ram_slots=16, max_ram_per_slot_kb=16384, gpu_slots=2, expansion_slots=3, server=True, power_w=16))

register(Def("createlitho:cpu_8088", "CPU", socket=SOCKET_A, generation=GEN1, speed=1, heat_w=5, power_w=5))
register(Def("createlitho:cpu_8086", "CPU", socket=SOCKET_A, generation=GEN1, speed=2, heat_w=6, power_w=7))
register(Def("createlitho:cpu_386", "CPU", socket=SOCKET_B, generation=GEN2, speed=4, heat_w=10, power_w=10))
register(Def("createlitho:cpu_486", "CPU", socket=SOCKET_B, generation=GEN2, speed=8, heat_w=15, power_w=18))
register(Def("createlitho:cpu_pentium", "CPU", socket=SOCKET_B, generation=GEN3, speed=20, heat_w=30, power_w=45))
register(Def("createlitho:cpu_pentium_pro", "CPU", socket=SOCKET_B, generation=GEN3, speed=35, heat_w=40, power_w=60))
register(Def("createlitho:cpu_xeon", "CPU", socket=SOCKET_SERVER, generation=SERVER, speed=40, heat_w=80, power_w=90))
register(Def("createlitho:cpu_epyc", "CPU", socket=SOCKET_SERVER, generation=SERVER, speed=64, heat_w=120, power_w=140))

register(Def("createlitho:ram_64k", "RAM", capacity_kb=64, power_w=1))
register(Def("createlitho:ram_256k", "RAM", capacity_kb=256, power_w=1))
register(Def("createlitho:ram_1024k", "RAM", capacity_kb=1024, power_w=2))
register(Def("createlitho:ram_4096k", "RAM", capacity_kb=4096, power_w=3))
register(Def("createlitho:ram_16384k", "RAM", capacity_kb=16384, power_w=5))

register(Def("createlitho:hdd_5120k", "STORAGE", capacity_kb=5120, power_w=3, heat_w=2))
register(Def("createlitho:hdd_20480k", "STORAGE", capacity_kb=20480, power_w=4, heat_w=3))
register(Def("createlitho:hdd_81920k", "STORAGE", capacity_kb=81920, power_w=10, heat_w=4))
register(Def("createlitho:ssd_327680k", "STORAGE", capacity_kb=327680, power_w=4, heat_w=2))

register(Def("createlitho:gpu_mono", "GPU", color=False, speed=1, power_w=6, heat_w=3))
register(Def("createlitho:gpu_vga", "GPU", color=True, speed=2, power_w=12, heat_w=6))
register(Def("createlitho:gpu_svga", "GPU", color=True, speed=4, power_w=18, heat_w=10))
register(Def("createlitho:gpu_server", "GPU", color=True, speed=6, power_w=35, heat_w=16))

register(Def("createlitho:psu_150w", "PSU", power_budget_w=150, power_w=5))
register(Def("createlitho:psu_300w", "PSU", power_budget_w=300, power_w=8))
register(Def("createlitho:psu_500w", "PSU", power_budget_w=500, power_w=12))
register(Def("createlitho:psu_server_800w", "PSU", power_budget_w=800, power_w=20))
register(Def("createlitho:psu_server_800w_passive", "PSU", power_budget_w=800, power_w=18))
register(Def("createlitho:psu_server_1200w", "PSU", power_budget_w=1200, power_w=30))

register(Def("createlitho:cooler_socket_a", "FAN", cooling_w=15, power_w=2))
register(Def("createlitho:cooler_socket_b", "FAN", cooling_w=30, power_w=4))
register(Def("createlitho:server_cooler_flat_1", "FAN", cooling_w=60))
register(Def("createlitho:server_cooler_flat_2", "FAN", cooling_w=120, power_w=6))
register(Def("createlitho:server_cooler_flat_3", "FAN", cooling_w=200, power_w=12))

register(Def("createlitho:disk_drive_525", "DISK_DRIVE", power_w=3))
register(Def("createlitho:disk_drive_35", "DISK_DRIVE", power_w=2))

register(Def("createlitho:keyboard", "KEYBOARD"))
register(Def("createlitho:mouse", "MOUSE"))


class Specs:
    pass


def specs_compute(cfg):
    """Mirror of ComputerSpecs.compute(Configuration)."""
    s = Specs()
    s.errors, s.warnings = [], []
    mb = cfg["motherboard"]
    s.has_motherboard = mb is not None
    s.has_psu = cfg["psu"] is not None
    s.ram_max = mb.ram_slots if mb else 0
    s.cpu_max = mb.cpu_sockets if mb else 0
    s.expansion_max = mb.expansion_slots if mb else 0
    s.ram_kb = s.storage_kb = s.power_draw_w = s.power_budget_w = 0
    s.color_supported = False
    s.gpu_count = s.compute_units = s.cpu_count = 0
    s.min_gen_tier = -1
    s.heat_w = s.cooling_w = 0
    s.overheated = s.throttled = False

    if not s.has_motherboard:
        s.errors.append("no_motherboard")
        return s
    if not s.has_psu:
        s.errors.append("no_psu")

    cpus = cfg["cpus"]
    s.cpu_count = len(cpus)
    s.has_cpu = s.cpu_count > 0
    if s.cpu_count == 0:
        s.errors.append("no_cpu")
    if s.cpu_count > s.cpu_max:
        s.errors.append("too_many_cpus")
    all_gen1 = True
    for cpu in cpus:
        if cpu.socket != mb.socket:
            s.errors.append("cpu_socket_mismatch:" + cpu.short_id())
        s.compute_units += cpu.speed
        s.heat_w += cpu.heat_w
        s.power_draw_w += cpu.power_w
        if cpu.generation["tier"] > s.min_gen_tier:
            s.min_gen_tier = cpu.generation["tier"]
        if not cpu.generation["rust"]:
            all_gen1 = False
    s.rust_capable = s.has_cpu and all_gen1
    s.lua_capable = s.has_cpu

    s.ram_used = len(cfg["rams"])
    s.has_ram = s.ram_used > 0
    if s.ram_used > s.ram_max:
        s.errors.append("too_many_ram")
    for r in cfg["rams"]:
        if r.capacity_kb > mb.max_ram_per_slot_kb:
            s.errors.append("ram_too_large:" + r.short_id())
        s.ram_kb += r.capacity_kb
        s.power_draw_w += r.power_w
    if not s.has_ram:
        s.errors.append("no_ram")

    for d in cfg["storages"]:
        s.storage_kb += d.capacity_kb
        s.power_draw_w += d.power_w
        s.heat_w += d.heat_w
    if s.storage_kb == 0:
        s.warnings.append("no_persistent_storage")

    s.gpu_count = len(cfg["gpus"])
    if s.gpu_count > mb.gpu_slots:
        s.errors.append("too_many_gpus")
    for g in cfg["gpus"]:
        if g.color:
            s.color_supported = True
        s.compute_units += g.speed
        s.power_draw_w += g.power_w
        s.heat_w += g.heat_w

    s.expansion_used = len(cfg["expansions"])
    if s.expansion_used > s.expansion_max:
        s.errors.append("too_many_expansion")

    s.power_budget_w = cfg["psu"].power_budget_w if cfg["psu"] else 0
    if cfg["psu"]:
        s.power_draw_w += cfg["psu"].power_w
    for dr in cfg["drives"]:
        s.power_draw_w += dr.power_w
    if s.has_psu and s.power_draw_w > s.power_budget_w:
        s.errors.append("insufficient_power")

    s.cooling_w = 8
    for f in cfg["fans"]:
        s.cooling_w += f.cooling_w
        s.power_draw_w += f.power_w
    if s.heat_w > s.cooling_w:
        s.overheated = True
        s.errors.append("overheating")
    elif s.heat_w > s.cooling_w * 0.75:
        s.throttled = True
        s.warnings.append("thermal_throttling")
    return s


def fatal(s):
    FATAL = {"no_motherboard", "no_cpu", "no_ram", "no_psu", "overheating", "too_many_cpus",
             "too_many_ram", "too_many_gpus", "too_many_expansion", "insufficient_power"}
    for e in s.errors:
        if e in FATAL or e.startswith("cpu_socket_mismatch") or e.startswith("ram_too_large"):
            return True
    return False


# ===================================================================== framebuffer + input
W, H = 320, 240


class Framebuffer:
    MONO, COLOR = 0, 1

    def __init__(self):
        self.pixels = [0] * (W * H)
        self.mode = Framebuffer.MONO

    def set_mode(self, m):
        if m != self.mode:
            self.mode = m
            self.clear()

    def clear(self):
        self.pixels = [0] * (W * H)

    def get(self, x, y):
        if x < 0 or y < 0 or x >= W or y >= H:
            return 0
        return self.pixels[y * W + x]

    def set(self, x, y, index):
        if x < 0 or y < 0 or x >= W or y >= H:
            return
        mx = 15 if self.mode == Framebuffer.MONO else 127
        self.pixels[y * W + x] = max(0, min(mx, index))

    def fill_rect(self, x, y, w, h, index):
        mx = 15 if self.mode == Framebuffer.MONO else 127
        index = max(0, min(mx, index))
        x0, y0 = max(0, x), max(0, y)
        x1, y1 = min(W, x + w), min(H, y + h)
        for yy in range(y0, y1):
            for xx in range(x0, x1):
                self.pixels[yy * W + xx] = index


class InputState:
    def __init__(self):
        self.held = set()
        self.typed = []
        self.mouse_x = self.mouse_y = 0
        self.mouse_left = self.mouse_right = False

    def key_down(self, cp):
        self.held.add(cp)
        if len(self.typed) < 256:
            self.typed.append(cp)

    def key_up(self, cp):
        self.held.discard(cp)

    def is_held(self, cp):
        return cp in self.held

    def poll_typed(self):
        return self.typed.pop(0) if self.typed else -1


# ===================================================================== serialization (Java DataOutput format)
class BinWriter:
    def __init__(self):
        self.b = bytearray()

    def u8(self, v):
        self.b += struct.pack("B", v & 0xFF)

    def u16(self, v):
        self.b += struct.pack(">H", v & 0xFFFF)

    def i32(self, v):
        self.b += struct.pack(">i", v)

    def utf(self, s):
        e = s.encode("utf-8")
        self.u16(len(e))
        self.b += e


class BinReader:
    def __init__(self, data):
        self.d = data
        self.p = 0

    def u8(self):
        v = self.d[self.p]
        self.p += 1
        return v

    def u16(self):
        v = struct.unpack_from(">H", self.d, self.p)[0]
        self.p += 2
        return v

    def i32(self):
        v = struct.unpack_from(">i", self.d, self.p)[0]
        self.p += 4
        return v

    def read(self, n):
        avail = len(self.d) - self.p
        take = min(n, max(0, avail))
        v = self.d[self.p:self.p + take]
        self.p += take
        return v

    def utf(self):
        n = self.u16()
        return bytes(self.read(n)).decode("utf-8")


def program_image_to_bytes(img_type, req_tier, name, data):
    w = BinWriter()
    w.u8(1)
    w.u8(0 if img_type == "BYTECODE" else 1)
    w.u8(req_tier)
    w.utf(name)
    w.i32(len(data))
    w.b += data
    return bytes(w.b)


def program_image_from_bytes(b):
    r = BinReader(b)
    fmt = r.u8()
    assert fmt == 1, f"bad program format {fmt}"
    t = r.u8()
    req = r.u8()
    name = r.utf()
    dl = r.i32()
    data = bytes(r.read(dl))
    return ("BYTECODE" if t == 0 else "LUA"), req, name, data


def floppy_to_bytes(title, data):
    w = BinWriter()
    w.u8(1)
    w.utf(title)
    w.i32(len(data))
    w.b += data
    return bytes(w.b)


FLOPPY_MAX_BYTES = 1_474_560


def floppy_from_bytes(b):
    if not b:
        return "blank", b""
    r = BinReader(b)
    fmt = r.u8()
    assert fmt == 1, f"bad floppy format {fmt}"
    title = r.utf()
    dl = r.i32()
    data = bytes(r.read(min(dl, FLOPPY_MAX_BYTES)))
    return title, data


# ===================================================================== bytecode VM
class VmError(Exception):
    pass


class VM:
    MAX_INSTRUCTIONS_PER_LOAD = 20_000_000
    MAX_MEM_BYTES = 64 * 1024 * 1024

    def __init__(self):
        self.reg = [0] * 8
        self.pc = 0
        self.sp = 0
        self.flags = 0
        self.halted = False
        self.state = "IDLE"
        self.error = "NONE"
        self.terminal = []
        self.tick_counter = 0
        self.fb = None
        self.input = None
        self.disk = None
        self.net = None
        self.program = None
        self.mem = None
        self.lua_session = None

    def reset(self):
        self.reg = [0] * 8
        self.pc = 0
        self.sp = 0
        self.flags = 0
        self.halted = False
        self.state = "IDLE"
        self.error = "NONE"
        self.terminal = []
        self.tick_counter = 0
        self.program = None
        if self.mem:
            self.mem = [0] * len(self.mem)

    def load(self, image, specs, ram_kb, fb, inp, disk, net):
        """image = (type, data). Mirrors VirtualMachine.load."""
        self.reset()
        self.fb, self.input, self.disk, self.net = fb, inp, disk, net
        self.program = image
        if not specs.has_cpu:
            self.state, self.error = "ERROR", "NO_CPU"
            return False
        itype, idata = image
        if itype == "BYTECODE" and not specs.rust_capable:
            self.state, self.error = "ERROR", "RUST_UNSUPPORTED"
            return False
        nbytes = max(1024, min(ram_kb * 1024, VM.MAX_MEM_BYTES))
        if self.mem is None or len(self.mem) < nbytes:
            self.mem = [0] * nbytes
        else:
            for i in range(nbytes):
                self.mem[i] = 0
        if itype == "BYTECODE" and idata:
            n = min(len(idata), nbytes)
            self.mem[:n] = list(idata[:n])
        self.sp = nbytes
        self.state = "RUNNING"
        return True

    def tick(self, budget):
        if self.state != "RUNNING":
            return self.state
        self.tick_counter += 1
        if self.program[0] == "LUA":
            return lua_run(self, self.program[1], budget)
        executed = 0
        while executed < budget and not self.halted and self.state == "RUNNING":
            self.step()
            executed += 1
            if executed >= VM.MAX_INSTRUCTIONS_PER_LOAD:
                self.state, self.error = "ERROR", "BUDGET_EXHAUSTED"
                break
        if self.halted and self.state == "RUNNING":
            self.state = "HALTED"  # don't mask MEMORY_FAULT etc.
        return self.state

    # ---- helpers ----
    @staticmethod
    def wrap32(v):
        return ((v + 0x80000000) % 0x100000000) - 0x80000000

    def set_flags(self, r):
        self.flags = 0
        if r == 0:
            self.flags |= 1
        if r < 0:
            self.flags |= 2
            self.flags |= 4

    def next_byte(self):
        if self.pc < 0 or self.pc >= len(self.mem):
            self.state, self.error, self.halted = "ERROR", "MEMORY_FAULT", True
            return 0
        b = self.mem[self.pc] & 0xFF
        self.pc += 1
        return b

    def get32(self, addr):
        if addr < 0 or addr + 3 >= len(self.mem):
            self.state, self.error, self.halted = "ERROR", "MEMORY_FAULT", True
            return 0
        m = self.mem
        return (m[addr] & 0xFF) | ((m[addr + 1] & 0xFF) << 8) | ((m[addr + 2] & 0xFF) << 16) | ((m[addr + 3] & 0xFF) << 24)

    def put32(self, addr, v):
        if addr < 0 or addr + 3 >= len(self.mem):
            self.state, self.error, self.halted = "ERROR", "MEMORY_FAULT", True
            return
        for i in range(4):
            self.mem[addr + i] = (v >> (8 * i)) & 0xFF

    def step(self):
        op = self.next_byte()
        a = self.next_byte()
        b = self.next_byte()
        c = self.next_byte()
        r = self.reg
        if op == 0:
            pass
        elif op == 1:  # LOADI imm16 (sign-extended short)
            v = (b << 8) | c
            if v >= 32768:
                v -= 65536
            r[a & 7] = self.wrap32(v)
        elif op == 2:
            r[a & 7] = r[b & 7]
        elif op == 3:
            r[a & 7] = self.wrap32(r[a & 7] + r[b & 7])
        elif op == 4:
            r[a & 7] = self.wrap32(r[a & 7] - r[b & 7])
        elif op == 5:
            r[a & 7] = self.wrap32(r[a & 7] * r[b & 7])
        elif op == 6:
            d = r[b & 7]
            r[a & 7] = self.wrap32(0 if d == 0 else int(abs(r[a & 7]) // abs(d)) * (1 if (r[a & 7] < 0) == (d < 0) else -1))
        elif op == 7:
            d = r[b & 7]
            r[a & 7] = self.wrap32(0 if d == 0 else abs(r[a & 7]) % abs(d) * (1 if r[a & 7] >= 0 else -1))
        elif op == 8:
            r[a & 7] &= r[b & 7]
        elif op == 9:
            r[a & 7] |= r[b & 7]
        elif op == 10:
            r[a & 7] ^= r[b & 7]
        elif op == 11:
            r[a & 7] = self.wrap32(r[a & 7] << (r[b & 7] & 31))
        elif op == 12:  # unsigned shift right on the 32-bit pattern
            v = r[a & 7] & 0xFFFFFFFF
            r[a & 7] = self.wrap32(v >> (r[b & 7] & 31))
        elif op == 13:
            self.set_flags(self.wrap32(r[a & 7] - r[b & 7]))
        elif op == 14:
            self.pc = (b << 8) | c
        elif op == 15:
            if self.flags & 1:
                self.pc = (b << 8) | c
        elif op == 16:
            if not (self.flags & 1):
                self.pc = (b << 8) | c
        elif op == 17:
            if self.flags & 4:
                self.pc = (b << 8) | c
        elif op == 18:
            self.sp -= 4
            self.put32(self.sp, r[a & 7])
        elif op == 19:
            r[a & 7] = self.get32(self.sp)
            self.sp += 4
        elif op == 20:
            self.sp -= 4
            self.put32(self.sp, self.pc)
            self.pc = (b << 8) | c
        elif op == 21:
            self.pc = self.get32(self.sp)
            self.sp += 4
        elif op == 22:
            r[a & 7] = self.get32(r[b & 7])
        elif op == 23:
            self.put32(r[a & 7], r[b & 7])
        elif op == 24:
            self.syscall(b)
        elif op == 25:
            self.halted = True
        else:
            self.state, self.error, self.halted = "ERROR", "BAD_PROGRAM", True

    def syscall(self, sid):
        r = self.reg
        if sid == 0:
            self.halted = True
        elif sid == 1:  # PIXEL
            if self.fb:
                self.fb.set(r[0], r[1], r[2])
        elif sid == 2:  # FILL
            if self.fb:
                self.fb.fill_rect(r[0], r[1], r[2], r[3], r[4])
        elif sid == 3:  # PRINT
            self.terminal.append(chr(r[0] & 0xFFFF))
        elif sid == 4:  # GETKEY
            r[0] = self.input.poll_typed() if self.input else -1
        elif sid == 5:  # KEYDOWN
            r[0] = 1 if (self.input and self.input.is_held(r[1])) else 0
        elif sid == 6:  # DISK_READ
            if self.disk:
                d = self.disk["read"](r[1], r[2])
                dst = r[0]
                for i in range(min(len(d), len(self.mem) - dst)):
                    self.mem[dst + i] = d[i]
        elif sid == 7:  # DISK_WRITE
            if self.disk:
                ln = min(r[2], len(self.mem) - r[0])
                if ln > 0:
                    d = [self.mem[r[0] + i] for i in range(ln)]
                    self.disk["write"](r[1], d)
        elif sid == 8:  # TICK
            r[0] = self.tick_counter & 0xFFFFFFFF
        elif sid == 9:  # RAND (deterministic stub in the mirror)
            r[0] = 42
        elif sid == 10:  # NET_SEND
            if self.net:
                ln = min(r[2], len(self.mem) - r[1])
                if ln > 0:
                    d = [self.mem[r[1] + i] for i in range(ln)]
                    r[0] = 1 if self.net["send"](r[0], d) else 0
        elif sid == 11:  # NET_RECV
            if self.net:
                d = self.net["recv"](r[0])
                if d is None:
                    r[0] = 0
                else:
                    dst, mx = r[1], r[2]
                    n = min(len(d), mx)
                    for i in range(min(n, len(self.mem) - dst)):
                        self.mem[dst + i] = d[i]
                    r[0] = n
        elif sid == 12:  # CLEAR
            if self.fb:
                self.fb.clear()
        elif sid == 13:  # SETMODE
            if self.fb:
                self.fb.set_mode(Framebuffer.MONO if r[0] == 0 else Framebuffer.COLOR)


def ins(op, a=0, b=0, c=0):
    return [op, a & 0xFF, b & 0xFF, c & 0xFF]


def flat(*ins_list):
    out = []
    for i in ins_list:
        out += i
    return out


# ===================================================================== Lua subset (mirror)
class LuaSuspend(Exception):
    pass


class LuaReturn(Exception):
    def __init__(self, value):
        self.value = value


class LuaBreak(Exception):
    pass


class LuaError(Exception):
    pass


class LuaEnv:
    __slots__ = ("parent", "vars")

    def __init__(self, parent=None):
        self.parent = parent
        self.vars = {}

    def get(self, n):
        e = self
        while e is not None:
            if n in e.vars:
                return e.vars[n]
            e = e.parent
        return None

    def set(self, n, v):
        e = self
        while e is not None:
            if n in e.vars:
                e.vars[n] = v
                return
            e = e.parent
        root = self
        while root.parent is not None:
            root = root.parent
        root.vars[n] = v  # undeclared assignment creates a GLOBAL (Lua semantics)

    def declare(self, n, v):
        self.vars[n] = v


KEYWORDS = {"local", "if", "then", "else", "elseif", "end", "while", "do", "for", "return",
            "break", "function", "true", "false", "nil", "not", "and", "or"}


def lua_lex(s):
    toks = []
    i, n = 0, len(s)
    while i < n:
        c = s[i]
        if c.isspace():
            i += 1
            continue
        if c == "-" and i + 1 < n and s[i + 1] == "-":
            while i < n and s[i] != "\n":
                i += 1
            continue
        if c in "\"'":
            buf, i = [], i + 1
            while i < n and s[i] != c:
                if s[i] == "\\" and i + 1 < n:
                    i += 1
                    ch = s[i]
                    buf.append("\n" if ch == "n" else ch)
                else:
                    buf.append(s[i])
                i += 1
            i += 1
            toks.append(("STR", "".join(buf)))
            continue
        if c.isdigit():
            j = i
            while j < n and (s[j].isdigit() or s[j] == "."):
                j += 1
            toks.append(("NUM", s[i:j]))
            i = j
            continue
        if c.isalpha() or c == "_":
            j = i
            while j < n and (s[j].isalnum() or s[j] == "_"):
                j += 1
            word = s[i:j]
            toks.append(("KW" if word in KEYWORDS else "ID", word))
            i = j
            continue
        two = s[i:i + 2]
        if two in ("==", "~=", "<=", ">=", ".."):
            toks.append(("OP", two))
            i += 2
            continue
        if c in "+-*/%^<>=#(){};," or c == ".":
            toks.append(("OP", c))
            i += 1
            continue
        i += 1
    toks.append(("EOF", ""))
    return toks


def lua_parse(src):
    toks = lua_lex(src)
    p = [0]

    def peek():
        return toks[p[0]]

    def nxt():
        t = toks[p[0]]
        p[0] += 1
        return t

    def eat_kw(k):
        if peek()[0] == "KW" and peek()[1] == k:
            p[0] += 1
            return True
        return False

    def eat_op(o):
        if peek()[0] == "OP" and peek()[1] == o:
            p[0] += 1
            return True
        return False

    def expect_id():
        if peek()[0] == "ID":
            return nxt()[1]
        raise LuaError(f"expected identifier, got '{peek()[1]}'")

    def expect_kw(k):
        if not eat_kw(k):
            raise LuaError(f"expected '{k}', got '{peek()[1]}'")

    def expect_op(o):
        if not eat_op(o):
            raise LuaError(f"expected '{o}', got '{peek()[1]}'")

    def block_until(*kws):
        out = []
        while peek()[0] != "EOF" and not (peek()[0] == "KW" and peek()[1] in kws):
            out.append(stmt())
        return out

    def stmt():
        t = peek()
        if t[0] == "KW" and t[1] == "local":
            nxt()
            if eat_kw("function"):
                return func_rest()
            names, vals = [expect_id()], []
            while eat_op(","):
                names.append(expect_id())
            if eat_op("="):
                vals.append(expr())
                while eat_op(","):
                    vals.append(expr())
            return ("local", names, vals)
        if t[0] == "KW" and t[1] == "function":
            nxt()
            return func_rest()
        if t[0] == "KW" and t[1] == "if":
            nxt()
            cond = expr()
            expect_kw("then")
            then_b = block_until("end", "else", "elseif")
            if eat_kw("elseif"):
                return ("if", cond, then_b, [if_tail()])
            else_b = None
            if eat_kw("else"):
                else_b = block_until("end")
            expect_kw("end")
            return ("if", cond, then_b, else_b)
        if t[0] == "KW" and t[1] == "while":
            nxt()
            cond = expr()
            expect_kw("do")
            body = block_until("end")
            expect_kw("end")
            return ("while", cond, body)
        if t[0] == "KW" and t[1] == "for":
            nxt()
            var = expect_id()
            expect_op("=")
            frm = expr()
            expect_op(",")
            to = expr()
            step = expr() if eat_op(",") else None
            expect_kw("do")
            body = block_until("end")
            expect_kw("end")
            return ("for", var, frm, to, step, body)
        if t[0] == "KW" and t[1] == "return":
            nxt()
            v = None
            if peek()[0] != "EOF" and not (peek()[0] == "KW" and peek()[1] in ("end", "else", "elseif")):
                v = expr()
            return ("return", v)
        if t[0] == "KW" and t[1] == "break":
            nxt()
            return ("break",)
        e = expr()
        if e[0] == "var" and eat_op("="):
            return ("assign", e[1], expr())
        if e[0] == "call":
            return ("callstmt", e)
        raise LuaError(f"unexpected statement near '{peek()[1]}'")

    def func_rest():
        name = expect_id()
        expect_op("(")
        params = []
        if not (peek() == ("OP", ")")):
            params.append(expect_id())
            while eat_op(","):
                params.append(expect_id())
        expect_op(")")
        body = block_until("end")
        expect_kw("end")
        return ("func", name, params, body)

    def if_tail():
        cond = expr()
        expect_kw("then")
        then_b = block_until("end", "else", "elseif")
        if eat_kw("elseif"):
            return ("if", cond, then_b, [if_tail()])
        else_b = None
        if eat_kw("else"):
            else_b = block_until("end")
        expect_kw("end")
        return ("if", cond, then_b, else_b)

    def expr():
        return orexp()

    def orexp():
        l = andexp()
        while peek() == ("OP", "or"):
            nxt()
            l = ("bin", "or", l, andexp())
        return l

    def andexp():
        l = cmpexp()
        while peek() == ("OP", "and"):
            nxt()
            l = ("bin", "and", l, cmpexp())
        return l

    def cmpexp():
        l = catexp()
        while peek()[0] == "OP" and peek()[1] in ("==", "~=", "<", ">", "<=", ">="):
            op = nxt()[1]
            l = ("bin", op, l, catexp())
        return l

    def catexp():
        l = addexp()
        while peek() == ("OP", ".."):
            nxt()
            l = ("bin", "..", l, addexp())
        return l

    def addexp():
        l = mulexp()
        while peek()[0] == "OP" and peek()[1] in ("+", "-"):
            op = nxt()[1]
            l = ("bin", op, l, mulexp())
        return l

    def mulexp():
        l = unexp()
        while peek()[0] == "OP" and peek()[1] in ("*", "/", "%", "^"):
            op = nxt()[1]
            l = ("bin", op, l, unexp())
        return l

    def unexp():
        if peek()[0] == "OP" and peek()[1] in ("-", "#"):
            op = nxt()[1]
            return ("un", op, unexp())
        if peek() == ("KW", "not"):
            nxt()
            return ("un", "not", unexp())
        return primary()

    def primary():
        t = peek()
        if t[0] == "NUM":
            nxt()
            try:
                return ("num", int(t[1]))
            except ValueError:
                return ("num", int(float(t[1])))
        if t[0] == "STR":
            nxt()
            return ("str", t[1])
        if t == ("KW", "true"):
            nxt()
            return ("bool", True)
        if t == ("KW", "false"):
            nxt()
            return ("bool", False)
        if t == ("KW", "nil"):
            nxt()
            return ("nil",)
        if t == ("OP", "("):
            nxt()
            e = expr()
            expect_op(")")
            return e
        if t[0] == "ID":
            nxt()
            name = t[1]
            while peek() == ("OP", ".") and p[0] + 1 < len(toks) and toks[p[0] + 1][0] == "ID":
                nxt()
                name += "." + nxt()[1]
            e = ("var", name)
            if peek() == ("OP", "("):
                nxt()
                args = []
                if peek() != ("OP", ")"):
                    args.append(expr())
                    while eat_op(","):
                        args.append(expr())
                expect_op(")")
                return ("call", e, args)
            return e
        raise LuaError(f"unexpected token '{t[1]}'")

    out = []
    while peek()[0] != "EOF":
        out.append(stmt())
        eat_op(";")
    return out


def lua_truthy(o):
    return o is not None and o is not False


def lua_to_long(o):
    if isinstance(o, bool):
        return 1 if o else 0
    if isinstance(o, int):
        return o
    if isinstance(o, float):
        return int(o)
    return 0


def lua_str(o):
    if o is None:
        return "nil"
    if o is True:
        return "true"
    if o is False:
        return "false"
    if isinstance(o, float):
        return str(int(o)) if o == int(o) else str(o)
    return str(o)


def bytes_to_long(d):
    v = 0
    for b in (d or []):
        v = (v << 8) | (b & 0xFF)
    return v


def long_to_bytes(v):
    return [(v >> s) & 0xFF for s in (24, 16, 8, 0)]


class LuaClosure:
    __slots__ = ("params", "body", "def_env")

    def __init__(self, params, body, def_env):
        self.params, self.body, self.def_env = params, body, def_env


class LuaEvaluator:
    def __init__(self, vm, limit):
        self.vm = vm
        self.ops = 0
        self.limit = max(1, limit)
        self.suspended = False

    def tick(self):
        self.ops += 1
        if self.ops > self.limit:
            self.suspended = True
            raise LuaSuspend()

    def exec_block(self, stmts, env):
        for s in stmts:
            self.exec(s, env)
            if self.suspended:
                return

    def exec(self, s, env):
        self.tick()
        kind = s[0]
        if kind == "local":
            _, names, vals = s
            for i, nm in enumerate(names):
                env.declare(nm, self.eval(vals[i], env) if i < len(vals) else None)
        elif kind == "func":
            _, name, params, body = s
            env.declare(name, LuaClosure(params, body, env))
        elif kind == "assign":
            _, name, value = s
            env.set(name, self.eval(value, env))
        elif kind == "callstmt":
            self.eval(s[1], env)
        elif kind == "return":
            raise LuaReturn(self.eval(s[1], env) if s[1] is not None else None)
        elif kind == "break":
            raise LuaBreak()
        elif kind == "if":
            _, cond, then_b, else_b = s
            if lua_truthy(self.eval(cond, env)):
                self.exec_block(then_b, env)
            elif else_b is not None:
                self.exec_block(else_b, env)
        elif kind == "while":
            _, cond, body = s
            while lua_truthy(self.eval(cond, env)):
                self.tick()
                try:
                    self.exec_block(body, LuaEnv(env))
                except LuaBreak:
                    break
                if self.suspended:
                    return
        elif kind == "for":
            _, var, frm, to, step, body = s
            start, stop = lua_to_long(self.eval(frm, env)), lua_to_long(self.eval(to, env))
            stp = lua_to_long(self.eval(step, env)) if step is not None else 1
            if stp == 0:
                stp = 1
            loop = LuaEnv(env)
            i = start
            brk = False
            while (stp > 0 and i <= stop) or (stp < 0 and i >= stop):
                loop.vars[var] = i
                self.tick()
                try:
                    self.exec_block(body, loop)
                except LuaBreak:
                    brk = True
                if brk:
                    break
                if self.suspended:
                    return
                i += stp

    def eval(self, e, env):
        self.tick()
        kind = e[0]
        if kind in ("num", "str", "bool"):
            return e[1]
        if kind == "nil":
            return None
        if kind == "var":
            name = e[1]
            dot = name.find(".")
            if dot < 0:
                return env.get(name)
            root = env.get(name[:dot])
            if isinstance(root, LuaEnv):
                return root.get(name[dot + 1:])
            return None
        if kind == "un":
            _, op, sub = e
            if op == "-":
                return -lua_to_long(self.eval(sub, env))
            if op == "not":
                return not lua_truthy(self.eval(sub, env))
            if op == "#":
                v = self.eval(sub, env)
                return len(v) if isinstance(v, str) else 0
        if kind == "bin":
            _, op, le, re = e
            if op == "and":
                l = self.eval(le, env)
                return self.eval(re, env) if lua_truthy(l) else l
            if op == "or":
                l = self.eval(le, env)
                return l if lua_truthy(l) else self.eval(re, env)
            lv, rv = self.eval(le, env), self.eval(re, env)
            if op == "..":
                return lua_str(lv) + lua_str(rv)
            if op == "==":
                return lua_eq(lv, rv)
            if op == "~=":
                return not lua_eq(lv, rv)
            if op in ("<", ">", "<=", ">="):
                if isinstance(lv, str) and isinstance(rv, str):
                    c = (lv > rv) - (lv < rv)
                    return {"<": c < 0, ">": c > 0, "<=": c <= 0, ">=": c >= 0}[op]
                l, r = lua_to_long(lv), lua_to_long(rv)
                return {"<": l < r, ">": l > r, "<=": l <= r, ">=": l >= r}[op]
            l, r = lua_to_long(lv), lua_to_long(rv)
            if op == "+":
                return l + r
            if op == "-":
                return l - r
            if op == "*":
                return l * r
            if op == "/":
                return 0 if r == 0 else l // r
            if op == "%":
                return 0 if r == 0 else l % r
            if op == "^":
                return int(l ** r)
            raise LuaError("bad op " + op)
        if kind == "call":
            _, func, arg_exprs = e
            fn = self.eval(func, env)
            args = [self.eval(a, env) for a in arg_exprs]
            if callable(fn) and not isinstance(fn, LuaClosure):
                return fn(self, args)
            if isinstance(fn, LuaClosure):
                return self.invoke(fn, args)
            raise LuaError("not a function")
        raise LuaError("bad expression")

    def invoke(self, cl, args):
        fenv = LuaEnv(cl.def_env)
        for i, p in enumerate(cl.params):
            fenv.vars[p] = args[i] if i < len(args) else None
        try:
            self.exec_block(cl.body, fenv)
        except LuaReturn as rs:
            return rs.value
        return None


def lua_eq(a, b):
    if isinstance(a, bool) or isinstance(b, bool):
        return a is b
    if isinstance(a, int) and isinstance(b, int):
        return a == b
    if isinstance(a, str) or isinstance(b, str):
        return a == b
    return a == b or (lua_to_long(a) == lua_to_long(b) and not isinstance(a, str) and not isinstance(b, str))


def lua_run(vm, source, budget):
    """Mirror of Lua.run(VirtualMachine, byte[], int)."""
    try:
        src = source.decode("utf-8") if isinstance(source, (bytes, bytearray)) else source
        session = vm.lua_session
        if session is None:
            session = {"stmts": lua_parse(src), "globals": lua_globals(vm)}
            vm.lua_session = session
        ev = LuaEvaluator(vm, budget)
        try:
            ev.exec_block(session["stmts"], session["globals"])
        except LuaSuspend:
            pass
        except (LuaReturn, LuaBreak):
            pass
        if not ev.suspended:
            vm.lua_session = None
            vm.state = "HALTED"
            return "HALTED"
        return "RUNNING"
    except LuaError:
        vm.lua_session = None
        vm.state, vm.error = "ERROR", "BAD_PROGRAM"
        return "ERROR"
    except Exception:
        vm.lua_session = None
        vm.state, vm.error = "ERROR", "BAD_PROGRAM"
        return "ERROR"


def lua_globals(vm):
    g = LuaEnv()

    def builtin(f):
        return f

    def _print(ev, args):
        vm.terminal.append("\t".join(lua_str(a) for a in args) + "\n")
        return None

    comp = LuaEnv()

    def _pixel(ev, a):
        vm.fb.set(lua_to_long(a[0]) if len(a) > 0 else 0, lua_to_long(a[1]) if len(a) > 1 else 0, lua_to_long(a[2]) if len(a) > 2 else 0)

    def _fill(ev, a):
        vm.fb.fill_rect(*[lua_to_long(x) for x in (a + [0] * 5)[:5]])

    def _clear(ev, a):
        vm.fb.clear()

    def _setmode(ev, a):
        vm.fb.set_mode(Framebuffer.MONO if lua_to_long(a[0] if a else 0) == 0 else Framebuffer.COLOR)

    def _getkey(ev, a):
        return vm.input.poll_typed() if vm.input else -1

    def _keydown(ev, a):
        return 1 if (vm.input and vm.input.is_held(lua_to_long(a[0] if a else 0))) else 0

    def _tick(ev, a):
        return vm.tick_counter

    def _rand(ev, a):
        return 42

    def _disk_read(ev, a):
        off = lua_to_long(a[0] if a else 0)
        ln = lua_to_long(a[1] if len(a) > 1 else 0)
        return bytes_to_long(vm.disk["read"](off, ln)) if vm.disk else 0

    def _disk_write(ev, a):
        if vm.disk:
            vm.disk["write"](lua_to_long(a[0] if a else 0), long_to_bytes(lua_to_long(a[1] if len(a) > 1 else 0)))

    def _send(ev, a):
        if vm.net:
            return 1 if vm.net["send"](lua_to_long(a[0] if a else 0), long_to_bytes(lua_to_long(a[1] if len(a) > 1 else 0))) else 0
        return 0

    def _recv(ev, a):
        if vm.net:
            d = vm.net["recv"](lua_to_long(a[0] if a else 0))
            if d is not None:
                return bytes_to_long(d)
        return 0

    g.declare("print", builtin(_print))
    comp.declare("pixel", _pixel)
    comp.declare("fill", _fill)
    comp.declare("clear", _clear)
    comp.declare("setmode", _setmode)
    comp.declare("getkey", _getkey)
    comp.declare("keydown", _keydown)
    comp.declare("tick", _tick)
    comp.declare("rand", _rand)
    comp.declare("disk_read", _disk_read)
    comp.declare("disk_write", _disk_write)
    comp.declare("send", _send)
    comp.declare("recv", _recv)
    g.declare("comp", comp)
    return g


# ===================================================================== tests
def mk_cfg(mb, cpus=(), rams=(), storages=(), gpus=(), expansions=(), fans=(), drives=(), psu=None):
    return dict(motherboard=mb, cpus=list(cpus), rams=list(rams), storages=list(storages),
                gpus=list(gpus), expansions=list(expansions), fans=list(fans), drives=list(drives), psu=psu)


def t_registry():
    mk1, mk2 = get("createlitho:motherboard_mk1"), get("createlitho:motherboard_mk2")
    adv = get("createlitho:advanced_server_motherboard")
    srv_mb = get("createlitho:server_motherboard")
    check("cpusFor(mk1)", [c.id for c in cpus_for(mk1)] == ["createlitho:cpu_8088", "createlitho:cpu_8086"])
    check("cpusFor(mk2) includes GEN2+GEN3", {"createlitho:cpu_386", "createlitho:cpu_486",
          "createlitho:cpu_pentium", "createlitho:cpu_pentium_pro"} == {c.id for c in cpus_for(mk2)})
    check("server_mb takes 2 consumer cpus (SOCKET_B)", {c.id for c in cpus_for(srv_mb)} == {c.id for c in cpus_for(mk2)})
    check("advanced board takes server cpus", {c.id for c in cpus_for(adv)} == {"createlitho:cpu_xeon", "createlitho:cpu_epyc"})
    check("mk3 has 8 ram slots + 2 gpu slots", mk2.ram_slots == 4 and get("createlitho:motherboard_mk3").ram_slots == 8
          and get("createlitho:motherboard_mk3").gpu_slots == 2)
    check("advanced board 16 slots", adv.ram_slots == 16 and adv.cpu_sockets == 2)


def t_specs_ok_build():
    s = specs_compute(mk_cfg(get("createlitho:motherboard_mk2"),
                             cpus=[get("createlitho:cpu_486")],
                             rams=[get("createlitho:ram_1024k"), get("createlitho:ram_1024k")],
                             storages=[get("createlitho:hdd_20480k")],
                             gpus=[get("createlitho:gpu_vga")],
                             fans=[get("createlitho:cooler_socket_b")],
                             psu=get("createlitho:psu_300w")))
    check("ram sums modules", s.ram_kb == 2048, s.ram_kb)
    check("storage sums drives", s.storage_kb == 20480, s.storage_kb)
    check("colour from VGA gpu", s.color_supported)
    check("GEN2 is NOT rust capable (hard constraint)", s.rust_capable is False)
    check("lua capable with any cpu", s.lua_capable)
    check("no errors on sane build", not s.errors, s.errors)
    check("runnable", not fatal(s))
    # power draw: cpu18 + ram2*2 + hdd4 + gpu12 + psu8 + cooler4 = 50
    check("power draw sums parts", s.power_draw_w == 18 + 4 + 4 + 12 + 8 + 4, s.power_draw_w)
    check("under budget", s.power_draw_w <= s.power_budget_w)


def t_specs_rust_only_gen1():
    gen1 = specs_compute(mk_cfg(get("createlitho:motherboard_mk1"), cpus=[get("createlitho:cpu_8086")],
                                rams=[get("createlitho:ram_256k")], psu=get("createlitho:psu_150w")))
    check("GEN1 rust capable", gen1.rust_capable)
    mixed = specs_compute(mk_cfg(get("createlitho:motherboard_mk3"), cpus=[get("createlitho:cpu_pentium_pro")],
                                 rams=[get("createlitho:ram_16384k")], psu=get("createlitho:psu_500w")))
    check("GEN3 not rust capable", not mixed.rust_capable)
    dual = specs_compute(mk_cfg(get("createlitho:advanced_server_motherboard"),
                                cpus=[get("createlitho:cpu_xeon"), get("createlitho:cpu_epyc")],
                                rams=[get("createlitho:ram_16384k")] * 8,
                                fans=[get("createlitho:server_cooler_flat_2"), get("createlitho:server_cooler_flat_3")],
                                psu=get("createlitho:psu_server_1200w")))
    check("SERVER gen not rust capable", not dual.rust_capable)
    check("dual server build passes cooling", not dual.overheated and not dual.throttled, (dual.heat_w, dual.cooling_w))
    check("dual server compute units", dual.compute_units == 40 + 64 + 0, dual.compute_units)


def t_specs_errors():
    mb2 = get("createlitho:motherboard_mk2")
    # wrong socket
    s = specs_compute(mk_cfg(mb2, cpus=[get("createlitho:cpu_8086")], rams=[get("createlitho:ram_256k")],
                             psu=get("createlitho:psu_150w")))
    check("socket mismatch detected", any(e.startswith("cpu_socket_mismatch") for e in s.errors))
    # too many cpus on dual-socket server board (2 max)
    s = specs_compute(mk_cfg(get("createlitho:server_motherboard"),
                             cpus=[get("createlitho:cpu_pentium"), get("createlitho:cpu_pentium_pro"), get("createlitho:cpu_486")],
                             rams=[get("createlitho:ram_1024k")], psu=get("createlitho:psu_server_1200w")))
    check("too_many_cpus", "too_many_cpus" in s.errors)
    # too many ram
    s = specs_compute(mk_cfg(mb2, cpus=[get("createlitho:cpu_486")],
                             rams=[get("createlitho:ram_1024k")] * 5, psu=get("createlitho:psu_300w")))
    check("too_many_ram", "too_many_ram" in s.errors)
    # ram too large per slot (mk2 max 4096k)
    s = specs_compute(mk_cfg(mb2, cpus=[get("createlitho:cpu_486")],
                             rams=[get("createlitho:ram_16384k")], psu=get("createlitho:psu_300w")))
    check("ram_too_large", any(e.startswith("ram_too_large") for e in s.errors))
    # insufficient power: server-class draw on a small 150 W PSU
    s = specs_compute(mk_cfg(get("createlitho:server_motherboard"),
                             cpus=[get("createlitho:cpu_pentium_pro"), get("createlitho:cpu_pentium_pro")],
                             rams=[get("createlitho:ram_16384k")] * 8,
                             storages=[get("createlitho:hdd_81920k"), get("createlitho:ssd_327680k")],
                             gpus=[get("createlitho:gpu_server")],
                             fans=[get("createlitho:cooler_socket_b")],
                             drives=[get("createlitho:disk_drive_525"), get("createlitho:disk_drive_35")],
                             psu=get("createlitho:psu_150w")))
    check("insufficient_power", "insufficient_power" in s.errors and fatal(s), s.errors)
    # the same build fits comfortably on a 500 W server PSU
    bigger = specs_compute(mk_cfg(
        get("createlitho:server_motherboard"),
        cpus=[get("createlitho:cpu_pentium_pro"), get("createlitho:cpu_pentium_pro")],
        rams=[get("createlitho:ram_16384k")] * 8,
        storages=[get("createlitho:hdd_81920k"), get("createlitho:ssd_327680k")],
        gpus=[get("createlitho:gpu_server")],
        fans=[get("createlitho:cooler_socket_b")],
        drives=[get("createlitho:disk_drive_525"), get("createlitho:disk_drive_35")],
        psu=get("createlitho:psu_500w")))
    check("same build fits a 500 W server PSU", "insufficient_power" not in bigger.errors, bigger.errors)
    # overheating: pentium_pro heat40 without cooler > base 8
    s = specs_compute(mk_cfg(mb2, cpus=[get("createlitho:cpu_pentium_pro")],
                             rams=[get("createlitho:ram_1024k")], psu=get("createlitho:psu_300w")))
    check("overheating without cooler", s.overheated and fatal(s))
    # throttling: heat 15 vs cooler 30 -> 15 > 22.5? no -> fine; use 486 (15) with socket_a cooler 15+8=23 -> no; try pentium30 + cooler_b30+8=38: 30 > 28.5 -> throttle
    s = specs_compute(mk_cfg(mb2, cpus=[get("createlitho:cpu_pentium")],
                             rams=[get("createlitho:ram_1024k")], fans=[get("createlitho:cooler_socket_b")],
                             psu=get("createlitho:psu_300w")))
    check("thermal throttling band", s.throttled and not s.overheated and not fatal(s), (s.heat_w, s.cooling_w))


def t_vm_bytecode():
    vm = VM()
    specs = specs_compute(mk_cfg(get("createlitho:motherboard_mk1"), cpus=[get("createlitho:cpu_8086")],
                                 rams=[get("createlitho:ram_256k")], psu=get("createlitho:psu_150w")))
    fb, inp = Framebuffer(), InputState()
    # print "Hi" then HALT: LOADI r0,'H'; SYS_PRINT; LOADI r0,'i'; SYS_PRINT; SYS_HALT
    code = flat(ins(1, 0, 0, ord('H')), ins(24, 0, 3, 0), ins(1, 0, 0, ord('i')), ins(24, 0, 3, 0), ins(24, 0, 0, 0))
    ok = vm.load(("BYTECODE", code), specs, specs.ram_kb, fb, inp, None, None)
    check("bytecode loads on GEN1", ok and vm.state == "RUNNING")
    st = vm.tick(1000)
    check("bytecode halts", st == "HALTED", st)
    check("terminal has Hi", "".join(vm.terminal) == "Hi", repr("".join(vm.terminal)))

    # budget: an infinite loop only advances `budget` instructions per tick
    # convention: code is loaded at address 0; data lives at >= 0x1000 so it never overlaps
    code = flat(ins(1, 0, 0, 1),                      # r0 = 1
                ins(1, 1, 0x10, 0x00),                # r1 = 0x1000 (counter address)
                ins(22, 2, 1, 0),                     # r2 = mem[r1]
                ins(3, 2, 0, 0),                      # r2 += r0
                ins(23, 1, 2, 0),                     # mem[r1] = r2
                ins(14, 0, 0x00, 8))                  # JMP 8 (loop start)
    vm.load(("BYTECODE", code), specs, specs.ram_kb, fb, inp, None, None)
    for _ in range(10):
        st = vm.tick(5)
        assert st == "RUNNING"
    val = vm.get32(0x1000)
    check("budgeted loop advances ~10*5 ops (counter ~12)", 10 <= val <= 14, val)

    # memory fault: LD from a negative address (0xFFFF loads as short -1)
    code = flat(ins(1, 1, 0xFF, 0xFF), ins(22, 0, 1, 0))
    vm.load(("BYTECODE", code), specs, specs.ram_kb, fb, inp, None, None)
    st = vm.tick(100)
    check("memory fault detected", st == "ERROR" and vm.error == "MEMORY_FAULT", (st, vm.error))

    # div by zero is safe (0)
    code = flat(ins(1, 0, 0, 7), ins(1, 1, 0, 0), ins(6, 0, 1, 0), ins(24, 0, 3, 0), ins(24, 0, 0, 0))
    vm.load(("BYTECODE", code), specs, specs.ram_kb, fb, inp, None, None)
    vm.tick(100)
    check("divide by zero yields 0 and halts", "".join(vm.terminal) == chr(0), repr("".join(vm.terminal)))


def t_vm_rust_gate():
    # BYTECODE on GEN2 -> RUST_UNSUPPORTED; LUA on GEN2 -> fine. THE critical constraint.
    mb2 = get("createlitho:motherboard_mk2")
    gen2 = specs_compute(mk_cfg(mb2, cpus=[get("createlitho:cpu_486")], rams=[get("createlitho:ram_1024k")],
                                psu=get("createlitho:psu_300w")))
    vm = VM()
    ok = vm.load(("BYTECODE", flat(ins(24, 0, 0, 0))), gen2, gen2.ram_kb, Framebuffer(), InputState(), None, None)
    check("BYTECODE rejected on GEN2", not ok and vm.error == "RUST_UNSUPPORTED", vm.error)
    ok = vm.load(("LUA", b"print('x')"), gen2, gen2.ram_kb, Framebuffer(), InputState(), None, None)
    check("LUA accepted on GEN2", ok)
    check("lua program halts", vm.tick(10000) == "HALTED")
    gen1 = specs_compute(mk_cfg(get("createlitho:motherboard_mk1"), cpus=[get("createlitho:cpu_8088")],
                                rams=[get("createlitho:ram_256k")], psu=get("createlitho:psu_150w")))
    vm2 = VM()
    ok = vm2.load(("BYTECODE", flat(ins(24, 0, 0, 0))), gen1, gen1.ram_kb, Framebuffer(), InputState(), None, None)
    check("BYTECODE accepted on GEN1", ok and vm2.tick(10) == "HALTED")
    # no cpu
    specs_nocpu = specs_compute(mk_cfg(mb2, rams=[get("createlitho:ram_1024k")], psu=get("createlitho:psu_300w")))
    vm3 = VM()
    ok = vm3.load(("LUA", b"print(1)"), specs_nocpu, 1024, Framebuffer(), InputState(), None, None)
    check("no cpu -> NO_CPU", not ok and vm3.error == "NO_CPU")


def t_vm_pixels_disk():
    mb1 = get("createlitho:motherboard_mk1")
    specs = specs_compute(mk_cfg(mb1, cpus=[get("createlitho:cpu_8086")], rams=[get("createlitho:ram_256k")],
                                 psu=get("createlitho:psu_150w")))
    fb = Framebuffer()
    # fill rect (5,5,10,10) index 15 then pixel at 0,0 index 3; SETMODE COLOR then clear
    code = flat(
        ins(1, 0, 0, 5), ins(1, 1, 0, 5), ins(1, 2, 0, 10), ins(1, 3, 0, 10), ins(1, 4, 0, 15),
        ins(24, 0, 2, 0),
        ins(1, 0, 0, 0), ins(1, 1, 0, 0), ins(1, 2, 0, 3), ins(24, 0, 1, 0),
        ins(24, 0, 0, 0))
    vm = VM()
    vm.load(("BYTECODE", code), specs, specs.ram_kb, fb, InputState(), None, None)
    st = vm.tick(1000)
    check("pixel syscalls run", st == "HALTED" and fb.get(5, 5) == 15 and fb.get(0, 0) == 3, (st, fb.get(5, 5)))

    disk = {"read": lambda off, ln: [7] * ln, "write": lambda off, d: None}
    written = {}

    def w(off, d):
        written[off] = d
    disk["write"] = w
    code = flat(
        # write 3 bytes from address 100 to disk offset 0: LOADI mem pattern first
        ins(1, 2, 0, 0x01),                 # r2 = 1
        ins(1, 0, 0, 100),                  # r0 = 100 (src)
        ins(22, 3, 0, 0),                   # r3 = mem[100] (0)
        ins(3, 3, 2, 0),                    # r3 += 1 -> 1
        ins(23, 0, 3, 0),                   # mem[100] = 1
        ins(1, 1, 0, 0), ins(1, 2, 0, 3),   # offset 0 len 3
        ins(24, 0, 7, 0),                   # DISK_WRITE r0=100 r1=0 r2=3
        ins(24, 0, 0, 0))
    vm2 = VM()
    mem_size = max(1024, specs.ram_kb * 1024)
    vm2.load(("BYTECODE", code), specs, specs.ram_kb, Framebuffer(), InputState(), disk, None)
    vm2.tick(1000)
    check("disk write syscall", written.get(0) == [1, 0, 0], written.get(0))


def t_lua_programs():
    mb2 = get("createlitho:motherboard_mk2")
    specs = specs_compute(mk_cfg(mb2, cpus=[get("createlitho:cpu_486")], rams=[get("createlitho:ram_1024k")],
                                 psu=get("createlitho:psu_300w")))
    fb, inp, vm = Framebuffer(), InputState(), VM()
    src = (
        "-- demo: draw a bar, respond to keys, use a function\n"
        "local W = 320\n"
        "function bar(x, w, c)\n"
        "  comp.fill(x, 100, w, 10, c)\n"
        "  return w\n"
        "end\n"
        "comp.clear()\n"
        "local n = bar(10, 20, 8)\n"
        "if n == 20 then\n"
        "  print('bar ok')\n"
        "elseif n > 20 then\n"
        "  print('too wide')\n"
        "else\n"
        "  print('too narrow')\n"
        "end\n"
        "local k = -1\n"
        "for i = 1, 3 do\n"
        "  k = comp.getkey()\n"
        "  if k >= 0 then break end\n"
        "end\n"
        "if k < 0 then print('no key') else print('key '..k) end\n"
        "print('ticks: '..comp.tick())\n"
    )
    inp.key_down(ord("A"))  # 65
    vm.load(("LUA", src.encode()), specs, specs.ram_kb, fb, inp, None, None)
    st = vm.tick(100000)
    check("lua program halts", st == "HALTED", st)
    out = "".join(vm.terminal)
    check("lua function/elseif/for/break/concat", out == "bar ok\nkey 65\nticks: 1\n", repr(out))

    # budget suspension: a long-running loop suspends mid-loop, resumes next tick and globals persist
    vm2 = VM()
    vm2.load(("LUA", b"while x < 1000 do x = x + 1 end\nprint('done '..x)\n"),
             specs, specs.ram_kb, Framebuffer(), InputState(), None, None)
    states = [vm2.tick(50) for _ in range(200)]
    check("long loop suspends across ticks", states[0] == "RUNNING" and "HALTED" in states, states[:5])
    check("exactly one completion line", "".join(vm2.terminal) == "done 1000\n", repr("".join(vm2.terminal)))
    mid = vm2.lua_session
    check("counter persisted mid-run", mid is not None or states.index("HALTED") > 5)

    # truly infinite loop never finishes and stays under budget ops
    vm3 = VM()
    vm3.load(("LUA", b"while true do x = x + 1 end"), specs, specs.ram_kb, Framebuffer(), InputState(), None, None)
    sts = {vm3.tick(500) for _ in range(25)}
    check("infinite loop stays RUNNING forever", sts == {"RUNNING"}, sts)
    xv = lua_to_long(vm3.lua_session["globals"].get("x"))
    check("global x kept advancing under budget", 100 <= xv <= 12500, xv)

    # comp.* pixel + setmode
    vm4 = VM()
    fb4 = Framebuffer()
    src4 = "comp.setmode(1)\ncomp.fill(0, 0, 320, 240, 127)\ncomp.pixel(10, 10, 5)\n"
    vm4.load(("LUA", src4.encode()), specs, specs.ram_kb, fb4, InputState(), None, None)
    vm4.tick(100000)
    check("lua setmode COLOR", fb4.mode == Framebuffer.COLOR)
    check("lua fill clamped to 127", fb4.get(0, 0) == 127 and fb4.get(10, 10) == 5, (fb4.get(0, 0), fb4.get(10, 10)))

    # syntax error -> ERROR/BAD_PROGRAM, not crash
    vm5 = VM()
    st5 = None
    vm5.load(("LUA", b"if x then"), specs, specs.ram_kb, Framebuffer(), InputState(), None, None)
    st5 = vm5.tick(1000)
    check("lua syntax error -> ERROR", st5 == "ERROR" and vm5.error == "BAD_PROGRAM", (st5, vm5.error))


def t_serialization():
    for t, req, name, data in (("BYTECODE", 1, "hello", bytes(flat(ins(25, 0, 0, 0)))),
                               ("LUA", 0, "demo", b"print('x')")):
        b = program_image_to_bytes(t, req, name, data)
        t2, req2, name2, data2 = program_image_from_bytes(b)
        check(f"program image round-trip {t}", (t2, req2, name2, data2) == (t, req, name, data))
    title, data = "installer 5.25", b"system files"
    blob = floppy_to_bytes(title, data)
    t2, d2 = floppy_from_bytes(blob)
    check("floppy round-trip", t2 == "installer 5.25" and d2 == b"system files", (t2, d2))
    check("floppy empty -> blank", floppy_from_bytes(b"") == ("blank", b""))
    # truncated payload tolerated
    b = floppy_to_bytes("trunc", b"abcdefgh")
    t3, d3 = floppy_from_bytes(b[:-4])
    check("floppy truncated payload tolerated", t3 == "trunc" and d3 == b"abcd", (t3, d3))


def t_framebuffer_input():
    fb = Framebuffer()
    fb.set(-1, 0, 5)
    fb.set(0, -1, 5)
    fb.set(320, 0, 5)
    fb.set(0, 240, 5)
    check("fb out-of-bounds no-op", fb.get(0, 0) == 0)
    fb.set(0, 0, 200)
    check("mono clamps to 15", fb.get(0, 0) == 15, fb.get(0, 0))
    fb.set_mode(Framebuffer.COLOR)
    check("mode switch clears", fb.get(0, 0) == 0)
    fb.set(0, 0, 300)
    check("color clamps to 127", fb.get(0, 0) == 127)
    fb.fill_rect(-5, -5, 20, 20, 7)
    check("fill rect clamps region", fb.get(0, 0) == 7 and fb.get(15, 15) == 0)

    inp = InputState()
    for c in "abc":
        inp.key_down(ord(c))
    got = [inp.poll_typed() for _ in range(4)]
    check("input FIFO + drain", got == [ord("a"), ord("b"), ord("c"), -1], got)
    inp.key_down(9)
    check("is_held", inp.is_held(9) and not inp.is_held(8))
    too = [InputState() for _ in range(1)]
    big = InputState()
    for i in range(300):
        big.key_down(i)
    check("typed queue capped at 256", len(big.typed) == 256, len(big.typed))


def t_perf():
    """Rough host-side cost probe of the budgeted execution model (Python mirror, conservative)."""
    mb1 = get("createlitho:motherboard_mk1")
    specs = specs_compute(mk_cfg(mb1, cpus=[get("createlitho:cpu_8086")], rams=[get("createlitho:ram_256k")],
                                 psu=get("createlitho:psu_150w")))
    code = flat(ins(1, 0, 0, 1), ins(14, 0, 0x00, 0))  # LOADI r0,1 ; JMP 0
    vms = []
    for _ in range(200):  # simulate 200 active computers
        vm = VM()
        vm.load(("BYTECODE", code), specs, specs.ram_kb, Framebuffer(), InputState(), None, None)
        vms.append(vm)
    t0 = time.perf_counter()
    for _tick in range(20):  # 20 game ticks
        for vm in vms:
            vm.tick(200)  # 200-instruction budget per tick
    dt = time.perf_counter() - t0
    per_vm_per_tick_us = dt / (200 * 20) * 1e6
    # 500 computers * 20 ticks/s = 10k VM-ticks/s; mirror is slower than Java, so use it as upper bound
    est_ms_per_game_tick_java_free = per_vm_per_tick_us * 500 / 1000
    print(f"perf probe: {per_vm_per_tick_us:.1f} us per VM-tick (python mirror, 200 ins) "
          f"-> ~{est_ms_per_game_tick_java_free:.1f} ms per game tick for 500 PCs in PYTHON terms")
    check("budget model keeps per-VM cost tiny & constant", per_vm_per_tick_us < 2500, per_vm_per_tick_us)


def main():
    t_registry()
    t_specs_ok_build()
    t_specs_rust_only_gen1()
    t_specs_errors()
    t_vm_bytecode()
    t_vm_rust_gate()
    t_vm_pixels_disk()
    t_lua_programs()
    t_serialization()
    t_framebuffer_input()
    t_perf()
    print(f"\n{len(PASS)} passed, {len(FAIL)} failed")
    if FAIL:
        for f in FAIL:
            print("  FAIL:", f)
        sys.exit(1)


if __name__ == "__main__":
    main()
