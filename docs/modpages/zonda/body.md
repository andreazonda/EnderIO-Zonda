# EnderIO Zonda

**An unofficial fork of [Ender IO](https://modrinth.com/mod/enderio) for Minecraft 1.21.1 (NeoForge) that brings back the conduit features of 1.12.2.**

It contains the whole of Ender IO, so install it **instead of** the official mod, not next to it. Worlds and add-ons keep using the same `enderio` ids. Make a backup of your world before switching.

This project is not affiliated with Team EnderIO. Please report problems with this version [here](https://github.com/andreazonda/EnderIO-Zonda/issues), not to the official team.

## What it adds to the official mod

**Conduit upgrades**
- An upgrade slot on the extracting side of item and fluid conduits
- Extract Speed Upgrades (up to 15 per connection) and Downgrades (up to 3)

**Item filters**
- Existing Item Filter: only items that are already in the connected inventory
- Mod Item Filter: everything from the chosen mods
- Power Item Filter: items by their stored energy
- Enchantment and Big Enchantment Item Filter
- Big Soul Filter, and soul filters now work on items that contain a soul
- Sticky mode: matching items are never sent anywhere else
- Matching by tag, the modern version of the old Ore Dictionary mode

**Fluid conduits**
- Round robin and self feed
- Fix: a single target now gets the full advertised speed

**Tools**
- The Yeta Wrench can show one type of conduit and hide the others (sneak and scroll, or press Y)
- The Conduit Probe shows connections, targets, priorities, stored energy and redstone signals

The complete list is in the [changelog](https://github.com/andreazonda/EnderIO-Zonda/blob/1.21.1/CHANGELOG.md).

## Not included
The Inventory Panel, the crafting upgrades for Refined Storage conduits and speed upgrades for the Mekanism conduits.

## Credits
Ender IO is made by CrazyPants, tterrag, HenryLoenwind, MatthiasM, CyanideX, EpicSquid, Rover656, HypherionSA, liliandev, Ferri_Arnus, dphaldes and its contributors. The code is in the public domain. Some sounds are licensed under CC BY 3.0 or CC BY-NC 3.0, see the [sound credits](https://github.com/andreazonda/EnderIO-Zonda/blob/1.21.1/docs/README.md#sound-credits). The icons of the restored features come from Ender IO 1.12.2.

The code that this fork adds to Ender IO was written with substantial help from AI (Claude). This note is about the additions of this fork only.
