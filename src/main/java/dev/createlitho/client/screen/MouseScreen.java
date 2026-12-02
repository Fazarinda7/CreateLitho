package dev.createlitho.client.screen;

import dev.createlitho.network.ComputerInputPayload;
import dev.createlitho.computer.peripheral.MouseMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.network.PacketDistributor;

/** Mouse GUI: +/- buttons report movement deltas to the connected computer. */
public class MouseScreen extends AbstractContainerScreen<MouseMenu> {
    private Button dxNeg, dxPos, dyNeg, dyPos;

    public MouseScreen(MouseMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        imageWidth = 176;
        imageHeight = 166;
    }

    @Override
    protected void init() {
        super.init();
        addRenderableWidget(dxNeg = button(leftPos + 8, topPos + 24, 40, 20, "-x",
                b -> send(-1, 0)));
        addRenderableWidget(dxPos = button(leftPos + 52, topPos + 24, 40, 20, "+x",
                b -> send(1, 0)));
        addRenderableWidget(dyNeg = button(leftPos + 8, topPos + 50, 40, 20, "-y",
                b -> send(0, -1)));
        addRenderableWidget(dyPos = button(leftPos + 52, topPos + 50, 40, 20, "+y",
                b -> send(0, 1)));
    }

    private void send(int dx, int dy) {
        PacketDistributor.sendToServer(new ComputerInputPayload(menu.containerId(), ComputerInputPayload.KIND_MOUSE, "", dx, dy));
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        g.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xFF1A1A1A);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g, mouseX, mouseY, partialTick);
        super.render(g, mouseX, mouseY, partialTick);
        g.drawString(font, Component.translatable("gui.createlitho.mouse.title"), leftPos + 8, topPos + 8, 0xFFFFFF);
        renderTooltip(g, mouseX, mouseY);
    }

    private Button button(int x, int y, int w, int h, String label, Button.OnPress onPress) {
        return Button.builder(Component.literal(label), onPress).bounds(x, y, w, h).build();
    }
}
