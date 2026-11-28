package dev.createlitho.computer.peripheral;

import dev.createlitho.registry.ModMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Container for the keyboard GUI: a text field whose contents are queued as key bytes. */
public class KeyboardMenu extends AbstractContainerMenu {
    private final KeyboardBlockEntity keyboard;
    private String text = "";

    public int containerId() {
        return containerId;
    }

    public KeyboardMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        this(id, inv, (KeyboardBlockEntity) inv.player.level().getBlockEntity(readPos(buf)));
    }

    private static BlockPos readPos(RegistryFriendlyByteBuf buf) {
        return buf.readBlockPos();
    }

    public KeyboardMenu(int id, Inventory inv, KeyboardBlockEntity keyboard) {
        super(ModMenus.KEYBOARD.get(), id);
        this.keyboard = keyboard;
        // player inventory
        for (int r = 0; r < 3; r++)
            for (int c = 0; c < 9; c++)
                addSlot(new Slot(inv, r * 9 + c, 8 + c * 18, 84 + r * 18));
        for (int c = 0; c < 9; c++)
            addSlot(new Slot(inv, 27 + c, 8 + c * 18, 84 + 58));
    }

    public String text() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }

    /** Called on the server: queues the text as key bytes. */
    public void send() {
        if (!text.isEmpty()) {
            keyboard.sendText(text);
            text = "";
            setChanged();
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return ContainerLevelAccess.create(keyboard.getLevel(), keyboard.getBlockPos()).evaluate((level, pos) ->
                level.getBlockEntity(pos) == keyboard) && keyboard.stillValid(player);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.createlitho.keyboard");
    }
}
