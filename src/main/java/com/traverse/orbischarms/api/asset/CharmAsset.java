package com.traverse.orbischarms.api.asset;

import com.hypixel.hytale.assetstore.AssetExtraInfo;
import com.hypixel.hytale.assetstore.AssetRegistry;
import com.hypixel.hytale.assetstore.codec.AssetBuilderCodec;
import com.hypixel.hytale.assetstore.map.DefaultAssetMap;
import com.hypixel.hytale.assetstore.map.JsonAssetWithMap;
import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.codecs.EnumCodec;
import com.hypixel.hytale.codec.codecs.array.ArrayCodec;
import com.hypixel.hytale.codec.codecs.map.MapCodec;
import com.hypixel.hytale.server.core.asset.type.item.config.ItemArmor;

import java.util.HashMap;
import java.util.Map;

/**
 * A charm defined in an asset pack at {@code Server/OrbisCharms/Charms/<ItemId>.json}.
 * <p>
 * The file name is the id of the item it describes, so any item (including vanilla items and items from other
 * mods) can become a charm without editing its item file. Every field is optional except {@code Slots}, which can
 * also come from the item's {@code CharmSlot} tag. See {@code docs/CHARM_SPEC.md} for the full field list.
 * <pre>{@code
 * {
 *   "Slots": ["Ring"],
 *   "Bonuses": {
 *     "StatModifiers": { "Health": [{ "Amount": 10, "CalculationType": "Additive" }] }
 *   },
 *   "Effects": ["MyMod_Ember_Aura"],
 *   "Render": { "Items": ["MyMod_Ruby_Ring_Worn"] },
 *   "Durability": { "LossPerSecond": 0.1 }
 * }
 * }</pre>
 * {@code Bonuses} uses exactly the same fields and format as an item's {@code Armor} block.
 */
public class CharmAsset implements JsonAssetWithMap<String, DefaultAssetMap<String, CharmAsset>> {

    /**
     * What happens to a charm whose durability reaches 0.
     */
    public enum BreakBehavior {
        /** The broken charm stays in its slot but does nothing until repaired. */
        Stay,
        /** The charm is removed when it breaks. */
        Destroy
    }

    /**
     * The {@code Render} block: how the charm changes the player's look while worn.
     */
    public static class Render {
        public static final BuilderCodec<Render> CODEC = BuilderCodec.builder(Render.class, Render::new)
                .append(new KeyedCodec<>("Items", Codec.STRING_ARRAY), (render, value) -> render.items = value, render -> render.items)
                .add()
                .append(new KeyedCodec<>("Effects", Codec.STRING_ARRAY), (render, value) -> render.effects = value, render -> render.effects)
                .add()
                .append(new KeyedCodec<>("Attachments", new ArrayCodec<>(Attachment.CODEC, Attachment[]::new)),
                        (render, value) -> render.attachments = value, render -> render.attachments)
                .add()
                .build();

        protected String[] items = new String[0];
        protected String[] effects = new String[0];
        protected Attachment[] attachments = new Attachment[0];

        /**
         * @return item ids whose models are drawn on the player like worn gear
         */
        public String[] getItems() {
            return items;
        }

        /**
         * @return entity effect ids applied while the charm is worn
         */
        public String[] getEffects() {
            return effects;
        }

        /**
         * @return model pieces added to morph forms
         */
        public Attachment[] getAttachments() {
            return attachments;
        }
    }

    /**
     * A model piece in {@code Render.Attachments}.
     */
    public static class Attachment {
        public static final BuilderCodec<Attachment> CODEC = BuilderCodec.builder(Attachment.class, Attachment::new)
                .append(new KeyedCodec<>("Model", Codec.STRING), (attachment, value) -> attachment.model = value, attachment -> attachment.model)
                .add()
                .append(new KeyedCodec<>("Texture", Codec.STRING), (attachment, value) -> attachment.texture = value, attachment -> attachment.texture)
                .add()
                .append(new KeyedCodec<>("GradientSet", Codec.STRING), (attachment, value) -> attachment.gradientSet = value, attachment -> attachment.gradientSet)
                .add()
                .append(new KeyedCodec<>("GradientId", Codec.STRING), (attachment, value) -> attachment.gradientId = value, attachment -> attachment.gradientId)
                .add()
                .build();

        protected String model;
        protected String texture;
        protected String gradientSet;
        protected String gradientId;

        public String getModel() {
            return model;
        }

        public String getTexture() {
            return texture;
        }

        public String getGradientSet() {
            return gradientSet;
        }

        public String getGradientId() {
            return gradientId;
        }
    }

