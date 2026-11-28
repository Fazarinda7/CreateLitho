package dev.createlitho.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.createlitho.CreateLitho;
import dev.createlitho.content.litho.LithoTier;
import dev.createlitho.content.litho.PhotolithographBlockEntity;
import dev.createlitho.content.machine.HorizontalKineticMachineBlock;
import net.createmod.catnip.animation.AnimationTickHolder;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.List;

/**
 * Three different exposure animations - one per technology generation.
 * <ul>
 *     <li>Contact aligner: wafer slides onto the chuck, red HeNe alignment lasers sweep the alignment marks,
 *     the chrome mask is lowered into contact, the mercury lamp floods everything with violet g-line light at once,
 *     the mask lifts off.</li>
 *     <li>DUV stepper: the X/Y stage steps the wafer die by die under the reduction lens; each field gets a burst
 *     of KrF excimer laser pulses (step-and-repeat), exposed fields light up one after another.</li>
 *     <li>EUV scanner: tin droplets fall through the source vessel, a CO2 laser vaporises each one into a bright
 *     plasma flash; the EUV light is bounced through the mirror optics and leaves as a thin slit. Wafer and reticle
 *     scan in opposite directions, column after column (serpentine).</li>
 * </ul>
 */
public class PhotolithographRenderer implements BlockEntityRenderer<PhotolithographBlockEntity> {
    private static final ResourceLocation DIE_PATTERN = CreateLitho.id("block/die_pattern");
    private static final ResourceLocation FRAME = CreateLitho.id("block/mask_frame");
    private static final ResourceLocation STAGE = CreateLitho.id("block/wafer_stage");
    private static final ResourceLocation TIN = CreateLitho.id("block/tin_droplet");

    public PhotolithographRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(PhotolithographBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer, int light, int overlay) {
        MachineRenderers.renderBackShaft(be, ms, buffer, light);
        Direction facing = be.getBlockState().getValue(HorizontalKineticMachineBlock.FACING);

        ms.pushPose();
        RenderUtil.toModelSpace(ms, facing);
        Ctx c = new Ctx(be, partialTicks, buffer, light);
        switch (be.getTier()) {
            case CONTACT -> renderContactAligner(ms, c);
            case STEPPER -> renderStepper(ms, c);
            case EUV -> renderEuvScanner(ms, c);
        }
        ms.popPose();
    }

    /** Per-frame context. */
    private static final class Ctx {
        final PhotolithographBlockEntity be;
        final VertexConsumer solid, translucent, glow;
        final int light;
        final float f, time;
        final boolean active, running;
        final ItemStack shownWafer;
        final ItemStack mask;
        final TextureAtlasSprite waferSprite, pattern;

        Ctx(PhotolithographBlockEntity be, float pt, MultiBufferSource buffer, int light) {
            this.be = be;
            this.solid = RenderUtil.lazy(buffer, RenderUtil.SOLID);
            this.translucent = RenderUtil.lazy(buffer, RenderUtil.TRANSLUCENT);
            this.glow = RenderUtil.lazy(buffer, RenderUtil.GLOW);
            this.light = light;
            this.active = be.isActive();
            this.running = be.isRunning();
            this.f = be.getProgressFraction(pt);
            this.time = AnimationTickHolder.getRenderTime(be.getLevel());
            ItemStack wafer = be.getWafer();
            if (active)
                shownWafer = wafer;
            else if (!be.getOutput().isEmpty())
                shownWafer = be.getOutput();
            else
                shownWafer = wafer;
            this.mask = be.getMask();
            this.waferSprite = shownWafer.isEmpty() ? null : RenderUtil.itemSprite(shownWafer, be.getLevel());
            this.pattern = RenderUtil.sprite(DIE_PATTERN);
        }
    }

    private static int tierPatternColor(LithoTier tier, float alpha) {
        int a = (int) (Mth.clamp(alpha, 0, 1) * 235);
        return switch (tier) {
            case CONTACT -> RenderUtil.argb(a, 255, 226, 150);
            case STEPPER -> RenderUtil.argb(a, 160, 225, 255);
            case EUV -> RenderUtil.argb(a, 235, 175, 255);
        };
    }

