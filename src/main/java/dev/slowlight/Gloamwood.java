package dev.slowlight;

import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.level.levelgen.feature.Feature;

/**
 * Gloamwood, the sniffer's tree: short and spreading, pale silver-blue bark under dark leaves, and a sapling that
 * only grows at night. Its wood is a whole vanilla set; this class holds what the set shares (the block set and wood
 * types the doors, signs and gates take their sounds and textures from, the tree grower). The boats are entity types
 * of their own, in {@link SlowlightEntities}.
 */
public final class Gloamwood {
    public static final String NAME = Slowlight.MOD_ID + ":gloamwood";

    public static final BlockSetType SET = BlockSetType.register(new BlockSetType(NAME));
    public static final WoodType WOOD = WoodType.register(new WoodType(NAME, SET));

    /** The tree itself is data: data/slowlight/worldgen/feature/gloamwood.json. */
    public static final ResourceKey<Feature> TREE = ResourceKey.create(Registries.FEATURE,
            Identifier.fromNamespaceAndPath(Slowlight.MOD_ID, "gloamwood"));
    public static final TreeGrower GROWER = new TreeGrower(NAME, WeightedList.of(TREE), WeightedList.of(), WeightedList.of(), TREE);

    /** Fire and flower pots: vanilla keeps both as tables, filled once the blocks exist. */
    public static void setup() {
        FireBlock fire = (FireBlock) Blocks.FIRE;
        for (Supplier<? extends Block> b : java.util.List.of(SlowlightBlocks.GLOAMWOOD_LOG, SlowlightBlocks.GLOAMWOOD_WOOD,
                SlowlightBlocks.STRIPPED_GLOAMWOOD_LOG, SlowlightBlocks.STRIPPED_GLOAMWOOD_WOOD)) {
            ((dev.slowlight.mixin.FireBlockAccessor) fire).slowlight$setFlammable(b.get(), 5, 5);
        }
        for (Supplier<? extends Block> b : java.util.List.of(SlowlightBlocks.GLOAMWOOD_PLANKS, SlowlightBlocks.GLOAMWOOD_STAIRS,
                SlowlightBlocks.GLOAMWOOD_SLAB, SlowlightBlocks.GLOAMWOOD_FENCE, SlowlightBlocks.GLOAMWOOD_FENCE_GATE)) {
            ((dev.slowlight.mixin.FireBlockAccessor) fire).slowlight$setFlammable(b.get(), 5, 20);
        }
        ((dev.slowlight.mixin.FireBlockAccessor) fire).slowlight$setFlammable(SlowlightBlocks.GLOAMWOOD_LEAVES.get(), 30, 60);
        SlowlightWeathering.setFlammable(fire);
        // The potted sapling joins the flower pot table by itself (NeoForge builds it from the potted block's empty pot).
    }

    private Gloamwood() {
    }
}
