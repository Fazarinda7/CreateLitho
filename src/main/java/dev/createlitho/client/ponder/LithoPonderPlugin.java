package dev.createlitho.client.ponder;

import dev.createlitho.CreateLitho;
import dev.createlitho.registry.GeneratedItems;
import dev.createlitho.registry.ModItems;
import net.createmod.ponder.api.registration.PonderPlugin;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.createmod.ponder.api.registration.PonderTagRegistrationHelper;
import net.minecraft.resources.ResourceLocation;

/** Ponder scenes (hold W over the item) for the clean room equipment and the v0.2 machines. */
public class LithoPonderPlugin implements PonderPlugin {
    public static final ResourceLocation CLEANROOM = CreateLitho.id("cleanroom");
    public static final ResourceLocation MICROELECTRONICS = CreateLitho.id("microelectronics");

    @Override
    public String getModId() {
        return CreateLitho.MOD_ID;
    }

    @Override
    public void registerScenes(PonderSceneRegistrationHelper<ResourceLocation> helper) {
        helper.forComponents(ModItems.FAN_FILTER_UNIT.getId(), GeneratedItems.HEPA_FILTER.getId(), GeneratedItems.ULPA_FILTER.getId(),
                        ModItems.LAB_COAT.getId())
                .addStoryBoard("clean_room", LithoScenes::cleanRoom, CLEANROOM);
        helper.forComponents(ModItems.SPUTTER_CHAMBER.getId(), GeneratedItems.MAGNETIC_ALLOY_TARGET.getId(),
                        GeneratedItems.ZINC_OXIDE_TARGET.getId())
                .addStoryBoard("sputter_chamber", LithoScenes::sputterChamber, MICROELECTRONICS);
        helper.forComponents(ModItems.SOLDERING_STATION.getId(), ModItems.SOLDERING_IRON.getId())
                .addStoryBoard("soldering_station", LithoScenes::solderingStation, MICROELECTRONICS);
        helper.forComponents(ModItems.FILTER_SCREEN.getId())
                .addStoryBoard("air_shower", LithoScenes::airShower, CLEANROOM);
    }

    @Override
    public void registerTags(PonderTagRegistrationHelper<ResourceLocation> helper) {
        helper.registerTag(CLEANROOM).addToIndex().item(ModItems.FAN_FILTER_UNIT.get(), true, false)
                .title("Clean Room").description("Keeping dust away from chips").register();
        helper.registerTag(MICROELECTRONICS).addToIndex().item(ModItems.EUV_SCANNER.get(), true, false)
                .title("Microelectronics").description("Machines of Create: Lithography").register();
        helper.addToTag(CLEANROOM).add(ModItems.FAN_FILTER_UNIT.getId()).add(ModItems.FILTER_SCREEN.getId())
                .add(GeneratedItems.HEPA_FILTER.getId()).add(GeneratedItems.ULPA_FILTER.getId()).add(ModItems.LAB_COAT.getId());
        helper.addToTag(MICROELECTRONICS).add(ModItems.CRYSTAL_GROWER.getId()).add(ModItems.CONTACT_ALIGNER.getId())
                .add(ModItems.DUV_STEPPER.getId()).add(ModItems.EUV_SCANNER.getId()).add(ModItems.SPUTTER_CHAMBER.getId())
                .add(ModItems.SOLDERING_STATION.getId());
    }
}
