package dev.slowlight;

// 26.3: compost chances and furnace burn times are item properties (data-driven providers), not data maps or tags.

import dev.slowlight.item.SlowlightDiscItem;
import dev.slowlight.item.TipBlockItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BoatItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.item.HangingSignItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.JukeboxSong;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.StandingAndWallBlockItem;
import net.minecraft.world.item.SmithingTemplateItem;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;
import net.minecraft.world.item.equipment.trim.TrimMaterial;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class SlowlightItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Slowlight.MOD_ID);
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Slowlight.MOD_ID);

    // The kilns, urn, sandglass and sundial carry a grey hint line; blocks lost their own hover text, so their items add it.
    public static final DeferredItem<BlockItem> PATIENT_KILN = tipped(SlowlightBlocks.PATIENT_KILN);
    public static final DeferredItem<BlockItem> LONG_KILN = tipped(SlowlightBlocks.LONG_KILN);
    public static final DeferredItem<BlockItem> SLOWLIGHT_LANTERN =
            ITEMS.registerSimpleBlockItem(SlowlightBlocks.SLOWLIGHT_LANTERN);

    public static final DeferredItem<Item> DUSKBLOOM_SEEDS = ITEMS.registerItem("duskbloom_seeds",
            p -> new BlockItem(SlowlightBlocks.DUSKBLOOM_CROP.get(), p),
            p -> p.useItemDescriptionPrefix().compostable(ContextIntProviders.COMPOSTABLE_LOW));
    public static final DeferredItem<Item> DUSKBLOOM_PETALS = ITEMS.registerSimpleItem("duskbloom_petals",
            p -> p.compostable(ContextIntProviders.COMPOSTABLE_MEDIUM));
    public static final DeferredItem<Item> DRIED_DUSKBLOOM_PETALS =
            ITEMS.registerSimpleItem("dried_duskbloom_petals",
                    p -> p.compostable(ContextIntProviders.COMPOSTABLE_LOW_MEDIUM));

    // Dried petals steeped in water: a minute of night sight, and the bottle back.
    public static final DeferredItem<Item> DUSKBLOOM_TEA = ITEMS.registerSimpleItem("duskbloom_tea",
            p -> drink(p, 1, 0.2F, new MobEffectInstance(MobEffects.NIGHT_VISION, 60 * 20)));

    public static final DeferredItem<Item> DUSKBLOOM_JAM = ITEMS.registerSimpleItem("duskbloom_jam",
            p -> p.food(new FoodProperties.Builder().nutrition(6).saturationModifier(0.6F).build()));

    // Both shards are armour trim materials. The material itself is data (data/slowlight/trim_material/); the item
    // now names it in its properties instead of the material naming its ingredient.
    public static final DeferredItem<Item> SLOWLIGHT_SHARD = ITEMS.registerSimpleItem("slowlight_shard",
            p -> p.rarity(Rarity.UNCOMMON).trimMaterial(trim("slowlight")));

    // The Patience armour trim's template. The pattern is data, in data/slowlight/trim_pattern/; the smithing_trim
    // recipe now ties the template to it.
    public static final DeferredItem<Item> PATIENCE_TRIM_TEMPLATE = ITEMS.registerItem(
            "patience_armor_trim_smithing_template", SmithingTemplateItem::createArmorTrimTemplate,
            p -> p.rarity(Rarity.UNCOMMON));

    // Found in kiln dig sites and, rarely, in trail ruins and desert wells; stamps an hourglass on a decorated pot.
    public static final DeferredItem<Item> PATIENCE_POTTERY_SHERD = ITEMS.registerSimpleItem("patience_pottery_sherd",
            p -> p.rarity(Rarity.UNCOMMON).potPattern(SlowlightPotPatterns.PATIENCE));

    // ---- branch rest: Sandglass, Keepsake Urn, Ember Kiln, Still Shard (begin) ----
    public static final DeferredItem<BlockItem> SANDGLASS = tipped(SlowlightBlocks.SANDGLASS);
    public static final DeferredItem<BlockItem> KEEPSAKE_URN = tipped(SlowlightBlocks.KEEPSAKE_URN);
    public static final DeferredItem<BlockItem> EMBER_KILN = tipped(SlowlightBlocks.EMBER_KILN);
    public static final DeferredItem<BlockItem> SUNDIAL = tipped(SlowlightBlocks.SUNDIAL);

    // An ender pearl left ten days under the End's empty sky goes quiet and still: a pale pearl trim material.
    public static final DeferredItem<Item> STILL_SHARD = ITEMS.registerSimpleItem("still_shard",
            p -> p.rarity(Rarity.UNCOMMON).trimMaterial(trim("still")));
    // ---- branch rest (end) ----

    public static final DeferredItem<Item> MEAD = ITEMS.registerSimpleItem("mead", p -> drink(p, 6, 0.6F));

    public static final DeferredItem<Item> PRESERVED_BERRIES = ITEMS.registerSimpleItem("preserved_berries",
            p -> p.food(new FoodProperties.Builder().nutrition(4).saturationModifier(0.5F).build()));

    // Apples left four days: cider. A little warmth that lingers.
    public static final DeferredItem<Item> CIDER = ITEMS.registerSimpleItem("cider",
            p -> drink(p, 4, 0.4F, new MobEffectInstance(MobEffects.REGENERATION, 5 * 20)));

    // Cider with dried Duskbloom petals in it: the warmth, and two minutes of night sight.
    public static final DeferredItem<Item> DUSK_CIDER = ITEMS.registerSimpleItem("dusk_cider",
            p -> drink(p, 4, 0.4F, new MobEffectInstance(MobEffects.REGENERATION, 5 * 20),
                    new MobEffectInstance(MobEffects.NIGHT_VISION, 120 * 20)));

    // Cooked fish cured for three days keeps you fed longer than fresh.
    public static final DeferredItem<Item> CURED_COD = ITEMS.registerSimpleItem("cured_cod",
            p -> p.food(new FoodProperties.Builder().nutrition(5).saturationModifier(1.0F).build()));
    public static final DeferredItem<Item> CURED_SALMON = ITEMS.registerSimpleItem("cured_salmon",
            p -> p.food(new FoodProperties.Builder().nutrition(6).saturationModifier(1.0F).build()));

    // Gloamwood and its wood set.
    public static final DeferredItem<BlockItem> GLOAMWOOD_SAPLING = ITEMS.registerSimpleBlockItem(SlowlightBlocks.GLOAMWOOD_SAPLING,
            p -> p.compostable(ContextIntProviders.COMPOSTABLE_LOW).cookingFuel(ContextIntProviders.COOKING_TIME_DRY_PLANTS));
    public static final DeferredItem<BlockItem> GLOAMWOOD_LEAVES = ITEMS.registerSimpleBlockItem(SlowlightBlocks.GLOAMWOOD_LEAVES,
            p -> p.compostable(ContextIntProviders.COMPOSTABLE_LOW));
    /** 26.3: burn times are item properties. A Gloamwood plank, stair or slab (the decor variants and the weathered
     * and waxed steps too) burns as vanilla's #planks / #wooden_stairs / #wooden_slabs do; bookshelves do not burn, as
     * on master (vanilla's own fuel list names only the oak bookshelf). */
    static <B extends net.minecraft.world.level.block.Block> DeferredItem<BlockItem> woodItem(net.neoforged.neoforge.registries.DeferredBlock<B> block) {
        String id = block.getId().getPath();
        if (!id.contains("gloamwood") || id.contains("bookshelf")) {
            return ITEMS.registerSimpleBlockItem(block);
        }
        return ITEMS.registerSimpleBlockItem(block, p -> p.cookingFuel(id.endsWith("_slab")
                ? ContextIntProviders.COOKING_TIME_WOOD_SLABS : ContextIntProviders.COOKING_TIME_WOOD_BLOCKS));
    }

    public static final DeferredItem<BlockItem> GLOAMWOOD_LOG = ITEMS.registerSimpleBlockItem(SlowlightBlocks.GLOAMWOOD_LOG, p -> p.cookingFuel(ContextIntProviders.COOKING_TIME_WOOD_BLOCKS));
    public static final DeferredItem<BlockItem> GLOAMWOOD_WOOD = ITEMS.registerSimpleBlockItem(SlowlightBlocks.GLOAMWOOD_WOOD, p -> p.cookingFuel(ContextIntProviders.COOKING_TIME_WOOD_BLOCKS));
    public static final DeferredItem<BlockItem> STRIPPED_GLOAMWOOD_LOG =
            ITEMS.registerSimpleBlockItem(SlowlightBlocks.STRIPPED_GLOAMWOOD_LOG, p -> p.cookingFuel(ContextIntProviders.COOKING_TIME_WOOD_BLOCKS));
    public static final DeferredItem<BlockItem> STRIPPED_GLOAMWOOD_WOOD =
            ITEMS.registerSimpleBlockItem(SlowlightBlocks.STRIPPED_GLOAMWOOD_WOOD, p -> p.cookingFuel(ContextIntProviders.COOKING_TIME_WOOD_BLOCKS));
    public static final DeferredItem<BlockItem> GLOAMWOOD_PLANKS = ITEMS.registerSimpleBlockItem(SlowlightBlocks.GLOAMWOOD_PLANKS, p -> p.cookingFuel(ContextIntProviders.COOKING_TIME_WOOD_BLOCKS));
    public static final DeferredItem<BlockItem> GLOAMWOOD_STAIRS = ITEMS.registerSimpleBlockItem(SlowlightBlocks.GLOAMWOOD_STAIRS, p -> p.cookingFuel(ContextIntProviders.COOKING_TIME_WOOD_BLOCKS));
    public static final DeferredItem<BlockItem> GLOAMWOOD_SLAB = ITEMS.registerSimpleBlockItem(SlowlightBlocks.GLOAMWOOD_SLAB, p -> p.cookingFuel(ContextIntProviders.COOKING_TIME_WOOD_SLABS));
    public static final DeferredItem<BlockItem> GLOAMWOOD_FENCE = ITEMS.registerSimpleBlockItem(SlowlightBlocks.GLOAMWOOD_FENCE, p -> p.cookingFuel(ContextIntProviders.COOKING_TIME_WOOD_BLOCKS));
    public static final DeferredItem<BlockItem> GLOAMWOOD_FENCE_GATE =
            ITEMS.registerSimpleBlockItem(SlowlightBlocks.GLOAMWOOD_FENCE_GATE, p -> p.cookingFuel(ContextIntProviders.COOKING_TIME_WOOD_BLOCKS));
    public static final DeferredItem<Item> GLOAMWOOD_DOOR = ITEMS.registerItem("gloamwood_door",
            p -> new DoubleHighBlockItem(SlowlightBlocks.GLOAMWOOD_DOOR.get(), p),
            p -> p.useBlockDescriptionPrefix().cookingFuel(ContextIntProviders.COOKING_TIME_WOOD_ITEMS_LARGE));
    public static final DeferredItem<BlockItem> GLOAMWOOD_TRAPDOOR = ITEMS.registerSimpleBlockItem(SlowlightBlocks.GLOAMWOOD_TRAPDOOR, p -> p.cookingFuel(ContextIntProviders.COOKING_TIME_WOOD_BLOCKS));
    public static final DeferredItem<BlockItem> GLOAMWOOD_BUTTON = ITEMS.registerSimpleBlockItem(SlowlightBlocks.GLOAMWOOD_BUTTON, p -> p.cookingFuel(ContextIntProviders.COOKING_TIME_WOOD_ITEMS_EXTRA_SMALL));
    public static final DeferredItem<BlockItem> GLOAMWOOD_PRESSURE_PLATE =
            ITEMS.registerSimpleBlockItem(SlowlightBlocks.GLOAMWOOD_PRESSURE_PLATE, p -> p.cookingFuel(ContextIntProviders.COOKING_TIME_WOOD_BLOCKS));
    public static final DeferredItem<Item> GLOAMWOOD_SIGN = ITEMS.registerItem("gloamwood_sign",
            p -> new StandingAndWallBlockItem(SlowlightBlocks.GLOAMWOOD_SIGN.get(), SlowlightBlocks.GLOAMWOOD_WALL_SIGN.get(),
                    net.minecraft.core.Direction.DOWN, p),
            p -> p.stacksTo(16).signText().useBlockDescriptionPrefix().cookingFuel(ContextIntProviders.COOKING_TIME_WOOD_ITEMS_LARGE));
    public static final DeferredItem<Item> GLOAMWOOD_HANGING_SIGN = ITEMS.registerItem("gloamwood_hanging_sign",
            p -> new HangingSignItem(SlowlightBlocks.GLOAMWOOD_HANGING_SIGN.get(),
                    SlowlightBlocks.GLOAMWOOD_WALL_HANGING_SIGN.get(), p),
            p -> p.stacksTo(16).signText().useBlockDescriptionPrefix().cookingFuel(ContextIntProviders.COOKING_TIME_HANGING_SIGNS));
    public static final DeferredItem<Item> GLOAMWOOD_BOAT = ITEMS.registerItem("gloamwood_boat",
            p -> new BoatItem(SlowlightEntities.GLOAMWOOD_BOAT.get(), p),
            p -> p.stacksTo(1).cookingFuel(ContextIntProviders.COOKING_TIME_BOATS));
    public static final DeferredItem<Item> GLOAMWOOD_CHEST_BOAT = ITEMS.registerItem("gloamwood_chest_boat",
            p -> new BoatItem(SlowlightEntities.GLOAMWOOD_CHEST_BOAT.get(), p),
            p -> p.stacksTo(1).cookingFuel(ContextIntProviders.COOKING_TIME_BOATS));

    // Lanternfruit. Its peel is what is left in the crafting grid whenever a fruit is used there (taking its seeds,
    // say), so the peel is registered before the fruit.
    public static final DeferredItem<Item> LANTERNFRUIT_PEEL = ITEMS.registerSimpleItem("lanternfruit_peel",
            p -> p.compostable(ContextIntProviders.COMPOSTABLE_LOW_MEDIUM));
    public static final DeferredItem<Item> LANTERNFRUIT = ITEMS.registerItem("lanternfruit",
            p -> new BlockItem(SlowlightBlocks.LANTERNFRUIT.get(), p),
            p -> p.useItemDescriptionPrefix()
                    .compostable(ContextIntProviders.COMPOSTABLE_MEDIUM)
                    .craftRemainder(LANTERNFRUIT_PEEL.get())
                    .food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.1F).build()));
    public static final DeferredItem<Item> LANTERNFRUIT_SEEDS = ITEMS.registerSimpleItem("lanternfruit_seeds",
            p -> p.compostable(ContextIntProviders.COMPOSTABLE_LOW));
    public static final DeferredItem<Item> CANDIED_LANTERNFRUIT = ITEMS.registerSimpleItem("candied_lanternfruit",
            p -> p.food(new FoodProperties.Builder().nutrition(5).saturationModifier(0.6F).build()));
    public static final DeferredItem<Item> LANTERNFRUIT_PRESERVE = ITEMS.registerSimpleItem("lanternfruit_preserve",
            p -> p.food(new FoodProperties.Builder().nutrition(7).saturationModifier(0.7F).build()));
    // Crushed fruit and sugar in a bottle, waiting to become wine.
    public static final DeferredItem<Item> LANTERNFRUIT_MUST = ITEMS.registerSimpleItem("lanternfruit_must",
            p -> p.stacksTo(16));
    // Fifteen days in a Long Kiln: three minutes of night sight, and a moment of heavy legs.
    public static final DeferredItem<Item> LANTERNWINE = ITEMS.registerSimpleItem("lanternwine",
            p -> drink(p, 3, 0.4F, new MobEffectInstance(MobEffects.NIGHT_VISION, 180 * 20),
                    new MobEffectInstance(MobEffects.SLOWNESS, 10 * 20)));
    public static final DeferredItem<BlockItem> LANTERNFRUIT_LAMP = ITEMS.registerSimpleBlockItem(SlowlightBlocks.LANTERNFRUIT_LAMP);

    // Three records, each slowly pressed out of a vanilla one in the Patient Kiln. The songs themselves
    // live in data/slowlight/jukebox_song/; these are only the discs that point at them.
    public static final DeferredItem<Item> MUSIC_DISC_PATIENT_LIGHT = disc("patient_light");
    public static final DeferredItem<Item> MUSIC_DISC_A_WEEK_IN = disc("a_week_in");
    public static final DeferredItem<Item> MUSIC_DISC_LANTERN_HOURS = disc("lantern_hours");

    private static DeferredItem<Item> disc(String name) {
        ResourceKey<JukeboxSong> song = ResourceKey.create(Registries.JUKEBOX_SONG,
                Identifier.fromNamespaceAndPath(Slowlight.MOD_ID, name));
        return ITEMS.registerItem("music_disc_" + name, SlowlightDiscItem::new,
                p -> p.stacksTo(1).rarity(Rarity.RARE).jukeboxPlayable(song));
    }

    static DeferredItem<BlockItem> tipped(DeferredBlock<Block> block) {
        return ITEMS.registerItem(block.getId().getPath(), p -> new TipBlockItem(block.get(), p),
                p -> p.useBlockDescriptionPrefix());
    }

    private static ResourceKey<TrimMaterial> trim(String name) {
        return ResourceKey.create(Registries.TRIM_MATERIAL, Identifier.fromNamespaceAndPath(Slowlight.MOD_ID, name));
    }

    /** Drunk, not eaten, always drinkable, and the bottle comes back (this was the MeadItem class on 1.21.1). */
    static Item.Properties drink(Item.Properties p, int nutrition, float saturation, MobEffectInstance... effects) {
        Consumable.Builder consumable = Consumables.defaultDrink();
        for (MobEffectInstance effect : effects) {
            consumable.onConsume(new ApplyStatusEffectsConsumeEffect(effect, 1.0F));
        }
        return p.stacksTo(16)
                .food(new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).alwaysEdible().build(),
                        consumable.build())
                .usingConvertsTo(Items.GLASS_BOTTLE);
    }

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register("slowlight",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.slowlight"))
                    .icon(() -> SLOWLIGHT_LANTERN.get().getDefaultInstance())
                    .displayItems((params, output) -> {
                        output.accept(PATIENT_KILN.get());
                        output.accept(LONG_KILN.get());
                        output.accept(SLOWLIGHT_LANTERN.get());
                        output.accept(SLOWLIGHT_SHARD.get());
                        output.accept(PATIENCE_TRIM_TEMPLATE.get());
                        output.accept(PATIENCE_POTTERY_SHERD.get());
                        output.accept(DUSKBLOOM_SEEDS.get());
                        output.accept(DUSKBLOOM_PETALS.get());
                        output.accept(DRIED_DUSKBLOOM_PETALS.get());
                        output.accept(DUSKBLOOM_TEA.get());
                        output.accept(DUSKBLOOM_JAM.get());
                        output.accept(GLOAMWOOD_SAPLING.get());
                        output.accept(GLOAMWOOD_LEAVES.get());
                        output.accept(GLOAMWOOD_LOG.get());
                        output.accept(GLOAMWOOD_WOOD.get());
                        output.accept(STRIPPED_GLOAMWOOD_LOG.get());
                        output.accept(STRIPPED_GLOAMWOOD_WOOD.get());
                        output.accept(GLOAMWOOD_PLANKS.get());
                        output.accept(GLOAMWOOD_STAIRS.get());
                        output.accept(GLOAMWOOD_SLAB.get());
                        SlowlightWeathering.fillTab(output);
                        output.accept(GLOAMWOOD_FENCE.get());
                        output.accept(GLOAMWOOD_FENCE_GATE.get());
                        output.accept(GLOAMWOOD_DOOR.get());
                        output.accept(GLOAMWOOD_TRAPDOOR.get());
                        output.accept(GLOAMWOOD_PRESSURE_PLATE.get());
                        output.accept(GLOAMWOOD_BUTTON.get());
                        output.accept(GLOAMWOOD_SIGN.get());
                        output.accept(GLOAMWOOD_HANGING_SIGN.get());
                        output.accept(GLOAMWOOD_BOAT.get());
                        output.accept(GLOAMWOOD_CHEST_BOAT.get());
                        output.accept(LANTERNFRUIT.get());
                        output.accept(LANTERNFRUIT_SEEDS.get());
                        output.accept(LANTERNFRUIT_PEEL.get());
                        output.accept(LANTERNFRUIT_LAMP.get());
                        output.accept(CANDIED_LANTERNFRUIT.get());
                        output.accept(LANTERNFRUIT_PRESERVE.get());
                        output.accept(LANTERNFRUIT_MUST.get());
                        output.accept(LANTERNWINE.get());
                        output.accept(MEAD.get());
                        output.accept(PRESERVED_BERRIES.get());
                        output.accept(CIDER.get());
                        output.accept(DUSK_CIDER.get());
                        output.accept(CURED_COD.get());
                        output.accept(CURED_SALMON.get());
                        // branch rest
                        output.accept(EMBER_KILN.get());
                        output.accept(SUNDIAL.get());
                        output.accept(SANDGLASS.get());
                        output.accept(KEEPSAKE_URN.get());
                        output.accept(STILL_SHARD.get());
                        // branch rest (end)
                        SlowlightDecor.fillTab(output);
                        SlowlightCrafts.fillTab(output, params);
                        SlowlightWays.fillTab(output);
                        SlowlightNights.fillTab(output);
                        SlowlightLockers.fillTab(output);
                        SlowlightFireflies.fillTab(output);
                        output.accept(MUSIC_DISC_PATIENT_LIGHT.get());
                        output.accept(MUSIC_DISC_A_WEEK_IN.get());
                        output.accept(MUSIC_DISC_LANTERN_HOURS.get());
                    })
                    .build());

    private SlowlightItems() {
    }
}
