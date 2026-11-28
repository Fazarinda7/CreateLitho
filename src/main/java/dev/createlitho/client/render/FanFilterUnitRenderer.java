package dev.createlitho.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import dev.createlitho.CreateLitho;
import dev.createlitho.content.clean.Cleanliness;
import dev.createlitho.content.clean.FanFilterUnitBlockEntity;
import dev.createlitho.content.clean.FilterItem;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/** Ceiling fan filter unit: motor shaft from above, a spinning impeller and the pleated filter behind the grille. */
public class FanFilterUnitRenderer extends KineticBlockEntityRenderer<FanFilterUnitBlockEntity> {
    private static final ResourceLocation MEDIA = CreateLitho.id("block/filter_pleats");

    public FanFilterUnitRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    protected void renderSafe(FanFilterUnitBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer, int light, int overlay) {
        BlockState state = be.getBlockState();
        int lightBelow = light;
        SuperByteBuffer shaft = CachedBuffers.partialFacing(AllPartialModels.SHAFT_HALF, state, Direction.UP);
        standardKineticRotationTransform(shaft, be, light).renderInto(ms, buffer.getBuffer(RenderType.solid()));
        SuperByteBuffer fan = CachedBuffers.partialFacing(AllPartialModels.ENCASED_FAN_INNER, state, Direction.DOWN);
        float angle = getAngleForBe(be, be.getBlockPos(), Direction.Axis.Y) * 2;   // the impeller runs geared up
        kineticRotationTransform(fan, be, Direction.Axis.Y, angle, light).renderInto(ms, buffer.getBuffer(RenderType.cutoutMipped()));

        ItemStack filter = be.getFilter();
        if (!filter.isEmpty()) {
            ms.pushPose();
            ms.scale(1 / 16f, 1 / 16f, 1 / 16f);
            VertexConsumer solid = RenderUtil.lazy(buffer, RenderUtil.SOLID);
            boolean ulpa = filter.getItem() instanceof FilterItem f && f.provides == Cleanliness.ULTRACLEAN;
            int tint = ulpa ? RenderUtil.argb(255, 225, 240, 255) : -1;
            float wear = filter.isDamageableItem() ? filter.getDamageValue() / (float) filter.getMaxDamage() : 0;
            int grey = (int) (255 - 90 * wear);
            if (!ulpa)
                tint = RenderUtil.argb(255, grey, grey, (int) (grey * 0.94f));
            TextureAtlasSprite media = RenderUtil.sprite(MEDIA);
            RenderUtil.box(ms, solid, 1.2f, 1.1f, 1.2f, 14.8f, 3.0f, 14.8f, media, tint, lightBelow);
            ms.popPose();
        }
    }

    @Override
    protected BlockState getRenderedBlockState(FanFilterUnitBlockEntity be) {
        return be.getBlockState();
    }
}
