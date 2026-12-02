# -*- coding: utf-8 -*-
# Recipes of Create: Lithography 0.2. Executed inside gen_data.py (uses its helpers: processing, sequenced, litho, ...).
# Balance notes
#   * every lithography product and the crystal grower live in a clean zone - dust makes scrap (machine side)
#   * wafer processing itself also has a base defect rate (sequenced extra results) and dicing gives defective dies
#   * hand soldering at the station is the best yield (only burnt joints fail); the automated Create line (deployers)
#     loses SOLDER_LINE_SCRAP of the boards


def sputter(name, substrate, target, result, time=300):
    RECIPES[f"sputtering/{name}"] = {"type": f"{MOD}:sputtering", "ingredient": ing(L(substrate)),
                                     "target": ing(L(target)), "processing_time": time, "result": {"id": L(result)}}


def air_shower(name, item, result):
    RECIPES[f"air_shower/{name}"] = {"type": f"{MOD}:air_shower", "ingredients": [ing(L(item))], "results": [res(result)]}


SOLDER_LINE_SCRAP = 20.0     # weight vs 80 => 20 % of auto-soldered boards are scrap
SOLDERING = []


def soldering(result, base, components, solder, joints, hand=False, line_scrap=SOLDER_LINE_SCRAP):
    """Station / hand recipe + an automated Create alternative (deployers + a kept soldering iron)."""
    RECIPES[f"soldering/{result}"] = {"type": f"{MOD}:soldering", "base": ing(L(base)),
                                      "components": [ing(L(c)) for c in components], "solder": solder,
                                      "joints": joints, "hand": hand, "result": {"id": L(result)}}
    steps = [("deploying", c) for c in components]
    steps += [("deploying", "solder")] * max(1, min(2, solder))
    steps += [("deploying", "soldering_iron", None, True)]
    sequenced(f"{result}_line", base, "incomplete_" + result, steps, result,
              extra_results=[("electronic_scrap", line_scrap)], main_chance=100.0 - line_scrap)
    SOLDERING.append(result)


SLURRY = lambda a: fluid("magnetic_slurry", a)
LC = lambda a: fluid("liquid_crystal", a)

# ---------------------------------------------------------------- fluids
processing("mixing", "magnetic_slurry", ["#c:nuggets/iron", "#c:nuggets/iron", "#c:slime_balls", WATER(250)],
           [{"amount": 250, "id": L("magnetic_slurry")}])
processing("mixing", "liquid_crystal", ["minecraft:prismarine_crystals", "minecraft:sugar", WATER(250)],
           [{"amount": 250, "id": L("liquid_crystal")}], heat="heated")

# ---------------------------------------------------------------- clean room
processing("compacting", "filter_media", ["glass_fiber", "glass_fiber", "minecraft:paper"], [res("filter_media", 2)])
shaped("hepa_filter", ["SMS", "MMM", "SMS"], {"S": "create:iron_sheet", "M": "filter_media"}, "hepa_filter")
sequenced("ulpa_filter", "hepa_filter", "incomplete_ulpa_filter", [
    ("deploying", "filter_media"),
    ("deploying", "glass_fiber"),
    ("pressing",),
], "ulpa_filter", loops=2)
shaped("fan_filter_unit", ["IPI", "ACA", "IMI"],
       {"I": "create:iron_sheet", "P": "create:propeller", "A": "create:andesite_alloy", "C": "create:andesite_casing",
        "M": "filter_media"}, "fan_filter_unit")
shaped("filter_screen", ["NMN", "MMM", "NMN"], {"N": "#c:nuggets/iron", "M": "filter_media"}, "filter_screen", 2)
for scrap, outs in (("scrap_substrate", [res("silicon_dust"), res("silicon_dust", chance=0.5)]),
                    ("scrap_boule", [res("polysilicon", 2), res("silicon_dust", 2, 0.5)]),
                    ("electronic_scrap", [res("create:copper_nugget", 2), res("minecraft:gold_nugget", chance=0.4),
                                          res("silicon_dust", chance=0.5), res("#c:nuggets/zinc" if False else "create:zinc_nugget", chance=0.3)])):
    processing("crushing", scrap, [scrap], outs)

# ---------------------------------------------------------------- wearables & tools
shaped("lab_coat", ["W W", "WBW", "WWW"], {"W": "minecraft:white_wool", "B": "minecraft:stone_button"}, "lab_coat")
shaped("lab_goggles", ["S S", "GNG"], {"S": "minecraft:string", "G": "minecraft:glass_pane", "N": "#c:nuggets/iron"},
       "lab_goggles")
