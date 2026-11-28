#!/usr/bin/env python3
"""
Textures of Create: Lithography 0.2 (runs gen_textures.py first, which regenerates the 0.1 textures).

    python3 tools/gen_textures_v2.py
"""
import math
import os
import random
import sys

from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import gen_textures as g  # noqa: E402  (generates the 0.1 textures)
from gen_textures import Canvas, save, animated, mix, shade, rgba, hsv, irid, sheen, wafer, die, plate, \
    mask_pattern, half_mask, metal, bucket_overlay, ITEM, BLOCK, SI  # noqa: E402

ROOT = g.ROOT
ARMOR = os.path.join(os.path.dirname(ROOT), "textures", "models", "armor")
GUI = os.path.join(ROOT, "gui")
os.makedirs(ARMOR, exist_ok=True)
os.makedirs(GUI, exist_ok=True)

GOLD = (235, 190, 70, 255)
PIN = (205, 205, 212, 255)
BLACK = (34, 34, 38, 255)
MOLD = (40, 40, 46, 255)


def px(c, pts, col):
    for (x, y) in pts:
        c.set(x, y, col)


def disc(c, cx, cy, r, colf, hole=0.0):
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - cx, y - cy)
            if d <= r and d >= hole:
                c.set(x, y, rgba(colf(x, y, d)))


def hline(c, x0, x1, y, col):
    c.rect(x0, y, x1, y, col)


def vline(c, x, y0, y1, col):
    c.rect(x, y0, x, y1, col)


