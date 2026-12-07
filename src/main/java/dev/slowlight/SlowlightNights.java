package dev.slowlight;

import dev.slowlight.block.CheeseWheelBlock;
import dev.slowlight.block.MoondialBlock;
import dev.slowlight.item.LetterToLaterItem;
import dev.slowlight.recipe.LetterRecipe;
import net.minecraft.advancements.Advancement;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.StatFormatter;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

/**
 * Night and keeping: the Moondial, the cheese wheel, the Letter to Later, the moths round a lit lantern, and the
 * statistics that count how long a player has waited.
 *
 * <p>1.20.1: a letter's seal is its NBT ({@value #SEAL_TAG}) rather than a data component.
 */
public final class SlowlightNights {
    public static final DeferredRegister<ResourceLocation> STATS = DeferredRegister.create(Registries.CUSTOM_STAT, Slowlight.MOD_ID);
    /** Ticks of ageing a player took the finished work of; shown as time. */
    public static final RegistryObject<ResourceLocation> TIME_WAITED = stat("time_waited");
    public static final RegistryObject<ResourceLocation> BATCHES_FINISHED = stat("batches_finished");
    public static final RegistryObject<ResourceLocation> URNS_OPENED = stat("urns_opened");
    public static final RegistryObject<ResourceLocation> LETTERS_OPENED = stat("letters_opened");

    private static RegistryObject<ResourceLocation> stat(String name) {
        ResourceLocation id = new ResourceLocation(Slowlight.MOD_ID, name);
        return STATS.register(name, () -> id);
    }

    /** A hundred days of waiting, in ticks. */
    public static final long HUNDRED_DAYS = 100L * dev.slowlight.recipe.AgeingRecipe.TICKS_PER_DAY;
    private static final ResourceLocation HUNDRED_DAYS_ADV = new ResourceLocation(Slowlight.MOD_ID, "hundred_days");

    public static final RegistryObject<Block> MOONDIAL = SlowlightBlocks.BLOCKS.register("moondial",
            () -> new MoondialBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.DEEPSLATE)
                    .strength(1.5F, 6.0F)
                    .sound(SoundType.DEEPSLATE)
                    .noOcclusion()
                    .requiresCorrectToolForDrops()));
    public static final RegistryObject<BlockItem> MOONDIAL_ITEM = SlowlightItems.ITEMS.register("moondial",
            () -> new BlockItem(MOONDIAL.get(), new Item.Properties()));

    public static final RegistryObject<Block> CHEESE_WHEEL = SlowlightBlocks.BLOCKS.register("cheese_wheel",
            () -> new CheeseWheelBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_YELLOW)
                    .strength(0.5F)
                    .sound(SoundType.WOOL)
                    .pushReaction(PushReaction.DESTROY)));
    public static final RegistryObject<BlockItem> CHEESE_WHEEL_ITEM = SlowlightItems.ITEMS.register("cheese_wheel",
            () -> new BlockItem(CHEESE_WHEEL.get(), new Item.Properties().stacksTo(16)));

    /** How long a Letter to Later stays shut, and when it opens (-1 while it is still being written). */
    public record Seal(int days, long openAt) {
        public static final Seal UNSEALED = new Seal(7, -1L);

        public boolean sealed() {
            return openAt >= 0L;
        }

        /** The seal a letter carries, or {@link #UNSEALED} if none is written on it. */
        public static Seal of(ItemStack stack) {
            CompoundTag tag = stack.getTag();
            if (tag == null || !tag.contains(SEAL_TAG, CompoundTag.TAG_COMPOUND)) {
                return UNSEALED;
            }
            CompoundTag seal = tag.getCompound(SEAL_TAG);
            int days = Math.max(1, Math.min(3650, seal.getInt("Days")));
            return new Seal(days, seal.contains("OpenAt") ? seal.getLong("OpenAt") : -1L);
        }

        public void writeTo(ItemStack stack) {
            CompoundTag seal = new CompoundTag();
            seal.putInt("Days", days);
            seal.putLong("OpenAt", openAt);
            stack.getOrCreateTag().put(SEAL_TAG, seal);
        }
    }

    /** The NBT key a Letter to Later keeps its {@link Seal} under. */
    public static final String SEAL_TAG = "Seal";

    public static final RegistryObject<LetterToLaterItem> LETTER_TO_LATER = SlowlightItems.ITEMS.register("letter_to_later",
            () -> new LetterToLaterItem(new Item.Properties().stacksTo(1)));

    public static final RegistryObject<SimpleCraftingRecipeSerializer<LetterRecipe>> LETTER_RECIPE =
            SlowlightRecipes.RECIPE_SERIALIZERS.register("letter_to_later", () -> new SimpleCraftingRecipeSerializer<>(LetterRecipe::new));

    /** Moths: they come to a lit Slowlight Lantern, and to ripe Lanternfruit, after dark. */
    public static final RegistryObject<SimpleParticleType> MOTH =
            SlowlightWays.PARTICLES.register("moth", () -> new SimpleParticleType(false));

    /** Makes the statistics show on the statistics screen; run once at common setup. */
    static void registerStats() {
        Stats.CUSTOM.get(TIME_WAITED.get(), StatFormatter.TIME);
        Stats.CUSTOM.get(BATCHES_FINISHED.get(), StatFormatter.DEFAULT);
        Stats.CUSTOM.get(URNS_OPENED.get(), StatFormatter.DEFAULT);
        Stats.CUSTOM.get(LETTERS_OPENED.get(), StatFormatter.DEFAULT);
    }

    /** Credits a player with finished work they took from a kiln: the waiting it took, and how many batches. */
    public static void creditWaiting(Player player, long ticks, int batches) {
        if (!(player instanceof ServerPlayer sp) || ticks <= 0L && batches <= 0) {
            return;
        }
        sp.awardStat(TIME_WAITED.get(), (int) Math.min(Integer.MAX_VALUE, ticks));
        sp.awardStat(BATCHES_FINISHED.get(), batches);
        if (sp.getStats().getValue(Stats.CUSTOM.get(TIME_WAITED.get())) >= HUNDRED_DAYS) {
            award(sp, HUNDRED_DAYS_ADV, "waited");
        }
    }

    public static void award(ServerPlayer player, ResourceLocation id, String criterion) {
        Advancement adv = player.server.getAdvancements().getAdvancement(id);
        if (adv != null) {
            player.getAdvancements().award(adv, criterion);
        }
    }

    static void fillTab(CreativeModeTab.Output output) {
        output.accept(MOONDIAL_ITEM.get());
        output.accept(CHEESE_WHEEL_ITEM.get());
        output.accept(LETTER_TO_LATER.get());
    }

    /** Loads the class, so everything above is registered before the registries close. */
    static void init() {
    }

    private SlowlightNights() {
    }
}
