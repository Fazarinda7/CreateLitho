package dev.createlitho.registry;

import dev.createlitho.CreateLitho;
import net.minecraft.Util;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.EnumMap;
import java.util.List;

public final class ModArmorMaterials {
    public static final DeferredRegister<ArmorMaterial> MATERIALS = DeferredRegister.create(Registries.ARMOR_MATERIAL, CreateLitho.MOD_ID);

    /** Dyeable cotton lab coat: base layer is tinted, the overlay (buttons, pocket, badge) is not. */
    public static final Holder<ArmorMaterial> LAB_COAT = MATERIALS.register("lab_coat", () -> new ArmorMaterial(
            defense(1), 12, SoundEvents.ARMOR_EQUIP_LEATHER, () -> Ingredient.of(Items.WHITE_WOOL),
            List.of(new ArmorMaterial.Layer(CreateLitho.id("lab_coat"), "", true),
                    new ArmorMaterial.Layer(CreateLitho.id("lab_coat"), "_overlay", false)), 0f, 0f));

    public static final Holder<ArmorMaterial> LAB_GOGGLES = MATERIALS.register("lab_goggles", () -> new ArmorMaterial(
            defense(0), 8, SoundEvents.ARMOR_EQUIP_GENERIC, () -> Ingredient.of(Items.GLASS_PANE),
            List.of(new ArmorMaterial.Layer(CreateLitho.id("lab_goggles"))), 0f, 0f));

    public static final Holder<ArmorMaterial> HEART_GLASSES = MATERIALS.register("heart_glasses", () -> new ArmorMaterial(
            defense(0), 8, SoundEvents.ARMOR_EQUIP_GENERIC, () -> Ingredient.of(Items.GLASS_PANE),
            List.of(new ArmorMaterial.Layer(CreateLitho.id("heart_glasses"))), 0f, 0f));

    private static EnumMap<ArmorItem.Type, Integer> defense(int chest) {
        return Util.make(new EnumMap<>(ArmorItem.Type.class), m -> {
            m.put(ArmorItem.Type.BOOTS, 0);
            m.put(ArmorItem.Type.LEGGINGS, 0);
            m.put(ArmorItem.Type.CHESTPLATE, chest);
            m.put(ArmorItem.Type.HELMET, 0);
            m.put(ArmorItem.Type.BODY, 0);
        });
    }

    private ModArmorMaterials() {}
}
