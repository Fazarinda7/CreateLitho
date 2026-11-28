#!/usr/bin/env python3
"""
Generates every JSON resource of Create: Lithography (models, blockstates, loot tables, tags, recipes, lang).

    python3 tools/gen_data.py

Kept as a plain script instead of NeoForge datagen so it runs without starting Minecraft.
"""
import json
import os
import shutil

MOD = "createlitho"
RES = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources")
ASSETS = os.path.join(RES, "assets", MOD)
DATA = os.path.join(RES, "data")


def write(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(obj, f, indent=2, ensure_ascii=False)
        f.write("\n")


# clean generated folders (textures are produced by gen_textures.py and are left alone)
for d in (os.path.join(ASSETS, "models"), os.path.join(ASSETS, "blockstates"), os.path.join(ASSETS, "lang"),
          os.path.join(DATA, MOD), os.path.join(DATA, "minecraft"), os.path.join(DATA, "c"), os.path.join(DATA, "create")):
    shutil.rmtree(d, ignore_errors=True)

# ============================================================================ items
SIMPLE_ITEMS = """metallurgical_silicon silicon_dust polysilicon silicon_seed_crystal quartz_seed_crystal silicon_boule quartz_boule
sliced_silicon_wafer polished_silicon_wafer oxidized_silicon_wafer coated_silicon_wafer exposed_wafer_dip exposed_wafer_memory
exposed_wafer_cpu incomplete_wafer_dip incomplete_wafer_memory incomplete_wafer_cpu patterned_wafer_dip patterned_wafer_memory
patterned_wafer_cpu dip_processor_die memory_die microprocessor_die defective_die quartz_plate polished_quartz_plate optical_lens
chrome_mask_blank incomplete_dip_photomask incomplete_memory_reticle incomplete_cpu_euv_reticle dip_photomask memory_reticle
cpu_euv_reticle incomplete_multilayer_mirror multilayer_mirror excimer_laser euv_light_source copper_wire gold_bonding_wire solder
resistor capacitor crystal_oscillator lead_frame molding_compound processor_substrate integrated_heat_spreader
incomplete_dip_processor dip_processor incomplete_microprocessor microprocessor glass_fiber
pcb_laminate copper_clad_laminate incomplete_green_pcb bare_green_pcb incomplete_blue_pcb bare_blue_pcb
incomplete_green_circuit_board green_circuit_board incomplete_blue_circuit_board blue_circuit_board""".split()
MACHINES = ["crystal_grower", "contact_aligner", "duv_stepper", "euv_scanner", "sputter_chamber", "fan_filter_unit",
            "filter_screen", "soldering_station",
            "computer_case", "monitor", "keyboard", "mouse", "power_supply", "server_power_supply",
            "power_cable", "video_cable", "lithlink_cable"]
FLUIDS = ["sulfuric_acid", "photoresist", "magnetic_slurry", "liquid_crystal"]

import sys  # noqa: E402
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from v2_items import ITEMS as V2_ITEMS, MASKS  # noqa: E402
V2_IDS = [i[0] for i in V2_ITEMS]
# hand-registered v0.2 items (own classes / models)
EQUIPMENT = ["lab_coat", "lab_goggles", "heart_glasses", "soldering_iron"]
SIMPLE_ITEMS += V2_IDS

for it in SIMPLE_ITEMS:
    tex = os.path.join(ASSETS, "textures", "item", it + ".png")
    assert os.path.exists(tex), "missing texture " + tex
    write(os.path.join(ASSETS, "models", "item", it + ".json"),
          {"parent": "minecraft:item/generated", "textures": {"layer0": f"{MOD}:item/{it}"}})

for fl in FLUIDS:
    write(os.path.join(ASSETS, "models", "item", fl + "_bucket.json"),
          {"parent": "minecraft:item/generated",
           "textures": {"layer0": "minecraft:item/bucket", "layer1": f"{MOD}:item/{fl}_bucket_fluid"}})
    write(os.path.join(ASSETS, "blockstates", fl + ".json"), {"variants": {"": {"model": f"{MOD}:block/{fl}"}}})
    write(os.path.join(ASSETS, "models", "block", fl + ".json"), {"textures": {"particle": "minecraft:block/water_still"}})


# ============================================================================ block models
def box(frm, to, tex, faces=None, skip=()):
    """Cuboid element. tex = default texture variable, faces = {dir: var} overrides, skip = culled faces."""
    faces = faces or {}
    x0, y0, z0 = frm
    x1, y1, z1 = to

    def uv(d):
        if d in ("up", "down"):
            return [x0, z0, x1, z1]
        if d in ("north", "south"):
            return [16 - x1 if d == "north" else x0, 16 - y1, 16 - x0 if d == "north" else x1, 16 - y0]
        return [z0 if d == "west" else 16 - z1, 16 - y1, z1 if d == "west" else 16 - z0, 16 - y0]

    el = {"from": list(frm), "to": list(to), "faces": {}}
    for d in ("north", "south", "east", "west", "up", "down"):
        if d in skip:
            continue
        u = [round(max(0, min(16, v)), 3) for v in uv(d)]
        el["faces"][d] = {"uv": u, "texture": "#" + faces.get(d, tex)}
    return el


def back_plate(tex):
    """Back face (south) with a hole for the Create shaft that is rendered by the BER."""
    return [
        box((0, 0, 15), (16, 5, 16), tex),
        box((0, 11, 15), (16, 16, 16), tex),
        box((0, 5, 15), (5, 11, 16), tex),
        box((11, 5, 15), (16, 11, 16), tex),
        # recessed bearing behind the hole
        box((5, 5, 14.5), (11, 11, 15), "axis"),   # closed: nothing shows through on the working side
    ]


def machine_model(name, textures, elements):
    write(os.path.join(ASSETS, "models", "block", name + ".json"),
          {"parent": "minecraft:block/block", "textures": textures, "elements": elements})
    write(os.path.join(ASSETS, "models", "item", name + ".json"), {"parent": f"{MOD}:block/{name}"})
    write(os.path.join(ASSETS, "blockstates", name + ".json"), {"variants": {
        f"facing={d}": ({"model": f"{MOD}:block/{name}", "y": r} if r else {"model": f"{MOD}:block/{name}"})
        for d, r in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}})


# --- Crystal grower (Czochralski puller). Must match CrystalGrowerRenderer:
#     crucible inner x5.4-10.6 z2.9-8.1, melt y6.02, rod top y12.9, front = north
machine_model("crystal_grower", {
    "particle": "create:block/copper_casing", "casing": "create:block/copper_casing",
    "heater": f"{MOD}:block/heater", "quartz": "minecraft:block/quartz_block_bottom",
    "rod": f"{MOD}:block/pull_rod", "axis": "create:block/axis", "panel": f"{MOD}:block/optics",
}, [
    box((0, 0, 0), (16, 4, 10), "casing"),
    box((4.4, 4, 1.9), (11.6, 7, 2.9), "heater", {"up": "quartz"}),
    box((4.4, 4, 8.1), (11.6, 7, 9.1), "heater", {"up": "quartz"}),
    box((4.4, 4, 2.9), (5.4, 7, 8.1), "heater", {"up": "quartz"}),
    box((10.6, 4, 2.9), (11.6, 7, 8.1), "heater", {"up": "quartz"}),
    box((5.4, 4, 2.9), (10.6, 4.5, 8.1), "quartz", skip=("down",)),
    box((1, 0, 10), (15, 16, 15), "casing", {"north": "panel"}),
    box((6, 13, 2), (10, 16, 10), "casing", {"down": "rod"}),
    box((5, 12, 4), (11, 13, 7), "rod"),            # seed-chuck guide / rotation bearing
] + back_plate("casing"))

# --- Contact aligner. Must match PhotolithographRenderer (wafer y6.03, mask frame 3.9-12.1 / 2.6-10.4, lamp y12)
machine_model("contact_aligner", {
    "particle": "create:block/andesite_casing", "casing": "create:block/andesite_casing",
    "panel": f"{MOD}:block/aligner_panel", "chuck": f"{MOD}:block/chuck", "lamp": f"{MOD}:block/lamp",
    "axis": "create:block/axis",
}, [
    box((0, 0, 0), (16, 6, 11), "casing", {"north": "panel", "up": "chuck"}),
    box((0, 0, 11), (16, 16, 15), "casing"),
    box((2, 12, 2.5), (14, 16, 11), "casing", {"down": "lamp"}),
] + back_plate("casing"))

# --- DUV stepper (wafer y5.03, lens bottom y8 at x8 z6.5, laser window on tower face z12, reticle on top y16)
machine_model("duv_stepper", {
    "particle": "create:block/brass_casing", "casing": "create:block/brass_casing",
    "iron": "create:block/industrial_iron_block", "laser": f"{MOD}:block/laser_panel",
    "lens": f"{MOD}:block/lens_column", "lens_bottom": f"{MOD}:block/lens_bottom", "optics": f"{MOD}:block/optics",
    "axis": "create:block/axis",
}, [
    box((0, 0, 0), (16, 4.45, 12), "casing", {"up": "iron", "north": "optics"}),
    box((0, 0, 12), (16, 16, 15), "casing", {"north": "laser"}),
    box((1, 13, 1), (15, 16, 12), "casing", {"up": "iron"}),
    box((5.5, 8, 4), (10.5, 13, 9), "lens", {"down": "lens_bottom"}, skip=("up",)),
] + back_plate("casing"))

# --- EUV scanner (wafer y3.93, source focus x4 y7 z12, optics bottom y9 around x10 z7, reticle on top)
machine_model("euv_scanner", {
    "particle": "create:block/industrial_iron_block", "iron": "create:block/industrial_iron_block",
    "vessel": f"{MOD}:block/euv_vessel", "collector": f"{MOD}:block/collector", "lens": f"{MOD}:block/lens_column",
    "lens_bottom": f"{MOD}:block/lens_bottom", "laser": f"{MOD}:block/laser_panel", "chuck": f"{MOD}:block/chuck",
    "axis": "create:block/axis",
}, [
    box((0, 0, 0), (16, 3.4, 15), "iron", {"up": "chuck"}),
    # source vessel (open frame so the droplets and the plasma are visible)
    box((1.5, 3.4, 9.5), (2.5, 13.5, 10.5), "vessel"),
    box((6.5, 3.4, 9.5), (7.5, 13.5, 10.5), "vessel"),
    box((1.5, 3.4, 14.5), (7.5, 13.5, 15), "vessel"),
    box((1.5, 4.5, 10.5), (2.0, 10, 14.5), "vessel", {"east": "collector"}),
    box((1.5, 13.5, 9.5), (7.5, 15, 15), "vessel"),
    box((2.5, 3.4, 10.5), (5.5, 4.2, 13.5), "vessel", skip=("down",)),
    # CO2 drive laser
    box((10, 5.5, 10.5), (15, 8.5, 13.5), "iron", {"west": "laser"}),
    # projection optics + reticle stage
    box((7, 9, 4), (13, 13, 10), "lens", {"down": "lens_bottom"}, skip=("up",)),
    box((7.5, 13, 1.5), (14.5, 16, 11), "iron"),
] + back_plate("iron"))

# ---------------------------------------------------------------- v0.2: equipment item models
write(os.path.join(ASSETS, "models", "item", "lab_coat.json"),
      {"parent": "minecraft:item/generated",
       "textures": {"layer0": f"{MOD}:item/lab_coat", "layer1": f"{MOD}:item/lab_coat_overlay"}})
for it in ("lab_goggles", "heart_glasses"):
    write(os.path.join(ASSETS, "models", "item", it + ".json"),
          {"parent": "minecraft:item/generated", "textures": {"layer0": f"{MOD}:item/{it}"}})
write(os.path.join(ASSETS, "models", "item", "soldering_iron.json"),
      {"parent": "minecraft:item/handheld", "textures": {"layer0": f"{MOD}:item/soldering_iron"}})

# ---------------------------------------------------------------- v0.2: GeneratedItems.java
JAVA_REG = os.path.join(os.path.dirname(__file__), "..", "src", "main", "java", "dev", "createlitho", "registry")


def java_const(i):
    c = i.upper()
    return ("ITEM_" + c) if c[0].isdigit() else c


lines = []
for (iid, kind, rarity, *_rest) in V2_ITEMS:
    parts = kind.split(":")
    if parts[0] == "simple":
        expr = f'ModItems.simple("{iid}", Rarity.{rarity})'
        typ = "Item"
    elif parts[0] == "described":
        expr = f'ModItems.described("{iid}", Rarity.{rarity})'
        typ = "Item"
    elif parts[0] == "seq":
        expr = f'ModItems.sequenced("{iid}")'
        typ = "SequencedAssemblyItem"
    elif parts[0] == "mask":
        expr = f'ModItems.mask("{iid}", {parts[1]}, {parts[2]}, Rarity.{rarity})'
        typ = "PhotomaskItem"
    elif parts[0] == "filter":
        expr = (f'ModItems.add(ModItems.ITEMS.register("{iid}", () -> new FilterItem(new Item.Properties()'
                f'.durability({parts[2]}).rarity(Rarity.{rarity}), Cleanliness.{parts[1]})))')
        typ = "FilterItem"
    elif parts[0] == "target":
        expr = (f'ModItems.add(ModItems.ITEMS.register("{iid}", () -> new SputterTargetItem(new Item.Properties()'
                f'.durability({parts[1]}).rarity(Rarity.{rarity}))))')
        typ = "SputterTargetItem"
    elif parts[0] == "floppy":
        expr = (f'ModItems.add(ModItems.ITEMS.register("{iid}", () -> new FloppyDiskItem(new Item.Properties()'
                f'.rarity(Rarity.{rarity}), "{parts[1]}", {parts[2]})))')
        typ = "FloppyDiskItem"
    elif parts[0] == "hdd":
        expr = (f'ModItems.add(ModItems.ITEMS.register("{iid}", () -> new HardDriveItem(new Item.Properties()'
                f'.rarity(Rarity.{rarity}), {parts[1]})))')
        typ = "HardDriveItem"
    else:
        raise ValueError(kind)
    lines.append(f"    public static final DeferredItem<{typ}> {java_const(iid)} = {expr};")
java = """// GENERATED by tools/gen_data.py from tools/v2_items.py - do not edit by hand.
package dev.createlitho.registry;

import com.simibubi.create.content.processing.sequenced.SequencedAssemblyItem;
import dev.createlitho.computer.storage.FloppyDiskItem;
import dev.createlitho.computer.storage.HardDriveItem;
import dev.createlitho.content.clean.Cleanliness;
import dev.createlitho.content.clean.FilterItem;
import dev.createlitho.content.item.PhotomaskItem;
import dev.createlitho.content.sputter.SputterTargetItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.neoforge.registries.DeferredItem;

@SuppressWarnings("unused")
public final class GeneratedItems {
""" + "\n".join(lines) + """

    /** Forces class initialisation (registration order = creative tab order). */
    static void init() {}

    private GeneratedItems() {}
}
"""
with open(os.path.join(JAVA_REG, "GeneratedItems.java"), "w", encoding="utf-8") as f:
    f.write(java)
print(len(lines), "generated items")


# --- Sputter chamber (v0.2). Must match SputterChamberRenderer: window x5-11 y5-11 at z2, platform y5, target y11
machine_model("sputter_chamber", {
    "particle": "create:block/copper_casing", "casing": "create:block/copper_casing",
    "chamber": f"{MOD}:block/sputter_chamber", "lid": f"{MOD}:block/magnetron", "pump": f"{MOD}:block/turbo_pump",
    "inner": f"{MOD}:block/chamber_inner", "axis": "create:block/axis",
}, [
    box((0, 0, 0), (16, 4, 15), "casing"),
    # chamber walls around the viewport (front z2)
    box((3, 4, 2), (5, 12, 13), "chamber", {"east": "inner"}),
    box((11, 4, 2), (13, 12, 13), "chamber", {"west": "inner"}),
    box((5, 4, 2), (11, 5, 13), "inner", {"north": "chamber"}),
    box((5, 11, 2), (11, 12, 13), "chamber", {"down": "inner"}),
    box((5, 5, 11), (11, 11, 13), "inner"),
    # magnetron lid with the cooling-water block
    box((3.5, 12, 2.5), (12.5, 14, 12.5), "lid"),
    box((6, 14, 5), (10, 15.5, 10), "lid"),
    # turbomolecular pump on the side
    box((13, 4, 4), (15.5, 10, 10), "pump"),
    box((0.5, 4, 5), (3, 8, 12), "casing"),
    box((0, 4, 13), (16, 16, 15), "casing"),
] + back_plate("casing"))

# --- Fan filter unit (ceiling). The shaft enters from the top, impeller + filter are rendered by the BER
write(os.path.join(ASSETS, "models", "block", "fan_filter_unit.json"), {
    "parent": "minecraft:block/block", "render_type": "minecraft:cutout",
    "textures": {"particle": f"{MOD}:block/ffu_side", "side": f"{MOD}:block/ffu_side", "top": f"{MOD}:block/ffu_top",
                 "grille": f"{MOD}:block/ffu_grille", "inner": f"{MOD}:block/chamber_inner"},
    "elements": [
        box((0, 0, 0), (16, 1, 16), "grille", {"up": "grille"}),
        box((0, 1, 0), (16, 16, 1), "side", {"south": "inner"}),
        box((0, 1, 15), (16, 16, 16), "side", {"north": "inner"}),
        box((0, 1, 1), (1, 16, 15), "side", {"east": "inner"}),
        box((15, 1, 1), (16, 16, 15), "side", {"west": "inner"}),
        box((1, 15, 1), (16 - 1, 16, 15), "top", {"down": "inner"}),
    ]})
write(os.path.join(ASSETS, "models", "item", "fan_filter_unit.json"), {"parent": f"{MOD}:block/fan_filter_unit"})
write(os.path.join(ASSETS, "blockstates", "fan_filter_unit.json"), {"variants": {"": {"model": f"{MOD}:block/fan_filter_unit"}}})

# --- Filter screen: frame + pleated mesh in the middle (air passes, fan catalyst for the air shower)
write(os.path.join(ASSETS, "models", "block", "filter_screen.json"), {
    "parent": "minecraft:block/block", "render_type": "minecraft:cutout",
    "textures": {"particle": f"{MOD}:block/filter_frame", "frame": f"{MOD}:block/filter_frame",
                 "mesh": f"{MOD}:block/filter_mesh"},
    "elements": [
        box((0, 0, 0), (16, 2, 16), "frame"), box((0, 14, 0), (16, 16, 16), "frame"),
        box((0, 2, 0), (2, 14, 2), "frame"), box((14, 2, 0), (16, 14, 2), "frame"),
        box((0, 2, 14), (2, 14, 16), "frame"), box((14, 2, 14), (16, 14, 16), "frame"),
        box((0.5, 2, 7.5), (15.5, 14, 8.5), "mesh"),
        box((7.5, 2, 0.5), (8.5, 14, 15.5), "mesh"),
    ]})
write(os.path.join(ASSETS, "models", "item", "filter_screen.json"), {"parent": f"{MOD}:block/filter_screen"})
write(os.path.join(ASSETS, "blockstates", "filter_screen.json"), {"variants": {"": {"model": f"{MOD}:block/filter_screen"}}})

# --- Soldering station: wooden bench, iron in its holder, PCB vise, magnifier lamp
machine_model("soldering_station", {
    "particle": "minecraft:block/spruce_planks", "wood": "minecraft:block/spruce_planks",
    "top": f"{MOD}:block/solder_bench_top", "unit": f"{MOD}:block/solder_unit", "metal": "create:block/brass_casing",
    "lamp": f"{MOD}:block/magnifier", "pcb": f"{MOD}:block/solder_pcb",
}, [
    box((0, 10, 0), (16, 12, 16), "wood", {"up": "top"}),
    box((1, 0, 1), (3, 10, 3), "wood"), box((13, 0, 1), (15, 10, 3), "wood"),
    box((1, 0, 13), (3, 10, 15), "wood"), box((13, 0, 13), (15, 10, 15), "wood"),
    box((1, 3, 3), (3, 4.5, 13), "wood"), box((13, 3, 3), (15, 4.5, 13), "wood"),
    # temperature controlled unit with the iron stand
    box((10.5, 12, 9), (15, 14.5, 14), "unit"),
    box((11.5, 14.5, 10.5), (13.5, 15, 12.5), "metal"),
    # PCB vise and a board
    box((4, 12, 4), (10, 12.6, 9), "metal"),
    box((4.5, 12.6, 4.5), (9.5, 12.9, 8.5), "pcb", {"up": "pcb"}),
    # magnifier lamp arm
    box((2, 12, 12), (3.2, 16, 13.2), "metal"),
    box((2.4, 15, 6.5), (3, 15.6, 12.5), "metal"),
    box((2.8, 13.8, 4.2), (8.2, 14.6, 9.6), "lamp", {"down": "lamp", "up": "lamp"}),
])

# ---------------------------------------------------------------- computer blocks
def computer_block_models():
    # computer case: box with a distinct top
    write(os.path.join(ASSETS, "models", "block", "computer_case.json"), {
        "parent": "minecraft:block/block",
        "textures": {"particle": f"{MOD}:block/computer_case_side", "side": f"{MOD}:block/computer_case_side",
                     "top": f"{MOD}:block/computer_case_top"},
        "elements": [
            box((0, 0, 0), (16, 16, 16), "side", {"up": "top"}),
        ]})
    write(os.path.join(ASSETS, "models", "item", "computer_case.json"), {"parent": f"{MOD}:block/computer_case"})
    write(os.path.join(ASSETS, "blockstates", "computer_case.json"), {"variants": {"": {"model": f"{MOD}:block/computer_case"}}})

    # monitor: bezel box with the screen on the north face
    write(os.path.join(ASSETS, "models", "block", "monitor.json"), {
        "parent": "minecraft:block/block", "render_type": "minecraft:cutout",
        "textures": {"particle": f"{MOD}:block/monitor_screen", "screen": f"{MOD}:block/monitor_screen",
                     "bezel": "minecraft:block/dark_stone"},
        "elements": [
            box((0, 0, 0), (16, 16, 16), "bezel"),
            box((2, 2, 0.2), (14, 14, 0.8), "screen"),
        ]})
    write(os.path.join(ASSETS, "models", "item", "monitor.json"), {"parent": f"{MOD}:block/monitor"})
    write(os.path.join(ASSETS, "blockstates", "monitor.json"), {"variants": {"": {"model": f"{MOD}:block/monitor"}}})

    # keyboard: low flat box
    write(os.path.join(ASSETS, "models", "block", "keyboard.json"), {
        "parent": "minecraft:block/block",
        "textures": {"particle": f"{MOD}:block/keyboard_top", "top": f"{MOD}:block/keyboard_top",
                     "side": "minecraft:block/dark_oak_planks"},
        "elements": [box((0, 0, 0), (16, 8, 16), "side", {"up": "top"})]})
    write(os.path.join(ASSETS, "models", "item", "keyboard.json"), {"parent": f"{MOD}:block/keyboard"})
    write(os.path.join(ASSETS, "blockstates", "keyboard.json"), {"variants": {"": {"model": f"{MOD}:block/keyboard"}}})

    # mouse: low flat box
    write(os.path.join(ASSETS, "models", "block", "mouse.json"), {
        "parent": "minecraft:block/block",
        "textures": {"particle": f"{MOD}:block/mouse_top", "top": f"{MOD}:block/mouse_top",
                     "side": "minecraft:block/dark_oak_planks"},
        "elements": [box((0, 0, 0), (16, 6, 12), "side", {"up": "top"})]})
    write(os.path.join(ASSETS, "models", "item", "mouse.json"), {"parent": f"{MOD}:block/mouse"})
    write(os.path.join(ASSETS, "blockstates", "mouse.json"), {"variants": {"": {"model": f"{MOD}:block/mouse"}}})

    # power supply: box with a fan grille
    for name, tex in (("power_supply", "power_supply_side"), ("server_power_supply", "server_power_supply_side")):
        write(os.path.join(ASSETS, "models", "block", name + ".json"), {
            "parent": "minecraft:block/block",
            "textures": {"particle": f"{MOD}:block/{tex}", "side": f"{MOD}:block/{tex}"},
            "elements": [box((0, 0, 0), (16, 16, 16), "side")]})
        write(os.path.join(ASSETS, "models", "item", name + ".json"), {"parent": f"{MOD}:block/{name}"})
        write(os.path.join(ASSETS, "blockstates", name + ".json"), {"variants": {"": {"model": f"{MOD}:block/{name}"}}})

    # cables: thin strand
    for name in ("power_cable", "video_cable", "lithlink_cable"):
        write(os.path.join(ASSETS, "models", "block", name + ".json"), {
            "parent": "minecraft:block/block",
            "textures": {"particle": f"{MOD}:block/{name}", "all": f"{MOD}:block/{name}"},
            "elements": [box((6, 6, 6), (10, 10, 10), "all")]})
        write(os.path.join(ASSETS, "models", "item", name + ".json"), {"parent": f"{MOD}:block/{name}"})
        write(os.path.join(ASSETS, "blockstates", name + ".json"), {"variants": {"": {"model": f"{MOD}:block/{name}"}}})


computer_block_models()

# ============================================================================ loot tables + tags
for m in MACHINES:
    write(os.path.join(DATA, MOD, "loot_table", "blocks", m + ".json"), {
        "type": "minecraft:block",
        "pools": [{"rolls": 1, "bonus_rolls": 0, "entries": [{"type": "minecraft:item", "name": f"{MOD}:{m}"}],
                   "conditions": [{"condition": "minecraft:survives_explosion"}]}],
        "random_sequence": f"{MOD}:blocks/{m}"})

write(os.path.join(DATA, "minecraft", "tags", "block", "mineable", "pickaxe.json"),
      {"values": [f"{MOD}:{m}" for m in MACHINES if m != "soldering_station"]})
write(os.path.join(DATA, "minecraft", "tags", "block", "mineable", "axe.json"), {"values": [f"{MOD}:soldering_station"]})
write(os.path.join(DATA, "c", "tags", "item", "silicon.json"), {"values": [f"{MOD}:metallurgical_silicon"]})
write(os.path.join(DATA, "c", "tags", "item", "dusts", "silicon.json"), {"values": [f"{MOD}:silicon_dust"]})
write(os.path.join(DATA, "c", "tags", "item", "dusts", "sulfur.json"), {"values": []})   # guarantees the tag exists
write(os.path.join(DATA, MOD, "tags", "item", "photomasks.json"),
      {"values": [f"{MOD}:dip_photomask", f"{MOD}:memory_reticle", f"{MOD}:cpu_euv_reticle"] + [f"{MOD}:{m[0]}" for m in MASKS]})
write(os.path.join(DATA, MOD, "tags", "item", "cleanroom_garments.json"), {"values": [f"{MOD}:lab_coat"]})
write(os.path.join(DATA, "minecraft", "tags", "item", "dyeable.json"), {"replace": False, "values": [f"{MOD}:lab_coat"]})
write(os.path.join(DATA, "minecraft", "tags", "item", "chest_armor.json"), {"replace": False, "values": [f"{MOD}:lab_coat"]})
write(os.path.join(DATA, "minecraft", "tags", "item", "head_armor.json"),
      {"replace": False, "values": [f"{MOD}:lab_goggles", f"{MOD}:heart_glasses"]})
# the filter screen lets air through like Create's encased fan catalysts
write(os.path.join(DATA, "create", "tags", "block", "fan_transparent.json"), {"replace": False, "values": [f"{MOD}:filter_screen"]})
write(os.path.join(DATA, MOD, "tags", "item", "silicon_wafers.json"), {"values": [f"{MOD}:{w}" for w in (
    "sliced_silicon_wafer", "polished_silicon_wafer", "oxidized_silicon_wafer", "coated_silicon_wafer")]})
write(os.path.join(DATA, MOD, "tags", "item", "dies.json"),
      {"values": [f"{MOD}:{d}" for d in ("dip_processor_die", "memory_die", "microprocessor_die")]})
write(os.path.join(DATA, MOD, "tags", "item", "circuit_boards.json"),
      {"values": [f"{MOD}:green_circuit_board", f"{MOD}:blue_circuit_board"]})

# ============================================================================ recipes
RECIPES = {}


def ing(s):
    if isinstance(s, list):
        return [ing(x) for x in s]
    if isinstance(s, dict):
        return s
    return {"tag": s[1:]} if s.startswith("#") else {"item": s}


def L(x):
    return x if ":" in x or x.startswith("#") else f"{MOD}:{x}"


def fluid(name, amount):
    return {"type": "neoforge:single", "amount": amount, "fluid": L(name)}


def res(i, count=1, chance=None):
    r = {"id": L(i)}
    if count != 1:
        r["count"] = count
    if chance is not None:
        r["chance"] = chance
    return r


def processing(kind, name, ingredients, results, heat=None, time=None, extra=None):
    r = {"type": "create:" + kind,
         "ingredients": [x if (isinstance(x, dict) and x.get("type", "").startswith("neoforge")) else ing(L(x) if isinstance(x, str) else x)
                         for x in ingredients],
         "results": results}
    if heat:
        r["heat_requirement"] = heat
    if time:
        r["processing_time"] = time
    if extra:
        r.update(extra)
    RECIPES[f"{kind}/{name}"] = r


def step(kind, transitional, extra_ingredient=None, fluid_ing=None, keep=False):
    ings = [{"item": L(transitional)}]
    if extra_ingredient:
        ings.append(ing(L(extra_ingredient)) if isinstance(extra_ingredient, str) else extra_ingredient)
    if fluid_ing:
        ings.append(fluid_ing)
    r = {"type": "create:" + kind, "ingredients": ings, "results": [{"id": L(transitional)}]}
    if keep:
        r["keep_held_item"] = True
    return r


def sequenced(name, ingredient, transitional, steps, result, loops=1, extra_results=(), main_chance=120.0):
    RECIPES[f"sequenced_assembly/{name}"] = {
        "type": "create:sequenced_assembly",
        "ingredient": ing(L(ingredient)),
        "loops": loops,
        "results": [{"chance": main_chance, "id": L(result)}] + [{"chance": c, "id": L(i)} for i, c in extra_results],
        "sequence": [step(k, transitional, *args) for (k, *args) in steps],
        "transitional_item": {"id": L(transitional)},
    }


def mech_crafting(name, pattern, key, result, count=1):
    RECIPES[f"mechanical_crafting/{name}"] = {
        "type": "create:mechanical_crafting", "accept_mirrored": False, "category": "misc",
        "key": {k: ing(L(v)) for k, v in key.items()}, "pattern": pattern,
        "result": {"count": count, "id": L(result)}, "show_notification": False}


def shaped(name, pattern, key, result, count=1):
    RECIPES[f"crafting/{name}"] = {
        "type": "minecraft:crafting_shaped", "category": "misc",
        "key": {k: ing(L(v)) for k, v in key.items()}, "pattern": pattern,
        "result": {"count": count, "id": L(result)}}


def growing(name, ingredients, seed, result, heat, time):
    RECIPES[f"crystal_growing/{name}"] = {
        "type": f"{MOD}:crystal_growing",
        "ingredients": [dict(ing(L(i)), count=c) if c != 1 else ing(L(i)) for i, c in ingredients],
        "seed": ing(L(seed)), "heat_requirement": heat, "processing_time": time, "result": {"id": L(result)}}


RESOLUTION = {1: "micron", 2: "submicron", 3: "nanoscale"}


def litho(name, ingredient, mask, tier, time, result):
    RECIPES[f"photolithography/{name}"] = {
        "type": f"{MOD}:photolithography", "ingredient": ing(L(ingredient)), "mask": ing(L(mask)),
        "resolution": RESOLUTION.get(tier, tier), "processing_time": time, "result": {"id": L(result)}}


# ---------------------------------------------------------------- chemicals
processing("mixing", "sulfuric_acid", [["minecraft:gunpowder", "#c:dusts/sulfur"], fluid("minecraft:water", 250)],
           [{"amount": 250, "id": L("sulfuric_acid")}], heat="heated")
processing("mixing", "photoresist", ["#c:slime_balls", "#c:dusts/glowstone", fluid("minecraft:water", 250)],
           [{"amount": 250, "id": L("photoresist")}])

# ---------------------------------------------------------------- silicon: quartz + carbon -> MG-Si -> poly-Si
processing("mixing", "metallurgical_silicon", ["#c:gems/quartz", "#c:gems/quartz", "#minecraft:coals"],
           [res("metallurgical_silicon")], heat="heated")
processing("crushing", "metallurgical_silicon", ["metallurgical_silicon"],
           [res("silicon_dust"), res("silicon_dust", chance=0.5)], time=200)
processing("milling", "metallurgical_silicon", ["metallurgical_silicon"], [res("silicon_dust")], time=200)
processing("mixing", "polysilicon", ["silicon_dust", "silicon_dust", fluid("sulfuric_acid", 100)],
           [res("polysilicon")], heat="heated")
processing("compacting", "silicon_seed_crystal", ["polysilicon", "polysilicon", "polysilicon", "polysilicon"],
           [res("silicon_seed_crystal")], heat="superheated")
processing("compacting", "quartz_seed_crystal", ["#c:gems/quartz", "#c:gems/quartz", "#c:gems/quartz", "#c:gems/quartz"],
           [res("quartz_seed_crystal")], heat="heated")

# ---------------------------------------------------------------- crystal growing (own machine)
growing("silicon_boule", [("polysilicon", 4), ("minecraft:redstone", 1)], "silicon_seed_crystal", "silicon_boule", "heated", 1200)
growing("quartz_boule", [("#c:gems/quartz", 8)], "quartz_seed_crystal", "quartz_boule", "heated", 800)

# ---------------------------------------------------------------- wafers
processing("cutting", "silicon_boule", ["silicon_boule"], [res("sliced_silicon_wafer", 6), res("silicon_dust", chance=0.5)], time=400)
processing("sandpaper_polishing", "sliced_silicon_wafer", ["sliced_silicon_wafer"], [res("polished_silicon_wafer")])
RECIPES["blasting/oxidized_silicon_wafer"] = {
    "type": "minecraft:blasting", "category": "misc", "cookingtime": 100, "experience": 0.1,
    "ingredient": {"item": L("polished_silicon_wafer")}, "result": {"id": L("oxidized_silicon_wafer")}}
processing("filling", "coated_silicon_wafer", ["oxidized_silicon_wafer", fluid("photoresist", 50)], [res("coated_silicon_wafer")])

# ---------------------------------------------------------------- exposure (own machine, 3 tiers)
litho("exposed_wafer_dip", "coated_silicon_wafer", "dip_photomask", 1, 400, "exposed_wafer_dip")
litho("exposed_wafer_memory", "coated_silicon_wafer", "memory_reticle", 2, 600, "exposed_wafer_memory")
litho("exposed_wafer_cpu", "coated_silicon_wafer", "cpu_euv_reticle", 3, 800, "exposed_wafer_cpu")

# ---------------------------------------------------------------- front-end processing (sequenced assembly)
WATER = lambda a: fluid("minecraft:water", a)
ACID = lambda a: fluid("sulfuric_acid", a)
RESIST = lambda a: fluid("photoresist", a)
sequenced("patterned_wafer_dip", "exposed_wafer_dip", "incomplete_wafer_dip", [
    ("filling", None, WATER(100)),          # develop
    ("filling", None, ACID(50)),            # wet etch
    ("deploying", "minecraft:redstone"),    # doping
    ("deploying", "create:copper_nugget"),  # metallization
], "patterned_wafer_dip", loops=1, extra_results=[("scrap_substrate", 10)], main_chance=90.0)
sequenced("patterned_wafer_memory", "exposed_wafer_memory", "incomplete_wafer_memory", [
    ("filling", None, WATER(100)),
    ("filling", None, ACID(50)),
    ("deploying", "minecraft:redstone"),
    ("filling", None, RESIST(25)),          # next layer resist
    ("deploying", "create:copper_nugget"),
], "patterned_wafer_memory", loops=2, extra_results=[("scrap_substrate", 20)], main_chance=80.0)
sequenced("patterned_wafer_cpu", "exposed_wafer_cpu", "incomplete_wafer_cpu", [
    ("filling", None, WATER(100)),
    ("filling", None, ACID(50)),
    ("deploying", "#c:dusts/glowstone"),    # ion implantation
    ("deploying", "create:copper_nugget"),  # copper damascene
    ("pressing",),                          # CMP planarisation
], "patterned_wafer_cpu", loops=3, extra_results=[("scrap_substrate", 30)], main_chance=70.0)

# ---------------------------------------------------------------- dicing (mechanical saw)
processing("cutting", "patterned_wafer_dip", ["patterned_wafer_dip"],
           [res("dip_processor_die", 4), res("dip_processor_die", 2, 0.5), res("logic_die", 4), res("defective_die", 2),
            res("defective_die", 1, 0.5)], time=300)
processing("cutting", "patterned_wafer_memory", ["patterned_wafer_memory"],
           [res("memory_die", 3), res("memory_die", 2, 0.5), res("defective_die", 2), res("defective_die", 2, 0.5)], time=300)
processing("cutting", "patterned_wafer_cpu", ["patterned_wafer_cpu"],
           [res("microprocessor_die", 2), res("microprocessor_die", 1, 0.5), res("microprocessor_die", 1, 0.25),
            res("defective_die", 3), res("defective_die", 1, 0.5)], time=300)
processing("crushing", "defective_die", ["defective_die"],
           [res("silicon_dust"), res("minecraft:gold_nugget", chance=0.3), res("create:copper_nugget", chance=0.3)])

# ---------------------------------------------------------------- optics, masks, light sources
processing("cutting", "quartz_boule", ["quartz_boule"], [res("quartz_plate", 4)], time=300)
processing("sandpaper_polishing", "quartz_plate", ["quartz_plate"], [res("polished_quartz_plate")])
processing("cutting", "optical_lens", ["polished_quartz_plate"], [res("optical_lens")], time=200)
processing("deploying", "chrome_mask_blank", ["polished_quartz_plate", "#c:nuggets/iron"], [res("chrome_mask_blank")])
sequenced("dip_photomask", "chrome_mask_blank", "incomplete_dip_photomask", [
    ("deploying", "minecraft:redstone"),    # pattern data
    ("filling", None, RESIST(50)),
    ("filling", None, ACID(50)),            # chrome etch
], "dip_photomask")
sequenced("memory_reticle", "chrome_mask_blank", "incomplete_memory_reticle", [
    ("deploying", "dip_processor"),         # computer-controlled pattern generator
    ("filling", None, RESIST(50)),
    ("deploying", "optical_lens"),          # 4x reduction reticle
    ("filling", None, ACID(50)),
], "memory_reticle")
sequenced("cpu_euv_reticle", "multilayer_mirror", "incomplete_cpu_euv_reticle", [
    ("deploying", "tsop_dram_chip"),        # e-beam mask writer data path
    ("filling", None, RESIST(50)),
    ("deploying", "minecraft:gold_nugget"), # absorber layer
    ("filling", None, ACID(50)),
], "cpu_euv_reticle")
sequenced("multilayer_mirror", "polished_quartz_plate", "incomplete_multilayer_mirror", [
    ("deploying", "silicon_dust"),
    ("deploying", "#c:nuggets/iron"),
], "multilayer_mirror", loops=5)
mech_crafting("excimer_laser", ["SGS", "TLT", "SCS"],
              {"S": "create:brass_sheet", "G": "#c:dusts/glowstone", "T": "create:electron_tube", "L": "optical_lens",
               "C": "capacitor"}, "excimer_laser")
mech_crafting("euv_light_source", [" B B ", "MXDXM", "BPLPB", " B B "],
              {"B": "create:brass_sheet", "M": "multilayer_mirror", "X": "excimer_laser", "D": "dip_processor",
               "P": "create:precision_mechanism", "L": "minecraft:blaze_rod"}, "euv_light_source")

# ---------------------------------------------------------------- components
processing("cutting", "copper_wire", ["create:copper_sheet"], [res("copper_wire", 4)])
processing("cutting", "gold_bonding_wire", ["create:golden_sheet"], [res("gold_bonding_wire", 6)])
processing("mixing", "solder", ["#c:nuggets/zinc", "#c:nuggets/zinc", "#c:nuggets/iron", "#c:slime_balls"],
           [res("solder", 4)], heat="heated")
processing("deploying", "resistor", ["copper_wire", "#minecraft:coals"], [res("resistor", 2)])
processing("deploying", "capacitor", ["create:iron_sheet", "minecraft:paper"], [res("capacitor", 2)])
processing("deploying", "crystal_oscillator", ["create:iron_sheet", "quartz_plate"], [res("crystal_oscillator", 2)])
processing("pressing", "lead_frame", ["create:copper_sheet"], [res("lead_frame", 2)])
processing("mixing", "molding_compound", ["#c:slime_balls", "minecraft:sand", "minecraft:black_dye"], [res("molding_compound", 4)])
processing("deploying", "processor_substrate", ["copper_clad_laminate", "gold_bonding_wire"], [res("processor_substrate", 2)])
processing("deploying", "integrated_heat_spreader", ["create:copper_sheet", "#c:nuggets/iron"], [res("integrated_heat_spreader")])
processing("mixing", "glass_fiber", ["#c:glass_blocks"], [res("glass_fiber", 4)], heat="heated")
processing("compacting", "pcb_laminate", ["glass_fiber", "glass_fiber", "glass_fiber", "#c:slime_balls"],
           [res("pcb_laminate", 2)], heat="heated")
processing("deploying", "copper_clad_laminate", ["pcb_laminate", "create:copper_sheet"], [res("copper_clad_laminate")])

# ---------------------------------------------------------------- packaging (sequenced assembly)
sequenced("dip_processor", "lead_frame", "incomplete_dip_processor", [
    ("deploying", "dip_processor_die"),
    ("deploying", "gold_bonding_wire"),
    ("deploying", "molding_compound"),
    ("pressing",),
], "dip_processor")
sequenced("microprocessor", "processor_substrate", "incomplete_microprocessor", [
    ("deploying", "solder"),                # solder bumps
    ("deploying", "microprocessor_die"),    # flip-chip
    ("filling", None, RESIST(25)),          # underfill
    ("deploying", "integrated_heat_spreader"),
    ("pressing",),
], "microprocessor")

# ---------------------------------------------------------------- PCBs
sequenced("bare_green_pcb", "copper_clad_laminate", "incomplete_green_pcb", [
    ("cutting",),                           # drilling
    ("filling", None, RESIST(50)),          # dry film
    ("filling", None, ACID(100)),           # etching
    ("deploying", "minecraft:green_dye"),   # solder mask
], "bare_green_pcb")
sequenced("bare_blue_pcb", "copper_clad_laminate", "incomplete_blue_pcb", [
    ("deploying", "copper_clad_laminate"),  # inner layer
    ("pressing",),                          # lamination
    ("cutting",),                           # via drilling
    ("filling", None, RESIST(50)),
    ("filling", None, ACID(100)),
    ("deploying", "minecraft:blue_dye"),
], "bare_blue_pcb", loops=2)
sequenced("green_circuit_board", "bare_green_pcb", "incomplete_green_circuit_board", [
    ("deploying", "dip_processor"),
    ("deploying", "resistor"),
    ("deploying", "capacitor"),
    ("deploying", "crystal_oscillator"),
    ("deploying", "solder"),
], "green_circuit_board")
sequenced("blue_circuit_board", "bare_blue_pcb", "incomplete_blue_circuit_board", [
    ("deploying", "microprocessor"),
    ("deploying", "tsop_dram_chip"),
    ("deploying", "tsop_dram_chip"),
    ("deploying", "capacitor"),
    ("deploying", "crystal_oscillator"),
    ("deploying", "solder"),
], "blue_circuit_board")

# ---------------------------------------------------------------- machines
shaped("crystal_grower", ["SPS", "QBQ", "CCC"],
       {"S": "create:copper_sheet", "P": "create:rope_pulley", "Q": "minecraft:quartz_block", "B": "create:basin",
        "C": "create:copper_casing"}, "crystal_grower")
shaped("contact_aligner", [" G ", "LPL", "ACA"],
       {"G": "minecraft:glowstone", "L": "optical_lens", "P": "create:precision_mechanism", "A": "create:andesite_casing",
        "C": "create:cogwheel"}, "contact_aligner")
mech_crafting("duv_stepper", [" LLL ", "BBEBB", "PGAGP", "BBCBB"],
              {"L": "optical_lens", "B": "create:brass_casing", "E": "excimer_laser", "P": "create:precision_mechanism",
               "G": "green_circuit_board", "A": "contact_aligner", "C": "create:large_cogwheel"}, "duv_stepper")
mech_crafting("euv_scanner", ["IMMMI", "QGDGQ", "IPXPI"],
              {"I": "create:industrial_iron_block", "M": "multilayer_mirror", "Q": "tsop_dram_chip",
               "G": "green_circuit_board", "D": "duv_stepper", "P": "create:precision_mechanism", "X": "euv_light_source"},
              "euv_scanner")

exec(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), "v2_recipes.py"), encoding="utf-8").read())

