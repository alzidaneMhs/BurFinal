# Automated test results

The results from the game are in [HASIL-UJI-MANUAL.md](HASIL-UJI-MANUAL.md).

## Version 0.12.0

January 1, 2027. Windows 11, 24 threads, 95 GB RAM, JDK 25 (target Java 21), Paper API 1.21.11-R0.1-20261212.192922-92.

**Neither a Paper server nor a Minecraft client was run.** There are three kinds of tests, and each has its limits:

- **Unit and integration tests** run the real plugin on a simulated server (MockBukkit). Minecraft is what is simulated: creatures do not walk by themselves, there
  is no network, and nothing is drawn.
- **Reading the resource pack** uses the original code of the Minecraft 1.21.11 client, without opening the game. This proves that the client accepts the files, not
  that the models look good.
- **World generation tests** use the original Minecraft 1.21.11 engine, through the game test server inside the client. This does not prove that Paper finds the
  datapack inside the JAR.

### Unit and integration

`gradlew build`: BUILD SUCCESSFUL, **231 tests in 39 classes, 0 failed, 0 skipped**. A skipped test counts as failed.

| Part | What is proven |
|---|---|
| Bosses | All 59 bosses appear, use **all** 382 skills, go through all phases, can be defeated, and give rewards |
| Fights | All 55 encounters from the first step to the reward, and 8 dungeons |
| Rewards | Exactly once, even if a player is offline, an inventory is full, or the server stops at that very second |
| Crashes | Bosses, temporary blocks, and old fights are cleaned up after the server has crashed |
| Loot | Content per player, per party, and shared; refilled on time; cannot be duplicated; chests of players are not touched |
| Reload | A wrong file is refused with the exact place of the mistake, and running fights are not disturbed |
| Integrations | The original JARs of BurCore, BurPath, BurEnchant, and Akashic, one by one and together |
| BurEnchant books in chests | With the original JAR of BurEnchant 0.1.0, 3,000 chests per rarity: 31.0% of common, 47.0% of uncommon, 58.5% of rare, 77.0% of epic, 90.5% of legendary, and 100% of mythic chests contain a book. Rarity and level are correct, SUPREME never appears. Chances that are changed in `config.yml` are used. Without BurEnchant, the chests are just as full |
| Damaged buildings | A Null Temple whose altar, rooms, and chests were buried is exactly as planned again, in all four directions. Buildings that players have spent a long time in are only repaired if the altar is missing. Those with a player's chest inside are left alone, and those that were taken apart do not come back. Altars cannot be broken or blown up |
| Searching for buildings | The places that the plugin calculates match what the original engine generates, with two seeds: all start chunks are correct, and the kind of building is correct in 298 of 303. The other five are marked as "not certain" and are checked in their chunk first |
| Large jobs | Building, removing, and repairing happen step by step, are finished when the server stops, and do not disturb a fight that is running or just starting |
| Beds | Half beds are removed, also in buildings that players have used, without changing anything else |
| Hints for players | The content of the book fits (at most 14 lines per page by the letter widths of Minecraft, fewer than 100 pages), every link leads to the right page or command, and all boss buildings are in it. 41 inscriptions and 10 stories are complete. The invitation and the book only come once. Signs, messages, countdowns, and the arrow are correct, and all of it can be switched off |
| Boss models | All 52 bosses with the pack: at most 64 parts, all phases and 7 animations run, and no part is left behind. Who sees what: with the pack, without the pack, arriving later, and changing worlds. The creature's armor and weapons are hidden but still used |
| Resource pack | Every part has a model and a texture, there are no unused files, and sizes and angles are within Minecraft's limits. The merged pack of ResourcePackManager is recognized (with simulated files). The ZIP inside the JAR is the same as the one in `build/libs` |
| Commands | All commands, permissions, and wrong input |
| Datapack | All references between files exist, and the JAR is complete |
| Documentation | The YAML examples in the guides are run exactly as written |

### Resource pack with the client's code

All files were read with the model and item readers from `1.21.11.jar`: **742 models (4,348 boxes) and 743 items, 0 refused**. Two files that were broken on purpose
were refused, so the reader really does check. The textures are in the folder that the client loads (`textures/item/`). Nothing was drawn on a screen.

All bosses were also drawn with `tools/preview_models.py` and looked at one by one, from the front and the back, in several phases and movements, with and without the pack.
That is a renderer of our own, so light and colors may look different in the game.

### World generation

Repeated with version 0.12.0, except for the speed of generating chunks (0.9.0). The terrain and the positions of structures are the same as in 0.9.0; only the buildings
and the order in which they are generated have changed.

Seeds 11, 2026, -7531, 8675309, and 424242. **0 errors from the engine in all tests.**

