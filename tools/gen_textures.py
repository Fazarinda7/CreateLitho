#!/usr/bin/env python3
"""
Procedural pixel-art texture generator for Create: Lithography.

All textures of the mod are produced by this script (no external art), so they can be tweaked
and regenerated at any time:

    python3 tools/gen_textures.py

Iridescent items (monocrystals, wafers, bare dies) are written as vertical animation strips with an
.mcmeta file (interpolated), giving a slowly travelling thin-film interference sheen that fits the
16x16 Minecraft look.
"""
import colorsys
import json
import math
import os
import random

from PIL import Image

ROOT = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources", "assets", "createlitho", "textures")
ITEM = os.path.join(ROOT, "item")
BLOCK = os.path.join(ROOT, "block")
os.makedirs(ITEM, exist_ok=True)
os.makedirs(BLOCK, exist_ok=True)

FRAMES = 24          # animation frames for iridescent textures
FRAMETIME = 3        # ticks per frame (interpolated) -> 3.6 s loop


# ----------------------------------------------------------------------------- helpers
def clamp(v, a=0, b=255):
    return max(a, min(b, int(round(v))))


def mix(c1, c2, t):
    return tuple(clamp(c1[i] + (c2[i] - c1[i]) * t) for i in range(len(c1)))


def shade(c, f):
    return tuple(clamp(c[i] * f) for i in range(3)) + ((c[3],) if len(c) > 3 else ())


def rgba(c, a=255):
    return (c[0], c[1], c[2], a)


def hsv(h, s, v):
    r, g, b = colorsys.hsv_to_rgb(h % 1.0, max(0, min(1, s)), max(0, min(1, v)))
    return (clamp(r * 255), clamp(g * 255), clamp(b * 255))


class Canvas:
    def __init__(self, w=16, h=16):
        self.w, self.h = w, h
        self.px = [[(0, 0, 0, 0) for _ in range(w)] for _ in range(h)]

    def set(self, x, y, c):
        if 0 <= x < self.w and 0 <= y < self.h:
            if len(c) == 3:
                c = c + (255,)
            self.px[y][x] = c

    def get(self, x, y):
        if 0 <= x < self.w and 0 <= y < self.h:
            return self.px[y][x]
        return (0, 0, 0, 0)

    def filled(self, x, y):
        return self.get(x, y)[3] > 0

    def rect(self, x0, y0, x1, y1, c):
        for y in range(y0, y1 + 1):
            for x in range(x0, x1 + 1):
                self.set(x, y, c)

    def outline(self, color=None, factor=0.45):
        """Darkens the outermost filled pixels (Minecraft-style item outline)."""
        edge = []
        for y in range(self.h):
            for x in range(self.w):
                if not self.filled(x, y):
                    continue
                for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    if not self.filled(x + dx, y + dy):
                        edge.append((x, y))
                        break
        for x, y in edge:
            c = self.get(x, y)
            self.set(x, y, color if color else shade(c, factor))

    def image(self):
        im = Image.new("RGBA", (self.w, self.h))
        for y in range(self.h):
            for x in range(self.w):
                im.putpixel((x, y), self.px[y][x])
        return im


def save(canvas_or_frames, folder, name, frametime=None):
    path = os.path.join(folder, name + ".png")
    if isinstance(canvas_or_frames, list):
        frames = canvas_or_frames
        im = Image.new("RGBA", (16, 16 * len(frames)))
        for i, fr in enumerate(frames):
            im.paste(fr.image(), (0, 16 * i))
        im.save(path)
        with open(path + ".mcmeta", "w") as f:
            json.dump({"animation": {"frametime": frametime or FRAMETIME, "interpolate": True}}, f, indent=2)
    else:
        canvas_or_frames.image().save(path)
        if os.path.exists(path + ".mcmeta"):
            os.remove(path + ".mcmeta")


def animated(fn, frames=FRAMES):
    return [fn(i / frames) for i in range(frames)]


def irid(x, y, t, sat=0.55, val=1.0, scale=0.05, ang=(1.0, 0.7)):
    """Thin-film interference colour travelling diagonally over time."""
    h = (x * ang[0] + y * ang[1]) * scale + t
    return hsv(h, sat, val)


def sheen(x, y, t, width=2.2, period=40.0):
    """A bright highlight band sweeping across the item."""
    d = ((x + y) - t * period) % period
    return max(0.0, 1.0 - abs(d - width) / width) if d < 2 * width else 0.0


# ----------------------------------------------------------------------------- shapes
def in_wafer(x, y, r=7.1, cx=7.5, cy=7.5):
    if (x - cx) ** 2 + (y - cy) ** 2 > r * r:
        return False
    if y >= 15:          # orientation flat
        return False
    return True


