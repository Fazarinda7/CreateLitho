package dev.createlitho.registry;

import dev.createlitho.CreateLitho;
import dev.createlitho.content.computer.PcCaseMenu;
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

    public static final DeferredHolder<MenuType<?>, MenuType<PcCaseMenu>> PC_CASE =
            MENUS.register("pc_case", () -> IMenuTypeExtension.create(PcCaseMenu::new));

    private ModMenus() {}
}
