# Architecture and decisions

## How the plugin runs

1. **Bootstrap**, before Minecraft loads its registries. `BurFinalBootstrap` writes the default files to `plugins/BurFinal/`, reads `config.yml` > `worldgen` and
   the folder `worldgen/`, and then hands over the datapack inside the JAR through Paper's Datapack Discovery API. If any setting differs from the defaults,
   `SettingsPack` writes a second, small datapack on top of it. An error at this stage does not stop the plugin.
2. **Enable.** All YAML files are read and checked together and become one immutable `Content`. A reload only replaces that `Content` if everything is correct.
3. **Tick.** There is a single repeating task. Everything that runs (fights, temporary blocks, discoveries, searches) is called from there, on the main thread. The
   database has its own thread and hands over its results through a queue.

| Package | Task |
|---|---|
| `bootstrap`, `worldgen` | Datapack, world settings, and the report about them |
| `config` | Reads YAML and reports the exact place of a mistake, default files, messages |
| `boss`, `phase`, `ai`, `skill`, `combat`, `entity` | A single boss: phases, decisions, skills, damage |
| `encounter`, `arena`, `spawn`, `dungeon` | A fight as a whole, its place, and its schedule |
| `reward`, `loot`, `item` | Rewards, chests, custom items |
| `structure`, `discovery`, `biome` | Recognizes buildings in the world, discoveries, biome hazards |
| `guide` | Guide book, altar signs, inscriptions, and the arrow to buildings |
| `model`, `ui` | Item displays, resource pack, boss bars |
| `integration` | One class per other plugin, only loaded if that plugin is present |
| `api` | The only part that other plugins may use |
| `storage` | SQLite |

No code uses the internals of Minecraft (NMS).

## Where the default files come from

World generation, structures, bosses, and most of the YAML are written by Python scripts in `tools/`, so that 152 structures and 59 bosses stay consistent:

| Command | Writes |
|---|---|
| `python tools/build_worldgen.py` | The datapack, `.nbt` templates, `structure-index.json`, `structures/`, `terrains/`, `loot/` |
| `python tools/build_fights.py` | `bosses/`, `skills/`, `encounters/`, `arenas/`, `dungeons/`, `models/`, `rewards/`, `spawns/`, `items.yml` |
| `python tools/build_pack.py` | `resourcepack/`: textures, models, and items for 52 bosses, from `tools/burgen/looks_*.py` |
| `python tools/build_catalog.py` | `docs/KATALOG.md` |

Do not edit the results in the repository; change the scripts. On a server, the files in `plugins/BurFinal/` are of course meant to be edited.

`config.yml`, `messages.yml`, `guide.yml`, `resourcepacks/packs.yml`, and `worldgen/` are written by hand.

## Database

`plugins/BurFinal/data/burfinal.db`, SQLite in WAL mode. The version of its format is in `PRAGMA user_version` (currently 1).

| Table | Content |
|---|---|
| `sites` | Buildings that have been found or built: ID, structure, world, position |
| `progress` | Tasks that are done in a building |
| `discoveries` | Structures, biomes, and inscriptions that each player has found, and the hints they have already received |
| `loot`, `loot_periods` | The content of chests per owner, and since when the current content is valid |
| `encounters`, `contributions` | The history of fights and what each player contributed |
| `rewards` | Rewards. The primary key (fight, player) makes double rewards impossible |
| `lockouts` | Until when a player gets no further reward |
| `schedules` | When a schedule last ran |
| `snapshots` | The original ground below structures that were built by command |
| `blocks` | Temporary blocks of skills, so that they can be restored after a crash |
| `audit` | Admin commands that changed something |

**Migrations.** `Database.MIGRATIONS` is a list of steps. A new format means adding one step at the end; old steps are never changed. Before a migration, the
old file is copied to `burfinal.db.v<version>.bak`. Each step runs in one transaction.

## Decisions

- **Separate worlds instead of changing the Overworld.** Existing player worlds cannot be damaged, and removing the plugin leaves no holes in the main world.
- **Three dimensions from the datapack, not created by command.** Minecraft cannot add worlds like these while it is running. `/burfinal world create` only
  explains how it works.
- **Biome IDs and `noise_settings/poc.json` are never removed from the pack**, because the `level.dat` of an old server may still mention them.
- **Boss bodies are item displays, not new entities.** No mod and no NMS. Attacks always hit the real creature.
- **Fights without dungeon instances.** A dungeon is a building in the world, not a copy per party. That is why a building only ever has one fight at a time.
- **Rewards at most once.** The status "already taken" is written before the items are handed over. A crash in between loses the reward, but never doubles it.
- **No commands or code in boss YAML.** Rewards may only refer to the name of a command that is registered in `config.yml`.
- **Buildings are generated last.** All structures use the step `top_layer_modification`, after trees, rocks, and lakes. Large rocks from a neighbouring chunk must
  not replace the blocks of a building (`protected_blocks`, tag `burfinal:building`).
- **Buildings bring their own empty space.** Minecraft only levels about 3 blocks above the floor. So the plan lists the air in rooms, arenas, and on the way to
  every chest and altar (`tools/burgen/opening.py`), and every door gets a gently sloping yard as a separate piece (`yard0`, `yard1`). `Sites` only counts the
  pieces of the building itself.
- **What is still broken gets repaired.** `Restorer` compares every block with the plan while the player is still a few chunks away, and only replaces the wrong ones.
- **The server never waits.** `Grid` calculates the positions of structures from the seed, just like Minecraft itself. `Locator` uses it (2 ms per tick) and only
  prepares a single chunk in the background. Work on many blocks goes through `Works` (3 ms per tick). `Timings` records the time of each part for `/burfinal status`.
- **Minecraft's own bosses (Wither, Ender Dragon, Warden) are left alone.**

## Differences from the specification

| Specification | What it is now |
|---|---|
| MySQL/MariaDB as an option | Not available yet. Only SQLite |
| Vault as an optional integration | Not available yet. Money goes through `rewards.commands` |
| `/burfinal structure list [world] [dimension]` | One argument: a dimension or a world, then the page |
| `/structure spawn` as a shortcut | Not added, to avoid clashes with other plugins. `/bf structure spawn` is available |

## Performance

The numbers, and how they were measured, are in [HASIL-UJI-OTOMATIS.md](HASIL-UJI-OTOMATIS.md).

- Searches for players are always limited by distance, and a boss without players nearby does not think.
- Particles, boss bars, and models are only sent to players who are close.
- Every kind of temporary object has a limit in `config.yml` > `limits`.
- Searching for structures and changing many blocks is spread over many ticks, so a single tick only takes a few milliseconds longer.