shaped("heart_glasses", ["S S", "GNG"], {"S": "minecraft:string", "G": "minecraft:pink_stained_glass_pane",
                                         "N": "#c:nuggets/gold"}, "heart_glasses")
shaped("soldering_iron", ["  N", " W ", "S  "], {"N": "create:copper_nugget", "W": "copper_wire", "S": "minecraft:stick"},
       "soldering_iron")
shaped("soldering_station", ["LGI", "PPP", "P P"],
       {"L": "minecraft:lantern", "G": "minecraft:glass_pane", "I": "soldering_iron", "P": "#minecraft:planks"},
       "soldering_station")
shaped("sputter_chamber", ["CTC", "EPE", "CMC"],
       {"C": "create:copper_casing", "T": "create:fluid_tank", "E": "create:electron_tube",
        "P": "create:precision_mechanism", "M": "create:mechanical_pump"}, "sputter_chamber")

# ---------------------------------------------------------------- sputtering targets
processing("compacting", "zinc_oxide_target", ["#c:ingots/zinc", "#c:ingots/zinc", "#c:gems/quartz"],
           [res("zinc_oxide_target")], heat="heated")
processing("compacting", "magnetic_alloy_target", ["#c:ingots/iron", "#c:ingots/iron", "#c:ingots/gold", "minecraft:redstone"],
           [res("magnetic_alloy_target")], heat="superheated")

# ---------------------------------------------------------------- photomasks (first step = pattern source, unique per mask)
MASK_SOURCE = {
    "dram_photomask": "minecraft:repeater", "video_photomask": "minecraft:comparator",
    "segment_lcd_photomask": "minecraft:clock", "matrix_lcd_photomask": "minecraft:map",
    "graphics_reticle": "video_controller_chip", "head_reticle": "minecraft:compass", "tft_reticle": "matrix_lcd_photomask",
    "dram_euv_reticle": "stacked_dram_chip", "gpu_euv_reticle": "graphics_chip",
}
for mid, lvl, *_ in MASKS:
    if lvl == 1:
        steps = [("deploying", MASK_SOURCE[mid]), ("filling", None, RESIST(50)), ("filling", None, ACID(50))]
        base = "chrome_mask_blank"
    elif lvl == 2:
        steps = [("deploying", MASK_SOURCE[mid]), ("filling", None, RESIST(50)), ("deploying", "optical_lens"),
                 ("filling", None, ACID(50))]
        base = "chrome_mask_blank"
    else:
        steps = [("deploying", MASK_SOURCE[mid]), ("filling", None, RESIST(50)), ("deploying", "minecraft:gold_nugget"),
                 ("filling", None, ACID(50))]
        base = "multilayer_mirror"
    sequenced(mid, base, "incomplete_" + mid, steps, mid)

# ---------------------------------------------------------------- wafers: lithography + front end + dicing
sputter("magnetic_film_wafer", "oxidized_silicon_wafer", "magnetic_alloy_target", "magnetic_film_wafer", 400)
processing("filling", "coated_magnetic_wafer", ["magnetic_film_wafer", RESIST(50)], [res("coated_magnetic_wafer")])

