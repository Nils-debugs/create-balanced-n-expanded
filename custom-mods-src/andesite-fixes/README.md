# Andesite Fixes

My fix mod for [Create: Balanced & Expanded](../../README.md), on NeoForge 1.21.1. I made it with AI. MIT License.

## What it does

### Closes bugs

Other mods of the pack have bugs that no release fixes yet: items that duplicate, power for nothing, a server crash, freezes that last seconds. Each fix is one small class in [`mixin`](src/main/java/andesite/fixes/mixin) that says at the top what it changes.

### Keeps things in their age

- Loot, trades and generated buildings hand out nothing that belongs to a later age. An iron ingot in a chest becomes raw iron, a furnace in a village becomes a smoker.
- The buildings of Create: Let The Adventure Begin and Create Missiles stay locked until age 4.

### Helps a server

- An autosave is spread over many ticks instead of stopping the server for a second.
- Staff get a message about items that survival cannot make.
- Players who hold an item enchanted above a level you choose can be banned. This is off by default.
- The game port can hand out a server resource pack, so no web host is needed.

## Settings

`config/andesite_fixes-common.toml`. The file explains every setting.

What becomes what stands in two lists in [`data_maps`](src/main/resources/data/andesite_fixes/data_maps). A file with the same path under `kubejs/data` changes them without a new build.

## After a mod update

A fix writes one line to the log when the game loads the code it changes: `is active in`, or `does not fit the installed version`. In the second case the game runs without that fix, and the bug behind it may be back.

## Build

You need Python 3, JDK 21, and the pack installed in the Modrinth App, because the script compiles against the game files and mods on your PC. It downloads nothing. On Linux and macOS, first set `LAUNCHER_META` to the `meta` folder of the Modrinth App.

```
python build.py "<your instance>/mods"
```

The jar lands in `build/`.
