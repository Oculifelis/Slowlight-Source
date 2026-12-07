package dev.slowlight.block;

import com.mojang.serialization.Codec;
import dev.slowlight.SlowlightCrafts;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Which flower lies in each quarter of a Pressed Flowers block, in the order they were laid down. */
public class PressedFlowersBlockEntity extends BlockEntity {
    private static final Codec<List<String>> IDS = Codec.STRING.listOf();
    private final List<Holder<Item>> flowers = new ArrayList<>();

    public PressedFlowersBlockEntity(BlockPos pos, BlockState state) {
        super(SlowlightCrafts.PRESSED_FLOWERS_BE.get(), pos, state);
    }

    public List<Holder<Item>> flowers() {
        return Collections.unmodifiableList(flowers);
    }

    /** Lays one more down; false when all four quarters are taken. */
    public boolean add(Holder<Item> flower) {
        if (flowers.size() >= PressedFlowersBlock.MAX) {
            return false;
        }
        flowers.add(flower);
        setChanged();
        if (level != null) {
            BlockState state = getBlockState();
            int light = flowers.stream().mapToInt(f -> PressedFlowersBlock.glow(f.value())).max().orElse(0);
            level.setBlock(worldPosition, state.setValue(PressedFlowersBlock.FLOWERS, Math.max(1, flowers.size()))
                    .setValue(PressedFlowersBlock.LIGHT, light), 3);
            level.sendBlockUpdated(worldPosition, state, getBlockState(), 3);
        }
        return true;
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        List<String> ids = new ArrayList<>();
        flowers.forEach(f -> ids.add(f.unwrapKey().map(k -> k.identifier().toString()).orElse("minecraft:air")));
        output.store("Flowers", IDS, ids);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        flowers.clear();
        for (String s : input.read("Flowers", IDS).orElse(List.of())) {
            Identifier id = Identifier.tryParse(s);
            if (id != null) {
                BuiltInRegistries.ITEM.get(id).ifPresent(flowers::add);
            }
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
