package dev.slowlight;

import dev.slowlight.block.FlowerPressBlock;
import dev.slowlight.block.FlowerPressBlockEntity;
import dev.slowlight.block.PressedFlowersBlock;
import dev.slowlight.block.PressedFlowersBlockEntity;
import dev.slowlight.block.SlowCandleBlock;
import dev.slowlight.block.SlowCandleBlockEntity;
import dev.slowlight.item.PressedFlowerItem;
import javax.annotation.Nullable;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.registries.RegistryObject;

/**
 * Things made by hand and left alone: the Flower Press and the Slow Candle.
 *
 * <p>The press takes anything in {@code #slowlight:pressable} (which holds {@code #minecraft:flowers} and, when
 * present, {@code #c:flowers}), so every modded flower presses too, with no list kept here. What comes out is one
 * item, Pressed Flower, that remembers which flower it was and draws that flower's own icon, pressed flat, so it never
 * needs art of its own per flower.
 *
 * <p>1.20.1: there are no data components, so the flower is the item's NBT string {@value #PRESSED_FROM}
 * (1.21.1: the slowlight:pressed_from component).
 */
public final class SlowlightCrafts {
    /** The NBT key holding the id of the flower a Pressed Flower was made from. */
    public static final String PRESSED_FROM = "PressedFrom";

    public static final TagKey<Item> PRESSABLE = ItemTags.create(new ResourceLocation(Slowlight.MOD_ID, "pressable"));

    public static final RegistryObject<Block> FLOWER_PRESS = SlowlightBlocks.BLOCKS.register("flower_press",
            () -> new FlowerPressBlock(BlockBehaviour.Properties.copy(Blocks.OAK_PLANKS)
                    .mapColor(MapColor.TERRACOTTA_LIGHT_BLUE).noOcclusion()));
    public static final RegistryObject<BlockItem> FLOWER_PRESS_ITEM = SlowlightItems.ITEMS.register("flower_press",
            () -> new BlockItem(FLOWER_PRESS.get(), new Item.Properties()));
    public static final RegistryObject<PressedFlowerItem> PRESSED_FLOWER = SlowlightItems.ITEMS.register("pressed_flower",
            () -> new PressedFlowerItem(new Item.Properties()));
    /** Pressed Flowers laid on the ground or a wall; no item of its own (the Pressed Flower places it). */
    public static final RegistryObject<Block> PRESSED_FLOWERS = SlowlightBlocks.BLOCKS.register("pressed_flowers",
            () -> new PressedFlowersBlock(BlockBehaviour.Properties.of().mapColor(MapColor.SAND).noCollission().instabreak()
                    .noOcclusion().sound(SoundType.PINK_PETALS).pushReaction(PushReaction.DESTROY).noLootTable()
                    .lightLevel(s -> s.getValue(PressedFlowersBlock.LIGHT))));

    public static final RegistryObject<Block> SLOW_CANDLE = SlowlightBlocks.BLOCKS.register("slow_candle",
            () -> new SlowCandleBlock(BlockBehaviour.Properties.copy(Blocks.CANDLE).mapColor(MapColor.SAND)
                    .lightLevel(SlowCandleBlock::light)));
    public static final RegistryObject<BlockItem> SLOW_CANDLE_ITEM = SlowlightItems.ITEMS.register("slow_candle",
            () -> new BlockItem(SLOW_CANDLE.get(), new Item.Properties()));

    public static final RegistryObject<BlockEntityType<FlowerPressBlockEntity>> FLOWER_PRESS_BE =
            SlowlightBlockEntities.BLOCK_ENTITIES.register("flower_press", () -> BlockEntityType.Builder
                    .of(FlowerPressBlockEntity::new, FLOWER_PRESS.get()).build(null));
    public static final RegistryObject<BlockEntityType<SlowCandleBlockEntity>> SLOW_CANDLE_BE =
            SlowlightBlockEntities.BLOCK_ENTITIES.register("slow_candle", () -> BlockEntityType.Builder
                    .of(SlowCandleBlockEntity::new, SLOW_CANDLE.get()).build(null));

    public static final RegistryObject<BlockEntityType<PressedFlowersBlockEntity>> PRESSED_FLOWERS_BE =
            SlowlightBlockEntities.BLOCK_ENTITIES.register("pressed_flowers", () -> BlockEntityType.Builder
                    .of(PressedFlowersBlockEntity::new, PRESSED_FLOWERS.get()).build(null));

    /** A Pressed Flower made from this flower. */
    public static ItemStack pressed(Item flower) {
        ItemStack out = new ItemStack(PRESSED_FLOWER.get());
        out.getOrCreateTag().putString(PRESSED_FROM, BuiltInRegistries.ITEM.getKey(flower).toString());
        return out;
    }

    /** The flower a Pressed Flower was made from, or null when it has none (or an unknown one). */
    public static @Nullable Item pressedFrom(ItemStack stack) {
        if (!stack.hasTag() || !stack.getTag().contains(PRESSED_FROM, Tag.TAG_STRING)) {
            return null;
        }
        ResourceLocation id = ResourceLocation.tryParse(stack.getTag().getString(PRESSED_FROM));
        Item item = id == null ? null : BuiltInRegistries.ITEM.getOptional(id).orElse(null);
        return item == null || item == Items.AIR ? null : item;
    }

    static void fillTab(CreativeModeTab.Output output, CreativeModeTab.ItemDisplayParameters params) {
        output.accept(FLOWER_PRESS_ITEM.get());
        output.accept(SLOW_CANDLE_ITEM.get());
        params.holders().lookupOrThrow(Registries.ITEM).get(PRESSABLE)
                .ifPresent(set -> set.forEach(flower -> output.accept(pressed(flower.value()))));
    }

    /** Loads the class, so everything above is registered before the registries close. */
    static void init() {
    }

    private SlowlightCrafts() {
    }
}
