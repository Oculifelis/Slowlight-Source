package dev.slowlight.item;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.ModList;

/**
 * A feather that came back from the End lighter than it left. Carried, it lets you drift down instead of falling;
 * sneak to drop as usual. With Curios installed it has to be worn in the charm slot instead.
 *
 * <p>1.20.1: Curios hands its inventory back as a LazyOptional rather than an Optional; both are understood.
 */
public class UnfallingFeatherItem extends Item {
    private static Method curiosInventory;
    private static Method findFirstCurio;
    private static boolean curiosTried;

    public UnfallingFeatherItem(Properties properties) {
        super(properties);
    }

    /** Hooked to the game bus from {@link dev.slowlight.SlowlightWays}. */
    public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Player player = event.player;
        if (player.level().isClientSide || player.onGround() || player.isCrouching() || player.isFallFlying()
                || player.getAbilities().flying || player.getDeltaMovement().y > -0.2D) {
            return;
        }
        if (!carries(player)) {
            return;
        }
        MobEffectInstance current = player.getEffect(MobEffects.SLOW_FALLING);
        if (current == null || current.getDuration() < 5) {
            player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 15, 0, true, false, false));
        }
    }

    private static boolean carries(Player player) {
        Item feather = dev.slowlight.SlowlightWays.UNFALLING_FEATHER.get();
        if (ModList.get().isLoaded("curios")) {
            Boolean worn = wornAsCurio(player, feather);
            if (worn != null) {
                return worn;
            }
        }
        Inventory inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (inv.getItem(i).is(feather)) {
                return true;
            }
        }
        return false;
    }

    /** Asks Curios without depending on it; null when its API isn't what we expect, so the inventory counts instead. */
    private static Boolean wornAsCurio(LivingEntity entity, Item item) {
        try {
            if (!curiosTried) {
                curiosTried = true;
                Class<?> api = Class.forName("top.theillusivec4.curios.api.CuriosApi");
                Class<?> handler = Class.forName("top.theillusivec4.curios.api.type.capability.ICuriosItemHandler");
                curiosInventory = api.getMethod("getCuriosInventory", LivingEntity.class);
                findFirstCurio = handler.getMethod("findFirstCurio", Item.class);
            }
            if (curiosInventory == null) {
                return null;
            }
            Object got = curiosInventory.invoke(null, entity);
            Object inv;
            if (got instanceof Optional<?> opt) {
                inv = opt.orElse(null);
            } else if (got instanceof net.minecraftforge.common.util.LazyOptional<?> lazy) {
                inv = lazy.resolve().orElse(null);
            } else {
                return null;
            }
            return inv != null && ((Optional<?>) findFirstCurio.invoke(inv, item)).isPresent();
        } catch (ReflectiveOperationException | ClassCastException | LinkageError e) {
            curiosInventory = null;
            return null;
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, @javax.annotation.Nullable net.minecraft.world.level.Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(ModList.get().isLoaded("curios")
                ? "item.slowlight.unfalling_feather.tip_curios" : "item.slowlight.unfalling_feather.tip")
                .withStyle(ChatFormatting.GRAY));
    }
}
