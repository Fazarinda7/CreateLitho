package dev.createlitho;

import com.mojang.logging.LogUtils;
import com.simibubi.create.api.stress.BlockStressValues;
import com.simibubi.create.content.equipment.goggles.GogglesItem;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import dev.createlitho.content.litho.LithoTier;
import dev.createlitho.registry.*;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import org.slf4j.Logger;

@Mod(CreateLitho.MOD_ID)
public class CreateLitho {
    public static final String MOD_ID = "createlitho";
    public static final Logger LOGGER = LogUtils.getLogger();

    public CreateLitho(IEventBus modBus, ModContainer container) {
        ModFluids.register(modBus);
        ModBlocks.BLOCKS.register(modBus);
        ModItems.ITEMS.register(modBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modBus);
        ModRecipeTypes.register(modBus);
        ModCreativeTabs.TABS.register(modBus);
        ModMenus.MENUS.register(modBus);
        ModArmorMaterials.MATERIALS.register(modBus);
        ModFanTypes.TYPES.register(modBus);
        modBus.addListener(dev.createlitho.network.SolderPayload::register);
        modBus.addListener(dev.createlitho.network.ComputerInputPayload::register);

        modBus.addListener(this::commonSetup);
        modBus.addListener(this::registerCapabilities);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            // Stress impact (su per RPM) - integrates with Create's kinetic network & goggles
            BlockStressValues.IMPACTS.register(ModBlocks.CRYSTAL_GROWER.get(), () -> 4.0);
            BlockStressValues.IMPACTS.register(ModBlocks.CONTACT_ALIGNER.get(), () -> LithoTier.CONTACT.stressImpact);
            BlockStressValues.IMPACTS.register(ModBlocks.DUV_STEPPER.get(), () -> LithoTier.STEPPER.stressImpact);
            BlockStressValues.IMPACTS.register(ModBlocks.EUV_SCANNER.get(), () -> LithoTier.EUV.stressImpact);
            BlockStressValues.IMPACTS.register(ModBlocks.SPUTTER_CHAMBER.get(), () -> 6.0);
            BlockStressValues.IMPACTS.register(ModBlocks.FAN_FILTER_UNIT.get(), () -> 2.0);
            // lab goggles and heart glasses show Create's goggle overlay
            GogglesItem.addIsWearingPredicate(player -> {
                ItemStack head = player.getItemBySlot(EquipmentSlot.HEAD);
                return head.is(ModItems.LAB_GOGGLES.get()) || head.is(ModItems.HEART_GLASSES.get());
            });
        });
    }

    private void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.CRYSTAL_GROWER.get(),
                (be, side) -> be.getAutomationHandler());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.PHOTOLITHOGRAPH.get(),
                (be, side) -> be.getAutomationHandler());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.SPUTTER_CHAMBER.get(),
                (be, side) -> be.getAutomationHandler());
    }
}
