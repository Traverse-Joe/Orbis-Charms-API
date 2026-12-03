package com.traverse.orbischarms.system;

import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.SystemGroup;
import com.hypixel.hytale.component.dependency.Dependency;
import com.hypixel.hytale.component.dependency.Order;
import com.hypixel.hytale.component.dependency.SystemDependency;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.server.core.asset.type.item.config.ItemArmor;
import com.hypixel.hytale.server.core.modules.entity.damage.Damage;
import com.hypixel.hytale.server.core.modules.entity.damage.DamageCause;
import com.hypixel.hytale.server.core.modules.entity.damage.DamageEventSystem;
import com.hypixel.hytale.server.core.modules.entity.damage.DamageModule;
import com.hypixel.hytale.server.core.modules.entity.damage.DamageSystems;
import com.hypixel.hytale.server.core.modules.entity.damage.ResistanceModifier;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.traverse.orbischarms.api.OrbisCharms;
import com.traverse.orbischarms.component.CharmInventory;

import java.util.List;
import java.util.Map;
import java.util.Set;

public class CharmDamageResistanceSystem extends DamageEventSystem {

    @Override
    public SystemGroup<EntityStore> getGroup() {
        return DamageModule.get().getFilterDamageGroup();
    }

    @Override
    public Set<Dependency<EntityStore>> getDependencies() {
        return Set.of(new SystemDependency<>(Order.AFTER, DamageSystems.ArmorDamageReduction.class));
    }

    @Override
    public Query<EntityStore> getQuery() {
        return OrbisCharms.getComponentType();
    }

    @Override
    public void handle(int index, ArchetypeChunk<EntityStore> chunk, Store<EntityStore> store,
                       CommandBuffer<EntityStore> commandBuffer, Damage damage) {
        DamageCause cause = damage.getCause();
        if (cause == null || cause.doesBypassResistances())
            return;
        CharmInventory inventory = chunk.getComponent(index, OrbisCharms.getComponentType());
        List<ItemArmor> active = CharmBonuses.active(inventory);
        if (active.isEmpty())
            return;

        List<DamageCause> chain = CharmBonuses.causeChain(cause);
        float flat = 0;
        float percent = 0;
        for (ItemArmor bonuses : active) {
            Map<DamageCause, ResistanceModifier[]> resistances = bonuses.getDamageResistanceValues();
            if (resistances == null)
                continue;
            for (DamageCause link : chain) {
                ResistanceModifier[] modifiers = resistances.get(link);
                if (modifiers == null)
                    continue;
                for (ResistanceModifier modifier : modifiers) {
                    if (modifier.getCalculationType() == ResistanceModifier.ResistanceCalculationType.FLAT)
                        flat += modifier.getAmount();
                    else
                        percent += modifier.getAmount();
                }
            }
        }
        if (flat == 0 && percent == 0)
            return;
        damage.setAmount(Math.max(0, damage.getAmount() - flat) * Math.max(0, 1 - percent));
    }
}