for path, r in RECIPES.items():
    write(os.path.join(DATA, MOD, "recipe", path + ".json"), r)

# ---------------------------------------------------------------- obtainability check
produced = set()
for r in RECIPES.values():
    if "result" in r:
        produced.add(r["result"]["id"])
    for x in r.get("results", []):
        produced.add(x["id"])
    if r["type"] == "create:sequenced_assembly":
        produced.add(r["transitional_item"]["id"])
produced |= {f"{MOD}:scrap_boule"}   # only ejected by a contaminated crystal grower (Java side)
all_items = {f"{MOD}:{i}" for i in SIMPLE_ITEMS + MACHINES + EQUIPMENT} | {f"{MOD}:{f}" for f in FLUIDS}
missing = sorted(all_items - produced)
assert not missing, "items without a recipe: " + ", ".join(missing)
print(f"{len(RECIPES)} recipes, every item/fluid obtainable")

# ============================================================================ lang
from lang_data import EN, RU  # noqa: E402

for code, table in (("en_us", EN), ("ru_ru", RU)):
    out = dict(table)
    for i in SIMPLE_ITEMS + EQUIPMENT + [f + "_bucket" for f in FLUIDS]:
        assert f"item.{MOD}.{i}" in out, f"{code}: missing name for {i}"
    for m in MACHINES:
        assert f"block.{MOD}.{m}" in out, f"{code}: missing name for {m}"
    write(os.path.join(ASSETS, "lang", code + ".json"), out)

