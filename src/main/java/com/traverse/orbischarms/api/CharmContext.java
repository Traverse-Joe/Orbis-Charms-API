package com.traverse.orbischarms.api;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.traverse.orbischarms.component.CharmInventory;

/**
 * The charm a {@link CharmTickHandler} is being called for, and the player wearing it.
 * <p>
 * Orbis Charms reuses this object between calls, so it's only valid during {@link CharmTickHandler#tick}.
 */
public final class CharmContext {

    private Ref<EntityStore> ref;
    private Store<EntityStore> store;
    private CommandBuffer<EntityStore> commandBuffer;
    private CharmInventory inventory;
    private short slot;
    private float deltaTime;

    /**
     * Used by Orbis Charms to point this context at the next charm. Other mods don't need to call it.
     */
    public void set(Ref<EntityStore> ref, Store<EntityStore> store, CommandBuffer<EntityStore> commandBuffer,
                    CharmInventory inventory, short slot, float deltaTime) {
        this.ref = ref;
        this.store = store;
        this.commandBuffer = commandBuffer;
        this.inventory = inventory;
        this.slot = slot;
        this.deltaTime = deltaTime;
    }

    /**
     * @return the player wearing the charm
     */
    public Ref<EntityStore> getRef() {
        return ref;
    }

    /**
     * @return the entity store the player is in, for reading components
     */
    public Store<EntityStore> getStore() {
        return store;
    }

    /**
     * @return the command buffer for this tick; use it as the {@code ComponentAccessor} when adding effects or
     * changing components, as vanilla systems do
     */
    public CommandBuffer<EntityStore> getCommandBuffer() {
        return commandBuffer;
    }

    /**
     * @return the player's charm inventory
     */
    public CharmInventory getInventory() {
        return inventory;
    }

    /**
     * @return the charm slot this charm is in
     */
    public short getSlot() {
        return slot;
    }

    /**
     * @return the slot type ID of this charm's slot, such as {@code "Ring"}
     */
    public String getSlotType() {
        return inventory.getSlotType(slot);
    }

    /**
     * @return the charm's item stack as it is right now
     */
    public ItemStack getItemStack() {
        return inventory.getContainer().getItemStack(slot);
    }

    /**
     * @return seconds since the previous tick
     */
    public float getDeltaTime() {
        return deltaTime;
    }

    /**
     * @return seconds this charm has been in this slot; resets when a different item is put in the slot
     */
    public float getEquippedTime() {
        return inventory.getEquippedTime(slot);
    }

    /**
     * Returns {@code true} once per {@code seconds} while the charm stays equipped, starting after the first
     * interval. Use it to refresh effects or apply durability damage on a timer instead of every tick.
     *
     * @param seconds the interval, greater than 0
     */
    public boolean every(float seconds) {
        if (seconds <= 0)
            return true;
        float now = getEquippedTime();
        float before = now - deltaTime;
        return (int) (now / seconds) > (int) (Math.max(0, before) / seconds);
    }

    /**
     * Removes durability from this charm. Durability is optional: this does nothing and returns {@code false} if
     * the charm's item has no {@code MaxDurability}. A charm that reaches 0 durability is broken: it stays in its
     * slot but stops ticking and no longer counts as equipped.
     * <p>
     * Each call is an inventory change, which fires a {@link CharmsChangedEvent}, so damage on an interval with
     * {@link #every(float)} rather than every tick.
     *
     * @param amount how much durability to remove
     * @return whether durability was removed
     */
    public boolean damage(double amount) {
        return inventory.damage(slot, amount);
    }

    /**
     * @return whether this charm has durability and has reached 0
     */
    public boolean isBroken() {
        return inventory.isBroken(slot);
    }
}
