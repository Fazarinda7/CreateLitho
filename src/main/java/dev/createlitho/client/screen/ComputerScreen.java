package dev.createlitho.client.screen;

import dev.createlitho.computer.chassis.ComputerMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** The computer case GUI: component compartments, power/status readout and panel/OS controls. */
public class ComputerScreen extends AbstractContainerScreen<ComputerMenu> {
    public ComputerScreen(ComputerMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        imageWidth = 176;
        imageHeight = 226;
        titleLabelX = 8;
        titleLabelY = 4;
        inventoryLabelX = 8;
        inventoryLabelY = 146;
    }

    @Override
    protected void init() {
        super.init();
        addRenderableWidget(Button.builder(Component.translatable("gui.createlitho.computer.panel"),
                b -> menu.togglePanel())
                .bounds(leftPos + 22, topPos + 112, 48, 18).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.createlitho.computer.floppy"),
                b -> menu.insertFloppyFromHand())
                .bounds(leftPos + 74, topPos + 112, 48, 18).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.createlitho.computer.install"),
                b -> menu.installOsFromHand())
                .bounds(leftPos + 126, topPos + 112, 48, 18).build());
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        g.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xFF1A1A1A);
        // component compartment frame
        g.fill(leftPos + 22, topPos + 18, leftPos + 154, topPos + 108, 0xFF2A2A2A);
        for (int i = 0; i < 18; i++) {
            int x = leftPos + 26 + (i % 2) * 54;
            int y = topPos + 22 + (i / 2) * 18;
            g.fill(x, y, x + 48, y + 14, 0xFF222222);
        }
        // control panel
        g.fill(leftPos + 22, topPos + 110, leftPos + 174, topPos + 136, 0xFF2A2A2A);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g, mouseX, mouseY, partialTick);
        super.render(g, mouseX, mouseY, partialTick);
        var be = menu.be;
        g.drawString(font, Component.translatable("block.createlitho.computer_case"), leftPos + 8, topPos + 4, 0xFFFFFF);
        boolean powered = be.isPowered();
        Component status = Component.translatable(powered ? "gui.createlitho.computer.powered_on" : "gui.createlitho.computer.powered_off")
                .withStyle(powered ? net.minecraft.ChatFormatting.GREEN : net.minecraft.ChatFormatting.RED);
        g.drawString(font, status, leftPos + 26, topPos + 140, 0xFFFFFF);
        Component draw = Component.translatable("gui.createlitho.computer.draw", be.powerDraw(), be.psuWattage());
        g.drawString(font, draw, leftPos + 26, topPos + 152, 0xFFFFFF);
        renderTooltip(g, mouseX, mouseY);
    }
}
