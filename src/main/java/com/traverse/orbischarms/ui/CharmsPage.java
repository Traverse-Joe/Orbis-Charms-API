package com.traverse.orbischarms.ui;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.event.EventRegistration;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.protocol.packets.interface_.CustomPageLifetime;
import com.hypixel.hytale.protocol.packets.interface_.CustomUIEventBindingType;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.protocol.Color;
import com.hypixel.hytale.server.core.asset.type.item.config.ItemQuality;
import com.hypixel.hytale.server.core.modules.entity.damage.DamageCause;
import com.hypixel.hytale.server.core.modules.entity.damage.ResistanceModifier;
import com.hypixel.hytale.server.core.modules.entitystats.asset.EntityStatType;
import com.hypixel.hytale.server.core.modules.entitystats.modifier.StaticModifier;
import com.hypixel.hytale.server.core.modules.i18n.I18nModule;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import com.hypixel.hytale.server.core.asset.type.item.config.Item;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.entity.entities.player.pages.CustomUIPage;
import com.hypixel.hytale.server.core.entity.entities.player.windows.ContainerWindow;
import com.hypixel.hytale.server.core.inventory.ActiveSlotInventoryComponent;
import com.hypixel.hytale.server.core.inventory.InventoryComponent;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.inventory.container.ItemContainer;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatMap;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatValue;
import com.hypixel.hytale.server.core.modules.entitystats.asset.DefaultEntityStatTypes;
import com.hypixel.hytale.server.core.ui.Anchor;
import com.hypixel.hytale.server.core.ui.ItemGridSlot;
import com.hypixel.hytale.server.core.ui.PatchStyle;
import com.hypixel.hytale.server.core.ui.Value;
import com.hypixel.hytale.server.core.ui.builder.EventData;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.ui.builder.UIEventBuilder;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.traverse.orbischarms.api.CharmSlotType;
import com.traverse.orbischarms.api.OrbisCharms;
import com.traverse.orbischarms.api.asset.CharmAsset;
import com.traverse.orbischarms.component.CharmInventory;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

public class CharmsPage extends CustomUIPage {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();
    private static final int TIP_LINES = 10;
    private static final int TIP_WIDTH = 340;
    private static final int TIP_GAP = 10;
    private static final List<String> TIP_STYLES =
            List.of("Default", "Common", "Uncommon", "Rare", "Epic", "Legendary", "Junk", "Technical");
    private static final List<String> ICON_STATS = List.of("Health", "Stamina", "Mana");
    private static final int SLOT_SIZE = 74;
    private static final int SLOT_PITCH = 76;
    private static final int ARMOR_X = 19;
    private static final int CHARM_X = 309;
    private static final int COLUMN_TOP = 279;
    private static final int UTILITY_X = 171;
    private static final int UTILITY_TOP = 641;
    private static final int INVENTORY_X = 467;
    private static final int INVENTORY_COLUMNS = 9;
    private static final int STORAGE_TOP_FROM_BOTTOM = 449;
    private static final int HOTBAR_TOP_FROM_BOTTOM = 129;
    private static final long HOVER_EXIT_DELAY_MS = 50;
    private static final long STATS_POLL_MS = 250;
    private static final ScheduledExecutorService HOVER_TIMER = Executors.newSingleThreadScheduledExecutor(runnable -> {
        Thread thread = new Thread(runnable, "OrbisCharms-Hover");
        thread.setDaemon(true);
        return thread;
    });
    private static final String DOCUMENT = "Pages/OrbisCharms/CharmsPage.ui";
    private static final String ROW_DOCUMENT = "Pages/OrbisCharms/CharmRow.ui";
    private static final int ROW_LINES = 4;
    private static final String HIDE_TOGGLE = "#HideBoxToggle";
    private static final String HIDE_ACTION = "HideCharmBox";
    private static final String VANILLA = "OrbisCharms/Vanilla/";
    private static final String[] ARMOR_ICONS = {
            VANILLA + "ArmorSlotIconHead.png",
            VANILLA + "ArmorSlotIconChest.png",
            VANILLA + "ArmorSlotIconHands.png",
            VANILLA + "ArmorSlotIconLegs.png"
    };
    private static final CustomUIEventBindingType[] SLOT_EVENTS = {
            CustomUIEventBindingType.SlotClicking,
            CustomUIEventBindingType.SlotDoubleClicking,
            CustomUIEventBindingType.Dropped,
            CustomUIEventBindingType.SlotMouseDragCompleted,
            CustomUIEventBindingType.SlotMouseDragExited,
            CustomUIEventBindingType.SlotClickPressWhileDragging,
            CustomUIEventBindingType.SlotClickReleaseWhileDragging,
            CustomUIEventBindingType.SlotMouseEntered,
            CustomUIEventBindingType.SlotMouseExited
    };

