package dev.slowlight;

import dev.slowlight.item.GloamwoodBoatItem;
import dev.slowlight.item.MeadItem;
import dev.slowlight.item.SlowlightDiscItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.item.HangingSignItem;
import net.minecraft.world.item.SignItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemNameBlockItem;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SmithingTemplateItem;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import java.util.function.Supplier;

public final class SlowlightItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, Slowlight.MOD_ID);
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Slowlight.MOD_ID);

    public static final RegistryObject<BlockItem> PATIENT_KILN =
            blockItem(SlowlightBlocks.PATIENT_KILN);
    public static final RegistryObject<BlockItem> LONG_KILN =
            blockItem(SlowlightBlocks.LONG_KILN);
    public static final RegistryObject<BlockItem> SLOWLIGHT_LANTERN =
            blockItem(SlowlightBlocks.SLOWLIGHT_LANTERN);

    public static final RegistryObject<Item> DUSKBLOOM_SEEDS = ITEMS.register("duskbloom_seeds",
            () -> new ItemNameBlockItem(SlowlightBlocks.DUSKBLOOM_CROP.get(), new Item.Properties()));
    public static final RegistryObject<Item> DUSKBLOOM_PETALS = simple("duskbloom_petals");
    public static final RegistryObject<Item> DRIED_DUSKBLOOM_PETALS =
            simple("dried_duskbloom_petals");

    // Dried petals steeped in water: a minute of night sight, and the bottle back.
    public static final RegistryObject<Item> DUSKBLOOM_TEA = ITEMS.register("duskbloom_tea",
            () -> new MeadItem(new Item.Properties()
                    .stacksTo(16)
                    .food(new FoodProperties.Builder()
                            .nutrition(1)
                            .saturationMod(0.2F)
                            .alwaysEat()
                            .effect(() -> new MobEffectInstance(MobEffects.NIGHT_VISION, 60 * 20), 1.0F)
                            .build())));

    public static final RegistryObject<Item> DUSKBLOOM_JAM = simple("duskbloom_jam",
            new Item.Properties()
                    .food(new FoodProperties.Builder()
                            .nutrition(6)
                            .saturationMod(0.6F)
                            .build()));

    public static final RegistryObject<Item> SLOWLIGHT_SHARD = simple("slowlight_shard",
            new Item.Properties().rarity(Rarity.UNCOMMON));

    // The Patience armour trim's template. The pattern and the shard's trim material are data, in
    // data/slowlight/trim_pattern/ and trim_material/; this is only the item that carries the pattern.
    public static final RegistryObject<Item> PATIENCE_TRIM_TEMPLATE = ITEMS.register(
            "patience_armor_trim_smithing_template",
            () -> SmithingTemplateItem.createArmorTrimTemplate(
                    new ResourceLocation(Slowlight.MOD_ID, "patience")));

    // Found in kiln dig sites and, rarely, in trail ruins and desert wells; stamps an hourglass on a decorated pot.
    public static final RegistryObject<Item> PATIENCE_POTTERY_SHERD = simple("patience_pottery_sherd",
            new Item.Properties().rarity(Rarity.UNCOMMON));

    // ---- branch rest: Sandglass, Keepsake Urn, Ember Kiln, Still Shard (begin) ----
    public static final RegistryObject<BlockItem> SANDGLASS = blockItem(SlowlightBlocks.SANDGLASS);
    public static final RegistryObject<BlockItem> KEEPSAKE_URN = blockItem(SlowlightBlocks.KEEPSAKE_URN);
    public static final RegistryObject<BlockItem> EMBER_KILN = blockItem(SlowlightBlocks.EMBER_KILN);
    public static final RegistryObject<BlockItem> SUNDIAL = blockItem(SlowlightBlocks.SUNDIAL);

    // An ender pearl left ten days under the End's empty sky goes quiet and still: a pale pearl trim material.
    public static final RegistryObject<Item> STILL_SHARD = simple("still_shard",
            new Item.Properties().rarity(Rarity.UNCOMMON));
    // ---- branch rest (end) ----

    public static final RegistryObject<Item> MEAD = ITEMS.register("mead",
            () -> new MeadItem(new Item.Properties()
                    .stacksTo(16)
                    .food(new FoodProperties.Builder()
                            .nutrition(6)
                            .saturationMod(0.6F)
                            .alwaysEat()
                            .build())));

    public static final RegistryObject<Item> PRESERVED_BERRIES = simple("preserved_berries",
            new Item.Properties()
                    .food(new FoodProperties.Builder()
                            .nutrition(4)
                            .saturationMod(0.5F)
                            .build()));

    // Apples left four days: cider. A little warmth that lingers.
    public static final RegistryObject<Item> CIDER = ITEMS.register("cider",
            () -> new MeadItem(new Item.Properties()
                    .stacksTo(16)
                    .food(new FoodProperties.Builder()
                            .nutrition(4)
                            .saturationMod(0.4F)
                            .alwaysEat()
                            .effect(() -> new MobEffectInstance(MobEffects.REGENERATION, 5 * 20), 1.0F)
                            .build())));

    // Cider with dried Duskbloom petals in it: the warmth, and two minutes of night sight.
    public static final RegistryObject<Item> DUSK_CIDER = ITEMS.register("dusk_cider",
            () -> new MeadItem(new Item.Properties()
                    .stacksTo(16)
                    .food(new FoodProperties.Builder()
                            .nutrition(4)
                            .saturationMod(0.4F)
                            .alwaysEat()
                            .effect(() -> new MobEffectInstance(MobEffects.REGENERATION, 5 * 20), 1.0F)
                            .effect(() -> new MobEffectInstance(MobEffects.NIGHT_VISION, 120 * 20), 1.0F)
                            .build())));

    // Cooked fish cured for three days keeps you fed longer than fresh.
    public static final RegistryObject<Item> CURED_COD = simple("cured_cod",
            new Item.Properties().food(new FoodProperties.Builder().nutrition(5).saturationMod(1.0F).build()));
    public static final RegistryObject<Item> CURED_SALMON = simple("cured_salmon",
            new Item.Properties().food(new FoodProperties.Builder().nutrition(6).saturationMod(1.0F).build()));

    // Gloamwood and its wood set.
    public static final RegistryObject<BlockItem> GLOAMWOOD_SAPLING = blockItem(SlowlightBlocks.GLOAMWOOD_SAPLING);
    public static final RegistryObject<BlockItem> GLOAMWOOD_LEAVES = blockItem(SlowlightBlocks.GLOAMWOOD_LEAVES);
    public static final RegistryObject<BlockItem> GLOAMWOOD_LOG = blockItem(SlowlightBlocks.GLOAMWOOD_LOG);
    public static final RegistryObject<BlockItem> GLOAMWOOD_WOOD = blockItem(SlowlightBlocks.GLOAMWOOD_WOOD);
    public static final RegistryObject<BlockItem> STRIPPED_GLOAMWOOD_LOG =
            blockItem(SlowlightBlocks.STRIPPED_GLOAMWOOD_LOG);
    public static final RegistryObject<BlockItem> STRIPPED_GLOAMWOOD_WOOD =
            blockItem(SlowlightBlocks.STRIPPED_GLOAMWOOD_WOOD);
    public static final RegistryObject<BlockItem> GLOAMWOOD_PLANKS = blockItem(SlowlightBlocks.GLOAMWOOD_PLANKS);
    public static final RegistryObject<BlockItem> GLOAMWOOD_STAIRS = blockItem(SlowlightBlocks.GLOAMWOOD_STAIRS);
    public static final RegistryObject<BlockItem> GLOAMWOOD_SLAB = blockItem(SlowlightBlocks.GLOAMWOOD_SLAB);
    public static final RegistryObject<BlockItem> GLOAMWOOD_FENCE = blockItem(SlowlightBlocks.GLOAMWOOD_FENCE);
    public static final RegistryObject<BlockItem> GLOAMWOOD_FENCE_GATE =
            blockItem(SlowlightBlocks.GLOAMWOOD_FENCE_GATE);
    public static final RegistryObject<Item> GLOAMWOOD_DOOR = ITEMS.register("gloamwood_door",
            () -> new DoubleHighBlockItem(SlowlightBlocks.GLOAMWOOD_DOOR.get(), new Item.Properties()));
    public static final RegistryObject<BlockItem> GLOAMWOOD_TRAPDOOR = blockItem(SlowlightBlocks.GLOAMWOOD_TRAPDOOR);
    public static final RegistryObject<BlockItem> GLOAMWOOD_BUTTON = blockItem(SlowlightBlocks.GLOAMWOOD_BUTTON);
    public static final RegistryObject<BlockItem> GLOAMWOOD_PRESSURE_PLATE =
            blockItem(SlowlightBlocks.GLOAMWOOD_PRESSURE_PLATE);
    public static final RegistryObject<Item> GLOAMWOOD_SIGN = ITEMS.register("gloamwood_sign",
            () -> new SignItem(new Item.Properties().stacksTo(16), SlowlightBlocks.GLOAMWOOD_SIGN.get(),
                    SlowlightBlocks.GLOAMWOOD_WALL_SIGN.get()));
    public static final RegistryObject<Item> GLOAMWOOD_HANGING_SIGN = ITEMS.register("gloamwood_hanging_sign",
            () -> new HangingSignItem(SlowlightBlocks.GLOAMWOOD_HANGING_SIGN.get(),
                    SlowlightBlocks.GLOAMWOOD_WALL_HANGING_SIGN.get(), new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> GLOAMWOOD_BOAT = ITEMS.register("gloamwood_boat",
            () -> new GloamwoodBoatItem(false, new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> GLOAMWOOD_CHEST_BOAT = ITEMS.register("gloamwood_chest_boat",
            () -> new GloamwoodBoatItem(true, new Item.Properties().stacksTo(1)));

    // Lanternfruit. Its peel is what is left in the crafting grid whenever a fruit is used there (taking its seeds,
    // say), so the peel is registered before the fruit.
    public static final RegistryObject<Item> LANTERNFRUIT_PEEL = simple("lanternfruit_peel");
    public static final RegistryObject<Item> LANTERNFRUIT = ITEMS.register("lanternfruit",
            () -> new ItemNameBlockItem(SlowlightBlocks.LANTERNFRUIT.get(), new Item.Properties()
                    .craftRemainder(LANTERNFRUIT_PEEL.get())
                    .food(new FoodProperties.Builder().nutrition(3).saturationMod(0.1F).build())));
    public static final RegistryObject<Item> LANTERNFRUIT_SEEDS = simple("lanternfruit_seeds");
    public static final RegistryObject<Item> CANDIED_LANTERNFRUIT = simple("candied_lanternfruit",
            new Item.Properties().food(new FoodProperties.Builder().nutrition(5).saturationMod(0.6F).build()));
    public static final RegistryObject<Item> LANTERNFRUIT_PRESERVE = simple("lanternfruit_preserve",
            new Item.Properties().food(new FoodProperties.Builder().nutrition(7).saturationMod(0.7F).build()));
    // Crushed fruit and sugar in a bottle, waiting to become wine.
    public static final RegistryObject<Item> LANTERNFRUIT_MUST = simple("lanternfruit_must",
            new Item.Properties().stacksTo(16));
    // Fifteen days in a Long Kiln: three minutes of night sight, and a moment of heavy legs.
    public static final RegistryObject<Item> LANTERNWINE = ITEMS.register("lanternwine",
            () -> new MeadItem(new Item.Properties()
                    .stacksTo(16)
                    .food(new FoodProperties.Builder()
                            .nutrition(3)
                            .saturationMod(0.4F)
                            .alwaysEat()
                            .effect(() -> new MobEffectInstance(MobEffects.NIGHT_VISION, 180 * 20), 1.0F)
                            .effect(() -> new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 10 * 20), 1.0F)
                            .build())));
    public static final RegistryObject<BlockItem> LANTERNFRUIT_LAMP = blockItem(SlowlightBlocks.LANTERNFRUIT_LAMP);

    // Three records, each slowly pressed out of a vanilla one in the Patient Kiln. On 1.20.1 a record is a RecordItem
    // that names its sound, comparator output and length itself (1.21's data/slowlight/jukebox_song/ has no 1.20.1
    // form); the numbers are the ones those files had.
    public static final RegistryObject<Item> MUSIC_DISC_PATIENT_LIGHT = disc("patient_light", 4, SlowlightSounds.MUSIC_DISC_PATIENT_LIGHT, 159);
    public static final RegistryObject<Item> MUSIC_DISC_A_WEEK_IN = disc("a_week_in", 7, SlowlightSounds.MUSIC_DISC_A_WEEK_IN, 173);
    public static final RegistryObject<Item> MUSIC_DISC_LANTERN_HOURS = disc("lantern_hours", 12, SlowlightSounds.MUSIC_DISC_LANTERN_HOURS, 99);

    private static RegistryObject<Item> disc(String name, int comparator, Supplier<net.minecraft.sounds.SoundEvent> sound, int seconds) {
        return ITEMS.register("music_disc_" + name, () -> new SlowlightDiscItem(comparator, sound, new Item.Properties()
                .stacksTo(1)
                .rarity(Rarity.RARE), seconds * 20));
    }

    private static RegistryObject<BlockItem> blockItem(RegistryObject<Block> block) {
        return ITEMS.register(block.getId().getPath(), () -> new BlockItem(block.get(), new Item.Properties()));
    }

    private static RegistryObject<Item> simple(String name) {
        return simple(name, new Item.Properties());
    }

    private static RegistryObject<Item> simple(String name, Item.Properties properties) {
        return ITEMS.register(name, () -> new Item(properties));
    }

    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("slowlight",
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
