package dev.slowlight.compat;

import dev.slowlight.Slowlight;
import dev.slowlight.block.PatientKilnBlock;
import dev.slowlight.block.PatientKilnBlockEntity;
// branch rest: Sandglass and Keepsake Urn
import dev.slowlight.block.KeepsakeUrnBlock;
import dev.slowlight.block.KeepsakeUrnBlockEntity;
import dev.slowlight.block.FlowerPressBlock;
import dev.slowlight.block.FlowerPressBlockEntity;
import dev.slowlight.block.WaystoneBlock;
import dev.slowlight.block.WaystoneBlockEntity;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import dev.slowlight.block.SandglassBlock;
import dev.slowlight.block.SandglassBlockEntity;
// end branch rest
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;

/**
 * Shows the kiln's business in the Jade overlay: what it is working on and how long is left.
 *
 * <p>The block entity keeps its timing on the server, and Jade only sees the client copy, so the
 * numbers are sent across as server data rather than read locally. Looking at the lid tells you
 * nothing; this is the honest way to check without opening it.
 */
@WailaPlugin
public class SlowlightJadePlugin implements IWailaPlugin {
    private static final Identifier KILN = Identifier.fromNamespaceAndPath(Slowlight.MOD_ID, "patient_kiln");

    @Override
    public void register(IWailaCommonRegistration registration) {
        registration.registerBlockDataProvider(KilnData.INSTANCE, PatientKilnBlockEntity.class);
        // branch rest
        registration.registerBlockDataProvider(StatusData.SANDGLASS, SandglassBlockEntity.class);
        registration.registerBlockDataProvider(StatusData.URN, KeepsakeUrnBlockEntity.class);
        registration.registerBlockDataProvider(StatusData.PRESS, FlowerPressBlockEntity.class);
        registration.registerBlockDataProvider(StatusData.WAYSTONE, WaystoneBlockEntity.class);
        // end branch rest
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(KilnProvider.INSTANCE, PatientKilnBlock.class);
        // branch rest
        registration.registerBlockComponent(StatusProvider.SANDGLASS, SandglassBlock.class);
        registration.registerBlockComponent(StatusProvider.URN, KeepsakeUrnBlock.class);
        registration.registerBlockComponent(StatusProvider.PRESS, FlowerPressBlock.class);
        registration.registerBlockComponent(StatusProvider.WAYSTONE, WaystoneBlock.class);
        // end branch rest
    }

    // Jade (since 1.21.6) wants the server half and the client half as separate providers sharing one uid.
    public enum KilnData implements IServerDataProvider<BlockAccessor> {
        INSTANCE;

        public void appendServerData(CompoundTag data, BlockAccessor accessor) {
            KilnProvider.INSTANCE.appendServerData(data, accessor);
        }

        @Override
        public Identifier getUid() {
            return KILN;
        }
    }

    public enum StatusData implements IServerDataProvider<BlockAccessor> {
        SANDGLASS(StatusProvider.SANDGLASS),
        URN(StatusProvider.URN),
        PRESS(StatusProvider.PRESS),
        WAYSTONE(StatusProvider.WAYSTONE);

        private final StatusProvider client;

        StatusData(StatusProvider client) {
            this.client = client;
        }

        public void appendServerData(CompoundTag data, BlockAccessor accessor) {
            client.appendServerData(data, accessor);
        }

        @Override
        public Identifier getUid() {
            return client.getUid();
        }
    }

    public enum KilnProvider implements IBlockComponentProvider {
        INSTANCE;

        public void appendServerData(CompoundTag data, BlockAccessor accessor) {
            if (accessor.getBlockEntity() instanceof PatientKilnBlockEntity kiln) {
                data.put("SlowlightStatus", accessor.encodeAsNbt(ComponentSerialization.STREAM_CODEC, kiln.status()));
                ItemStack working = kiln.working();
                if (!working.isEmpty()) {
                    data.putString("SlowlightWorking", working.getHoverName().getString());
                }
            }
        }

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            CompoundTag data = accessor.getServerData();
            if (data.contains("SlowlightWorking")) {
                tooltip.add(Component.translatable("block.slowlight.patient_kiln.jade_working",
                        data.getStringOr("SlowlightWorking", "")));
            }
            Tag status = data.get("SlowlightStatus");
            if (status != null) {
                accessor.decodeFromNbt(ComponentSerialization.STREAM_CODEC, status).ifPresent(tooltip::add);
            }
        }

        @Override
        public Identifier getUid() {
            return KILN;
        }
    }

    // branch rest: the Sandglass and Keepsake Urn keep their days on the server too, so their status line comes across
    // the same way the kiln's does.
    public enum StatusProvider implements IBlockComponentProvider {
        SANDGLASS("sandglass"),
        URN("keepsake_urn"),
        PRESS("flower_press"),
        WAYSTONE("waystone");

        private final Identifier uid;

        StatusProvider(String name) {
            uid = Identifier.fromNamespaceAndPath(Slowlight.MOD_ID, name);
        }

        public void appendServerData(CompoundTag data, BlockAccessor accessor) {
            List<Component> lines = List.of();
            if (accessor.getBlockEntity() instanceof SandglassBlockEntity glass) {
                lines = List.of(glass.status());
            } else if (accessor.getBlockEntity() instanceof KeepsakeUrnBlockEntity urn) {
                lines = List.of(urn.status());
            } else if (accessor.getBlockEntity() instanceof FlowerPressBlockEntity press) {
                lines = List.of(press.status());
            } else if (accessor.getBlockEntity() instanceof WaystoneBlockEntity stone
                    && accessor.getLevel() instanceof ServerLevel server) {
                lines = stone.jadeLines(server);
            }
            for (int i = 0; i < lines.size(); i++) {
                data.put("SlowlightLine" + i, accessor.encodeAsNbt(ComponentSerialization.STREAM_CODEC, lines.get(i)));
            }
        }

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            CompoundTag data = accessor.getServerData();
            for (int i = 0; data.get("SlowlightLine" + i) != null; i++) {
                accessor.decodeFromNbt(ComponentSerialization.STREAM_CODEC, data.get("SlowlightLine" + i)).ifPresent(tooltip::add);
            }
        }

        @Override
        public Identifier getUid() {
            return uid;
        }
    }
    // end branch rest
}
