# -*- coding: utf-8 -*-
"""
Content of Create: Lithography 0.2 - item list with names and lore (EN/RU).
Used by gen_data.py (models, lang, GeneratedItems.java) and gen_textures_v2.py.

kinds:  simple | described | seq (sequenced-assembly transitional, hidden from the tab)
        mask:<resolution level>:<durability> | filter:<CLEAN|ULTRACLEAN>:<durability> | target:<durability>
"""

ITEMS = []      # (id, kind, rarity, en, ru, tips_en, tips_ru)


def I(id, kind, rarity, en, ru, tip_en=(), tip_ru=()):
    if isinstance(tip_en, str):
        tip_en = [tip_en]
    if isinstance(tip_ru, str):
        tip_ru = [tip_ru]
    assert len(tip_en) == len(tip_ru), id
    if tip_en and kind == "simple":
        kind = "described"
    ITEMS.append((id, kind, rarity, en, ru, list(tip_en), list(tip_ru)))


def S(id, en, ru, rarity="COMMON"):
    """Sequenced-assembly transitional item."""
    I(id, "seq", rarity, en, ru)


# ------------------------------------------------------------------------------------------------ clean room
I("filter_media", "simple", "COMMON", "Filter Media", "Фильтрующее полотно",
  "Dense mat of glass micro-fibres.", "Плотный мат из стеклянного микроволокна.")
I("hepa_filter", "filter:CLEAN:240", "COMMON", "HEPA Filter", "HEPA-фильтр",
  ["Put into a Fan Filter Unit. Creates a clean zone below it.", "Wears out while the fan is running."],
  ["Вставляется в фильтровентиляционный модуль. Создаёт под ним чистую зону.", "Изнашивается, пока вентилятор работает."])
S("incomplete_ulpa_filter", "Incomplete ULPA Filter", "Незавершённый ULPA-фильтр")
I("ulpa_filter", "filter:ULTRACLEAN:160", "UNCOMMON", "ULPA Filter", "ULPA-фильтр",
  ["Ultra-low penetration filter: an ultraclean zone for steppers and scanners.", "Wears out faster than HEPA."],
  ["Фильтр сверхнизкой проницаемости: особо чистая зона для степперов и сканеров.", "Изнашивается быстрее HEPA."])
I("scrap_substrate", "simple", "COMMON", "Contaminated Substrate", "Загрязнённая подложка",
  ["A dust particle ruined the pattern. Crush it to recover silicon."],
  ["Пылинка испортила рисунок. Измельчите, чтобы вернуть кремний."])
I("scrap_boule", "simple", "COMMON", "Polycrystalline Ingot", "Поликристаллический слиток",
  ["Dust in the melt broke the single crystal. Crush it and try again."],
  ["Пыль в расплаве нарушила монокристалл. Измельчите и попробуйте снова."])
I("electronic_scrap", "simple", "COMMON", "Electronic Scrap", "Электронный лом",
  ["A board with cold or burnt joints. Crush it to recover metals."],
  ["Плата с непропаянными или сожжёнными контактами. Измельчите, чтобы вернуть металлы."])

# ------------------------------------------------------------------------------------------------ sputtering
I("zinc_oxide_target", "target:32", "COMMON", "Zinc Oxide Sputter Target", "Мишень из оксида цинка",
  ["Sputtered onto display glass as a transparent conductor."], ["Напыляется на стекло как прозрачный проводник."])
I("magnetic_alloy_target", "target:32", "UNCOMMON", "Magnetic Alloy Sputter Target", "Мишень из магнитного сплава",
  ["Thin magnetic film for glass platters and read heads."], ["Тонкая магнитная плёнка для стеклянных пластин и головок."])