WAFER_FLOW = {   # key: (substrate, mask, level, time, steps, loops, base scrap weight, dicing results)
    "dram": ("coated_silicon_wafer", "dram_photomask", 1, 400,
             [("filling", None, WATER(100)), ("filling", None, ACID(50)), ("deploying", "minecraft:redstone"),
              ("deploying", "create:copper_nugget")], 1, 12,
             [res("dram_die", 4), res("dram_die", 2, 0.5), res("defective_die", 2), res("defective_die", 1, 0.5)]),
    "video": ("coated_silicon_wafer", "video_photomask", 1, 450,
              [("filling", None, WATER(100)), ("filling", None, ACID(50)), ("deploying", "minecraft:redstone"),
               ("deploying", "create:copper_nugget")], 1, 12,
              [res("video_controller_die", 2), res("vram_die", 3), res("vram_die", 1, 0.5), res("defective_die", 2),
               res("defective_die", 1, 0.5)]),
    "graphics": ("coated_silicon_wafer", "graphics_reticle", 2, 650,
                 [("filling", None, WATER(100)), ("filling", None, ACID(50)), ("deploying", "minecraft:redstone"),
                  ("filling", None, RESIST(25)), ("deploying", "create:copper_nugget")], 2, 20,
                 [res("graphics_die", 2), res("graphics_die", 1, 0.5), res("dense_vram_die", 3), res("defective_die", 2),
                  res("defective_die", 2, 0.5)]),
    "head": ("coated_magnetic_wafer", "head_reticle", 2, 600,
             [("filling", None, WATER(100)), ("filling", None, ACID(50)), ("deploying", "copper_wire"),
              ("pressing",)], 2, 20,
             [res("thin_film_head", 4), res("thin_film_head", 2, 0.5), res("defective_die", 2), res("defective_die", 1, 0.5)]),
    "hd_dram": ("coated_silicon_wafer", "dram_euv_reticle", 3, 800,
                [("filling", None, WATER(100)), ("filling", None, ACID(50)), ("deploying", "#c:dusts/glowstone"),
                 ("deploying", "create:copper_nugget"), ("pressing",)], 3, 30,
                [res("hd_dram_die", 3), res("hd_dram_die", 2, 0.5), res("defective_die", 3), res("defective_die", 1, 0.5)]),
    "gpu": ("coated_silicon_wafer", "gpu_euv_reticle", 3, 900,
            [("filling", None, WATER(100)), ("filling", None, ACID(50)), ("deploying", "#c:dusts/glowstone"),
             ("deploying", "create:copper_nugget"), ("pressing",)], 3, 30,
            [res("gpu_die", 1), res("gpu_die", 1, 0.5), res("hd_vram_die", 2), res("hd_vram_die", 1, 0.5),
             res("defective_die", 3), res("defective_die", 1, 0.5)]),
}
for k, (sub, mask, lvl, t, steps, loops, scrap, dice) in WAFER_FLOW.items():
    litho(f"exposed_wafer_{k}", sub, mask, lvl, t, f"exposed_wafer_{k}")
    sequenced(f"patterned_wafer_{k}", f"exposed_wafer_{k}", f"incomplete_wafer_{k}", steps, f"patterned_wafer_{k}",
              loops=loops, extra_results=[("scrap_substrate", scrap)], main_chance=100.0 - scrap)
    processing("cutting", f"patterned_wafer_{k}", [f"patterned_wafer_{k}"], dice, time=300)

# ---------------------------------------------------------------- packaging
processing("pressing", "j_lead_frame", ["lead_frame"], [res("j_lead_frame")])
processing("cutting", "thin_lead_frame", ["lead_frame"], [res("thin_lead_frame", 2)])


def package(cid, base, dies, finish, count=1, scrap=8):
    steps = [("deploying", d) for d in dies] + finish
    sequenced(cid, base, "incomplete_" + cid, steps, cid, extra_results=[("defective_die", scrap)],
              main_chance=100.0 - scrap)
    if count != 1:
        RECIPES[f"sequenced_assembly/{cid}"]["results"][0]["count"] = count


WIRE_MOLD = [("deploying", "gold_bonding_wire"), ("deploying", "molding_compound"), ("pressing",)]
package("logic_chip", "lead_frame", ["logic_die"], WIRE_MOLD, count=2)
package("video_controller_chip", "lead_frame", ["video_controller_die"], WIRE_MOLD)
package("lcd_driver_chip", "thin_lead_frame", ["logic_die"], WIRE_MOLD, count=2)
package("dip_dram_chip", "lead_frame", ["dram_die"], WIRE_MOLD)
package("soj_dram_chip", "j_lead_frame", ["dram_die", "dram_die"], WIRE_MOLD)
package("tsop_dram_chip", "thin_lead_frame", ["memory_die"], WIRE_MOLD, scrap=10)
package("stacked_dram_chip", "tsop_dram_chip", ["tsop_dram_chip"], [("deploying", "solder"), ("pressing",)], scrap=10)
package("bga_dram_chip", "processor_substrate", ["hd_dram_die"],
        [("deploying", "solder"), ("deploying", "molding_compound"), ("pressing",)], scrap=12)
package("dip_vram_chip", "lead_frame", ["vram_die"], WIRE_MOLD)
package("soj_vram_chip", "j_lead_frame", ["vram_die", "vram_die"], WIRE_MOLD)
package("tsop_vram_chip", "thin_lead_frame", ["dense_vram_die"], WIRE_MOLD, scrap=10)
package("stacked_vram_chip", "tsop_vram_chip", ["tsop_vram_chip"], [("deploying", "solder"), ("pressing",)], scrap=10)
package("bga_vram_chip", "processor_substrate", ["hd_vram_die"],
        [("deploying", "solder"), ("deploying", "molding_compound"), ("pressing",)], scrap=12)
