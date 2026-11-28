"""Ponder scenes: texts (EN/RU, in the order the Java scene shows them) and the scene structures.

The Java side (client/ponder/LithoScenes.java) uses the same English strings; gen_data.py checks that the
order and the text match, so the lang keys text_1..text_N always line up.
"""
import gzip
import os
import struct

M = "createlitho"

SCENES = {
    "clean_room": ("Building a Clean Room", "Строим чистую комнату", [
        ("Dust ruins chips: lithography, crystal growing and sputtering need filtered air",
         "Пыль губит чипы: литографии, выращиванию кристаллов и напылению нужен фильтрованный воздух"),
        ("A Fan Filter Unit blows filtered air down onto machines up to 6 blocks below it",
         "Фильтровентиляционный модуль (FFU) гонит чистый воздух вниз, на машины до 6 блоков под ним"),
        ("It is powered by rotation from above",
         "Вращение подаётся сверху"),
        ("Insert a filter: HEPA makes the zone Clean, ULPA makes it Ultra-clean",
         "Вставьте фильтр: HEPA делает зону чистой, ULPA — сверхчистой"),
        ("Filters slowly wear out while the unit is running",
         "Пока модуль работает, фильтр постепенно изнашивается"),
        ("Contact aligners and the crystal grower need Clean air, steppers and EUV scanners need Ultra-clean air",
         "Контактному принтеру и выращивателю нужен чистый воздух, степперу и EUV-сканеру — сверхчистый"),
        ("People are the main source of dust: a player without a lab coat nearby lowers the air by one class",
         "Главный источник пыли — люди: игрок без лабораторного халата рядом понижает класс воздуха на один"),
        ("Contaminated products are thrown out of the front as scrap",
         "Загрязнённые изделия выбрасываются спереди как брак"),
    ]),
    "sputter_chamber": ("Thin Films in the Sputter Chamber", "Тонкие плёнки в камере напыления", [
        ("The Sputter Chamber coats wafers, glass and platters with thin films",
         "Камера магнетронного напыления покрывает пластины, стекло и диски тонкими плёнками"),
        ("Insert a sputter target first: it wears out, but is not consumed",
         "Сначала вставьте мишень: она изнашивается, но не расходуется"),
        ("Then insert the part to be coated",
         "Затем вставьте покрываемую деталь"),
        ("It needs at least medium speed and Clean air",
         "Нужна как минимум средняя скорость и чистый воздух"),
        ("Automation can insert from any side, but only coated parts come out",
         "Автоматика может загружать с любой стороны, а забирает только готовые детали"),
    ]),
    "soldering_station": ("Soldering Circuit Boards", "Пайка печатных плат", [
        ("The Soldering Station assembles boards, memory sticks, graphics cards and drives",
         "Паяльная станция собирает платы, модули памяти, видеокарты и накопители"),
        ("Put in the bare board, the components, solder and a soldering iron",
         "Положите голую плату, компоненты, припой и паяльник"),
        ("Then solder every joint in the board view: hold the iron on a pad until the solder flows",
         "Затем пропаяйте каждый контакт на схеме платы: держите паяльник на площадке, пока припой не растечётся"),
        ("Holding it too long burns the joint, and every burnt joint adds a chance of a defective board",
         "Если передержать, контакт сгорит, а каждый сгоревший контакт добавляет шанс брака"),
        ("Simple parts can be soldered by hand: hold the part in the off hand and use the soldering iron",
         "Простые детали можно паять вручную: держите деталь во второй руке и используйте паяльник"),
    ]),
    "air_shower": ("Air Shower", "Воздушный душ", [
        ("Some parts must be cleaned before a critical step",
         "Некоторые детали перед ответственным этапом нужно очистить"),
        ("An Encased Fan blowing through a Filter Screen creates an air shower",
         "Вентилятор, дующий сквозь фильтрующую решётку, создаёт воздушный душ"),
        ("Items in the air stream behind the screen get cleaned",
         "Предметы в потоке воздуха за решёткой очищаются"),
    ]),
}


def lang():
    en, ru = {}, {}
    for sid, (te, tr, texts) in SCENES.items():
        en[f"{M}.ponder.{sid}.header"] = te
        ru[f"{M}.ponder.{sid}.header"] = tr
        for i, (a, b) in enumerate(texts, 1):
            en[f"{M}.ponder.{sid}.text_{i}"] = a
            ru[f"{M}.ponder.{sid}.text_{i}"] = b
    return en, ru