# ------------------------------------------------------------------------------------------------ masks
MASKS = [  # id, level, transitional, en, ru
    ("dram_photomask", 1, "Memory Photomask", "Фотошаблон памяти"),
    ("video_photomask", 1, "Video Photomask", "Фотошаблон видеоконтроллера"),
    ("segment_lcd_photomask", 1, "Segment Display Photomask", "Фотошаблон сегментного индикатора"),
    ("matrix_lcd_photomask", 1, "Matrix Display Photomask", "Фотошаблон матричного дисплея"),
    ("graphics_reticle", 2, "Graphics Reticle", "Фотошаблон графического чипа"),
    ("head_reticle", 2, "Read Head Reticle", "Фотошаблон магнитных головок"),
    ("tft_reticle", 2, "TFT Reticle", "Фотошаблон TFT-матрицы"),
    ("dram_euv_reticle", 3, "EUV Memory Reticle", "EUV-фотошаблон памяти"),
    ("gpu_euv_reticle", 3, "EUV GPU Reticle", "EUV-фотошаблон GPU"),
]
for mid, lvl, en, ru in MASKS:
    S("incomplete_" + mid, "Incomplete " + en, "Незавершённый " + ru[0].lower() + ru[1:])
    I(mid, f"mask:{lvl}:{64 if lvl == 1 else 128}", ["COMMON", "UNCOMMON", "RARE"][lvl - 1], en, ru)

# ------------------------------------------------------------------------------------------------ wafers / glass
WAFER_KEYS = [  # key, en, ru, rarity
    ("dram", "Memory", "память", "COMMON"),
    ("video", "Video", "видео", "COMMON"),
    ("graphics", "Graphics", "графика", "UNCOMMON"),
    ("head", "Read Heads", "головки", "UNCOMMON"),
    ("hd_dram", "Dense Memory", "плотная память", "RARE"),
    ("gpu", "GPU", "GPU", "RARE"),
]
I("magnetic_film_wafer", "simple", "COMMON", "Magnetic Film Wafer", "Пластина с магнитной плёнкой")
I("coated_magnetic_wafer", "simple", "COMMON", "Resist-Coated Magnetic Wafer", "Магнитная пластина с фоторезистом")
for k, en, ru, rar in WAFER_KEYS:
    I(f"exposed_wafer_{k}", "simple", rar, f"Exposed Wafer ({en})", f"Экспонированная пластина ({ru})")
    S(f"incomplete_wafer_{k}", f"Processing Wafer ({en})", f"Обрабатываемая пластина ({ru})", rar)
    I(f"patterned_wafer_{k}", "simple", rar, f"Patterned Wafer ({en})", f"Структурированная пластина ({ru})")

GLASS_KEYS = [("segment", "Segment", "сегменты"), ("matrix", "Matrix", "матрица"), ("tft", "TFT", "TFT")]
I("display_glass", "simple", "COMMON", "Display Glass", "Дисплейное стекло")
I("clean_display_glass", "simple", "COMMON", "Washed Display Glass", "Промытое дисплейное стекло")
I("conductive_glass", "simple", "COMMON", "Conductive Glass", "Токопроводящее стекло",
  "Coated with a transparent zinc oxide film.", "Покрыто прозрачной плёнкой оксида цинка.")
I("coated_conductive_glass", "simple", "COMMON", "Resist-Coated Glass", "Стекло с фоторезистом")
for k, en, ru in GLASS_KEYS:
    I(f"exposed_glass_{k}", "simple", "COMMON", f"Exposed Glass ({en})", f"Экспонированное стекло ({ru})")
    S(f"incomplete_glass_{k}", f"Processing Glass ({en})", f"Обрабатываемое стекло ({ru})")
    I(f"rubbed_glass_{k}", "simple", "COMMON", f"Rubbed Glass ({en})", f"Натёртое стекло ({ru})",
      "Alignment layer rubbed - now full of lint. Needs an air shower.",
      "Ориентирующий слой натёрт, но весь в ворсинках. Нужен воздушный душ.")
    I(f"lcd_backplane_{k}", "simple", "COMMON", f"Display Backplane ({en})", f"Задняя подложка дисплея ({ru})")
I("rubbed_counter_glass", "simple", "COMMON", "Rubbed Counter Glass", "Натёртое покровное стекло",
  "Needs an air shower.", "Нужен воздушный душ.")
I("clean_counter_glass", "simple", "COMMON", "Counter Glass", "Покровное стекло")
S("incomplete_colour_filter", "Incomplete Colour Filter", "Незавершённый светофильтр")
I("colour_filter_glass", "simple", "UNCOMMON", "Colour Filter Glass", "Стекло со светофильтром",
  "Red, green and blue stripes for every pixel.", "Красные, зелёные и синие полоски для каждого пикселя.")

