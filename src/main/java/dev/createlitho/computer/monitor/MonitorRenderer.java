package dev.createlitho.computer.monitor;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

/**
 * Renders a monitor's framebuffer (downscaled to a small grid for performance) plus a text overlay drawn with
 * a built-in 5x7 bitmap font. Only monitors whose frame version changed are re-rendered by the caller.
 */
public class MonitorRenderer implements BlockEntityRenderer<MonitorBlockEntity> {
    private static final int GRID_W = 32;
    private static final int GRID_H = 24;
    private static final int[] PALETTE = buildPalette();

    public MonitorRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(MonitorBlockEntity be, float partialTick, PoseStack ms, MultiBufferSource buffer,
                       int packedLight, int packedOverlay) {
        byte[] fb = be.framebuffer();
        boolean colour = be.isColourMode();
        VertexConsumer bb = buffer.getBuffer(RenderType.solid());
        // north face: z = 0, screen occupies x 2..14, y 2..14
        for (int gy = 0; gy < GRID_H; gy++) {
            for (int gx = 0; gx < GRID_W; gx++) {
                int px = Math.min(MonitorBlockEntity.WIDTH - 1, gx * (MonitorBlockEntity.WIDTH / GRID_W));
                int py = Math.min(MonitorBlockEntity.HEIGHT - 1, gy * (MonitorBlockEntity.HEIGHT / GRID_H));
                int idx = py * MonitorBlockEntity.WIDTH + px;
                int c = fb[idx] & 0xFF;
                int rgb;
                if (colour) {
                    rgb = PALETTE[Math.min(c, PALETTE.length - 1)];
                } else {
                    int grey = (c % 16) * 17;
                    rgb = (0xFF << 16) | (grey << 8) | grey;
                }
                float x0 = 2f + gx * (12f / GRID_W);
                float x1 = x0 + 12f / GRID_W;
                float y0 = 2f + (GRID_H - 1 - gy) * (12f / GRID_H);
                float y1 = y0 + 12f / GRID_H;
                quad(bb, x0, y0, 0.01f, x1, y1, 0.01f, rgb, packedLight, packedOverlay);
            }
        }
        // text overlay
        String text = be.text();
        if (!text.isEmpty()) {
            int scale = 2;
            int charW = 5 * scale;
            int charH = 7 * scale;
            int ox = 3;
            int oy = 16 - charH;
            for (int i = 0; i < text.length() && ox + charW < 14; i++) {
                int[] glyph = glyph(text.charAt(i));
                for (int row = 0; row < 7; row++) {
                    for (int col = 0; col < 5; col++) {
                        if ((glyph[row] & (1 << (4 - col))) != 0) {
                            float x0 = ox + col * scale;
                            float x1 = x0 + scale;
                            float y0 = oy + (6 - row) * scale;
                            float y1 = y0 + scale;
                            quad(bb, x0, y0, 0.02f, x1, y1, 0.02f, 0xFFFFFF, packedLight, packedOverlay);
                        }
                    }
                }
                ox += charW + scale;
            }
        }
    }

    private static void quad(VertexConsumer bb, float x0, float y0, float z0, float x1, float y1, float z1,
                            int rgb, int light, int overlay) {
        int a = (rgb >>> 24) & 0xFF;
        int r = (rgb >>> 16) & 0xFF;
        int g = (rgb >>> 8) & 0xFF;
        int b = rgb & 0xFF;
        bb.vertex(x0, y0, z0).color(r, g, b, a).uv(0, 0).light(light).overlay(overlay).endVertex();
        bb.vertex(x1, y0, z0).color(r, g, b, a).uv(1, 0).light(light).overlay(overlay).endVertex();
        bb.vertex(x1, y1, z0).color(r, g, b, a).uv(1, 1).light(light).overlay(overlay).endVertex();
        bb.vertex(x0, y1, z0).color(r, g, b, a).uv(0, 1).light(light).overlay(overlay).endVertex();
    }

    private static int[] buildPalette() {
        int[] pal = new int[128];
        for (int i = 0; i < 128; i++) {
            // a spread of saturated colours across the palette
            int r = (i * 5 + 17) & 0xFF;
            int g = (i * 9 + 61) & 0xFF;
            int b = (i * 13 + 113) & 0xFF;
            pal[i] = (0xFF << 24) | (r << 16) | (g << 8) | b;
        }
        return pal;
    }

