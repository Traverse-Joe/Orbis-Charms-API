<p align="center">
  <img src=".github/logo.png" alt="Orbis Charms API logo" width="128">
</p>

# Orbis Charms API

Orbis Charms API adds charm slots to Hytale for necklaces, rings, belts and other jewelry, separate from the vanilla inventory. It's a library: other mods add the charms, and Orbis Charms handles the slots, the charm page, saving, stat bonuses and showing charms on the player.

## Features

- **Nine standard slot types:** Head, Necklace, Back, Body, Bracelet, Hands, Ring, Belt, and Charm, which accepts any charm. Slots only appear when a mod uses them, so players never see empty slots.
- **A charm page** that matches the vanilla inventory, with your character, armor, stats and an Equipped Charms panel listing every charm you wear and what it gives you.
- **The Charm Box,** a wooden jewelry box crafted from 5 of any log, opens the charm page. It opens in your hand while the page is up.
- **Charms from JSON alone:** slots, stat bonuses, damage resistance and damage bonuses, effects while worn, and visuals on the player.
- **A Java API** for equip checks, code that runs while a charm is worn, optional durability, change events and custom rendering.

## Installing

Put `OrbisCharmsAPI-0.1.0.jar` in your world's `mods` folder or your server's mods folder. Install it alongside the mods that add charms; on its own it adds the Charm Box but no charm slots.

Built for Hytale server 0.7.7.

## Documentation

See the **[wiki](https://github.com/Traverse-Joe/Orbis-Charms-API/wiki)** for how to make charms and use the API:

- [Getting started](https://github.com/Traverse-Joe/Orbis-Charms-API/wiki/Getting-Started)
- [Creating charms](https://github.com/Traverse-Joe/Orbis-Charms-API/wiki/Creating-Charms)
- [Charm slots](https://github.com/Traverse-Joe/Orbis-Charms-API/wiki/Charm-Slots)
- [Java API](https://github.com/Traverse-Joe/Orbis-Charms-API/wiki/Java-API)