# ------------------------------------------------------------------------------------------------ dies
DIES = [
    ("logic_die", "Logic Die", "Кристалл логики", "COMMON"),
    ("dram_die", "Micron Memory Die", "Микронный кристалл памяти", "COMMON"),
    ("vram_die", "Micron Video Memory Die", "Микронный кристалл видеопамяти", "COMMON"),
    ("video_controller_die", "Video Controller Die", "Кристалл видеоконтроллера", "COMMON"),
    ("dense_vram_die", "Submicron Video Memory Die", "Субмикронный кристалл видеопамяти", "UNCOMMON"),
    ("graphics_die", "Graphics Die", "Графический кристалл", "UNCOMMON"),
    ("thin_film_head", "Thin-Film Head", "Тонкоплёночная головка", "UNCOMMON"),
    ("hd_dram_die", "Nanoscale Memory Die", "Нанометровый кристалл памяти", "RARE"),
    ("hd_vram_die", "Nanoscale Video Memory Die", "Нанометровый кристалл видеопамяти", "RARE"),
    ("gpu_die", "GPU Die", "Кристалл GPU", "RARE"),
]
for d, en, ru, rar in DIES:
    I(d, "simple", rar, en, ru)

# ------------------------------------------------------------------------------------------------ packages & chips
I("j_lead_frame", "simple", "COMMON", "J-Lead Frame", "Рамка с J-выводами")
I("thin_lead_frame", "simple", "COMMON", "Thin Lead Frame", "Тонкая выводная рамка")
CHIPS = [  # id, en, ru, rarity, tip_en, tip_ru
    ("logic_chip", "Logic Chip", "Микросхема логики", "COMMON",
     "A handful of gates in a plastic DIP. Old boards need lots of them.",
     "Горстка логических элементов в DIP-корпусе. Старым платам их нужно много."),
    ("video_controller_chip", "Video Controller", "Видеоконтроллер", "COMMON",
     "Big 40-pin chip that turns memory into a picture signal.",
     "Большая 40-выводная микросхема, превращающая память в видеосигнал."),
    ("lcd_driver_chip", "Display Driver", "Драйвер дисплея", "COMMON",
     "Drives the rows and columns of a matrix display.", "Управляет строками и столбцами матричного дисплея."),
    ("dip_dram_chip", "DIP Memory Chip", "Микросхема памяти DIP", "COMMON",
     ["Dies: one coarse memory die.", "The plain old package with two rows of legs."],
     ["Кристаллы: один крупный кристалл памяти.", "Простой старый корпус с двумя рядами ножек."]),
    ("soj_dram_chip", "SOJ Memory Chip", "Микросхема памяти SOJ", "COMMON",
     ["Dies: two coarse memory dies.", "J-shaped legs tucked under the body - fits on a narrow stick."],
     ["Кристаллы: два крупных кристалла памяти.", "J-образные выводы под корпусом - помещается на узкий модуль."]),
    ("tsop_dram_chip", "TSOP Memory Chip", "Микросхема памяти TSOP", "UNCOMMON",
     ["Dies: one submicron memory die.", "Thin and flat."],
     ["Кристаллы: один субмикронный кристалл памяти.", "Тонкий плоский корпус."]),
    ("stacked_dram_chip", "Stacked Memory Chip", "Сдвоенная микросхема памяти", "UNCOMMON",
     ["Dies: two submicron memory dies.", "Two TSOP packages soldered on top of each other."],
     ["Кристаллы: два субмикронных кристалла памяти.", "Два корпуса TSOP, спаянные друг на друге."]),
    ("bga_dram_chip", "BGA Memory Chip", "Микросхема памяти BGA", "RARE",
     ["Dies: one nanoscale memory die.", "Solder balls instead of legs."],
     ["Кристаллы: один нанометровый кристалл памяти.", "Шарики припоя вместо ножек."]),
    ("dip_vram_chip", "DIP Video Memory", "Видеопамять DIP", "COMMON",
     "Dual-port memory: the CPU writes while the screen is being read.",
     "Двухпортовая память: процессор пишет, пока экран читает."),
    ("soj_vram_chip", "SOJ Video Memory", "Видеопамять SOJ", "COMMON",
     "Two video memory dies in one package.", "Два кристалла видеопамяти в одном корпусе."),
    ("tsop_vram_chip", "TSOP Video Memory", "Видеопамять TSOP", "UNCOMMON",
     "Submicron video memory.", "Субмикронная видеопамять."),
    ("stacked_vram_chip", "Stacked Video Memory", "Сдвоенная видеопамять", "UNCOMMON",
     "Two TSOP video memories stacked together.", "Две микросхемы видеопамяти TSOP друг на друге."),
    ("bga_vram_chip", "BGA Video Memory", "Видеопамять BGA", "RARE",
     "Fast nanoscale graphics memory.", "Быстрая нанометровая графическая память."),
    ("graphics_chip", "Graphics Chip", "Графический чип", "UNCOMMON",
     "Draws lines and fills areas in colour by itself.", "Сам рисует линии и заливает области цветом."),
    ("gpu_chip", "GPU", "Графический процессор", "EPIC",
     "Flip-chip GPU: hundreds of tiny shaders, textures and polygons.",
     "GPU в корпусе flip-chip: сотни маленьких шейдеров, текстуры и полигоны."),
]
for cid, en, ru, rar, te, tr in CHIPS:
    S("incomplete_" + cid, "Incomplete " + en, "Незавершённая " + ru[0].lower() + ru[1:] if ru.startswith("Микросхема")
      else "Незавершённый компонент: " + ru)
    I(cid, "simple", rar, en, ru, te, tr)