def wafer(t, base, irid_strength=0.5, sat=0.55, sheen_strength=0.6, saw=False, rim=None, grid=0, grid_style=None,
          grid_t=None, scale=0.05, seed=1):
    c = Canvas()
    rnd = random.Random(seed)
    for y in range(16):
        for x in range(16):
            if not in_wafer(x, y):
                continue
            col = base
            ir = irid(x, y, t, sat=sat, scale=scale)
            col = mix(col, ir, irid_strength)
            if saw and (x * 2 + y) % 5 == 0:
                col = shade(col, 0.88)
            s = sheen(x, y, t)
            if s > 0:
                col = mix(col, (255, 255, 255), s * sheen_strength)
            c.set(x, y, rgba(col))
    if grid:
        draw_die_grid(c, grid, t if grid_t is None else grid_t, grid_style)
    c.outline(factor=0.55)
    if rim:
        pass
    return c


def draw_die_grid(c, n, t, style):
    """Die grid on a wafer. style: 'latent' (faint lines), 'dies' (rainbow dies), 'half'."""
    cell = 14.0 / n
    for y in range(16):
        for x in range(16):
            if not c.filled(x, y):
                continue
            gx = (x - 1) / cell
            gy = (y - 1) / cell
            fx, fy = gx - math.floor(gx), gy - math.floor(gy)
            on_line = fx < 0.18 or fy < 0.18
            col = c.get(x, y)
            if style == "latent":
                if on_line:
                    c.set(x, y, mix(col, (255, 240, 200, 255), 0.35))
            elif style in ("dies", "half"):
                ix, iy = int(math.floor(gx)), int(math.floor(gy))
                if on_line:
                    c.set(x, y, shade(col, 0.55))
                else:
                    if style == "half" and (ix + iy) % 2 == 1:
                        continue
                    h = t + (ix * 0.13 + iy * 0.21) + (x + y) * 0.03
                    die = hsv(h, 0.65, 1.0)
                    c.set(x, y, rgba(mix(col[:3], die, 0.6)))


def capsule(x, y, a, b, r):
    ax, ay = a
    bx, by = b
    dx, dy = bx - ax, by - ay
    l2 = dx * dx + dy * dy
    tt = max(0, min(1, ((x - ax) * dx + (y - ay) * dy) / l2))
    px, py = ax + tt * dx, ay + tt * dy
    return math.hypot(x - px, y - py) <= r, tt, (x - px) * (-dy) + (y - py) * dx


def boule(t, base, light, irid_strength, clear=False):
    c = Canvas()
    a, b = (3.5, 12.5), (11.0, 5.0)
    for y in range(16):
        for x in range(16):
            inside, tt, side = capsule(x, y, a, b, 3.3)
            # cone shoulder towards the top-right, thin seed neck
            neck, tn, _ = capsule(x, y, (11.0, 5.0), (14.0, 2.0), 1.0)
            if not inside and not neck:
                continue
            if inside and tt > 0.85:
                r_allowed = 3.3 * (1 - (tt - 0.85) / 0.15 * 0.7)
                ins2, _, _ = capsule(x, y, a, b, r_allowed)
                if not ins2 and not neck:
                    continue
            # cylinder shading across the axis
            sn = side / (math.hypot(7.5, 7.5) * 3.3)
            f = 0.75 + 0.45 * max(-1, min(1, sn))
            col = shade(base, f)
            col = mix(col, irid(x, y, t, sat=0.6, scale=0.06), irid_strength)
            s = sheen(x, y, t, width=1.6, period=36)
            if s > 0:
                col = mix(col, light, s * 0.8)
            if clear and (x + 2 * y) % 7 == 0:
                col = mix(col, (255, 255, 255), 0.35)
            c.set(x, y, rgba(col))
    c.outline(factor=0.5)
    return c


def die(t, base, kind):
    c = Canvas()
    x0, y0, x1, y1 = 3, 3, 12, 12
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            col = mix(base, irid(x, y, t, sat=0.6, scale=0.07), 0.55)
            s = sheen(x, y, t, width=1.5, period=30)
            if s > 0:
                col = mix(col, (255, 255, 255), s * 0.7)
            c.set(x, y, rgba(col))
    gold = (235, 190, 70)
    # bond pads along the edges
    for i in range(x0 + 1, x1, 2):
        c.set(i, y0, gold)
        c.set(i, y1, gold)
        c.set(x0, i, gold)
        c.set(x1, i, gold)
    if kind == "dip":
        c.rect(5, 5, 7, 7, shade(base, 0.6))
        c.rect(8, 8, 10, 10, shade(base, 0.6))
        c.rect(8, 5, 10, 6, shade(base, 0.75))
    elif kind == "memory":
        for y in range(5, 11):
            for x in range(5, 11):
                if (x + y) % 2 == 0:
                    c.set(x, y, shade(c.get(x, y), 0.7))
    elif kind == "cpu":
        for (a, b) in ((5, 5), (8, 5), (5, 8), (8, 8)):
            c.rect(a, b, a + 1, b + 1, shade(c.get(a, b), 0.6))
        c.rect(5, 10, 10, 10, (210, 170, 255, 255))
    elif kind == "defective":
        for (x, y) in ((4, 9), (5, 8), (6, 8), (7, 7), (8, 6), (9, 6), (10, 5), (7, 8), (6, 10)):
            c.set(x, y, (40, 40, 40, 255))
    c.outline(factor=0.5)
    return c


