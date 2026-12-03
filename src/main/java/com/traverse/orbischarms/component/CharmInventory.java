package com.traverse.orbischarms.component;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.component.Component;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.inventory.container.ItemContainer;
import com.hypixel.hytale.server.core.inventory.container.SimpleItemContainer;
import com.hypixel.hytale.server.core.inventory.container.filter.FilterActionType;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.traverse.orbischarms.api.CharmSlotType;
import com.traverse.orbischarms.api.OrbisCharms;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * A player's charm slots, saved with the player.
 * <p>
 * Get one with {@link OrbisCharms#getInventory(com.hypixel.hytale.component.ComponentAccessor,
 * com.hypixel.hytale.component.Ref)} or from {@link com.traverse.orbischarms.api.CharmsChangedEvent#getInventory()}.
 * Slots are numbered across all slot types in registration order. Slots past the active ones are locked leftovers
 * from slot types that were removed, and are ignored by the lookup methods here.
 */
public class CharmInventory implements Component<EntityStore> {

    public static final BuilderCodec<CharmInventory> CODEC = BuilderCodec.builder(CharmInventory.class, CharmInventory::new)
            .append(new KeyedCodec<>("Layout", Codec.STRING_ARRAY),
                    (inventory, layout) -> inventory.layout = layout,
                    inventory -> inventory.layout)
            .add()
            .append(new KeyedCodec<>("Container", SimpleItemContainer.CODEC),
                    (inventory, container) -> inventory.container = container,
                    inventory -> inventory.container)
            .add()
            .append(new KeyedCodec<>("HideCharmBox", Codec.BOOLEAN),
                    (inventory, hide) -> inventory.hideCharmBox = Boolean.TRUE.equals(hide),
                    inventory -> inventory.hideCharmBox)
            .add()
            .build();

    private String[] layout = new String[0];
    private SimpleItemContainer container = new SimpleItemContainer((short) 1);
    private int activeSlotCount;
    private final AtomicBoolean dirty = new AtomicBoolean(true);
    private float[] equippedTime = new float[0];
    private String[] equippedItemIds = new String[0];
    private boolean hideCharmBox;

    public CharmInventory() {
    }

    private CharmInventory(CharmInventory other) {
        this.layout = other.layout.clone();
        this.container = new SimpleItemContainer(other.container);
        this.activeSlotCount = other.activeSlotCount;
        this.equippedTime = other.equippedTime.clone();
        this.equippedItemIds = other.equippedItemIds.clone();
        this.hideCharmBox = other.hideCharmBox;
        attach();
    }

    /**
     * Whether the player chose to hide a held Charm Box while the charms page is open.
     */
    public boolean isHideCharmBox() {
        return hideCharmBox;
    }

    public void setHideCharmBox(boolean hideCharmBox) {
        this.hideCharmBox = hideCharmBox;
    }

    /**
     * Rebuilds the slot layout to match the given slot types. Orbis Charms calls this when a player joins; other mods
     * shouldn't need to.
     */
    public void reconcile(List<CharmSlotType> slotTypes) {
        Map<String, Deque<ItemStack>> itemsByType = new LinkedHashMap<>();
        for (short slot = 0; slot < container.getCapacity() && slot < layout.length; slot++) {
            ItemStack stack = container.getItemStack(slot);
            if (!ItemStack.isEmpty(stack))
                itemsByType.computeIfAbsent(layout[slot].toLowerCase(), key -> new ArrayDeque<>()).add(stack);
        }

        List<String> newLayout = new ArrayList<>();
        List<ItemStack> placed = new ArrayList<>();
        for (CharmSlotType type : slotTypes) {
            Deque<ItemStack> queued = itemsByType.get(type.id().toLowerCase());
            for (int i = 0; i < type.count(); i++) {
                newLayout.add(type.id());
                placed.add(queued == null ? null : queued.poll());
            }
        }
        activeSlotCount = newLayout.size();

        for (Map.Entry<String, Deque<ItemStack>> entry : itemsByType.entrySet()) {
            for (ItemStack leftover : entry.getValue()) {
                newLayout.add(entry.getKey());
                placed.add(leftover);
            }
        }

        SimpleItemContainer rebuilt = new SimpleItemContainer((short) Math.max(1, newLayout.size()));
        for (short slot = 0; slot < placed.size(); slot++) {
            if (placed.get(slot) != null)
                rebuilt.setItemStackForSlot(slot, placed.get(slot));
        }

        layout = newLayout.toArray(String[]::new);
        container = rebuilt;
        equippedTime = new float[rebuilt.getCapacity()];
        equippedItemIds = new String[rebuilt.getCapacity()];
        attach();
        dirty.set(true);
    }

    private void attach() {
        for (short slot = 0; slot < container.getCapacity(); slot++) {
            final short index = slot;
            container.setSlotFilter(FilterActionType.ADD, slot,
                    (action, target, targetSlot, stack) -> isActiveSlot(index) && OrbisCharms.fitsSlot(stack, layout[index])
                            && !blockedByUnique(index, stack));
        }
        container.registerChangeEvent(event -> dirty.set(true));
    }

    /**
     * Used by Orbis Charms to batch changes into one {@link com.traverse.orbischarms.api.CharmsChangedEvent} per tick.
     */
    private boolean blockedByUnique(short slot, ItemStack stack) {
        if (ItemStack.isEmpty(stack) || !OrbisCharms.isUnique(stack.getItemId()))
            return false;
        for (short other = 0; other < activeSlotCount; other++) {
            if (other == slot)
                continue;
            ItemStack worn = container.getItemStack(other);
            if (!ItemStack.isEmpty(worn) && worn.getItemId().equals(stack.getItemId()))
                return true;
        }
        return false;
    }

    public boolean consumeDirty() {
        return dirty.getAndSet(false);
    }

    /**
     * The underlying container, including locked leftover slots. Changes made through it are saved and fire a
     * {@link com.traverse.orbischarms.api.CharmsChangedEvent}. Use it on the world thread only.
     */
    public ItemContainer getContainer() {
        return container;
    }

    /**
     * @return whether the slot belongs to a currently registered slot type, as opposed to a locked leftover slot
     */
    public boolean isActiveSlot(short slot) {
        return slot >= 0 && slot < activeSlotCount;
    }

    /**
     * @return how many slots belong to registered slot types; locked leftover slots come after these
     */
    public int getActiveSlotCount() {
        return activeSlotCount;
    }

    /**
     * @return whether an unbroken charm with this item ID is in any active slot
     */
    public boolean isEquipped(String itemId) {
        return findEquipped(itemId) >= 0;
    }

    /**
     * @return whether an unbroken charm with this item ID is in an active slot of the given slot type
     */
    public boolean isEquipped(String itemId, String slotTypeId) {
        for (short slot : getSlots(slotTypeId)) {
            if (isEquippedIn(slot, itemId))
                return true;
        }
        return false;
    }

    /**
     * @return the first active slot holding an unbroken charm with this item ID, or {@code -1}
     */
    public short findEquipped(String itemId) {
        for (short slot = 0; slot < activeSlotCount; slot++) {
            if (isEquippedIn(slot, itemId))
                return slot;
        }
        return -1;
    }

    private boolean isEquippedIn(short slot, String itemId) {
        ItemStack stack = container.getItemStack(slot);
        return !ItemStack.isEmpty(stack) && stack.getItemId().equals(itemId) && !isBroken(slot);
    }

    /**
     * @return whether the charm in this slot has durability and has reached 0; charms without durability never break
     */
    public boolean isBroken(short slot) {
        ItemStack stack = container.getItemStack(slot);
        return !ItemStack.isEmpty(stack) && hasDurability(stack) && stack.getDurability() <= 0;
    }

    /**
     * Removes durability from the charm in a slot. Durability is optional: this does nothing and returns
     * {@code false} for an empty slot, a locked leftover slot or an item with no {@code MaxDurability}.
     *
     * @param slot   the charm slot
     * @param amount how much durability to remove, greater than 0
     * @return whether durability was removed
     */
    public boolean damage(short slot, double amount) {
        if (amount <= 0 || !isActiveSlot(slot))
            return false;
        ItemStack stack = container.getItemStack(slot);
        if (ItemStack.isEmpty(stack) || !hasDurability(stack) || stack.getDurability() <= 0)
            return false;
        container.setItemStackForSlot(slot, stack.withDurability(Math.max(0, stack.getDurability() - amount)));
        return true;
    }

    /**
     * @return whether the stack's item has durability, meaning it sets a {@code MaxDurability} and isn't unbreakable
     */
    public static boolean hasDurability(ItemStack stack) {
        return !ItemStack.isEmpty(stack) && !stack.isUnbreakable() && stack.getMaxDurability() > 0;
    }

    /**
     * @return seconds the current item has been in this slot
     */
    public float getEquippedTime(short slot) {
        return slot >= 0 && slot < equippedTime.length ? equippedTime[slot] : 0;
    }

    /**
     * Used by Orbis Charms each tick to track how long each charm has been worn. Other mods don't need to call it.
     */
    public void advanceEquippedTime(short slot, float deltaTime) {
        if (slot < 0 || slot >= equippedTime.length)
            return;
        ItemStack stack = container.getItemStack(slot);
        String itemId = ItemStack.isEmpty(stack) ? null : stack.getItemId();
        if (!Objects.equals(itemId, equippedItemIds[slot])) {
            equippedItemIds[slot] = itemId;
            equippedTime[slot] = 0;
            return;
        }
        if (itemId != null)
            equippedTime[slot] += deltaTime;
    }

    /**
     * @return the slot type ID of a slot, or {@code null} if the slot doesn't exist
     */
    public String getSlotType(short slot) {
        return slot >= 0 && slot < layout.length ? layout[slot] : null;
    }

    /**
     * @return the indexes of the active slots of the given type, in order
     */
    public short[] getSlots(String slotTypeId) {
        short[] matches = new short[activeSlotCount];
        int found = 0;
        for (short slot = 0; slot < activeSlotCount; slot++) {
            if (layout[slot].equalsIgnoreCase(slotTypeId))
                matches[found++] = slot;
        }
        return Arrays.copyOf(matches, found);
    }

    /**
     * @return the non-empty stacks in active slots of the given type, for example {@code getEquipped("Ring")}
     */
    public List<ItemStack> getEquipped(String slotTypeId) {
        List<ItemStack> equipped = new ArrayList<>();
        for (short slot : getSlots(slotTypeId)) {
            ItemStack stack = container.getItemStack(slot);
            if (!ItemStack.isEmpty(stack))
                equipped.add(stack);
        }
        return equipped;
    }

    /**
     * @return the non-empty stacks in all active slots
     */
    public List<ItemStack> getAllEquipped() {
        List<ItemStack> equipped = new ArrayList<>();
        for (short slot = 0; slot < activeSlotCount; slot++) {
            ItemStack stack = container.getItemStack(slot);
            if (!ItemStack.isEmpty(stack))
                equipped.add(stack);
        }
        return equipped;
    }

    @Override
    public Component<EntityStore> clone() {
        return new CharmInventory(this);
    }
}