package("graphics_chip", "thin_lead_frame", ["graphics_die"], WIRE_MOLD, scrap=12)
package("gpu_chip", "processor_substrate", ["gpu_die"],
        [("deploying", "solder"), ("filling", None, RESIST(25)), ("deploying", "integrated_heat_spreader"), ("pressing",)],
        scrap=15)

# ---------------------------------------------------------------- boards and mechanical parts
processing("cutting", "module_pcb", ["bare_green_pcb"], [res("module_pcb", 3)])
processing("cutting", "dimm_pcb", ["bare_blue_pcb"], [res("dimm_pcb", 2)])
processing("deploying", "card_bracket", ["create:iron_sheet", "#c:nuggets/iron"], [res("card_bracket", 2)])
processing("cutting", "heatsink", ["#c:ingots/copper"], [res("heatsink", 2)])
shaped("graphics_cooler", ["P", "H"], {"P": "create:propeller", "H": "heatsink"}, "graphics_cooler")

# ---------------------------------------------------------------- memory sticks (soldering)
soldering("memory_expansion_board", "bare_green_pcb", ["dip_dram_chip"] * 4 + ["logic_chip", "capacitor"], 3, 14)
soldering("simm_30pin_module", "module_pcb", ["soj_dram_chip"] * 4 + ["capacitor"], 2, 10)
soldering("simm_72pin_module", "module_pcb", ["tsop_dram_chip"] * 4 + ["capacitor", "minecraft:gold_nugget"], 2, 12)
soldering("dimm_module", "dimm_pcb", ["stacked_dram_chip"] * 4 + ["capacitor", "minecraft:gold_nugget"], 3, 14)
soldering("ddr_module", "dimm_pcb", ["bga_dram_chip"] * 4 + ["capacitor", "resistor", "minecraft:gold_nugget"], 3, 16)

# ---------------------------------------------------------------- graphics cards (soldering)
soldering("mono_text_adapter", "bare_green_pcb",
          ["dip_vram_chip", "dip_vram_chip", "video_controller_chip", "logic_chip", "logic_chip", "logic_chip",
           "crystal_oscillator", "card_bracket"], 4, 20)
soldering("mono_graphics_adapter", "bare_green_pcb",
          ["soj_vram_chip", "soj_vram_chip", "video_controller_chip", "logic_chip", "logic_chip", "crystal_oscillator",
           "capacitor", "card_bracket"], 4, 20)
soldering("colour_graphics_adapter", "bare_blue_pcb",
          ["tsop_vram_chip", "tsop_vram_chip", "graphics_chip", "crystal_oscillator", "capacitor", "capacitor", "resistor",
           "card_bracket"], 3, 18)
soldering("accelerated_colour_card", "bare_blue_pcb",
          ["stacked_vram_chip", "stacked_vram_chip", "graphics_chip", "heatsink", "crystal_oscillator", "capacitor",
           "capacitor", "card_bracket"], 3, 20)
soldering("graphics_card_3d", "bare_blue_pcb",
          ["bga_vram_chip", "bga_vram_chip", "gpu_chip", "graphics_cooler", "capacitor", "capacitor", "resistor",
           "card_bracket"], 4, 24, line_scrap=25.0)

# ---------------------------------------------------------------- hard drives
processing("cutting", "metal_platter_blank", ["create:iron_sheet"], [res("metal_platter_blank", 2)])
processing("sandpaper_polishing", "polished_metal_platter", ["metal_platter_blank"], [res("polished_metal_platter")])
processing("filling", "oxide_platter", ["polished_metal_platter", SLURRY(50)], [res("oxide_platter")])
processing("cutting", "glass_platter_blank", ["minecraft:glass"], [res("glass_platter_blank", 2)])
processing("sandpaper_polishing", "polished_glass_platter", ["glass_platter_blank"], [res("polished_glass_platter")])
sputter("thin_film_platter", "polished_glass_platter", "magnetic_alloy_target", "thin_film_platter", 400)
processing("mixing", "ferrite_core", ["#c:nuggets/iron", "#c:nuggets/iron", "create:zinc_nugget"], [res("ferrite_core", 2)],
           heat="heated")
