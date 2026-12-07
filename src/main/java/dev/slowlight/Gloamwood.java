package dev.slowlight;

import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.block.grower.AbstractTreeGrower;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;

/**
 * Gloamwood, the sniffer's tree: short and spreading, pale silver-blue bark under dark leaves, and a sapling that
 * only grows at night. Its wood is a whole vanilla set; this class holds what the set shares (the block set and wood
 * types the doors, signs and gates take their sounds and textures from, the tree grower). The boats are in {@link GloamwoodBoat}.
 */
public final class Gloamwood {
    public static final String NAME = Slowlight.MOD_ID + ":gloamwood";

    public static final BlockSetType SET = BlockSetType.register(new BlockSetType(NAME));
    public static final WoodType WOOD = WoodType.register(new WoodType(NAME, SET));

    /** The tree itself is data: data/slowlight/worldgen/configured_feature/gloamwood.json. */
    public static final ResourceKey<ConfiguredFeature<?, ?>> TREE = ResourceKey.create(Registries.CONFIGURED_FEATURE,
            new ResourceLocation(Slowlight.MOD_ID, "gloamwood"));
    public static final AbstractTreeGrower GROWER = new AbstractTreeGrower() {
        @Override
        protected ResourceKey<ConfiguredFeature<?, ?>> getConfiguredFeature(RandomSource random, boolean flowers) {
            return TREE;
        }
    };

    /** Fire and flower pots: vanilla keeps both as tables, filled once the blocks exist. */
    public static void setup() {
        FireBlock fire = (FireBlock) Blocks.FIRE;
        // FireBlock.setFlammable is private on 1.20.1; it is called by its SRG name (m_53444_), which Forge maps in dev.
        java.lang.reflect.Method setFlammable = net.minecraftforge.fml.util.ObfuscationReflectionHelper.findMethod(
                FireBlock.class, "m_53444_", Block.class, int.class, int.class);
        java.util.function.BiConsumer<Block, int[]> flammable = (block, odds) -> {
            try {
                setFlammable.invoke(fire, block, odds[0], odds[1]);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        };
        for (Supplier<? extends Block> b : java.util.List.of(SlowlightBlocks.GLOAMWOOD_LOG, SlowlightBlocks.GLOAMWOOD_WOOD,
                SlowlightBlocks.STRIPPED_GLOAMWOOD_LOG, SlowlightBlocks.STRIPPED_GLOAMWOOD_WOOD)) {
            flammable.accept(b.get(), new int[] {5, 5});
        }
        for (Supplier<? extends Block> b : java.util.List.of(SlowlightBlocks.GLOAMWOOD_PLANKS, SlowlightBlocks.GLOAMWOOD_STAIRS,
                SlowlightBlocks.GLOAMWOOD_SLAB, SlowlightBlocks.GLOAMWOOD_FENCE, SlowlightBlocks.GLOAMWOOD_FENCE_GATE)) {
            flammable.accept(b.get(), new int[] {5, 20});
        }
        flammable.accept(SlowlightBlocks.GLOAMWOOD_LEAVES.get(), new int[] {30, 60});
        SlowlightWeathering.setFlammable(flammable);
        ((FlowerPotBlock) Blocks.FLOWER_POT).addPlant(SlowlightBlocks.GLOAMWOOD_SAPLING.getId(),
                SlowlightBlocks.POTTED_GLOAMWOOD_SAPLING);
    }

    private Gloamwood() {
    }
}