    private enum Grid {
        CHARM("#CharmGrid", null),
        ARMOR("#ArmorGrid", InventoryComponent.Armor.getComponentType()),
        UTILITY("#UtilityGrid", InventoryComponent.Utility.getComponentType()),
        STORAGE("#StorageGrid", InventoryComponent.Storage.getComponentType()),
        HOTBAR("#HotbarGrid", InventoryComponent.Hotbar.getComponentType());

        private final String selector;
        private final ComponentType<EntityStore, ? extends InventoryComponent> componentType;

        Grid(String selector, ComponentType<EntityStore, ? extends InventoryComponent> componentType) {
            this.selector = selector;
            this.componentType = componentType;
        }
    }

    private final CharmInventory charms;
    private final ContainerWindow window;
    private final List<EventRegistration<?, ?>> listeners = new ArrayList<>();
    private final AtomicBoolean refreshQueued = new AtomicBoolean();
    private volatile boolean open = true;
    private Grid hoveredGrid;
    private int hoveredSlot = -1;
    private final AtomicInteger hoverVersion = new AtomicInteger();
    private ScheduledFuture<?> statsTask;
    private String lastStats = "";

    public CharmsPage(PlayerRef playerRef, CharmInventory charms) {
        super(playerRef, CustomPageLifetime.CanDismiss);
        this.charms = charms;
        this.window = new ContainerWindow(charms.getContainer());
    }

    public ContainerWindow getWindow() {
        return window;
    }

    public static boolean open(Store<EntityStore> store, Ref<EntityStore> ref) {
        Player player = store.getComponent(ref, Player.getComponentType());
        PlayerRef playerRef = store.getComponent(ref, PlayerRef.getComponentType());
        CharmInventory charms = OrbisCharms.getInventory(store, ref);
        if (player == null || playerRef == null || charms == null)
            return false;
        CharmsPage page = new CharmsPage(playerRef, charms);
        player.getPageManager().openCustomPageWithWindows(ref, store, page, page.getWindow());
        CharmBoxModel.open(store, ref, charms.isHideCharmBox());
        return true;
    }

    @Override
    public void build(Ref<EntityStore> ref, UICommandBuilder commands, UIEventBuilder events, Store<EntityStore> store) {
        commands.append(DOCUMENT);
        commands.set("#NameLabel.Text", playerRef.getUsername());
        commands.set("#CharmGrid.InventorySectionId", window.getId());
        writeSlots(ref, store, commands);
        writeStats(ref, store, commands);
        writeBreakdown(commands);
        writeHideToggle(ref, store, commands);
        events.addEventBinding(CustomUIEventBindingType.ValueChanged, HIDE_TOGGLE + " #CheckBox",
                EventData.of("Action", HIDE_ACTION).append("@Value", HIDE_TOGGLE + " #CheckBox.Value"), false);

        for (Grid grid : Grid.values()) {
            for (CustomUIEventBindingType type : SLOT_EVENTS) {
                events.addEventBinding(type, grid.selector,
                        EventData.of("Action", type.name()).append("Grid", grid.name()), false);
            }
        }

        listen(ref, store);
        window.registerCloseEvent(event -> markClosed());
    }

    private void markClosed() {
        open = false;
        unlisten();
    }

