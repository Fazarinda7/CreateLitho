package dev.createlitho.registry;

import dev.createlitho.CreateLitho;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, CreateLitho.MOD_ID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.createlitho.main"))
            .icon(() -> new ItemStack(ModItems.PATTERNED_WAFER_CPU.get()))
            .displayItems((params, output) -> {
                ModItems.TAB_ORDER.forEach(i -> output.accept(i.get()));
                ModFluids.ALL.forEach(f -> output.accept(f.bucket.get()));
            })
            .build());

    private ModCreativeTabs() {}
}
