package dev.createlitho.content.solder;

import dev.createlitho.registry.ModMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.SlotItemHandler;

public class SolderingStationMenu extends AbstractContainerMenu {
    public static final int IMAGE_W = 236, IMAGE_H = 222;
    public final SolderingStationBlockEntity be;
    public final ItemStackHandler inventory;

    public SolderingStationMenu(int id, Inventory playerInv, RegistryFriendlyByteBuf buf) {
        this(id, playerInv, (SolderingStationBlockEntity) playerInv.player.level().getBlockEntity(readPos(buf)));
    }

    private static BlockPos readPos(RegistryFriendlyByteBuf buf) {
        return buf.readBlockPos();
    }

    public SolderingStationMenu(int id, Inventory playerInv, SolderingStationBlockEntity be) {
        super(ModMenus.SOLDERING_STATION.get(), id);
        this.be = be;
        this.inventory = be.inventory;
        // base part (in the PCB vise)
        addSlot(new SlotItemHandler(inventory, SolderingStationBlockEntity.BASE, 12, 20));
        // components tray 2x3
        for (int i = 0; i < SolderingStationBlockEntity.PARTS; i++)
            addSlot(new SlotItemHandler(inventory, SolderingStationBlockEntity.PARTS_START + i, 12 + (i % 2) * 18, 42 + (i / 2) * 18));
        addSlot(new SlotItemHandler(inventory, SolderingStationBlockEntity.SOLDER, 12, 118));
        addSlot(new SlotItemHandler(inventory, SolderingStationBlockEntity.IRON, 30, 118));
        addSlot(new SlotItemHandler(inventory, SolderingStationBlockEntity.OUTPUT, 206, 24) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }
        });
        for (int r = 0; r < 3; r++)
            for (int c = 0; c < 9; c++)
                addSlot(new Slot(playerInv, c + r * 9 + 9, 38 + c * 18, 140 + r * 18));
        for (int c = 0; c < 9; c++)
            addSlot(new Slot(playerInv, c, 38 + c * 18, 198));
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem())
            return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        int machineSlots = SolderingStationBlockEntity.SIZE;
        if (index < machineSlots) {
            if (!moveItemStackTo(stack, machineSlots, slots.size(), true))
                return ItemStack.EMPTY;
        } else {
            boolean moved;
            if (stack.getItem() instanceof SolderingIronItem)
                moved = moveItemStackTo(stack, SolderingStationBlockEntity.IRON, SolderingStationBlockEntity.IRON + 1, false);
            else if (inventory.isItemValid(SolderingStationBlockEntity.SOLDER, stack))
                moved = moveItemStackTo(stack, SolderingStationBlockEntity.SOLDER, SolderingStationBlockEntity.SOLDER + 1, false);
            else
                moved = moveItemStackTo(stack, 0, SolderingStationBlockEntity.SOLDER, false);
            if (!moved)
                return ItemStack.EMPTY;
        }
        if (stack.isEmpty())
            slot.setByPlayer(ItemStack.EMPTY);
        else
            slot.setChanged();
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return be != null && be.stillValid(player);
    }
}
