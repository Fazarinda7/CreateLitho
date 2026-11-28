# Create: Lithography 0.2 — design notes (working document)

## Progression concept (no "tiers"/"levels" in UI)
* **Разрешение / техпроцесс** (resolution class) — named, no numbers:
  `micron` «Микронный» (Contact Aligner) → `submicron` «Субмикронный» (DUV Stepper) → `nanoscale` «Нанометровый» (EUV).
  Masks carry a pattern class; a lithograph exposes patterns of its own class or coarser.
* **Чистота среды** (air cleanliness): `none` «Обычный воздух» → `clean` «Чистая зона» (HEPA) → `ultraclean` «Особо чистая зона» (ULPA).
  Provided by Fan Filter Units (FFU) mounted ≤6 blocks above, ±1 horizontally. Each player within 5 blocks not wearing
  a lab coat lowers cleanliness one class. Missing 1 class → 50 % contaminated output, missing 2 → 90 %.
  * Crystal grower, contact aligner, sputter chamber: clean. DUV stepper, EUV scanner: ultraclean.
* **Air shower** (custom Create fan processing): encased fan blowing through a *HEPA Filter Screen* — required step
  before sealing hard-disk head-disk assemblies and before filling LCD cells.
* Wet clean = Create *washing* (splashing) for wafers, platters, display glass.

## Litho products (mask → wafer/glass → dies)
| key | class | mask | substrate | dies |
|---|---|---|---|---|
| dip | micron | dip_photomask | wafer | dip_processor_die |
| dram | micron | dram_photomask | wafer | dram_die |
| video | micron | video_photomask | wafer | video_controller_die + logic_die |
| segment | micron | segment_lcd_photomask | conductive glass | (glass → segment LCD) |
| matrix | micron | matrix_lcd_photomask | conductive glass | (glass → mono matrix LCD) |
| dense_dram | submicron | dram_reticle | wafer | dense_dram_die |
| graphics | submicron | graphics_reticle | wafer | graphics_die |
| head | submicron | head_reticle | wafer | thin_film_head |
| tft | submicron | tft_reticle | conductive glass | (glass → colour TFT LCD) |
| cpu | nanoscale | cpu_euv_reticle | wafer | microprocessor_die |
| hd_dram | nanoscale | dram_euv_reticle | wafer | hd_dram_die |
| gpu | nanoscale | gpu_euv_reticle | wafer | gpu_die |

## Memory (no capacities: packages and sticks progress by technology, not by numbers)
RAM chips by package: DIP (1 micron memory die) → SOJ (2 micron dies) → TSOP (submicron die) →
stacked TSOP (2 submicron dies) → BGA (nanoscale die). Video memory uses the matching video memory dies.
Memory boards, each 4 chips: expansion board (DIP) → 30-pin stick (SOJ) → 72-pin stick (TSOP) →
DIMM (stacked TSOP) → double-rate stick (BGA).

## Graphics cards (no tier names, no capacities)
mono_text_adapter (long green card: video controller, DIP video memory, logic) · mono_graphics_adapter (SOJ video memory) ·
colour_graphics_adapter (graphics chip, TSOP video memory) · accelerated_colour_card (stacked video memory, heatsink) ·
graphics_card_3d (GPU flip-chip, BGA video memory, heatsink + fan).

## Storage
HDD 5.25″: metal platters, ferrite heads, stepper actuator. HDD 3.5″: glass platters, thin-film heads (litho), voice-coil.
Unsealed HDA → air shower → clean HDA → cover/seal/controller → drive. Floppies 5.25″/3.5″ (polymer film + magnetic
slurry), floppy drives 5.25″/3.5″.

## LCD
Display glass → wash → sputter AZO → resist → litho → develop/etch → polyimide + rubbing (sandpaper deploy) → air shower →
cell assembly (counter glass / colour filter, LC fill, seal, polarisers, drivers, backlight) → segment / mono matrix / colour TFT.

## New machines / blocks
FFU (kinetic, filter slot), Sputter Chamber (kinetic, target slot, clean zone), HEPA Filter Screen (fan catalyst),
Soldering Station (GUI mini-game), Soldering Iron (hand tool + deployer tool).

## Equipment
Lab coat (dyeable, custom model with coat tails, required for clean zones), Lab goggles & Heart glasses (Create goggle overlay).
