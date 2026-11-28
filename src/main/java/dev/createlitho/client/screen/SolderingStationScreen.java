package dev.createlitho.client.screen;

import dev.createlitho.CreateLitho;
import dev.createlitho.content.solder.SolderingRecipe;
import dev.createlitho.content.solder.SolderingStationBlockEntity;
import dev.createlitho.content.solder.SolderingStationMenu;
import dev.createlitho.network.SolderPayload;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.Random;

/**
 * Soldering mini game. The base part is shown magnified; every joint of the recipe is a copper pad.
 * Hold the left mouse button on a pad to heat it and release while the temperature is in the green window:
 * too early = cold joint (dull, can be redone), too late = burnt joint (lifted pad, raises the defect chance).
 */
public class SolderingStationScreen extends AbstractContainerScreen<SolderingStationMenu> {
    private static final ResourceLocation BG = CreateLitho.id("textures/gui/soldering_station.png");
    private static final int BX = 56, BY = 16, BW = 144, BH = 104;   // board view
    private static final float HEAT_TIME = 1.35f, GOOD_MIN = 0.55f, GOOD_MAX = 0.78f;
    private static final int UNTOUCHED = 0, GOOD = 1, COLD = 2, BURNT = 3;

    private ResourceLocation recipeId;
    private int lastBaseCount = -1;
    private int[] jx = new int[0], jy = new int[0], state = new int[0];
    private int heating = -1;
    private long heatStart;

    public SolderingStationScreen(SolderingStationMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        imageWidth = SolderingStationMenu.IMAGE_W;
        imageHeight = SolderingStationMenu.IMAGE_H;
        inventoryLabelX = 56;
        inventoryLabelY = 129;
        titleLabelX = 8;
        titleLabelY = 5;
    }

    private RecipeHolder<SolderingRecipe> recipe() {
        return SolderingStationBlockEntity.findRecipe(minecraft.level, menu.inventory);
    }

    private void syncJob(RecipeHolder<SolderingRecipe> h) {
        int baseCount = menu.inventory.getStackInSlot(SolderingStationBlockEntity.BASE).getCount();
        ResourceLocation id = h == null ? null : h.id();
        if (java.util.Objects.equals(id, recipeId) && baseCount == lastBaseCount)
            return;
        recipeId = id;
        lastBaseCount = baseCount;
        heating = -1;
        if (h == null) {
            jx = jy = state = new int[0];
            return;
        }
        int n = h.value().joints;
        jx = new int[n];
        jy = new int[n];
        state = new int[n];
        Random rnd = new Random(id.hashCode() * 31L + n);
        for (int i = 0; i < n; i++) {
            for (int tries = 0; tries < 60; tries++) {
                int x = BX + 14 + rnd.nextInt(BW - 28), y = BY + 29 + rnd.nextInt(BH - 46);   // below the two text lines, above the gauge
                boolean free = true;
                for (int k = 0; k < i; k++)
                    if (Math.abs(jx[k] - x) < 11 && Math.abs(jy[k] - y) < 11)
                        free = false;
                jx[i] = x;
                jy[i] = y;
                if (free)
                    break;
            }
        }
    }

    private float heat() {
        return heating < 0 ? 0 : (System.nanoTime() - heatStart) / 1e9f / HEAT_TIME;
    }

    private boolean allDone() {
        if (state.length == 0)
            return false;
        for (int s : state)
            if (s == UNTOUCHED || s == COLD)
                return false;
        return true;
    }

    private int count(int s) {
        int c = 0;
        for (int v : state)
            if (v == s)
                c++;
        return c;
    }

