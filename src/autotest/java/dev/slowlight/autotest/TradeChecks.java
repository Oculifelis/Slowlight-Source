package dev.slowlight.autotest;

import com.google.gson.JsonParser;
import dev.slowlight.SlowlightItems;
import dev.slowlight.SlowlightTrades;
import dev.slowlight.SlowlightVillagers;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;

/**
 * Trades are data: the shipped files load, the Potter's trade lists come from them, and a pack's file (an override, a
 * switched-off trade, a bad item) is read the way DATA.md says.
 */
final class TradeChecks {
    private TradeChecks() {
    }

    static void run(ServerLevel level, ServerPlayer player) {
        long potter = SlowlightTrades.trades().stream().filter(t -> t.trader().equals(SlowlightTrades.POTTER)).count();
        long wanderer = SlowlightTrades.trades().stream().filter(t -> t.trader().equals(SlowlightTrades.WANDERER)).count();
        ServerChecks.check("trades.loaded", potter == 13 && wanderer == 4, potter + " potter, " + wanderer + " wandering trader trades");

        var lists = VillagerTrades.TRADES.get(SlowlightVillagers.POTTER.get());
        boolean mead = false;
        int total = 0;
        if (lists != null) {
            for (int lv = 1; lv <= 5; lv++) {
                VillagerTrades.ItemListing[] row = lists.get(lv);
                total += row == null ? 0 : row.length;
            }
            VillagerTrades.ItemListing[] three = lists.get(3);
            if (three != null) {
                for (VillagerTrades.ItemListing l : three) {
                    MerchantOffer o = l.getOffer(player, level.getRandom());
                    mead |= o != null && o.getResult().is(SlowlightItems.MEAD.get()) && o.getBaseCostA().is(Items.EMERALD)
                            && o.getBaseCostA().getCount() == 3;
                }
            }
        }
        ServerChecks.check("trades.potter_from_data", total == 13 && mead, total + " potter listings, mead for 3 emeralds at level 3=" + mead);

        String override = """
                {"trader": "slowlight:potter", "level": 3, "wants": {"id": "minecraft:emerald", "count": 1},
                 "gives": {"id": "slowlight:mead", "count": 2}, "max_uses": 20, "xp": 4}""";
        SlowlightTrades.Trade t = SlowlightTrades.parse(id("override"), JsonParser.parseString(override).getAsJsonObject());
        MerchantOffer o = t.offer(level.getRandom());
        ServerChecks.check("trades.override", o.getBaseCostA().getCount() == 1 && o.getResult().getCount() == 2
                        && o.getResult().is(SlowlightItems.MEAD.get()) && o.getMaxUses() == 20 && o.getXp() == 4,
                "pack file gives " + o.getResult().getCount() + "x mead for " + o.getBaseCostA().getCount() + " emerald, "
                        + o.getMaxUses() + " uses, " + o.getXp() + " xp");

        SlowlightTrades.Trade off = SlowlightTrades.parse(id("off"), JsonParser.parseString(
                "{\"enabled\": false, \"trader\": \"slowlight:potter\"}").getAsJsonObject());
        ServerChecks.check("trades.disabled", off == null, "\"enabled\": false turns a trade off");

        String bad = "{\"trader\": \"slowlight:potter\", \"level\": 1, \"wants\": {\"id\": \"minecraft:no_such_item\"},"
                + " \"gives\": {\"id\": \"minecraft:emerald\"}, \"max_uses\": 1, \"xp\": 1}";
        String why;
        try {
            SlowlightTrades.parse(id("bad"), JsonParser.parseString(bad).getAsJsonObject());
            why = null;
        } catch (RuntimeException e) {
            why = e.getMessage();
        }
        ServerChecks.check("trades.bad_item", why != null && why.contains("no_such_item"), "unknown item is refused: " + why);
    }

    private static ResourceLocation id(String path) {
        return new ResourceLocation("slowlight_test", path);
    }
}
