package com.traverse.orbischarms.system;

import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.dependency.Dependency;
import com.hypixel.hytale.component.dependency.Order;
import com.hypixel.hytale.component.dependency.SystemDependency;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.tick.EntityTickingSystem;
import com.hypixel.hytale.protocol.EquipmentUpdate;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.inventory.InventoryComponent;
import com.hypixel.hytale.server.core.inventory.InventorySystems;
import com.hypixel.hytale.server.core.inventory.InventoryUtils;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.modules.entity.component.ModelComponent;
import com.hypixel.hytale.server.core.modules.entity.player.PlayerSettings;
import com.hypixel.hytale.server.core.modules.entity.tracker.EntityTrackerSystems;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.traverse.orbischarms.api.CharmRender;
import com.traverse.orbischarms.api.OrbisCharms;
import com.traverse.orbischarms.component.CharmInventory;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.WeakHashMap;

public class CharmEquipmentRenderSystem extends EntityTickingSystem<EntityStore> {

    private static final String PLAYER_MODEL = "Player";

    private final Map<CharmInventory, String> sent = new WeakHashMap<>();

    @Override
    public Query<EntityStore> getQuery() {
        return Query.and(OrbisCharms.getComponentType(), Player.getComponentType(),
                EntityTrackerSystems.Visible.getComponentType(),
                InventoryComponent.Armor.getComponentType(), InventoryComponent.Utility.getComponentType());
    }

    @Override
    public Set<Dependency<EntityStore>> getDependencies() {
        return Set.of(new SystemDependency<>(Order.AFTER, InventorySystems.SyncEquipmentSystem.class));
    }

    @Override
    public boolean isParallel(int archetypeChunkSize, int taskCount) {
        return false;
    }

    @Override
    public void tick(float deltaTime, int index, ArchetypeChunk<EntityStore> chunk, Store<EntityStore> store,
                     CommandBuffer<EntityStore> commandBuffer) {
        if (!OrbisCharms.hasRenders())
            return;
        CharmInventory inventory = chunk.getComponent(index, OrbisCharms.getComponentType());
        EntityTrackerSystems.Visible visible = chunk.getComponent(index, EntityTrackerSystems.Visible.getComponentType());
        if (inventory == null || visible == null)
            return;

        List<String> charmItems = new ArrayList<>();
        ModelComponent model = chunk.getComponent(index, ModelComponent.getComponentType());
        boolean morphed = model != null && model.getModel() != null
                && !PLAYER_MODEL.equals(model.getModel().getModelAssetId());
        for (short slot = 0; slot < inventory.getActiveSlotCount() && !morphed; slot++) {
            ItemStack stack = inventory.getContainer().getItemStack(slot);
            if (ItemStack.isEmpty(stack) || inventory.isBroken(slot))
                continue;
            CharmRender render = OrbisCharms.getRender(stack.getItemId());
            if (render == null)
                continue;
            for (String item : render.items()) {
                if (!charmItems.contains(item))
                    charmItems.add(item);
            }
        }

        String previous = sent.get(inventory);
        if (charmItems.isEmpty() && previous == null)
            return;

        Ref<EntityStore> ref = chunk.getReferenceTo(index);
        EquipmentUpdate update = InventoryUtils.createEquipmentUpdate(ref, commandBuffer,
                commandBuffer.getComponent(ref, PlayerSettings.getComponentType()),
                chunk.getComponent(index, InventoryComponent.Armor.getComponentType()),
                chunk.getComponent(index, InventoryComponent.Utility.getComponentType()));
        if (!charmItems.isEmpty()) {
            String[] armorIds = Arrays.copyOf(update.armorIds, update.armorIds.length + charmItems.size());
            for (int i = 0; i < charmItems.size(); i++)
                armorIds[update.armorIds.length + i] = charmItems.get(i);
            update.armorIds = armorIds;
        }

        String signature = Arrays.toString(update.armorIds) + "|" + update.rightHandItemId + "|" + update.leftHandItemId;
        if (charmItems.isEmpty())
            sent.remove(inventory);
        else
            sent.put(inventory, signature);

        Map<Ref<EntityStore>, EntityTrackerSystems.EntityViewer> viewers =
                Objects.equals(signature, previous) ? visible.newlyVisibleTo : visible.visibleTo;
        for (EntityTrackerSystems.EntityViewer viewer : viewers.values())
            viewer.queueUpdate(ref, update);
    }
}
