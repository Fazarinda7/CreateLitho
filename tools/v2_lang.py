# -*- coding: utf-8 -*-
"""v0.2 translations: item names/lore come from v2_items.py, the rest is here."""
from v2_items import ITEMS

M = "createlitho"

EN_NAMES = {
    "sputter_chamber": "Sputter Chamber", "fan_filter_unit": "Fan Filter Unit", "filter_screen": "Filter Screen",
    "soldering_station": "Soldering Station", "soldering_iron": "Soldering Iron",
    "lab_coat": "Lab Coat", "lab_goggles": "Lab Goggles", "heart_glasses": "Heart Glasses",
    "magnetic_slurry": "Magnetic Slurry", "liquid_crystal": "Liquid Crystal",
    "magnetic_slurry_bucket": "Magnetic Slurry Bucket", "liquid_crystal_bucket": "Liquid Crystal Bucket",
}
RU_NAMES = {
    "sputter_chamber": "Камера магнетронного напыления", "fan_filter_unit": "Фильтровентиляционный модуль",
    "filter_screen": "Фильтрующая решётка", "soldering_station": "Паяльная станция", "soldering_iron": "Паяльник",
    "lab_coat": "Лабораторный халат", "lab_goggles": "Лабораторные очки", "heart_glasses": "Очки-сердечки",
    "magnetic_slurry": "Магнитная суспензия", "liquid_crystal": "Жидкий кристалл",
    "magnetic_slurry_bucket": "Ведро магнитной суспензии", "liquid_crystal_bucket": "Ведро жидкого кристалла",
}
EN_TIPS = {
    "sputter_chamber": ["Vacuum chamber: argon plasma knocks atoms off a target onto the substrate.",
                        "Needs medium speed and a clean zone. Insert a sputter target with right-click."],
    "fan_filter_unit": ["Mount it in the ceiling and power it with a shaft from above.",
                        "Air below it (up to 6 blocks) becomes clean or ultraclean, depending on the filter."],
    "filter_screen": ["Blow air through it with an Encased Fan: an air shower that removes dust and lint."],
    "soldering_station": ["Solder boards by hand: heat every joint just long enough.",
                          "Better yield than an automated deployer line."],
    "soldering_iron": ["Hold the part in the off hand and keep using the iron.",
                       "Components and solder are taken from the inventory.",
                       "Deployers can use it too - it is not consumed."],
    "lab_coat": ["Required in clean zones: every person without one lowers the air class.",
                 "Can be dyed like leather armour."],
    "lab_goggles": ["Show the same information as Engineer's Goggles."],
    "heart_glasses": ["Also work as Engineer's Goggles. Everything looks lovely."],
}
RU_TIPS = {
    "sputter_chamber": ["Вакуумная камера: аргоновая плазма выбивает атомы из мишени на подложку.",
                        "Нужны средняя скорость и чистая зона. Мишень вставляется правым кликом."],
    "fan_filter_unit": ["Установите в потолок и подведите вал сверху.",
                        "Воздух под ним (до 6 блоков) становится чистым или особо чистым - в зависимости от фильтра."],
    "filter_screen": ["Продувайте сквозь неё воздух вентилятором: воздушный душ сдувает пыль и ворс."],
    "soldering_station": ["Паяйте платы вручную: прогрейте каждый контакт ровно столько, сколько нужно.",
                          "Выход годных выше, чем у автоматической линии из дозаторов."],
    "soldering_iron": ["Держите деталь во второй руке и используйте паяльник.",
                       "Компоненты и припой берутся из инвентаря.",
                       "Дозаторы тоже умеют им паять - паяльник не расходуется."],
    "lab_coat": ["Обязателен в чистых зонах: каждый человек без халата понижает класс воздуха.",
                 "Красится, как кожаная броня."],
    "lab_goggles": ["Показывают то же, что и инженерные очки."],
    "heart_glasses": ["Тоже работают как инженерные очки. Всё выглядит прекрасно."],
}
EN_MISC = {
    f"fluid.{M}.magnetic_slurry": "Magnetic Slurry", f"fluid.{M}.liquid_crystal": "Liquid Crystal",
    f"cleanliness.{M}.none": "Ordinary air", f"cleanliness.{M}.clean": "Clean zone",
    f"cleanliness.{M}.ultraclean": "Ultraclean zone",
    f"resolution.{M}.micron": "Micron-scale", f"resolution.{M}.submicron": "Submicron",
    f"resolution.{M}.nanoscale": "Nanoscale",
    f"tooltip.{M}.mask.pattern": "Pattern: %s",
    f"tooltip.{M}.filter.provides": "Air: %s", f"tooltip.{M}.filter.life": "Running time left: about %s min",
    f"tooltip.{M}.target.left": "Enough for %s more substrates",
    f"goggles.{M}.ffu.no_filter": "No filter inserted", f"goggles.{M}.ffu.zone": "Zone below: %s",
    f"goggles.{M}.ffu.filter_life": "Filter: %s%%",
    f"goggles.{M}.air": "Air:", f"goggles.{M}.air.required": "Required: %s",
    f"goggles.{M}.air.contamination": "Contamination risk: %s%%",
    f"goggles.{M}.air.people": "People without lab coats: %s",
    f"goggles.{M}.target": "Target:", f"goggles.{M}.status.no_target": "No sputter target",
    f"gui.{M}.solder.hint": "Put a board into the vise and the components into the tray. Solder and a soldering iron go below.",
    f"gui.{M}.solder.missing": "Needs a soldering iron and %s solder",
    f"gui.{M}.solder.progress": "Joints: %s / %s",
    f"gui.{M}.solder.howto": "Hold on a pad, release in the green",
    f"gui.{M}.solder.burnt": "Burnt joints - defect chance %s%%",
    f"jei.{M}.sputtering": "Sputtering", f"jei.{M}.target": "target",
    f"jei.{M}.target_not_consumed": "Wears out, not consumed",
    f"jei.{M}.soldering": "Soldering", f"jei.{M}.soldering.solder": "Solder: %s", f"jei.{M}.soldering.joints": "Joints: %s",
    f"jei.{M}.soldering.hand": "Also with a hand-held soldering iron",
    f"jei.{M}.air_shower": "Air Shower", f"jei.{M}.air_shower.info": "Encased Fan blowing through a Filter Screen",
    f"jei.{M}.cleanliness": "Air: %s",
    f"{M}.ponder.tag.cleanroom": "Clean Room", f"{M}.ponder.tag.cleanroom.description": "Keeping dust away from chips",
    f"{M}.ponder.tag.microelectronics": "Microelectronics",
    f"{M}.ponder.tag.microelectronics.description": "Machines of Create: Lithography",
}
RU_MISC = {
    f"fluid.{M}.magnetic_slurry": "Магнитная суспензия", f"fluid.{M}.liquid_crystal": "Жидкий кристалл",
    f"cleanliness.{M}.none": "Обычный воздух", f"cleanliness.{M}.clean": "Чистая зона",
    f"cleanliness.{M}.ultraclean": "Особо чистая зона",
    f"resolution.{M}.micron": "Микронный", f"resolution.{M}.submicron": "Субмикронный",
    f"resolution.{M}.nanoscale": "Нанометровый",
    f"tooltip.{M}.mask.pattern": "Рисунок: %s",
    f"tooltip.{M}.filter.provides": "Воздух: %s", f"tooltip.{M}.filter.life": "Осталось работы: около %s мин",
    f"tooltip.{M}.target.left": "Хватит ещё на %s подложек",
    f"goggles.{M}.ffu.no_filter": "Фильтр не установлен", f"goggles.{M}.ffu.zone": "Зона под модулем: %s",
    f"goggles.{M}.ffu.filter_life": "Фильтр: %s%%",
    f"goggles.{M}.air": "Воздух:", f"goggles.{M}.air.required": "Требуется: %s",
    f"goggles.{M}.air.contamination": "Риск загрязнения: %s%%",
    f"goggles.{M}.air.people": "Людей без халатов: %s",
    f"goggles.{M}.target": "Мишень:", f"goggles.{M}.status.no_target": "Нет мишени",
    f"gui.{M}.solder.hint": "Положите плату в тиски, компоненты - в лоток. Припой и паяльник - ниже.",
    f"gui.{M}.solder.missing": "Нужны паяльник и припой: %s",
    f"gui.{M}.solder.progress": "Контакты: %s / %s",
    f"gui.{M}.solder.howto": "Зажмите на площадке, отпустите в зелёной зоне",
    f"gui.{M}.solder.burnt": "Сожжённые контакты - шанс брака %s%%",
    f"jei.{M}.sputtering": "Магнетронное напыление", f"jei.{M}.target": "мишень",
    f"jei.{M}.target_not_consumed": "Изнашивается, не расходуется",
    f"jei.{M}.soldering": "Пайка", f"jei.{M}.soldering.solder": "Припой: %s", f"jei.{M}.soldering.joints": "Контактов: %s",
    f"jei.{M}.soldering.hand": "Можно и ручным паяльником",
    f"jei.{M}.air_shower": "Воздушный душ", f"jei.{M}.air_shower.info": "Вентилятор, дующий сквозь фильтрующую решётку",
    f"jei.{M}.cleanliness": "Воздух: %s",
    f"{M}.ponder.tag.cleanroom": "Чистая комната", f"{M}.ponder.tag.cleanroom.description": "Как уберечь чипы от пыли",
    f"{M}.ponder.tag.microelectronics": "Микроэлектроника",
    f"{M}.ponder.tag.microelectronics.description": "Машины Create: Lithography",
}


def extend(en_names, en_tips, en_misc, ru_names, ru_tips, ru_misc):
    for (iid, kind, rarity, en, ru, te, tr) in ITEMS:
        en_names[iid] = en
        ru_names[iid] = ru
        if te:
            en_tips[iid] = te
            ru_tips[iid] = tr
    en_names.update(EN_NAMES)
    ru_names.update(RU_NAMES)
    en_tips.update(EN_TIPS)
    ru_tips.update(RU_TIPS)
    en_misc.update(EN_MISC)
    ru_misc.update(RU_MISC)
    import ponder_data
    pe, pr = ponder_data.lang()
    en_misc.update(pe)
    ru_misc.update(pr)
