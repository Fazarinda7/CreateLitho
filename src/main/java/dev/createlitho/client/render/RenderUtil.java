package dev.createlitho.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Tiny immediate-mode helpers for block entity renderers. All coordinates are in model pixels (0..16)
 * after {@link #toModelSpace(PoseStack, Direction)} was applied.
 */
public final class RenderUtil {
    public static final RenderType SOLID = RenderType.entityCutoutNoCull(InventoryMenu.BLOCK_ATLAS);
    public static final RenderType TRANSLUCENT = RenderType.entityTranslucent(InventoryMenu.BLOCK_ATLAS);
    /** Additive, untextured - perfect for light beams, lasers and plasma glow. */
    public static final RenderType GLOW = RenderType.lightning();

    public static TextureAtlasSprite sprite(ResourceLocation id) {
        return Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(id);
    }

    public static TextureAtlasSprite itemSprite(ItemStack stack, Level level) {
        return Minecraft.getInstance().getItemRenderer().getModel(stack, level, null, 0).getParticleIcon();
    }

    /** Rotates so that the model's front (north, -Z) points to {@code facing}, then scales to pixels. */
    public static void toModelSpace(PoseStack ms, Direction facing) {
        float y = switch (facing) {
            case EAST -> 90;
            case SOUTH -> 180;
            case WEST -> 270;
            default -> 0;
        };
        ms.translate(0.5, 0, 0.5);
        ms.mulPose(Axis.YP.rotationDegrees(-y));
        ms.translate(-0.5, 0, -0.5);
        ms.scale(1 / 16f, 1 / 16f, 1 / 16f);
    }

    /**
     * A consumer that re-fetches its buffer for every vertex. {@link MultiBufferSource.BufferSource} ends the previous
     * shared buffer as soon as a different {@link RenderType} is requested, so consumers for several render types must
     * never be cached side by side ("Not building!" crash). Fetching a buffer for the current type is cheap.
     */
    public static VertexConsumer lazy(MultiBufferSource buffer, RenderType type) {
        return new LazyConsumer(buffer, type);
    }

    private static final class LazyConsumer implements VertexConsumer {
        private final MultiBufferSource buffer;
        private final RenderType type;
        private VertexConsumer current;

        LazyConsumer(MultiBufferSource buffer, RenderType type) {
            this.buffer = buffer;
            this.type = type;
        }

        private VertexConsumer current() {
            if (current == null)
                current = buffer.getBuffer(type);
            return current;
        }

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            current = buffer.getBuffer(type);
            return current.addVertex(x, y, z);
        }

        @Override
        public VertexConsumer setColor(int r, int g, int b, int a) {
            return current().setColor(r, g, b, a);
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            return current().setUv(u, v);
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            return current().setUv1(u, v);
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            return current().setUv2(u, v);
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            return current().setNormal(x, y, z);
        }
    }

    private static void vertex(VertexConsumer vc, PoseStack.Pose pose, float x, float y, float z, float u, float v,
                               int argb, int light, float nx, float ny, float nz) {
        vc.addVertex(pose, x, y, z).setColor(argb).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light).setNormal(pose, nx, ny, nz);
    }

    /** Horizontal textured quad facing up, showing the whole sprite. */
    public static void quadUp(PoseStack ms, VertexConsumer vc, float x0, float z0, float x1, float z1, float y,
                              TextureAtlasSprite s, int argb, int light) {
        quadUp(ms, vc, x0, z0, x1, z1, y, s, 0, 0, 1, 1, argb, light);
    }

    /** Horizontal textured quad facing up with sprite-relative UVs (0..1). */
    public static void quadUp(PoseStack ms, VertexConsumer vc, float x0, float z0, float x1, float z1, float y,
                              TextureAtlasSprite s, float u0, float v0, float u1, float v1, int argb, int light) {
        PoseStack.Pose p = ms.last();
        float U0 = s.getU(u0), U1 = s.getU(u1), V0 = s.getV(v0), V1 = s.getV(v1);
        vertex(vc, p, x0, y, z0, U0, V0, argb, light, 0, 1, 0);
        vertex(vc, p, x0, y, z1, U0, V1, argb, light, 0, 1, 0);
        vertex(vc, p, x1, y, z1, U1, V1, argb, light, 0, 1, 0);
        vertex(vc, p, x1, y, z0, U1, V0, argb, light, 0, 1, 0);
    }

    /** Vertical textured quad facing -Z (towards the front), whole sprite. */
    public static void quadFront(PoseStack ms, VertexConsumer vc, float x0, float y0, float x1, float y1, float z,
                                 TextureAtlasSprite s, int argb, int light) {
        PoseStack.Pose p = ms.last();
        vertex(vc, p, x0, y0, z, s.getU(1), s.getV(1), argb, light, 0, 0, -1);
        vertex(vc, p, x0, y1, z, s.getU(1), s.getV(0), argb, light, 0, 0, -1);
        vertex(vc, p, x1, y1, z, s.getU(0), s.getV(0), argb, light, 0, 0, -1);
        vertex(vc, p, x1, y0, z, s.getU(0), s.getV(1), argb, light, 0, 0, -1);
    }

    /** Textured box. UVs are taken from the face size (in pixels) starting at the sprite's corner. */
    public static void box(PoseStack ms, VertexConsumer vc, float x0, float y0, float z0, float x1, float y1, float z1,
                           TextureAtlasSprite s, int argb, int light) {
        PoseStack.Pose p = ms.last();
        float dx = Math.min(1, (x1 - x0) / 16f), dy = Math.min(1, (y1 - y0) / 16f), dz = Math.min(1, (z1 - z0) / 16f);
        float u0 = s.getU(0), v0 = s.getV(0);
        // up
        float uA = s.getU(dx), vA = s.getV(dz);
        vertex(vc, p, x0, y1, z0, u0, v0, argb, light, 0, 1, 0);
        vertex(vc, p, x0, y1, z1, u0, vA, argb, light, 0, 1, 0);
        vertex(vc, p, x1, y1, z1, uA, vA, argb, light, 0, 1, 0);
        vertex(vc, p, x1, y1, z0, uA, v0, argb, light, 0, 1, 0);
        // down
        vertex(vc, p, x0, y0, z0, u0, v0, argb, light, 0, -1, 0);
        vertex(vc, p, x1, y0, z0, uA, v0, argb, light, 0, -1, 0);
        vertex(vc, p, x1, y0, z1, uA, vA, argb, light, 0, -1, 0);
        vertex(vc, p, x0, y0, z1, u0, vA, argb, light, 0, -1, 0);
        // north (-z)
        float vB = s.getV(dy);
        vertex(vc, p, x0, y0, z0, u0, vB, argb, light, 0, 0, -1);
        vertex(vc, p, x0, y1, z0, u0, v0, argb, light, 0, 0, -1);
        vertex(vc, p, x1, y1, z0, uA, v0, argb, light, 0, 0, -1);
        vertex(vc, p, x1, y0, z0, uA, vB, argb, light, 0, 0, -1);
        // south (+z)
        vertex(vc, p, x1, y0, z1, u0, vB, argb, light, 0, 0, 1);
        vertex(vc, p, x1, y1, z1, u0, v0, argb, light, 0, 0, 1);
        vertex(vc, p, x0, y1, z1, uA, v0, argb, light, 0, 0, 1);
        vertex(vc, p, x0, y0, z1, uA, vB, argb, light, 0, 0, 1);
        // west (-x)
        float uC = s.getU(dz);
        vertex(vc, p, x0, y0, z1, u0, vB, argb, light, -1, 0, 0);
        vertex(vc, p, x0, y1, z1, u0, v0, argb, light, -1, 0, 0);
        vertex(vc, p, x0, y1, z0, uC, v0, argb, light, -1, 0, 0);
        vertex(vc, p, x0, y0, z0, uC, vB, argb, light, -1, 0, 0);
        // east (+x)
        vertex(vc, p, x1, y0, z0, u0, vB, argb, light, 1, 0, 0);
        vertex(vc, p, x1, y1, z0, u0, v0, argb, light, 1, 0, 0);
        vertex(vc, p, x1, y1, z1, uC, v0, argb, light, 1, 0, 0);
        vertex(vc, p, x1, y0, z1, uC, vB, argb, light, 1, 0, 0);
    }

    /** Additive glowing box (beams, flashes). Colors 0..1. */
    public static void glow(PoseStack ms, VertexConsumer vc, float x0, float y0, float z0, float x1, float y1, float z1,
                            float r, float g, float b, float a) {
        if (a <= 0.003f)
            return;
        PoseStack.Pose p = ms.last();
        int R = (int) (Math.min(1, r) * 255), G = (int) (Math.min(1, g) * 255), B = (int) (Math.min(1, b) * 255),
                A = (int) (Math.min(1, a) * 255);
        // up
        gv(vc, p, x0, y1, z0, R, G, B, A); gv(vc, p, x0, y1, z1, R, G, B, A); gv(vc, p, x1, y1, z1, R, G, B, A); gv(vc, p, x1, y1, z0, R, G, B, A);
        // down
        gv(vc, p, x0, y0, z0, R, G, B, A); gv(vc, p, x1, y0, z0, R, G, B, A); gv(vc, p, x1, y0, z1, R, G, B, A); gv(vc, p, x0, y0, z1, R, G, B, A);
        // north
        gv(vc, p, x0, y0, z0, R, G, B, A); gv(vc, p, x0, y1, z0, R, G, B, A); gv(vc, p, x1, y1, z0, R, G, B, A); gv(vc, p, x1, y0, z0, R, G, B, A);
        // south
        gv(vc, p, x1, y0, z1, R, G, B, A); gv(vc, p, x1, y1, z1, R, G, B, A); gv(vc, p, x0, y1, z1, R, G, B, A); gv(vc, p, x0, y0, z1, R, G, B, A);
        // west
        gv(vc, p, x0, y0, z1, R, G, B, A); gv(vc, p, x0, y1, z1, R, G, B, A); gv(vc, p, x0, y1, z0, R, G, B, A); gv(vc, p, x0, y0, z0, R, G, B, A);
        // east
        gv(vc, p, x1, y0, z0, R, G, B, A); gv(vc, p, x1, y1, z0, R, G, B, A); gv(vc, p, x1, y1, z1, R, G, B, A); gv(vc, p, x1, y0, z1, R, G, B, A);
    }

    /** A glowing beam between two points (axis aligned bounding box around the segment for straight beams). */
    public static void beamY(PoseStack ms, VertexConsumer vc, float cx, float cz, float y0, float y1, float halfX, float halfZ,
                             float r, float g, float b, float a) {
        glow(ms, vc, cx - halfX, Math.min(y0, y1), cz - halfZ, cx + halfX, Math.max(y0, y1), cz + halfZ, r, g, b, a);
    }

    private static void gv(VertexConsumer vc, PoseStack.Pose p, float x, float y, float z, int r, int g, int b, int a) {
        vc.addVertex(p, x, y, z).setColor(r, g, b, a);
    }

    /**
     * Vertical prism with a regular polygon cross section (axis = Y through the origin), with caps.
     * Each side face shows one horizontal slice of the sprite, so animated crystal textures wrap around.
     */
    public static void prism(PoseStack ms, VertexConsumer vc, int sides, float r, float y0, float y1,
                             TextureAtlasSprite s, int argb, int light) {
        PoseStack.Pose pose = ms.last();
        float u0 = s.getU0(), u1 = s.getU1();
        float vTop = s.getV(Math.max(0, 1 - (y1 - y0) / 16f)), vBottom = s.getV1();
        for (int i = 0; i < sides; i++) {
            double a0 = Math.PI * 2 * i / sides, a1 = Math.PI * 2 * (i + 1) / sides, am = (a0 + a1) / 2;
            float x0 = (float) Math.cos(a0) * r, z0 = (float) Math.sin(a0) * r;
            float x1 = (float) Math.cos(a1) * r, z1 = (float) Math.sin(a1) * r;
            float nx = (float) Math.cos(am), nz = (float) Math.sin(am);
            float ua = u0 + (u1 - u0) * i / sides, ub = u0 + (u1 - u0) * (i + 1) / sides;
            // side
            vertex(vc, pose, x0, y1, z0, ua, vTop, argb, light, nx, 0, nz);
            vertex(vc, pose, x1, y1, z1, ub, vTop, argb, light, nx, 0, nz);
            vertex(vc, pose, x1, y0, z1, ub, vBottom, argb, light, nx, 0, nz);
            vertex(vc, pose, x0, y0, z0, ua, vBottom, argb, light, nx, 0, nz);
            // caps (degenerate quads = triangles from the centre)
            float cu = (u0 + u1) / 2, cv = (s.getV0() + s.getV1()) / 2;
            float eu0 = s.getU(0.5f + 0.5f * (float) Math.cos(a0)), ev0 = s.getV(0.5f + 0.5f * (float) Math.sin(a0));
            float eu1 = s.getU(0.5f + 0.5f * (float) Math.cos(a1)), ev1 = s.getV(0.5f + 0.5f * (float) Math.sin(a1));
            vertex(vc, pose, 0, y1, 0, cu, cv, argb, light, 0, 1, 0);
            vertex(vc, pose, x1, y1, z1, eu1, ev1, argb, light, 0, 1, 0);
            vertex(vc, pose, x0, y1, z0, eu0, ev0, argb, light, 0, 1, 0);
            vertex(vc, pose, x0, y1, z0, eu0, ev0, argb, light, 0, 1, 0);
            vertex(vc, pose, 0, y0, 0, cu, cv, argb, light, 0, -1, 0);
            vertex(vc, pose, x0, y0, z0, eu0, ev0, argb, light, 0, -1, 0);
            vertex(vc, pose, x1, y0, z1, eu1, ev1, argb, light, 0, -1, 0);
            vertex(vc, pose, x1, y0, z1, eu1, ev1, argb, light, 0, -1, 0);
        }
    }

    public static int argb(int a, int r, int g, int b) {
        return (a & 255) << 24 | (r & 255) << 16 | (g & 255) << 8 | (b & 255);
    }

    public static float smooth(float t) {
        t = Math.max(0, Math.min(1, t));
        return t * t * (3 - 2 * t);
    }

    /** Maps t from [a,b] to [0,1] (clamped). */
    public static float phase(float t, float a, float b) {
        if (b <= a)
            return t >= b ? 1 : 0;
        return Math.max(0, Math.min(1, (t - a) / (b - a)));
    }

    public static float lerp(float t, float a, float b) {
        return a + (b - a) * t;
    }

    private RenderUtil() {}
}