    private boolean isActive(Ref<EntityStore> ref, Store<EntityStore> store) {
        if (!open || !ref.isValid())
            return false;
        Player player = store.getComponent(ref, Player.getComponentType());
        return player != null && player.getPageManager().getCustomPage() == this;
    }

    private void listen(Ref<EntityStore> ref, Store<EntityStore> store) {
        unlisten();
        World world = store.getExternalData().getWorld();
        for (Grid grid : Grid.values()) {
            ItemContainer container = container(ref, store, grid);
            if (container != null)
                listeners.add(container.registerChangeEvent(event -> queueRefresh(ref, store, world)));
        }
        statsTask = HOVER_TIMER.scheduleAtFixedRate(() -> world.execute(() -> pollStats(ref, store)),
                STATS_POLL_MS, STATS_POLL_MS, TimeUnit.MILLISECONDS);
    }

    private void pollStats(Ref<EntityStore> ref, Store<EntityStore> store) {
        if (!open)
            return;
        if (!isActive(ref, store)) {
            markClosed();
            return;
        }
        EntityStatMap stats = store.getComponent(ref, EntityStatMap.getComponentType());
        if (stats == null || statsKey(stats).equals(lastStats))
            return;
        UICommandBuilder commands = new UICommandBuilder();
        writeStats(ref, store, commands);
        sendUpdate(commands);
    }

    private void unlisten() {
        for (EventRegistration<?, ?> listener : listeners)
            listener.unregister();
        listeners.clear();
        if (statsTask != null) {
            statsTask.cancel(false);
            statsTask = null;
        }
    }

    private void queueRefresh(Ref<EntityStore> ref, Store<EntityStore> store, World world) {
        if (!open || !refreshQueued.compareAndSet(false, true))
            return;
        world.execute(() -> {
            refreshQueued.set(false);
            if (!isActive(ref, store)) {
                markClosed();
                return;
            }
            UICommandBuilder commands = new UICommandBuilder();
            writeSlots(ref, store, commands);
            writeStats(ref, store, commands);
            writeInfo(ref, store, commands);
            writeBreakdown(commands);
            writeHideToggle(ref, store, commands);
            sendUpdate(commands);
        });
    }

    private void writeSlots(Ref<EntityStore> ref, Store<EntityStore> store, UICommandBuilder commands) {
        for (Grid grid : Grid.values()) {
            ItemContainer container = container(ref, store, grid);
            if (container == null)
                continue;

            ItemGridSlot[] slots;
            if (grid == Grid.UTILITY) {
                slots = new ItemGridSlot[]{gridSlot(grid, container, utilitySlot(ref, store))};
            } else {
                slots = new ItemGridSlot[container.getCapacity()];
                for (short slot = 0; slot < slots.length; slot++)
                    slots[slot] = gridSlot(grid, container, slot);
            }
            commands.set(grid.selector + ".Slots", slots);
        }
    }

    private ItemGridSlot gridSlot(Grid grid, ItemContainer container, short slot) {
        ItemStack stack = container.getItemStack(slot);
        boolean empty = ItemStack.isEmpty(stack);
        ItemGridSlot gridSlot = empty ? new ItemGridSlot() : new ItemGridSlot(stack);
        gridSlot.setActivatable(true);

        String icon = null;
        if (grid == Grid.ARMOR && slot < ARMOR_ICONS.length) {
            icon = ARMOR_ICONS[slot];
        } else if (grid == Grid.UTILITY) {
            icon = VANILLA + "UtilitySlotIcon.png";
        } else if (grid == Grid.CHARM) {
            CharmSlotType type = OrbisCharms.getSlotType(String.valueOf(charms.getSlotType(slot)));
            if (type != null)
                icon = type.icon();
            if (!charms.isActiveSlot(slot))
                gridSlot.setItemIncompatible(true);
        }
        if (empty && icon != null)
            gridSlot.setIcon(Value.of(new PatchStyle(Value.of(icon))));
        return gridSlot;
    }