# ----------------------------------------------------------------------------- iridescent items
SI = (70, 80, 100)
save(animated(lambda t: wafer(t, (140, 145, 155), irid_strength=0.12, sheen_strength=0.25, saw=True)), ITEM, "sliced_silicon_wafer")
save(animated(lambda t: wafer(t, SI, irid_strength=0.55, sheen_strength=0.75)), ITEM, "polished_silicon_wafer")
save(animated(lambda t: wafer(t, (95, 70, 170), irid_strength=0.7, sat=0.75, scale=0.08, sheen_strength=0.6)), ITEM, "oxidized_silicon_wafer")
save(animated(lambda t: wafer(t, (200, 120, 35), irid_strength=0.28, sat=0.5, sheen_strength=0.55)), ITEM, "coated_silicon_wafer")
for name, n in (("dip", 3), ("memory", 4), ("cpu", 5)):
    save(animated(lambda t, n=n: wafer(t, (200, 120, 35), irid_strength=0.28, sat=0.5, sheen_strength=0.5, grid=n,
                                       grid_style="latent")), ITEM, "exposed_wafer_" + name)
    save(animated(lambda t, n=n: wafer(t, SI, irid_strength=0.45, sheen_strength=0.7, grid=n, grid_style="dies")),
         ITEM, "patterned_wafer_" + name)
    save(wafer(0.3, (120, 110, 100), irid_strength=0.25, sheen_strength=0.0, grid=n, grid_style="half"), ITEM,
         "incomplete_wafer_" + name)
save(animated(lambda t: wafer(t, (150, 120, 60), irid_strength=0.75, sat=0.8, scale=0.12, sheen_strength=0.8)), ITEM, "multilayer_mirror")
save(wafer(0.6, (130, 110, 70), irid_strength=0.45, sat=0.6, scale=0.12, sheen_strength=0.0, grid=4, grid_style="half"), ITEM,
     "incomplete_multilayer_mirror")

save(animated(lambda t: boule(t, (75, 85, 110), (230, 240, 255), 0.5)), ITEM, "silicon_boule")
save(animated(lambda t: boule(t, (215, 215, 225), (255, 255, 255), 0.35, clear=True)), ITEM, "quartz_boule")
save(animated(lambda t: die(t, (90, 100, 125), "dip")), ITEM, "dip_processor_die")
save(animated(lambda t: die(t, (80, 95, 130), "memory")), ITEM, "memory_die")
save(animated(lambda t: die(t, (85, 80, 125), "cpu")), ITEM, "microprocessor_die")
save(die(0.0, (95, 95, 95), "defective"), ITEM, "defective_die")


def seed_crystal(t, base, light, irid_strength):
    c = Canvas()
    for y in range(16):
        for x in range(16):
            ins, tt, side = capsule(x, y, (5, 11), (11, 5), 1.6)
            tip, _, _ = capsule(x, y, (11, 5), (13, 3), 0.8)
            if not (ins or tip):
                continue
            col = shade(base, 0.85 + 0.3 * (1 if side > 0 else 0))
            col = mix(col, irid(x, y, t, sat=0.6, scale=0.08), irid_strength)
            if sheen(x, y, t, 1.4, 30) > 0:
                col = mix(col, light, 0.7)
            c.set(x, y, rgba(col))
    # holder clamp
    c.rect(3, 11, 5, 13, (110, 110, 115, 255))
    c.outline(factor=0.5)
    return c


save(animated(lambda t: seed_crystal(t, (75, 85, 110), (230, 240, 255), 0.5)), ITEM, "silicon_seed_crystal")
save(animated(lambda t: seed_crystal(t, (215, 215, 225), (255, 255, 255), 0.3)), ITEM, "quartz_seed_crystal")


# ----------------------------------------------------------------------------- static items
def lumps(base, hi, seed, count=6, dust=False):
    c = Canvas()
    rnd = random.Random(seed)
    if dust:
        for y in range(16):
            for x in range(16):
                dx, dy = (x - 7.5) / 6.5, (y - 11) / 4.5
                if dx * dx + dy * dy <= 1 and y <= 14:
                    v = rnd.random()
                    c.set(x, y, rgba(mix(base, hi, v * 0.6)))
        for _ in range(10):
            x, y = rnd.randint(3, 12), rnd.randint(6, 9)
            if (x - 7.5) ** 2 / 30 + (y - 9) ** 2 / 6 < 1:
                c.set(x, y, rgba(mix(base, hi, 0.4)))
    else:
        blobs = [(rnd.uniform(4, 11), rnd.uniform(5, 11), rnd.uniform(2.0, 3.4)) for _ in range(count)]
        for y in range(16):
            for x in range(16):
                for (bx, by, br) in blobs:
                    if (x - bx) ** 2 + (y - by) ** 2 <= br * br:
                        f = 0.8 + 0.35 * ((bx - x) + (by - y)) / (2 * br)
                        col = shade(base, f)
                        if rnd.random() < 0.15:
                            col = mix(col, hi, 0.6)
                        c.set(x, y, rgba(col))
                        break
    c.outline(factor=0.5)
    return c


