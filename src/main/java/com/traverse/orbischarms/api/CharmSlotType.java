package com.traverse.orbischarms.api;

import java.util.Objects;

/**
 * A kind of charm slot and how many of it each player gets, such as {@code Ring} with 2 slots.
 * <p>
 * Register slot types with {@link OrbisCharms#registerSlotType(String, int)}. Items fit a slot type when their
 * {@value OrbisCharms#SLOT_TAG} tag lists its {@link #id()}.
 *
 * @param id       the slot type ID; matching against item tags ignores case
 * @param count    how many slots of this type each player gets; 0 means slots only appear when a charm grants them
 * @param icon     the texture drawn in empty slots of this type, relative to {@code Common/UI/Custom/} in your
 *                 mod's assets, such as {@code "MyMod/Slots/Belt.png"}; {@code null} for no icon
 * @param anyCharm whether slots of this type accept any charm, meaning any item with a
 *                 {@value OrbisCharms#SLOT_TAG} tag, rather than only items that list this type
 */
public record CharmSlotType(String id, int count, String icon, boolean anyCharm) {

    public CharmSlotType {
        Objects.requireNonNull(id, "id");
        if (id.isBlank())
            throw new IllegalArgumentException("Charm slot type id must not be blank");
        if (count < 0)
            throw new IllegalArgumentException("Charm slot type " + id + " can't have a negative count");
    }
}