    private void writeHideToggle(Ref<EntityStore> ref, Store<EntityStore> store, UICommandBuilder commands) {
        commands.set(HIDE_TOGGLE + ".Visible", CharmBoxModel.isHolding(store, ref));
        commands.set(HIDE_TOGGLE + " #CheckBox.Value", charms.isHideCharmBox());
    }

    private void handleHideToggle(Ref<EntityStore> ref, Store<EntityStore> store, JsonObject data) {
        boolean hide = !charms.isHideCharmBox();
        for (String key : new String[]{"@Value", "Value"}) {
            if (data.has(key) && data.get(key).isJsonPrimitive()) {
                hide = data.get(key).getAsBoolean();
                break;
            }
        }
        charms.setHideCharmBox(hide);
        CharmBoxModel.open(store, ref, hide);
    }

    private void writeStats(Ref<EntityStore> ref, Store<EntityStore> store, UICommandBuilder commands) {
        EntityStatMap stats = store.getComponent(ref, EntityStatMap.getComponentType());
        if (stats == null)
            return;
        lastStats = statsKey(stats);
        commands.set("#StatsHealth.Text", stat(stats.get(DefaultEntityStatTypes.getHealth())));
        commands.set("#StatsStamina.Text", stat(stats.get(DefaultEntityStatTypes.getStamina())));
        commands.set("#StatsMana.Text", stat(stats.get(DefaultEntityStatTypes.getMana())));
        commands.set("#StatsDefense.Text", "-");
    }

    private static String statsKey(EntityStatMap stats) {
        return stat(stats.get(DefaultEntityStatTypes.getHealth())) + "|"
                + stat(stats.get(DefaultEntityStatTypes.getStamina())) + "|"
                + stat(stats.get(DefaultEntityStatTypes.getMana()));
    }

    private static String stat(EntityStatValue value) {
        if (value == null)
            return "-";
        return Math.round(value.get()) + "/" + Math.round(value.getMax());
    }

    private short utilitySlot(Ref<EntityStore> ref, Store<EntityStore> store) {
        InventoryComponent utility = store.getComponent(ref, Grid.UTILITY.componentType);
        if (utility instanceof ActiveSlotInventoryComponent active && active.getActiveSlot() >= 0)
            return active.getActiveSlot();
        return 0;
    }

    private ItemContainer container(Ref<EntityStore> ref, Store<EntityStore> store, Grid grid) {
        if (grid == Grid.CHARM)
            return charms.getContainer();
        InventoryComponent component = store.getComponent(ref, grid.componentType);
        return component == null ? null : component.getInventory();
    }

    private ItemContainer containerForSection(Ref<EntityStore> ref, Store<EntityStore> store, int sectionId) {
        if (sectionId == window.getId())
            return charms.getContainer();
        ComponentType<EntityStore, ? extends InventoryComponent> type = InventoryComponent.getComponentTypeById(sectionId);
        if (type == null)
            return null;
        InventoryComponent component = store.getComponent(ref, type);
        return component == null ? null : component.getInventory();
    }

    private short containerSlot(Ref<EntityStore> ref, Store<EntityStore> store, Grid grid, int displayedSlot) {
        return grid == Grid.UTILITY ? utilitySlot(ref, store) : (short) displayedSlot;
    }

    @Override
    public void onDismiss(Ref<EntityStore> ref, Store<EntityStore> store) {
        markClosed();
        CharmBoxModel.close(store, ref);
    }