# ============================================================================ clean room
def pleats(c, x0, y0, x1, y1, a, b, step=2):
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            c.set(x, y, rgba(a if ((x - x0) // (step // 2 if step > 1 else 1)) % 2 == 0 else b))


def filter_item(frame, pleat_a, pleat_b, step, accent=None):
    c = Canvas()
    c.rect(1, 1, 14, 14, rgba(frame))
    pleats(c, 3, 3, 12, 12, pleat_a, pleat_b, step)
    for i in range(1, 15):
        c.set(i, 1, rgba(shade(frame, 1.25)))
        c.set(1, i, rgba(shade(frame, 1.25)))
    if accent:
        c.rect(10, 13, 13, 13, rgba(accent))
    c.outline(factor=0.55)
    return c


save(filter_item((150, 155, 165), (245, 245, 240), (205, 205, 200), 2), ITEM, "hepa_filter")
save(filter_item((120, 140, 175), (250, 252, 255), (215, 225, 240), 2, accent=(60, 110, 220)), ITEM, "ulpa_filter")
_u = filter_item((120, 140, 175), (250, 252, 255), (215, 225, 240), 2)
for y in range(3, 13):
    for x in range(8, 13):
        _u.set(x, y, rgba((230, 230, 225)))
save(_u, ITEM, "incomplete_ulpa_filter")


def filter_media():
    c = Canvas()
    for k in range(4):
        y0 = 4 + k * 2
        for x in range(2 + k % 2, 14 - (k + 1) % 2):
            c.set(x, y0, rgba(mix((250, 250, 248), (215, 215, 210), (x + k) % 3 / 3)))
            c.set(x, y0 + 1, (200, 200, 196, 255))
    c.rect(2, 12, 13, 12, (190, 190, 186, 255))
    c.outline(factor=0.7)
    return c


save(filter_media(), ITEM, "filter_media")


def broken_wafer():
    c = wafer(0.2, (120, 118, 112), irid_strength=0.18, sheen_strength=0.0, grid=4, grid_style="half")
    for y in range(16):
        for x in range(16):
            if x + (15 - y) * 0.7 > 17:   # missing wedge
                c.set(x, y, (0, 0, 0, 0))
    rnd = random.Random(4)
    for _ in range(9):
        x, y = rnd.randint(3, 11), rnd.randint(3, 12)
        if c.filled(x, y):
            c.set(x, y, (85, 75, 60, 255))
    px(c, [(5, 3), (6, 4), (6, 5), (7, 6), (7, 7), (8, 8), (8, 9)], (50, 50, 52, 255))
    c.outline(factor=0.5)
    return c


save(broken_wafer(), ITEM, "scrap_substrate")


def scrap_boule():
    c = g.boule(0.0, (110, 112, 120), (200, 200, 205), 0.05)
    rnd = random.Random(7)
    for y in range(16):
        for x in range(16):
            if c.filled(x, y) and (x * 3 + y * 5 + rnd.randint(0, 3)) % 7 == 0:
                c.set(x, y, rgba(shade(c.get(x, y)[:3], 0.65)))
    return c


save(scrap_boule(), ITEM, "scrap_boule")


def electronic_scrap():
    c = Canvas()
    shapes = [((2, 3), (8, 8), (40, 120, 60)), ((7, 7), (13, 12), (45, 75, 150)), ((3, 9), (7, 13), (40, 120, 60))]
    for (a, b, col) in shapes:
        for y in range(a[1], b[1] + 1):
            for x in range(a[0], b[0] + 1):
                if (x - a[0]) + (b[1] - y) >= 1:
                    c.set(x, y, rgba(col))
    c.rect(4, 4, 6, 6, MOLD)
    c.rect(9, 8, 11, 9, MOLD)
    px(c, [(3, 4), (7, 4), (3, 6), (7, 6), (8, 10), (12, 10)], PIN)
    px(c, [(5, 10), (6, 11), (10, 11), (11, 7)], (25, 20, 18, 255))      # burnt spots
    px(c, [(4, 11), (12, 11)], GOLD)
    c.outline(factor=0.5)
    return c


save(electronic_scrap(), ITEM, "electronic_scrap")


# ============================================================================ sputter targets
def target(top, groove, rim=(200, 120, 70)):
    c = Canvas()

    def col(x, y, d):
        if d > 6.2:
            return rim
        base = mix(top, (255, 255, 255), max(0, (6 - x - y + 9) / 30))
        if 3.4 <= d <= 4.8:
            return groove
        return base
    disc(c, 7.5, 7.5, 7.0, col)
    px(c, [(5, 4), (4, 5)], (255, 255, 255, 255))
    c.outline(factor=0.55)
    return c


save(target((232, 230, 220), (175, 170, 160)), ITEM, "zinc_oxide_target")
save(target((95, 98, 110), (55, 55, 64)), ITEM, "magnetic_alloy_target")

# ============================================================================ masks
def lcd_segments(col):
    def p(c):
        for (x0, y0, x1, y1) in ((4, 3, 7, 3), (4, 7, 7, 7), (4, 11, 7, 11), (3, 4, 3, 6), (8, 4, 8, 6), (3, 8, 3, 10),
                                 (8, 8, 8, 10), (10, 3, 12, 3), (12, 4, 12, 10), (10, 11, 12, 11)):
            c.rect(x0, y0, x1, y1, rgba(col))
    return p


def dot_matrix(col, step=2):
    def p(c):
        for y in range(3, 13, step):
            for x in range(3, 13, step):
                c.set(x, y, rgba(col))
    return p


def coils(col):
    def p(c):
        for (cx, cy) in ((5, 5), (10, 5), (5, 10), (10, 10)):
            for (dx, dy) in ((-1, -1), (0, -1), (1, -1), (1, 0), (1, 1), (0, 1), (-1, 1), (-1, 0)):
                c.set(cx + dx, cy + dy, rgba(col))
    return p


def tft_grid(col):
    def p(c):
        for y in range(3, 13):
            for x in range(3, 13):
                if x % 3 == 0 or y % 3 == 0:
                    c.set(x, y, rgba(col))
                elif (x % 3, y % 3) == (1, 1):
                    c.set(x, y, rgba(shade(col, 0.7)))
    return p


MASK_LOOK = {
    "dram_photomask": ((55, 58, 66), (120, 125, 140), None, mask_pattern(4, (210, 225, 235))),
    "video_photomask": ((58, 55, 66), (125, 120, 140), None, mask_pattern(3, (235, 215, 225))),
    "segment_lcd_photomask": ((55, 60, 62), (120, 135, 135), None, lcd_segments((220, 235, 230))),
    "matrix_lcd_photomask": ((55, 60, 62), (120, 135, 135), None, dot_matrix((220, 235, 230))),
    "graphics_reticle": ((50, 52, 60), (110, 115, 130), (200, 170, 80), mask_pattern(5, (190, 255, 210))),
    "head_reticle": ((50, 52, 60), (110, 115, 130), (200, 170, 80), coils((240, 200, 160))),
    "tft_reticle": ((50, 52, 60), (110, 115, 130), (200, 170, 80), tft_grid((190, 225, 255))),
    "dram_euv_reticle": ((40, 40, 70), (100, 90, 150), (20, 20, 25), mask_pattern(6, (200, 220, 255))),
    "gpu_euv_reticle": ((40, 40, 70), (100, 90, 150), (20, 20, 25), mask_pattern(6, (255, 190, 150))),
}
for mid, (base, hi, border, pat) in MASK_LOOK.items():
    save(plate(base, hi, border=border, pattern=pat), ITEM, mid)
    save(half_mask(pat, base, hi, border=border), ITEM, "incomplete_" + mid)

# ============================================================================ wafers
MAG = (85, 60, 75)
save(animated(lambda t: wafer(t, MAG, irid_strength=0.45, sat=0.6, scale=0.09, sheen_strength=0.7)), ITEM, "magnetic_film_wafer")
save(animated(lambda t: wafer(t, (190, 105, 45), irid_strength=0.25, sat=0.5, sheen_strength=0.5)), ITEM, "coated_magnetic_wafer")
WAFERS = {  # key: (grid, coated base, patterned base, hue shift)
    "dram": (4, (200, 120, 35), SI, 0.0), "video": (3, (200, 120, 35), (80, 75, 105), 0.3),
    "graphics": (5, (200, 120, 35), (70, 95, 90), 0.55), "head": (6, (190, 105, 45), MAG, 0.1),
    "hd_dram": (6, (200, 120, 35), (65, 70, 110), 0.75), "gpu": (4, (200, 120, 35), (60, 60, 75), 0.9),
}
for k, (n, coat, pat, hue) in WAFERS.items():
    save(animated(lambda t, n=n, coat=coat: wafer(t, coat, irid_strength=0.28, sat=0.5, sheen_strength=0.5, grid=n,
                                                  grid_style="latent")), ITEM, "exposed_wafer_" + k)
    save(animated(lambda t, n=n, pat=pat, hue=hue: wafer(t, pat, irid_strength=0.45, sheen_strength=0.7, grid=n,
                                                         grid_style="dies", grid_t=t + hue)), ITEM, "patterned_wafer_" + k)
    save(wafer(0.3 + hue, (120, 110, 100), irid_strength=0.25, sheen_strength=0.0, grid=n, grid_style="half"), ITEM,
         "incomplete_wafer_" + k)


# ============================================================================ display glass
def glass(t=0.0, tint=(200, 230, 240), alpha=150, film=None, pattern=None, lint=False, irid_k=0.0):
    c = Canvas()
    for y in range(2, 14):
        for x in range(1, 15):
            col = mix(tint, (255, 255, 255), ((13 - y) + x) / 40)
            if irid_k:
                col = mix(col, irid(x, y, t, sat=0.5, scale=0.06), irid_k)
            a = alpha
            if film:
                col, a = mix(col, film, 0.7), 225
            c.set(x, y, rgba(col, a))
    for x in range(1, 15):
        c.set(x, 2, rgba(mix(tint, (255, 255, 255), 0.6), 235))
        c.set(x, 13, rgba(shade(tint, 0.7), 235))
    for y in range(2, 14):
        c.set(1, y, rgba(mix(tint, (255, 255, 255), 0.5), 235))
        c.set(14, y, rgba(shade(tint, 0.75), 235))
    if pattern:
        pattern(c)
    if lint:
        px(c, [(4, 5), (5, 5), (6, 6), (9, 9), (10, 9), (11, 10), (3, 11), (12, 4)], (255, 255, 255, 255))
    px(c, [(3, 4), (4, 3), (3, 3)], (255, 255, 255, 240))
    return c


def ito_segment(col):
    def p(c):
        lcd_segments(col)(c)
    return p


def ito_grid(col, step=2):
    def p(c):
        for y in range(3, 13):
            for x in range(2, 14):
                if (x % step == 0) or (y % step == 0):
                    c.set(x, y, rgba(mix(c.get(x, y)[:3], col, 0.55), 230))
    return p


save(glass(), ITEM, "display_glass")
save(glass(tint=(215, 240, 250), alpha=170), ITEM, "clean_display_glass")
save(animated(lambda t: glass(t, tint=(205, 235, 235), alpha=185, irid_k=0.25)), ITEM, "conductive_glass")
save(glass(film=(215, 125, 45)), ITEM, "coated_conductive_glass")
GLASS_PAT = {"segment": lambda col: ito_segment(col), "matrix": lambda col: ito_grid(col, 2),
             "tft": lambda col: tft_grid(col)}
for k, pf in GLASS_PAT.items():
    save(glass(film=(215, 125, 45), pattern=pf((255, 210, 160))), ITEM, "exposed_glass_" + k)
    _c = glass(tint=(200, 220, 225), alpha=190, pattern=pf((150, 175, 185)))
    for y in range(2, 14):
        for x in range(8, 15):
            if _c.filled(x, y):
                _c.set(x, y, rgba(mix(_c.get(x, y)[:3], (215, 125, 45), 0.6), 225))
    save(_c, ITEM, "incomplete_glass_" + k)
    save(glass(tint=(205, 225, 228), alpha=200, pattern=pf((140, 170, 175)), lint=True), ITEM, "rubbed_glass_" + k)
    save(glass(tint=(210, 238, 245), alpha=200, pattern=pf((120, 160, 175))), ITEM, "lcd_backplane_" + k)
save(glass(tint=(205, 225, 228), alpha=190, lint=True,
           pattern=lambda c: [c.set(x, y, rgba(mix(c.get(x, y)[:3], (170, 190, 195), 0.5), 210))
                              for y in range(3, 13) for x in range(2, 14) if (x + y) % 4 == 0]), ITEM, "rubbed_counter_glass")
save(glass(tint=(215, 240, 248), alpha=185), ITEM, "clean_counter_glass")


def rgb_stripes(c, upto=14):
    cols = [(230, 70, 70), (80, 200, 90), (80, 110, 235)]
    for y in range(3, 13):
        for x in range(2, upto):
            c.set(x, y, rgba(mix(cols[x % 3], c.get(x, y)[:3], 0.25), 230))
    for y in range(3, 13, 3):
        for x in range(2, upto):
            c.set(x, y, (40, 40, 45, 235))


_cf = glass(tint=(210, 230, 240), alpha=190)
rgb_stripes(_cf)
save(_cf, ITEM, "colour_filter_glass")
_cf = glass(tint=(210, 230, 240), alpha=190)
rgb_stripes(_cf, 8)
save(_cf, ITEM, "incomplete_colour_filter")

# ============================================================================ dies
DIE_LOOK = {
    "logic_die": ((95, 105, 120), "dip"), "dram_die": ((80, 95, 130), "memory"), "vram_die": ((95, 85, 130), "memory"),
    "video_controller_die": ((100, 90, 120), "cpu"), "dense_vram_die": ((85, 80, 135), "memory"),
    "graphics_die": ((70, 105, 100), "cpu"), "hd_dram_die": ((70, 80, 140), "memory"),
    "hd_vram_die": ((95, 75, 140), "memory"), "gpu_die": ((60, 70, 85), "cpu"),
}
for d, (col, kind) in DIE_LOOK.items():
    save(animated(lambda t, col=col, kind=kind: die(t, col, kind)), ITEM, d)


def thin_film_head(t):
    c = Canvas()
    c.rect(3, 5, 12, 10, (165, 160, 170, 255))        # ceramic slider
    c.rect(3, 5, 12, 5, (200, 196, 205, 255))
    for x in range(4, 12):
        c.set(x, 9, (120, 115, 125, 255))             # air-bearing rails
    for (dx, dy) in ((0, 0), (1, 0), (2, 0), (2, 1), (2, 2), (1, 2), (0, 2), (0, 1)):
        c.set(9 + dx, 6 + dy, rgba(mix((210, 130, 70), irid(dx, dy, t, scale=0.2), 0.3)))
    c.set(10, 7, (60, 40, 30, 255))
    px(c, [(4, 6), (5, 6)], GOLD)
    c.outline(factor=0.55)
    return c


save(animated(thin_film_head), ITEM, "thin_film_head")


# ============================================================================ lead frames
def j_lead_frame():
    c = Canvas()
    col = (200, 170, 140)
    c.rect(1, 2, 14, 3, rgba(col))
    c.rect(1, 12, 14, 13, rgba(col))
    for x in range(2, 14, 2):
        c.rect(x, 4, x, 5, rgba(col))
        c.set(x, 6, rgba(shade(col, 0.75)))
        c.rect(x, 10, x, 11, rgba(col))
        c.set(x, 9, rgba(shade(col, 0.75)))
    c.rect(5, 7, 10, 8, rgba(shade(col, 1.1)))
    c.outline(factor=0.6)
    return c


def thin_lead_frame():
    c = Canvas()
    col = (205, 180, 150)
    c.rect(1, 4, 14, 4, rgba(col))
    c.rect(1, 11, 14, 11, rgba(col))
    for x in range(2, 14):
        if x % 2 == 0:
            c.rect(x, 5, x, 6, rgba(col))
            c.rect(x, 9, x, 10, rgba(col))
    c.rect(4, 7, 11, 8, rgba(shade(col, 1.1)))
    c.outline(factor=0.6)
    return c


save(j_lead_frame(), ITEM, "j_lead_frame")
save(thin_lead_frame(), ITEM, "thin_lead_frame")


# ============================================================================ chip packages
def dip(body_y0=1, body_y1=14, x0=5, x1=10, mark=(90, 90, 100), dot=(200, 200, 200), label=None):
    c = Canvas()
    for y in range(body_y0 + 1, body_y1, 2):
        c.rect(x0 - 2, y, x0 - 1, y, PIN)
        c.rect(x1 + 1, y, x1 + 2, y, PIN)
    c.rect(x0, body_y0, x1, body_y1, MOLD)
    c.rect(x0, body_y0, x1, body_y0, (70, 70, 78, 255))
    c.rect((x0 + x1) // 2, body_y0, (x0 + x1) // 2 + 1, body_y0 + 1, (22, 22, 26, 255))
    c.set(x0 + 1, body_y0 + 2, rgba(dot))
    if label:
        label(c)
    else:
        c.rect(x0 + 1, (body_y0 + body_y1) // 2, x1 - 1, (body_y0 + body_y1) // 2, rgba(mark))
    c.outline(factor=0.6)
    return c


def soj(mark=(100, 100, 110), dot=(200, 200, 200)):
    c = Canvas()
    for x in range(3, 13, 2):
        c.set(x, 3, PIN)
        c.set(x, 12, PIN)
    c.rect(2, 4, 13, 11, MOLD)
    c.rect(2, 4, 13, 4, (72, 72, 80, 255))
    c.rect(2, 11, 13, 11, (26, 26, 30, 255))
    c.set(3, 5, rgba(dot))
    c.rect(5, 7, 10, 7, rgba(mark))
    c.rect(5, 9, 8, 9, rgba(shade(mark, 0.8)))
    c.outline(factor=0.6)
    return c


def tsop(mark=(100, 100, 110), dot=(200, 200, 200), yo=0):
    c = Canvas()
    for x in range(3, 13, 2):
        c.rect(x, 3 + yo, x, 4 + yo, PIN)
        c.rect(x, 11 + yo, x, 12 + yo, PIN)
    c.rect(2, 5 + yo, 13, 10 + yo, (36, 36, 42, 255))
    c.rect(2, 5 + yo, 13, 5 + yo, (66, 66, 74, 255))
    c.set(3, 6 + yo, rgba(dot))
    c.rect(6, 7 + yo, 10, 7 + yo, rgba(mark))
    c.outline(factor=0.6)
    return c


def stacked(mark=(100, 100, 110), dot=(200, 200, 200)):
    c = Canvas()
    lower = tsop(mark, dot, yo=2)
    for y in range(16):
        for x in range(16):
            if lower.filled(x, y):
                c.set(x, y, rgba(shade(lower.get(x, y)[:3], 0.75)))
    upper = tsop(mark, dot, yo=-2)
    for y in range(16):
        for x in range(16):
            if upper.filled(x, y):
                c.set(x, y, upper.get(x, y))
    for x in range(3, 13, 2):        # soldered leads joining both packages
        c.set(x, 10, (170, 170, 178, 255))
    return c


def bga(sub=(60, 110, 70), mold=MOLD, mark=(110, 110, 120)):
    c = Canvas()
    c.rect(2, 2, 13, 13, rgba(sub))
    for i in range(2, 14, 2):
        c.set(i, 2, GOLD)
        c.set(2, i, GOLD)
    c.rect(4, 4, 12, 12, mold)
    c.rect(4, 4, 12, 4, (70, 70, 78, 255))
    c.set(5, 5, (200, 200, 200, 255))
    c.rect(6, 8, 10, 8, rgba(mark))
    c.rect(6, 10, 9, 10, rgba(shade(mark, 0.8)))
    c.outline(factor=0.55)
    return c


def qfp(mark=(120, 200, 140)):
    c = Canvas()
    for i in range(4, 12, 1):
        if i % 2 == 0:
            c.rect(i, 1, i, 2, PIN)
            c.rect(i, 13, i, 14, PIN)
            c.rect(1, i, 2, i, PIN)
            c.rect(13, i, 14, i, PIN)
    c.rect(3, 3, 12, 12, MOLD)
    c.rect(3, 3, 12, 3, (70, 70, 78, 255))
    c.set(4, 4, (200, 200, 200, 255))
    c.rect(6, 7, 10, 8, rgba(mark))
    c.rect(6, 10, 9, 10, (100, 100, 110, 255))
    c.outline(factor=0.55)
    return c


def gpu_pkg():
    c = Canvas()
    c.rect(1, 1, 14, 14, (55, 105, 65, 255))
    for i in range(2, 14, 2):
        c.set(i, 1, GOLD)
        c.set(i, 14, GOLD)
    c.rect(4, 4, 11, 11, (175, 180, 190, 255))
    c.rect(5, 5, 10, 10, (205, 210, 222, 255))
    c.rect(5, 5, 10, 5, (235, 240, 250, 255))
    c.rect(6, 8, 9, 8, (90, 200, 120, 255))
    for (x, y) in ((2, 3), (2, 6), (2, 9), (13, 4), (13, 7), (13, 10)):
        c.set(x, y, (200, 160, 110, 255))
    c.outline(factor=0.55)
    return c


def lcd_driver():
    c = Canvas()
    c.rect(1, 4, 14, 11, (215, 150, 50, 255))       # amber polyimide tape
    for x in range(2, 14):
        if x % 2 == 0:
            c.set(x, 4, GOLD)
            c.set(x, 11, GOLD)
    c.rect(5, 7, 10, 8, MOLD)
    c.rect(5, 7, 10, 7, (70, 70, 78, 255))
    c.outline(factor=0.6)
    return c


def partial(c, frame_col=(200, 170, 140), die_col=(110, 120, 150)):
    """Unfinished package: the right part is still a bare lead frame with a die."""
    out = Canvas()
    for y in range(16):
        for x in range(16):
            out.set(x, y, c.get(x, y))
    for y in range(16):
        for x in range(8, 16):
            if out.filled(x, y):
                col = out.get(x, y)
                if col[:3] in ((40, 40, 46), (36, 36, 42), (34, 34, 38), (70, 70, 78), (66, 66, 74), (72, 72, 80),
                               (26, 26, 30), (22, 22, 26)):
                    out.set(x, y, rgba(frame_col))
    out.rect(8, 6, 10, 9, rgba(die_col))
    out.set(9, 7, (235, 190, 70, 255))
    return out


VRAM_DOT = (200, 140, 240)
CHIP_ART = {
    "logic_chip": dip(4, 11, 5, 10, mark=(110, 110, 120)),
    "video_controller_chip": dip(1, 14, 4, 11, label=lambda c: (c.rect(5, 6, 10, 6, (160, 160, 170, 255)),
                                                                 c.rect(5, 8, 9, 8, (110, 110, 120, 255)))),
    "lcd_driver_chip": lcd_driver(),
    "dip_dram_chip": dip(2, 13, 5, 10),
    "soj_dram_chip": soj(),
    "tsop_dram_chip": tsop(),
    "stacked_dram_chip": stacked(),
    "bga_dram_chip": bga(),
    "dip_vram_chip": dip(2, 13, 5, 10, dot=VRAM_DOT, mark=(130, 100, 150)),
    "soj_vram_chip": soj(mark=(130, 100, 150), dot=VRAM_DOT),
    "tsop_vram_chip": tsop(mark=(130, 100, 150), dot=VRAM_DOT),
    "stacked_vram_chip": stacked(mark=(130, 100, 150), dot=VRAM_DOT),
    "bga_vram_chip": bga(sub=(70, 60, 110), mark=(150, 110, 170)),
    "graphics_chip": qfp(),
    "gpu_chip": gpu_pkg(),
}
for cid, art in CHIP_ART.items():
    save(art, ITEM, cid)
    save(partial(art), ITEM, "incomplete_" + cid)
print("v2 textures part 1 done")
exec(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), "gen_textures_v2b.py"), encoding="utf-8").read())
