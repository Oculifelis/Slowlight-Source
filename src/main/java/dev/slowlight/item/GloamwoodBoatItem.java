package dev.slowlight.item;

import dev.slowlight.SlowlightEntities;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The Gloamwood boat and chest boat. 1.20.1's Boat.Type is a closed enum (NeoForge 1.21.1 extends it), so Gloamwood
 * boats are their own entities (see {@link dev.slowlight.GloamwoodBoat}); this places one the way vanilla's BoatItem
 * places a vanilla boat.
 */
public class GloamwoodBoatItem extends Item {
    private static final Predicate<Entity> ENTITY_PREDICATE = EntitySelector.NO_SPECTATORS.and(Entity::isPickable);
    private final boolean chest;

    public GloamwoodBoatItem(boolean chest, Properties properties) {
        super(properties);
        this.chest = chest;
    }

    public boolean hasChest() {
        return chest;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        HitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.ANY);
        if (hit.getType() == HitResult.Type.MISS) {
            return InteractionResultHolder.pass(stack);
        }
        Vec3 view = player.getViewVector(1.0F);
        List<Entity> near = level.getEntities(player, player.getBoundingBox().expandTowards(view.scale(5.0D)).inflate(1.0D),
                ENTITY_PREDICATE);
        if (!near.isEmpty()) {
            Vec3 eye = player.getEyePosition();
            for (Entity e : near) {
                AABB box = e.getBoundingBox().inflate(e.getPickRadius());
                if (box.contains(eye)) {
                    return InteractionResultHolder.pass(stack);
                }
            }
        }
        if (hit.getType() != HitResult.Type.BLOCK) {
            return InteractionResultHolder.pass(stack);
        }
        Boat boat = create(level, hit.getLocation());
        boat.setYRot(player.getYRot());
        if (!level.noCollision(boat, boat.getBoundingBox())) {
            return InteractionResultHolder.fail(stack);
        }
        if (!level.isClientSide) {
            level.addFreshEntity(boat);
            level.gameEvent(player, GameEvent.ENTITY_PLACE, hit.getLocation());
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
        }
        player.awardStat(Stats.ITEM_USED.get(this));
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    /** A new Gloamwood boat (or chest boat) at {@code at}, not yet in the world. */
    public Boat create(Level level, Vec3 at) {
        Boat boat = chest ? SlowlightEntities.GLOAMWOOD_CHEST_BOAT.get().create(level) : SlowlightEntities.GLOAMWOOD_BOAT.get().create(level);
        boat.setPos(at.x, at.y, at.z);
        boat.xo = at.x;
        boat.yo = at.y;
        boat.zo = at.z;
        return boat;
    }
}