    @Override
    public void handleDataEvent(Ref<EntityStore> ref, Store<EntityStore> store, String rawData) {
        LOGGER.atFine().log("Charms page event: %s", rawData);

        JsonObject data;
        Grid grid;
        try {
            data = JsonParser.parseString(rawData).getAsJsonObject();
            if (HIDE_ACTION.equals(string(data, "Action"))) {
                handleHideToggle(ref, store, data);
                return;
            }
            grid = Grid.valueOf(string(data, "Grid"));
        } catch (RuntimeException e) {
            return;
        }

        ItemContainer target = container(ref, store, grid);
        int displayedSlot = integer(data, "SlotIndex");
        if (target == null || displayedSlot < 0)
            return;
        short slot = containerSlot(ref, store, grid, displayedSlot);
        if (slot >= target.getCapacity())
            return;

        String action = string(data, "Action");
        if ("SlotMouseEntered".equals(action)) {
            hoverVersion.incrementAndGet();
            hoveredGrid = grid == Grid.CHARM ? null : grid;
            hoveredSlot = grid == Grid.CHARM ? -1 : displayedSlot;
            sendInfo(ref, store);
        } else if ("SlotMouseExited".equals(action)) {
            int version = hoverVersion.get();
            World world = store.getExternalData().getWorld();
            HOVER_TIMER.schedule(() -> world.execute(() -> {
                if (hoverVersion.get() != version || hoveredGrid == null)
                    return;
                hoveredGrid = null;
                hoveredSlot = -1;
                sendInfo(ref, store);
            }), HOVER_EXIT_DELAY_MS, TimeUnit.MILLISECONDS);
        } else if (data.has("SourceSlotId") && data.has("SourceInventorySectionId")) {
            handleMove(ref, store, data, target, slot);
        } else if ("SlotClicking".equals(action)) {
            handleClick(ref, store, grid, target, slot);
        }
    }

    private void sendInfo(Ref<EntityStore> ref, Store<EntityStore> store) {
        if (!isActive(ref, store))
            return;
        UICommandBuilder commands = new UICommandBuilder();
        writeInfo(ref, store, commands);
        sendUpdate(commands);
    }

    private void writeInfo(Ref<EntityStore> ref, Store<EntityStore> store, UICommandBuilder commands) {
        ItemStack stack = null;
        if (hoveredGrid != null) {
            ItemContainer container = container(ref, store, hoveredGrid);
            short slot = containerSlot(ref, store, hoveredGrid, hoveredSlot);
            if (container != null && slot >= 0 && slot < container.getCapacity())
                stack = container.getItemStack(slot);
        }
        if (ItemStack.isEmpty(stack) || stack.getItem() == null) {
            commands.set("#TipAnchor.Visible", false);
            return;
        }

        Item item = stack.getItem();
        ItemQuality quality = ItemQuality.getAssetMap().getAsset(item.getQualityIndex());
        String qualityColor = quality == null ? null : hex(quality.getTextColor());

        commands.set("#TipAnchor.Visible", true);
        commands.setObject("#TipAnchor.Anchor", tooltipAnchor(hoveredGrid, hoveredSlot));
        String style = tooltipStyle(quality == null ? null : quality.getItemTooltipTexture());
        for (String candidate : TIP_STYLES) {
            commands.set("#TipBg" + candidate + ".Visible", candidate.equals(style));
            commands.set("#TipArrow" + candidate + ".Visible", candidate.equals(style));
        }

        Message name = item.getTranslationMessage();
        commands.set("#TipName.Text", qualityColor == null ? name : name.color(qualityColor));
        if (quality != null && quality.isVisibleQualityLabel() && quality.getLocalizationKey() != null) {
            Message label = Message.translation(quality.getLocalizationKey());
            commands.set("#TipQuality.Text", qualityColor == null ? label : label.color(qualityColor));
        } else {
            commands.set("#TipQuality.Text", "");
        }

        Message slotLine = slotLine(item, stack);
        if (slotLine != null)
            commands.set("#TipType.Text", slotLine);
        else
            commands.set("#TipType.Text", "");

        String descriptionKey = item.getDescriptionTranslationKey();
        boolean hasDescription = hasTranslation(descriptionKey);
        commands.set("#TipDescription.Visible", hasDescription);
        if (hasDescription)
            commands.set("#TipDescriptionText.Text", item.getDescriptionTranslationMessage());

        Map<String, List<String>> iconStats = new LinkedHashMap<>();
        List<Message> lines = new ArrayList<>();
        if (item.getArmor() != null) {
            addStatLines(iconStats, lines, item.getArmor().getStatModifiers());
            addResistanceLines(lines, item.getArmor().getDamageResistanceValues());
        }
        if (item.getUtility() != null)
            addStatLines(iconStats, lines, item.getUtility().getStatModifiers());
        CharmAsset charm = OrbisCharms.getCharmAsset(item.getId());
        if (charm != null) {
            if (charm.getBonuses() != null) {
                addStatLines(iconStats, lines, charm.getBonuses().getStatModifiers());
                addResistanceLines(lines, charm.getBonuses().getDamageResistanceValues());
            }
            for (String key : charm.getTooltipLines())
                lines.add(Message.translation(key));
        }
        for (String stat : ICON_STATS) {
            List<String> values = iconStats.get(stat);
            commands.set("#Tip" + stat + ".Visible", values != null);
            if (values != null)
                commands.set("#Tip" + stat + "Value.Text", String.join(" ", values));
        }
        for (int i = 0; i < TIP_LINES; i++) {
            boolean used = i < lines.size();
            commands.set("#TipLine" + i + ".Visible", used);
            if (used)
                commands.set("#TipLine" + i + ".Text", lines.get(i));
        }
        commands.set("#TipStats.Visible", !iconStats.isEmpty() || !lines.isEmpty());

        boolean durable = CharmInventory.hasDurability(stack);
        commands.set("#TipFooter.Visible", durable);
        if (durable) {
            String durability = Math.round(stack.getDurability()) + "/" + Math.round(stack.getMaxDurability());
            commands.set("#TipDurability.Text", stack.getDurability() <= 0 ? durability + " (Broken)" : durability);
        }
    }

