package dev.createlitho.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.createlitho.content.machine.HorizontalKineticMachineBlock;
import dev.createlitho.content.sputter.SputterChamberBlockEntity;
import net.createmod.catnip.animation.AnimationTickHolder;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

/**
 * Magnetron sputtering: the substrate lies on the platform, the target hangs under the magnetron lid and a violet
 * argon plasma ring glows between them while the machine runs. Must match the chamber window in gen_data.py
 * (window x5-11 y5-11 at z2, platform top y5, target y11).
 */
public class SputterChamberRenderer implements BlockEntityRenderer<SputterChamberBlockEntity> {
    private static final ResourceLocation GLASS = ResourceLocation.withDefaultNamespace("block/glass");

    public SputterChamberRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(SputterChamberBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer, int light, int overlay) {
        MachineRenderers.renderBackShaft(be, ms, buffer, light);
        Direction facing = be.getBlockState().getValue(HorizontalKineticMachineBlock.FACING);
        ms.pushPose();
        RenderUtil.toModelSpace(ms, facing);
        VertexConsumer solid = RenderUtil.lazy(buffer, RenderUtil.SOLID);
        VertexConsumer glow = RenderUtil.lazy(buffer, RenderUtil.GLOW);
        float time = AnimationTickHolder.getRenderTime(be.getLevel());

        ItemStack substrate = be.isActive() ? be.getSubstrate() : (be.getSubstrate().isEmpty() ? be.getOutput() : be.getSubstrate());
        if (!substrate.isEmpty()) {
            TextureAtlasSprite s = RenderUtil.itemSprite(substrate, be.getLevel());
            RenderUtil.quadUp(ms, solid, 5.5f, 4.5f, 10.5f, 9.5f, 5.03f, s, -1, light);
        }
        ItemStack target = be.getTarget();
        if (!target.isEmpty()) {
            TextureAtlasSprite t = RenderUtil.itemSprite(target, be.getLevel());
            RenderUtil.box(ms, solid, 5.5f, 10.6f, 4.5f, 10.5f, 11.4f, 9.5f, t, -1, light);
        }
        if (be.isActive() && be.isRunning()) {
            float f = be.getProgressFraction(partialTicks);
            float flicker = 0.30f + 0.08f * Mth.sin(time * 1.3f) + 0.05f * Mth.sin(time * 3.1f);
            // dense plasma ring right under the target (magnetron racetrack) ...
            RenderUtil.glow(ms, glow, 5.8f, 9.6f, 4.8f, 10.2f, 10.5f, 9.2f, 0.75f, 0.35f, 1f, flicker);
            // ... and a faint glow filling the chamber
            RenderUtil.glow(ms, glow, 5.2f, 5.2f, 4.2f, 10.8f, 10.5f, 9.8f, 0.55f, 0.25f, 0.9f, 0.10f + 0.04f * Mth.sin(time * 0.9f));
            // the growing film tints the substrate
            RenderUtil.glow(ms, glow, 5.5f, 5.05f, 4.5f, 10.5f, 5.15f, 9.5f, 0.6f, 0.5f, 0.9f, 0.25f * f);
        }
        // viewport glass
        TextureAtlasSprite glass = RenderUtil.sprite(GLASS);
        RenderUtil.quadFront(ms, RenderUtil.lazy(buffer, RenderUtil.TRANSLUCENT), 5, 5, 11, 11, 2.02f, glass,
                RenderUtil.argb(110, 200, 220, 255), light);
        ms.popPose();
    }
}