processing("cutting", "head_arm", ["create:brass_sheet"], [res("head_arm", 2)])
soldering("ferrite_head", "ferrite_core", ["copper_wire"], 1, 2, hand=True, line_scrap=10.0)
soldering("ferrite_head_stack", "head_arm", ["ferrite_head", "copper_wire"], 1, 3, hand=True, line_scrap=10.0)
soldering("thin_film_head_stack", "head_arm", ["thin_film_head", "gold_bonding_wire"], 1, 4, hand=True, line_scrap=15.0)
shaped("stepper_motor", [" W ", "WSW", " W "], {"W": "copper_wire", "S": "create:shaft"}, "stepper_motor")
shaped("spindle_motor", [" W ", "FSF", " W "], {"W": "copper_wire", "F": "ferrite_core", "S": "create:shaft"}, "spindle_motor")
shaped("voice_coil_actuator", ["FWF"], {"F": "ferrite_core", "W": "copper_wire"}, "voice_coil_actuator")
shaped("hdd_chassis_525", ["S S", "SSS"], {"S": "create:iron_sheet"}, "hdd_chassis_525")
shaped("hdd_chassis_35", ["S S", "SSS"], {"S": "create:brass_sheet"}, "hdd_chassis_35")
shaped("hdd_cover", ["SSS"], {"S": "create:iron_sheet"}, "hdd_cover", 2)
soldering("drive_controller_board", "bare_green_pcb",
          ["logic_chip", "logic_chip", "dip_processor", "dip_dram_chip", "crystal_oscillator", "capacitor"], 3, 14)
soldering("integrated_drive_board", "module_pcb",
          ["dip_processor", "tsop_dram_chip", "logic_chip", "crystal_oscillator", "capacitor"], 2, 12)
sequenced("unsealed_hda_525", "hdd_chassis_525", "incomplete_hda_525", [
    ("deploying", "spindle_motor"), ("deploying", "oxide_platter"), ("deploying", "oxide_platter"),
    ("deploying", "ferrite_head_stack"), ("deploying", "stepper_motor")], "unsealed_hda_525")
sequenced("unsealed_hda_35", "hdd_chassis_35", "incomplete_hda_35", [
    ("deploying", "spindle_motor"), ("deploying", "thin_film_platter"), ("deploying", "thin_film_platter"),
    ("deploying", "thin_film_head_stack"), ("deploying", "voice_coil_actuator")], "unsealed_hda_35")
air_shower("clean_hda_525", "unsealed_hda_525", "clean_hda_525")
air_shower("clean_hda_35", "unsealed_hda_35", "clean_hda_35")
sequenced("hard_drive_525", "clean_hda_525", "incomplete_hard_drive_525", [
    ("deploying", "hdd_cover"), ("pressing",), ("deploying", "drive_controller_board")], "hard_drive_525",
    extra_results=[("electronic_scrap", 10)], main_chance=90.0)
sequenced("hard_drive_35", "clean_hda_35", "incomplete_hard_drive_35", [
    ("deploying", "hdd_cover"), ("pressing",), ("deploying", "integrated_drive_board")], "hard_drive_35",
    extra_results=[("electronic_scrap", 15)], main_chance=85.0)

# ---------------------------------------------------------------- floppies
processing("compacting", "polymer_film", ["minecraft:dried_kelp", "minecraft:dried_kelp", "#c:slime_balls"],
           [res("polymer_film", 2)], heat="heated")
processing("filling", "magnetic_film", ["polymer_film", SLURRY(25)], [res("magnetic_film")])
processing("cutting", "floppy_cookie", ["magnetic_film"], [res("floppy_cookie", 2)])
processing("deploying", "floppy_jacket", ["minecraft:paper", "minecraft:black_dye"], [res("floppy_jacket")])
processing("pressing", "floppy_shell", ["molding_compound"], [res("floppy_shell")])
sequenced("floppy_disk_525", "floppy_jacket", "incomplete_floppy_disk_525", [
    ("deploying", "floppy_cookie"), ("deploying", "minecraft:paper"), ("pressing",)], "floppy_disk_525",
    extra_results=[("floppy_jacket", 5)], main_chance=95.0)
sequenced("floppy_disk_35", "floppy_shell", "incomplete_floppy_disk_35", [
    ("deploying", "floppy_cookie"), ("deploying", "#c:nuggets/iron"), ("deploying", "create:iron_sheet"),
    ("pressing",)], "floppy_disk_35", extra_results=[("floppy_shell", 5)], main_chance=95.0)
shaped("floppy_drive_525", ["SCS", "MHT", "SAS"],
       {"S": "create:iron_sheet", "C": "drive_controller_board", "M": "spindle_motor", "H": "ferrite_head",
        "T": "stepper_motor", "A": "create:andesite_alloy"}, "floppy_drive_525")
shaped("floppy_drive_35", ["SCS", "MHT", "SSS"],
       {"S": "create:brass_sheet", "C": "drive_controller_board", "M": "spindle_motor", "H": "ferrite_head",
        "T": "stepper_motor"}, "floppy_drive_35")

