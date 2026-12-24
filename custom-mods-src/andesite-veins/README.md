# Andesite Veins

My ore mod for [Create: Balanced & Expanded](../../README.md), on NeoForge 1.21.1. Client and server both need it. I made it with AI. MIT License.

The idea of big, rare veins comes from TerraFirmaCraft and TerraFirmaGreg. No code was taken from either.

## What it does

### Ore veins

- A vein holds anything from a few dozen to many thousand ores. The bigger, the rarer and the deeper.
- Big veins can mix two or three ores that belong together. Some biomes make some ores more common.
- Everything follows from the world seed, so nothing is saved and the same seed always gives the same veins.
- No ore is left open to air or water. You find a vein by looking for it, not by walking past it.

### Flowers

Some shallow veins have a small bed of flowers above them. The kind of flower tells you the ore. In deserts it is a patch of dead bushes.

### Prospector's picks

Seven picks, from stone to netherite. A right click reads the ground ahead, and better picks read further and tell more.

## Data format

Veins are plain JSON files. The ones of the pack are in [`overrides/kubejs/data/andesite_veins`](../../overrides/kubejs/data/andesite_veins) and are the best examples.

### Vein system: `andesite_veins/system/<name>.json`

One file for all ordinary veins of its dimensions.

| Key | Meaning |
|---|---|
| `dimensions`, `salt` | where it applies, and a number that makes its veins its own |
| `starts` | veins per chunk, all sizes together |
| `sizes` | `min` and `max` ores, and `falloff`: how much rarer big veins are |
| `depth`, `depth_spread` | how deep a vein of a given size lies |
| `shapes` | `cluster`, `disc` or `pipe` from a given size on, with `ratio` and `density` |
| `ores` | the blocks of every ore, and its `flowers` |
| `mix`, `partners`, `blend` | which ores are likely at a size, and which ones share a vein |
| `biomes` | ores that are more common and bigger in some biomes |
| `indicator` | the flower beds |

### Single vein: `andesite_veins/vein/<name>.json`

One kind of vein with a `rarity`, a `depth` or `min_y` and `max_y`, `sizes`, `density` and `blocks`.

## Settings

`config/andesite_veins-common.toml`: reach and detail of every pick, cooldown, wear, how long marks stay. Keep the file the same on client and server.

## Commands

For operators.

| Command | What it shows |
|---|---|
| `/veins list` | every kind of vein in this dimension |
| `/veins near [chunks]` | the veins around you |
| `/veins locate <vein>` | the nearest vein of one kind |
| `/veins census <chunks>` | how many veins and ores an area holds |
| `/veins check <chunks>` | whether the loaded chunks hold what was planned |
| `/veins read <length> <width>` | what a pick with that reach would find |

## Build

You need Python 3, JDK 21, and a NeoForge 21.1.266 instance installed in the Modrinth App, because the script compiles against the game files on your PC. It downloads nothing. On Linux and macOS, first set `LAUNCHER_META` to the `meta` folder of the Modrinth App.

```
python build.py
```

The jar lands in `build/`. `python test/run.py` checks the vein shapes without starting the game.