| What was tested | Result |
|---|---|
| Biomes (`check_worldgen.py`) | Every seed: 49/49 in the Overworld (including cave biomes), 8/8 in the Nether, 9/9 in the End, all within 6,400 blocks |
| Structures that appear by themselves | Overworld 471 in 500 grid cells (70 of 83 kinds) and 274 in 500 underground cells (5 of 5), Nether 412 in 500 (28 of 30), End 320 in 500 (33 of 34) |
| The 16 kinds that did not appear by chance | `/locate structure` finds all of them in seed 11, 2,588 to 10,691 blocks from the middle of the world |
| Distance to the nearest structure | Overworld 195 blocks (closest 112), Nether 264 (160), End 299 (177). None of them collide or are cut off |
| Shape of structures | All 152 were placed by the engine and compared with their plan: 151 are identical. In The Drowned Dominion, 0.4% of the free space is filled with water |
| Content of biomes (`check_features.py`) | 212 of 213 kinds of trees, rocks, crystals, ores, pools, and so on have been seen to appear. The only one not seen yet is `blue_ice_mountain`, a rare version of the iceberg |
| Settings of the owner (`check_settings.py`) | The profiles DEFAULT, DRAMATIC, and EXTREME load. A biome that is switched off disappears and the others stay. The tier MYTHIC does not appear when it is switched off. End structures that are switched off do not exist |
| Profiles | Median height of the Overworld in the same area: DEFAULT Y 113, DRAMATIC Y 119, EXTREME Y 127 |

### Buildings in their natural place

`check_buildings.py` generates every kind of building in the actual world, waits until all chunks around it are finished, and then compares every block with the plan.
After that, it walks from outside to every altar, boss, and chest.

| Version | Kinds examined | Altar, seal, or chest missing or closed off |
|---|---|---|
| 0.11.0 | 110 | 12 |
| 0.12.0 | 152 of 152, up to three buildings per kind (381 buildings) | 0 |

What closed them off in 0.11.0: trees, rocks, and lakes that were generated after the building, and earth from slopes that filled rooms and doors.
154 of the 381 buildings are exactly as planned. The differences in the others are snow, plants, and water, plus at most 1.6% of the blocks that
turned into ice, stone, or sculk. The plugin recognizes all of them. **0 errors from the engine.**
There were also 6 half beds in 5 buildings, because a chest or sculk in the plan replaced the other half. `check_structures.py` now checks all 152 plans for that.

### What makes the server stop

Measured on the original Minecraft engine, not on Paper. A normal tick is 50 ms.

| Job | How long it took in 0.10.0 | In 0.12.0 |
|---|---|---|
| Searching for a common building (`abandoned_watchtower`) | about 530 ms per search | at most 2 ms per tick |
| Searching for a rare building (`null_temple`) | about 1,470 ms per search | at most 2 ms per tick |
| Placing the largest building in one tick | about 80 ms, not including saving the ground | at most 3 ms per tick |

The times for 0.10.0 are the average of 15 searches (24 placements) with the Minecraft commands that use the same code. The numbers for 0.12.0 are limits in the code and
were tested on the simulated server. **No spark report from the owner's server has been seen yet**, so this is the most likely cause of the MSPT of 178, not a proven one.

The worlds themselves are not heavier than normal ones. 363 chunks that are always active, 6,000 ticks, measured twice:

| World | BurFinal | Normal Minecraft |
|---|---|---|
| Overworld | 0.67 and 0.33 ms per tick | 0.67 and 0.33 |
| Nether | 0.50 and 0.33 | 1.33 and 1.00 |
| End | 0.00 and 0.17 | 0.17 and 0.00 |

### Speed of generating chunks

484 chunks per world, seed 7, one worker thread as on the owner's server, measured once, with a precision of 1 second per 121 chunks. Structures and everything in
the biomes were generated as well. These numbers are for comparison, not a prediction for other servers.

| World | Chunks per second | Normal Minecraft world |
|---|---|---|
| `burfinal:overworld` | 13.4 | 15.6 |
| `burfinal:nether` | 26.9 | 23.0 |
| `burfinal:end` | 48.4 | not measured |

### Load of fights

`gradlew benchmark`: the time that BurFinal needs per tick, over 2,400 ticks in the **last phase** of the bosses. One server tick is 50 ms.

| Scenario | Bosses | Players | Skills used | Players hit | Average | 95% below | Longest |
|---|---|---|---|---|---|---|---|
| One boss, small party | 1 | 4 | 31 | 76 | 0.04 ms | 0.12 ms | 3.51 ms |
| Eight mini bosses at once | 8 | 24 | 170 | 264 | 0.21 ms | 0.43 ms | 7.22 ms |
| One raid boss, large group | 1 | 40 | 20 | 280 | 0.14 ms | 0.45 ms | 4.05 ms |
| Three world bosses in different places | 3 | 45 | 82 | 1,853 | 0.42 ms | 1.47 ms | 8.08 ms |
| Ten bosses, faster skills | 10 | 60 | 339 | 1,691 | 0.71 ms | 1.48 ms | 8.80 ms |
| Same, all players use the resource pack | 10 | 60 | 342 | 1,500 | 0.71 ms | 1.42 ms | 7.91 ms |

