package dev.slowlight.client;

import com.mojang.serialization.MapCodec;
import dev.slowlight.SlowlightCrafts;
import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/** A Pressed Flower's two layers, tinted from the flower in it: the petals, and the pollen specks. Named in
 * items/pressed_flower.json as slowlight:pressed_petals and slowlight:pressed_pollen. */
public final class PressedFlowerTint {
    private PressedFlowerTint() {
    }

    private static Item flower(ItemStack stack) {
        Holder<Item> f = stack.get(SlowlightCrafts.PRESSED_FROM.get());
        return f == null ? Items.POPPY : f.value();
    }

    public record Petals() implements ItemTintSource {
        public static final MapCodec<Petals> CODEC = MapCodec.unit(new Petals());

        @Override
        public int calculate(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity owner) {
            return FlowerColours.petalsTint(flower(stack));
        }

        @Override
        public MapCodec<Petals> type() {
            return CODEC;
        }
    }

    public record Pollen() implements ItemTintSource {
        public static final MapCodec<Pollen> CODEC = MapCodec.unit(new Pollen());

        @Override
        public int calculate(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity owner) {
            return FlowerColours.pollenTint(flower(stack));
        }

        @Override
        public MapCodec<Pollen> type() {
            return CODEC;
        }
    }
}
