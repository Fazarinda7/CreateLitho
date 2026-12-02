# Create: Lithography — state and design (working document)

Аддон для **Create 6.0.10** на **NeoForge 1.21.1**: упрощённое, но правдоподобное производство
микроэлектроники. Начинается с кремниевого слитка, заканчивается видеокартами, жёсткими дисками и ЖК-дисплеями.

Текущая версия — **0.2.0** (до этого сессии). Сборка `./gradlew clean build` проходила, 18 автотестов, сервер запускался.
Это документ-сводка между этапами работы; **записи здесь не считаются доказательством того, что код работает** —
проверяйте по исходникам и тестам.

---

## Текущее состояние на начало сессии (ветка `arena/0f10f060-createlitho`, от `24ad17e`)

### Что уже есть (0.2.0)
- Полная цепочка: выращивание монокристалла → пластины → полировка → окисление → фоторезист → экспонирование →
  проявление/травление/легирование/металлизация → резка на кристаллы → корпусирование → платы.
- Свои машины: выращиватель кристаллов, 3 фотолитографа (контакт/DUV/EUV), камера напыления, паяльная станция,
  FFU, фильтрующая решётка. Остальное — штатные механизмы Create.
- Items для микроэлектроники: кристаллы, микросхемы (DIP→BGA), модули памяти, 5 видеокарт, жёсткие диски 5,25″/3,5″,
  дискета/дисковод, ЖК-дисплеи, оптика, маски, жидкости.
- **Компьютеров, плат, процессоров как работающих устройств НЕТ** — это то, что нужно добавить. Есть только
  детали (chips/cards/sticks/drives) как обычные предметы без блоков/логики.

### Архитектура (ключевые файлы)
- `src/main/java/dev/createlitho/CreateLitho.java` — мод, регистрация деферред-регистра, capability, stress impact.
- `registry/ModBlocks.java`, `ModBlockEntities.java`, `ModItems.java`, `GeneratedItems.java` (GENERATED из
  `tools/v2_items.py` через `tools/gen_data.py`), `ModRecipeTypes.java`, `ModCreativeTabs.java`.
- `content/machine/HorizontalKineticMachineBlock.java` + `ProcessingMachineBlockEntity.java` — база кинетических машин.
- `content/{grower,litho,sputter,solder,clean}/…` — блоки, block entity, рецепты.
- `client/render/*` — Flywheel-BER для машин; `client/CreateLithoClient.java` — регистрация рендереров.
- `gametest/LithoGameTests.java` — 18 GameTest на настоящем сервере (`runGameTestServer`).
- **Генерация ресурсов (data-driven)**: `tools/gen_textures.py` (0.1), `gen_textures_v2.py` (включает v2b),
  `gen_data.py` (models/blockstates/recipes/lang/`GeneratedItems.java`/ponder/gametest-структура),
  `v2_items.py` (список предметов), `v2_recipes.py` (рецепты), `lang_data.py`+`v2_lang.py` (локализация),
  `ponder_data.py` (Ponder-сцены). Запуск: `python3 tools/gen_textures_v2.py && python3 tools/gen_data.py`.
  Требуется Pillow (`pip install Pillow`).

### Ограничения окружения (важно!)
- В песочнице **нет Java/JDK и нет доступа к Maven** (reachable hosts: github.com, codeload.github.com, api.github.com,
  registry.npmjs.org, pypi.org, files.pythonhosted.org). `./gradlew build` **невозможен здесь** — не скачаются Create/Ponder/
  Registrate, нечего компилировать. Python-генераторы работают (`python3` + Pillow во venv).
- **Но у пользователя есть JDK** и `./gradlew build` запускается (по его отчёту). Поэтому скомпилированные ошибки
  корректируются: пайплайн генераторов зелёный, Java-коды проверяются реальной сборкой (см. ниже).

---

## Прогресс: система компьютеров (в работе)

Накоплено в этом session структурно; ресурсы сгенерированы через Python-генераторы и прошли их проверки (items/recipes/lang).
Java-коды проверялись реальной сборкой `./gradlew build` (у пользователя): первая — 33 ошибки (`case` — reserved keyword,
переименован пакет в `chassis`), вторая — 69 ошибок API NeoForge 1.21.1, **все исправлены** (commit `a95617e`), но сборку
после последнего исправления **повторно не запускали** — исход подтверждения неизвестнен.

