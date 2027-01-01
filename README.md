# BurFinal

Bosses, dungeons, structures, and world generation for Paper 1.21.11, in a single JAR.

**Status: 0.12.0 is feature complete and passes its automated tests. In-game testing is still under way.** The [manual test checklist](docs/HASIL-UJI-MANUAL.md) shows what has been confirmed on a real server so far.

| Content | Amount |
|---|---|
| Worlds | 3: `burfinal:overworld`, `burfinal:nether`, `burfinal:end` |
| Biomes | 65, including 10 main biomes |
| Structures | 152 |
| Bosses | 59, with 382 skills. 52 have their own model and texture in the [resource pack](docs/RESOURCE-PACK.md), 7 are built from blocks |
| Fights | 55 encounters, 8 dungeons |

All bosses, skills, rewards, and loot live in YAML files that you can edit and reload without a restart. No mod, datapack, or resource pack is required.

New players are shown the way: an invitation when they first join, a guide book with the story and a list of bosses, signs above the altars, and an arrow that leads to buildings.

## Getting started

1. Put `BurFinal-0.12.0.jar` in `plugins/` and start the server. Use a new world folder if you are only trying it out.
2. `/burfinal status`
3. `/burfinal world enter overworld`
4. `/burfinal guide` to see what players see, or `/burfinal spawn null_herald` to start fighting right away

## Documentation

| For | Page |
|---|---|
| Testing this version | [Manual test checklist](docs/HASIL-UJI-MANUAL.md) and [coordinates for seed 11](docs/LOKASI-UJI.md) |
| Admins | [Admin guide](docs/PANDUAN-ADMIN.md): installation, commands, permissions, common problems |
| Changing bosses and loot | [YAML content](docs/KONTEN-YAML.md), [Models and resource pack](docs/RESOURCE-PACK.md) |
| Seeing what is inside | [Catalog](docs/KATALOG.md) of all biomes, structures, bosses, and dungeons |
| Developers | [API](docs/API.md), [Architecture](docs/ARSITEKTUR.md), [Compatibility](docs/KOMPATIBILITAS.md) |
| History | [Changelog](CHANGELOG.md), [Automated test results](docs/HASIL-UJI-OTOMATIS.md) |

## Building

Requires JDK 21 or newer.

```
gradlew build       # JAR, API, and resource pack in build/libs, once all tests have passed
gradlew benchmark   # time per tick with many bosses, on a simulated server
```

The Python tools in `tools/` are only needed to change the world generation or the built-in content:

```
python tools/check_worldgen.py   # generates worlds with the real Minecraft engine, using several seeds
python tools/check_structures.py # checks every building plan for half beds, unsupported lanterns, and the like
python tools/check_buildings.py  # generates every kind of building in its natural place, then looks for a way to each altar and chest
python tools/check_features.py   # counts the trees, rocks, crystals, and other features that really appear in each biome
python tools/check_settings.py   # the same, with changed worldgen/ settings
```
