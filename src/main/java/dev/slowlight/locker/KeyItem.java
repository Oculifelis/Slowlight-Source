package dev.slowlight.locker;

import dev.slowlight.SlowlightLockers;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * A key. Each new key gets its own number; a Lock crafted with a key takes that number and opens only for keys
 * that carry it. Crafting a key with copper ingots copies it. Sneak-using a key on its locker takes the lock off.
 */
public class KeyItem extends Item {
    public KeyItem(Properties properties) {
        super(properties);
    }

    public static Integer number(ItemStack stack) {
        return stack.get(SlowlightLockers.LOCK_ID.get());
    }

    private static void ensureNumber(ItemStack stack, Level level) {
        if (!level.isClientSide() && !stack.has(SlowlightLockers.LOCK_ID.get())) {
            stack.set(SlowlightLockers.LOCK_ID.get(), 1 + level.getRandom().nextInt(32000));
        }
    }

    /** True when every lock on these lockers fits the key in hand, or none of them is locked. */
    static boolean opens(ItemStack key, List<LockerBlockEntity> pieces) {
        Integer number = key.is(SlowlightLockers.KEY.get()) ? number(key) : null;
        for (LockerBlockEntity be : pieces) {
            if (be.isLocked() && (number == null || !number.equals(number(be.lock())))) {
                return false;
            }
        }
        return true;
    }

    @Override
    public void onCraftedBy(ItemStack stack, Player player) {
        ensureNumber(stack, player.level());
    }

    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity owner, @Nullable EquipmentSlot slot) {
        ensureNumber(stack, level);
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Player player = ctx.getPlayer();
        Level level = ctx.getLevel();
        BlockState state = level.getBlockState(ctx.getClickedPos());
        if (player == null || !player.isSecondaryUseActive() || !(state.getBlock() instanceof LockerBlock)) {
            return InteractionResult.PASS;
        }
        LockerBlockEntity be = LockerBlock.entity(level, state, ctx.getClickedPos());
        if (be == null) {
            return InteractionResult.PASS;
        }
        Integer number = number(ctx.getItemInHand());
        for (LockerBlockEntity piece : LockerBlock.pieces(be)) {
            if (piece.isLocked() && number != null && number.equals(number(piece.lock()))) {
                if (!level.isClientSide()) {
                    player.getInventory().placeItemBackInInventory(piece.takeLock(), net.minecraft.util.Prediction.SERVER_ONLY);
                    level.playSound(null, piece.getBlockPos().above(), SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.BLOCKS, 0.6F, 1.3F);
                }
                return InteractionResult.SUCCESS;
            }
        }
        return InteractionResult.PASS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip,
            TooltipFlag flag) {
        Integer number = number(stack);
        if (number != null) {
            tooltip.accept(Component.translatable("item.slowlight.key.number", number).withStyle(ChatFormatting.GRAY));
        }
    }
}