    private boolean canWork(RecipeHolder<SolderingRecipe> h) {
        return h != null && SolderingStationBlockEntity.canCraft(h.value(), menu.inventory);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        g.blit(BG, leftPos, topPos, 0, 0, imageWidth, imageHeight, 256, 256);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        RecipeHolder<SolderingRecipe> h = recipe();
        syncJob(h);
        if (heating >= 0 && heat() > 1.15f)
            release();
        super.render(g, mouseX, mouseY, partialTick);
        int ox = leftPos, oy = topPos;
        if (h != null) {
            // magnified part under the lamp
            ItemStack base = menu.inventory.getStackInSlot(SolderingStationBlockEntity.BASE);
            g.pose().pushPose();
            g.pose().translate(ox + BX + BW / 2f - 40, oy + BY + BH / 2f - 44, 0);
            g.pose().scale(5f, 5f, 1f);
            g.renderFakeItem(base, 0, 0);
            g.pose().popPose();
            g.pose().pushPose();
            g.pose().translate(0, 0, 250);
            boolean work = canWork(h);
            for (int i = 0; i < state.length; i++)
                drawJoint(g, ox + jx[i], oy + jy[i], i, work, mouseX, mouseY);
            drawGauge(g, ox + BX + 6, oy + BY + BH - 9, BW - 12);
            // status line
            Component line;
            if (!work)
                line = Component.translatable("gui.createlitho.solder.missing", h.value().solder).withStyle(ChatFormatting.GOLD);
            else
                line = Component.translatable("gui.createlitho.solder.progress", count(GOOD) + count(BURNT), state.length)
                        .withStyle(ChatFormatting.WHITE);
            fitString(g, line, ox + BX + 4, oy + BY + 3, BW - 8);
            if (count(BURNT) > 0)
                fitString(g, Component.translatable("gui.createlitho.solder.burnt", Math.round(100f * count(BURNT) / state.length))
                        .withStyle(ChatFormatting.RED), ox + BX + 4, oy + BY + 13, BW - 8);
            else if (work && count(GOOD) == 0)
                fitString(g, Component.translatable("gui.createlitho.solder.howto").withStyle(ChatFormatting.GRAY),
                        ox + BX + 4, oy + BY + 13, BW - 8);
            drawButton(g, ox, oy, mouseX, mouseY, work && allDone());
            g.pose().popPose();
        } else {
            g.drawWordWrap(font, Component.translatable("gui.createlitho.solder.hint"), ox + BX + 8, oy + BY + 30, BW - 16, 0xC8D8C8);
        }
        renderTooltip(g, mouseX, mouseY);
    }

    /** Draws one line of text, shrunk (down to 60 %) so that it never leaves the board view. */
    private void fitString(GuiGraphics g, Component text, int x, int y, int maxWidth) {
        int w = font.width(text);
        float scale = w <= maxWidth ? 1f : Math.max(0.6f, maxWidth / (float) w);
        g.pose().pushPose();
        g.pose().translate(x, y + (1 - scale) * 4, 0);
        g.pose().scale(scale, scale, 1f);
        if (w * scale <= maxWidth + 0.5f)
            g.drawString(font, text, 0, 0, 0xFFFFFF, true);
        else
            g.drawWordWrap(font, text, 0, 0, (int) (maxWidth / scale), 0xFFFFFF);
        g.pose().popPose();
    }

    private void drawJoint(GuiGraphics g, int x, int y, int i, boolean work, int mx, int my) {
        int s = state[i];
        boolean hover = work && mx >= x - 4 && mx < x + 4 && my >= y - 4 && my < y + 4;
        int ring = hover ? 0xFFFFFFFF : 0xFF1A2A1A;
        g.fill(x - 5, y - 5, x + 5, y + 5, ring);
        int fill = switch (s) {
            case GOOD -> 0xFFE8EEF4;
            case COLD -> 0xFF8A8A80;
            case BURNT -> 0xFF2A1A12;
            default -> 0xFFC87533;
        };
        if (i == heating) {
            float t = Mth.clamp(heat(), 0, 1);
            fill = lerpColor(0xFFC87533, 0xFFFF5020, t);
        }
        g.fill(x - 4, y - 4, x + 4, y + 4, fill);
        if (s == GOOD) {
            g.fill(x - 2, y - 3, x, y - 1, 0xFFFFFFFF);
        } else if (s == COLD) {
            g.fill(x - 3, y, x + 3, y + 1, 0xFF5A5A52);
        } else if (s == BURNT) {
            g.fill(x - 3, y - 3, x - 1, y - 1, 0xFF000000);
            g.fill(x + 1, y + 1, x + 3, y + 3, 0xFF000000);
        } else if (i != heating) {
            g.fill(x - 1, y - 1, x + 1, y + 1, 0xFF3A2410);   // through-hole
        }
    }

