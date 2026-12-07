package dev.slowlight.block;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.GlobalPos;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * Every pair of Waystones in the world, and everything on its way between them. It lives with the Overworld's data
 * and keeps the Overworld's clock, so a shipment counts down the same whichever dimension its stones are in, and
 * whether or not either end is loaded. Items wait here until the stone they are going to is next loaded.
 */
public class WaystoneNetwork extends SavedData {

    /** A stack, or the stacks a route turned it into, between two stones of a pair. */
    public record Shipment(UUID pair, GlobalPos from, List<ItemStack> items, long arriveAt) {
    }

    private final Map<UUID, List<GlobalPos>> pairs = new HashMap<>();
    private final List<Shipment> shipments = new ArrayList<>();

    public static WaystoneNetwork get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    public static long now(MinecraftServer server) {
        return server.overworld().getGameTime();
    }

    public List<GlobalPos> stones(UUID pair) {
        return pairs.getOrDefault(pair, List.of());
    }

    /** The other stone of this one's pair, if it has been set yet. */
    public Optional<GlobalPos> partner(UUID pair, GlobalPos self) {
        return stones(pair).stream().filter(p -> !p.equals(self)).findFirst();
    }

    public boolean join(UUID pair, GlobalPos stone) {
        List<GlobalPos> list = pairs.computeIfAbsent(pair, k -> new ArrayList<>());
        if (list.contains(stone)) {
            return true;
        }
        if (list.size() >= 2) {
            return false;
        }
        list.add(stone);
        setDirty();
        return true;
    }

    public void leave(UUID pair, GlobalPos stone) {
        List<GlobalPos> list = pairs.get(pair);
        if (list != null && list.remove(stone)) {
            if (list.isEmpty()) {
                pairs.remove(pair);
            }
            setDirty();
        }
    }

    public Optional<Shipment> outgoing(UUID pair, GlobalPos from) {
        return shipments.stream().filter(s -> s.pair.equals(pair) && s.from.equals(from)).findFirst();
    }

    /** The next shipment coming to this stone: anything of its pair that it did not send itself. */
    public Optional<Shipment> incoming(UUID pair, GlobalPos to) {
        return shipments.stream().filter(s -> s.pair.equals(pair) && !s.from.equals(to))
                .min((a, b) -> Long.compare(a.arriveAt, b.arriveAt));
    }

    public void send(Shipment shipment) {
        shipments.add(shipment);
        setDirty();
    }

    /** Takes out everything that has reached this stone by now. */
    public List<ItemStack> collect(UUID pair, GlobalPos to, long now) {
        List<ItemStack> out = new ArrayList<>();
        for (Iterator<Shipment> it = shipments.iterator(); it.hasNext(); ) {
            Shipment s = it.next();
            if (s.pair.equals(pair) && !s.from.equals(to) && s.arriveAt <= now) {
                s.items.forEach(i -> out.add(i.copy()));
                it.remove();
            }
        }
        if (!out.isEmpty()) {
            setDirty();
        }
        return out;
    }

    private record PairEntry(UUID pair, List<GlobalPos> stones) {
        static final Codec<PairEntry> CODEC = RecordCodecBuilder.create(i -> i.group(
                UUIDUtil.CODEC.fieldOf("pair").forGetter(PairEntry::pair),
                GlobalPos.CODEC.listOf().fieldOf("stones").forGetter(PairEntry::stones)
        ).apply(i, PairEntry::new));
    }

    private static final Codec<Shipment> SHIPMENT_CODEC = RecordCodecBuilder.create(i -> i.group(
            UUIDUtil.CODEC.fieldOf("pair").forGetter(Shipment::pair),
            GlobalPos.CODEC.fieldOf("from").forGetter(Shipment::from),
            ItemStack.OPTIONAL_CODEC.listOf().fieldOf("items").forGetter(Shipment::items),
            Codec.LONG.fieldOf("arrive_at").forGetter(Shipment::arriveAt)
    ).apply(i, Shipment::new));

    private static final Codec<WaystoneNetwork> CODEC = RecordCodecBuilder.create(i -> i.group(
            PairEntry.CODEC.listOf().fieldOf("pairs").forGetter(WaystoneNetwork::pairEntries),
            SHIPMENT_CODEC.listOf().fieldOf("shipments").forGetter(n -> n.shipments)
    ).apply(i, WaystoneNetwork::load));

    private List<PairEntry> pairEntries() {
        List<PairEntry> out = new ArrayList<>();
        pairs.forEach((pair, list) -> out.add(new PairEntry(pair, List.copyOf(list))));
        return out;
    }

    private static WaystoneNetwork load(List<PairEntry> pairs, List<Shipment> shipments) {
        WaystoneNetwork net = new WaystoneNetwork();
        for (PairEntry p : pairs) {
            if (!p.stones().isEmpty()) {
                net.pairs.put(p.pair(), new ArrayList<>(p.stones()));
            }
        }
        for (Shipment s : shipments) {
            List<ItemStack> items = new ArrayList<>(s.items());
            items.removeIf(ItemStack::isEmpty);
            net.shipments.add(new Shipment(s.pair(), s.from(), items, s.arriveAt()));
        }
        return net;
    }

    private static final SavedDataType<WaystoneNetwork> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath("slowlight", "waystones"), WaystoneNetwork::new, CODEC);
}