# ---------------------------------------------------------------- displays
processing("sandpaper_polishing", "display_glass", ["minecraft:glass_pane"], [res("display_glass")])
processing("splashing", "clean_display_glass", ["display_glass"], [res("clean_display_glass")])
sputter("conductive_glass", "clean_display_glass", "zinc_oxide_target", "conductive_glass", 300)
processing("filling", "coated_conductive_glass", ["conductive_glass", RESIST(50)], [res("coated_conductive_glass")])
GLASS_FLOW = {
    "segment": ("segment_lcd_photomask", 1, 300, [("filling", None, WATER(100)), ("filling", None, ACID(50)),
                                                  ("filling", None, RESIST(25)), ("deploying", "create:sand_paper", None, True)], 1, 8),
    "matrix": ("matrix_lcd_photomask", 1, 400, [("filling", None, WATER(100)), ("filling", None, ACID(50)),
                                                ("filling", None, RESIST(25)), ("deploying", "create:sand_paper", None, True)], 1, 12),
    "tft": ("tft_reticle", 2, 650, [("filling", None, WATER(100)), ("filling", None, ACID(50)),
                                    ("deploying", "silicon_dust"), ("deploying", "create:copper_nugget"),
                                    ("filling", None, RESIST(25)), ("deploying", "create:sand_paper", None, True)], 2, 22),
}
for k, (mask, lvl, t, steps, loops, scrap) in GLASS_FLOW.items():
    litho(f"exposed_glass_{k}", "coated_conductive_glass", mask, lvl, t, f"exposed_glass_{k}")
    sequenced(f"rubbed_glass_{k}", f"exposed_glass_{k}", f"incomplete_glass_{k}", steps, f"rubbed_glass_{k}",
              loops=loops, extra_results=[("scrap_substrate", scrap)], main_chance=100.0 - scrap)
    air_shower(f"lcd_backplane_{k}", f"rubbed_glass_{k}", f"lcd_backplane_{k}")
RECIPES["deploying/rubbed_counter_glass"] = {
    "type": "create:deploying", "keep_held_item": True,
    "ingredients": [ing(L("clean_display_glass")), ing("create:sand_paper")], "results": [res("rubbed_counter_glass")]}
air_shower("clean_counter_glass", "rubbed_counter_glass", "clean_counter_glass")
sequenced("colour_filter_glass", "clean_counter_glass", "incomplete_colour_filter", [
    ("deploying", "minecraft:red_dye"), ("deploying", "minecraft:green_dye"), ("deploying", "minecraft:blue_dye"),
    ("filling", None, RESIST(25))], "colour_filter_glass")
processing("deploying", "polarizer_film", ["polymer_film", "minecraft:black_dye"], [res("polarizer_film")])
soldering("ccfl_lamp", "create:electron_tube", ["#c:dusts/glowstone", "copper_wire"], 1, 2, hand=True, line_scrap=10.0)
shaped("backlight_panel", ["G", "C", "S"], {"G": "display_glass", "C": "ccfl_lamp", "S": "create:iron_sheet"},
       "backlight_panel")
sequenced("segment_lcd", "lcd_backplane_segment", "incomplete_segment_lcd", [
    ("deploying", "clean_counter_glass"), ("filling", None, LC(50)), ("deploying", "molding_compound"),
    ("deploying", "polarizer_film"), ("deploying", "logic_chip")], "segment_lcd",
    extra_results=[("electronic_scrap", 10)], main_chance=90.0)
sequenced("mono_lcd_cell", "lcd_backplane_matrix", "incomplete_mono_lcd_cell", [
    ("deploying", "clean_counter_glass"), ("filling", None, LC(100)), ("deploying", "molding_compound"),
    ("deploying", "polarizer_film"), ("deploying", "polarizer_film")], "mono_lcd_cell",
    extra_results=[("scrap_substrate", 12)], main_chance=88.0)
sequenced("colour_lcd_cell", "lcd_backplane_tft", "incomplete_colour_lcd_cell", [
    ("deploying", "colour_filter_glass"), ("filling", None, LC(100)), ("deploying", "molding_compound"),
    ("deploying", "polarizer_film"), ("deploying", "polarizer_film")], "colour_lcd_cell",
    extra_results=[("scrap_substrate", 18)], main_chance=82.0)
