package dev.createlitho.client;

import dev.createlitho.CreateLitho;
import dev.createlitho.client.render.CrystalGrowerRenderer;
import dev.createlitho.client.render.FanFilterUnitRenderer;
import dev.createlitho.client.render.PhotolithographRenderer;
import dev.createlitho.client.render.SputterChamberRenderer;
import dev.createlitho.computer.monitor.MonitorRenderer;
import dev.createlitho.registry.ModBlockEntities;
import dev.createlitho.registry.ModFluids;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

@EventBusSubscriber(modid = CreateLitho.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class CreateLithoClient {
    private static final ResourceLocation WATER_STILL = ResourceLocation.withDefaultNamespace("block/water_still");
    private static final ResourceLocation WATER_FLOW = ResourceLocation.withDefaultNamespace("block/water_flow");
    private static final ResourceLocation WATER_OVERLAY = ResourceLocation.withDefaultNamespace("block/water_overlay");

    @SubscribeEvent
    public static void clientSetup(FMLClientSetupEvent event) {
        net.createmod.ponder.foundation.PonderIndex.addPlugin(new dev.createlitho.client.ponder.LithoPonderPlugin());
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.CRYSTAL_GROWER.get(), CrystalGrowerRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.PHOTOLITHOGRAPH.get(), PhotolithographRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.SPUTTER_CHAMBER.get(), SputterChamberRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.FAN_FILTER_UNIT.get(), FanFilterUnitRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.MONITOR.get(), MonitorRenderer::new);
    }

    @SubscribeEvent
    public static void registerClientExtensions(RegisterClientExtensionsEvent event) {
        for (ModFluids.FluidEntry fluid : ModFluids.ALL) {
            final int tint = fluid.tint;
            event.registerFluidType(new IClientFluidTypeExtensions() {
                @Override
                public ResourceLocation getStillTexture() {
                    return WATER_STILL;
                }

                @Override
                public ResourceLocation getFlowingTexture() {
                    return WATER_FLOW;
                }

                @Override
                public ResourceLocation getOverlayTexture() {
                    return WATER_OVERLAY;
                }

                @Override
                public int getTintColor() {
                    return tint;
                }
            }, fluid.type.get());
        }
    }

    private CreateLithoClient() {}
}