    /**
     * The {@code Durability} block. It only applies to items that have a {@code MaxDurability}.
     */
    public static class Durability {
        public static final BuilderCodec<Durability> CODEC = BuilderCodec.builder(Durability.class, Durability::new)
                .append(new KeyedCodec<>("LossPerSecond", Codec.DOUBLE), (durability, value) -> durability.lossPerSecond = value, durability -> durability.lossPerSecond)
                .add()
                .append(new KeyedCodec<>("LossOnHit", Codec.DOUBLE), (durability, value) -> durability.lossOnHit = value, durability -> durability.lossOnHit)
                .add()
                .append(new KeyedCodec<>("LossOnDamageTaken", Codec.DOUBLE), (durability, value) -> durability.lossOnDamageTaken = value, durability -> durability.lossOnDamageTaken)
                .add()
                .append(new KeyedCodec<>("BreakBehavior", new EnumCodec<>(BreakBehavior.class)), (durability, value) -> durability.breakBehavior = value, durability -> durability.breakBehavior)
                .add()
                .build();

        protected double lossPerSecond;
        protected double lossOnHit;
        protected double lossOnDamageTaken;
        protected BreakBehavior breakBehavior = BreakBehavior.Stay;

        public double getLossPerSecond() {
            return lossPerSecond;
        }

        public double getLossOnHit() {
            return lossOnHit;
        }

        public double getLossOnDamageTaken() {
            return lossOnDamageTaken;
        }

        public BreakBehavior getBreakBehavior() {
            return breakBehavior;
        }
    }

    /**
     * The {@code Tick} block: a vanilla interaction run on an interval while the charm is worn.
     */
    public static class Tick {
        public static final BuilderCodec<Tick> CODEC = BuilderCodec.builder(Tick.class, Tick::new)
                .append(new KeyedCodec<>("Interval", Codec.DOUBLE), (tick, value) -> tick.interval = value, tick -> tick.interval)
                .add()
                .append(new KeyedCodec<>("Interaction", Codec.STRING), (tick, value) -> tick.interaction = value, tick -> tick.interaction)
                .add()
                .build();

        protected double interval = 1.0;
        protected String interaction;

        public double getInterval() {
            return interval;
        }

        public String getInteraction() {
            return interaction;
        }
    }

    /**
     * The {@code Sounds} block.
     */
    public static class Sounds {
        public static final BuilderCodec<Sounds> CODEC = BuilderCodec.builder(Sounds.class, Sounds::new)
                .append(new KeyedCodec<>("Equip", Codec.STRING), (sounds, value) -> sounds.equip = value, sounds -> sounds.equip)
                .add()
                .append(new KeyedCodec<>("Unequip", Codec.STRING), (sounds, value) -> sounds.unequip = value, sounds -> sounds.unequip)
                .add()
                .build();

        protected String equip;
        protected String unequip;

        public String getEquip() {
            return equip;
        }

        public String getUnequip() {
            return unequip;
        }
    }