### Создано (пакет `dev.createlitho.computer`)
- **hardware/** — модель оборудования: `SocketType`, `HardwareGen` (WEAK/MID/NEW, языки), `Language`,
  spec-records `CpuSpec/MotherboardSpec/RamSpec/GpuSpec/HddSpec/CoolerSpec/PsuSpec`, `HardwareRegistry`
  (item/block→spec + чистые правила совместимости `cpuFits/coolerFits/ramFits`). Ссылается на
  `GeneratedItems.*` (CPU/MB/RAM/COOLER) и `ModBlocks.POWER_SUPPLY/SERVER_POWER_SUPPLY`.
- **vm/** — VM: `Opcode` (унифиц. `[op,a,b,c]`), `Instruction`, `VmFault`, `VmIO` (порты 0=clear, 1=pixel/key,
  2=text, 3=colour; IN 1=keyboard, 2/3=mouse x/y), `Program` (NBT IntList), `Vm` (ограниченный интерпретатор,
  budget/tick, безопасный halt), `Assembler` (2 прохода, метки, MEMORY/ENTRY), `Runtime.print_int`,
  `SourceCompiler` (Rust/Lua-подмножества → bytecode; **ограниченные подмножества, не полный язык**).
- **storage/** — `FloppyDiskItem` (программа в NBT), `HardDriveItem` (OS + мини-файлсистема в NBT).
  В generaторе добавлены кастомные kinds `floppy:<fmt>:<kb>` и `hdd:<kb>`, так что дискеты/HDD теперь это
  эти классы (данные держатся на предмете).
- **case/** — `ComputerCaseBlock` (OPEN/PANEL(CLEAR,VENTED)/COLOR 0..15, окрашивание dye, onRemove→dropContents),
  `ComputerCaseBlockEntity` (26-slot inventory: MB/CPU/COOLER/RAM×16/EXP×3/DRIVE×4; power/heat/fan; VM boot;
  VmIO routing; save/load с volatile RAM/VM; togglePanel/insertFloppy/installOs/dropContents), `ComputerMenu`.
- **cable/** — `CableType` (POWER/VIDEO/LITHLNK), `CableBlockEntity` (подслеживает соединённые стороны,
  farDevice/farDeviceAs/directionTo), `CableBlock`.
- **power/** — `PowerSupplyBlock` + `PowerSupplyBlockEntity` (wattage/activeCooling из `PsuSpec`, вращение вентилятора),
  `PowerCableBlockEntity`.
- **monitor/** — `MonitorBlock`, `MonitorBlockEntity` (320×240 framebuffer + текст ≤480, авто-цвет/серый по GPU,
  volatile), `MonitorRenderer` (32×24 downscale + 5×7 bitmap-font).
- **peripheral/** — `KeyboardBlock`/`KeyboardBlockEntity`/`KeyboardMenu`, `MouseBlock`/`MouseBlockEntity`/`MouseMenu`
  (вопросные окна с вводом/движением, события по пакету `ComputerInputPayload`).
- **ComputerPrograms** — встроенные примеры (OS, blink, Lua/Rust demos) + документация портов.

### Регистрация и ресурсы
- `ModBlocks`: computer_case, monitor, keyboard, mouse, power_supply, server_power_supply,
  power_cable/video_cable/lithlink_cable. `ModBlockEntities`: COMPUTER_CASE, MONITOR, KEYBOARD, MOUSE,
  POWER_SUPPLY (два блока), POWER_CABLE, VIDEO_CABLE, LITHLNK_CABLE.
- `ModItems`: DescribedBlockItem для новых блоков. `ModMenus`: computer/keyboard/mouse.
- `tools/v2_items.py`: CPU×7, MB×5, RAM×5, COOLER×4, OS-installer floppies×2. `tools/v2_recipes.py`: рецепты для
  всего нового (включая блоки). `tools/lang_data.py`: имена блоков + GUI/goggle/tooltip ключи (EN/RU).
- `gen_textures_v2b.py`: textures для новых предметов и блоков. `gen_data.py`: block-модели/blockstates/loot/mineable
  для новых блоков; kind `floppy`/`hdd` в генераторе GeneratedItems.
- Скрины: `client/screen/{ComputerScreen,KeyboardScreen,MouseScreen}.java`; рендерер monitor зарегистрирован
  в `CreateLithoClient`; экраны — в `EquipmentClient`.

### Не сделано / ограничения (прямо сказано)
- **Сборка не повторялась после исправления API**: в песочнице нет JDK, поэтому `./gradlew build` здесь нельзя.
  У пользователя сборка проходила дважды; 69 ошибок API 1.21.1 исправлены (commit `a95617e`), но **финальная
  сборка после этого не запускалась** — возможны остаточные ошибки типа/API. Запуск GameTest (`./gradlew runGameTestServer`)
  тоже ещё не сделан.
- OS-installer дискеты создаются пустыми рецептом; `installOs` использует встроенную `ComputerPrograms.os()`
  при пустой дискете (fallback), так что установка работает.
- Drop содержимого корпуса при разрушении настроен (`onRemove`→`dropContents`).
- Серверные корпуса/rack, расширение сетевого обмена данными между серверами — **не реализованы** (планируется).

---

## Задача сессии: система функциональных компьютеров

Добавить полноценные работающие компьютеры, собираемые из компонентов. Каждый установленный компонент
реально влияет на работу. Связь с существующими цепочками (фотолитография, микросхемы, процессоры, платы, Create).

### План-архитектура (реализация в пакете `dev.createlitho.computer`)

#### 1. Модель оборудования (`computer/hardware/`)
Регистр spec-ов, привязанных к предметам. Каждый spec — данные, не логика.
- `CpuSpec`: поколение (1=weak, 2=mid, 3=new), сокет, вычислительная мощность, потребление Вт, тепло, языки.
- `MotherboardSpec`: сокет, слотов ОЗУ (2/4/8/16), слотов расширения (1–3), тип (обычный/серверный), потребление.
- `RamSpec`: ёмкость в КБ, поколение (технология).
- `GpuSpec`: видеопамять, цветная поддержка (bool), потребление, тепло, вращение вентилятора.
- `HddSpec`: ёмкость в КБ, формат (5,25″/3,5″).
- `CoolerSpec`: сокет, эффективность охлаждения, потребление, с вентилятором (bool).
- `PsuSpec`: мощность Вт, пассивное/активное охлаждение.
- `HardwareRegistry`: maps `Item` → spec; чистые функции совместимости (сокет CPU↔motherboard↔cooler,
  вместимость слотов, потребление).

#### 2. Виртуальная машина (`computer/vm/`)
- `Program`: bytecode `int[]`, точка входа, размер памяти, название, язык (`asm`/`rust`/`lua`).
- `Vm`: 8 регистров, стек, память `byte[]` (размер = установленное ОЗУ в КБ, с верхним пределом), IP, флаги,
  бюджет инструкций на тик. Опкоды: NOP, HALT, LOADI, LOADM/STOREM, LOADB/STOREB, ADD/SUB/MUL/DIV/MOD,
  AND/OR/XOR/SHL/SHR/NEG, CMP, JMP/JEQ/JNE/JLT/JGT/JLE/JGE, CALL/RET, PUSH/POP, IN/OUT.
- **Безопасность**: память ограничена, бюджет тики, деление на ноль, глубина стека, длина программы;
  **нет** доступа к файлам/сети/хост-коду.
- **Rust / Lua / assembly (документированное решение)**: исходное ограничение — «средние и новые CPU/GPU не
  поддерживают Rust». Берём его как есть:
  - **Поколение 1 (weakest/oldest) CPU**: ассемблер **+ Rust + Lua**.
  - **Поколение 2 (mid) CPU**: ассемблер **только** (Rust и Lua — нет).
  - **Поколение 3 (new) CPU**: ассемблер **только**.
  - **GPU** не выполняет программы (ускоряет отрисовку), поэтому Rust на GPU и так не поддерживается.
  - Rust и Lua реализуются как **ограниченные языки-субмножества**, которые компилируются в тот же bytecode
    (встроенный компилятор подмножества). Полный Rust как реальный язык — **не готов**, это явно обозначается,
    а не выдаётся за готовность. Ассемблер — полностью рабочий.

#### 3. Хранение программ и дискете (`computer/storage/`)
- Дискета — предмет с NBT `createlitho:floppy`: `program` (byte[]), `name`, `format` (525/35), `capacityKb`,
  `language`, `fsBlocks` (простая блоковая ФС для копии ОС).
- Установочная дискета с ОС: содержит boot-программу; «установка ОС» записывает программу в жёсткий диск
  (persist в NBT HDD). Компьютер запускает ОС из HDD, если она есть, иначе — из дискеты.
- Дисководы — компоненты, вставляемые в отсек дискеты компьютера; вставка/извлечение со звуком и анимацией;
  данные сохраняются при выгрузке мира, переносе предметов, перезапуске сервера.

#### 4. Корпус компьютера (`computer/chassis/`)
- `ComputerCaseBlock` + `ComputerCaseBlockEntity`: внутренний инвентарь (материнская плата, сокет CPU, слоты ОЗУ,
  слоты расширения, отсеки накопителей), состояние (крышка открыта/закрыта, тип боковой крышки clear/vented, цвет).
- Окрашивание в стандартные цвета Minecraft (16 красителей) — свойство цвета блока, не смешивание как у кожи.
- Блок-мент computes `ComputerState`: установленные CPU/RAM/GPU/HDD, суммарное ОЗУ (КБ), хранилище (КБ),
  потребление Вт, тепло, мощность вычислений, языки, использованные слоты расширения.
- Питается от БП через кабель питания; если потребление > мощности БП — throttle/выключение.
- Тики: выполнение VM с бюджетом, нагрев, вращение кулеров, звуки.
- GUI (`ComputerMenu`/`ComputerScreen`): установка компонентов, вставка дискет, запуск программ, просмотр статистики,
  форматирование дисков. При открытой крышке доступ к внутренним компонентам.

#### 5. Монитор (`computer/monitor/`)
- `MonitorBlock` + `MonitorBlockEntity`: framebuffer (логическое 320×240), режим (моно 16 оттенков серого / цвет 128 RGB).
- Подключается к GPU компьютера видеокабелем. Если GPU не цветной — цветной монитор показывает моно.
- Rendер без серьёзной нагрузки: framebuffer хранится в BE, BER рендерит масштабированным; обновление по
  «frame version» (только при изменении), неактивные мониторы не рендерят.

#### 6. Питание, провода, периферия (`computer/power/`, `computer/cable/`, `computer/peripheral/`)
- `PowerSupplyBlock`/`BE`: мощность, пассивное/активное охлаждение, вентилятор.
- Кабели: `PowerCableBlock` (БП↔компьютер/монитор), `VideoCableBlock` (GPU↔монитор), `LithLinkCableBlock`
  (peripheral-протокол, аналог USB — собственное название **LithLink**). Провода соединяются между устройствами,
  визуально провисают.
- Клавиатура/мышь: предметы, подключаются по LithLink, подают байты во входной порт VM.

#### 7. Охлаждение (`computer/cooling/`)
- Кулеры как предметы, ставящиеся на сокет; совместимость по сокету; более мощные CPU требуют эффективнее.
- Вентиляторы вращаются (анимация), серверные плоские кулеры. Звуки по комплектации.

#### 8. Серверные компьютеры и стойка (`computer/server/`)
- Открываемый серверный корпус; серверная стойка (`ServerRackBlock`) размещает несколько серверов;
  серверные платы (2 сокета, 8/16 ОЗУ), серверные процессоры, серверные кулеры.
- Обмен данными между серверами в стойке (сеть стойки).

#### 9. Библиотеки и примеры (`computer/lib/`, `docs/`)
- Пользовательские библиотеки для периферии и возможностей компьютера (память, накопители, дисководы, экран,
  ввод, сеть стойки). API и формат программ документированы с работающими примерами (ассемблер + подмножество Lua).

#### 10. Тесты
GameTest для критичной логики: совместимость компонентов, ресурсы/потребление, сохранение данных, работа дискет,
ограничения исполнения программ, цветовой fallback монитора. Проверка, что существующая функциональность не сломана.

### Порядок и чекпоинты
1. summary.md (этот файл) + план — done.
2. Модель оборудования + регистр + VM (ассемблер) + тест VM.
3. Корпус + сохранение + GUI-логика + тесты совместимости/питания.
4. Дискете/дисковод/хранилище + сохранение + тесты.
5. Монитор + GPU + видеокабель + framebuffer + тесты.
6. Питание/кабели/периф./охлаждение + звуки.
7. Сервер/стойка.
8. Рецепты/предметы/текстуры/локализация/Ponder.
9. Обновить summary.md, README, docs; генераторы; коммиты; PR.
10. Отчёт: что работает, что не закончено, тесты/сборка (сборка невозможна в окружении), путь к jar (нет), ветка/коммиты/PR.

### Что точно не реализуется/ограничено (будет явно обозначено)
- Полный компилятор Rust — только ограниченное субмножество; явно обозначено как незавершённое.
- Сборка `.jar` и запуск GameTest **в этой песочнице** — невозможно (нет Java/Maven). Но у пользователя есть JDK:
  `./gradlew build` запускался, 69 ошибок компиляции API 1.21.1 исправлены (commit `a95617e`). Финальная проверка
  сборки и GameTest — **повторный запуск всё ещё нужен**; ветка `arena/0f10f060-createlitho`, PR #2.
