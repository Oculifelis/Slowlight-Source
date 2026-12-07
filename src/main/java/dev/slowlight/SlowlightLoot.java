package dev.slowlight;

import com.google.common.base.Suppliers;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.function.Supplier;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.common.loot.LootModifier;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * The loot modifiers in data/slowlight/loot_modifiers/ (sniffer finds, the Patience sherd in trail ruins and the
 * desert well) roll one more table into a vanilla one. NeoForge has that built in as neoforge:add_table; Forge 47
 * does not, so this is the same thing as slowlight:add_table.
 */
public final class SlowlightLoot {
    public static final DeferredRegister<Codec<? extends IGlobalLootModifier>> MODIFIERS =
            DeferredRegister.create(ForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, Slowlight.MOD_ID);

    public static final RegistryObject<Codec<AddTable>> ADD_TABLE = MODIFIERS.register("add_table", AddTable.CODEC);

    private SlowlightLoot() {
    }

    public static class AddTable extends LootModifier {
        public static final Supplier<Codec<AddTable>> CODEC = Suppliers.memoize(() -> RecordCodecBuilder.create(inst ->
                codecStart(inst).and(ResourceLocation.CODEC.fieldOf("table").forGetter(m -> m.table)).apply(inst, AddTable::new)));

        private final ResourceLocation table;

        public AddTable(LootItemCondition[] conditions, ResourceLocation table) {
            super(conditions);
            this.table = table;
        }

        @Override
        protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> generated, LootContext context) {
            LootTable extra = context.getResolver().getLootTable(table);
            // The raw roll, so the extra table does not have the global modifiers applied to it in turn.
            extra.getRandomItemsRaw(context, LootTable.createStackSplitter(context.getLevel(), generated::add));
            return generated;
        }

        @Override
        public Codec<? extends IGlobalLootModifier> codec() {
            return CODEC.get();
        }
    }
}
