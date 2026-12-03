package com.traverse.orbischarms.api;

/**
 * Runs every game tick for each equipped charm of the item it was registered for.
 * <p>
 * Register one with {@link OrbisCharms#registerTickHandler(String, CharmTickHandler)} in your plugin's
 * {@code setup()}. Handlers aren't called for broken charms or for charms in locked leftover slots.
 * <pre>{@code
 * OrbisCharms.registerTickHandler("MyMod_Swift_Ring", context -> {
 *     if (context.every(1.0f)) {
 *         // refresh a short speed effect, then wear the ring down by 1 durability
 *         context.damage(1);
 *     }
 * });
 * }</pre>
 * Handlers run on the world thread, one entity at a time. Keep them cheap: they're called for every player
 * wearing the charm, every tick. Use {@link CharmContext#every(float)} to do work on an interval instead.
 */
@FunctionalInterface
public interface CharmTickHandler {

    /**
     * @param context the charm being ticked; only valid during this call, so don't keep a reference to it
     */
    void tick(CharmContext context);
}