# ------------------------------------------------------------------------------------------------ boards & parts
I("module_pcb", "simple", "COMMON", "Memory Stick Board", "Плата модуля памяти")
I("dimm_pcb", "simple", "UNCOMMON", "Multilayer Stick Board", "Многослойная плата модуля")
I("card_bracket", "simple", "COMMON", "Card Bracket", "Планка крепления платы")
I("heatsink", "simple", "COMMON", "Heatsink", "Радиатор")
I("graphics_cooler", "simple", "UNCOMMON", "Graphics Card Cooler", "Кулер видеокарты")

# ------------------------------------------------------------------------------------------------ memory sticks
STICKS = [  # id, en, ru, rarity, tip_en, tip_ru
    ("memory_expansion_board", "Memory Expansion Board", "Плата расширения памяти", "COMMON",
     ["A long board covered in DIP memory chips.", "Chips: DIP."], ["Длинная плата, усыпанная микросхемами DIP.", "Микросхемы: DIP."]),
    ("simm_30pin_module", "30-Pin Memory Stick", "Модуль памяти на 30 контактов", "COMMON",
     ["A narrow single-sided stick.", "Chips: SOJ."], ["Узкий односторонний модуль.", "Микросхемы: SOJ."]),
    ("simm_72pin_module", "72-Pin Memory Stick", "Модуль памяти на 72 контакта", "UNCOMMON",
     ["Wider stick with thin chips.", "Chips: TSOP."], ["Модуль пошире с тонкими микросхемами.", "Микросхемы: TSOP."]),
    ("dimm_module", "DIMM Memory Stick", "Модуль памяти DIMM", "UNCOMMON",
     ["Contacts on both sides, stacked chips.", "Chips: stacked TSOP."],
     ["Контакты с обеих сторон, сдвоенные микросхемы.", "Микросхемы: сдвоенные TSOP."]),
    ("ddr_module", "Double-Rate Memory Stick", "Модуль памяти с удвоенной скоростью", "RARE",
     ["Transfers data on both clock edges.", "Chips: BGA."], ["Передаёт данные по обоим фронтам такта.", "Микросхемы: BGA."]),
]
for sid, en, ru, rar, te, tr in STICKS:
    S("incomplete_" + sid, "Unsoldered " + en, "Непропаянный: " + ru[0].lower() + ru[1:])
    I(sid, "simple", rar, en, ru, te, tr)

