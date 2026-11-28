package dev.createlitho.registry;

import dev.createlitho.CreateLitho;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.SoundActions;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.ArrayList;
import java.util.List;

/**
 * Process fluids. Both work with every Create fluid machine (spout, basin, tanks, pipes, item drain).
 */
public final class ModFluids {
    public static final DeferredRegister<FluidType> FLUID_TYPES =
            DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, CreateLitho.MOD_ID);
    public static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(Registries.FLUID, CreateLitho.MOD_ID);

    public static final List<FluidEntry> ALL = new ArrayList<>();

    /** Sulfuric acid: cleaning, Siemens-like purification stand-in and wet etching. */
    public static final FluidEntry SULFURIC_ACID = new FluidEntry("sulfuric_acid", 0xE8D8E05A, 1300, 1400);
    /** Photoresist: light sensitive polymer, applied to wafers with a Create spout (spin-coating). */
    public static final FluidEntry PHOTORESIST = new FluidEntry("photoresist", 0xF0C8501E, 1100, 3000);
    /** Iron oxide particles in a binder: spin-coated onto old platters and floppy film. */
    public static final FluidEntry MAGNETIC_SLURRY = new FluidEntry("magnetic_slurry", 0xF05A3424, 1600, 4000);
    /** Liquid crystal: filled between the two glasses of a display cell. */
    public static final FluidEntry LIQUID_CRYSTAL = new FluidEntry("liquid_crystal", 0xC8C8E8D8, 1000, 2000);

    public static void register(IEventBus bus) {
        FLUID_TYPES.register(bus);
        FLUIDS.register(bus);
    }

    public static final class FluidEntry {
        public final String name;
        public final int tint;
        public final DeferredHolder<FluidType, FluidType> type;
        public final DeferredHolder<Fluid, BaseFlowingFluid.Source> source;
        public final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> flowing;
        public DeferredBlock<LiquidBlock> block;
        public DeferredItem<BucketItem> bucket;
        private BaseFlowingFluid.Properties properties;

        FluidEntry(String name, int tint, int density, int viscosity) {
            this.name = name;
            this.tint = tint;
            this.type = FLUID_TYPES.register(name, () -> new FluidType(FluidType.Properties.create()
                    .descriptionId("fluid." + CreateLitho.MOD_ID + "." + name)
                    .density(density).viscosity(viscosity)
                    .canSwim(false).canDrown(true).canExtinguish(false).supportsBoating(false)
                    .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL)
                    .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY)));
            this.source = FLUIDS.register(name, () -> new BaseFlowingFluid.Source(props()));
            this.flowing = FLUIDS.register("flowing_" + name, () -> new BaseFlowingFluid.Flowing(props()));
            ALL.add(this);
        }

        /** Called from ModBlocks / ModItems static init so registration order is respected. */
        void createBlockAndBucket() {
            this.block = ModBlocks.BLOCKS.register(name, () -> new LiquidBlock((FlowingFluid) source.get(),
                    BlockBehaviour.Properties.ofFullCopy(Blocks.WATER).noLootTable().pushReaction(PushReaction.DESTROY)));
            this.bucket = ModItems.ITEMS.register(name + "_bucket", () -> new BucketItem(source.get(),
                    new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));
        }

        private BaseFlowingFluid.Properties props() {
            if (properties == null) {
                properties = new BaseFlowingFluid.Properties(type, source, flowing)
                        .slopeFindDistance(2).levelDecreasePerBlock(2).tickRate(15)
                        .block(() -> block.get()).bucket(() -> bucket.get());
            }
            return properties;
        }
    }

    private ModFluids() {}
}