    private void drawGauge(GuiGraphics g, int x, int y, int w) {
        g.fill(x - 1, y - 1, x + w + 1, y + 6, 0xFF101010);
        g.fill(x, y, x + w, y + 5, 0xFF3A4A5A);
        g.fill(x + (int) (w * GOOD_MIN), y, x + (int) (w * GOOD_MAX), y + 5, 0xFF3AC84A);
        g.fill(x + (int) (w * GOOD_MAX), y, x + w, y + 5, 0xFFC83A2A);
        if (heating >= 0) {
            int px = x + (int) (w * Mth.clamp(heat(), 0, 1));
            g.fill(px - 1, y - 2, px + 1, y + 7, 0xFFFFFFFF);
        }
    }

    private int bx(int ox) {
        return ox + 202;
    }

    private void drawButton(GuiGraphics g, int ox, int oy, int mx, int my, boolean enabled) {
        int x = bx(ox), y = oy + 92, w = 28, h = 16;
        boolean hover = enabled && mx >= x && mx < x + w && my >= y && my < y + h;
        g.fill(x, y, x + w, y + h, enabled ? (hover ? 0xFF6AE07A : 0xFF3AA84A) : 0xFF555555);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, enabled ? (hover ? 0xFF4AC85A : 0xFF2A8A3A) : 0xFF3A3A3A);
        g.drawCenteredString(font, "OK", x + w / 2, y + 4, enabled ? 0xFFFFFF : 0x888888);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        RecipeHolder<SolderingRecipe> h = recipe();
        if (button == 0 && h != null && canWork(h)) {
            for (int i = 0; i < state.length; i++) {
                int x = leftPos + jx[i], y = topPos + jy[i];
                if (mx >= x - 4 && mx < x + 4 && my >= y - 4 && my < y + 4 && (state[i] == UNTOUCHED || state[i] == COLD)) {
                    heating = i;
                    heatStart = System.nanoTime();
                    minecraft.player.playSound(SoundEvents.FIRE_EXTINGUISH, 0.15f, 2.0f);
                    return true;
                }
            }
            int x = bx(leftPos), y = topPos + 92;
            if (allDone() && mx >= x && mx < x + 28 && my >= y && my < y + 16) {
                PacketDistributor.sendToServer(new SolderPayload(menu.containerId, h.id(), count(BURNT)));
                minecraft.player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.4f, 1.2f);
                for (int i = 0; i < state.length; i++)
                    state[i] = UNTOUCHED;
                lastBaseCount = -2;   // force a fresh job once the server updated the slots
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        if (button == 0 && heating >= 0) {
            release();
            return true;
        }
        return super.mouseReleased(mx, my, button);
    }

    private void release() {
        float t = heat();
        int i = heating;
        heating = -1;
        if (i < 0 || i >= state.length)
            return;
        if (t < GOOD_MIN) {
            state[i] = COLD;
            minecraft.player.playSound(SoundEvents.STONE_HIT, 0.4f, 1.5f);
        } else if (t <= GOOD_MAX) {
            state[i] = GOOD;
            minecraft.player.playSound(SoundEvents.AMETHYST_BLOCK_HIT, 0.5f, 1.8f);
        } else {
            state[i] = BURNT;
            minecraft.player.playSound(SoundEvents.FIRE_EXTINGUISH, 0.4f, 0.8f);
        }
    }

    private static int lerpColor(int a, int b, float t) {
        int ar = a >> 16 & 255, ag = a >> 8 & 255, ab = a & 255, br = b >> 16 & 255, bg = b >> 8 & 255, bb = b & 255;
        return 0xFF000000 | (int) Mth.lerp(t, ar, br) << 16 | (int) Mth.lerp(t, ag, bg) << 8 | (int) Mth.lerp(t, ab, bb);
    }
}