save(lumps((80, 82, 90), (150, 170, 210), 3), ITEM, "metallurgical_silicon")
save(lumps((120, 125, 135), (190, 195, 205), 4, dust=True), ITEM, "silicon_dust")
save(lumps((150, 155, 168), (235, 240, 255), 7, count=8), ITEM, "polysilicon")


def plate(base, hi, film=None, pattern=None, border=None, rounded=True, sheen_t=None):
    c = Canvas()
    for y in range(2, 14):
        for x in range(2, 14):
            if rounded and (x, y) in ((2, 2), (13, 2), (2, 13), (13, 13)):
                continue
            col = mix(base, hi, ((13 - y) + (x - 2)) / 26 * 0.5)
            if film:
                col = film
            c.set(x, y, rgba(col))
    if border:
        for i in range(2, 14):
            for (x, y) in ((i, 2), (i, 13), (2, i), (13, i)):
                if c.filled(x, y):
                    c.set(x, y, rgba(border))
    if pattern:
        pattern(c)
    # glint
    for (x, y) in ((4, 4), (5, 4), (4, 5)):
        c.set(x, y, rgba(mix(c.get(x, y)[:3], (255, 255, 255), 0.6)))
    c.outline(factor=0.6)
    return c


save(plate((205, 200, 210), (245, 240, 250)), ITEM, "quartz_plate")
save(plate((220, 225, 240), (255, 255, 255), pattern=lambda c: [c.set(x, 14 - x, (255, 255, 255, 255)) for x in range(6, 12)]),
     ITEM, "polished_quartz_plate")
save(plate((60, 62, 70), (130, 135, 150), film=None), ITEM, "chrome_mask_blank")


def mask_pattern(n, line_col, bg_dark=True):
    def p(c):
        cell = 10 / n
        for y in range(3, 13):
            for x in range(3, 13):
                gx, gy = (x - 3) / cell, (y - 3) / cell
                fx, fy = gx - math.floor(gx), gy - math.floor(gy)
                if fx < 0.25 or fy < 0.25:
                    c.set(x, y, rgba(line_col))
                elif (int(x * 1.7 + y) % 3 == 0) and n >= 4:
                    c.set(x, y, rgba(mix(line_col, (40, 40, 50), 0.5)))
    return p


save(plate((55, 58, 66), (120, 125, 140), pattern=mask_pattern(3, (225, 225, 235))), ITEM, "dip_photomask")
save(plate((50, 52, 60), (110, 115, 130), border=(200, 170, 80), pattern=mask_pattern(4, (190, 225, 255))), ITEM, "memory_reticle")
save(plate((40, 40, 70), (100, 90, 150), border=(20, 20, 25), pattern=mask_pattern(5, (230, 180, 255))), ITEM, "cpu_euv_reticle")


def lens():
    c = Canvas()
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 7.5, y - 7.5)
            if d <= 6.3:
                col = mix((190, 220, 240), (250, 255, 255), max(0, 1 - d / 6.3))
                c.set(x, y, rgba(col, 230))
            if 5.4 <= d <= 6.6:
                c.set(x, y, (60, 60, 68, 255))
    for (x, y) in ((5, 4), (4, 5), (5, 5), (6, 4)):
        c.set(x, y, (255, 255, 255, 255))
    c.outline(factor=0.6)
    return c


save(lens(), ITEM, "optical_lens")


def device(body, accent, window, kind):
    c = Canvas()
    if kind == "laser":
        c.rect(1, 6, 14, 10, rgba(body))
        c.rect(1, 6, 14, 6, rgba(shade(body, 1.25)))
        c.rect(1, 10, 14, 10, rgba(shade(body, 0.7)))
        for x in (3, 6, 9, 12):
            c.rect(x, 5, x, 11, rgba(accent))
        c.rect(14, 7, 15, 9, rgba(window))
        c.set(15, 8, (255, 255, 255, 255))
        c.rect(5, 11, 6, 13, rgba(shade(body, 0.6)))
        c.rect(10, 11, 11, 13, rgba(shade(body, 0.6)))
    else:  # euv light source vessel
        for y in range(16):
            for x in range(16):
                d = math.hypot(x - 7.5, y - 7.0)
                if d <= 6.0:
                    c.set(x, y, rgba(shade(body, 0.8 + 0.4 * (7 - y) / 7)))
        for y in range(16):
            for x in range(16):
                d = math.hypot(x - 7.5, y - 7.0)
                if d <= 2.4:
                    c.set(x, y, rgba(mix(window, (255, 255, 255), max(0, 1 - d / 2.4))))
        c.rect(1, 6, 3, 8, rgba(accent))
        c.rect(6, 13, 9, 15, rgba(shade(body, 0.6)))
    c.outline(factor=0.5)
    return c


save(device((175, 135, 60), (120, 85, 40), (190, 120, 255), "laser"), ITEM, "excimer_laser")
save(device((70, 72, 80), (200, 60, 50), (230, 150, 255), "euv"), ITEM, "euv_light_source")


