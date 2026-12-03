package com.traverse.orbischarms.api.asset;

import com.hypixel.hytale.assetstore.AssetExtraInfo;
import com.hypixel.hytale.assetstore.AssetRegistry;
import com.hypixel.hytale.assetstore.codec.AssetBuilderCodec;
import com.hypixel.hytale.assetstore.map.DefaultAssetMap;
import com.hypixel.hytale.assetstore.map.JsonAssetWithMap;
import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.codecs.map.MapCodec;

import java.util.HashMap;
import java.util.Map;

/**
 * Turns on slot types for players, at {@code Server/OrbisCharms/EnabledSlots/<YourMod>.json}.
 * <p>
 * Orbis Charms ships its standard slot types (Head, Necklace, Back, Body, Bracelet, Hands, Ring, Belt, Charm)
 * disabled, so players only see the slots that installed mods actually use. List the slots your mod needs and how
 * many of each:
 * <pre>{@code
 * {
 *   "Slots": { "Necklace": 1, "Ring": 2 }
 * }
 * }</pre>
 * When several mods enable the same slot type, players get the highest count any of them asked for, not the sum.
 * Use a count of 0 to enable a slot type with its own default count. The Java equivalent is
 * {@link com.traverse.orbischarms.api.OrbisCharms#enableSlotType(String, int)}.
 */
public class CharmSlotRequestAsset implements JsonAssetWithMap<String, DefaultAssetMap<String, CharmSlotRequestAsset>> {

    public static final AssetBuilderCodec<String, CharmSlotRequestAsset> CODEC = AssetBuilderCodec.builder(
                    CharmSlotRequestAsset.class, CharmSlotRequestAsset::new, Codec.STRING,
                    (asset, id) -> asset.id = id, asset -> asset.id,
                    (asset, data) -> asset.data = data, asset -> asset.data)
            .appendInherited(new KeyedCodec<>("Slots", new MapCodec<>(Codec.INTEGER, HashMap::new)),
                    (asset, value) -> asset.slots = value, asset -> asset.slots,
                    (asset, parent) -> asset.slots = parent.slots)
            .add()
            .build();

    private static DefaultAssetMap<String, CharmSlotRequestAsset> assetMap;

    protected String id;
    protected AssetExtraInfo.Data data;
    protected Map<String, Integer> slots = Map.of();

    protected CharmSlotRequestAsset() {
    }

    /**
     * @return every slot request loaded from asset packs
     */
    public static DefaultAssetMap<String, CharmSlotRequestAsset> getAssetMap() {
        if (assetMap == null)
            assetMap = (DefaultAssetMap<String, CharmSlotRequestAsset>) AssetRegistry.getAssetStore(CharmSlotRequestAsset.class).getAssetMap();
        return assetMap;
    }

    /**
     * @return the request's id, which is the file name
     */
    @Override
    public String getId() {
        return id;
    }

    /**
     * @return slot ids and how many of each to enable; 0 means the slot type's own default count
     */
    public Map<String, Integer> getSlots() {
        return slots;
    }
}
