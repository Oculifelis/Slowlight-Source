package dev.slowlight;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.entity.vehicle.ChestBoat;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/**
 * Gloamwood's boats. On 1.21.1 Gloamwood is a new Boat.Type, added by NeoForge's enum extension; 1.20.1's Boat.Type
 * cannot be extended, so here the boat and chest boat are entities of their own that behave as vanilla's and only
 * differ in what they drop and how they are drawn (textures/entity/boat/gloamwood.png, chest_boat/gloamwood.png,
 * on vanilla's oak boat model). A boat that breaks from a fall still drops oak planks and sticks, because vanilla
 * takes those from the Boat.Type.
 */
public final class GloamwoodBoat {
    private GloamwoodBoat() {
    }

    public static class Plain extends Boat {
        public Plain(EntityType<? extends Boat> type, Level level) {
            super(type, level);
        }

        @Override
        public Item getDropItem() {
            return SlowlightItems.GLOAMWOOD_BOAT.get();
        }
    }

    public static class WithChest extends ChestBoat {
        public WithChest(EntityType<? extends Boat> type, Level level) {
            super(type, level);
        }

        @Override
        public Item getDropItem() {
            return SlowlightItems.GLOAMWOOD_CHEST_BOAT.get();
        }
    }
}