# ------------------------------------------------------------------------------------------------ graphics cards
CARDS = [
    ("mono_text_adapter", "Monochrome Text Adapter", "Монохромный текстовый адаптер", "UNCOMMON",
     ["A long green card full of chips. Shows only text, in one colour.", "Chips: video controller, DIP video memory, logic."],
     ["Длинная зелёная плата, вся в микросхемах. Показывает только текст одним цветом.",
      "Микросхемы: видеоконтроллер, видеопамять DIP, логика."]),
    ("mono_graphics_adapter", "Monochrome Graphics Adapter", "Монохромный графический адаптер", "UNCOMMON",
     ["Still one colour, but every pixel can be drawn.", "Chips: video controller, SOJ video memory, logic."],
     ["По-прежнему один цвет, но можно рисовать каждый пиксель.", "Микросхемы: видеоконтроллер, видеопамять SOJ, логика."]),
    ("colour_graphics_adapter", "Colour Graphics Card", "Цветная видеокарта", "RARE",
     ["Colour picture drawn by a dedicated graphics chip.", "Chips: graphics chip, TSOP video memory."],
     ["Цветное изображение, нарисованное отдельным графическим чипом.", "Микросхемы: графический чип, видеопамять TSOP."]),
    ("accelerated_colour_card", "Accelerated Colour Card", "Ускоренная цветная видеокарта", "RARE",
     ["Moves windows and draws lines in hardware. Gets warm.", "Chips: graphics chip, stacked video memory."],
     ["Двигает окна и рисует линии аппаратно. Греется.", "Микросхемы: графический чип, сдвоенная видеопамять."]),
    ("graphics_card_3d", "3D Graphics Card", "3D-видеокарта", "EPIC",
     ["Textured polygons, a fan and a heatsink.", "Chips: GPU, BGA video memory."],
     ["Текстурированные полигоны, вентилятор и радиатор.", "Микросхемы: GPU, видеопамять BGA."]),
]
for cid, en, ru, rar, te, tr in CARDS:
    S("incomplete_" + cid, "Unsoldered " + en, "Непропаянная: " + ru[0].lower() + ru[1:])
    I(cid, "simple", rar, en, ru, te, tr)

# ------------------------------------------------------------------------------------------------ hard drives
I("metal_platter_blank", "simple", "COMMON", "Metal Platter Blank", "Металлическая заготовка диска")
I("polished_metal_platter", "simple", "COMMON", "Polished Metal Platter", "Полированный металлический диск")
I("oxide_platter", "simple", "COMMON", "Oxide-Coated Platter", "Диск с оксидным покрытием",
  "Spin-coated with rust-brown magnetic slurry.", "Покрыт ржаво-коричневой магнитной суспензией центрифугированием.")
I("glass_platter_blank", "simple", "COMMON", "Glass Platter Blank", "Стеклянная заготовка диска")
I("polished_glass_platter", "simple", "COMMON", "Polished Glass Platter", "Полированный стеклянный диск")
I("thin_film_platter", "simple", "UNCOMMON", "Thin-Film Platter", "Тонкоплёночный диск",
  "Mirror-smooth glass with a sputtered magnetic layer.", "Зеркально гладкое стекло с напылённым магнитным слоем.")
I("ferrite_core", "simple", "COMMON", "Ferrite Core", "Ферритовый сердечник")
S("incomplete_ferrite_head", "Unsoldered Ferrite Head", "Непропаянная ферритовая головка")
I("ferrite_head", "simple", "COMMON", "Ferrite Head", "Ферритовая головка",
  "A tiny wound ferrite core that reads and writes.", "Крошечный ферритовый сердечник с обмоткой - читает и пишет.")
I("head_arm", "simple", "COMMON", "Head Arm", "Рычаг головки")
S("incomplete_ferrite_head_stack", "Unsoldered Ferrite Head Stack", "Непропаянный блок ферритовых головок")
I("ferrite_head_stack", "simple", "COMMON", "Ferrite Head Stack", "Блок ферритовых головок")
S("incomplete_thin_film_head_stack", "Unsoldered Thin-Film Head Stack", "Непропаянный блок тонкоплёночных головок")
I("thin_film_head_stack", "simple", "UNCOMMON", "Thin-Film Head Stack", "Блок тонкоплёночных головок")
I("stepper_motor", "simple", "COMMON", "Stepper Motor", "Шаговый двигатель",
  "Moves the heads track by track. Clicky.", "Перемещает головки с дорожки на дорожку. Щёлкает.")
I("voice_coil_actuator", "simple", "UNCOMMON", "Voice Coil Actuator", "Звуковая катушка позиционера",
  "Swings the heads smoothly and very fast.", "Плавно и очень быстро поворачивает головки.")
