# Create: Balanced & Expanded, server pack

Everything you need to run your own server for [Create: Balanced & Expanded](https://github.com/Nils-debugs/create-balanced-n-expanded), with the settings I use on mine.

## Download

**[create-balanced-n-expanded-server-pack.zip](https://github.com/Nils-debugs/create-balanced-n-expanded/archive/refs/heads/server-pack.zip)**

It is small, because the install script fetches the mods by itself.

| Minecraft | Mod loader | Java | Mods | Pack version |
|---|---|---|---|---|
| 1.21.1 | NeoForge 21.1.266 | 21 | 147, [full list](MODS.md) | 0.2 |

Your players need the [pack](https://github.com/Nils-debugs/create-balanced-n-expanded#install) in the same version.

## Install

### On your own machine

1. Install [Java 21](https://adoptium.net/temurin/releases/?version=21).
2. Unpack the zip into an empty folder.
3. Run `install.bat` on Windows, or `sh install.sh` on Linux and macOS. It fetches the mods and NeoForge from their official pages and checks every file.
4. Set the memory in `user_jvm_args.txt`. It starts with 8 GB. Take 5 GB on a machine with 8 GB, and 13 GB on one with 16 GB.
5. Start the server with `run.bat`, or `sh run.sh`. It stops right away, because Minecraft wants a yes to its [EULA](https://aka.ms/MinecraftEULA) first.
6. Open `eula.txt`, change `false` to `true`, and start the server again. The first start takes a few minutes, because it makes the world.
7. Let players in: open port 25565 (TCP) for the game and port 24454 (UDP) for the voice chat.

### On a rented server

1. Do steps 1 to 3 from above on your PC.
2. Choose NeoForge 21.1.266 and Java 21 in the panel of your host.
3. Upload `config`, `defaultconfigs`, `kubejs`, `mods` and `server.properties`. Keep the port your host gave you.
4. Start the server.

### If something goes wrong

- **A download fails:** run the script again. It only fetches what is missing.
- **Players can't join:** compare the pack versions first.

## Settings

### Yours

| What | Where |
|---|---|
| Memory | `user_jvm_args.txt` |
| Name, slots, distances | `server.properties` |
| Operators | Type `op` and the player's name in the console |
| Ranks | LuckPerms, with `/lp editor` |
| Discord chat | `config/dissonance-server.toml`, which appears after the first start. Never share this file, it holds the token of your bot. |

### Mine

Change what does not fit your server.

| What | Setting | Where |
|---|---|---|
| Distances | 7 chunks of view, 5 that run | `server.properties` |
| Claimed land | 20 chunks for each player, 16 more for a team of two or more | `config/openpartiesandclaims-server.toml`, `config/openpartiesandclaims-teamclaims-server.toml` |
| Homes | 2 for each player, with 10 seconds of waiting | `config/tpx-config.toml` |
| Mobs | No bats, phantoms or wither | `config/incontrol/spawn.json`, `config/mob_eradicator.json5` |
| Computers | No access to the internet | `config/computercraft-server.toml` |

## Update

1. Stop the server and make a copy of its folder.
2. Delete `defaultconfigs`, `kubejs` and `config/ftbquests`.
3. Unpack the new zip over the folder. Your world, ranks and players are not in the zip, so they stay.
4. Take `server.properties`, `user_jvm_args.txt` and the settings you changed from your copy.
5. Run the install script again. It fetches the new mods and names every file that has to go.

## License and AI

My custom mods, configs, and scripts are licensed under the [MIT License](LICENSE). Some code, textures, and assets in this pack were generated using AI tools. All third-party mods belong to their respective creators.

[MODS.md](MODS.md) names the creator and the license of every mod.

This is not an official Minecraft product. It is not approved by or associated with Mojang or Microsoft.
