package com.traverse.orbischarms.system;

import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.tick.EntityTickingSystem;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.traverse.orbischarms.api.CharmContext;
import com.traverse.orbischarms.api.CharmTickHandler;
import com.traverse.orbischarms.api.OrbisCharms;
import com.traverse.orbischarms.component.CharmInventory;

import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class CharmTickSystem extends EntityTickingSystem<EntityStore> {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();

    private final CharmContext context = new CharmContext();
    private final Set<CharmTickHandler> failedHandlers = ConcurrentHashMap.newKeySet();

    @Override
    public Query<EntityStore> getQuery() {
        return OrbisCharms.getComponentType();
    }

    @Override
    public boolean isParallel(int archetypeChunkSize, int taskCount) {
        return false;
    }

    @Override
    public void tick(float deltaTime, int index, ArchetypeChunk<EntityStore> chunk, Store<EntityStore> store,
                     CommandBuffer<EntityStore> commandBuffer) {
        CharmInventory inventory = chunk.getComponent(index, OrbisCharms.getComponentType());
        if (inventory == null)
            return;

        Ref<EntityStore> ref = null;
        for (short slot = 0; slot < inventory.getActiveSlotCount(); slot++) {
            inventory.advanceEquippedTime(slot, deltaTime);
            if (!OrbisCharms.hasTickHandlers())
                continue;

            ItemStack stack = inventory.getContainer().getItemStack(slot);
            if (ItemStack.isEmpty(stack) || inventory.isBroken(slot))
                continue;
            List<CharmTickHandler> handlers = OrbisCharms.getTickHandlers(stack.getItemId());
            if (handlers.isEmpty())
                continue;

            if (ref == null)
                ref = chunk.getReferenceTo(index);
            context.set(ref, store, commandBuffer, inventory, slot, deltaTime);
            for (CharmTickHandler handler : handlers) {
                try {
                    handler.tick(context);
                } catch (RuntimeException e) {
                    if (failedHandlers.add(handler))
                        LOGGER.atWarning().withCause(e).log("Charm tick handler for %s failed", stack.getItemId());
                }
                if (ItemStack.isEmpty(inventory.getContainer().getItemStack(slot)) || inventory.isBroken(slot))
                    break;
            }
        }
    }
}