assert set(EN) == set(RU), "lang key mismatch: " + str(set(EN) ^ set(RU))
print("lang ok:", len(EN), "keys")


# ============================================================================ GameTest structure (empty 5x6x5 box)
def nbt_structure(path, size):
    import gzip
    import struct

    def s(name):
        b = name.encode("utf-8")
        return struct.pack(">H", len(b)) + b

    def tag(t, name, payload):
        return bytes([t]) + s(name) + payload

    def int_list(name, values):
        return tag(9, name, bytes([3]) + struct.pack(">i", len(values)) + b"".join(struct.pack(">i", v) for v in values))

    def empty_list(name):
        return tag(9, name, bytes([0]) + struct.pack(">i", 0))

    palette = tag(9, "palette", bytes([10]) + struct.pack(">i", 1) + tag(8, "Name", s("minecraft:air")) + b"\x00")
    body = (tag(3, "DataVersion", struct.pack(">i", 3955)) + int_list("size", size) + palette
            + empty_list("blocks") + empty_list("entities"))
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with gzip.open(path, "wb") as f:
        f.write(tag(10, "", body + b"\x00"))


nbt_structure(os.path.join(DATA, MOD, "structure", "empty.nbt"), [5, 6, 5])

import ponder_data  # noqa: E402

ponder_data.write_all(ASSETS)
ponder_data.check_java(os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "java", "dev", "createlitho", "client", "ponder", "LithoScenes.java"))
print("ponder scenes written:", len(ponder_data.SCENES))
print("gametest structure written")
