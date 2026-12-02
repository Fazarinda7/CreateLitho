# Part 2 of the v0.2 textures - executed by gen_textures_v2.py (shares its namespace).
GREEN = (40, 130, 60)
GREEN_D = (30, 100, 48)
BLUE = (40, 70, 160)
TRACE_G = (190, 170, 90)
TRACE_B = (200, 200, 210)


# ============================================================================ boards & parts
def strip_board(base, y0, y1, fingers=True, notch=None, x0=1, x1=14):
    c = Canvas()
    c.rect(x0, y0, x1, y1, rgba(base))
    hline(c, x0, x1, y0, rgba(shade(base, 1.2)))
    if fingers:
        for x in range(x0 + 1, x1, 1):
            if notch and x == notch:
                c.set(x, y1, (0, 0, 0, 0))
                continue
            c.set(x, y1, GOLD if x % 2 else (200, 160, 60, 255))
    return c


def module_pcb():
    c = strip_board(GREEN, 5, 10)
    for x in range(3, 13, 3):
        hline(c, x, x + 1, 7, rgba(TRACE_G))
    c.set(1, 6, (40, 40, 40, 0))
    c.outline(factor=0.55)
    return c


def dimm_pcb():
    c = strip_board(BLUE, 4, 10, notch=9)
    for x in range(2, 14, 3):
        hline(c, x, x + 1, 6, rgba(TRACE_B))
        hline(c, x + 1, x + 2, 8, rgba(TRACE_B))
    c.outline(factor=0.55)
    return c


save(module_pcb(), ITEM, "module_pcb")
save(dimm_pcb(), ITEM, "dimm_pcb")


def card_bracket():
    c = Canvas()
    c.rect(6, 1, 9, 14, (190, 195, 205, 255))
    c.rect(6, 1, 12, 2, (190, 195, 205, 255))
    c.rect(7, 4, 8, 6, (60, 60, 66, 255))
    c.rect(7, 9, 8, 11, (60, 60, 66, 255))
    vline(c, 6, 1, 14, (225, 230, 238, 255))
    c.set(11, 1, (120, 120, 128, 255))
    c.outline(factor=0.55)
    return c


def heatsink(base=(200, 205, 215)):
    c = Canvas()
    c.rect(2, 11, 13, 13, rgba(shade(base, 0.85)))
    for x in range(2, 14, 2):
        c.rect(x, 3, x, 10, rgba(base))
        c.set(x, 3, rgba(shade(base, 1.15)))
    c.outline(factor=0.55)
    return c


