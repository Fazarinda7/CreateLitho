package dev.createlitho.registry;

import dev.createlitho.CreateLitho;
import dev.createlitho.computer.chassis.ComputerMenu;
import dev.createlitho.computer.peripheral.KeyboardMenu;
import dev.createlitho.computer.peripheral.MouseMenu;
import dev.createlitho.content.solder.SolderingStationMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModMenus {
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, CreateLitho.MOD_ID);

    public static final DeferredHolder<MenuType<?>, MenuType<SolderingStationMenu>> SOLDERING_STATION =
            MENUS.register("soldering_station", () -> IMenuTypeExtension.create(SolderingStationMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<ComputerMenu>> COMPUTER =
            MENUS.register("computer", () -> IMenuTypeExtension.create(ComputerMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<KeyboardMenu>> KEYBOARD =
            MENUS.register("keyboard", () -> IMenuTypeExtension.create(KeyboardMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<MouseMenu>> MOUSE =
            MENUS.register("mouse", () -> IMenuTypeExtension.create(MouseMenu::new));

    private ModMenus() {
    }
}
