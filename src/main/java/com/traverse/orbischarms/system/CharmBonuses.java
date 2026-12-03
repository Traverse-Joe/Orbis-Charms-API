package com.traverse.orbischarms.system;

import com.hypixel.hytale.server.core.asset.type.item.config.ItemArmor;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.modules.entity.damage.DamageCause;
import com.traverse.orbischarms.api.OrbisCharms;
import com.traverse.orbischarms.api.asset.CharmAsset;
import com.traverse.orbischarms.component.CharmInventory;

import java.util.ArrayList;
import java.util.List;

final class CharmBonuses {

    private static final int MAX_CAUSE_DEPTH = 8;

    private CharmBonuses() {
    }

    static List<ItemArmor> active(CharmInventory inventory) {
        List<ItemArmor> bonuses = new ArrayList<>();
        if (inventory == null)
            return bonuses;
        for (short slot = 0; slot < inventory.getActiveSlotCount(); slot++) {
            ItemStack stack = inventory.getContainer().getItemStack(slot);
            if (ItemStack.isEmpty(stack) || inventory.isBroken(slot))
                continue;
            CharmAsset charm = OrbisCharms.getCharmAsset(stack.getItemId());
            if (charm != null && charm.getBonuses() != null)
                bonuses.add(charm.getBonuses());
        }
        return bonuses;
    }

    static List<DamageCause> causeChain(DamageCause cause) {
        List<DamageCause> chain = new ArrayList<>();
        DamageCause current = cause;
        while (current != null && chain.size() < MAX_CAUSE_DEPTH && !chain.contains(current)) {
            chain.add(current);
            String parent = current.getInherits();
            current = parent == null ? null : DamageCause.getAssetMap().getAsset(parent);
        }
        return chain;
    }
}
