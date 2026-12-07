package dev.slowlight;

import com.google.common.collect.BiMap;
import com.google.common.collect.HashBiMap;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.mojang.logging.LogUtils;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * 1.20.1 stand-in for NeoForge's oxidizables and waxables data maps: {@code data/<ns>/weathering/oxidizables.json} and
 * {@code waxables.json}, in the same format as the data maps on the other branches. Files from every namespace add up,
 * and a file's {@code "remove"} list drops pairs. The pairs reach {@link SlowlightWeathering} after each data load; a
 * client with no server data keeps the built-in pairs.
 */
@Mod.EventBusSubscriber(modid = Slowlight.MOD_ID)
public final class WeatheringData extends SimpleJsonResourceReloadListener {
    private static final org.slf4j.Logger LOGGER = LogUtils.getLogger();

    public WeatheringData() {
        super(new Gson(), "weathering");
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        BiMap<Block, Block> next = HashBiMap.create();
        BiMap<Block, Block> waxed = HashBiMap.create();
        files.forEach((id, json) -> {
            try {
                switch (id.getPath()) {
                    case "oxidizables" -> read(json.getAsJsonObject(), "next_oxidation_stage", next);
                    case "waxables" -> read(json.getAsJsonObject(), "waxed", waxed);
                    default -> LOGGER.warn("Ignoring weathering file {}: only oxidizables and waxables are read", id);
                }
            } catch (RuntimeException e) {
                LOGGER.error("Skipping weathering file {}: {}", id, e.getMessage());
            }
        });
        SlowlightWeathering.setPairs(next, waxed);
    }

    /** Reads one file's pairs into {@code into}; a block named twice keeps the later pair. */
    public static void read(JsonObject o, String key, BiMap<Block, Block> into) {
        JsonObject values = GsonHelper.getAsJsonObject(o, "values", new JsonObject());
        for (Map.Entry<String, JsonElement> e : values.entrySet()) {
            Block from = block(e.getKey());
            Block to = block(GsonHelper.getAsString(e.getValue().getAsJsonObject(), key));
            into.remove(from);
            into.inverse().remove(to);
            into.put(from, to);
        }
        if (o.has("remove")) {
            for (JsonElement e : GsonHelper.getAsJsonArray(o, "remove")) {
                into.remove(block(e.getAsString()));
            }
        }
    }

    private static Block block(String id) {
        Block b = ForgeRegistries.BLOCKS.getValue(new ResourceLocation(id));
        if (b == null || b == Blocks.AIR) {
            throw new JsonParseException("unknown block " + id);
        }
        return b;
    }

    @SubscribeEvent
    public static void addListener(AddReloadListenerEvent event) {
        event.addListener(new WeatheringData());
    }
}
