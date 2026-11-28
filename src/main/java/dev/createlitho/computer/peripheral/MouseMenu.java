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

/** Container for the mouse GUI. Movement is reported by the client screen as packets. */
public class MouseMenu extends AbstractContainerMenu {
    private final MouseBlockEntity mouse;

    public MouseMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        this(id, inv, (MouseBlockEntity) inv.player.level().getBlockEntity(readPos(buf)));
    }

    private static BlockPos readPos(RegistryFriendlyByteBuf buf) {
        return buf.readBlockPos();
    }

    public MouseMenu(int id, Inventory inv, MouseBlockEntity mouse) {
        super(ModMenus.MOUSE.get(), id);
        this.mouse = mouse;
        for (int r = 0; r < 3; r++)
            for (int c = 0; c < 9; c++)
                addSlot(new Slot(inv, r * 9 + c, 8 + c * 18, 84 + r * 18));
        for (int c = 0; c < 9; c++)
            addSlot(new Slot(inv, 27 + c, 8 + c * 18, 84 + 58));
    }

    public int containerId() {
        return containerId;
    }

    public void move(int dx, int dy) {
        mouse.addMovement(dx, dy);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return ContainerLevelAccess.create(mouse.getLevel(), mouse.getBlockPos()).evaluate((level, pos) ->
                level.getBlockEntity(pos) == mouse) && mouse.stillValid(player);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.createlitho.mouse");
    }
}
