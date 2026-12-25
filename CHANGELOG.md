# Changelog

All notable changes of **EnderIO Zonda**, an unofficial fork of [Ender IO](https://github.com/Team-EnderIO/EnderIO) for Minecraft 1.21.1 (NeoForge).
Everything that is not listed here is the work of Team EnderIO and works as in the official mod.

## 8.2.15-zonda1 - 2026-12-25

Based on the official 1.21.1 branch, commit [`abb510f27`](https://github.com/Team-EnderIO/EnderIO/commit/abb510f279b4a5077662587ecf68b8f396615fc4).

### Brought back from Ender IO 1.12.2

#### Conduit upgrades
- **Upgrade slot** on the extracting side of item and fluid conduit connections.
- **Extract Speed Upgrade** (up to 15 per connection): each one adds 8 items per second, or 200 mB per tick for fluids.
- **Extract Speed Downgrade** (up to 3 per connection): limits a connection to 1, 2 or 3 items per network tick, or to 25%, 50% or 75% of the fluid speed.

#### Item filters
- **Existing Item Filter**: only lets through items that are already in the connected inventory. It can use the current contents, or a snapshot that can be taken, merged and cleared. Sneak and use it on an inventory to add its contents.
- **Mod Item Filter**: matches every item of the chosen mods.
- **Power Item Filter**: matches items by their stored energy, with a comparison (<, ≤, =, ≥, >) and a percentage.
- **Enchantment Item Filter** and **Big Enchantment Item Filter**: match items by their enchantments.
- **Big Soul Filter**, and soul filters can now also filter items that contain a soul, such as filled Soul Vials.
- **Sticky mode**: items that match a sticky insert filter are never sent anywhere else.
- **Match by tag**: treats equivalent items as the same. This replaces the Ore Dictionary mode of 1.12.2.
- Crafting recipes for all filters. Crafting a filter on its own clears its settings.

#### Fluid conduits
- **Round robin** and **self feed**, as item conduits already have.

#### Tools
- **Yeta Wrench**: shows a single type of conduit and hides all others. Hold sneak and scroll, or press Y.
- **Conduit Probe**: the probe mode works again. It lists the connections of a conduit, where resources go to or come from with their priority and distance, the stored energy and the redstone signals.

### Fixed
- Fluid conduits only reached a fifth of their advertised speed when there was a single target.
- The names of the two Conduit Probe modes were swapped.

### Not brought back
- The Inventory Panel.
- The crafting upgrades for Refined Storage conduits.
- Speed upgrades for the Mekanism conduits.

### Credits
Ender IO is made by CrazyPants, tterrag, HenryLoenwind, MatthiasM, CyanideX, EpicSquid, Rover656, HypherionSA, liliandev, Ferri_Arnus, dphaldes and its contributors.
The icons and textures of the restored features come from the 1.12.2 version of Ender IO.