I("spindle_motor", "simple", "COMMON", "Spindle Motor", "Шпиндельный двигатель")
I("hdd_chassis_525", "simple", "COMMON", "5.25\" Drive Chassis", "Корпус накопителя 5,25\"")
I("hdd_chassis_35", "simple", "COMMON", "3.5\" Drive Chassis", "Корпус накопителя 3,5\"")
I("hdd_cover", "simple", "COMMON", "Drive Cover", "Крышка накопителя")
S("incomplete_hda_525", "Assembling 5.25\" Disk Assembly", "Собираемый гермоблок 5,25\"")
S("incomplete_hda_35", "Assembling 3.5\" Disk Assembly", "Собираемый гермоблок 3,5\"")
I("unsealed_hda_525", "simple", "COMMON", "Open 5.25\" Disk Assembly", "Открытый гермоблок 5,25\"",
  "Dust between head and platter is fatal. Air shower it before closing.",
  "Пылинка между головкой и диском губительна. Перед закрытием - воздушный душ.")
I("unsealed_hda_35", "simple", "UNCOMMON", "Open 3.5\" Disk Assembly", "Открытый гермоблок 3,5\"",
  "Dust between head and platter is fatal. Air shower it before closing.",
  "Пылинка между головкой и диском губительна. Перед закрытием - воздушный душ.")
I("clean_hda_525", "simple", "COMMON", "Clean 5.25\" Disk Assembly", "Чистый гермоблок 5,25\"")
I("clean_hda_35", "simple", "UNCOMMON", "Clean 3.5\" Disk Assembly", "Чистый гермоблок 3,5\"")
S("incomplete_drive_controller_board", "Unsoldered Drive Controller", "Непропаянный контроллер накопителя")
I("drive_controller_board", "simple", "COMMON", "Drive Controller Board", "Плата контроллера накопителя")
S("incomplete_integrated_drive_board", "Unsoldered Integrated Drive Electronics", "Непропаянная встроенная электроника")
I("integrated_drive_board", "simple", "UNCOMMON", "Integrated Drive Electronics", "Встроенная электроника накопителя",
  "The controller lives on the drive itself.", "Контроллер находится прямо на накопителе.")
S("incomplete_hard_drive_525", "Incomplete 5.25\" Hard Drive", "Незавершённый жёсткий диск 5,25\"")
S("incomplete_hard_drive_35", "Incomplete 3.5\" Hard Drive", "Незавершённый жёсткий диск 3,5\"")
I("hard_drive_525", "hdd:64", "RARE", "5.25\" Hard Drive", "Жёсткий диск 5,25\"",
  ["Full height, heavy, loud. Metal platters, ferrite heads, stepper motor."],
  ["Полной высоты, тяжёлый и громкий. Металлические диски, ферритовые головки, шаговый двигатель."])
I("hard_drive_35", "hdd:256", "EPIC", "3.5\" Hard Drive", "Жёсткий диск 3,5\"",
  ["Glass platters, thin-film heads, voice coil. Quick and quiet."],
  ["Стеклянные диски, тонкоплёночные головки, звуковая катушка. Быстрый и тихий."])

# ------------------------------------------------------------------------------------------------ floppies
I("polymer_film", "simple", "COMMON", "Polymer Film", "Полимерная плёнка")
I("magnetic_film", "simple", "COMMON", "Magnetic Film", "Магнитная плёнка")
I("floppy_cookie", "simple", "COMMON", "Floppy Disk Medium", "Магнитный диск дискеты",
  "A flexible magnetic disc, also known as the cookie.", "Гибкий магнитный диск - «печенька».")
I("floppy_jacket", "simple", "COMMON", "Floppy Jacket", "Конверт дискеты")
I("floppy_shell", "simple", "COMMON", "Floppy Shell", "Корпус дискеты")
S("incomplete_floppy_disk_525", "Incomplete 5.25\" Floppy Disk", "Незавершённая дискета 5,25\"")
S("incomplete_floppy_disk_35", "Incomplete 3.5\" Floppy Disk", "Незавершённая дискета 3,5\"")
I("floppy_disk_525", "floppy:525:64", "COMMON", "5.25\" Floppy Disk", "Дискета 5,25\"",
  "Truly floppy. Don't bend it.", "Действительно гибкая. Не сгибать.")
I("floppy_disk_35", "floppy:35:128", "UNCOMMON", "3.5\" Floppy Disk", "Дискета 3,5\"",
  "Hard shell and a metal shutter.", "Жёсткий корпус и металлическая шторка.")
I("floppy_drive_525", "simple", "UNCOMMON", "5.25\" Floppy Drive", "Дисковод 5,25\"",
  "Close the latch after inserting the disk.", "После вставки дискеты закройте защёлку.")