    private void writeBreakdown(UICommandBuilder commands) {
        commands.clear("#BreakdownList");
        ItemContainer container = charms.getContainer();
        int row = 0;
        for (short slot = 0; slot < charms.getActiveSlotCount(); slot++) {
            ItemStack stack = container.getItemStack(slot);
            if (ItemStack.isEmpty(stack) || stack.getItem() == null)
                continue;

            Item item = stack.getItem();
            String selector = "#BreakdownList[" + row + "]";
            commands.append("#BreakdownList", ROW_DOCUMENT);
            commands.set(selector + " #RowIcon.Slots", new ItemGridSlot[]{new ItemGridSlot(stack)});

            ItemQuality quality = ItemQuality.getAssetMap().getAsset(item.getQualityIndex());
            String qualityColor = quality == null ? null : hex(quality.getTextColor());
            Message name = item.getTranslationMessage();
            commands.set(selector + " #RowName.Text", qualityColor == null ? name : name.color(qualityColor));

            String slotText = String.valueOf(charms.getSlotType(slot));
            if (CharmInventory.hasDurability(stack)) {
                slotText += "  -  " + Math.round(stack.getDurability()) + "/" + Math.round(stack.getMaxDurability());
                if (stack.getDurability() <= 0)
                    slotText += " (Broken)";
            }
            commands.set(selector + " #RowSlot.Text", slotText);

            List<Message> lines = charmBonusLines(item);
            for (int i = 0; i < ROW_LINES; i++) {
                String line = selector + " #RowLine" + i;
                boolean overflow = i == ROW_LINES - 1 && lines.size() > ROW_LINES;
                boolean used = i < lines.size();
                commands.set(line + ".Visible", used);
                if (overflow)
                    commands.set(line + ".Text", "+" + (lines.size() - ROW_LINES + 1) + " more");
                else if (used)
                    commands.set(line + ".Text", lines.get(i));
            }
            row++;
        }
        commands.set("#BreakdownEmpty.Visible", row == 0);
    }

    private static List<Message> charmBonusLines(Item item) {
        List<Message> lines = new ArrayList<>();
        CharmAsset charm = OrbisCharms.getCharmAsset(item.getId());
        if (charm == null)
            return lines;
        if (charm.getBonuses() != null) {
            Map<String, List<String>> stats = new LinkedHashMap<>();
            addStatLines(stats, lines, charm.getBonuses().getStatModifiers());
            List<Message> statLines = new ArrayList<>();
            for (Map.Entry<String, List<String>> entry : stats.entrySet()) {
                for (String value : entry.getValue())
                    statLines.add(Message.translation("client.itemTooltip.stats." + entry.getKey()).param("value", value));
            }
            lines.addAll(0, statLines);
            addResistanceLines(lines, charm.getBonuses().getDamageResistanceValues());
        }
        for (String key : charm.getTooltipLines())
            lines.add(Message.translation(key));
        return lines;
    }

