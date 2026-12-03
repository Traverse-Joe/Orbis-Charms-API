package com.traverse.orbischarms.system;

import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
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
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatMap;
import com.hypixel.hytale.server.core.modules.entitystats.modifier.StaticModifier;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.traverse.orbischarms.api.OrbisCharms;
import com.traverse.orbischarms.component.CharmInventory;

import java.util.List;
import java.util.Map;
import java.util.Set;

public class CharmDamageEnhancementSystem extends DamageEventSystem {

    @Override
    public SystemGroup<EntityStore> getGroup() {
        return DamageModule.get().getFilterDamageGroup();
    }

    @Override
    public Set<Dependency<EntityStore>> getDependencies() {
        return Set.of(new SystemDependency<>(Order.BEFORE, DamageSystems.ArmorDamageReduction.class));
    }

    @Override
    public Query<EntityStore> getQuery() {
        return EntityStatMap.getComponentType();
    }

    @Override
    public void handle(int index, ArchetypeChunk<EntityStore> chunk, Store<EntityStore> store,
                       CommandBuffer<EntityStore> commandBuffer, Damage damage) {
        if (!(damage.getSource() instanceof Damage.EntitySource source))
            return;
        Ref<EntityStore> attacker = source.getRef();
        DamageCause cause = damage.getCause();
        if (attacker == null || !attacker.isValid() || cause == null)
            return;
        CharmInventory inventory = commandBuffer.getComponent(attacker, OrbisCharms.getComponentType());
        List<ItemArmor> active = CharmBonuses.active(inventory);
        if (active.isEmpty())
            return;

        List<DamageCause> chain = CharmBonuses.causeChain(cause);
        float additive = 0;
        float multiplier = 0;
        for (ItemArmor bonuses : active) {
            Map<DamageCause, StaticModifier[]> enhancements = bonuses.getDamageEnhancementValues();
            if (enhancements == null)
                continue;
            for (DamageCause link : chain) {
                StaticModifier[] modifiers = enhancements.get(link);
                if (modifiers == null)
                    continue;
                for (StaticModifier modifier : modifiers) {
                    if (modifier.getCalculationType() == StaticModifier.CalculationType.ADDITIVE)
                        additive += modifier.getAmount();
                    else
                        multiplier += modifier.getAmount();
                }
            }
        }
        if (additive == 0 && multiplier == 0)
            return;
        damage.setAmount(Math.max(0, (damage.getAmount() + additive) * (1 + multiplier)));
    }
}
