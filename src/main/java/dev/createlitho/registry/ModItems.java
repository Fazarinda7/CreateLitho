package dev.createlitho.registry;

import com.simibubi.create.content.processing.sequenced.SequencedAssemblyItem;
import dev.createlitho.CreateLitho;
import dev.createlitho.content.computer.FloppyItem;
import dev.createlitho.content.item.DescribedBlockItem;
import dev.createlitho.content.item.DescribedItem;
import dev.createlitho.content.equipment.WearableItem;
import dev.createlitho.content.item.PhotomaskItem;
import dev.createlitho.content.solder.SolderingIronItem;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.List;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(CreateLitho.MOD_ID);
    /** Creative tab order. */
    public static final List<DeferredItem<? extends Item>> TAB_ORDER = new ArrayList<>();

    // ---------------------------------------------------------------- machines
    public static final DeferredItem<DescribedBlockItem> CRYSTAL_GROWER = block(ModBlocks.CRYSTAL_GROWER, Rarity.COMMON);
    public static final DeferredItem<DescribedBlockItem> CONTACT_ALIGNER = block(ModBlocks.CONTACT_ALIGNER, Rarity.COMMON);
    public static final DeferredItem<DescribedBlockItem> DUV_STEPPER = block(ModBlocks.DUV_STEPPER, Rarity.UNCOMMON);
    public static final DeferredItem<DescribedBlockItem> EUV_SCANNER = block(ModBlocks.EUV_SCANNER, Rarity.RARE);
    public static final DeferredItem<DescribedBlockItem> SPUTTER_CHAMBER = block(ModBlocks.SPUTTER_CHAMBER, Rarity.UNCOMMON);
    public static final DeferredItem<DescribedBlockItem> FAN_FILTER_UNIT = block(ModBlocks.FAN_FILTER_UNIT, Rarity.COMMON);
    public static final DeferredItem<DescribedBlockItem> FILTER_SCREEN = block(ModBlocks.FILTER_SCREEN, Rarity.COMMON);
    public static final DeferredItem<DescribedBlockItem> SOLDERING_STATION = block(ModBlocks.SOLDERING_STATION, Rarity.COMMON);
    public static final DeferredItem<DescribedBlockItem> PC_CASE = block(ModBlocks.PC_CASE, Rarity.COMMON);

    // ---------------------------------------------------------------- computer system
    // registry paths intentionally equal the core ComponentDef ids (see ComputerParts)
    public static final DeferredItem<Item> MOTHERBOARD_MK1 = computer("motherboard_mk1", Rarity.COMMON);
    public static final DeferredItem<Item> MOTHERBOARD_MK2 = computer("motherboard_mk2", Rarity.COMMON);
    public static final DeferredItem<Item> MOTHERBOARD_MK3 = computer("motherboard_mk3", Rarity.UNCOMMON);
    public static final DeferredItem<Item> SERVER_MOTHERBOARD = computer("server_motherboard", Rarity.UNCOMMON);
    public static final DeferredItem<Item> ADVANCED_SERVER_MOTHERBOARD = computer("advanced_server_motherboard", Rarity.RARE);

    public static final DeferredItem<Item> CPU_8088 = computer("cpu_8088", Rarity.COMMON);
    public static final DeferredItem<Item> CPU_8086 = computer("cpu_8086", Rarity.COMMON);
    public static final DeferredItem<Item> CPU_386 = computer("cpu_386", Rarity.COMMON);
    public static final DeferredItem<Item> CPU_486 = computer("cpu_486", Rarity.UNCOMMON);
    public static final DeferredItem<Item> CPU_PENTIUM = computer("cpu_pentium", Rarity.UNCOMMON);
    public static final DeferredItem<Item> CPU_PENTIUM_PRO = computer("cpu_pentium_pro", Rarity.RARE);
    public static final DeferredItem<Item> CPU_XEON = computer("cpu_xeon", Rarity.RARE);
    public static final DeferredItem<Item> CPU_EPYC = computer("cpu_epyc", Rarity.EPIC);

    public static final DeferredItem<Item> RAM_64K = computer("ram_64k", Rarity.COMMON);
    public static final DeferredItem<Item> RAM_256K = computer("ram_256k", Rarity.COMMON);
    public static final DeferredItem<Item> RAM_1024K = computer("ram_1024k", Rarity.COMMON);
    public static final DeferredItem<Item> RAM_4096K = computer("ram_4096k", Rarity.UNCOMMON);
    public static final DeferredItem<Item> RAM_16384K = computer("ram_16384k", Rarity.UNCOMMON);

    public static final DeferredItem<Item> HDD_5120K = computer("hdd_5120k", Rarity.COMMON);
    public static final DeferredItem<Item> HDD_20480K = computer("hdd_20480k", Rarity.COMMON);
    public static final DeferredItem<Item> HDD_81920K = computer("hdd_81920k", Rarity.UNCOMMON);
    public static final DeferredItem<Item> SSD_327680K = computer("ssd_327680k", Rarity.RARE);

    public static final DeferredItem<Item> GPU_MONO = computer("gpu_mono", Rarity.COMMON);
    public static final DeferredItem<Item> GPU_VGA = computer("gpu_vga", Rarity.UNCOMMON);
    public static final DeferredItem<Item> GPU_SVGA = computer("gpu_svga", Rarity.UNCOMMON);
    public static final DeferredItem<Item> GPU_SERVER = computer("gpu_server", Rarity.RARE);

    public static final DeferredItem<Item> PSU_150W = computer("psu_150w", Rarity.COMMON);
    public static final DeferredItem<Item> PSU_300W = computer("psu_300w", Rarity.COMMON);
    public static final DeferredItem<Item> PSU_500W = computer("psu_500w", Rarity.UNCOMMON);
    public static final DeferredItem<Item> PSU_SERVER_800W = computer("psu_server_800w", Rarity.UNCOMMON);
    public static final DeferredItem<Item> PSU_SERVER_800W_PASSIVE = computer("psu_server_800w_passive", Rarity.UNCOMMON);
    public static final DeferredItem<Item> PSU_SERVER_1200W = computer("psu_server_1200w", Rarity.RARE);

    public static final DeferredItem<Item> COOLER_SOCKET_A = computer("cooler_socket_a", Rarity.COMMON);
    public static final DeferredItem<Item> COOLER_SOCKET_B = computer("cooler_socket_b", Rarity.COMMON);
    public static final DeferredItem<Item> SERVER_COOLER_FLAT_1 = computer("server_cooler_flat_1", Rarity.UNCOMMON);
    public static final DeferredItem<Item> SERVER_COOLER_FLAT_2 = computer("server_cooler_flat_2", Rarity.UNCOMMON);
    public static final DeferredItem<Item> SERVER_COOLER_FLAT_3 = computer("server_cooler_flat_3", Rarity.RARE);

    public static final DeferredItem<Item> DISK_DRIVE_525 = computer("disk_drive_525", Rarity.COMMON);
    public static final DeferredItem<Item> DISK_DRIVE_35 = computer("disk_drive_35", Rarity.COMMON);
    public static final DeferredItem<Item> KEYBOARD = computer("keyboard", Rarity.COMMON);
    public static final DeferredItem<Item> MOUSE = computer("mouse", Rarity.COMMON);

    public static final DeferredItem<FloppyItem> FLOPPY_525 = add(ITEMS.register("floppy_525",
            () -> new FloppyItem(new Item.Properties().stacksTo(1))));
    public static final DeferredItem<FloppyItem> FLOPPY_35 = add(ITEMS.register("floppy_35",
            () -> new FloppyItem(new Item.Properties().stacksTo(1))));

    // ---------------------------------------------------------------- equipment
    public static final DeferredItem<SolderingIronItem> SOLDERING_IRON = add(ITEMS.register("soldering_iron",
            () -> new SolderingIronItem(new Item.Properties().durability(256))));
    public static final DeferredItem<WearableItem> LAB_COAT = add(ITEMS.register("lab_coat",
            () -> new WearableItem(ModArmorMaterials.LAB_COAT, ArmorItem.Type.CHESTPLATE, new Item.Properties()
                    .durability(ArmorItem.Type.CHESTPLATE.getDurability(8)))));
    public static final DeferredItem<WearableItem> LAB_GOGGLES = add(ITEMS.register("lab_goggles",
            () -> new WearableItem(ModArmorMaterials.LAB_GOGGLES, ArmorItem.Type.HELMET, new Item.Properties()
                    .durability(ArmorItem.Type.HELMET.getDurability(8)))));
    public static final DeferredItem<WearableItem> HEART_GLASSES = add(ITEMS.register("heart_glasses",
            () -> new WearableItem(ModArmorMaterials.HEART_GLASSES, ArmorItem.Type.HELMET, new Item.Properties()
                    .durability(ArmorItem.Type.HELMET.getDurability(8)).rarity(Rarity.UNCOMMON))));

    // ---------------------------------------------------------------- silicon refining
    public static final DeferredItem<Item> METALLURGICAL_SILICON = simple("metallurgical_silicon");
    public static final DeferredItem<Item> SILICON_DUST = simple("silicon_dust");
    public static final DeferredItem<Item> POLYSILICON = simple("polysilicon");
    public static final DeferredItem<Item> SILICON_SEED_CRYSTAL = described("silicon_seed_crystal", Rarity.COMMON);
    public static final DeferredItem<Item> QUARTZ_SEED_CRYSTAL = described("quartz_seed_crystal", Rarity.COMMON);

    // ---------------------------------------------------------------- monocrystals & wafers
    public static final DeferredItem<Item> SILICON_BOULE = described("silicon_boule", Rarity.UNCOMMON);
    public static final DeferredItem<Item> QUARTZ_BOULE = described("quartz_boule", Rarity.UNCOMMON);
    public static final DeferredItem<Item> SLICED_SILICON_WAFER = simple("sliced_silicon_wafer");
    public static final DeferredItem<Item> POLISHED_SILICON_WAFER = simple("polished_silicon_wafer");
    public static final DeferredItem<Item> OXIDIZED_SILICON_WAFER = simple("oxidized_silicon_wafer");
    public static final DeferredItem<Item> COATED_SILICON_WAFER = described("coated_silicon_wafer", Rarity.COMMON);
    public static final DeferredItem<Item> EXPOSED_WAFER_DIP = described("exposed_wafer_dip", Rarity.COMMON);
    public static final DeferredItem<Item> EXPOSED_WAFER_MEMORY = described("exposed_wafer_memory", Rarity.UNCOMMON);
    public static final DeferredItem<Item> EXPOSED_WAFER_CPU = described("exposed_wafer_cpu", Rarity.RARE);
    public static final DeferredItem<SequencedAssemblyItem> INCOMPLETE_WAFER_DIP = sequenced("incomplete_wafer_dip");
    public static final DeferredItem<SequencedAssemblyItem> INCOMPLETE_WAFER_MEMORY = sequenced("incomplete_wafer_memory");
    public static final DeferredItem<SequencedAssemblyItem> INCOMPLETE_WAFER_CPU = sequenced("incomplete_wafer_cpu");
    public static final DeferredItem<Item> PATTERNED_WAFER_DIP = simple("patterned_wafer_dip");
    public static final DeferredItem<Item> PATTERNED_WAFER_MEMORY = simple("patterned_wafer_memory", Rarity.UNCOMMON);
    public static final DeferredItem<Item> PATTERNED_WAFER_CPU = simple("patterned_wafer_cpu", Rarity.RARE);
    public static final DeferredItem<Item> DIP_PROCESSOR_DIE = simple("dip_processor_die");
    public static final DeferredItem<Item> MEMORY_DIE = simple("memory_die", Rarity.UNCOMMON);
    public static final DeferredItem<Item> MICROPROCESSOR_DIE = simple("microprocessor_die", Rarity.RARE);
    public static final DeferredItem<Item> DEFECTIVE_DIE = described("defective_die", Rarity.COMMON);

    // ---------------------------------------------------------------- optics & masks
    public static final DeferredItem<Item> QUARTZ_PLATE = simple("quartz_plate");
    public static final DeferredItem<Item> POLISHED_QUARTZ_PLATE = simple("polished_quartz_plate");
    public static final DeferredItem<Item> OPTICAL_LENS = simple("optical_lens");
    public static final DeferredItem<Item> CHROME_MASK_BLANK = described("chrome_mask_blank", Rarity.COMMON);
    public static final DeferredItem<SequencedAssemblyItem> INCOMPLETE_DIP_PHOTOMASK = sequenced("incomplete_dip_photomask");
    public static final DeferredItem<SequencedAssemblyItem> INCOMPLETE_MEMORY_RETICLE = sequenced("incomplete_memory_reticle");
    public static final DeferredItem<SequencedAssemblyItem> INCOMPLETE_CPU_EUV_RETICLE = sequenced("incomplete_cpu_euv_reticle");
    public static final DeferredItem<PhotomaskItem> DIP_PHOTOMASK = mask("dip_photomask", 1, 64, Rarity.COMMON);
    public static final DeferredItem<PhotomaskItem> MEMORY_RETICLE = mask("memory_reticle", 2, 128, Rarity.UNCOMMON);
    public static final DeferredItem<PhotomaskItem> CPU_EUV_RETICLE = mask("cpu_euv_reticle", 3, 128, Rarity.RARE);
    public static final DeferredItem<SequencedAssemblyItem> INCOMPLETE_MULTILAYER_MIRROR = sequenced("incomplete_multilayer_mirror");
    public static final DeferredItem<Item> MULTILAYER_MIRROR = described("multilayer_mirror", Rarity.UNCOMMON);
    public static final DeferredItem<Item> EXCIMER_LASER = described("excimer_laser", Rarity.UNCOMMON);
    public static final DeferredItem<Item> EUV_LIGHT_SOURCE = described("euv_light_source", Rarity.RARE);

    // ---------------------------------------------------------------- electronic components
    public static final DeferredItem<Item> COPPER_WIRE = simple("copper_wire");
    public static final DeferredItem<Item> GOLD_BONDING_WIRE = simple("gold_bonding_wire");
    public static final DeferredItem<Item> SOLDER = simple("solder");
    public static final DeferredItem<Item> RESISTOR = simple("resistor");
    public static final DeferredItem<Item> CAPACITOR = simple("capacitor");
    public static final DeferredItem<Item> CRYSTAL_OSCILLATOR = simple("crystal_oscillator");
    public static final DeferredItem<Item> LEAD_FRAME = simple("lead_frame");
    public static final DeferredItem<Item> MOLDING_COMPOUND = simple("molding_compound");
    public static final DeferredItem<Item> PROCESSOR_SUBSTRATE = simple("processor_substrate");
    public static final DeferredItem<Item> INTEGRATED_HEAT_SPREADER = simple("integrated_heat_spreader");
    public static final DeferredItem<SequencedAssemblyItem> INCOMPLETE_DIP_PROCESSOR = sequenced("incomplete_dip_processor");
    public static final DeferredItem<Item> DIP_PROCESSOR = described("dip_processor", Rarity.UNCOMMON);
    public static final DeferredItem<SequencedAssemblyItem> INCOMPLETE_MICROPROCESSOR = sequenced("incomplete_microprocessor");
    public static final DeferredItem<Item> MICROPROCESSOR = described("microprocessor", Rarity.EPIC);

    // ---------------------------------------------------------------- printed circuit boards
    public static final DeferredItem<Item> GLASS_FIBER = simple("glass_fiber");
    public static final DeferredItem<Item> PCB_LAMINATE = simple("pcb_laminate");
    public static final DeferredItem<Item> COPPER_CLAD_LAMINATE = simple("copper_clad_laminate");
    public static final DeferredItem<SequencedAssemblyItem> INCOMPLETE_GREEN_PCB = sequenced("incomplete_green_pcb");
    public static final DeferredItem<Item> BARE_GREEN_PCB = simple("bare_green_pcb");
    public static final DeferredItem<SequencedAssemblyItem> INCOMPLETE_BLUE_PCB = sequenced("incomplete_blue_pcb");
    public static final DeferredItem<Item> BARE_BLUE_PCB = simple("bare_blue_pcb", Rarity.UNCOMMON);
    public static final DeferredItem<SequencedAssemblyItem> INCOMPLETE_GREEN_CIRCUIT_BOARD = sequenced("incomplete_green_circuit_board");
    public static final DeferredItem<Item> GREEN_CIRCUIT_BOARD = described("green_circuit_board", Rarity.UNCOMMON);
    public static final DeferredItem<SequencedAssemblyItem> INCOMPLETE_BLUE_CIRCUIT_BOARD = sequenced("incomplete_blue_circuit_board");
    public static final DeferredItem<Item> BLUE_CIRCUIT_BOARD = described("blue_circuit_board", Rarity.EPIC);

    // ---------------------------------------------------------------- helpers
    static DeferredItem<Item> simple(String name) {
        return simple(name, Rarity.COMMON);
    }

    static DeferredItem<Item> simple(String name, Rarity rarity) {
        return add(ITEMS.register(name, () -> new Item(new Item.Properties().rarity(rarity))));
    }

    static DeferredItem<Item> described(String name, Rarity rarity) {
        return add(ITEMS.register(name, () -> new DescribedItem(new Item.Properties().rarity(rarity))));
    }

    /** Computer part: stacks to 1, tooltip via DescribedItem, registry path = core ComponentDef id. */
    static DeferredItem<Item> computer(String name, Rarity rarity) {
        return add(ITEMS.register(name, () -> new DescribedItem(new Item.Properties().stacksTo(1).rarity(rarity))));
    }

    static DeferredItem<SequencedAssemblyItem> sequenced(String name) {
        // transitional items are intentionally not shown in the creative tab (same as Create)
        return ITEMS.register(name, () -> new SequencedAssemblyItem(new Item.Properties().stacksTo(1)));
    }

    static DeferredItem<PhotomaskItem> mask(String name, int tier, int durability, Rarity rarity) {
        return add(ITEMS.register(name, () -> new PhotomaskItem(new Item.Properties().durability(durability).rarity(rarity), tier)));
    }

    private static DeferredItem<DescribedBlockItem> block(DeferredBlock<? extends Block> block, Rarity rarity) {
        return add(ITEMS.register(block.getId().getPath(), () -> new DescribedBlockItem(block.get(), new Item.Properties().rarity(rarity))));
    }

    static <T extends Item> DeferredItem<T> add(DeferredItem<T> item) {
        TAB_ORDER.add(item);
        return item;
    }

    static {
        GeneratedItems.init();
        dev.createlitho.content.computer.ComputerParts.init();
    }

    private ModItems() {}
}
