<p align="center">
  <img src="pictures/title-screen.jpg" width="100%" alt="The title screen: the logo of the pack and the menu in front of a photo of space">
</p>

# Create: Balanced & Expanded

A tech modpack that bridges the gap between the usual Create pack and big tech packs like TerraFirmaGreg. Huge ore veins, a climb from age to age, ships with real physics and space travel, without the boring stuff. this modpack will continue to recieve updates and additions, maybe ill introduce multiblocks as the key way of producing materials (instead of having normal blocks, since right now theres a general surplus of all ores, of wich very little you re-invest, maybe adding multiblocks and making recipes harder will fix the issue.) right now expect bugs or maybe problems with your pc, try to contact me for problems.

## Download

**[Create-Balanced-n-Expanded.mrpack](https://github.com/Nils-debugs/create-balanced-n-expanded/releases/latest/download/Create-Balanced-n-Expanded.mrpack)**

This one file is all you need to play. It is small, because your launcher downloads the mods by itself.

| Minecraft | Mod loader | Mods | Pack version |
|---|---|---|---|
| 1.21.1 | NeoForge 21.1.266 | 142, [full list](MODS.md) | 0.2 |

## Install

### Modrinth App

1. Click the plus (**Create new instance**), then **Upload a modpack**, and choose the file.
2. The app says that some files aren't published on Modrinth. That is true: two mods are my own, and a few come from CurseForge or GitHub. Click **Install anyway**.
3. Open **Instance settings**, then **Java and memory**. Click **Customize** and set **Memory allocation** to 8192 MB.
4. Click **Play**.

### Prism Launcher

1. Click **Add Instance**, then **Import**. Choose the file with **Browse** and click **OK**.
2. Tick **I trust this modpack and wish to proceed regardless** and click **OK**. Prism asks because a few mods don't come from Modrinth.
3. Click **Edit**, then **Settings**, then **Java**. Tick **Memory** and set **Maximum Memory Usage** to 8192 MiB.
4. Click **Launch**.

### CurseForge App

It can't open this kind of file. Use one of the two launchers above, or install by hand.

### By hand

1. Install [Java 21](https://adoptium.net/temurin/releases/?version=21), then run the [installer of NeoForge 21.1.266](https://maven.neoforged.net/releases/net/neoforged/neoforge/21.1.266/neoforge-21.1.266-installer.jar).
2. Change the ending of the pack file to `.zip`, open it, and copy everything in its `overrides` folder into an empty game folder.
3. Download the other mods into the `mods` folder. [MODS.md](MODS.md) has a direct link for every file.
4. Give the game 8 GB of memory: add `-Xmx8G` to the Java arguments in your launcher.

### Your own server

The [server pack](https://github.com/Nils-debugs/create-balanced-n-expanded/tree/server-pack) has its own branch, with everything a server needs and a short guide.

### If something goes wrong

- **A download fails:** try again. Now and then a download server is busy.
- **The first start seems stuck:** give it a few minutes. 142 mods take a while to load.

## What is inside

| ![A long green valley between snowy mountains](pictures/valley.jpg) | ![A tunnel through an ore vein, with ore in every wall](pictures/ore-vein.jpg) |
|---|---|
| ![The quest book, open at the third age](pictures/quest-book.jpg) | ![A player in diving gear on the Moon](pictures/moon.jpg) |

### Ages

A quest book with 351 quests leads you through seven ages:

1. Stone
2. Copper and Bronze
3. Iron and Mechanical
4. Steel and Brass, then Electricity and Industry
5. Aeronautical
6. Petrochemical
7. Space

### Survival

- **Ore veins:** ore comes in big, rare veins, the largest with many thousand blocks. Flowers above some of them and seven prospector's picks help you find one.
- **Food:** there is a lot to cook, from simple meals to drinks.
- **World:** big mountains, many biomes, and buildings to find.

### Machines

- **Balance:** the recipes of all Create add-ons are tuned to each other and to the ages.
- **Factories:** steel, oil, electricity, trains, computers.
- **Ships:** airships, planes, submarines and walkers move as real objects.
- **Space:** build a rocket and fly to the Moon and Mars.

### Playing together

Voice chat, teams, claimed land, and shops with coins.

### Content note

The pack contains Create: Addictives. It puts drugs and tobacco into the game, with addiction and overdose.

## Spec sheet

### FPS on my PC

| Looking at | FPS |
|---|---|
| Horizon | 293 |
| Ground | 324 |
| Sky | 325 |
| Around, while turning | 290 |

Even the slowest 1 in 100 frames took only 5 to 6 ms, which is still 170 to 200 FPS.

I measured this at 1920 by 1080 with render distance 5, Voxy on, shaders off and no frame limit, in single player at night.

### Hardware

| Part | My PC | What I recommend |
|---|---|---|
| CPU | Ryzen 5 7600X | Ryzen 5 5600X |
| GPU | RTX 5060 Ti with 8 GB | One that is good enough to run Voxy |
| RAM | 16 GB, 4.5 GB of it for the game | 8 GB for the game |

## My two mods

I made both with AI. Jar and source are in this repository.

| Mod | What it does |
|---|---|
| [Andesite Fixes](custom-mods-src/andesite-fixes) | Closes bugs in other mods and keeps loot, trades and buildings in their age. |
| [Andesite Veins](custom-mods-src/andesite-veins) | Adds the ore veins, the flowers that mark them and the picks that find them. |

## License and AI

My custom mods, configs, and scripts are licensed under the [MIT License](LICENSE). Some code, textures, and assets in this pack were generated using AI tools. All third-party mods belong to their respective creators.

[MODS.md](MODS.md) names the creator and the license of every mod.

## Build the pack yourself

1. Download this repository.
2. Put the two mods named in [bundled-mods.txt](bundled-mods.txt) into `overrides/mods`. They belong to other people, so they are not in here.
3. Run `package.bat` on Windows, or `sh package.sh` on Linux and macOS. The finished pack lands in `dist`.

| File or folder | What it holds |
|---|---|
| `overrides` | settings, scripts, quests and my two mods |
| `custom-mods-src` | the source of my two mods |
| `modrinth.index.json` | the download link and checksum of the 138 mods that your launcher fetches |

## Credits

- **Mods:** everyone in [MODS.md](MODS.md). Without them there is no pack.
- **Space photos:** NASA and its partners, [listed one by one](overrides/licenses/Space-photos.txt). The one at the top is the Carina Nebula by NASA, ESA, CSA, STScI.
- **Logo:** made of the andesite of Minecraft and the brass of Create. Both textures belong to their owners, not to my license.

This is not an official Minecraft product. It is not approved by or associated with Mojang or Microsoft.
