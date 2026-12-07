package dev.slowlight.item;

import java.util.List;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.RecordItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * A record. The jukebox does the playing; this only adds one grey line under the title, because
 * a disc that took a week to make has earned a remark.
 */
public class SlowlightDiscItem extends RecordItem {
    public SlowlightDiscItem(int comparator, Supplier<SoundEvent> sound, Properties properties, int lengthTicks) {
        super(comparator, sound, properties, lengthTicks);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.translatable(getDescriptionId() + ".remark").withStyle(ChatFormatting.GRAY));
    }
}