def coil(color, hub, thin=False):
    c = Canvas()
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 7.5, y - 7.5)
            if d <= 6.5:
                if d <= 2.2:
                    c.set(x, y, rgba(hub))
                else:
                    ring = int(d * (1.5 if thin else 1)) % 2
                    c.set(x, y, rgba(shade(color, 1.0 if ring else 0.75)))
    c.set(5, 5, rgba(mix(color, (255, 255, 255), 0.6)))
    c.outline(factor=0.5)
    # loose end
    for i in range(3):
        c.set(13 + i // 2, 13 + i, rgba(color))
    return c


save(coil((215, 120, 70), (110, 80, 60)), ITEM, "copper_wire")
save(coil((240, 200, 80), (90, 90, 100), thin=True), ITEM, "gold_bonding_wire")
save(coil((185, 188, 195), (70, 80, 160)), ITEM, "solder")


def resistor():
    c = Canvas()
    for i in range(16):
        c.set(i, 15 - i, (170, 170, 175, 255))
    for y in range(16):
        for x in range(16):
            ins, tt, side = capsule(x, y, (5, 10), (10, 5), 2.2)
            if ins:
                c.set(x, y, (215, 190, 140, 255) if side > 0 else (190, 165, 120, 255))
    bands = [(150, 80, 40), (20, 20, 20), (200, 40, 30), (230, 190, 60)]
    for k, col in enumerate(bands):
        p = 5.5 + k * 1.3
        for y in range(16):
            for x in range(16):
                if c.get(x, y)[:3] in ((215, 190, 140), (190, 165, 120)) and abs((x - (15 - y)) / 2 + 0 - 0) < 99:
                    if abs(((x + (15 - y)) / 2) - p) < 0.5:
                        c.set(x, y, rgba(col))
    c.outline(factor=0.55)
    return c


save(resistor(), ITEM, "resistor")


def capacitor():
    c = Canvas()
    c.rect(6, 11, 6, 15, (170, 170, 175, 255))
    c.rect(9, 11, 9, 15, (170, 170, 175, 255))
    for y in range(16):
        for x in range(16):
            if (x - 7.5) ** 2 / 25 + (y - 6.5) ** 2 / 25 <= 1 and y <= 11:
                f = 0.8 + 0.4 * (8 - x) / 8
                c.set(x, y, rgba(shade((70, 120, 200), f)))
    c.rect(5, 5, 5, 7, (150, 190, 240, 255))
    c.outline(factor=0.5)
    return c


save(capacitor(), ITEM, "capacitor")


def oscillator():
    c = Canvas()
    c.rect(5, 12, 5, 15, (170, 170, 175, 255))
    c.rect(10, 12, 10, 15, (170, 170, 175, 255))
    for y in range(3, 12):
        for x in range(2, 14):
            if (x in (2, 13)) and y in (3, 11):
                continue
            c.set(x, y, rgba(shade((200, 205, 215), 0.8 + 0.4 * (13 - x) / 12)))
    c.rect(2, 11, 13, 12, (150, 150, 160, 255))
    c.rect(4, 6, 11, 7, (120, 120, 130, 255))
    c.outline(factor=0.5)
    return c


save(oscillator(), ITEM, "crystal_oscillator")


def lead_frame():
    c = Canvas()
    col = (200, 170, 140)
    c.rect(1, 1, 14, 2, rgba(col))
    c.rect(1, 13, 14, 14, rgba(col))
    for x in range(2, 14, 2):
        c.rect(x, 3, x, 5, rgba(col))
        c.rect(x, 10, x, 12, rgba(col))
    c.rect(5, 6, 10, 9, rgba(shade(col, 1.1)))
    c.outline(factor=0.6)
    return c


save(lead_frame(), ITEM, "lead_frame")


def pellets():
    c = Canvas()
    rnd = random.Random(9)
    for (bx, by) in ((5, 6), (10, 5), (7, 10), (11, 10), (4, 11)):
        for y in range(16):
            for x in range(16):
                if (x - bx) ** 2 + (y - by) ** 2 <= 5:
                    c.set(x, y, rgba(shade((45, 45, 50), 0.8 + 0.5 * (bx - x + by - y) / 6)))
    c.outline(factor=0.5)
    return c


save(pellets(), ITEM, "molding_compound")


def substrate():
    c = Canvas()
    c.rect(2, 2, 13, 13, (90, 110, 60, 255))
    for y in range(3, 13, 2):
        for x in range(3, 13, 2):
            c.set(x, y, (230, 190, 80, 255))
    c.rect(6, 6, 9, 9, (70, 85, 50, 255))
    c.outline(factor=0.55)
    return c


save(substrate(), ITEM, "processor_substrate")


def ihs():
    c = Canvas()
    c.rect(2, 2, 13, 13, (175, 180, 190, 255))
    c.rect(4, 4, 11, 11, (205, 210, 220, 255))
    c.rect(4, 4, 11, 4, (230, 235, 245, 255))
    c.outline(factor=0.55)
    return c


save(ihs(), ITEM, "integrated_heat_spreader")


def dip_chip(partial=False):
    c = Canvas()
    for y in range(2, 14, 2):
        c.rect(3, y, 4, y, (200, 200, 205, 255))
        c.rect(11, y, 12, y, (200, 200, 205, 255))
    c.rect(5, 1, 10, 14, (40, 40, 45, 255))
    c.rect(5, 1, 10, 1, (70, 70, 78, 255))
    c.rect(7, 1, 8, 2, (25, 25, 28, 255))   # notch
    c.set(6, 3, (200, 200, 200, 255))
    c.rect(6, 6, 9, 6, (90, 90, 100, 255))
    if partial:
        c.rect(5, 7, 10, 14, (120, 115, 105, 255))
        c.rect(6, 9, 9, 12, (110, 120, 150, 255))
    c.outline(factor=0.6)
    return c


save(dip_chip(), ITEM, "dip_processor")
save(dip_chip(partial=True), ITEM, "incomplete_dip_processor")


def tsop(partial=False):
    c = Canvas()
    for x in range(3, 13, 2):
        c.rect(x, 3, x, 4, (200, 200, 205, 255))
        c.rect(x, 11, x, 12, (200, 200, 205, 255))
    c.rect(2, 5, 13, 10, (35, 35, 40, 255))
    c.rect(2, 5, 13, 5, (65, 65, 72, 255))
    c.set(3, 6, (200, 200, 200, 255))
    c.rect(6, 7, 10, 7, (100, 100, 110, 255))
    if partial:
        c.rect(7, 5, 13, 10, (120, 115, 105, 255))
        c.rect(8, 6, 11, 9, (110, 130, 160, 255))
    c.outline(factor=0.6)
    return c




def cpu(partial=False):
    c = Canvas()
    c.rect(1, 1, 14, 14, (60, 120, 70, 255))
    for i in range(2, 14, 2):
        c.set(i, 1, (230, 190, 80, 255))
        c.set(i, 14, (230, 190, 80, 255))
        c.set(1, i, (230, 190, 80, 255))
        c.set(14, i, (230, 190, 80, 255))
    if partial:
        c.rect(5, 5, 10, 10, (110, 100, 160, 255))
        c.rect(6, 6, 9, 9, (150, 140, 200, 255))
    else:
        c.rect(3, 3, 12, 12, (185, 190, 200, 255))
        c.rect(4, 4, 11, 11, (210, 215, 225, 255))
        c.rect(4, 4, 11, 4, (235, 240, 250, 255))
        c.rect(6, 8, 9, 8, (150, 155, 165, 255))
    c.outline(factor=0.55)
    return c


save(cpu(), ITEM, "microprocessor")
save(cpu(partial=True), ITEM, "incomplete_microprocessor")


def fiber():
    c = Canvas()
    for k in range(6):
        for i in range(12):
            x = 2 + i
            y = 4 + k * 1.5 + math.sin(i * 0.7 + k) * 0.8
            c.set(x, int(y), (235, 240, 245, 255) if k % 2 else (205, 215, 225, 255))
    c.rect(6, 3, 7, 13, (170, 150, 110, 255))
    c.outline(factor=0.7)
    return c


save(fiber(), ITEM, "glass_fiber")


def board(base, edge, traces=None, comps=None, holes=True):
    c = Canvas()
    c.rect(1, 2, 14, 13, rgba(base))
    for x in range(1, 15):
        c.set(x, 2, rgba(shade(base, 1.2)))
    if traces:
        for (x0, y0, x1, y1) in traces[1]:
            c.rect(x0, y0, x1, y1, rgba(traces[0]))
    if holes:
        for (x, y) in ((2, 3), (13, 3), (2, 12), (13, 12)):
            c.set(x, y, (40, 40, 40, 255))
    if comps:
        comps(c)
    c.outline(factor=0.55)
    return c


TRACES = [(3, 5, 9, 5), (9, 5, 9, 9), (4, 8, 4, 11), (4, 11, 11, 11), (11, 4, 11, 8), (6, 7, 7, 7)]
save(board((215, 200, 150), None, holes=False), ITEM, "pcb_laminate")
save(board((215, 130, 75), None, holes=False,
           comps=lambda c: [c.set(x, 4, (245, 180, 130, 255)) for x in range(3, 8)]), ITEM, "copper_clad_laminate")
save(board((40, 130, 60), None, traces=((190, 170, 90), TRACES)), ITEM, "bare_green_pcb")
save(board((120, 120, 70), None, traces=((215, 130, 75), TRACES)), ITEM, "incomplete_green_pcb")
save(board((40, 70, 160), None, traces=((200, 200, 210), TRACES + [(6, 9, 8, 9), (3, 3, 3, 6)])), ITEM, "bare_blue_pcb")
save(board((90, 100, 130), None, traces=((215, 130, 75), TRACES)), ITEM, "incomplete_blue_pcb")


def green_board_comps(c):
    # DIP processor
    c.rect(5, 4, 8, 10, (35, 35, 40, 255))
    for y in range(5, 10, 2):
        c.set(4, y, (200, 200, 205, 255))
        c.set(9, y, (200, 200, 205, 255))
    c.set(6, 5, (190, 190, 190, 255))
    # resistor, capacitor, oscillator
    c.rect(11, 4, 12, 4, (215, 190, 140, 255))
    c.rect(11, 6, 12, 7, (70, 120, 200, 255))
    c.rect(10, 9, 13, 10, (200, 205, 215, 255))
    c.rect(3, 12, 6, 12, (190, 170, 90, 255))


def blue_board_comps(c):
    c.rect(3, 4, 8, 9, (60, 120, 70, 255))
    c.rect(4, 5, 7, 8, (205, 210, 220, 255))
    c.rect(10, 4, 13, 5, (35, 35, 40, 255))
    c.rect(10, 7, 13, 8, (35, 35, 40, 255))
    c.rect(3, 11, 4, 12, (70, 120, 200, 255))
    c.rect(6, 11, 9, 12, (200, 205, 215, 255))
    c.rect(11, 10, 13, 12, (200, 200, 210, 255))


save(board((40, 130, 60), None, traces=((190, 170, 90), TRACES), comps=green_board_comps), ITEM, "green_circuit_board")
save(board((40, 130, 60), None, traces=((190, 170, 90), TRACES),
           comps=lambda c: c.rect(5, 4, 8, 10, (35, 35, 40, 255))), ITEM, "incomplete_green_circuit_board")
save(board((40, 70, 160), None, traces=((200, 200, 210), TRACES), comps=blue_board_comps), ITEM, "blue_circuit_board")
save(board((40, 70, 160), None, traces=((200, 200, 210), TRACES),
           comps=lambda c: c.rect(3, 4, 8, 9, (60, 120, 70, 255))), ITEM, "incomplete_blue_circuit_board")


def bucket_overlay(col):
    c = Canvas()
    for x in range(5, 11):
        c.set(x, 2, rgba(shade(col, 1.15)))
        c.set(x, 5, rgba(shade(col, 0.8)))
    for y in (3, 4):
        for x in range(3, 13):
            c.set(x, y, rgba(shade(col, 1.0 if (x + y) % 3 else 1.2)))
    return c


save(bucket_overlay((225, 215, 90)), ITEM, "sulfuric_acid_bucket_fluid")
save(bucket_overlay((200, 80, 30)), ITEM, "photoresist_bucket_fluid")


# ----------------------------------------------------------------------------- block textures
def metal(base, seed, noise=0.08, border=True, rivets=False):
    c = Canvas()
    rnd = random.Random(seed)
    for y in range(16):
        for x in range(16):
            col = shade(base, 1 + rnd.uniform(-noise, noise))
            if border and (x in (0, 15) or y in (0, 15)):
                col = shade(base, 0.7)
            if border and (x == 1 or y == 1):
                col = shade(base, 1.18)
            c.set(x, y, rgba(col))
    if rivets:
        for (x, y) in ((2, 2), (13, 2), (2, 13), (13, 13)):
            c.set(x, y, rgba(shade(base, 1.4)))
    return c


save(metal((185, 145, 70), 1, rivets=True), BLOCK, "mask_frame")
save(metal((150, 152, 158), 2, noise=0.04, border=False), BLOCK, "pull_rod")
save(metal((225, 228, 235), 3, noise=0.05, border=False), BLOCK, "tin_droplet")


def stage():
    c = metal((48, 50, 58), 4, noise=0.05)
    for r in (3, 5.5):
        for a in range(64):
            x = int(7.5 + r * math.cos(a / 64 * 2 * math.pi))
            y = int(7.5 + r * math.sin(a / 64 * 2 * math.pi))
            c.set(x, y, (30, 32, 38, 255))
    return c


save(stage(), BLOCK, "wafer_stage")


def die_pattern():
    c = Canvas()
    w = (255, 255, 255)
    for i in range(16):
        c.set(i, 0, rgba(w, 255))
        c.set(i, 15, rgba(w, 255))
        c.set(0, i, rgba(w, 255))
        c.set(15, i, rgba(w, 255))
    for y in range(1, 15):
        for x in range(1, 15):
            c.set(x, y, rgba(w, 90))
    for (x0, y0, x1, y1) in ((2, 2, 6, 6), (9, 2, 13, 4), (9, 6, 13, 6), (2, 9, 13, 9), (2, 11, 5, 13), (8, 11, 13, 13)):
        c.rect(x0, y0, x1, y1, rgba(w, 220))
    return c


save(die_pattern(), BLOCK, "die_pattern")


def crystal_surface(t, base, light, strength):
    c = Canvas()
    for y in range(16):
        for x in range(16):
            f = 0.85 + 0.3 * math.sin(x / 15 * math.pi)
            col = shade(base, f)
            col = mix(col, irid(x, y, t, sat=0.6, scale=0.06, ang=(0.3, 1.0)), strength)
            s = sheen(x, y * 0.3, t, width=1.5, period=20)
            if s > 0:
                col = mix(col, light, s * 0.7)
            c.set(x, y, rgba(col))
    return c


save(animated(lambda t: crystal_surface(t, (70, 80, 105), (230, 240, 255), 0.5)), BLOCK, "silicon_crystal")
save(animated(lambda t: crystal_surface(t, (210, 212, 225), (255, 255, 255), 0.3)), BLOCK, "quartz_crystal")


def panel(kind):
    c = metal((70, 72, 80), 5 + len(kind), noise=0.05)
    if kind == "aligner":
        for (cx, cy, col) in ((4, 5, (230, 230, 220)), (11, 5, (230, 230, 220))):
            for y in range(16):
                for x in range(16):
                    if (x - cx) ** 2 + (y - cy) ** 2 <= 5:
                        c.set(x, y, rgba(col))
            c.set(cx, cy - 1, (200, 40, 30, 255))
            c.set(cx, cy, (30, 30, 30, 255))
        c.rect(3, 10, 12, 12, (30, 35, 30, 255))
        for x in range(4, 12, 2):
            c.set(x, 11, (90, 220, 120, 255))
    elif kind == "laser":
        c.rect(5, 5, 10, 9, (30, 25, 45, 255))
        c.rect(6, 6, 9, 8, (140, 90, 220, 255))
        for y in (11, 13):
            c.rect(2, y, 13, y, (40, 42, 48, 255))
        c.set(2, 2, (255, 170, 40, 255))
        c.set(4, 2, (90, 220, 120, 255))
    elif kind == "lamp":
        for y in range(16):
            for x in range(16):
                d = math.hypot(x - 7.5, y - 7.5)
                if d < 5:
                    c.set(x, y, rgba(mix((120, 100, 180), (220, 210, 255), max(0, 1 - d / 5))))
                elif d < 6:
                    c.set(x, y, (40, 40, 45, 255))
    elif kind == "lens_column":
        c = metal((30, 30, 34), 9, noise=0.04, border=False)
        for y in (2, 7, 12):
            c.rect(0, y, 15, y, (75, 75, 85, 255))
        c.rect(0, 4, 15, 4, (180, 30, 30, 255))
    elif kind == "lens_bottom":
        c = metal((30, 30, 34), 9, noise=0.04, border=False)
        for y in range(16):
            for x in range(16):
                d = math.hypot(x - 7.5, y - 7.5)
                if d < 5.5:
                    c.set(x, y, rgba(mix((60, 80, 110), (170, 210, 240), max(0, 1 - d / 5.5))))
    elif kind == "euv_vessel":
        c = metal((55, 58, 64), 11, noise=0.04)
        for y in range(16):
            for x in range(16):
                if math.hypot(x - 7.5, y - 7.5) < 3:
                    c.set(x, y, (25, 20, 35, 255))
        c.rect(1, 13, 14, 13, (230, 190, 40, 255))
        for x in range(1, 15, 3):
            c.set(x, 13, (25, 25, 25, 255))
    elif kind == "collector":
        for y in range(16):
            for x in range(16):
                d = math.hypot(x - 7.5, y - 7.5)
                col = hsv(0.08 + d * 0.06, 0.55, 0.95)
                c.set(x, y, rgba(col))
    elif kind == "heater":
        c = metal((120, 70, 40), 13, noise=0.05, border=False)
        for y in range(1, 16, 3):
            c.rect(0, y, 15, y, (230, 120, 50, 255))
    elif kind == "chuck":
        c = metal((40, 42, 48), 14, noise=0.04)
        for y in range(16):
            for x in range(16):
                if math.hypot(x - 7.5, y - 7.5) < 6 and (x + y) % 4 == 0:
                    c.set(x, y, (28, 30, 34, 255))
    elif kind == "optics":
        c = metal((45, 48, 56), 15, noise=0.04)
        c.rect(3, 3, 12, 6, (225, 225, 230, 255))
        c.rect(4, 4, 11, 5, (40, 40, 60, 255))
        c.set(13, 12, (90, 220, 120, 255))
    return c


for k in ("aligner", "laser", "lamp", "lens_column", "lens_bottom", "euv_vessel", "collector", "heater", "chuck", "optics"):
    save(panel(k), BLOCK, k + ("_panel" if k in ("aligner", "laser") else ""))


# ----------------------------------------------------------------------------- mod logo
def logo():
    big = Image.new("RGBA", (128, 128), (24, 26, 32, 255))
    w = wafer(0.15, SI, irid_strength=0.45, sheen_strength=0.7, grid=4, grid_style="dies").image().resize((112, 112), Image.NEAREST)
    big.paste(w, (8, 8), w)
    return big


logo().save(os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources", "logo.png"))
print("textures generated")


# ----------------------------------------------------------------------------- incomplete masks (appended)
def half_mask(pattern_fn, base, hi, border=None):
    c = plate(base, hi, border=border, pattern=pattern_fn)
    # unfinished right half still covered with orange resist
    for y in range(3, 13):
        for x in range(8, 13):
            if c.filled(x, y):
                c.set(x, y, rgba(mix(c.get(x, y)[:3], (210, 120, 40), 0.65)))
    return c


save(half_mask(mask_pattern(3, (225, 225, 235)), (55, 58, 66), (120, 125, 140)), ITEM, "incomplete_dip_photomask")
save(half_mask(mask_pattern(4, (190, 225, 255)), (50, 52, 60), (110, 115, 130), border=(200, 170, 80)), ITEM, "incomplete_memory_reticle")
save(half_mask(mask_pattern(5, (230, 180, 255)), (40, 40, 70), (100, 90, 150), border=(20, 20, 25)), ITEM, "incomplete_cpu_euv_reticle")
print("incomplete masks generated")
