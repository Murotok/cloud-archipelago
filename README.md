# Cloud Archipelago

High above an endless sea of clouds lies the Cloud Archipelago: a sky dimension of floating islands, forgotten lighthouses and restless winds. Catch a thermal and see how far it carries you.

A Fabric mod for **Minecraft 26.4**.

> **Work in progress.** The mod is in active development and not released yet. Things may change or break between versions.

## Getting there

1. Find a **Wind Sanctuary** in the Overworld. Operators can use `/cloudarchipelago locate_sanctuary`.
2. Place a **Wind Feather** on the **Updraft Altar** inside the sanctuary.
3. Step into the updraft and let the wind carry you up into the clouds.

To get back home, find an **Anchor Stone** and place it on a **Downdraft Altar**, then drop into the downdraft beneath it.

## Features

### The Archipelago
- Floating islands on three layers, from high storm peaks down to the misty undersides
- 16 biomes, from the calm Cloud Sea and Blossom Meadows to the Gale Pocket and the Shadow Reefs
- Three new stone types (Nimbus Stone, Storm Slate, Amber Limestone) with full block families
- Windwood trees with a complete wood set
- The Abyss below the islands: fall too deep and the darkness takes over
- Sky structures: Abyss Citadels, Lighthouses, Airship Wrecks

### Wind and flight
- **Thermals**: rising air columns that carry you up while gliding. They come and go, and each biome has its own winds
- **Thermal Stone** creates a permanent updraft above it
- **Wind Glider**: an early-game glider for your first steps into the sky
- **Zephyr Elytra**: an upgraded elytra with stronger lift in thermals
- **Wind Compass**: points to the nearest active thermal
- **Gust Pad**, **Cloud Block** and **Wind Vane** for building with the wind

### Creatures
- **Sky Ray**: a large, peaceful ray that glides through the clouds and circles in thermals. It sheds Wind Feathers, can be bred with Cloudberries, and fights back with powerful gusts when attacked

### Gear, food and more
- Zephyr ore, tools and armor
- Cloudberry bushes, Cloudberry Pie and Wind Tea
- A full advancement tree

## Requirements

| Dependency | Version |
| --- | --- |
| Minecraft | 26.4 |
| Fabric Loader | 0.20.1 or newer |
| [Fabric API](https://modrinth.com/mod/fabric-api) | 0.169.2+26.4 or newer |
| [GeckoLib](https://modrinth.com/mod/geckolib) | 5.6-alpha-1 or newer |

## Building from source

```
git clone https://github.com/Murotok/cloud-archipelago.git
cd cloud-archipelago
./gradlew build
```

The finished mod jar ends up in `build/libs/`. Java 25 is required.

## License

This project is licensed under the [MIT License](LICENSE).