    // =====================================================================================================
    // Contact aligner - Hg lamp flood exposure, mask in contact
    // =====================================================================================================
    private static final float CA_CX = 8, CA_CZ = 6.5f, CA_R = 3.2f, CA_WAFER_Y = 6.03f;

    private void renderContactAligner(PoseStack ms, Ctx c) {
        float f = c.f;
        float load = RenderUtil.phase(f, 0, .12f);
        float lower = RenderUtil.phase(f, .18f, .30f);
        float expose = RenderUtil.phase(f, .36f, .72f);
        float lift = RenderUtil.phase(f, .76f, .88f);
        float align = c.active ? Math.max(bump(f, .11f, .19f), bump(f, .29f, .35f)) : 0;

        // --- wafer on the vacuum chuck (slides in from the front)
        float slide = c.active ? (1 - RenderUtil.smooth(load)) * 9f : 0;
        float wz = CA_CZ - slide;
        if (c.waferSprite != null)
            RenderUtil.quadUp(ms, c.solid, CA_CX - CA_R, wz - CA_R, CA_CX + CA_R, wz + CA_R, CA_WAFER_Y, c.waferSprite, -1, c.light);

        // --- latent image: all 9 dies appear simultaneously (whole-wafer exposure)
        if (c.active && expose > 0) {
            float a = RenderUtil.smooth(expose);
            for (int ix = 0; ix < 3; ix++)
                for (int iz = 0; iz < 3; iz++) {
                    float x = CA_CX + (ix - 1) * 2.05f, z = wz + (iz - 1) * 2.05f;
                    RenderUtil.quadUp(ms, c.translucent, x - .95f, z - .95f, x + .95f, z + .95f, CA_WAFER_Y + .02f,
                            c.pattern, tierPatternColor(LithoTier.CONTACT, a * .9f), c.light);
                }
        }

        // --- mask holder frame + chrome-on-quartz mask, lowered into hard contact
        float maskY = c.active ? Mth.lerp(RenderUtil.smooth(lower) - RenderUtil.smooth(lift), 11.2f, 6.25f) : 11.2f;
        TextureAtlasSprite frame = RenderUtil.sprite(FRAME);
        RenderUtil.box(ms, c.solid, 3.9f, maskY, 2.6f, 12.1f, maskY + .45f, 3.2f, frame, -1, c.light);
        RenderUtil.box(ms, c.solid, 3.9f, maskY, 9.8f, 12.1f, maskY + .45f, 10.4f, frame, -1, c.light);
        RenderUtil.box(ms, c.solid, 3.9f, maskY, 3.2f, 4.5f, maskY + .45f, 9.8f, frame, -1, c.light);
        RenderUtil.box(ms, c.solid, 11.5f, maskY, 3.2f, 12.1f, maskY + .45f, 9.8f, frame, -1, c.light);
        // guide posts the frame slides on
        RenderUtil.box(ms, c.solid, 3.3f, 5f, 9.9f, 3.9f, 12f, 10.5f, frame, -1, c.light);
        RenderUtil.box(ms, c.solid, 12.1f, 5f, 9.9f, 12.7f, 12f, 10.5f, frame, -1, c.light);
        if (!c.mask.isEmpty()) {
            TextureAtlasSprite m = RenderUtil.itemSprite(c.mask, c.be.getLevel());
            RenderUtil.quadUp(ms, c.translucent, 4.5f, 3.2f, 11.5f, 9.8f, maskY + .2f, m, RenderUtil.argb(215, 255, 255, 255), c.light);
        }

        // --- red HeNe alignment lasers sweeping over the alignment marks
        if (align > 0) {
            float sweep = Mth.sin(c.time * .35f) * 1.1f;
            for (int side = -1; side <= 1; side += 2) {
                float x = CA_CX + side * 2.4f + sweep * side;
                RenderUtil.beamY(ms, c.glow, x, wz - 1.6f, CA_WAFER_Y + .05f, 12f, .08f, .08f, 1f, .1f, .08f, .75f * align);
                RenderUtil.glow(ms, c.glow, x - .3f, CA_WAFER_Y + .03f, wz - 1.9f, x + .3f, CA_WAFER_Y + .1f, wz - 1.3f,
                        1f, .2f, .15f, .9f * align);
            }
        }

        // --- mercury arc lamp: violet flood exposure through the lamp window
        if (c.active && expose > 0 && expose < 1) {
            float intensity = (float) Math.pow(Math.sin(Math.PI * expose), 0.35);
            float flicker = c.running ? .88f + .12f * Mth.sin(c.time * 2.7f) * Mth.sin(c.time * 1.3f) : .5f;
            float a = intensity * flicker;
            RenderUtil.glow(ms, c.glow, 4f, 11.85f, 3f, 12f, 11.98f, 10f, .75f, .6f, 1f, .9f * a);
            RenderUtil.glow(ms, c.glow, 4.4f, maskY + .5f, 3.2f, 11.6f, 11.85f, 9.8f, .5f, .35f, 1f, .2f * a);
            // light reaching the resist through the clear areas of the mask
            for (int ix = 0; ix < 3; ix++)
                for (int iz = 0; iz < 3; iz++) {
                    float x = CA_CX + (ix - 1) * 2.05f, z = wz + (iz - 1) * 2.05f;
                    RenderUtil.glow(ms, c.glow, x - .9f, CA_WAFER_Y + .03f, z - .9f, x + .9f, maskY, z + .9f, .55f, .4f, 1f, .28f * a);
                }
        }
    }

