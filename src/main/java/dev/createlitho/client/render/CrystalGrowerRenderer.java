package dev.createlitho.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.createlitho.CreateLitho;
import dev.createlitho.content.grower.CrystalGrowerBlockEntity;
import dev.createlitho.content.machine.HorizontalKineticMachineBlock;
import net.createmod.catnip.animation.AnimationTickHolder;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

/**
 * Czochralski puller animation: molten charge glowing in the quartz crucible, a seed on a rotating pull rod
 * dipping into the melt, then neck - shoulder - cylindrical body of the boule being pulled out while it rotates.
 */
public class CrystalGrowerRenderer implements BlockEntityRenderer<CrystalGrowerBlockEntity> {
    private static final ResourceLocation ROD = CreateLitho.id("block/pull_rod");
    private static final ResourceLocation SILICON = CreateLitho.id("block/silicon_crystal");
    private static final ResourceLocation QUARTZ = CreateLitho.id("block/quartz_crystal");
    private static final ResourceLocation LAVA = ResourceLocation.withDefaultNamespace("block/lava_still");
    private static final ResourceLocation WATER = ResourceLocation.withDefaultNamespace("block/water_still");

    static final float CX = 8, CZ = 5.5f, MELT_Y = 6.02f, ROD_TOP = 12.9f, MAX_LEN = 6.0f;

    public CrystalGrowerRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(CrystalGrowerBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer, int light, int overlay) {
        MachineRenderers.renderBackShaft(be, ms, buffer, light);

        Direction facing = be.getBlockState().getValue(HorizontalKineticMachineBlock.FACING);
        ms.pushPose();
        RenderUtil.toModelSpace(ms, facing);

        VertexConsumer solid = RenderUtil.lazy(buffer, RenderUtil.SOLID);
        VertexConsumer glow = RenderUtil.lazy(buffer, RenderUtil.GLOW);
        float time = AnimationTickHolder.getRenderTime(be.getLevel());

        ItemStack growing = be.getGrowingResult();
        ItemStack seed = be.getSeed();
        boolean quartz = isQuartz(growing.isEmpty() ? seed : growing);
        TextureAtlasSprite crystal = RenderUtil.sprite(quartz ? QUARTZ : SILICON);
        TextureAtlasSprite rod = RenderUtil.sprite(ROD);

        float angle = MachineRenderers.kineticAngle(be) * 0.35f;
        float f = be.getProgressFraction(partialTicks);
        boolean active = be.isActive();
        boolean running = be.isRunning();

        // ---- melt / charge in the crucible
        boolean hasCharge = active || !be.getInventory().getStackInSlot(0).isEmpty();
        if (hasCharge) {
            if (active && running) {
                TextureAtlasSprite melt = RenderUtil.sprite(quartz ? WATER : LAVA);
                int color = quartz ? RenderUtil.argb(230, 170, 210, 255) : RenderUtil.argb(255, 255, 236, 210);
                float level = MELT_Y - 1.2f * f; // the charge is consumed as the crystal grows
                RenderUtil.quadUp(ms, solid, 5.4f, 2.9f, 10.6f, 8.1f, level, melt, 0, 0, 0.33f, 0.33f, color,
                        quartz ? light : LightTexture.FULL_BRIGHT);
                if (!quartz) {
                    float flicker = 0.18f + 0.06f * Mth.sin(time * 0.7f) + 0.04f * Mth.sin(time * 1.9f);
                    RenderUtil.glow(ms, glow, 5.5f, level, 3.0f, 10.5f, level + 0.6f, 8.0f, 1f, 0.55f, 0.15f, flicker);
                }
            } else {
                // solid lumps of charge waiting for heat / rotation
                ItemStack charge = be.getInventory().getStackInSlot(0);
                TextureAtlasSprite lump = RenderUtil.itemSprite(charge.isEmpty() ? growing : charge, be.getLevel());
                RenderUtil.box(ms, solid, 5.8f, 6.0f, 3.4f, 7.6f, 7.0f, 5.0f, lump, -1, light);
                RenderUtil.box(ms, solid, 8.2f, 6.0f, 3.6f, 10.1f, 6.8f, 5.4f, lump, -1, light);
                RenderUtil.box(ms, solid, 6.6f, 6.0f, 5.9f, 9.4f, 7.2f, 7.8f, lump, -1, light);
            }
        }

        // ---- crystal & pull rod
        ms.pushPose();
        ms.translate(CX, 0, CZ);
        ms.mulPose(Axis.YP.rotation(angle));
        if (active) {
            float len = MAX_LEN * RenderUtil.smooth(Math.min(1, f * 1.05f)) + 0.15f;
            float bottom = MELT_Y - 1.2f * f;
            float top = MELT_Y + len;
            renderBoule(ms, solid, crystal, bottom, top, light);
            // seed stub + rod
            RenderUtil.box(ms, solid, -0.35f, top, -0.35f, 0.35f, top + 0.6f, 0.35f, crystal, -1, light);
            RenderUtil.box(ms, solid, -0.25f, top + 0.6f, -0.25f, 0.25f, ROD_TOP, 0.25f, rod, -1, light);
            if (running && !quartz) {
                // meniscus glow where the crystal leaves the melt
                float pulse = 0.25f + 0.1f * Mth.sin(time * 0.9f);
                RenderUtil.glow(ms, glow, -2.7f, bottom, -2.7f, 2.7f, bottom + 0.35f, 2.7f, 1f, 0.75f, 0.35f, pulse);
            }
        } else if (!seed.isEmpty()) {
            float bob = 0.15f * Mth.sin(time * 0.05f);
            float tip = 10.6f + bob;
            RenderUtil.box(ms, solid, -0.4f, tip, -0.4f, 0.4f, tip + 0.9f, 0.4f, crystal, -1, light);
            RenderUtil.box(ms, solid, -0.25f, tip + 0.9f, -0.25f, 0.25f, ROD_TOP, 0.25f, rod, -1, light);
        } else {
            RenderUtil.box(ms, solid, -0.25f, 11.5f, -0.25f, 0.25f, ROD_TOP, 0.25f, rod, -1, light);
        }
        ms.popPose();

        ms.popPose();
    }

    /** Neck, conical shoulder and octagonal cylindrical body, like a real Czochralski boule (Minecraft-style facets). */
    private static void renderBoule(PoseStack ms, VertexConsumer vc, TextureAtlasSprite s, float bottom, float top, int light) {
        float len = top - bottom;
        float neck = 0.6f, shoulder = 1.6f, radius = 2.4f;
        float y = top;
        float n = Math.min(neck, len);
        seg(ms, vc, s, y - n, y, 0.4f, light);
        y -= n;
        for (int i = 0; i < 4 && y > bottom; i++) {
            float h = Math.min(shoulder / 4, y - bottom);
            float r = Mth.lerp((i + 1) / 4f, 0.7f, radius);
            seg(ms, vc, s, y - h, y, r, light);
            y -= h;
        }
        if (y > bottom)
            seg(ms, vc, s, bottom, y, radius, light);
    }

    private static void seg(PoseStack ms, VertexConsumer vc, TextureAtlasSprite s, float y0, float y1, float r, int light) {
        if (y1 - y0 <= 0.001f)
            return;
        RenderUtil.prism(ms, vc, 8, r, y0, y1, s, -1, light);
    }

    private static boolean isQuartz(ItemStack stack) {
        return !stack.isEmpty() && BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().contains("quartz");
    }

    @Override
    public int getViewDistance() {
        return 96;
    }
}
