package dev.createlitho.computer.chassis;

import dev.createlitho.registry.ModMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.SlotItemHandler;

import static dev.createlitho.computer.chassis.ComputerCaseBlockEntity.SIZE;

/** Container for the computer case GUI: component compartments plus the player inventory. */
public class ComputerMenu extends AbstractContainerMenu {
    public final ComputerCaseBlockEntity be;
    private Player playerWhoOpened;

    public ComputerMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        this(id, inv, (ComputerCaseBlockEntity) inv.player.level().getBlockEntity(readPos(buf)));
    }

    private static BlockPos readPos(RegistryFriendlyByteBuf buf) {
        return buf.readBlockPos();
    }

    public ComputerMenu(int id, Inventory inv, ComputerCaseBlockEntity be) {
        super(ModMenus.COMPUTER.get(), id);
        this.be = be;
        this.playerWhoOpened = inv.player;

        // component compartments
        ItemStackHandler inv_ = be.inventory;
        for (int i = 0; i < SIZE; i++)
            addSlot(new SlotItemHandler(inv_, i, 26 + (i % 2) * 54, 18 + (i / 2) * 18));

        // player inventory
        for (int r = 0; r < 3; r++)
            for (int c = 0; c < 9; c++)
                addSlot(new Slot(inv, r * 9 + c + 9, 26 + c * 18, 154 + r * 18));
        for (int c = 0; c < 9; c++)
            addSlot(new Slot(inv, c + 27, 26 + c * 18, 172));
    }

    public int containerId() {
        return containerId;
    }

    public void togglePanel() {
        be.togglePanel();
    }

    public boolean insertFloppy(ItemStack stack) {
        return be.insertFloppy(stack, playerWhoOpened);
    }

    public boolean installOs(ItemStack installer) {
        return be.installOs(playerWhoOpened, installer);
    }

    /** Installs the OS from the player's held item (must be an installer or program floppy). */
    public boolean installOsFromHand() {
        if (playerWhoOpened == null)
            return false;
        return installOs(playerWhoOpened.getMainHandItem());
    }

    /** Inserts the held floppy into the first drive bay. */
    public boolean insertFloppyFromHand() {
        if (playerWhoOpened == null)
            return false;
        return insertFloppy(playerWhoOpened.getMainHandItem());
    }

    public void eject(int slot) {
        ItemStack stack = be.inventory.getStackInSlot(slot);
        if (!stack.isEmpty()) {
            be.inventory.setStackInSlot(slot, ItemStack.EMPTY);
            if (playerWhoOpened != null)
                playerWhoOpened.getInventory().placeItemBackInInventory(stack);
            be.setChanged();
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = getSlot(index);
        if (slot.getItem().isEmpty())
            return ItemStack.EMPTY;
        // anything placed in a component slot from the player inventory stays (it is a valid component);
        // the reverse (taking a component out) is handled by eject buttons / drop-on-break.
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return be.stillValid(player);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.createlitho.computer_case");
    }
}
