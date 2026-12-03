package com.traverse.orbischarms;

import com.hypixel.hytale.assetstore.event.LoadedAssetsEvent;
import com.hypixel.hytale.assetstore.map.DefaultAssetMap;
import com.hypixel.hytale.event.EventRegistry;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.server.core.asset.HytaleAssetStore;
import com.hypixel.hytale.server.core.asset.type.entityeffect.config.EntityEffect;
import com.hypixel.hytale.server.core.asset.type.item.config.Item;
import com.hypixel.hytale.server.core.modules.entity.damage.DamageCause;
import com.hypixel.hytale.server.core.modules.entitystats.asset.EntityStatType;
import com.hypixel.hytale.server.core.modules.interaction.interaction.config.server.OpenCustomUIInteraction;
import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.hypixel.hytale.server.core.plugin.JavaPluginInit;
import com.traverse.orbischarms.api.CharmsChangedEvent;
import com.traverse.orbischarms.api.OrbisCharms;
import com.traverse.orbischarms.api.asset.CharmAsset;
import com.traverse.orbischarms.api.asset.CharmSlotRequestAsset;
import com.traverse.orbischarms.api.asset.CharmSlotTypeAsset;
import com.traverse.orbischarms.command.CharmsCommand;
import com.traverse.orbischarms.component.CharmInventory;
import com.traverse.orbischarms.system.CharmChangeDispatchSystem;
import com.traverse.orbischarms.system.CharmInventorySetupSystem;
import com.traverse.orbischarms.system.CharmEquipmentRenderSystem;
import com.traverse.orbischarms.system.CharmRenderSystem;
import com.traverse.orbischarms.system.CharmTickSystem;
import com.traverse.orbischarms.system.CharmStatBonusSystem;
import com.traverse.orbischarms.system.CharmDamageResistanceSystem;
import com.traverse.orbischarms.system.CharmDamageEnhancementSystem;
import com.traverse.orbischarms.ui.CharmsPage;

import java.util.function.Consumer;

public class OrbisCharmsPlugin extends JavaPlugin {
    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();
    private static final String CHARMS_PAGE_ID = "OrbisCharms_Charms";

    public OrbisCharmsPlugin(JavaPluginInit init) {
        super(init);
    }

    @Override
    protected void setup() {
        getAssetRegistry().register(HytaleAssetStore.builder(CharmSlotTypeAsset.class, new DefaultAssetMap<>())
                .setPath("OrbisCharms/SlotTypes")
                .setCodec(CharmSlotTypeAsset.CODEC)
                .setKeyFunction(CharmSlotTypeAsset::getId)
                .build());
        getAssetRegistry().register(HytaleAssetStore.builder(CharmSlotRequestAsset.class, new DefaultAssetMap<>())
                .setPath("OrbisCharms/EnabledSlots")
                .setCodec(CharmSlotRequestAsset.CODEC)
                .setKeyFunction(CharmSlotRequestAsset::getId)
                .build());
        getAssetRegistry().register(HytaleAssetStore.builder(CharmAsset.class, new DefaultAssetMap<>())
                .setPath("OrbisCharms/Charms")
                .setCodec(CharmAsset.CODEC)
                .setKeyFunction(CharmAsset::getId)
                .loadsAfter(Item.class, EntityStatType.class, DamageCause.class, EntityEffect.class,
                        CharmSlotTypeAsset.class, CharmSlotRequestAsset.class)
                .build());
        listenForCharmAssets();

        OrbisCharms.setComponentType(getEntityStoreRegistry()
                .registerComponent(CharmInventory.class, "OrbisCharms_Inventory", CharmInventory.CODEC));
        getEntityStoreRegistry().registerEntityEventType(CharmsChangedEvent.class);

        getEntityStoreRegistry().registerSystem(new CharmInventorySetupSystem());
        getEntityStoreRegistry().registerSystem(new CharmChangeDispatchSystem());
        getEntityStoreRegistry().registerSystem(new CharmTickSystem());
        getEntityStoreRegistry().registerSystem(new CharmRenderSystem());
        getEntityStoreRegistry().registerSystem(new CharmEquipmentRenderSystem());
        getEntityStoreRegistry().registerSystem(new CharmStatBonusSystem());
        getEntityStoreRegistry().registerSystem(new CharmDamageResistanceSystem());
        getEntityStoreRegistry().registerSystem(new CharmDamageEnhancementSystem());

        getCommandRegistry().registerCommand(new CharmsCommand());
        OpenCustomUIInteraction.registerCustomPageSupplier(this, CharmsPage.class, CHARMS_PAGE_ID,
                (ref, accessor, playerRef, context) -> {
                    ref.getStore().getExternalData().getWorld().execute(() -> {
                        if (ref.isValid())
                            CharmsPage.open(ref.getStore(), ref);
                    });
                    return null;
                });

        LOGGER.atInfo().log("Orbis Charms API %s ready", getManifest().getVersion().toString());
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private void listenForCharmAssets() {
        EventRegistry events = getEventRegistry();
        events.register((Class) LoadedAssetsEvent.class, (Object) CharmAsset.class,
                (Consumer) event -> OrbisCharms.reloadCharmAssets());
    }
}
