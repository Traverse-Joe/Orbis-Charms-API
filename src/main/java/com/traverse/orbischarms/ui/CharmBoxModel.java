package com.traverse.orbischarms.ui;

import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.inventory.InventoryComponent;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.inventory.container.ItemContainer;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import java.util.List;
import java.util.Set;

final class CharmBoxModel {

    private static final String CLOSED = "OrbisCharms_Charm_Box";
    private static final String OPEN = "OrbisCharms_Charm_Box_Open";
    private static final String HIDDEN = "OrbisCharms_Charm_Box_Hidden";
    private static final Set<String> ALL_IDS = Set.of(CLOSED, OPEN, HIDDEN);
    private static final List<ComponentType<EntityStore, ? extends InventoryComponent>> HELD = List.of(
            InventoryComponent.Utility.getComponentType(),
            InventoryComponent.Hotbar.getComponentType());
    private static final List<ComponentType<EntityStore, ? extends InventoryComponent>> ALL = List.of(
            InventoryComponent.Utility.getComponentType(),
            InventoryComponent.Hotbar.getComponentType(),
            InventoryComponent.Storage.getComponentType(),
            InventoryComponent.Backpack.getComponentType());

    private CharmBoxModel() {
    }

    static void open(Store<EntityStore> store, Ref<EntityStore> ref, boolean hidden) {
        String target = hidden ? HIDDEN : OPEN;
        swap(store, ref, HELD, Set.of(CLOSED, OPEN, HIDDEN), target);
    }

    static void close(Store<EntityStore> store, Ref<EntityStore> ref) {
        swap(store, ref, ALL, Set.of(OPEN, HIDDEN), CLOSED);
    }

    static boolean isHolding(Store<EntityStore> store, Ref<EntityStore> ref) {
        if (!ref.isValid())
            return false;
        for (ComponentType<EntityStore, ? extends InventoryComponent> type : HELD) {
            InventoryComponent component = store.getComponent(ref, type);
            if (component == null)
                continue;
            ItemContainer container = component.getInventory();
            for (short slot = 0; slot < container.getCapacity(); slot++) {
                ItemStack stack = container.getItemStack(slot);
                if (!ItemStack.isEmpty(stack) && ALL_IDS.contains(stack.getItemId()))
                    return true;
            }
        }
        return false;
    }

    private static void swap(Store<EntityStore> store, Ref<EntityStore> ref,
                             List<ComponentType<EntityStore, ? extends InventoryComponent>> sections,
                             Set<String> from, String to) {
        if (!ref.isValid())
            return;
        for (ComponentType<EntityStore, ? extends InventoryComponent> type : sections) {
            InventoryComponent component = store.getComponent(ref, type);
            if (component == null)
                continue;
            ItemContainer container = component.getInventory();
            for (short slot = 0; slot < container.getCapacity(); slot++) {
                ItemStack stack = container.getItemStack(slot);
                if (ItemStack.isEmpty(stack) || !from.contains(stack.getItemId()) || to.equals(stack.getItemId()))
                    continue;
                container.setItemStackForSlot(slot, new ItemStack(to, stack.getQuantity(), stack.getMetadata()));
            }
        }
    }
}
