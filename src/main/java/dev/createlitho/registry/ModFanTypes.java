package dev.createlitho.registry;

import com.simibubi.create.api.registry.CreateRegistries;
import com.simibubi.create.content.kinetics.fan.processing.FanProcessingType;
import dev.createlitho.CreateLitho;
import dev.createlitho.content.clean.AirShowerType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Custom bulk processing for Create's Encased Fan. */
public final class ModFanTypes {
    public static final DeferredRegister<FanProcessingType> TYPES = DeferredRegister.create(CreateRegistries.FAN_PROCESSING_TYPE, CreateLitho.MOD_ID);

    public static final DeferredHolder<FanProcessingType, AirShowerType> AIR_SHOWER = TYPES.register("air_shower", AirShowerType::new);

    private ModFanTypes() {}
}