    private static Anchor tooltipAnchor(Grid grid, int slot) {
        int left;
        int slotTop = -1;
        int slotTopFromBottom = -1;
        switch (grid) {
            case ARMOR -> {
                left = ARMOR_X;
                slotTop = COLUMN_TOP + slot * SLOT_PITCH;
            }
            case CHARM -> {
                left = CHARM_X;
                slotTop = COLUMN_TOP + slot * SLOT_PITCH;
            }
            case UTILITY -> {
                left = UTILITY_X;
                slotTop = UTILITY_TOP;
            }
            case STORAGE -> {
                left = INVENTORY_X + (slot % INVENTORY_COLUMNS) * SLOT_PITCH;
                slotTopFromBottom = STORAGE_TOP_FROM_BOTTOM - (slot / INVENTORY_COLUMNS) * SLOT_PITCH;
            }
            default -> {
                left = INVENTORY_X + slot * SLOT_PITCH;
                slotTopFromBottom = HOTBAR_TOP_FROM_BOTTOM;
            }
        }

        Anchor anchor = new Anchor();
        anchor.setLeft(Value.of(Math.max(0, left + SLOT_SIZE / 2 - TIP_WIDTH / 2)));
        anchor.setWidth(Value.of(TIP_WIDTH));
        anchor.setTop(Value.of(0));
        if (slotTop >= 0)
            anchor.setHeight(Value.of(slotTop - TIP_GAP));
        else
            anchor.setBottom(Value.of(slotTopFromBottom + TIP_GAP));
        return anchor;
    }

    private static String tooltipStyle(String qualityTexture) {
        if (qualityTexture != null) {
            String name = qualityTexture.substring(qualityTexture.lastIndexOf('/') + 1);
            for (String candidate : TIP_STYLES) {
                if (name.equals("ItemTooltip" + candidate + ".png"))
                    return candidate;
            }
        }
        return "Default";
    }

    private Message slotLine(Item item, ItemStack stack) {
        if (item.getArmor() != null && item.getArmor().getArmorSlot() != null)
            return Message.translation("server.orbischarms.ui.slot." + item.getArmor().getArmorSlot().name());
        List<String> slotTypes = new ArrayList<>();
        for (CharmSlotType type : OrbisCharms.getSlotTypes()) {
            if (OrbisCharms.fitsSlot(stack, type.id()))
                slotTypes.add(type.id());
        }
        if (!slotTypes.isEmpty())
            return Message.translation("server.orbischarms.ui.slot").param("value", String.join(", ", slotTypes));
        if (item.getUtility() != null && item.getUtility().isUsable())
            return Message.translation("client.itemTooltip.utility");
        return null;
    }

    private static void addStatLines(Map<String, List<String>> iconStats, List<Message> lines,
                                     Int2ObjectMap<StaticModifier[]> modifiers) {
        if (modifiers == null)
            return;
        for (Int2ObjectMap.Entry<StaticModifier[]> entry : modifiers.int2ObjectEntrySet()) {
            EntityStatType stat = EntityStatType.getAssetMap().getAsset(entry.getIntKey());
            if (stat == null || entry.getValue() == null)
                continue;
            for (StaticModifier modifier : entry.getValue()) {
                String value = modifier.getCalculationType() == StaticModifier.CalculationType.MULTIPLICATIVE
                        ? signed(modifier.getAmount() * 100) + "%"
                        : signed(modifier.getAmount());
                if (ICON_STATS.contains(stat.getId()))
                    iconStats.computeIfAbsent(stat.getId(), key -> new ArrayList<>()).add(value);
                else
                    lines.add(Message.translation("client.itemTooltip.stats." + stat.getId()).param("value", value));
            }
        }
    }

