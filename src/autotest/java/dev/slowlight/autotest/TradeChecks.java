package dev.slowlight.autotest;

import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.trading.VillagerTrade;

import static dev.slowlight.autotest.ServerChecks.check;

/**
 * Potter and wandering trader trades are data on 26.x (villager_trade, trade_set and villager_trade tags). The shipped
 * files load, the Potter's level 3 list holds the mead trade, and the test mod's copy of that trade (5 emeralds instead
 * of 3) wins, the same way a datapack's would.
 */
final class TradeChecks {
    private TradeChecks() {}

    static void run(MinecraftServer server) {
        var trades = server.registryAccess().lookupOrThrow(Registries.VILLAGER_TRADE);
        long potter = trades.listElementIds().filter(k -> ours(k, "potter/")).count();
        long wanderer = trades.listElementIds().filter(k -> ours(k, "wandering_trader/")).count();
        check("trades.loaded", potter == 13 && wanderer == 4, potter + " Potter and " + wanderer + " wandering trader trades (expected 13 and 4)");
        boolean listed = trades.get(TagKey.create(Registries.VILLAGER_TRADE, id("potter/level_3")))
                .map(set -> set.stream().anyMatch(h -> h.unwrapKey().map(k -> k.identifier().equals(id("potter/3/emerald_mead"))).orElse(false)))
                .orElse(false);
        check("trades.potter_level_3", listed, "potter/level_3 lists emerald_mead");
        float cost = trades.get(ResourceKey.create(Registries.VILLAGER_TRADE, id("potter/3/emerald_mead")))
                .map(h -> wants(server, h.value())).orElse(-1f);
        check("trades.override", cost == 5f, "mead costs " + cost + " emeralds (shipped 3, test pack 5)");
    }

    private static boolean ours(ResourceKey<VillagerTrade> k, String folder) {
        return k.identifier().getNamespace().equals("slowlight") && k.identifier().getPath().startsWith(folder);
    }

    private static float wants(MinecraftServer server, VillagerTrade trade) {
        JsonElement json = VillagerTrade.CODEC.encodeStart(RegistryOps.create(JsonOps.INSTANCE, server.registryAccess()), trade).getOrThrow();
        JsonElement count = json.getAsJsonObject().getAsJsonObject("wants").get("count");
        if (count == null) {
            return 1f;
        }
        return count.isJsonPrimitive() ? count.getAsFloat() : count.getAsJsonObject().get("value").getAsFloat();
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath("slowlight", path);
    }
}