soldering("mono_lcd_panel", "mono_lcd_cell", ["lcd_driver_chip", "lcd_driver_chip", "backlight_panel", "capacitor"], 2, 12)
soldering("colour_lcd_panel", "colour_lcd_cell",
          ["lcd_driver_chip", "lcd_driver_chip", "lcd_driver_chip", "logic_chip", "backlight_panel", "capacitor",
           "capacitor"], 3, 20, line_scrap=25.0)


# ---------------------------------------------------------------- computer hardware
# CPUs: a microprocessor die on a carrier, scaled by generation.
shaped("cpu_zif48_1", ["DDD", "DCD", "DDD"], {"D": "microprocessor_die", "C": "copper_wire"}, "cpu_zif48_1")
shaped("cpu_zif64_1", ["DDDD", "DCDC", "DDDD"], {"D": "microprocessor_die", "C": "copper_wire"}, "cpu_zif64_1")
shaped("cpu_zif64_2", ["DDDDD", "DCDCD", "DDDDD"], {"D": "microprocessor_die", "C": "gold_bonding_wire"}, "cpu_zif64_2")
shaped("cpu_zif128_2", ["DDDDDD", "DCDCD", "DDDDDD"],
       {"D": "microprocessor_die", "C": "gold_bonding_wire"}, "cpu_zif128_2")
shaped("cpu_zif128_3", ["DDDDDD", "DCDCDC", "DDDDDD"],
       {"D": "microprocessor_die", "C": "gold_bonding_wire"}, "cpu_zif128_3")
shaped("server_cpu_sp6_2", ["DDDDD", "DCDCD", "DDDDD"],
       {"D": "microprocessor_die", "C": "gold_bonding_wire"}, "server_cpu_sp6_2")
shaped("server_cpu_sp8_3", ["DDDDDD", "DCDCDC", "DDDDDD"],
       {"D": "microprocessor_die", "C": "gold_bonding_wire"}, "server_cpu_sp8_3")

# Motherboards: a bare PCB with a socket and supporting chips.
shaped("mb_zif48", ["PBP", "BDB", "PBP"],
       {"P": "processor_substrate", "B": "bare_green_pcb", "D": "logic_chip"}, "mb_zif48")
shaped("mb_zif64", ["PBPBP", "BDBDB", "PBPBP"],
       {"P": "processor_substrate", "B": "bare_green_pcb", "D": "logic_chip"}, "mb_zif64")
shaped("mb_zif128", ["PBPBPB", "BDBDBDB", "PBPBPB"],
       {"P": "processor_substrate", "B": "bare_blue_pcb", "D": "logic_chip"}, "mb_zif128")
shaped("server_mb_sp6", ["PBPBP", "BDBDB", "PBPBP"],
       {"P": "processor_substrate", "B": "blue_circuit_board", "D": "logic_chip"}, "server_mb_sp6")
shaped("server_mb_sp8", ["PBPBPB", "BDBDBDB", "PBPBPB"],
       {"P": "processor_substrate", "B": "blue_circuit_board", "D": "logic_chip"}, "server_mb_sp8")

# RAM: memory sticks repackaged with a controller chip.
shaped("ram_4k", ["M", "C"], {"M": "simm_30pin_module", "C": "logic_chip"}, "ram_4k")
shaped("ram_8k", ["MM", "CC"], {"M": "simm_72pin_module", "C": "logic_chip"}, "ram_8k")
shaped("ram_16k", ["M", "C"], {"M": "dimm_module", "C": "logic_chip"}, "ram_16k")
shaped("ram_32k", ["M", "C"], {"M": "ddr_module", "C": "logic_chip"}, "ram_32k")
shaped("ram_64k", ["M", "C", "C"], {"M": "ddr_module", "C": "microprocessor_die"}, "ram_64k")

# Coolers: heatsink + (for active ones) a propeller.
shaped("cooler_zif48", ["H"], {"H": "heatsink"}, "cooler_zif48")
shaped("cooler_zif64", ["PH", "HP"], {"P": "create:propeller", "H": "heatsink"}, "cooler_zif64")
shaped("cooler_zif128", ["PHH", "HHP", "PHH"], {"P": "create:propeller", "H": "heatsink"}, "cooler_zif128")
shaped("server_cooler_flat", ["HH", "HH"], {"H": "heatsink"}, "server_cooler_flat")

# OS installer floppies: a floppy preloaded with the operating system.
shaped("os_installer_floppy_525", ["F"], {"F": "floppy_disk_525"}, "os_installer_floppy_525")
shaped("os_installer_floppy_35", ["F"], {"F": "floppy_disk_35"}, "os_installer_floppy_35")

