package dev.createlitho.client.screen;

import dev.createlitho.computer.peripheral.KeyboardMenu;
import dev.createlitho.network.ComputerInputPayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.network.PacketDistributor;

/** Keyboard GUI: type a line of text and send it as key bytes to the connected computer. */
public class KeyboardScreen extends AbstractContainerScreen<KeyboardMenu> {
    private EditBox field;

    public KeyboardScreen(KeyboardMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        imageWidth = 176;
        imageHeight = 166;
    }

    @Override
    protected void init() {
        super.init();
        field = new EditBox(font, leftPos + 8, topPos + 24, imageWidth - 16, 20, Component.translatable("gui.createlitho.keyboard.field"));
        field.setMaxLength(64);
        this.addRenderableWidget(field);
        this.addRenderableWidget(Button.builder(Component.translatable("gui.createlitho.keyboard.send"),
                b -> send()).bounds(leftPos + 8, topPos + 52, 60, 20).build());
    }

    private void send() {
        String text = field.getValue();
        if (!text.isEmpty()) {
            PacketDistributor.sendToServer(new ComputerInputPayload(menu.containerId(), ComputerInputPayload.KIND_KEYBOARD, text, 0, 0));
            field.setValue("");
        }
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        g.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xFF1A1A1A);
        g.fill(leftPos + 6, topPos + 20, leftPos + imageWidth - 6, topPos + 46, 0xFF2A2A2A);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g, mouseX, mouseY, partialTick);
        super.render(g, mouseX, mouseY, partialTick);
        g.drawString(font, Component.translatable("gui.createlitho.keyboard.title"), leftPos + 8, topPos + 8, 0xFFFFFF);
        renderTooltip(g, mouseX, mouseY);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (field.isFocused() && keyCode == 257) {
            send();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
}