    public static final AssetBuilderCodec<String, CharmAsset> CODEC = AssetBuilderCodec.builder(
                    CharmAsset.class, CharmAsset::new, Codec.STRING,
                    (asset, id) -> asset.id = id, asset -> asset.id,
                    (asset, data) -> asset.data = data, asset -> asset.data)
            .appendInherited(new KeyedCodec<>("Slots", Codec.STRING_ARRAY),
                    (asset, value) -> asset.slots = value, asset -> asset.slots,
                    (asset, parent) -> asset.slots = parent.slots)
            .add()
            .appendInherited(new KeyedCodec<>("Unique", Codec.BOOLEAN),
                    (asset, value) -> asset.unique = value, asset -> asset.unique,
                    (asset, parent) -> asset.unique = parent.unique)
            .add()
            .appendInherited(new KeyedCodec<>("Cursed", Codec.BOOLEAN),
                    (asset, value) -> asset.cursed = value, asset -> asset.cursed,
                    (asset, parent) -> asset.cursed = parent.cursed)
            .add()
            .appendInherited(new KeyedCodec<>("Bonuses", ItemArmor.CODEC),
                    (asset, value) -> asset.bonuses = value, asset -> asset.bonuses,
                    (asset, parent) -> asset.bonuses = parent.bonuses)
            .add()
            .appendInherited(new KeyedCodec<>("Effects", Codec.STRING_ARRAY),
                    (asset, value) -> asset.effects = value, asset -> asset.effects,
                    (asset, parent) -> asset.effects = parent.effects)
            .add()
            .appendInherited(new KeyedCodec<>("Render", Render.CODEC),
                    (asset, value) -> asset.render = value, asset -> asset.render,
                    (asset, parent) -> asset.render = parent.render)
            .add()
            .appendInherited(new KeyedCodec<>("Durability", Durability.CODEC),
                    (asset, value) -> asset.durability = value, asset -> asset.durability,
                    (asset, parent) -> asset.durability = parent.durability)
            .add()
            .appendInherited(new KeyedCodec<>("GrantsSlots", new MapCodec<>(Codec.INTEGER, HashMap::new)),
                    (asset, value) -> asset.grantsSlots = value, asset -> asset.grantsSlots,
                    (asset, parent) -> asset.grantsSlots = parent.grantsSlots)
            .add()
            .appendInherited(new KeyedCodec<>("OnEquip", Codec.STRING),
                    (asset, value) -> asset.onEquip = value, asset -> asset.onEquip,
                    (asset, parent) -> asset.onEquip = parent.onEquip)
            .add()
            .appendInherited(new KeyedCodec<>("OnUnequip", Codec.STRING),
                    (asset, value) -> asset.onUnequip = value, asset -> asset.onUnequip,
                    (asset, parent) -> asset.onUnequip = parent.onUnequip)
            .add()
            .appendInherited(new KeyedCodec<>("Tick", Tick.CODEC),
                    (asset, value) -> asset.tick = value, asset -> asset.tick,
                    (asset, parent) -> asset.tick = parent.tick)
            .add()
            .appendInherited(new KeyedCodec<>("Sounds", Sounds.CODEC),
                    (asset, value) -> asset.sounds = value, asset -> asset.sounds,
                    (asset, parent) -> asset.sounds = parent.sounds)
            .add()
            .appendInherited(new KeyedCodec<>("TooltipLines", Codec.STRING_ARRAY),
                    (asset, value) -> asset.tooltipLines = value, asset -> asset.tooltipLines,
                    (asset, parent) -> asset.tooltipLines = parent.tooltipLines)
            .add()
            .build();

    private static DefaultAssetMap<String, CharmAsset> assetMap;

    protected String id;
    protected AssetExtraInfo.Data data;
    protected String[] slots = new String[0];
    protected boolean unique;
    protected boolean cursed;
    protected ItemArmor bonuses;
    protected String[] effects = new String[0];
    protected Render render;
    protected Durability durability;
    protected Map<String, Integer> grantsSlots = Map.of();
    protected String onEquip;
    protected String onUnequip;
    protected Tick tick;
    protected Sounds sounds;
    protected String[] tooltipLines = new String[0];

    protected CharmAsset() {
    }

    /**
     * @return every charm loaded from asset packs, keyed by item id
     */
    public static DefaultAssetMap<String, CharmAsset> getAssetMap() {
        if (assetMap == null)
            assetMap = (DefaultAssetMap<String, CharmAsset>) AssetRegistry.getAssetStore(CharmAsset.class).getAssetMap();
        return assetMap;
    }

    /**
     * @return the item id this charm describes, which is the file name
     */
    @Override
    public String getId() {
        return id;
    }

    /**
     * @return the slot types this charm fits
     */
    public String[] getSlots() {
        return slots;
    }

    /**
     * @return whether only one of this item can be worn at a time
     */
    public boolean isUnique() {
        return unique;
    }

    /**
     * @return whether the charm can't be taken out once equipped
     */
    public boolean isCursed() {
        return cursed;
    }

    /**
     * @return stat and combat bonuses while worn, decoded exactly like an item's {@code Armor} block, or {@code null}
     */
    public ItemArmor getBonuses() {
        return bonuses;
    }

    /**
     * @return entity effect ids applied while worn
     */
    public String[] getEffects() {
        return effects;
    }

    /**
     * @return the look while worn, or {@code null}
     */
    public Render getRender() {
        return render;
    }

    /**
     * @return durability settings, or {@code null} for no automatic durability loss
     */
    public Durability getDurability() {
        return durability;
    }

    /**
     * @return extra slots granted while worn, by slot id
     */
    public Map<String, Integer> getGrantsSlots() {
        return grantsSlots;
    }

    /**
     * @return a RootInteraction id run when the charm is equipped, or {@code null}
     */
    public String getOnEquip() {
        return onEquip;
    }

    /**
     * @return a RootInteraction id run when the charm is unequipped, or {@code null}
     */
    public String getOnUnequip() {
        return onUnequip;
    }

    /**
     * @return an interaction run on an interval while worn, or {@code null}
     */
    public Tick getTick() {
        return tick;
    }

    /**
     * @return equip and unequip sounds, or {@code null}
     */
    public Sounds getSounds() {
        return sounds;
    }

    /**
     * @return extra translation keys shown in the tooltip
     */
    public String[] getTooltipLines() {
        return tooltipLines;
    }
}