def check_java(path):
    """Every scene's .text(...) calls must match SCENES in order."""
    import re
    src = open(path, encoding="utf-8").read()
    for sid, (te, tr, texts) in SCENES.items():
        m = re.search(r'scene\.title\("' + sid + r'", "([^"]*)"\);(.*?)(?=scene\.title\(|\Z)', src, re.S)
        assert m, f"ponder scene {sid} missing in {path}"
        assert m.group(1) == te, f"ponder {sid}: title differs"
        found = re.findall(r'\.text\("((?:[^"\\]|\\.)*)"\)', m.group(2))
        assert found == [t[0] for t in texts], f"ponder {sid}: texts differ\n{found}\n{[t[0] for t in texts]}"


# ============================================================================ structures
def _s(name):
    b = name.encode("utf-8")
    return struct.pack(">H", len(b)) + b


def _tag(t, name, payload):
    return bytes([t]) + _s(name) + payload


def _compound_payload(entries):
    return b"".join(entries) + b"\x00"


def write_structure(path, size, blocks):
    """blocks: {(x,y,z): (name, {prop: value})}; air is implicit."""
    palette, index = [], {}
    for pos, st in blocks.items():
        key = (st[0], tuple(sorted(st[1].items())))
        if key not in index:
            index[key] = len(palette)
            palette.append(key)
    pal = []
    for name, props in palette:
        entries = [_tag(8, "Name", _s(name))]
        if props:
            entries.append(_tag(10, "Properties", _compound_payload([_tag(8, k, _s(v)) for k, v in props])))
        pal.append(_compound_payload(entries))
    bl = []
    for pos, st in sorted(blocks.items()):
        key = (st[0], tuple(sorted(st[1].items())))
        bl.append(_compound_payload([
            _tag(9, "pos", bytes([3]) + struct.pack(">i", 3) + b"".join(struct.pack(">i", v) for v in pos)),
            _tag(3, "state", struct.pack(">i", index[key]))]))
    body = (_tag(3, "DataVersion", struct.pack(">i", 3955))
            + _tag(9, "size", bytes([3]) + struct.pack(">i", 3) + b"".join(struct.pack(">i", v) for v in size))
            + _tag(9, "palette", bytes([10]) + struct.pack(">i", len(pal)) + b"".join(pal))
            + _tag(9, "blocks", bytes([10]) + struct.pack(">i", len(bl)) + b"".join(bl))
            + _tag(9, "entities", bytes([0]) + struct.pack(">i", 0)))
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with gzip.open(path, "wb") as f:
        f.write(_tag(10, "", body + b"\x00"))


def base_plate(n=5):
    return {(x, 0, z): ("minecraft:white_concrete" if (x + z) % 2 == 0 else "minecraft:light_gray_concrete", {})
            for x in range(n) for z in range(n)}


def write_all(assets_dir):
    pd = os.path.join(assets_dir, "ponder")
    N = {"facing": "north"}
    motor_n = ("create:creative_motor", {"facing": "north"})
    motor_d = ("create:creative_motor", {"facing": "down"})
    # clean room: aligner (2,1,2) <- motor behind (2,1,3); FFU (2,4,2) <- motor above (2,5,2)
    b = base_plate()
    b.update({(2, 1, 2): (f"{M}:contact_aligner", N), (2, 1, 3): motor_n,
              (2, 4, 2): (f"{M}:fan_filter_unit", {}), (2, 5, 2): motor_d})
    write_structure(os.path.join(pd, "clean_room.nbt"), [5, 6, 5], b)
    # sputter chamber: chamber (2,1,2) <- motor (2,1,3); FFU (2,3,2) <- motor (2,4,2)
    b = base_plate()
    b.update({(2, 1, 2): (f"{M}:sputter_chamber", N), (2, 1, 3): motor_n,
              (2, 3, 2): (f"{M}:fan_filter_unit", {}), (2, 4, 2): motor_d})
    write_structure(os.path.join(pd, "sputter_chamber.nbt"), [5, 5, 5], b)
    # soldering station
    b = base_plate()
    b[(2, 1, 2)] = (f"{M}:soldering_station", N)
    write_structure(os.path.join(pd, "soldering_station.nbt"), [5, 2, 5], b)
    # air shower: motor (4,1,2) -> fan (3,1,2) -> screen (2,1,2) -> items at (0..1,1,2)
    b = base_plate()
    b.update({(4, 1, 2): ("create:creative_motor", {"facing": "west"}),
              (3, 1, 2): ("create:encased_fan", {"facing": "west"}),
              (2, 1, 2): (f"{M}:filter_screen", {})})
    write_structure(os.path.join(pd, "air_shower.nbt"), [5, 2, 5], b)
