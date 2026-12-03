package com.traverse.orbischarms.api;

import com.hypixel.hytale.component.system.EcsEvent;
import com.traverse.orbischarms.component.CharmInventory;

/**
 * Fired on a player entity when their charm slots change, and once after they join.
 * <p>
 * This is an ECS event, so handle it with an {@code EntityEventSystem<EntityStore, CharmsChangedEvent>} registered
 * through {@code getEntityStoreRegistry().registerSystem(...)} in your plugin's {@code setup()}. Handlers run on the
 * world thread, so they can change the player's components directly.
 * <p>
 * Changes within the same tick are batched into one event, so recompute from {@link #getInventory()} rather than
 * tracking individual slot changes.
 */
public class CharmsChangedEvent extends EcsEvent {

    private final CharmInventory inventory;

    public CharmsChangedEvent(CharmInventory inventory) {
        this.inventory = inventory;
    }

    /**
     * @return the player's charm inventory after the change
     */
    public CharmInventory getInventory() {
        return inventory;
    }
}
