package dev.createlitho.content.computer;

import dev.createlitho.content.computer.core.ComputerSpecs;
import dev.createlitho.content.computer.core.VirtualMachine;
import dev.createlitho.registry.ModMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.SlotItemHandler;

/** Assembly GUI of the PC case: motherboard, CPU, coolers, PSU, RAM, GPUs, storage, drives. */
public class PcCaseMenu extends AbstractContainerMenu {
    public static final int IMAGE_W = 210, IMAGE_H = 222;
    public final PcCaseBlockEntity be;
    public final ItemStackHandler inventory;
    private final ContainerData status;

    public PcCaseMenu(int id, Inventory playerInv, RegistryFriendlyByteBuf buf) {
        this(id, playerInv, (PcCaseBlockEntity) playerInv.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public PcCaseMenu(int id, Inventory playerInv, PcCaseBlockEntity be) {
        super(ModMenus.PC_CASE.get(), id);
        this.be = be;
        this.inventory = be.inventory;
        // 0 state, 1 error, 2 ramKb, 3 powerDrawW, 4 heatW, 5 coolingW — live on the server,
        // synced copies on the client (see synced[])
        this.status = new ContainerData() {
            private final int[] synced = new int[6];

            @Override
            public int get(int i) {
                if (be.getLevel() != null && !be.getLevel().isClientSide) {
                    ComputerSpecs s = be.specs();
                    return switch (i) {
                        case 0 -> be.vm().state().ordinal();
                        case 1 -> be.vm().error().ordinal();
                        case 2 -> s.ramKb;
                        case 3 -> s.powerDrawW;
                        case 4 -> s.heatW;
                        case 5 -> s.coolingW;
                        default -> 0;
                    };
                }
                return synced[i];
            }

            @Override
            public void set(int i, int v) {
                synced[i] = v;
            }

            @Override
            public int getCount() {
                return 6;
            }
        };
        addDataSlots(this.status);

        addSlot(new SlotItemHandler(inventory, PcCaseBlockEntity.MB, 10, 14));
        addSlot(new SlotItemHandler(inventory, PcCaseBlockEntity.CPU, 30, 14));
        for (int i = 0; i < PcCaseBlockEntity.COOLERS_COUNT; i++)
            addSlot(new SlotItemHandler(inventory, PcCaseBlockEntity.COOLERS + i, 50 + i * 18, 14));
        addSlot(new SlotItemHandler(inventory, PcCaseBlockEntity.PSU, 10, 34));

        for (int i = 0; i < PcCaseBlockEntity.RAM_COUNT; i++)
            addSlot(new SlotItemHandler(inventory, PcCaseBlockEntity.RAM + i, 10 + (i % 4) * 18, 56 + (i / 4) * 18));
        for (int i = 0; i < PcCaseBlockEntity.GPU_COUNT; i++)
            addSlot(new SlotItemHandler(inventory, PcCaseBlockEntity.GPU + i, 92 + i * 18, 56));
        for (int i = 0; i < PcCaseBlockEntity.EXPANSION_COUNT; i++)
            addSlot(new SlotItemHandler(inventory, PcCaseBlockEntity.EXPANSION + i, 92 + i * 18, 76));
        for (int i = 0; i < PcCaseBlockEntity.STORAGE_COUNT; i++)
            addSlot(new SlotItemHandler(inventory, PcCaseBlockEntity.STORAGE + i, 92 + (i % 2) * 18, 98 + (i / 2) * 18));
        addSlot(new SlotItemHandler(inventory, PcCaseBlockEntity.DRIVE, 92, 118));      // 5.25"
        addSlot(new SlotItemHandler(inventory, PcCaseBlockEntity.DRIVE + 1, 110, 118)); // 3.5"

        for (int r = 0; r < 3; r++)
            for (int c = 0; c < 9; c++)
                addSlot(new Slot(playerInv, c + r * 9 + 9, 24 + c * 18, 140 + r * 18));
        for (int c = 0; c < 9; c++)
            addSlot(new Slot(playerInv, c, 24 + c * 18, 198));
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem())
            return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index < PcCaseBlockEntity.SIZE) {
            if (!moveItemStackTo(stack, PcCaseBlockEntity.SIZE, slots.size(), true))
                return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, 0, PcCaseBlockEntity.SIZE, false)) {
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

    public VirtualMachine.State vmState() {
        return VirtualMachine.State.values()[status.get(0) % VirtualMachine.State.values().length];
    }

    public VirtualMachine.VmError vmError() {
        VirtualMachine.VmError[] e = VirtualMachine.VmError.values();
        return e[status.get(1) % e.length];
    }

    public int ramKb() { return status.get(2); }

    public int powerDrawW() { return status.get(3); }

    public int heatW() { return status.get(4); }

    public int coolingW() { return status.get(5); }
}