The server is simulated. Minecraft's own work (movement of creatures, pathfinding, particles, network) is not included, so this is **not** a prediction of the TPS. Each row
was measured once; small differences between rows are chance. The models from the pack add no visible load here.

### Bugs found by these tests

All of them are fixed:

- Large rocks, icebergs, geodes, raw ore, and some other content never appeared in some biomes, without an error message.
- 14 structures (in the sky, underground, and in the red sea) would never have appeared, without an error message.
- Bosses made of blocks looked half their size, with gaps between their parts.
- Double-clicking a structure chest could duplicate its content.
- A boss could stop acting after its skill had been interrupted.
- Scheduled bosses with long intervals never appeared on servers that restart every day.
- Reloading got stuck after a single wrong file.
- Minecraft's large dripstone filled the console with `Detected setBlock in a far chunk`.

- A rock from a neighbouring chunk buried the altar of the Null Temple. **The project owner found this in the game**, not the tests; the old tests only checked buildings that had just been placed.
- Players who joined the server or changed worlds while a boss was alive did not see the parts that have a model in the resource pack.
- Half beds, and the MSPT of 178. **The project owner found both in the game.** Looking for the cause also revealed everything about buildings that is described above.

### What has not been proven

- Everything that is not filled in yet in the [checklist](HASIL-UJI-MANUAL.md), and Purpur.
- Everything that is seen and felt: particles, the guide book, altar signs, the arrow, and the difficulty.
- The MSPT of version 0.12.0 on a Paper server with real players.
- Regions of the original WorldGuard, and registering with the original PlaceholderAPI.
- What happens if `worldgen.enabled` is switched off on a server that already uses the worlds.
- TPS with many players.

---

## Version 0.1.0 (proof of concept)

Date: December 30, 2026. Version 0.1.0, Windows 11, JDK 25 (target Java 21), Paper API 1.21.11-R0.1-20261212.192922-92.

**Neither Paper nor a Minecraft client was run.** The results from the game are in [HASIL-UJI-MANUAL.md](HASIL-UJI-MANUAL.md).

### Build and unit tests: passed

`gradlew --offline clean jar test build --rerun-tasks`: BUILD SUCCESSFUL, 19 tests, 0 failed, 0 skipped.

| Test | Number | What it checks |
|---|---|---|
| `PackFilesTest` | 8 | Pack format 94.1, folder names, all references between files, names of blocks and mobs, content of the `.nbt` templates, content of the JAR |
| `EmbeddedPackTest` | 3 | The pack is handed to Paper's registrar (simulated), and a failure does not stop the plugin |
| `WorldgenReportTest` | 5 | Content of the report for every kind of problem |
| `BootstrapSettingsTest` | 3 | `config.yml` is created and read, and wrong values are reported |

### Generating chunks with the original engine: passed

`python tools/check_worldgen.py` runs Mojang's own game test server from the 1.21.11 client, without a game window, and
generates 576 chunks of `burfinal:poc` per seed.

| Seed | Chunks finished | Chunks entirely in the Void Wastes | Of those, with a spire | Complete obelisks |
|---|---|---|---|---|
| 2 | 576/576 | 194 | 51 | none in the area |
| 3 | 576/576 | 547 | 171 | 2/2 |
| 5 | 576/576 | 513 | 143 | 2/2 |
| 6 | 576/576 | 42 | 12 | none in the area |

With all four seeds, `/locate biome`, `/locate structure`, `/place feature`, and `/place structure` worked, and the log was free of errors.

The game test server always switches structures off and uses seed 0. `tools/WorldgenCheck.java` changes these two settings, and the test
world is registered through a preset that only exists for the tests. The datapack files are exactly the same as in the JAR.

**Tests with broken files.** A wrong biome field, a wrong feature reference, and a wrong block: the engine refused all of them. A missing spire template
is not refused by the engine, but is found by the unit tests and by `check_worldgen.py`.

### Generation time compared to the vanilla Overworld

576 chunks, six processes running at the same time, measured once per seed, with a precision of 1 second. This is only a rough comparison, not a server benchmark.

| Seed | `burfinal:poc` | Vanilla Overworld |
|---|---|---|
| 2 | 15 seconds | 16 seconds |
| 3 | 12 seconds | 17 seconds |

The proof of concept used to be slower (18-21 seconds) because the surface rules checked the biome down to the bottom of the world. That has been fixed.

### What the automated tests do not prove

Some of it has been checked in the game since, see [HASIL-UJI-MANUAL.md](HASIL-UJI-MANUAL.md).

- Paper finds and enables the datapack inside the JAR.
- `burfinal:poc` is created automatically on Paper and is still there after a restart.
- `/burfinal worldgen status` and the console report on a real server.
- What the client shows: sky color, fog, water, particles, and light.
- Performance on a Paper server with players.
- Purpur 1.21.11.