    private static void addResistanceLines(List<Message> lines, Map<DamageCause, ResistanceModifier[]> resistances) {
        if (resistances == null)
            return;
        for (Map.Entry<DamageCause, ResistanceModifier[]> entry : resistances.entrySet()) {
            if (entry.getKey() == null || entry.getValue() == null)
                continue;
            String key = "client.itemTooltip.damageCauseResistance." + entry.getKey().getId().toLowerCase();
            for (ResistanceModifier modifier : entry.getValue())
                lines.add(Message.translation(key).param("value", signed(modifier.getAmount() * 100) + "%"));
        }
    }

    private boolean hasTranslation(String key) {
        if (key == null)
            return false;
        String language = playerRef.getLanguage() == null ? "en-US" : playerRef.getLanguage();
        I18nModule i18n = I18nModule.get();
        if (i18n.getMessage(language, key) != null)
            return true;
        return key.startsWith("server.") && i18n.getMessage(language, key.substring("server.".length())) != null;
    }

    private static String signed(double value) {
        long rounded = Math.round(value);
        String text = Math.abs(value - rounded) < 0.05 ? Long.toString(rounded) : String.format("%.1f", value);
        return value >= 0 ? "+" + text : text;
    }

    private static String hex(Color color) {
        if (color == null)
            return null;
        return String.format("#%02x%02x%02x", color.red & 0xff, color.green & 0xff, color.blue & 0xff);
    }

    private void handleClick(Ref<EntityStore> ref, Store<EntityStore> store, Grid grid, ItemContainer source, short slot) {
        ItemStack stack = source.getItemStack(slot);
        if (ItemStack.isEmpty(stack))
            return;

        if (grid == Grid.CHARM) {
            ItemContainer inventory = InventoryComponent.getCombined(store, ref,
                    InventoryComponent.Storage.getComponentType(), InventoryComponent.Hotbar.getComponentType());
            source.moveItemStackFromSlot(slot, inventory);
        } else if (OrbisCharms.fitsAnySlot(stack)) {
            if (!source.moveItemStackFromSlot(slot, charms.getContainer()).succeeded())
                playerRef.sendMessage(Message.raw("There's no free charm slot for that."));
        }
    }

    private void handleMove(Ref<EntityStore> ref, Store<EntityStore> store, JsonObject data, ItemContainer target,
                            short targetSlot) {
        int sourceSection = integer(data, "SourceInventorySectionId");
        ItemContainer source = containerForSection(ref, store, sourceSection);
        int sourceSlot = integer(data, "SourceSlotId");
        if (sourceSection == InventoryComponent.UTILITY_SECTION_ID)
            sourceSlot = utilitySlot(ref, store);
        if (source == null || sourceSlot < 0 || sourceSlot >= source.getCapacity())
            return;

        ItemStack moving = source.getItemStack((short) sourceSlot);
        if (ItemStack.isEmpty(moving) || (source == target && sourceSlot == targetSlot))
            return;

        int quantity = integer(data, "ItemStackQuantity");
        int amount = quantity > 0 ? Math.min(quantity, moving.getQuantity()) : moving.getQuantity();
        if (source.moveItemStackFromSlotToSlot((short) sourceSlot, amount, target, targetSlot).succeeded())
            return;

        ItemStack replaced = target.getItemStack(targetSlot);
        if (ItemStack.isEmpty(replaced) || amount != moving.getQuantity())
            return;
        if (!target.setItemStackForSlot(targetSlot, moving).succeeded())
            return;
        if (!source.setItemStackForSlot((short) sourceSlot, replaced).succeeded())
            target.setItemStackForSlot(targetSlot, replaced, false);
    }

    private static String string(JsonObject data, String key) {
        JsonElement element = data.get(key);
        return element == null || element.isJsonNull() ? null : element.getAsString();
    }

    private static int integer(JsonObject data, String key) {
        JsonElement element = data.get(key);
        if (element == null || element.isJsonNull())
            return Integer.MIN_VALUE;
        try {
            return element.getAsInt();
        } catch (RuntimeException e) {
            return Integer.MIN_VALUE;
        }
    }
}