I("floppy_drive_35", "simple", "UNCOMMON", "3.5\" Floppy Drive", "Дисковод 3,5\"",
  "Push the button to eject.", "Нажмите кнопку, чтобы извлечь дискету.")

# ------------------------------------------------------------------------------------------------ displays
I("polarizer_film", "simple", "COMMON", "Polarizer Film", "Поляризационная плёнка")
I("ccfl_lamp", "simple", "COMMON", "Cold Cathode Lamp", "Лампа с холодным катодом")
S("incomplete_ccfl_lamp", "Unsoldered Cold Cathode Lamp", "Непропаянная лампа с холодным катодом")
I("backlight_panel", "simple", "COMMON", "Backlight Panel", "Панель подсветки")
S("incomplete_segment_lcd", "Incomplete Segment Display", "Незавершённый сегментный индикатор")
I("segment_lcd", "simple", "COMMON", "Segment Display", "Сегментный индикатор",
  "Shows digits like a calculator. No backlight needed.", "Показывает цифры, как калькулятор. Подсветка не нужна.")
S("incomplete_mono_lcd_cell", "Incomplete Matrix Cell", "Незавершённая матричная ячейка")
I("mono_lcd_cell", "simple", "COMMON", "Monochrome Matrix Cell", "Монохромная матричная ячейка")
S("incomplete_mono_lcd_panel", "Unsoldered Monochrome Display", "Непропаянный монохромный дисплей")
I("mono_lcd_panel", "simple", "UNCOMMON", "Monochrome LCD Panel", "Монохромная ЖК-панель",
  "Grey-green pixels on a backlit grid.", "Серо-зелёные пиксели на подсвеченной сетке.")
S("incomplete_colour_lcd_cell", "Incomplete TFT Cell", "Незавершённая TFT-ячейка", "UNCOMMON")
I("colour_lcd_cell", "simple", "UNCOMMON", "Colour TFT Cell", "Цветная TFT-ячейка")
S("incomplete_colour_lcd_panel", "Unsoldered Colour Display", "Непропаянный цветной дисплей", "UNCOMMON")
I("colour_lcd_panel", "simple", "EPIC", "Colour TFT Panel", "Цветная TFT-панель",
  "One transistor behind every subpixel.", "За каждым субпикселем - свой транзистор.")

# ------------------------------------------------------------------------------------------------ computers
I("cpu_zif48_1", "simple", "UNCOMMON", "ZIF48 CPU", "ЦП ZIF48",
  ["Oldest processor: supports assembly, Rust and Lua.", "Runs the operating system and any program."],
  ["Старейший процессор: поддерживает ассемблер, Rust и Lua.", "Запускает операционную систему и любые программы."])
I("cpu_zif64_1", "simple", "UNCOMMON", "ZIF64 CPU v1", "ЦП ZIF64 v1",
  ["Supports assembly, Rust and Lua. A little faster than the ZIF48."],
  ["Поддерживает ассемблер, Rust и Lua. Немного быстрее ZIF48."])
I("cpu_zif64_2", "simple", "RARE", "ZIF64 CPU v2", "ЦП ZIF64 v2",
  ["Assembly only - no Rust, no Lua. Needs a ZIF64 cooler."],
  ["Только ассемблер, без Rust и Lua. Требует кулер ZIF64."])
I("cpu_zif128_2", "simple", "RARE", "ZIF128 CPU v2", "ЦП ZIF128 v2",
  ["Assembly only. Needs a ZIF128 cooler."],
  ["Только ассемблер. Требует кулер ZIF128."])
I("cpu_zif128_3", "simple", "EPIC", "ZIF128 CPU v3", "ЦП ZIF128 v3",
  ["Assembly only. The fastest consumer chip. Needs a ZIF128 cooler."],
  ["Только ассемблер. Самый быстрый потребительский чип. Требует кулер ZIF128."])
I("server_cpu_sp6_2", "simple", "RARE", "Server CPU SP6 v2", "Серверный ЦП SP6 v2",
  ["Server socket. Assembly only. Runs one or two per server board."],
  ["Серверный разъём. Только ассемблер. Идёт по два на серверную плату."])
I("server_cpu_sp8_3", "simple", "EPIC", "Server CPU SP8 v3", "Серверный ЦП SP8 v3",
  ["Server socket. Assembly only. The most powerful processor."],
  ["Серверный разъём. Только ассемблер. Самый мощный процессор."])