# ---------------------------------------------------------------- computer blocks
shaped("computer_case", ["MSM", "MPM", "MSM"],
       {"M": "create:iron_sheet", "S": "green_circuit_board", "P": "processor_substrate"}, "computer_case")
shaped("monitor", ["BSB", "BMB", "BSB"],
       {"B": "create:iron_sheet", "S": "mono_lcd_panel", "M": "backlight_panel"}, "monitor")
shaped("keyboard", ["PPP", "PCP", "PPP"],
       {"P": "create:iron_sheet", "C": "logic_chip"}, "keyboard")
shaped("mouse", ["PPP", "PCP", "PPP"],
       {"P": "create:iron_sheet", "C": "logic_chip"}, "mouse")
shaped("power_supply", ["CCC", "CBC", "CCC"],
       {"C": "create:copper_sheet", "B": "create:andesite_alloy"}, "power_supply")
shaped("server_power_supply", ["CCC", "CBC", "CCC", "CBC", "CCC"],
       {"C": "create:copper_sheet", "B": "create:andesite_alloy"}, "server_power_supply")
shaped("power_cable", ["W"], {"W": "copper_wire"}, "power_cable", 4)
shaped("video_cable", ["W"], {"W": "copper_wire"}, "video_cable", 4)
shaped("lithlink_cable", ["W"], {"W": "gold_bonding_wire"}, "lithlink_cable", 4)

# ---------------------------------------------------------------- sanity: no two sequenced recipes start identically
def _first_key(r):
    s0 = r["sequence"][0]
    extra = s0["ingredients"][1] if len(s0["ingredients"]) > 1 else None
    return (json.dumps(r["ingredient"], sort_keys=True), s0["type"], json.dumps(extra, sort_keys=True))


_seen = {}
for _p, _r in RECIPES.items():
    if _r["type"] != "create:sequenced_assembly":
        continue
    _k = _first_key(_r)
    assert _k not in _seen, f"ambiguous sequenced assembly start: {_p} vs {_seen[_k]}"
    _seen[_k] = _p
    # a standalone recipe of the same machine on the same input would steal the item
    _t, _extra = _k[1], _k[2]
    for _q, _o in RECIPES.items():
        if _o["type"] == _t and _o.get("ingredients") and json.dumps(_o["ingredients"][0], sort_keys=True) == _k[0]:
            _oe = json.dumps(_o["ingredients"][1], sort_keys=True) if len(_o["ingredients"]) > 1 else "null"
            assert _oe != _extra, f"sequenced {_p} collides with {_q}"
# the same for standalone cutting/pressing recipes (one saw/press recipe per input)
_single = {}
for _p, _r in RECIPES.items():
    if _r["type"] in ("create:cutting", "create:pressing", "create:sandpaper_polishing", "create:splashing",
                      f"{MOD}:air_shower"):
        _k = (_r["type"], json.dumps(_r["ingredients"][0], sort_keys=True))
        assert _k not in _single, f"duplicate {_r['type']} input: {_p} vs {_single[_k]}"
        _single[_k] = _p

# ---------------------------------------------------------------- Create limits (cutting: max 4 item outputs)
_LIMITS = {"create:cutting": 4, "create:pressing": 1, "create:sandpaper_polishing": 1, "create:splashing": 12,
           "create:milling": 4, "create:crushing": 7, "create:mixing": 9, "create:compacting": 9}


def _merge_results(results, limit):
    """Same expected yield, fewer entries: per item a guaranteed stack + one fractional roll.
    If that is still too many, the least important items (from the end) collapse to a guaranteed floor."""
    from collections import OrderedDict
    import math as _m
    exp = OrderedDict()
    for x in results:
        exp[x["id"]] = exp.get(x["id"], 0) + x.get("count", 1) * x.get("chance", 1.0)

    def build(collapsed):
        out = []
        for i, e in exp.items():
            whole, frac = int(_m.floor(e + 1e-9)), e - _m.floor(e + 1e-9)
            if i in collapsed:
                out.append({"id": i, "count": max(1, whole)})
                continue
            if whole:
                out.append({"id": i, "count": whole})
            if frac > 1e-6:
                out.append({"id": i, "count": 1, "chance": round(frac, 4)})
        return out

    collapsed = set()
    out = build(collapsed)
    for i in reversed(list(exp)):
        if len(out) <= limit:
            break
        collapsed.add(i)
        out = build(collapsed)
    assert len(out) <= limit, results
    return out


for _p, _r in RECIPES.items():
    _lim = _LIMITS.get(_r["type"])
    if _lim and len(_r.get("results", [])) > _lim:
        _r["results"] = _merge_results(_r["results"], _lim)