    // =====================================================================================================
    // DUV stepper - step & repeat, KrF excimer laser through a reduction lens
    // =====================================================================================================
    private static final float ST_LENS_X = 8, ST_LENS_Z = 6.5f, ST_LENS_Y = 8f, ST_WAFER_Y = 5.03f, ST_R = 4f, ST_PITCH = 2f;
    private static final List<float[]> STEPPER_SITES = new ArrayList<>();

    static {
        // 4x4 grid, corners outside the round wafer are skipped, serpentine order
        for (int iz = 0; iz < 4; iz++)
            for (int k = 0; k < 4; k++) {
                int ix = iz % 2 == 0 ? k : 3 - k;
                float x = (ix - 1.5f) * ST_PITCH, z = (iz - 1.5f) * ST_PITCH;
                if (Math.sqrt(x * x + z * z) <= ST_R)
                    STEPPER_SITES.add(new float[]{x, z});
            }
    }

    private void renderStepper(PoseStack ms, Ctx c) {
        float f = c.f;
        int n = STEPPER_SITES.size();
        float load = RenderUtil.phase(f, 0, .08f);
        float settle = RenderUtil.phase(f, .94f, 1f);
        float seg = RenderUtil.phase(f, .08f, .94f) * n;
        int site = Math.min(n - 1, (int) seg);
        float local = seg - site;
        boolean stepping = c.active && f >= .08f && f < .94f;

        // stage offset so that the current die site sits under the lens
        float ox, oz;
        if (!c.active) {
            ox = 0;
            oz = 0;
        } else if (f < .08f) {
            float[] s0 = STEPPER_SITES.get(0);
            float t = RenderUtil.smooth(load);
            ox = -s0[0] * t;
            oz = -s0[1] * t - (1 - t) * 9f;
        } else if (stepping) {
            float[] cur = STEPPER_SITES.get(site);
            float[] prev = STEPPER_SITES.get(Math.max(0, site - 1));
            float t = site == 0 ? 1 : RenderUtil.smooth(RenderUtil.phase(local, 0, .45f));
            ox = -Mth.lerp(t, prev[0], cur[0]);
            oz = -Mth.lerp(t, prev[1], cur[1]);
        } else {
            float[] last = STEPPER_SITES.get(n - 1);
            float t = RenderUtil.smooth(settle);
            ox = -last[0] * (1 - t);
            oz = -last[1] * (1 - t);
        }
        float wx = ST_LENS_X + ox, wz = ST_LENS_Z + oz;

        // X/Y stage + wafer
        TextureAtlasSprite stage = RenderUtil.sprite(STAGE);
        RenderUtil.box(ms, c.solid, wx - 4.6f, 4.45f, wz - 4.6f, wx + 4.6f, 5f, wz + 4.6f, stage, -1, c.light);
        if (c.waferSprite != null)
            RenderUtil.quadUp(ms, c.solid, wx - ST_R, wz - ST_R, wx + ST_R, wz + ST_R, ST_WAFER_Y, c.waferSprite, -1, c.light);

        boolean flashing = stepping && local >= .5f && local < .9f;
        float pulse = c.running ? .55f + .45f * Mth.abs(Mth.sin(c.time * 5.3f)) : .4f;

        // exposed fields
        if (c.active) {
            int done = f >= .94f ? n : (local >= .9f ? site + 1 : site);
            for (int i = 0; i < done; i++) {
                float[] s = STEPPER_SITES.get(i);
                float x = wx + s[0], z = wz + s[1];
                RenderUtil.quadUp(ms, c.translucent, x - .92f, z - .92f, x + .92f, z + .92f, ST_WAFER_Y + .02f,
                        c.pattern, tierPatternColor(LithoTier.STEPPER, .9f), c.light);
                if (i == site && local >= .9f) // afterglow of the just exposed field
                    RenderUtil.glow(ms, c.glow, x - .95f, ST_WAFER_Y + .02f, z - .95f, x + .95f, ST_WAFER_Y + .12f, z + .95f,
                            .6f, .5f, 1f, (1 - RenderUtil.phase(local, .9f, 1f)) * .6f);
            }
            if (flashing) {
                float build = RenderUtil.phase(local, .5f, .9f);
                RenderUtil.quadUp(ms, c.translucent, ST_LENS_X - .92f, ST_LENS_Z - .92f, ST_LENS_X + .92f, ST_LENS_Z + .92f,
                        ST_WAFER_Y + .02f, c.pattern, tierPatternColor(LithoTier.STEPPER, build * .9f), c.light);
            }
        }

        // laser bursts through the projection lens
        if (flashing) {
            RenderUtil.beamY(ms, c.glow, ST_LENS_X, ST_LENS_Z, ST_WAFER_Y + .03f, ST_LENS_Y, .95f, .95f, .45f, .3f, 1f, .32f * pulse);
            RenderUtil.beamY(ms, c.glow, ST_LENS_X, ST_LENS_Z, ST_WAFER_Y + .03f, ST_LENS_Y, .35f, .35f, .85f, .8f, 1f, .55f * pulse);
            RenderUtil.glow(ms, c.glow, 6.4f, ST_LENS_Y - .06f, 4.9f, 9.6f, ST_LENS_Y, 8.1f, .7f, .55f, 1f, .7f * pulse);
            // excimer laser discharge window on the rear tower
            RenderUtil.glow(ms, c.glow, 6f, 9f, 11.85f, 10f, 11f, 11.98f, .7f, .45f, 1f, .9f * pulse);
        }

        // reticle sitting on the reticle stage on top
        if (!c.mask.isEmpty()) {
            TextureAtlasSprite m = RenderUtil.itemSprite(c.mask, c.be.getLevel());
            RenderUtil.quadUp(ms, c.translucent, 4.5f, 3f, 11.5f, 10f, 16.02f, m, RenderUtil.argb(230, 255, 255, 255), c.light);
            if (flashing)
                RenderUtil.glow(ms, c.glow, 6.5f, 16.0f, 5f, 9.5f, 16.08f, 8f, .6f, .45f, 1f, .45f * pulse);
        }
    }