I("mb_zif48", "simple", "UNCOMMON", "ZIF48 Motherboard", "Плата ZIF48",
  ["2 RAM slots, 1 expansion slot. Cheap and simple."],
  ["2 слота RAM, 1 слот расширения. Простая и дешёвая."])
I("mb_zif64", "simple", "RARE", "ZIF64 Motherboard", "Плата ZIF64",
  ["4 RAM slots, 2 expansion slots."],
  ["4 слота RAM, 2 слота расширения."])
I("mb_zif128", "simple", "EPIC", "ZIF128 Motherboard", "Плата ZIF128",
  ["8 RAM slots, 3 expansion slots."],
  ["8 слотов RAM, 3 слота расширения."])
I("server_mb_sp6", "simple", "EPIC", "Server Motherboard SP6", "Серверная плата SP6",
  ["2 CPU sockets, 8 RAM slots, 2 expansion slots."],
  ["2 разъёма ЦП, 8 слотов RAM, 2 слота расширения."])
I("server_mb_sp8", "simple", "EPIC", "Server Motherboard SP8", "Серверная плата SP8",
  ["2 CPU sockets, 16 RAM slots, 3 expansion slots."],
  ["2 разъёма ЦП, 16 слотов RAM, 3 слота расширения."])
I("ram_4k", "simple", "COMMON", "4 KB RAM Module", "Модуль RAM 4 КБ",
  ["Older memory. Fits any board."],
  ["Старая память. Подходит для любой платы."])
I("ram_8k", "simple", "UNCOMMON", "8 KB RAM Module", "Модуль RAM 8 КБ",
  ["Older memory. Fits any board."],
  ["Старая память. Подходит для любой платы."])
I("ram_16k", "simple", "UNCOMMON", "16 KB RAM Module", "Модуль RAM 16 КБ",
  ["Newer memory. Only fits ZIF64 and newer boards."],
  ["Более новая память. Подходит только для плат ZIF64 и новее."])
I("ram_32k", "simple", "RARE", "32 KB RAM Module", "Модуль RAM 32 КБ",
  ["Newer memory. Only fits ZIF128 and server boards."],
  ["Более новая память. Подходит только для плат ZIF128 и серверных."])
I("ram_64k", "simple", "EPIC", "64 KB RAM Module", "Модуль RAM 64 КБ",
  ["Latest memory. Only fits server boards."],
  ["Самая новая память. Подходит только для серверных плат."])
I("cooler_zif48", "simple", "COMMON", "ZIF48 Cooler", "Кулер ZIF48",
  ["Passive heatsink. Cools the ZIF48."],
  ["Пассивный теплорассеиватель. Охлаждает ZIF48."])
I("cooler_zif64", "simple", "UNCOMMON", "ZIF64 Cooler", "Кулер ZIF64",
  ["Active cooler with a fan. Cools the ZIF64 and ZIF64 v2."],
  ["Активный кулер с вентилятором. Охлаждает ZIF64 и ZIF64 v2."])
I("cooler_zif128", "simple", "RARE", "ZIF128 Cooler", "Кулер ZIF128",
  ["Active cooler with a fan. Cools the ZIF128 CPUs."],
  ["Активный кулер с вентилятором. Охлаждает ЦП ZIF128."])
I("server_cooler_flat", "simple", "RARE", "Flat Server Cooler", "Плоский серверный кулер",
  ["Flat heatsink for server CPUs."],
  ["Плоский теплорассеиватель для серверных ЦП."])
I("os_installer_floppy_525", "floppy:525:64", "EPIC", "OS Installer Floppy 5.25\"", "Дискета установщика ОС 5,25\"",
  ["Bootable installer. Installs the operating system onto a hard drive.", "Use in a computer with a hard drive installed."],
  ["Загрузочный установщик. Устанавливает операционную систему на жёсткий диск.",
   "Используйте в компьютере со жёстким диском."])
I("os_installer_floppy_35", "floppy:35:128", "EPIC", "OS Installer Floppy 3.5\"", "Дискета установщика ОС 3,5\"",
  ["Bootable installer. Installs the operating system onto a hard drive.", "Use in a computer with a hard drive installed."],
  ["Загрузочный установщик. Устанавливает операционную систему на жёсткий диск.",
   "Используйте в компьютере со жёстким диском."])

