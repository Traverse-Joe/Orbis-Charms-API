package com.traverse.orbischarms.api.asset;

import com.hypixel.hytale.assetstore.AssetExtraInfo;
import com.hypixel.hytale.assetstore.AssetRegistry;
import com.hypixel.hytale.assetstore.codec.AssetBuilderCodec;
import com.hypixel.hytale.assetstore.map.DefaultAssetMap;
import com.hypixel.hytale.assetstore.map.JsonAssetWithMap;
import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;

/**
 * A slot type defined in an asset pack at {@code Server/OrbisCharms/SlotTypes/<SlotId>.json}.
 * <p>
 * The file name is the slot id. Example:
 * <pre>{@code
 * {
 *   "Name": "server.mymod.slot.pocket",
 *   "Icon": "MyMod/Slots/Pocket.png",
 *   "Count": 2,
 *   "Order": 90,
 *   "AnyCharm": false
 * }
 * }</pre>
 * Ship a file with the same name as a default slot type to change it. Slot types registered from Java with
 * {@link com.traverse.orbischarms.api.OrbisCharms#registerSlotType} take priority over files.
 * <p>
 * {@code "Enabled": false} defines a slot type without showing it to players until a mod enables it, through
 * {@link CharmSlotRequestAsset} or {@link com.traverse.orbischarms.api.OrbisCharms#enableSlotType(String, int)}.
 * Orbis Charms' own standard slot types ship this way. Slot types you define yourself are enabled by default.
 */
public class CharmSlotTypeAsset implements JsonAssetWithMap<String, DefaultAssetMap<String, CharmSlotTypeAsset>> {

    public static final AssetBuilderCodec<String, CharmSlotTypeAsset> CODEC = AssetBuilderCodec.builder(
                    CharmSlotTypeAsset.class, CharmSlotTypeAsset::new, Codec.STRING,
                    (asset, id) -> asset.id = id, asset -> asset.id,
                    (asset, data) -> asset.data = data, asset -> asset.data)
            .appendInherited(new KeyedCodec<>("Name", Codec.STRING),
                    (asset, value) -> asset.name = value, asset -> asset.name,
                    (asset, parent) -> asset.name = parent.name)
            .add()
            .appendInherited(new KeyedCodec<>("Icon", Codec.STRING),
                    (asset, value) -> asset.icon = value, asset -> asset.icon,
                    (asset, parent) -> asset.icon = parent.icon)
            .add()
            .appendInherited(new KeyedCodec<>("Count", Codec.INTEGER),
                    (asset, value) -> asset.count = value, asset -> asset.count,
                    (asset, parent) -> asset.count = parent.count)
            .add()
            .appendInherited(new KeyedCodec<>("Order", Codec.INTEGER),
                    (asset, value) -> asset.order = value, asset -> asset.order,
                    (asset, parent) -> asset.order = parent.order)
            .add()
            .appendInherited(new KeyedCodec<>("AnyCharm", Codec.BOOLEAN),
                    (asset, value) -> asset.anyCharm = value, asset -> asset.anyCharm,
                    (asset, parent) -> asset.anyCharm = parent.anyCharm)
            .add()
            .appendInherited(new KeyedCodec<>("Enabled", Codec.BOOLEAN),
                    (asset, value) -> asset.enabled = value, asset -> asset.enabled,
                    (asset, parent) -> asset.enabled = parent.enabled)
            .add()
            .build();

    private static DefaultAssetMap<String, CharmSlotTypeAsset> assetMap;

    protected String id;
    protected AssetExtraInfo.Data data;
    protected String name;
    protected String icon;
    protected int count = 1;
    protected int order;
    protected boolean anyCharm;
    protected boolean enabled = true;

    protected CharmSlotTypeAsset() {
    }

    /**
     * @return every slot type loaded from asset packs
     */
    public static DefaultAssetMap<String, CharmSlotTypeAsset> getAssetMap() {
        if (assetMap == null)
            assetMap = (DefaultAssetMap<String, CharmSlotTypeAsset>) AssetRegistry.getAssetStore(CharmSlotTypeAsset.class).getAssetMap();
        return assetMap;
    }

    /**
     * @return the slot id, which is the file name
     */
    @Override
    public String getId() {
        return id;
    }

    /**
     * @return the translation key for the slot's display name, or {@code null}
     */
    public String getName() {
        return name;
    }

    /**
     * @return the icon path relative to {@code Common/UI/Custom/}, or {@code null}
     */
    public String getIcon() {
        return icon;
    }

    /**
     * @return how many slots of this type each player gets; 0 means the slot only appears when a charm grants it
     */
    public int getCount() {
        return count;
    }

    /**
     * @return the position in the charm column, lowest first
     */
    public int getOrder() {
        return order;
    }

    /**
     * @return whether this slot accepts any charm
     */
    public boolean isAnyCharm() {
        return anyCharm;
    }

    /**
     * @return whether players get this slot type without a mod enabling it
     */
    public boolean isEnabled() {
        return enabled;
    }
}