    // =====================================================================================================
    // EUV scanner - laser produced tin plasma, reflective optics, slit scanning
    // =====================================================================================================
    private static final float EU_SX = 10, EU_SZ = 7, EU_WAFER_Y = 3.93f, EU_R = 4f, EU_PITCH = 1.6f, EU_OPTICS_Y = 9f;
    private static final float EU_FX = 4, EU_FY = 7, EU_FZ = 12; // plasma focus

    private void renderEuvScanner(PoseStack ms, Ctx c) {
        float f = c.f;
        int cols = 5;
        float load = RenderUtil.phase(f, 0, .06f);
        float settle = RenderUtil.phase(f, .94f, 1f);
        float seg = RenderUtil.phase(f, .06f, .94f) * cols;
        int col = Math.min(cols - 1, (int) seg);
        float local = seg - col;
        boolean scanning = c.active && f >= .06f && f < .94f && local < .8f;
        float scanT = RenderUtil.phase(local, 0, .8f);
        float travel = EU_R + .4f;

        // slit position relative to the wafer centre (serpentine)
        float colX = (col - 2) * EU_PITCH;
        float slitRel;
        if (!c.active)
            slitRel = 0;
        else if (f < .06f)
            slitRel = -travel;
        else if (f >= .94f)
            slitRel = col % 2 == 0 ? travel : -travel;
        else {
            float s = col % 2 == 0 ? scanT : 1 - scanT;
            slitRel = Mth.lerp(s, -travel, travel);
        }
        float curColX = colX;
        if (c.active && f >= .06f && f < .94f && local >= .8f && col < cols - 1)
            curColX = Mth.lerp(RenderUtil.smooth(RenderUtil.phase(local, .8f, 1f)), colX, colX + EU_PITCH);

        float wx = EU_SX - curColX, wz = EU_SZ - slitRel;
        if (c.active && f < .06f) {
            wx -= (1 - RenderUtil.smooth(load)) * 12f; // loaded from the side by the wafer handler
        } else if (c.active && f >= .94f) {
            float t = RenderUtil.smooth(settle);
            wx = Mth.lerp(t, wx, EU_SX);
            wz = Mth.lerp(t, wz, EU_SZ);
        } else if (!c.active) {
            wx = EU_SX;
            wz = EU_SZ;
        }

        // chuck + wafer
        TextureAtlasSprite stage = RenderUtil.sprite(STAGE);
        RenderUtil.box(ms, c.solid, wx - 4.6f, 3.4f, wz - 4.6f, wx + 4.6f, 3.9f, wz + 4.6f, stage, -1, c.light);
        if (c.waferSprite != null)
            RenderUtil.quadUp(ms, c.solid, wx - EU_R, wz - EU_R, wx + EU_R, wz + EU_R, EU_WAFER_Y, c.waferSprite, -1, c.light);

        // exposed dies
        if (c.active && f >= .06f) {
            for (int ix = 0; ix < cols; ix++)
                for (int iz = 0; iz < cols; iz++) {
                    float x = (ix - 2) * EU_PITCH, z = (iz - 2) * EU_PITCH;
                    if (Math.sqrt(x * x + z * z) > EU_R)
                        continue;
                    float a;
                    if (f >= .94f || ix < col)
                        a = 1;
                    else if (ix > col)
                        a = 0;
                    else {
                        boolean forward = col % 2 == 0;
                        float d = forward ? (slitRel - (z - .75f)) : ((z + .75f) - slitRel);
                        a = Mth.clamp(d / 1.5f, 0, 1);
                    }
                    if (a <= 0)
                        continue;
                    float px = wx + x, pz = wz + z;
                    RenderUtil.quadUp(ms, c.translucent, px - .72f, pz - .72f, px + .72f, pz + .72f, EU_WAFER_Y + .02f,
                            c.pattern, tierPatternColor(LithoTier.EUV, a * .9f), c.light);
                }
        }

        // ---- source: tin droplet generator + CO2 drive laser + plasma
        TextureAtlasSprite tin = RenderUtil.sprite(TIN);
        float dropSpeed = .55f, spacing = 1.5f, fall = 13.4f - 4.2f;
        float pulsePhase = ((c.time * dropSpeed) % spacing) / spacing;
        for (int k = 0; k < 7; k++) {
            float y = 13.4f - ((c.time * dropSpeed + k * spacing) % fall);
            if (c.running && y < EU_FY)
                continue; // vaporised at the focus
            RenderUtil.box(ms, c.solid, EU_FX - .18f, y - .18f, EU_FZ - .18f, EU_FX + .18f, y + .18f, EU_FZ + .18f, tin, -1,
                    LightTexture.FULL_BRIGHT);
        }
        if (c.running) {
            float flash = (float) Math.pow(1 - pulsePhase, 3);
            // CO2 laser (infrared, drawn as dim red)
            RenderUtil.glow(ms, c.glow, EU_FX + .25f, EU_FY - .12f, EU_FZ - .12f, 10f, EU_FY + .12f, EU_FZ + .12f, 1f, .2f, .1f,
                    .15f + .55f * flash);
            // tin plasma
            float s = .25f + .85f * flash;
            RenderUtil.glow(ms, c.glow, EU_FX - s, EU_FY - s, EU_FZ - s, EU_FX + s, EU_FY + s, EU_FZ + s, 1f, .5f, 1f, .85f * flash);
            float s2 = s * .45f;
            RenderUtil.glow(ms, c.glow, EU_FX - s2, EU_FY - s2, EU_FZ - s2, EU_FX + s2, EU_FY + s2, EU_FZ + s2, 1f, .95f, 1f, flash);
            // EUV light collected and relayed into the projection optics (invisible in reality - shown faintly)
            float euv = .12f + .22f * flash;
            RenderUtil.glow(ms, c.glow, EU_FX - .2f, EU_FY, EU_FZ - .2f, EU_FX + .2f, 12.2f, EU_FZ + .2f, .8f, .6f, 1f, euv);
            RenderUtil.glow(ms, c.glow, EU_FX - .2f, 12f, 7f - .2f, EU_FX + .2f, 12.4f, EU_FZ + .2f, .8f, .6f, 1f, euv);
            RenderUtil.glow(ms, c.glow, EU_FX - .2f, 12f, 6.8f, 7.05f, 12.4f, 7.2f, .8f, .6f, 1f, euv);
        }

        // ---- exposure slit
        if (scanning) {
            float p = .75f + .25f * Mth.sin(c.time * 4.1f);
            RenderUtil.glow(ms, c.glow, EU_SX - .85f, EU_WAFER_Y + .03f, EU_SZ - .28f, EU_SX + .85f, EU_OPTICS_Y, EU_SZ + .28f,
                    .8f, .55f, 1f, .3f * p);
            RenderUtil.glow(ms, c.glow, EU_SX - .85f, EU_WAFER_Y + .02f, EU_SZ - .12f, EU_SX + .85f, EU_WAFER_Y + .14f, EU_SZ + .12f,
                    1f, .9f, 1f, .9f * p);
        }

        // ---- reflective reticle scanning on top, opposite to the wafer
        if (!c.mask.isEmpty()) {
            TextureAtlasSprite m = RenderUtil.itemSprite(c.mask, c.be.getLevel());
            float rz = EU_SZ + slitRel * .45f;
            RenderUtil.quadUp(ms, c.translucent, EU_SX - 2.6f, rz - 2.2f, EU_SX + 2.6f, rz + 2.2f, 16.02f, m,
                    RenderUtil.argb(235, 255, 255, 255), c.light);
            if (scanning)
                RenderUtil.glow(ms, c.glow, EU_SX - 2.4f, 16f, EU_SZ - .25f, EU_SX + 2.4f, 16.08f, EU_SZ + .25f, .9f, .6f, 1f, .5f);
        }
    }

    private static float bump(float t, float a, float b) {
        if (t <= a || t >= b)
            return 0;
        return Mth.sin((float) Math.PI * (t - a) / (b - a));
    }

    @Override
    public AABB getRenderBoundingBox(PhotolithographBlockEntity be) {
        return new AABB(be.getBlockPos()).inflate(1);
    }

    @Override
    public int getViewDistance() {
        return 96;
    }
}
