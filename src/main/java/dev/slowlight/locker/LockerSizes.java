package dev.slowlight.locker;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.logging.LogUtils;
import dev.slowlight.Slowlight;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

/**
 * 1.20.1 stand-in for NeoForge's {@code slowlight:locker_size} data map: reads
 * {@code data/slowlight/data_maps/block/locker_size.json} in the same format as the data map on the other branches
 * ({@code {"values": {"slowlight:locker": {"columns": 9, "rows": 3}}}}). A datapack's copy of the file replaces the
 * shipped one whole (the data map merges entry by entry); a block left out falls back to 13x3 reinforced, 9x3 plain.
 */
@Mod.EventBusSubscriber(modid = Slowlight.MOD_ID)
public final class LockerSizes extends SimpleJsonResourceReloadListener {
    private static final org.slf4j.Logger LOGGER = LogUtils.getLogger();
    private static Map<Block, LockerSize> sizes = Map.of();

    public LockerSizes() {
        super(new Gson(), "data_maps/block");
    }

    @Nullable
    public static LockerSize get(Block block) {
        return sizes.get(block);
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        Map<Block, LockerSize> next = new HashMap<>();
        JsonElement json = files.get(new ResourceLocation(Slowlight.MOD_ID, "locker_size"));
        if (json != null) {
            try {
                JsonObject o = json.getAsJsonObject();
                for (Map.Entry<String, JsonElement> e : GsonHelper.getAsJsonObject(o, "values", new JsonObject()).entrySet()) {
                    Block block = ForgeRegistries.BLOCKS.getValue(new ResourceLocation(e.getKey()));
                    if (block == null) {
                        LOGGER.warn("Skipping locker size for unknown block {}", e.getKey());
                        continue;
                    }
                    JsonObject v = e.getValue().getAsJsonObject();
                    next.put(block, new LockerSize(GsonHelper.getAsInt(v, "columns"), GsonHelper.getAsInt(v, "rows")));
                }
                if (o.has("remove")) {
                    for (JsonElement e : GsonHelper.getAsJsonArray(o, "remove")) {
                        next.remove(ForgeRegistries.BLOCKS.getValue(new ResourceLocation(e.getAsString())));
                    }
                }
            } catch (RuntimeException e) {
                LOGGER.error("Could not read slowlight:locker_size: {}", e.getMessage());
            }
        }
        sizes = Map.copyOf(next);
    }

    @SubscribeEvent
    public static void addListener(AddReloadListenerEvent event) {
        event.addListener(new LockerSizes());
    }
}
