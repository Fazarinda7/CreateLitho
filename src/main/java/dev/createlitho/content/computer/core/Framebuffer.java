package dev.createlitho.content.computer.core;

/**
 * A 320x240 display surface. Two pixel formats are supported to match the monitors:
 * <ul>
 *   <li>{@link Mode#MONO}  - 16 shades of grey (indices 0..15).</li>
 *   <li>{@link Mode#COLOR} - 128-entry RGB palette (indices 0..127).</li>
 * </ul>
 * The framebuffer only ever stores palette indices, so it is cheap to update and to upload to a
 * texture. The actual colour mapping happens at render time via {@link #rgb(int)}.
 */
public final class Framebuffer {

    public static final int WIDTH = 320;
    public static final int HEIGHT = 240;
    public static final int SIZE = WIDTH * HEIGHT;

    public enum Mode { MONO, COLOR }

    private final int[] pixels = new int[SIZE]; // palette indices
    private Mode mode = Mode.MONO;

    public int width() { return WIDTH; }
    public int height() { return HEIGHT; }
    public Mode mode() { return mode; }

    public void setMode(Mode m) {
        if (m != mode) {
            mode = m;
            clear();
        }
    }

    public void clear() {
        java.util.Arrays.fill(pixels, 0);
    }

    public int get(int x, int y) {
        if (x < 0 || y < 0 || x >= WIDTH || y >= HEIGHT) return 0;
        return pixels[y * WIDTH + x];
    }

    public void set(int x, int y, int index) {
        if (x < 0 || y < 0 || x >= WIDTH || y >= HEIGHT) return;
        int max = (mode == Mode.MONO) ? 15 : 127;
        pixels[y * WIDTH + x] = Math.max(0, Math.min(max, index));
    }

    public void fillRect(int x, int y, int w, int h, int index) {
        int max = (mode == Mode.MONO) ? 15 : 127;
        index = Math.max(0, Math.min(max, index));
        int x0 = Math.max(0, x), y0 = Math.max(0, y);
        int x1 = Math.min(WIDTH, x + w), y1 = Math.min(HEIGHT, y + h);
        for (int yy = y0; yy < y1; yy++)
            for (int xx = x0; xx < x1; xx++)
                pixels[yy * WIDTH + xx] = index;
    }

    public void line(int x0, int y0, int x1, int y1, int index) {
        int dx = Math.abs(x1 - x0), dy = -Math.abs(y1 - y0);
        int sx = x0 < x1 ? 1 : -1, sy = y0 < y1 ? 1 : -1;
        int err = dx + dy;
        while (true) {
            set(x0, y0, index);
            if (x0 == x1 && y0 == y1) break;
            int e2 = 2 * err;
            if (e2 >= dy) { err += dy; x0 += sx; }
            if (e2 <= dx) { err += dx; y0 += sy; }
        }
    }

    public void rect(int x, int y, int w, int h, int index) {
        line(x, y, x + w - 1, y, index);
        line(x, y + h - 1, x + w - 1, y + h - 1, index);
        line(x, y, x, y + h - 1, index);
        line(x + w - 1, y, x + w - 1, y + h - 1, index);
    }

    /** Resolve a stored palette index into an RGBA8888 value for texture upload. */
    public int rgb(int index) {
        if (mode == Mode.MONO) {
            int g = (index & 0xF) * 17; // 0..255
            return (0xFF << 24) | (g << 16) | (g << 8) | g;
        }
        return COLOR_128[index & 0x7F];
    }

    /** Raw palette indices (for fast texture blits). */
    public int[] raw() { return pixels; }

    // ----------------------------------------------------------------- fixed palettes
    /** 16 shades of grey. */
    public static final int[] GRAY_16 = new int[16];
    /** 128-colour RGB palette (hand-picked, Minecraft-friendly). */
    public static final int[] COLOR_128 = new int[128];

    static {
        for (int i = 0; i < 16; i++) {
            int g = i * 17;
            GRAY_16[i] = (0xFF << 24) | (g << 16) | (g << 8) | g;
        }
        // Build a 128-entry palette: 16 greys + a 7x7x7-ish colour cube + a few UI colours.
        int p = 0;
        for (int i = 0; i < 16 && p < 128; i++) {
            int g = i * 17;
            COLOR_128[p++] = (0xFF << 24) | (g << 16) | (g << 8) | g;
        }
        int[] steps = {0, 64, 128, 192, 255};
        for (int r = 0; r < steps.length && p < 128; r++)
            for (int g = 0; g < steps.length && p < 128; g++)
                for (int b = 0; b < steps.length && p < 128; b++)
                    COLOR_128[p++] = (0xFF << 24) | (steps[r] << 16) | (steps[g] << 8) | steps[b];
        // pad remainder
        while (p < 128) COLOR_128[p++] = 0xFF000000;
    }
}
