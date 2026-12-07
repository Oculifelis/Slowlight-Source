package dev.slowlight;

import dev.slowlight.locker.KeyItem;
import dev.slowlight.locker.KeyedRecipe;
import dev.slowlight.locker.LockItem;
import dev.slowlight.locker.LockerBlock;
import dev.slowlight.locker.LockerBlockEntity;
import dev.slowlight.locker.LockerMenu;
import dev.slowlight.locker.LockerSizes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.Tag;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;
import org.jetbrains.annotations.Nullable;

/**
 * Lockers, after the BetterStorage lockers by copygirl (MIT), written fresh for Slowlight.
 *
 * <p>A locker is two blocks tall and opens with a door. Two lockers side by side facing the same way join into one
 * wide locker, as chests do. The Reinforced Locker holds more and takes a Lock; a locked locker opens only for the
 * matching Key, cannot be broken by hand, and lets no hopper or pipe in or out. How much each locker holds is read
 * from {@code data/slowlight/data_maps/block/locker_size.json}, so a pack can change it.
 *
 * <p>1.20.1: the lock number is an NBT int ({@link #LOCK_ID}) rather than a data component, and the sizes file is
 * read by a reload listener ({@link LockerSizes}) in the same format as the data map on the other branches.
 */
public final class SlowlightLockers {
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, Slowlight.MOD_ID);

    /** NBT key of the lock a key opens, or the lock a lock fits; one number shared by a key and every lock made from it. */
    public static final String LOCK_ID = "LockId";

    public static final RegistryObject<Block> LOCKER = SlowlightBlocks.BLOCKS.register("locker",
            () -> new LockerBlock(false, BlockBehaviour.Properties.copy(Blocks.CHEST)
                    .mapColor(MapColor.TERRACOTTA_BLUE).strength(2.5F).sound(SoundType.WOOD)
                    .noOcclusion().pushReaction(PushReaction.BLOCK)));
    public static final RegistryObject<Block> REINFORCED_LOCKER = SlowlightBlocks.BLOCKS.register("reinforced_locker",
            () -> new LockerBlock(true, BlockBehaviour.Properties.copy(Blocks.CHEST)
                    .mapColor(MapColor.TERRACOTTA_BLUE).strength(8.0F, 20.0F).sound(SoundType.WOOD)
                    .noOcclusion().pushReaction(PushReaction.BLOCK)));
    public static final RegistryObject<Item> LOCKER_ITEM = SlowlightItems.ITEMS.register("locker",
            () -> new BlockItem(LOCKER.get(), new Item.Properties()));
    public static final RegistryObject<Item> REINFORCED_LOCKER_ITEM = SlowlightItems.ITEMS.register("reinforced_locker",
            () -> new BlockItem(REINFORCED_LOCKER.get(), new Item.Properties()));

    public static final RegistryObject<KeyItem> KEY = SlowlightItems.ITEMS.register("key",
            () -> new KeyItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<LockItem> LOCK = SlowlightItems.ITEMS.register("lock",
            () -> new LockItem(new Item.Properties().stacksTo(16)));

    public static final RegistryObject<BlockEntityType<LockerBlockEntity>> LOCKER_BE =
            SlowlightBlockEntities.BLOCK_ENTITIES.register("locker", () -> BlockEntityType.Builder
                    .of(LockerBlockEntity::new, LOCKER.get(), REINFORCED_LOCKER.get()).build(null));

    public static final RegistryObject<MenuType<LockerMenu>> LOCKER_MENU = MENUS.register("locker",
            () -> IForgeMenuType.create(LockerMenu::client));

    public static final RegistryObject<RecipeSerializer<KeyedRecipe>> KEYED =
            SlowlightRecipes.RECIPE_SERIALIZERS.register("keyed", KeyedRecipe.Serializer::new);

    private SlowlightLockers() {
    }

    /** Loads this class so its entries join the registers before they fire. */
    static void init() {
    }

    /** The lock number on a key or lock, or null when it has none. */
    @Nullable
    public static Integer lockId(ItemStack stack) {
        var tag = stack.getTag();
        return tag != null && tag.contains(LOCK_ID, Tag.TAG_INT) ? tag.getInt(LOCK_ID) : null;
    }

    public static void setLockId(ItemStack stack, int number) {
        stack.getOrCreateTag().putInt(LOCK_ID, number);
    }

    static void fillTab(CreativeModeTab.Output output) {
        output.accept(LOCKER_ITEM.get());
        output.accept(REINFORCED_LOCKER_ITEM.get());
        output.accept(KEY.get());
        output.accept(LOCK.get());
    }
}
