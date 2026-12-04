package dev.createlitho.content.computer.client;

import dev.createlitho.content.computer.PcCaseMenu;
import dev.createlitho.content.computer.core.ComputerSpecs;
import dev.createlitho.content.computer.core.VirtualMachine;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import java.util.ArrayList;
import java.util.List;

/**
 * Assembly + status GUI. Drawn with plain fills and the default font (no texture atlas needed):
 * left part shows the live spec readout (RAM/disk/power/thermal/language support), the bottom
 * strip shows the VM's terminal text.
 */
public class PcCaseScreen extends AbstractContainerScreen<PcCaseMenu> {

    public PcCaseScreen(PcCaseMenu menu, Inventory playerInv, Component title) {
        super(menu, playerInv, title);
        this.imageWidth = PcCaseMenu.IMAGE_W;
        this.imageHeight = PcCaseMenu.IMAGE_H;
    }

    @Override
    protected void init() {
        super.init();
        this.inventoryLabelY = imageHeight - 92;
        this.inventoryLabelX = 8;
        this.titleLabelX = 8;
        this.titleLabelY = 4;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        renderTooltip(g, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = leftPos, y = topPos;
        g.fill(x, y, x + imageWidth, y + imageHeight, 0xFF2B2B2B);
        g.fill(x + 1, y + 1, x + imageWidth - 1, y + imageHeight - 1, 0xFF3A3A3A);
        // machine slot panel background
        g.fill(x + 6, y + 12, x + imageWidth - 6, y + 134, 0xFF262626);

        // status panel (right of slots)
        ComputerSpecs s = menu.be.specs();
        int px = x + 150, py = y + 14;
        g.fill(px - 4, py - 2, x + imageWidth - 6, py + 78, 0xFF1E1E1E);
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("gui.createlitho.pc_case.ram_disk", s.ramKb, s.storageKb));
        lines.add(Component.translatable("gui.createlitho.pc_case.power", s.powerDrawW, s.powerBudgetW));
        lines.add(Component.translatable("gui.createlitho.pc_case.thermal", s.heatW, s.coolingW));
        if (s.overheated)
            lines.add(Component.translatable("gui.createlitho.pc_case.overheated").withStyle(net.minecraft.ChatFormatting.RED));
        else if (s.throttled)
            lines.add(Component.translatable("gui.createlitho.pc_case.throttled").withStyle(net.minecraft.ChatFormatting.GOLD));
        lines.add(Component.translatable("gui.createlitho.pc_case.lang",
                s.rustCapable ? "Rust+Lua" : "Lua",
                s.colorSupported ? "color" : "mono"));
        if (!s.errors.isEmpty())
            lines.add(Component.translatable("gui.createlitho.pc_case.errors", String.join(", ", s.errors))
                    .withStyle(net.minecraft.ChatFormatting.RED));
        else if (menu.vmError() != VirtualMachine.VmError.NONE)
            lines.add(Component.translatable("gui.createlitho.pc_case.vmerror", menu.vmError().name())
                    .withStyle(net.minecraft.ChatFormatting.RED));
        else if (menu.vmState() == VirtualMachine.State.RUNNING)
            lines.add(Component.translatable("gui.createlitho.pc_case.running").withStyle(net.minecraft.ChatFormatting.GREEN));
        else if (menu.vmState() == VirtualMachine.State.HALTED)
            lines.add(Component.translatable("gui.createlitho.pc_case.halted").withStyle(net.minecraft.ChatFormatting.GRAY));
        for (int i = 0; i < lines.size(); i++)
            g.drawString(font, lines.get(i), px, py + i * 10, 0xFFD8D8D8, false);

        // terminal strip
        String term = menu.be.vm().terminalText();
        int ty = y + imageHeight - 106;
        g.fill(x + 6, ty, x + imageWidth - 6, ty + 12, 0xFF101010);
        String last = lastLine(term);
        g.drawString(font, last, x + 8, ty + 2, 0xFF40FF70, false);
    }

    private static String lastLine(String term) {
        if (term == null || term.isEmpty())
            return "";
        int cut = term.lastIndexOf('\n', Math.max(0, term.length() - 2));
        String line = cut >= 0 ? term.substring(cut + 1) : term;
        return line.length() > 46 ? line.substring(line.length() - 46) : line;
    }
}
