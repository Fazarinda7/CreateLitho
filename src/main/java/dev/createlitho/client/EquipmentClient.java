package dev.createlitho.client;

import dev.createlitho.CreateLitho;
import dev.createlitho.client.model.GlassesModel;
import dev.createlitho.client.model.LabCoatModel;
import dev.createlitho.client.screen.ComputerScreen;
import dev.createlitho.client.screen.KeyboardScreen;
import dev.createlitho.client.screen.MouseScreen;
import dev.createlitho.client.screen.SolderingStationScreen;
import dev.createlitho.registry.ModItems;
import dev.createlitho.registry.ModMenus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.FastColor;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.ClientHooks;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

import java.util.function.Function;

@EventBusSubscriber(modid = CreateLitho.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class EquipmentClient {
    /** Default (undyed) colour of the lab coat: slightly warm white cotton. */
    public static final int COAT_WHITE = 0xFFF3F1EC;

    @SubscribeEvent
    public static void layers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(LabCoatModel.LAYER, LabCoatModel::createLayer);
        event.registerLayerDefinition(GlassesModel.GOGGLES, GlassesModel::createGoggles);
        event.registerLayerDefinition(GlassesModel.HEARTS, GlassesModel::createHearts);
    }

    @SubscribeEvent
    public static void screens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.SOLDERING_STATION.get(), SolderingStationScreen::new);
        event.register(ModMenus.COMPUTER.get(), ComputerScreen::new);
        event.register(ModMenus.KEYBOARD.get(), KeyboardScreen::new);
        event.register(ModMenus.MOUSE.get(), MouseScreen::new);
    }

    @SubscribeEvent
    public static void colors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, tint) -> tint == 0 ? FastColor.ARGB32.opaque(DyedItemColor.getOrDefault(stack, COAT_WHITE)) : -1,
                ModItems.LAB_COAT.get());
    }

    @SubscribeEvent
    public static void extensions(RegisterClientExtensionsEvent event) {
        event.registerItem(new ArmorModelExtension(LabCoatModel.LAYER, LabCoatModel::new, true) {
            @Override
            public int getDefaultDyeColor(ItemStack stack) {
                // dyed coats keep their colour; undyed ones are warm white instead of leather brown
                return FastColor.ARGB32.opaque(DyedItemColor.getOrDefault(stack, COAT_WHITE));
            }
        }, ModItems.LAB_COAT.get());
        event.registerItem(new ArmorModelExtension(GlassesModel.GOGGLES, GlassesModel::new, false), ModItems.LAB_GOGGLES.get());
        event.registerItem(new ArmorModelExtension(GlassesModel.HEARTS, GlassesModel::new, false), ModItems.HEART_GLASSES.get());
    }

    /** Supplies a lazily baked custom armor model. */
    private static class ArmorModelExtension implements IClientItemExtensions {
        private final ModelLayerLocation layer;
        private final Function<net.minecraft.client.model.geom.ModelPart, ? extends HumanoidModel<LivingEntity>> factory;
        private final boolean coatTails;
        private HumanoidModel<LivingEntity> model;

        ArmorModelExtension(ModelLayerLocation layer, Function<net.minecraft.client.model.geom.ModelPart, ? extends HumanoidModel<LivingEntity>> factory,
                            boolean coatTails) {
            this.layer = layer;
            this.factory = factory;
            this.coatTails = coatTails;
        }

        @Override
        public Model getGenericArmorModel(LivingEntity entity, ItemStack stack, EquipmentSlot slot, HumanoidModel<?> original) {
            if (model == null)
                model = factory.apply(Minecraft.getInstance().getEntityModels().bakeLayer(layer));
            ClientHooks.copyModelProperties(castModel(original), model);
            if (coatTails) {
                // the coat tails hang on the legs, which vanilla hides for the chest slot
                model.rightLeg.visible = true;
                model.leftLeg.visible = true;
            }
            return model;
        }

        @SuppressWarnings("unchecked")
        private static HumanoidModel<LivingEntity> castModel(HumanoidModel<?> m) {
            return (HumanoidModel<LivingEntity>) m;
        }
    }

    private EquipmentClient() {}
}
