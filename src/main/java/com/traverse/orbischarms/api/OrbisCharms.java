package com.traverse.orbischarms.api;

import com.hypixel.hytale.component.ComponentAccessor;
import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.server.core.asset.type.item.config.Item;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.traverse.orbischarms.api.asset.CharmAsset;
import com.traverse.orbischarms.api.asset.CharmSlotRequestAsset;
import com.traverse.orbischarms.api.asset.CharmSlotTypeAsset;
import com.traverse.orbischarms.component.CharmInventory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Entry point for mods using Orbis Charms.
 * <p>
 * Add {@code "Traverse:OrbisCharmsAPI": "*"} to the {@code Dependencies} in your {@code manifest.json} so Orbis Charms
 * is set up before your plugin. Then:
 * <ul>
 *     <li>define slot types and charms in asset packs ({@code Server/OrbisCharms/SlotTypes/} and
 *     {@code Server/OrbisCharms/Charms/}), see {@link CharmSlotTypeAsset} and {@link CharmAsset}</li>
 *     <li>or make an item a charm with just a tag: {@code "Tags": { "CharmSlot": ["Necklace"] }}</li>
 *     <li>add slot types with {@link #registerSlotType(String, int)}</li>
 *     <li>read a player's charms with {@link #getInventory(ComponentAccessor, Ref)}</li>
 *     <li>react to changes by handling {@link CharmsChangedEvent}</li>
 * </ul>
 */
public final class OrbisCharms {

    /**
     * The item tag that lists which slot types an item fits, as in {@code "Tags": { "CharmSlot": ["Ring"] }}.
     */
    public static final String SLOT_TAG = "CharmSlot";

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();

    private static final List<CharmSlotType> SLOT_TYPES = new ArrayList<>();
    private static final Map<String, Integer> ENABLED_SLOTS = new HashMap<>();
    private static final Map<String, List<CharmTickHandler>> TICK_HANDLERS = new ConcurrentHashMap<>();
    private static final Map<String, CharmRender> RENDERS = new ConcurrentHashMap<>();
    private static volatile Map<String, CharmRender> assetRenders = Map.of();
    private static volatile Set<String> renderAttachmentKeys = Set.of();
    private static volatile Set<String> renderEffects = Set.of();
    private static ComponentType<EntityStore, CharmInventory> componentType;

    private OrbisCharms() {
    }

    /**
     * Adds a slot type, or changes the slot count of an existing one with the same ID (ignoring case).
     * <p>
     * Call this from your plugin's {@code setup()}. Players get the new layout the next time they join. Items in
     * slots that no longer exist are kept in locked slots the player can only take them out of.
     *
     * @param id    the slot type ID that items list in their {@value #SLOT_TAG} tag
     * @param count how many slots of this type each player gets, at least 1
     */
    public static void registerSlotType(String id, int count) {
        registerSlotType(id, count, null);
    }

    /**
     * Adds a slot type with an icon drawn in its empty slots, or replaces an existing one with the same ID
     * (ignoring case).
     *
     * @param id    the slot type ID that items list in their {@value #SLOT_TAG} tag
     * @param count how many slots of this type each player gets, at least 1
     * @param icon  the icon texture, relative to {@code Common/UI/Custom/} in your mod's assets, such as
     *              {@code "MyMod/Slots/Belt.png"}; {@code null} for no icon
     */
    public static void registerSlotType(String id, int count, String icon) {
        registerSlotType(id, count, icon, false);
    }

    /**
     * Adds a slot type, or replaces an existing one with the same ID (ignoring case).
     *
     * @param id       the slot type ID that items list in their {@value #SLOT_TAG} tag
     * @param count    how many slots of this type each player gets, at least 1
     * @param icon     the icon texture, relative to {@code Common/UI/Custom/} in your mod's assets; {@code null}
     *                 for no icon
     * @param anyCharm {@code true} for a catch-all slot that accepts any charm, like the default {@code Charm} slot
     */
    public static synchronized void registerSlotType(String id, int count, String icon, boolean anyCharm) {
        CharmSlotType type = new CharmSlotType(id, count, icon, anyCharm);
        for (int i = 0; i < SLOT_TYPES.size(); i++) {
            if (SLOT_TYPES.get(i).id().equalsIgnoreCase(id)) {
                SLOT_TYPES.set(i, type);
                return;
            }
        }
        SLOT_TYPES.add(type);
    }

    /**
     * Returns every slot type, in the order their slots appear: slot types from asset packs sorted by their
     * {@code Order}, with Java registrations replacing asset ones of the same id and new ones added after them.
     *
     * @return a snapshot of the slot types
     */
    public static synchronized List<CharmSlotType> getSlotTypes() {
        List<CharmSlotType> merged = new ArrayList<>(assetSlotTypes());
        for (CharmSlotType type : SLOT_TYPES) {
            boolean replaced = false;
            for (int i = 0; i < merged.size(); i++) {
                if (merged.get(i).id().equalsIgnoreCase(type.id())) {
                    merged.set(i, type);
                    replaced = true;
                    break;
                }
            }
            if (!replaced)
                merged.add(type);
        }
        return Collections.unmodifiableList(merged);
    }

    private static List<CharmSlotType> assetSlotTypes() {
        List<CharmSlotTypeAsset> assets;
        try {
            assets = new ArrayList<>(CharmSlotTypeAsset.getAssetMap().getAssetMap().values());
        } catch (RuntimeException e) {
            return List.of();
        }
        assets.sort(Comparator.comparingInt(CharmSlotTypeAsset::getOrder).thenComparing(CharmSlotTypeAsset::getId));
        Map<String, Integer> requested = requestedSlots();
        List<CharmSlotType> types = new ArrayList<>();
        for (CharmSlotTypeAsset asset : assets) {
            Integer count = requested.get(asset.getId().toLowerCase());
            if (count == null && !asset.isEnabled())
                continue;
            int resolved = count == null || count <= 0 ? asset.getCount() : count;
            types.add(new CharmSlotType(asset.getId(), Math.max(0, resolved), asset.getIcon(), asset.isAnyCharm()));
        }
        return types;
    }

    private static Map<String, Integer> requestedSlots() {
        Map<String, Integer> requested = new HashMap<>();
        try {
            for (CharmSlotRequestAsset request : CharmSlotRequestAsset.getAssetMap().getAssetMap().values()) {
                for (Map.Entry<String, Integer> entry : request.getSlots().entrySet())
                    requested.merge(entry.getKey().toLowerCase(), entry.getValue() == null ? 0 : entry.getValue(), Math::max);
            }
        } catch (RuntimeException e) {
            requested.clear();
        }
        for (Map.Entry<String, Integer> entry : ENABLED_SLOTS.entrySet())
            requested.merge(entry.getKey(), entry.getValue(), Math::max);
        return requested;
    }

    /**
     * Turns on a slot type that's defined but disabled, such as one of Orbis Charms' standard slot types, with its
     * own default count. Call this from your plugin's {@code setup()}.
     *
     * @param id the slot type id, such as {@code "Necklace"}
     */
    public static void enableSlotType(String id) {
        enableSlotType(id, 0);
    }

    /**
     * Turns on a slot type that's defined but disabled. When several mods enable the same slot type, players get the
     * highest count any of them asked for, not the sum. The JSON equivalent is
     * {@code Server/OrbisCharms/EnabledSlots/<YourMod>.json}, see {@link CharmSlotRequestAsset}.
     *
     * @param id    the slot type id, such as {@code "Ring"}
     * @param count how many slots of it each player gets; 0 uses the slot type's own default count
     */
    public static synchronized void enableSlotType(String id, int count) {
        ENABLED_SLOTS.merge(id.toLowerCase(), Math.max(0, count), Math::max);
    }

    /**
     * @return the slot type with this ID (ignoring case), or {@code null}
     */
    public static CharmSlotType getSlotType(String id) {
        for (CharmSlotType type : getSlotTypes()) {
            if (type.id().equalsIgnoreCase(id))
                return type;
        }
        return null;
    }

    /**
     * @return the asset-pack definition for this item, from {@code Server/OrbisCharms/Charms/<itemId>.json}, or
     * {@code null}
     */
    public static CharmAsset getCharmAsset(String itemId) {
        if (itemId == null)
            return null;
        try {
            return CharmAsset.getAssetMap().getAsset(itemId);
        } catch (RuntimeException e) {
            return null;
        }
    }

    /**
     * @return whether only one of this item can be worn at a time
     */
    public static boolean isUnique(String itemId) {
        CharmAsset asset = getCharmAsset(itemId);
        return asset != null && asset.isUnique();
    }

    /**
     * The ECS component type for {@link CharmInventory}, for use in queries and {@code getComponent} calls.
     *
     * @throws IllegalStateException if Orbis Charms hasn't finished its setup yet
     */
    public static ComponentType<EntityStore, CharmInventory> getComponentType() {
        if (componentType == null)
            throw new IllegalStateException("Orbis Charms API has not been set up yet");
        return componentType;
    }

    /**
     * Used by Orbis Charms itself during setup. Other mods must not call this.
     */
    public static void setComponentType(ComponentType<EntityStore, CharmInventory> type) {
        if (componentType != null)
            throw new IllegalStateException("Charm inventory component type is already registered");
        componentType = type;
    }

    /**
     * Gets a player's charm inventory. Call it on the world thread, for example inside a system or a player command.
     *
     * @return the charm inventory, or {@code null} if the entity doesn't have one
     */
    public static CharmInventory getInventory(ComponentAccessor<EntityStore> accessor, Ref<EntityStore> ref) {
        return accessor.getComponent(ref, getComponentType());
    }

    /**
     * Checks whether a player has an unbroken charm with this item ID equipped in any slot. Call it on the world
     * thread.
     *
     * @return {@code false} if the player has no charm inventory
     */
    public static boolean isEquipped(ComponentAccessor<EntityStore> accessor, Ref<EntityStore> ref, String itemId) {
        CharmInventory inventory = getInventory(accessor, ref);
        return inventory != null && inventory.isEquipped(itemId);
    }

    /**
     * Calls {@code handler} every game tick for each equipped, unbroken charm with this item ID. Several handlers
     * can be registered for the same item, from any mod. Call this from your plugin's {@code setup()}.
     *
     * @param itemId  the charm's item ID, matched exactly
     * @param handler the code to run each tick
     */
    public static void registerTickHandler(String itemId, CharmTickHandler handler) {
        TICK_HANDLERS.computeIfAbsent(itemId, key -> new CopyOnWriteArrayList<>()).add(handler);
    }

    /**
     * @return the tick handlers registered for this item ID, possibly empty
     */
    public static List<CharmTickHandler> getTickHandlers(String itemId) {
        List<CharmTickHandler> handlers = TICK_HANDLERS.get(itemId);
        return handlers == null ? List.of() : handlers;
    }

    /**
     * @return whether any tick handler is registered at all
     */
    public static boolean hasTickHandlers() {
        return !TICK_HANDLERS.isEmpty();
    }

    /**
     * Sets how a charm changes the player's look while it's equipped and unbroken, replacing any render already
     * registered for that item. Call this from your plugin's {@code setup()}. See {@link CharmRender}.
     *
     * @param itemId the charm's item ID, matched exactly
     * @param render the attachments and effects to apply
     */
    public static synchronized void registerRender(String itemId, CharmRender render) {
        RENDERS.put(itemId, render);
        rebuildRenderIndex();
    }

    /**
     * Used by Orbis Charms whenever charm assets load or reload. Other mods don't need to call it.
     */
    public static synchronized void reloadCharmAssets() {
        Map<String, CharmRender> renders = new HashMap<>();
        try {
            for (CharmAsset asset : CharmAsset.getAssetMap().getAssetMap().values()) {
                CharmRender render = toRender(asset);
                if (render != null)
                    renders.put(asset.getId(), render);
            }
        } catch (RuntimeException e) {
            renders.clear();
        }
        assetRenders = Map.copyOf(renders);
        rebuildRenderIndex();
        LOGGER.atInfo().log("Loaded %d charm definitions and %d slot types from asset packs; %d slot types enabled",
                safeCount(true), safeCount(false), getSlotTypes().size());
    }

    private static int safeCount(boolean charms) {
        try {
            return charms ? CharmAsset.getAssetMap().getAssetMap().size()
                    : CharmSlotTypeAsset.getAssetMap().getAssetMap().size();
        } catch (RuntimeException e) {
            return 0;
        }
    }

    private static CharmRender toRender(CharmAsset asset) {
        CharmRender.Builder builder = CharmRender.builder();
        boolean any = false;
        for (String effect : asset.getEffects()) {
            builder.effect(effect);
            any = true;
        }
        CharmAsset.Render render = asset.getRender();
        if (render != null) {
            for (String item : render.getItems()) {
                builder.item(item);
                any = true;
            }
            for (String effect : render.getEffects()) {
                builder.effect(effect);
                any = true;
            }
            for (CharmAsset.Attachment attachment : render.getAttachments()) {
                if (attachment.getModel() == null || attachment.getTexture() == null)
                    continue;
                builder.attachment(new CharmRender.CharmAttachment(attachment.getModel(), attachment.getTexture(),
                        attachment.getGradientSet(), attachment.getGradientId()));
                any = true;
            }
        }
        return any ? builder.build() : null;
    }

    private static void rebuildRenderIndex() {
        Set<String> keys = new HashSet<>();
        Set<String> effects = new HashSet<>();
        List<CharmRender> all = new ArrayList<>(assetRenders.values());
        all.addAll(RENDERS.values());
        for (CharmRender registered : all) {
            for (CharmRender.CharmAttachment attachment : registered.attachments())
                keys.add(attachmentKey(attachment.model(), attachment.texture()));
            effects.addAll(registered.effects());
        }
        renderAttachmentKeys = Set.copyOf(keys);
        renderEffects = Set.copyOf(effects);
    }

    /**
     * @return the render for this item ID, from Java if one was registered, otherwise from its charm asset, or
     * {@code null}
     */
    public static CharmRender getRender(String itemId) {
        CharmRender render = RENDERS.get(itemId);
        return render != null ? render : assetRenders.get(itemId);
    }

    /**
     * @return whether any render exists at all, from Java or from charm assets
     */
    public static boolean hasRenders() {
        return !RENDERS.isEmpty() || !assetRenders.isEmpty();
    }

    /**
     * @return whether a model piece belongs to a registered charm render; Orbis Charms uses this to tell its own
     * attachments apart from the player's skin
     */
    public static boolean isRenderAttachment(String model, String texture) {
        return renderAttachmentKeys.contains(attachmentKey(model, texture));
    }

    /**
     * @return every effect ID used by a registered charm render
     */
    public static Set<String> getRenderEffects() {
        return renderEffects;
    }

    private static String attachmentKey(String model, String texture) {
        return model + "|" + texture;
    }

    /**
     * @return whether the stack's item lists {@code slotTypeId} in its {@value #SLOT_TAG} tag; {@code false} for
     * empty stacks
     */
    public static boolean fitsSlot(ItemStack stack, String slotTypeId) {
        if (ItemStack.isEmpty(stack))
            return false;
        return fitsSlot(stack.getItem(), slotTypeId);
    }

    /**
     * @return whether the stack's item is a charm, meaning it has a non-empty {@value #SLOT_TAG} tag
     */
    public static boolean isCharm(ItemStack stack) {
        return !ItemStack.isEmpty(stack) && charmSlots(stack.getItem()) != null;
    }

    private static String[] charmSlots(Item item) {
        if (item == null)
            return null;
        Set<String> slots = new LinkedHashSet<>();
        if (item.getData() != null && item.getData().getRawTags() != null) {
            String[] tagged = item.getData().getRawTags().get(SLOT_TAG);
            if (tagged != null)
                slots.addAll(List.of(tagged));
        }
        CharmAsset asset = getCharmAsset(item.getId());
        if (asset != null)
            slots.addAll(List.of(asset.getSlots()));
        return slots.isEmpty() ? null : slots.toArray(String[]::new);
    }

    /**
     * @return whether the stack's item fits at least one registered slot type
     */
    public static boolean fitsAnySlot(ItemStack stack) {
        for (CharmSlotType type : getSlotTypes()) {
            if (fitsSlot(stack, type.id()))
                return true;
        }
        return false;
    }

    /**
     * @return whether the item lists {@code slotTypeId} in its {@value #SLOT_TAG} tag
     */
    public static boolean fitsSlot(Item item, String slotTypeId) {
        String[] slots = charmSlots(item);
        if (slots == null)
            return false;
        CharmSlotType type = getSlotType(slotTypeId);
        if (type != null && type.anyCharm())
            return true;
        for (String slot : slots) {
            if (slot.equalsIgnoreCase(slotTypeId))
                return true;
        }
        return false;
    }
}
