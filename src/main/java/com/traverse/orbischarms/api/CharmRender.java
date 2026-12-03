package com.traverse.orbischarms.api;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * How a charm changes the player's look while it's equipped and unbroken.
 * <p>
 * Register a render with {@link OrbisCharms#registerRender(String, CharmRender)}; Orbis Charms applies it when the
 * charm is equipped and removes it when the charm is taken off or breaks.
 * <pre>{@code
 * OrbisCharms.registerRender("MyMod_Crown_Charm", CharmRender.builder()
 *         .item("MyMod_Crown_Charm")
 *         .build());
 *
 * OrbisCharms.registerRender("MyMod_Wolf_Ring", CharmRender.builder()
 *         .effect("MyMod_Wolf_Form")
 *         .build());
 * }</pre>
 * <ul>
 *     <li><b>Items</b> are drawn on the player the way worn gear is, on top of their skin. The item's
 *     {@code Model} and {@code Texture} are used, so build the model in Blockbench with bones named like the
 *     player's bones (a necklace on the chest bone, a crown on the head bone). Usually this is the charm item
 *     itself. Items are hidden while the player is morphed into another model.</li>
 *     <li><b>Attachments</b> are {@code .blockymodel} pieces added to the entity's model. Hytale draws a player's
 *     skin separately from their model, so attachments only show on morph forms (models without a skin), such as a
 *     crown on a wolf form. Paths are relative to {@code Common/} in your mod's assets.</li>
 *     <li><b>Effects</b> are entity effect IDs from {@code Server/Entity/Effects/}. Use one with {@code ModelChange}
 *     to turn the player into another model (such as a wolf), or one with tints, particles or a {@code ModelVFXId}
 *     glow. Give the effect {@code "Infinite": true}; Orbis Charms removes it when the charm comes off. Use effects
 *     dedicated to the charm, since Orbis Charms also removes them if something else applied them.</li>
 * </ul>
 */
public final class CharmRender {

    private final List<String> items;
    private final List<CharmAttachment> attachments;
    private final List<String> effects;

    private CharmRender(List<String> items, List<CharmAttachment> attachments, List<String> effects) {
        this.items = List.copyOf(items);
        this.attachments = List.copyOf(attachments);
        this.effects = List.copyOf(effects);
    }

    public static Builder builder() {
        return new Builder();
    }

    /**
     * @return the item IDs drawn on the player like worn gear
     */
    public List<String> items() {
        return items;
    }

    /**
     * @return the model pieces added to morph forms
     */
    public List<CharmAttachment> attachments() {
        return attachments;
    }

    /**
     * @return the entity effect IDs applied to the player
     */
    public List<String> effects() {
        return effects;
    }

    /**
     * Builds a {@link CharmRender}.
     */
    public static final class Builder {

        private final List<String> items = new ArrayList<>();
        private final List<CharmAttachment> attachments = new ArrayList<>();
        private final List<String> effects = new ArrayList<>();

        private Builder() {
        }

        /**
         * Draws an item's model on the player like worn gear, on top of their skin.
         *
         * @param itemId the item whose {@code Model} and {@code Texture} are drawn, often the charm itself
         */
        public Builder item(String itemId) {
            items.add(Objects.requireNonNull(itemId, "itemId"));
            return this;
        }

        /**
         * Adds a model piece to morph forms. It doesn't show on a normal player; use {@link #item(String)} for that.
         *
         * @param model   the {@code .blockymodel} path relative to {@code Common/}, such as
         *                {@code "Items/Armors/Iron/Head.blockymodel"}
         * @param texture the texture path relative to {@code Common/}
         */
        public Builder attachment(String model, String texture) {
            return attachment(new CharmAttachment(model, texture, null, null));
        }

        /**
         * Adds a model piece, including a gradient set and gradient for tinting.
         */
        public Builder attachment(CharmAttachment attachment) {
            attachments.add(Objects.requireNonNull(attachment, "attachment"));
            return this;
        }

        /**
         * Adds an entity effect applied while the charm is worn.
         *
         * @param effectId the effect's ID, which is its JSON file name under {@code Server/Entity/Effects/}
         */
        public Builder effect(String effectId) {
            effects.add(Objects.requireNonNull(effectId, "effectId"));
            return this;
        }

        public CharmRender build() {
            return new CharmRender(items, attachments, effects);
        }
    }

    /**
     * A model piece added to morph forms.
     *
     * @param model       the {@code .blockymodel} path relative to {@code Common/}
     * @param texture     the texture path relative to {@code Common/}
     * @param gradientSet an optional gradient set for tinting, or {@code null}
     * @param gradientId  an optional gradient from that set, or {@code null}
     */
    public record CharmAttachment(String model, String texture, String gradientSet, String gradientId) {

        public CharmAttachment {
            Objects.requireNonNull(model, "model");
            Objects.requireNonNull(texture, "texture");
        }
    }
}
