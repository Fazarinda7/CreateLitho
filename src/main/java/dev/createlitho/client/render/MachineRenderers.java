package dev.createlitho.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import dev.createlitho.content.machine.HorizontalKineticMachineBlock;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/** Shared bits of the machine renderers. */
public final class MachineRenderers {
    /** Fraction of the half shaft length that is kept: 1.5 px, ending exactly at the closed bearing (z 14.5). */
    private static final float SHAFT_STUB = 0.1875f;

    /**
     * Renders Create's rotating half shaft sticking out of the machine's back. Rendered by the block entity
     * renderer (no Flywheel visual is registered), so it works with and without Flywheel backends.
     */
    public static void renderBackShaft(KineticBlockEntity be, PoseStack ms, MultiBufferSource buffer, int light) {
        BlockState state = be.getBlockState();
        Direction facing = state.getValue(HorizontalKineticMachineBlock.FACING);
        Direction back = facing.getOpposite();
        SuperByteBuffer shaft = CachedBuffers.partialFacing(AllPartialModels.SHAFT_HALF, state, back);
        // The half shaft reaches the block centre, so it would poke out of the working side of the machine.
        // Squash it along its axis towards the back face: only a short stub enters the back plate.
        float fx = .5f + back.getStepX() * .5f, fy = .5f, fz = .5f + back.getStepZ() * .5f;
        ms.pushPose();
        ms.translate(fx, fy, fz);
        ms.scale(back.getAxis() == Direction.Axis.X ? SHAFT_STUB : 1, 1, back.getAxis() == Direction.Axis.Z ? SHAFT_STUB : 1);
        ms.translate(-fx, -fy, -fz);
        KineticBlockEntityRenderer.standardKineticRotationTransform(shaft, be, light)
                .renderInto(ms, buffer.getBuffer(RenderType.solid()));
        ms.popPose();
    }

    public static float kineticAngle(KineticBlockEntity be) {
        BlockState state = be.getBlockState();
        Direction facing = state.getValue(HorizontalKineticMachineBlock.FACING);
        return KineticBlockEntityRenderer.getAngleForBe(be, be.getBlockPos(), facing.getAxis());
    }

    private MachineRenderers() {}
}
