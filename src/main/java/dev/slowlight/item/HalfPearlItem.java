package dev.slowlight.item;

import dev.slowlight.SlowlightWays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * The half of a Twin Pearl a Waystone didn't keep. Set it in a second stone to pair the two. It remembers where its
 * twin is, and a stone that is broken gives its half back, pointing at the one still standing.
 *
 * <p>1.20.1: the link is the item's NBT under {@link #LINK} (1.21.1: the slowlight:pearl_link component).
 */
public class HalfPearlItem extends Item {
    /** The NBT key holding a Half Pearl's {@link Link}. */
    public static final String LINK = "PearlLink";

    /** @param twin where the other stone of the pair stands, if one does */
    public record Link(UUID pair, Optional<GlobalPos> twin) {
        public CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putUUID("Pair", pair);
            twin.ifPresent(t -> {
                tag.putString("TwinDim", t.dimension().location().toString());
                tag.put("TwinPos", NbtUtils.writeBlockPos(t.pos()));
            });
            return tag;
        }

        public static @Nullable Link load(@Nullable CompoundTag tag) {
            if (tag == null || !tag.hasUUID("Pair")) {
                return null;
            }
            Optional<GlobalPos> twin = Optional.empty();
            if (tag.contains("TwinDim") && tag.contains("TwinPos")) {
                ResourceLocation dim = ResourceLocation.tryParse(tag.getString("TwinDim"));
                if (dim != null) {
                    BlockPos pos = NbtUtils.readBlockPos(tag.getCompound("TwinPos"));
                    twin = Optional.of(GlobalPos.of(ResourceKey.create(Registries.DIMENSION, dim), pos));
                }
            }
            return new Link(tag.getUUID("Pair"), twin);
        }
    }

    public HalfPearlItem(Properties properties) {
        super(properties);
    }

    public static ItemStack of(UUID pair, Optional<GlobalPos> twin) {
        ItemStack stack = new ItemStack(SlowlightWays.HALF_PEARL.get());
        setLink(stack, new Link(pair, twin));
        return stack;
    }

    /** The link a Half Pearl carries, or null if it has lost it. */
    public static @Nullable Link link(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null || !tag.contains(LINK, CompoundTag.TAG_COMPOUND) ? null : Link.load(tag.getCompound(LINK));
    }

    public static void setLink(ItemStack stack, Link link) {
        stack.getOrCreateTag().put(LINK, link.save());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        Link link = link(stack);
        if (link == null) {
            tooltip.add(Component.translatable("item.slowlight.half_pearl.lost").withStyle(ChatFormatting.GRAY));
        } else if (link.twin().isPresent()) {
            GlobalPos t = link.twin().get();
            tooltip.add(Component.translatable("item.slowlight.half_pearl.twin", t.pos().getX(), t.pos().getY(),
                    t.pos().getZ(), t.dimension().location().getPath()).withStyle(ChatFormatting.GRAY));
        } else {
            tooltip.add(Component.translatable("item.slowlight.half_pearl.alone").withStyle(ChatFormatting.GRAY));
        }
    }
}