def graphics_cooler():
    c = Canvas()
    c.rect(1, 2, 14, 13, (60, 62, 70, 255))
    disc(c, 7.5, 7.5, 5.4, lambda x, y, d: (35, 35, 40) if d > 4.6 else
         ((90, 92, 100) if int(math.degrees(math.atan2(y - 7.5, x - 7.5)) // 45) % 2 else (130, 132, 140)), 0)
    disc(c, 7.5, 7.5, 1.6, lambda x, y, d: (200, 60, 60))
    for (x, y) in ((2, 3), (13, 3), (2, 12), (13, 12)):
        c.set(x, y, (180, 180, 185, 255))
    c.outline(factor=0.55)
    return c


save(card_bracket(), ITEM, "card_bracket")
save(heatsink(), ITEM, "heatsink")
save(graphics_cooler(), ITEM, "graphics_cooler")


# ============================================================================ memory sticks
def chip_row(c, xs, y0, y1, kind, vram=False):
    dot = (200, 140, 240, 255) if vram else (200, 200, 200, 255)
    for x in xs:
        if kind == "dip":
            c.rect(x, y0, x + 1, y1, MOLD)
            c.set(x - 1, y0, PIN)
            c.set(x + 2, y0, PIN)
            c.set(x - 1, y1, PIN)
            c.set(x + 2, y1, PIN)
        elif kind == "soj":
            c.rect(x, y0, x + 2, y1, MOLD)
            c.set(x, y0, (72, 72, 80, 255))
        elif kind == "tsop":
            c.rect(x, y0, x + 1, y1, (36, 36, 42, 255))
            c.set(x, y0 - 1, PIN)
            c.set(x + 1, y0 - 1, PIN)
        elif kind == "stacked":
            c.rect(x, y0, x + 1, y1, (36, 36, 42, 255))
            c.rect(x, y0, x + 1, y0, (90, 90, 98, 255))
            c.set(x + 2, y0 + 1, (26, 26, 30, 255))
        elif kind == "bga":
            c.rect(x, y0, x + 1, y1, MOLD)
            c.set(x, y0, (80, 80, 88, 255))
        c.set(x, y0 + 1 if kind != "bga" else y0 + 1, dot) if kind == "dip" else None


def stick(base, y0, y1, kind, count, notch=None, extra=None, partial=False):
    c = strip_board(base, y0, y1, notch=notch)
    xs = [2 + i * (12 // count) for i in range(count)]
    if partial:
        xs = xs[:max(1, count // 2)]
    chip_row(c, xs, y0 + 1, y1 - 2, kind)
    if extra:
        extra(c)
    c.outline(factor=0.55)
    return c


def expansion_board(partial=False):
    c = Canvas()
    c.rect(1, 2, 14, 12, rgba(GREEN))
    hline(c, 1, 14, 2, rgba(shade(GREEN, 1.2)))
    for x in range(3, 14):
        c.set(x, 13, GOLD if x % 2 else (200, 160, 60, 255))
    rows = [(3, 5), (7, 9)]
    for ri, (y0, y1) in enumerate(rows):
        for i, x in enumerate(range(3, 14, 3)):
            if partial and (ri == 1 or i > 1):
                continue
            c.rect(x, y0, x + 1, y1, MOLD)
            c.set(x, y0, (70, 70, 78, 255))
    c.rect(1, 10, 3, 11, (60, 60, 66, 255))
    hline(c, 4, 13, 11, rgba(TRACE_G))
    c.outline(factor=0.55)
    return c


save(expansion_board(), ITEM, "memory_expansion_board")
save(expansion_board(True), ITEM, "incomplete_memory_expansion_board")
STICK_ART = {
    "simm_30pin_module": dict(base=GREEN, y0=5, y1=10, kind="soj", count=4),
    "simm_72pin_module": dict(base=GREEN, y0=4, y1=11, kind="tsop", count=4, notch=8),
    "dimm_module": dict(base=GREEN_D, y0=4, y1=11, kind="stacked", count=4, notch=6),
    "ddr_module": dict(base=(35, 95, 55), y0=4, y1=11, kind="bga", count=4, notch=9),
}
for sid, kw in STICK_ART.items():
    save(stick(**kw), ITEM, sid)
    save(stick(partial=True, **kw), ITEM, "incomplete_" + sid)


# ============================================================================ graphics cards
def card(base, comps, bracket=True, connector=None, partial=False, dark_edge=False):
    c = Canvas()
    c.rect(2, 2, 15, 11, rgba(base))
    hline(c, 2, 15, 2, rgba(shade(base, 1.2)))
    for x in range(5, 14):                        # edge connector
        c.set(x, 12, GOLD if x % 2 else (200, 160, 60, 255))
    if bracket:
        c.rect(0, 1, 1, 13, (190, 195, 205, 255))
        vline(c, 0, 1, 13, (225, 230, 238, 255))
        c.set(1, 0, (190, 195, 205, 255))
        if connector:
            c.rect(0, 4, 1, 7, rgba(connector))
    for i, f in enumerate(comps):
        if partial and i % 2 == 1:
            continue
        f(c)
    c.outline(factor=0.55)
    return c


def r(x0, y0, x1, y1, col):
    return lambda c: c.rect(x0, y0, x1, y1, rgba(col) if len(col) == 3 else col)


def dips_grid(x0, y0, nx, ny, dx=2, dy=4, h=2):
    def f(c):
        for j in range(ny):
            for i in range(nx):
                c.rect(x0 + i * dx, y0 + j * dy, x0 + i * dx, y0 + j * dy + h, MOLD)
    return f


CARD_ART = {
    "mono_text_adapter": (GREEN, [r(3, 3, 5, 10, MOLD), r(3, 3, 5, 3, (70, 70, 78)), dips_grid(7, 3, 4, 2),
                                  r(14, 3, 14, 4, (200, 205, 215)), r(13, 9, 14, 10, (70, 120, 200))], (60, 60, 66)),
    "mono_graphics_adapter": (GREEN, [r(3, 3, 5, 10, MOLD), r(3, 3, 5, 3, (70, 70, 78)), r(7, 3, 9, 5, MOLD),
                                      r(7, 7, 9, 9, MOLD), dips_grid(11, 3, 2, 2), r(13, 10, 14, 10, (215, 190, 140))],
                              (60, 60, 66)),
    "colour_graphics_adapter": (BLUE, [r(4, 4, 7, 7, MOLD), r(5, 5, 6, 6, (120, 200, 140)), r(9, 3, 10, 6, (36, 36, 42)),
                                       r(12, 3, 13, 6, (36, 36, 42)), r(9, 8, 10, 9, (70, 120, 200)),
                                       r(4, 9, 7, 10, (200, 205, 215)), r(12, 8, 14, 10, (215, 190, 140))], (60, 90, 200)),
    "accelerated_colour_card": (BLUE, [r(3, 3, 8, 9, (200, 205, 215)), r(3, 3, 8, 3, (235, 240, 250)),
                                       lambda c: [vline(c, x, 4, 9, (150, 155, 165, 255)) for x in range(4, 8, 2)],
                                       r(10, 3, 11, 6, (36, 36, 42)), r(13, 3, 14, 6, (36, 36, 42)),
                                       r(10, 8, 11, 10, (70, 120, 200)), r(13, 8, 14, 10, (215, 190, 140))], (60, 90, 200)),
    "graphics_card_3d": ((30, 40, 60), [r(3, 3, 10, 10, (60, 62, 70)),
                                        lambda c: disc(c, 6.5, 6.5, 3.2, lambda x, y, d: (35, 35, 40) if d > 2.6 else
                                                       ((110, 112, 120) if (x + y) % 2 else (150, 152, 160))),
                                        lambda c: disc(c, 6.5, 6.5, 0.9, lambda x, y, d: (220, 60, 60)),
                                        r(12, 3, 13, 4, MOLD), r(12, 6, 13, 7, MOLD), r(12, 9, 13, 10, MOLD),
                                        r(14, 3, 14, 10, (200, 60, 60))], (60, 90, 200)),
}
for cid, (base, comps, conn) in CARD_ART.items():
    save(card(base, comps, connector=conn), ITEM, cid)
    save(card(base, comps, connector=conn, partial=True), ITEM, "incomplete_" + cid)


# ============================================================================ hard drives
def platter(colf, hub=(170, 172, 180), hole=1.2):
    c = Canvas()
    disc(c, 7.5, 7.5, 7.0, colf, hole)
    disc(c, 7.5, 7.5, 2.2, lambda x, y, d: hub, hole)
    c.outline(factor=0.55)
    return c


def shine(base, k=0.6):
    return lambda x, y, d: mix(base, (255, 255, 255), max(0.0, k * (1 - abs((x - y)) / 4)) if d > 2.2 else 0)


save(platter(lambda x, y, d: shade((150, 152, 160), 0.9 + 0.1 * ((x * 7 + y * 3) % 3))), ITEM, "metal_platter_blank")
save(platter(shine((185, 190, 200), 0.7)), ITEM, "polished_metal_platter")
save(platter(lambda x, y, d: mix((130, 65, 40), (175, 95, 55), max(0, 1 - abs(x - y) / 6))), ITEM, "oxide_platter")
save(platter(lambda x, y, d: mix((200, 225, 225), (240, 250, 250), max(0, 1 - abs(x - y) / 5)), hub=(150, 170, 175)), ITEM,
     "glass_platter_blank")
save(platter(shine((210, 235, 240), 0.8), hub=(150, 170, 175)), ITEM, "polished_glass_platter")
save(animated(lambda t: platter(lambda x, y, d: mix(mix((170, 175, 190), irid(x, y, t, sat=0.45, scale=0.05), 0.35),
                                                    (255, 255, 255), max(0.0, 0.8 * (1 - abs(x - y) / 3))))),
     ITEM, "thin_film_platter")


def ferrite_core(wound=False):
    c = Canvas()
    col = (55, 55, 62)
    c.rect(4, 4, 11, 6, rgba(col))
    c.rect(4, 4, 6, 12, rgba(col))
    c.rect(4, 10, 11, 12, rgba(col))
    hline(c, 4, 11, 4, rgba(shade(col, 1.4)))
    c.set(11, 7, rgba(col))
    c.set(11, 9, rgba(col))
    if wound:
        for y in range(6, 11):
            c.rect(3, y, 7, y, (200, 120, 60, 255) if y % 2 else (225, 150, 85, 255))
        c.rect(1, 7, 2, 7, (200, 120, 60, 255))
        c.rect(1, 9, 2, 9, (200, 120, 60, 255))
    c.outline(factor=0.55)
    return c


save(ferrite_core(), ITEM, "ferrite_core")
save(ferrite_core(True), ITEM, "ferrite_head")
_fh = ferrite_core()
_fh.rect(3, 6, 7, 7, (200, 120, 60, 255))
save(_fh, ITEM, "incomplete_ferrite_head")


def head_arm(head=None, wire=None):
    c = Canvas()
    for i in range(11):
        x = 2 + i
        y = 12 - i
        w = max(0, 2 - i // 4)
        c.rect(x - w, y - w, x + w, y + w, (200, 175, 110, 255))
    disc(c, 3, 12, 2.2, lambda x, y, d: (160, 150, 120))
    c.set(3, 12, (60, 60, 60, 255))
    if wire:
        for i in range(3, 10):
            c.set(2 + i, 13 - i, rgba(wire))
    if head:
        c.rect(12, 1, 14, 3, rgba(head))
        c.set(12, 1, rgba(shade(head, 1.3)))
    c.outline(factor=0.55)
    return c


save(head_arm(), ITEM, "head_arm")
save(head_arm(head=(55, 55, 62), wire=(200, 120, 60)), ITEM, "ferrite_head_stack")
save(head_arm(head=(55, 55, 62)), ITEM, "incomplete_ferrite_head_stack")
save(head_arm(head=(165, 160, 170), wire=(235, 190, 70)), ITEM, "thin_film_head_stack")
save(head_arm(head=(165, 160, 170)), ITEM, "incomplete_thin_film_head_stack")


def stepper_motor():
    c = Canvas()
    c.rect(3, 3, 12, 12, (60, 62, 70, 255))
    c.rect(4, 4, 11, 11, (150, 152, 160, 255))
    disc(c, 7.5, 7.5, 2.4, lambda x, y, d: (90, 92, 100))
    c.rect(7, 7, 8, 8, (220, 222, 230, 255))
    for (x, y) in ((4, 4), (11, 4), (4, 11), (11, 11)):
        c.set(x, y, (40, 40, 44, 255))
    for i, col in enumerate(((200, 60, 60), (60, 60, 200), (60, 160, 60), (230, 230, 80))):
        c.rect(13, 5 + i * 2, 14, 5 + i * 2, rgba(col))
    c.outline(factor=0.55)
    return c


def spindle_motor():
    c = Canvas()
    disc(c, 7.5, 8.5, 6.2, lambda x, y, d: mix((110, 112, 120), (170, 172, 180), max(0, (8 - y) / 8)))
    disc(c, 7.5, 8.5, 3.2, lambda x, y, d: (195, 198, 206))
    disc(c, 7.5, 8.5, 1.2, lambda x, y, d: (80, 80, 88))
    c.rect(12, 12, 14, 13, (215, 150, 50, 255))
    c.outline(factor=0.55)
    return c


def voice_coil():
    c = Canvas()
    c.rect(2, 3, 13, 5, (150, 152, 160, 255))
    c.rect(2, 10, 13, 12, (150, 152, 160, 255))
    for y in range(6, 10):
        c.rect(4 + (9 - y) // 2, y, 11 - (9 - y) // 2, y, (205, 125, 65, 255) if y % 2 else (230, 155, 90, 255))
    c.rect(6, 7, 9, 8, (60, 40, 30, 255))
    hline(c, 2, 13, 3, (190, 192, 200, 255))
    c.outline(factor=0.55)
    return c


save(stepper_motor(), ITEM, "stepper_motor")
save(spindle_motor(), ITEM, "spindle_motor")
save(voice_coil(), ITEM, "voice_coil_actuator")


def chassis(base, big=True, contents=()):
    c = Canvas()
    x0, y0, x1, y1 = (1, 1, 14, 14) if big else (2, 2, 13, 13)
    c.rect(x0, y0, x1, y1, rgba(base))
    c.rect(x0 + 1, y0 + 1, x1 - 1, y1 - 1, rgba(shade(base, 0.8)))
    hline(c, x0, x1, y0, rgba(shade(base, 1.25)))
    for (x, y) in ((x0 + 1, y0 + 1), (x1 - 1, y0 + 1), (x0 + 1, y1 - 1), (x1 - 1, y1 - 1)):
        c.set(x, y, rgba(shade(base, 1.4)))
    for f in contents:
        f(c, x0, y0, x1, y1)
    c.outline(factor=0.55)
    return c


def put_platter(col, hub=(195, 198, 206)):
    def f(c, x0, y0, x1, y1):
        cx, cy = x0 + 5.5, y0 + 5.5
        rr = 4.6 if x1 - x0 > 11 else 4.0
        disc(c, cx, cy, rr, lambda x, y, d: mix(col, (255, 255, 255), max(0, 0.5 * (1 - abs(x - y) / 3))))
        disc(c, cx, cy, 1.3, lambda x, y, d: hub)
    return f


def put_arm(col=(200, 175, 110), act=(60, 62, 70)):
    def f(c, x0, y0, x1, y1):
        c.rect(x1 - 3, y1 - 3, x1 - 1, y1 - 1, rgba(act))
        for i in range(5):
            c.set(x1 - 3 - i, y1 - 3 - i, rgba(col))
    return f


def put_label(col=(235, 235, 230), text=(60, 60, 70)):
    def f(c, x0, y0, x1, y1):
        c.rect(x0 + 3, y0 + 3, x1 - 3, y0 + 7, rgba(col))
        hline(c, x0 + 4, x1 - 5, y0 + 4, rgba(text))
        hline(c, x0 + 4, x1 - 7, y0 + 6, rgba(shade(text, 1.5)))
    return f


def put_screws(col=(110, 110, 118)):
    def f(c, x0, y0, x1, y1):
        for (x, y) in ((x0 + 1, y0 + 1), (x1 - 1, y0 + 1), (x0 + 1, y1 - 1), (x1 - 1, y1 - 1), ((x0 + x1) // 2, y1 - 1)):
            c.set(x, y, rgba(col))
    return f


IRON_C, ALU_C = (150, 152, 160), (200, 195, 170)
save(chassis(IRON_C), ITEM, "hdd_chassis_525")
save(chassis(ALU_C, big=False), ITEM, "hdd_chassis_35")
save(plate((175, 178, 186), (215, 218, 226), rounded=False,
           pattern=lambda c: [c.set(x, y, (120, 122, 130, 255)) for (x, y) in ((3, 3), (12, 3), (3, 12), (12, 12))]),
     ITEM, "hdd_cover")
save(chassis(IRON_C, contents=[put_platter((175, 95, 55))]), ITEM, "incomplete_hda_525")
save(chassis(ALU_C, big=False, contents=[put_platter((190, 195, 210))]), ITEM, "incomplete_hda_35")
save(chassis(IRON_C, contents=[put_platter((160, 85, 50)), put_arm()]), ITEM, "unsealed_hda_525")
save(chassis(ALU_C, big=False, contents=[put_platter((180, 185, 200)), put_arm(act=(205, 125, 65))]), ITEM, "unsealed_hda_35")


def sparkle(c):
    for (x, y) in ((3, 2), (12, 3), (2, 11)):
        c.set(x, y, (255, 255, 255, 255))
    return c


save(sparkle(chassis(IRON_C, contents=[put_platter((180, 100, 60)), put_arm()])), ITEM, "clean_hda_525")
save(sparkle(chassis(ALU_C, big=False, contents=[put_platter((200, 205, 220)), put_arm(act=(205, 125, 65))])), ITEM,
     "clean_hda_35")


def hard_drive(base, big, label_col, led=None, partial=False):
    c = Canvas()
    if big:
        c.rect(1, 2, 14, 13, rgba(base))
        c.rect(1, 11, 14, 13, rgba(shade(base, 0.7)))       # green controller board seen from the side
        hline(c, 1, 14, 12, rgba(GREEN))
        hline(c, 1, 14, 2, rgba(shade(base, 1.25)))
        if not partial:
            c.rect(3, 4, 12, 8, rgba(label_col))
            hline(c, 4, 10, 5, (60, 60, 70, 255))
            hline(c, 4, 8, 7, (110, 110, 120, 255))
        if led:
            c.set(13, 10, rgba(led))
    else:
        c.rect(2, 1, 13, 14, rgba(base))
        hline(c, 2, 13, 1, rgba(shade(base, 1.25)))
        c.rect(2, 13, 13, 14, rgba(GREEN))
        if not partial:
            c.rect(4, 3, 11, 9, rgba(label_col))
            hline(c, 5, 10, 4, (40, 60, 120, 255))
            hline(c, 5, 8, 6, (110, 110, 120, 255))
            hline(c, 5, 9, 8, (110, 110, 120, 255))
        for (x, y) in ((3, 2), (12, 2), (3, 12), (12, 12), (7, 11)):
            c.set(x, y, (120, 120, 128, 255))
    if partial:
        for y in range(16):
            for x in range(8, 16):
                if c.filled(x, y):
                    c.set(x, y, rgba(shade(c.get(x, y)[:3], 0.8)))
    c.outline(factor=0.55)
    return c


save(hard_drive((120, 122, 130), True, (225, 215, 170), led=(230, 60, 40)), ITEM, "hard_drive_525")
save(hard_drive((120, 122, 130), True, (225, 215, 170), partial=True), ITEM, "incomplete_hard_drive_525")
save(hard_drive((195, 198, 206), False, (245, 245, 245)), ITEM, "hard_drive_35")
save(hard_drive((195, 198, 206), False, (245, 245, 245), partial=True), ITEM, "incomplete_hard_drive_35")


def controller_board(small=False, partial=False):
    c = Canvas()
    if small:
        c.rect(2, 3, 13, 12, rgba(GREEN))
        hline(c, 2, 13, 3, rgba(shade(GREEN, 1.2)))
        for x in range(3, 13):
            c.set(x, 12, PIN if x % 2 else (150, 150, 158, 255))      # 40-pin header
        comps = [lambda: c.rect(3, 5, 6, 8, MOLD), lambda: c.rect(8, 5, 11, 6, (36, 36, 42, 255)),
                 lambda: c.rect(8, 8, 9, 9, MOLD), lambda: c.rect(11, 8, 12, 9, (200, 205, 215, 255))]
    else:
        c.rect(1, 2, 14, 13, rgba(GREEN))
        hline(c, 1, 14, 2, rgba(shade(GREEN, 1.2)))
        for x in range(4, 12):
            c.set(x, 13, GOLD if x % 2 else (200, 160, 60, 255))
        comps = [lambda: c.rect(3, 4, 4, 10, MOLD), lambda: c.rect(6, 4, 7, 10, MOLD), lambda: c.rect(9, 4, 10, 8, MOLD),
                 lambda: c.rect(12, 4, 13, 6, (200, 205, 215, 255)), lambda: c.rect(12, 9, 13, 10, (70, 120, 200, 255))]
    for i, f in enumerate(comps):
        if partial and i % 2:
            continue
        f()
    c.outline(factor=0.55)
    return c


save(controller_board(), ITEM, "drive_controller_board")
save(controller_board(partial=True), ITEM, "incomplete_drive_controller_board")
save(controller_board(True), ITEM, "integrated_drive_board")
save(controller_board(True, True), ITEM, "incomplete_integrated_drive_board")


# ============================================================================ floppies
def film_roll(col, alpha=255):
    c = Canvas()
    c.rect(2, 4, 10, 12, rgba(col, alpha))
    for y in range(4, 13):
        c.set(2, y, rgba(shade(col, 1.2), alpha))
    disc(c, 11, 8, 3.6, lambda x, y, d: shade(col, 0.85 + 0.1 * ((int(d * 2)) % 2)))
    disc(c, 11, 8, 1.2, lambda x, y, d: (210, 200, 180))
    c.outline(factor=0.6)
    return c


save(film_roll((215, 225, 230), 200), ITEM, "polymer_film")
save(film_roll((110, 60, 40)), ITEM, "magnetic_film")
save(platter(lambda x, y, d: mix((105, 55, 35), (150, 85, 55), max(0, 1 - abs(x - y) / 5)), hub=(200, 200, 205), hole=1.6),
     ITEM, "floppy_cookie")


def floppy_525(jacket_only=False, partial=False):
    c = Canvas()
    c.rect(1, 1, 14, 14, (30, 30, 34, 255))
    hline(c, 1, 14, 1, (60, 60, 66, 255))
    disc(c, 7.5, 8.5, 2.3, lambda x, y, d: (30, 30, 34))
    if not jacket_only:
        disc(c, 7.5, 8.5, 2.3, lambda x, y, d: (200, 200, 205) if d > 1.3 else (30, 30, 34))
        c.rect(7, 11, 8, 14, (130, 70, 45, 255))              # head window
        if not partial:
            c.rect(2, 2, 10, 4, (235, 230, 215, 255))          # label
            hline(c, 3, 8, 3, (40, 70, 160, 255))
    else:
        disc(c, 7.5, 8.5, 1.6, lambda x, y, d: (12, 12, 14))
        c.rect(7, 11, 8, 14, (12, 12, 14, 255))
    c.set(14, 4, (0, 0, 0, 0))                                 # write-protect notch
    c.outline(factor=0.55)
    return c


def floppy_35(shell_only=False, partial=False, body=(60, 80, 140)):
    c = Canvas()
    c.rect(1, 1, 14, 14, rgba(body))
    hline(c, 1, 14, 1, rgba(shade(body, 1.3)))
    if shell_only:
        c.rect(5, 1, 10, 5, rgba(shade(body, 0.6)))
    else:
        c.rect(4, 1, 11, 5, (190, 195, 205, 255))              # metal shutter
        c.rect(7, 2, 8, 4, (60, 60, 66, 255))
        if not partial:
            c.rect(3, 8, 12, 13, (240, 240, 235, 255))          # label
            hline(c, 4, 10, 9, (200, 60, 60, 255))
            hline(c, 4, 9, 11, (120, 120, 130, 255))
    c.set(2, 13, (20, 20, 25, 255))
    c.set(13, 13, (20, 20, 25, 255))
    c.set(1, 1, (0, 0, 0, 0))
    c.outline(factor=0.55)
    return c


save(floppy_525(jacket_only=True), ITEM, "floppy_jacket")
save(floppy_525(partial=True), ITEM, "incomplete_floppy_disk_525")
save(floppy_525(), ITEM, "floppy_disk_525")
save(floppy_35(shell_only=True), ITEM, "floppy_shell")
save(floppy_35(partial=True), ITEM, "incomplete_floppy_disk_35")
save(floppy_35(), ITEM, "floppy_disk_35")


def floppy_drive(big):
    c = Canvas()
    beige = (215, 205, 180)
    if big:
        c.rect(0, 3, 15, 12, rgba(beige))
        hline(c, 0, 15, 3, rgba(shade(beige, 1.1)))
        c.rect(2, 6, 13, 7, (40, 40, 44, 255))                 # slot
        c.rect(6, 8, 9, 10, (175, 165, 140, 255))              # latch
        hline(c, 6, 9, 8, (200, 190, 165, 255))
        c.set(13, 10, (60, 200, 80, 255))
    else:
        c.rect(1, 4, 14, 11, rgba(beige))
        hline(c, 1, 14, 4, rgba(shade(beige, 1.1)))
        c.rect(3, 6, 10, 6, (40, 40, 44, 255))
        c.rect(11, 8, 13, 9, (175, 165, 140, 255))             # eject button
        c.set(3, 9, (60, 200, 80, 255))
    c.outline(factor=0.55)
    return c


save(floppy_drive(True), ITEM, "floppy_drive_525")
save(floppy_drive(False), ITEM, "floppy_drive_35")

# ============================================================================ displays
save(glass(tint=(70, 72, 80), alpha=215), ITEM, "polarizer_film")


def ccfl(lit=True):
    c = Canvas()
    for i in range(12):
        x, y = 2 + i, 13 - i
        col = (235, 245, 255) if lit else (200, 205, 215)
        c.set(x, y, rgba(col))
        c.set(x + 1, y, rgba(shade(col, 0.85)))
    c.rect(1, 13, 2, 14, (190, 120, 70, 255))
    c.rect(13, 1, 14, 2, (190, 120, 70, 255))
    c.outline(factor=0.6)
    return c


save(ccfl(), ITEM, "ccfl_lamp")
save(ccfl(False), ITEM, "incomplete_ccfl_lamp")


def backlight():
    c = Canvas()
    c.rect(1, 2, 14, 13, (190, 192, 200, 255))
    c.rect(2, 3, 13, 12, (245, 248, 255, 255))
    for y in range(3, 13, 3):
        hline(c, 2, 13, y, (225, 232, 245, 255))
    c.outline(factor=0.6)
    return c


save(backlight(), ITEM, "backlight_panel")


def screen(frame, bg, draw, frame_hi=None):
    c = Canvas()
    c.rect(1, 2, 14, 13, rgba(frame))
    hline(c, 1, 14, 2, rgba(frame_hi or shade(frame, 1.25)))
    c.rect(2, 4, 13, 11, rgba(bg))
    draw(c)
    c.outline(factor=0.55)
    return c


SEG = (40, 50, 40)


def draw_digits(c):
    for ox in (3, 8):
        for (x0, y0, x1, y1) in ((ox, 5, ox + 2, 5), (ox, 7, ox + 2, 7), (ox, 10, ox + 2, 10), (ox + 2, 5, ox + 2, 10)):
            c.rect(x0, y0, x1, y1, rgba(SEG))
    c.set(6, 10, rgba(SEG))
    c.set(12, 6, rgba(SEG))
    c.set(12, 9, rgba(SEG))


save(screen((70, 72, 80), (165, 180, 150), draw_digits), ITEM, "segment_lcd")
save(screen((70, 72, 80), (150, 165, 140), lambda c: None), ITEM, "incomplete_segment_lcd")


def mono_pic(c):
    for (x, y) in ((4, 5), (5, 5), (6, 5), (8, 5), (9, 5), (4, 7), (5, 7), (6, 7), (7, 7), (8, 7), (10, 7), (11, 7),
                   (4, 9), (5, 9), (7, 9), (8, 9), (9, 9)):
        c.set(x, y, (45, 60, 50, 255))
    c.set(11, 9, (45, 60, 50, 255))
    c.set(12, 9, (45, 60, 50, 255))


def lcd_cell(tint, grid_col, alpha=225):
    return glass(tint=tint, alpha=alpha, pattern=ito_grid(grid_col, 2))


save(lcd_cell((170, 190, 165), (130, 150, 125)), ITEM, "mono_lcd_cell")
save(lcd_cell((170, 190, 180), (140, 160, 150), 200), ITEM, "incomplete_mono_lcd_cell")
save(screen((50, 52, 58), (160, 185, 150), mono_pic), ITEM, "mono_lcd_panel")
save(screen((50, 52, 58), (130, 145, 125), lambda c: None), ITEM, "incomplete_mono_lcd_panel")
_cc = glass(tint=(200, 210, 230), alpha=225)
rgb_stripes(_cc)
save(_cc, ITEM, "colour_lcd_cell")
_cc = glass(tint=(200, 210, 230), alpha=200)
rgb_stripes(_cc, 8)
save(_cc, ITEM, "incomplete_colour_lcd_cell")


def colour_pic(c):
    for y in range(4, 12):
        for x in range(2, 14):
            if y < 8:
                col = mix((90, 150, 235), (170, 210, 250), (y - 4) / 4)
            else:
                col = (80, 170, 70) if (x + y) % 5 else (60, 140, 55)
            if y == 8 - int(1.5 * math.sin((x - 2) / 3)) and y >= 6:
                col = (70, 150, 60)
            c.set(x, y, rgba(col))
    disc(c, 11, 5.5, 1.3, lambda x, y, d: (255, 230, 90))
    hline(c, 3, 5, 5, (250, 250, 250, 255))


save(screen((35, 35, 40), (0, 0, 0), colour_pic), ITEM, "colour_lcd_panel")
save(screen((35, 35, 40), (20, 22, 30), lambda c: None), ITEM, "incomplete_colour_lcd_panel")

# ============================================================================ fluids (bucket overlays)
save(bucket_overlay((105, 55, 35)), ITEM, "magnetic_slurry_bucket_fluid")
save(bucket_overlay((205, 210, 235)), ITEM, "liquid_crystal_bucket_fluid")


# ============================================================================ equipment items
def lab_coat_item():
    base, over = Canvas(), Canvas()
    W = (242, 242, 240)
    shape = ["....XX..XX....", "..XXXXXXXXXX..", ".XXXXXXXXXXXX.", ".XXXXXXXXXXXX.", "XXX.XXXXXX.XXX",
             "XX..XXXXXX..XX", "XX..XXXXXX..XX", "XX..XXXXXX..XX", "....XXXXXX....", "....XXXXXX....",
             "....XXXXXX....", "....XXXXXX....", "....XXX.XX....", "....XX...X...."]
    for j, row in enumerate(shape):
        for i, ch in enumerate(row):
            if ch == "X":
                f = 0.86 if (i in (0, 1, 12, 13) or j > 10) else 1.0
                base.set(i + 1, j + 1, rgba(shade(W, f)))
    for j in range(2, 14):
        base.set(8, j, rgba(shade(W, 0.72)))           # front opening
    base.outline(factor=0.62)
    # overlay: collar shadow, buttons, pocket with a pen, badge
    px(over, [(6, 2), (7, 3), (9, 3), (10, 2)], (175, 175, 180, 255))
    for y in (5, 7, 9, 11):
        over.set(7, y, (150, 150, 160, 255))
    over.rect(10, 6, 11, 7, (200, 200, 205, 255))
    over.set(10, 5, (50, 90, 200, 255))
    over.rect(5, 6, 6, 6, (60, 140, 200, 255))
    return base, over


_b, _o = lab_coat_item()
save(_b, ITEM, "lab_coat")
save(_o, ITEM, "lab_coat_overlay")


def goggles_item():
    c = Canvas()
    c.rect(0, 6, 15, 7, (60, 60, 66, 255))           # strap
    for cx in (4, 11):
        disc(c, cx, 7.5, 3.3, lambda x, y, d: (40, 42, 48) if d > 2.3 else mix((170, 220, 235), (240, 255, 255),
                                                                               max(0, (8 - y) / 6)))
        c.set(cx - 1, 6, (255, 255, 255, 255))
    c.rect(7, 7, 8, 7, (40, 42, 48, 255))
    c.outline(factor=0.6)
    return c


HEART = [".XX.XX.", "XXXXXXX", "XXXXXXX", ".XXXXX.", "..XXX..", "...X..."]


def heart_item():
    c = Canvas()
    for ox in (0, 8):
        for j, row in enumerate(HEART):
            for i, ch in enumerate(row):
                if ch == "X":
                    c.set(ox + i + (1 if ox == 0 else 0), 5 + j, rgba(mix((235, 70, 130), (255, 150, 190), max(0, (2 - j) / 3))))
    px(c, [(3, 6), (11, 6)], (255, 230, 240, 255))
    c.rect(7, 6, 9, 6, (200, 50, 110, 255))
    c.outline(color=(150, 30, 80, 255))
    return c


def iron_item():
    c = Canvas()
    for i in range(6):                                 # handle (bottom-left)
        c.set(2 + i, 13 - i, (40, 70, 160, 255))
        c.set(3 + i, 13 - i, (60, 95, 190, 255))
        c.set(2 + i, 12 - i, (30, 55, 130, 255))
    for i in range(6, 11):                             # steel shaft
        c.set(2 + i, 13 - i, (190, 195, 205, 255))
        c.set(3 + i, 13 - i, (150, 155, 165, 255))
    c.set(13, 2, (215, 130, 60, 255))
    c.set(14, 1, (240, 170, 90, 255))
    c.set(1, 14, (20, 20, 22, 255))                    # cable
    c.set(0, 15, (20, 20, 22, 255))
    c.outline(factor=0.6)
    return c


save(goggles_item(), ITEM, "lab_goggles")
save(heart_item(), ITEM, "heart_glasses")
save(iron_item(), ITEM, "soldering_iron")


# ============================================================================ armor textures (2x resolution images)
class Big:
    def __init__(self, w, h):
        self.im = Image.new("RGBA", (w, h), (0, 0, 0, 0))

    def rect(self, x0, y0, x1, y1, col):
        for y in range(int(y0), int(y1)):
            for x in range(int(x0), int(x1)):
                if 0 <= x < self.im.width and 0 <= y < self.im.height:
                    self.im.putpixel((x, y), col if len(col) == 4 else col + (255,))

    def set(self, x, y, col):
        if 0 <= x < self.im.width and 0 <= y < self.im.height:
            self.im.putpixel((int(x), int(y)), col if len(col) == 4 else col + (255,))

    def save(self, name):
        self.im.save(os.path.join(ARMOR, name + ".png"))


def coat_textures():
    S = 2                                     # 2 image pixels per model texel (model declares 64x64)
    base, over = Big(128, 128), Big(128, 128)
    W = (244, 244, 242)
    rnd = random.Random(3)

    def cloth(x0, y0, w, h, fold=True, shade_k=1.0):
        for y in range(y0 * S, (y0 + h) * S):
            for x in range(x0 * S, (x0 + w) * S):
                f = shade_k * (0.97 + 0.03 * rnd.random())
                if fold and (x // 3 + y // 7) % 9 == 0:
                    f *= 0.94
                base.set(x, y, shade(W, f))

    def faces(u, v, w, h, d, top=True, bottom=True, k=1.0):
        if top:
            cloth(u + d, v, w, d, False, k)
        if bottom:
            cloth(u + d + w, v, w, d, False, 0.9 * k)
        cloth(u, v + d, d, h, True, 0.95 * k)
        cloth(u + d, v + d, w, h, True, k)
        cloth(u + d + w, v + d, d, h, True, 0.95 * k)
        cloth(u + 2 * d + w, v + d, w, h, True, 0.92 * k)

    faces(16, 16, 8, 12, 4)                  # body
    faces(24, 0, 8, 2, 4)                    # collar
    faces(40, 16, 4, 12, 4)                  # right sleeve
    faces(32, 48, 4, 12, 4)                  # left sleeve
    faces(0, 16, 4, 8, 4, top=False)         # coat tails
    faces(0, 48, 4, 8, 4, top=False)
    # front opening (body front 20..28 x 20..32) and lapels
    for y in range(20 * S, 32 * S):
        base.set(24 * S - 1, y, shade(W, 0.70))
        base.set(24 * S, y, shade(W, 0.82))
    for i in range(5):
        base.set(22 * S + i, 20 * S + i * 2, shade(W, 0.75))
        base.set(26 * S - i - 1, 20 * S + i * 2, shade(W, 0.75))
    # tails: opening on the inner front edges + hem
    for y in range(20 * S, 28 * S):
        base.set(8 * S - 1, y, shade(W, 0.75))     # right leg front, inner edge (x 4..8)
        base.set(4 * S, 52 * S + (y - 20 * S), shade(W, 0.75))   # left leg front inner edge
    for (u, v) in ((0, 20), (0, 52)):
        for x in range(u * S, (u + 16) * S):
            base.set(x, (v + 8) * S - 1, shade(W, 0.78))
    # sleeve cuffs
    for (u, v) in ((40, 20), (32, 52)):
        for x in range(u * S, (u + 16) * S):
            for y in range((v + 11) * S, (v + 12) * S):
                base.set(x, y, shade(W, 0.86))
    # ---- overlay (not dyed): buttons, breast pocket with pen, name badge, collar shadow
    for k in range(4):
        over.rect(24 * S - 2, (21 + k * 3) * S, 24 * S, (21 + k * 3) * S + 2, (170, 172, 180))
        over.set(24 * S - 2, (21 + k * 3) * S, (225, 228, 235))
    over.rect(25 * S + 2, 22 * S, 27 * S + 2, 22 * S + 1, (190, 190, 196))           # pocket seam (wearer's left)
    over.rect(26 * S, 21 * S - 2, 26 * S + 1, 22 * S + 1, (40, 80, 200))              # pen
    over.rect(26 * S + 1, 21 * S - 2, 26 * S + 2, 21 * S + 1, (210, 210, 215))         # pen clip
    over.rect(20 * S + 3, 22 * S, 23 * S - 1, 23 * S, (235, 240, 250))                 # badge
    over.rect(20 * S + 3, 22 * S, 23 * S - 1, 22 * S + 1, (50, 120, 200))
    over.rect(20 * S + 4, 22 * S + 2, 22 * S + 2, 22 * S + 3, (90, 90, 100))
    for x in range(28 * S, 36 * S):
        over.set(x, 4 * S + 3, (200, 200, 205))                                         # collar fold line
    base.save("lab_coat_layer_1")
    over.save("lab_coat_layer_1_overlay")


coat_textures()


def glasses_texture(name, lens, frame, strap, heart=False):
    S = 2
    t = Big(64, 64)
    # strap/temples box texOffs(0,0) size 8x2x8 (goggles) or 8x1x8 (hearts): only the side faces are drawn
    h = 1 if heart else 2
    for y in range(8 * S, (8 + h) * S):
        for x in range(0, 8 * S):                            # right side (u 0..8)
            if not heart or x >= 4 * S:
                t.set(x, y, strap)
        for x in range(16 * S, 24 * S):                      # left side (u 16..24)
            if not heart or x < 20 * S:
                t.set(x, y, strap)
        if not heart:
            for x in range(24 * S, 32 * S):                  # back
                t.set(x, y, shade(strap, 0.85))
    # lenses: texOffs (0,12)/(8,12) [goggles 3x3x1] or (0,12)/(10,12) [hearts 4x4x1]
    n = 4 if heart else 3
    for u in ((0, 10) if heart else (0, 8)):
        v = 12
        # front face (u+1, v+1) n x n
        fx, fy = (u + 1) * S, (v + 1) * S
        size = n * S
        for j in range(size):
            for i in range(size):
                if heart:
                    hh = [".XX..XX.", "XXXXXXXX", "XXXXXXXX", "XXXXXXXX", ".XXXXXX.", "..XXXX..", "...XX...", "........"]
                    if hh[j][i] != "X":
                        continue
                    edge = (j == 0 or i in (0, 7) or hh[j - 1][i] != "X" or (i > 0 and hh[j][i - 1] != "X")
                            or (i < 7 and hh[j][i + 1] != "X") or (j < 7 and hh[j + 1][i] != "X"))
                    col = frame if edge else mix(lens, (255, 200, 225), max(0, (3 - j) / 4))
                    if (i, j) in ((2, 2), (5, 2)):
                        col = (255, 235, 245)
                    t.set(fx + i, fy + j, col)
                else:
                    edge = i in (0, size - 1) or j in (0, size - 1)
                    if edge:
                        t.set(fx + i, fy + j, frame)
                    elif (i, j) == (1, 1):
                        t.set(fx + i, fy + j, (255, 255, 255, 230))   # glint; the rest stays clear -> eyes visible
        # rim faces: top (u+1, v) n x 1, bottom (u+1+n, v), sides (u, v+1) 1 x n, (u+1+n, v+1)
        for i in range(n * S):
            for j in range(S):
                t.set((u + 1) * S + i, v * S + j, frame)
                t.set((u + 1 + n) * S + i, v * S + j, shade(frame, 0.8))
        for j in range(n * S):
            for i in range(S):
                t.set(u * S + i, (v + 1) * S + j, frame)
                t.set((u + 1 + n) * S + i, (v + 1) * S + j, frame)
    if not heart:                                            # bridge texOffs (16,12) 1.2x1x1
        t.rect(16 * S, 12 * S, 20 * S, 15 * S, frame)
    t.save(name + "_layer_1")


glasses_texture("lab_goggles", (190, 230, 240), (45, 48, 56), (60, 60, 66))
glasses_texture("heart_glasses", (235, 70, 130), (170, 35, 90), (200, 60, 120), heart=True)

# ============================================================================ block textures
save(metal((150, 152, 160), 21, rivets=True), BLOCK, "sputter_chamber")
save(metal((48, 48, 56), 22, noise=0.06, border=False), BLOCK, "chamber_inner")


def magnetron():
    c = metal((185, 120, 75), 23)
    for x in range(3, 13):
        c.set(x, 7, (90, 140, 210, 255))
        c.set(x, 8, (60, 110, 190, 255))
    c.rect(2, 2, 3, 3, (220, 220, 225, 255))
    c.rect(12, 12, 13, 13, (220, 220, 225, 255))
    return c


def turbo_pump():
    c = metal((120, 124, 134), 24, noise=0.05)
    for y in range(3, 13, 2):
        g.Canvas.rect(c, 3, y, 12, y, (70, 72, 80, 255))
    return c


save(magnetron(), BLOCK, "magnetron")
save(turbo_pump(), BLOCK, "turbo_pump")


def ffu_side():
    c = metal((232, 234, 236), 25, noise=0.025)
    c.rect(3, 6, 12, 7, (200, 205, 210, 255))
    c.rect(11, 11, 13, 12, (90, 200, 110, 255))
    return c


def ffu_top():
    c = metal((222, 224, 228), 26, noise=0.03)
    for a in range(48):
        x = int(7.5 + 3.5 * math.cos(a / 48 * 2 * math.pi))
        y = int(7.5 + 3.5 * math.sin(a / 48 * 2 * math.pi))
        c.set(x, y, (150, 152, 160, 255))
    c.rect(6, 6, 9, 9, (90, 92, 100, 255))
    return c


def ffu_grille():
    c = Canvas()
    for y in range(16):
        for x in range(16):
            edge = x in (0, 15) or y in (0, 15)
            hole = (x % 3 != 0) and (y % 3 != 0) and not edge
            c.set(x, y, (0, 0, 0, 0) if hole else (rgba((210, 212, 216)) if not edge else rgba((185, 188, 194))))
    return c


def filter_pleats():
    c = Canvas()
    for y in range(16):
        for x in range(16):
            c.set(x, y, rgba((248, 248, 245) if x % 2 == 0 else (215, 215, 210)))
    return c


def filter_mesh():
    c = Canvas()
    for y in range(16):
        for x in range(16):
            if (x + y) % 2 == 0 or y % 4 == 0:
                c.set(x, y, (240, 242, 245, 255))
    return c


save(ffu_side(), BLOCK, "ffu_side")
save(ffu_top(), BLOCK, "ffu_top")
save(ffu_grille(), BLOCK, "ffu_grille")
save(filter_pleats(), BLOCK, "filter_pleats")
save(metal((200, 204, 212), 27, noise=0.04), BLOCK, "filter_frame")
save(filter_mesh(), BLOCK, "filter_mesh")


def bench_top():
    c = Canvas()
    for y in range(16):
        for x in range(16):
            col = (60, 140, 120) if (x % 8 and y % 8) else (45, 110, 95)
            c.set(x, y, rgba(col))
    c.rect(1, 13, 4, 14, (230, 230, 230, 255))
    return c


def solder_unit():
    c = metal((70, 90, 140), 28, noise=0.04)
    c.rect(3, 4, 12, 8, (25, 25, 28, 255))
    for (x0, x1) in ((4, 5), (7, 8), (10, 11)):
        c.rect(x0, 5, x1, 7, (230, 60, 40, 255))
    c.rect(4, 11, 6, 12, (200, 200, 205, 255))
    c.rect(9, 11, 11, 12, (200, 60, 60, 255))
    return c


def magnifier():
    c = Canvas()
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 7.5, y - 7.5)
            if d > 7.6:
                c.set(x, y, (60, 62, 70, 255))
            elif d > 6.4:
                c.set(x, y, (90, 92, 100, 255))
            else:
                c.set(x, y, rgba(mix((200, 225, 240), (250, 255, 255), max(0, 1 - d / 6)), 255))
    return c


def solder_pcb():
    c = Canvas()
    c.rect(0, 0, 15, 15, rgba(GREEN))
    for (x0, y0, x1, y1) in ((2, 3, 9, 3), (9, 3, 9, 10), (3, 7, 3, 12), (3, 12, 12, 12)):
        c.rect(x0, y0, x1, y1, rgba(TRACE_G))
    c.rect(5, 5, 7, 9, MOLD)
    for (x, y) in ((11, 5), (12, 8), (5, 11)):
        c.set(x, y, (200, 205, 215, 255))
    return c


save(bench_top(), BLOCK, "solder_bench_top")
save(solder_unit(), BLOCK, "solder_unit")
save(magnifier(), BLOCK, "magnifier")
save(solder_pcb(), BLOCK, "solder_pcb")


# ============================================================================ computer blocks
def case_side(tint=(150, 150, 160)):
    c = metal(tint, 29, noise=0.04)
    for y in range(2, 14, 2):
        hline(c, 2, 14, y, rgba(shade(tint, 0.8)))
    c.rect(4, 5, 6, 10, rgba((40, 42, 50)))            # drive bays
    c.rect(8, 5, 11, 7, rgba((45, 45, 52)))            # motherboard area
    c.outline(factor=0.6)
    return c


def case_top():
    c = metal((120, 122, 130), 30, noise=0.03)
    c.rect(3, 3, 13, 12, rgba((60, 62, 70)))           # open top panel
    c.outline(factor=0.6)
    return c


save(case_side(), BLOCK, "computer_case_side")
save(case_top(), BLOCK, "computer_case_top")


def monitor_screen():
    c = Canvas()
    c.rect(1, 1, 15, 15, (30, 32, 40, 255))             # bezel
    c.rect(2, 2, 14, 14, (10, 12, 18, 255))             # screen
    for y in range(3, 13):
        for x in range(3, 13):
            if (x + y) % 3 == 0:
                c.set(x, y, (60, 80, 60, 255))
    c.outline(factor=0.6)
    return c


save(monitor_screen(), BLOCK, "monitor_screen")


def psu_block(base=(90, 92, 100)):
    c = metal(base, 31, noise=0.05)
    c.rect(2, 4, 14, 12, rgba((50, 50, 58)))            # fan grille
    for y in range(5, 13):
        for x in range(3, 14):
            if (x + y) % 2 == 0:
                c.set(x, y, rgba(shade(base, 0.7)))
    c.rect(2, 2, 5, 3, rgba((200, 60, 40)))             # power LED
    c.outline(factor=0.6)
    return c


save(psu_block(), BLOCK, "power_supply_side")
save(psu_block((120, 80, 140)), BLOCK, "server_power_supply_side")


def keyboard_block():
    c = Canvas()
    c.rect(1, 1, 15, 14, (55, 57, 66, 255))
    for y in range(3, 13, 2):
        for x in range(2, 15, 2):
            c.set(x, y, rgba((90, 92, 100)))
            c.set(x + 1, y, rgba((120, 122, 130)))
    c.outline(factor=0.6)
    return c


save(keyboard_block(), BLOCK, "keyboard_top")


def mouse_block():
    c = Canvas()
    c.rect(2, 6, 14, 11, rgba((55, 57, 66)))
    c.rect(4, 4, 12, 8, rgba((80, 82, 90)))
    c.set(8, 5, rgba((150, 152, 160)))
    c.outline(factor=0.6)
    return c


save(mouse_block(), BLOCK, "mouse_top")


def cable_tex(base):
    c = Canvas()
    c.rect(6, 6, 10, 10, rgba(base))
    for (x, y) in ((6, 6), (10, 10)):
        c.set(x, y, rgba(shade(base, 0.7)))
    c.outline(color=rgba(shade(base, 0.6)), factor=0.5)
    return c


save(cable_tex((210, 160, 40)), BLOCK, "power_cable")
save(cable_tex((70, 180, 200)), BLOCK, "video_cable")
save(cable_tex((90, 180, 90)), BLOCK, "lithlink_cable")


# ============================================================================ soldering station GUI (256x256)
def gui():
    im = Image.new("RGBA", (256, 256), (0, 0, 0, 0))
    W, H = 236, 222
    P = im.load()
    BG, LIGHT, DARK, EDGE = (198, 198, 198, 255), (255, 255, 255, 255), (85, 85, 85, 255), (0, 0, 0, 255)

    def rect(x0, y0, x1, y1, col):
        for y in range(y0, y1):
            for x in range(x0, x1):
                P[x, y] = col

    rect(1, 1, W - 1, H - 1, BG)
    rect(1, 0, W - 1, 1, EDGE)
    rect(1, H - 1, W - 1, H, EDGE)
    rect(0, 1, 1, H - 1, EDGE)
    rect(W - 1, 1, W, H - 1, EDGE)
    rect(1, 1, W - 2, 3, LIGHT)
    rect(1, 1, 3, H - 2, LIGHT)
    rect(3, H - 3, W - 1, H - 1, DARK)
    rect(W - 3, 3, W - 1, H - 1, DARK)

    def slot(x, y, big=False):
        s = 26 if big else 18
        o = 4 if big else 0
        rect(x - 1 - o, y - 1 - o, x - 1 - o + s, y - o, (55, 55, 55, 255))
        rect(x - 1 - o, y - 1 - o, x - o, y - 1 - o + s, (55, 55, 55, 255))
        rect(x - 1 - o, y - 1 - o + s - 1, x - 1 - o + s, y - 1 - o + s, LIGHT)
        rect(x - 1 - o + s - 1, y - 1 - o, x - 1 - o + s, y - 1 - o + s, LIGHT)
        rect(x - o, y - o, x - 2 - o + s, y - 2 - o + s, (139, 139, 139, 255))

    slot(12, 20)
    for i in range(8):
        slot(12 + (i % 2) * 18, 42 + (i // 2) * 18)
    slot(12, 118)
    slot(30, 118)
    slot(206, 24, big=True)
    for r in range(3):
        for cc in range(9):
            slot(38 + cc * 18, 140 + r * 18)
    for cc in range(9):
        slot(38 + cc * 18, 198)
    # board view: ESD mat inside a bevel
    x0, y0, x1, y1 = 56, 16, 200, 120
    rect(x0 - 1, y0 - 1, x1 + 1, y0, (55, 55, 55, 255))
    rect(x0 - 1, y0 - 1, x0, y1 + 1, (55, 55, 55, 255))
    rect(x0, y1, x1 + 1, y1 + 1, LIGHT)
    rect(x1, y0, x1 + 1, y1 + 1, LIGHT)
    for y in range(y0, y1):
        for x in range(x0, x1):
            P[x, y] = (52, 120, 104, 255) if ((x - x0) % 12 and (y - y0) % 12) else (42, 98, 86, 255)
    # little icons: vise (under the base slot) and solder spool / iron hints
    rect(14, 38, 26, 40, (120, 120, 128, 255))
    for (x, y) in ((13, 137), (14, 137), (15, 137)):
        P[x, y] = (150, 150, 158, 255)
    # arrow towards the output
    for i in range(6):
        rect(203 - i // 2 - 8, 60 + i, 203 + i // 2 - 8 + 1, 61 + i, (139, 139, 139, 255))
    im.save(os.path.join(GUI, "soldering_station.png"))


gui()

# ============================================================================ computer hardware
def cpu_pkg(kind):
    if kind == "dip":
        return dip(4, 11, 5, 10, mark=(110, 110, 120))
    if kind == "qfp":
        return qfp()
    return gpu_pkg()


# CPUs: same package family, slightly different labels via the die colour
for cid, art in {
    "cpu_zif48_1": cpu_pkg("dip"),
    "cpu_zif64_1": cpu_pkg("qfp"),
    "cpu_zif64_2": cpu_pkg("qfp"),
    "cpu_zif128_2": cpu_pkg("gpu_pkg"),
    "cpu_zif128_3": cpu_pkg("gpu_pkg"),
    "server_cpu_sp6_2": cpu_pkg("gpu_pkg"),
    "server_cpu_sp8_3": cpu_pkg("gpu_pkg"),
}.items():
    save(art, ITEM, cid)


def mb(socket_col, chips):
    c = strip_board(GREEN, 3, 12, notch=8)
    c.rect(4, 3, 11, 6, rgba(socket_col))           # CPU socket
    for i, (x, y) in enumerate(chips):
        c.rect(x, y, x + 2, y + 2, MOLD)
        c.set(x, y, (70, 70, 78, 255))
    c.rect(12, 2, 13, 13, rgba(TRACE_G))
    c.outline(factor=0.55)
    return c


save(mb((150, 150, 160), [(2, 8), (6, 8), (2, 11)]), ITEM, "mb_zif48")
save(mb((150, 150, 160), [(2, 7), (6, 7), (10, 7), (2, 11), (6, 11), (10, 11)]), ITEM, "mb_zif64")
save(mb((150, 150, 160), [(2, 5), (6, 5), (10, 5), (2, 8), (6, 8), (10, 8), (2, 11), (6, 11), (10, 11)]), ITEM, "mb_zif128")
save(mb((90, 90, 110), [(2, 5), (6, 5), (10, 5), (2, 8), (6, 8), (10, 8), (2, 11)]), ITEM, "server_mb_sp6")
save(mb((90, 90, 110), [(2, 4), (6, 4), (10, 4), (2, 7), (6, 7), (10, 7), (2, 10), (6, 10), (10, 10)]), ITEM, "server_mb_sp8")

# RAM modules
for cid, kw in {
    "ram_4k": dict(base=GREEN, y0=5, y1=10, kind="soj", count=2),
    "ram_8k": dict(base=GREEN, y0=4, y1=11, kind="soj", count=4),
    "ram_16k": dict(base=GREEN_D, y0=4, y1=11, kind="tsop", count=4, notch=8),
    "ram_32k": dict(base=(35, 95, 55), y0=4, y1=11, kind="stacked", count=4, notch=6),
    "ram_64k": dict(base=(35, 95, 55), y0=4, y1=11, kind="bga", count=4, notch=9),
}.items():
    save(stick(**kw), ITEM, cid)

# Coolers
save(heatsink((200, 205, 215)), ITEM, "cooler_zif48")
save(graphics_cooler(), ITEM, "cooler_zif64")
save(graphics_cooler(), ITEM, "cooler_zif128")
save(heatsink((120, 124, 134)), ITEM, "server_cooler_flat")

# OS installer floppies (same media, a distinct installer label)
save(floppy_525(), ITEM, "os_installer_floppy_525")
save(floppy_35(), ITEM, "os_installer_floppy_35")

print("v2 textures done")
