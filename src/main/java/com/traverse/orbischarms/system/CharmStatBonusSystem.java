package com.traverse.orbischarms.system;

import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.EntityEventSystem;
import com.hypixel.hytale.server.core.asset.type.item.config.ItemArmor;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatMap;
import com.hypixel.hytale.server.core.modules.entitystats.modifier.Modifier;
import com.hypixel.hytale.server.core.modules.entitystats.modifier.StaticModifier;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.traverse.orbischarms.api.CharmsChangedEvent;
import com.traverse.orbischarms.api.OrbisCharms;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;

import java.util.HashMap;
import java.util.Map;

public class CharmStatBonusSystem extends EntityEventSystem<EntityStore, CharmsChangedEvent> {

    private static final String KEY_PREFIX = "OrbisCharms_";

    public CharmStatBonusSystem() {
        super(CharmsChangedEvent.class);
    }

    @Override
    public Query<EntityStore> getQuery() {
        return Query.and(OrbisCharms.getComponentType(), EntityStatMap.getComponentType());
    }

    @Override
    public void handle(int index, ArchetypeChunk<EntityStore> chunk, Store<EntityStore> store,
                       CommandBuffer<EntityStore> commandBuffer, CharmsChangedEvent event) {
        EntityStatMap stats = chunk.getComponent(index, EntityStatMap.getComponentType());
        if (stats == null)
            return;

        Map<Integer, Map<String, StaticModifier>> totals = new HashMap<>();
        for (ItemArmor bonuses : CharmBonuses.active(event.getInventory())) {
            Int2ObjectMap<StaticModifier[]> modifiers = bonuses.getStatModifiers();
            if (modifiers == null)
                continue;
            for (Int2ObjectMap.Entry<StaticModifier[]> entry : modifiers.int2ObjectEntrySet()) {
                if (entry.getValue() == null)
                    continue;
                Map<String, StaticModifier> byKey = totals.computeIfAbsent(entry.getIntKey(), stat -> new HashMap<>());
                for (StaticModifier modifier : entry.getValue()) {
                    String key = key(modifier.getTarget(), modifier.getCalculationType());
                    StaticModifier previous = byKey.get(key);
                    float amount = modifier.getAmount() + (previous == null ? 0 : previous.getAmount());
                    byKey.put(key, new StaticModifier(modifier.getTarget(), modifier.getCalculationType(), amount));
                }
            }
        }

        for (int stat = 0; stat < stats.size(); stat++) {
            Map<String, StaticModifier> wanted = totals.getOrDefault(stat, Map.of());
            for (Modifier.ModifierTarget target : Modifier.ModifierTarget.values()) {
                for (StaticModifier.CalculationType type : StaticModifier.CalculationType.values()) {
                    String key = key(target, type);
                    StaticModifier modifier = wanted.get(key);
                    if (modifier == null) {
                        if (stats.getModifier(stat, key) != null)
                            stats.removeModifier(stat, key);
                    } else if (!modifier.equals(stats.getModifier(stat, key))) {
                        stats.putModifier(stat, key, modifier);
                    }
                }
            }
        }
    }

    private static String key(Modifier.ModifierTarget target, StaticModifier.CalculationType type) {
        return KEY_PREFIX + target + "_" + type;
    }
}
