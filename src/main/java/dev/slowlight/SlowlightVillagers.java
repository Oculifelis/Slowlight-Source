package dev.slowlight;

import com.google.common.collect.ImmutableSet;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.item.trading.TradeSet;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The Potter, a villager who works at a Patient Kiln. Clay and bricks first, then terracotta and aged goods, and at
 * the top the things only patience makes: the Patience sherd and its trim template.
 *
 * <p>Trades are data now: data/slowlight/trade_set/potter/level_N.json picks from the villager_trade tag of the same
 * name, and the trades themselves are in data/slowlight/villager_trade/potter/. The wandering trader's extra trades
 * are entries in vanilla's wandering_trader villager_trade tags.
 */
public final class SlowlightVillagers {
    public static final DeferredRegister<PoiType> POI_TYPES = DeferredRegister.create(Registries.POINT_OF_INTEREST_TYPE, Slowlight.MOD_ID);
    public static final DeferredRegister<VillagerProfession> PROFESSIONS =
            DeferredRegister.create(Registries.VILLAGER_PROFESSION, Slowlight.MOD_ID);

    public static final ResourceKey<PoiType> POTTER_POI = ResourceKey.create(Registries.POINT_OF_INTEREST_TYPE,
            Identifier.fromNamespaceAndPath(Slowlight.MOD_ID, "potter"));

    public static final DeferredHolder<PoiType, PoiType> POTTER_POI_TYPE = POI_TYPES.register("potter", () -> {
        // Every state of the Patient Kiln, open or sealed, is the Potter's workstation.
        Set<BlockState> states = new HashSet<>(SlowlightBlocks.PATIENT_KILN.get().getStateDefinition().getPossibleStates());
        return new PoiType(ImmutableSet.copyOf(states), 1, 1);
    });

    public static final DeferredHolder<VillagerProfession, VillagerProfession> POTTER = PROFESSIONS.register("potter",
            () -> new VillagerProfession(Component.translatable("entity.minecraft.villager.slowlight.potter"),
                    holder -> holder.is(POTTER_POI), holder -> holder.is(POTTER_POI),
                    ImmutableSet.of(), ImmutableSet.of(), SoundEvents.VILLAGER_WORK_MASON,
                    Int2ObjectMap.ofEntries(
                            Int2ObjectMap.entry(1, tradeSet(1)),
                            Int2ObjectMap.entry(2, tradeSet(2)),
                            Int2ObjectMap.entry(3, tradeSet(3)),
                            Int2ObjectMap.entry(4, tradeSet(4)),
                            Int2ObjectMap.entry(5, tradeSet(5)))));

    private static ResourceKey<TradeSet> tradeSet(int level) {
        return ResourceKey.create(Registries.TRADE_SET, Identifier.fromNamespaceAndPath(Slowlight.MOD_ID, "potter/level_" + level));
    }

    private SlowlightVillagers() {
    }
}