    // ---- minimal 5x7 font: space, 0-9, A-Z, and a few punctuation; lowercase maps to uppercase
    private static int[] glyph(char c) {
        char up = Character.toUpperCase(c);
        return switch (up) {
            case ' ' -> rows("00000", "00000", "00000", "00000", "00000", "00000", "00000");
            case '0' -> rows("01110", "10001", "10011", "10101", "11001", "10001", "01110");
            case '1' -> rows("00100", "01100", "00100", "00100", "00100", "00100", "01110");
            case '2' -> rows("01110", "10001", "00001", "00010", "00100", "01000", "11111");
            case '3' -> rows("11111", "00010", "00100", "00010", "00001", "10001", "01110");
            case '4' -> rows("00010", "00110", "01010", "10010", "11111", "00010", "00010");
            case '5' -> rows("11111", "10000", "11110", "00001", "00001", "10001", "01110");
            case '6' -> rows("00110", "01000", "10000", "11110", "10001", "10001", "01110");
            case '7' -> rows("11111", "00001", "00010", "00100", "01000", "01000", "01000");
            case '8' -> rows("01110", "10001", "10001", "01110", "10001", "10001", "01110");
            case '9' -> rows("01110", "10001", "10001", "01111", "00001", "00010", "01100");
            case 'A' -> rows("01110", "10001", "10001", "11111", "10001", "10001", "10001");
            case 'B' -> rows("11110", "10001", "10001", "11110", "10001", "10001", "11110");
            case 'C' -> rows("01110", "10001", "10000", "10000", "10000", "10001", "01110");
            case 'D' -> rows("11110", "10001", "10001", "10001", "10001", "10001", "11110");
            case 'E' -> rows("11111", "10000", "10000", "11110", "10000", "10000", "11111");
            case 'F' -> rows("11111", "10000", "10000", "11110", "10000", "10000", "10000");
            case 'G' -> rows("01110", "10001", "10000", "10111", "10001", "10001", "01111");
            case 'H' -> rows("10001", "10001", "10001", "11111", "10001", "10001", "10001");
            case 'I' -> rows("01110", "00100", "00100", "00100", "00100", "00100", "01110");
            case 'J' -> rows("00111", "00010", "00010", "00010", "00010", "10010", "01100");
            case 'K' -> rows("10001", "10010", "10100", "11000", "10100", "10010", "10001");
            case 'L' -> rows("10000", "10000", "10000", "10000", "10000", "10000", "11111");
            case 'M' -> rows("10001", "11011", "10101", "10101", "10001", "10001", "10001");
            case 'N' -> rows("10001", "11001", "10101", "10011", "10001", "10001", "10001");
            case 'O' -> rows("01110", "10001", "10001", "10001", "10001", "10001", "01110");
            case 'P' -> rows("11110", "10001", "10001", "11110", "10000", "10000", "10000");
            case 'Q' -> rows("01110", "10001", "10001", "10001", "10101", "10010", "01101");
            case 'R' -> rows("11110", "10001", "10001", "11110", "10100", "10010", "10001");
            case 'S' -> rows("01111", "10000", "10000", "01110", "00001", "00001", "11110");
            case 'T' -> rows("11111", "00100", "00100", "00100", "00100", "00100", "00100");
            case 'U' -> rows("10001", "10001", "10001", "10001", "10001", "10001", "01110");
            case 'V' -> rows("10001", "10001", "10001", "10001", "10001", "01010", "00100");
            case 'W' -> rows("10001", "10001", "10001", "10101", "10101", "11011", "10001");
            case 'X' -> rows("10001", "10001", "01010", "00100", "01010", "10001", "10001");
            case 'Y' -> rows("10001", "10001", "01010", "00100", "00100", "00100", "00100");
            case 'Z' -> rows("11111", "00001", "00010", "00100", "01000", "10000", "11111");
            case '.' -> rows("00000", "00000", "00000", "00000", "00000", "00110", "00110");
            case ',' -> rows("00000", "00000", "00000", "00000", "00110", "00110", "00100");
            case '!' -> rows("00100", "00100", "00100", "00100", "00100", "00000", "00100");
            case '?' -> rows("01110", "10001", "00001", "00010", "00100", "00000", "00100");
            case ':' -> rows("00000", "00110", "00110", "00000", "00110", "00110", "00000");
            case '-' -> rows("00000", "00000", "00000", "11111", "00000", "00000", "00000");
            default -> rows("00000", "00000", "00000", "00000", "00000", "00000", "00000");
        };
    }

    private static int[] rows(String... r) {
        int[] out = new int[7];
        for (int i = 0; i < 7; i++) {
            String s = r[i];
            int mask = 0;
            for (int j = 0; j < 5; j++)
                if (s.charAt(j) == '1')
                    mask |= 1 << (4 - j);
            out[i] = mask;
        }
        return out;
    }
}
