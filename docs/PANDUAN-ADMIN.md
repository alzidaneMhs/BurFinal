# Admin guide

For BurFinal 0.12.0 on Paper 1.21.11 with Java 21 or newer.

## 1. Installation

1. Back up the server. For a first try, use a new world folder.
2. Choose a seed in `server.properties` (`level-seed=`). The BurFinal worlds use the same seed. The coordinates in [LOKASI-UJI.md](LOKASI-UJI.md) are valid for the
   seed that is written there.
3. Put `BurFinal-0.12.0.jar` in `plugins/`. Delete the old BurFinal JAR. There is no datapack to install by hand.
4. Start the server. Wait until the report with `[OK]` appears in the console.
5. `/burfinal status`, then `/burfinal worldgen validate`.
6. `/burfinal world enter overworld` (or `nether`, `end`). Return with `/burfinal world leave`.
7. To give the bosses their own models: install `plugins/BurFinal/BurFinal-ResourcePack.zip` in one of [these ways](RESOURCE-PACK.md#2-installing-the-pack).

BurCore, BurPath, BurEnchant, Akashic, WorldGuard, and PlaceholderAPI are used if they are present. All of them are optional.

**Use `stop` and start again, not `/reload`.** Minecraft only registers biomes and structures when the server starts.

## 2. The three BurFinal worlds

| World | Content |
|---|---|
| `burfinal:overworld` | Height -64 to 320, extreme terrain, floating islands, and giant cave networks |
| `burfinal:nether` | Height 256, no bedrock roof, a lava ocean |
| `burfinal:end` | Height 256, an archipelago without an Ender Dragon |

Your existing worlds are not changed. All players may use `world enter` and `world leave`, except during a fight. If you want players to enter in another way, for example
through a portal or an NPC, set `guide.travel-for-everyone: false` in `config.yml`. After that, only players with the permission `burfinal.command.world.enter` can use it.

Nether portals that are built inside a BurFinal world lead to the **vanilla** Nether, and from there back to the vanilla Overworld. That is how Minecraft treats additional worlds.

### Servers that already have a world

The BurFinal worlds are added next to the old ones. If you have used version 0.1.0, the test world `burfinal:poc` is no longer created, and its folder may be deleted
after a backup.

### Do not switch it off once it is in use

Minecraft records additional worlds in `level.dat`. If `worldgen.enabled: false` is set, or the plugin is removed, on a server that has already used these worlds, the server
**may refuse to start**. This has not been tested. The guide for version 0.1.0 suggested that setting as a way out; for worlds that matter, that advice is withdrawn.

If you do want to remove BurFinal: send all players home, stop, back up the whole world folder, remove the plugin, and then try to start. If that fails, restore the backup
together with the plugin.

## 3. Configuring world generation

All of this is read when the server starts and only applies to **new chunks**. Changing it after the world has been explored creates straight cliffs along the border of the old chunks.

| What you set | Where |
|---|---|
| How extreme it is | `config.yml` > `worldgen.profile`: `DEFAULT`, `DRAMATIC`, `EXTREME` |
| The numbers of each profile | `worldgen/profiles.yml` |
| Distance between structures, size of biomes, disabled biomes | `worldgen/dimensions/*.yml` |
| The chance of a single structure | `structures/**` > `placement.weight` or `enabled: false` |

To create a world again: stop, back up, delete **only** the folder of that world (`/burfinal worldgen status` shows where it is), and start. The data in `burfinal.db`
about that world, for example chests that were opened, remains; new chests get new content.

To reduce the load of exploring players, generate the world in advance with a pre-generator plugin such as Chunky, and limit its size with a world border.

## 4. Commands

The alias is `/bf`. All commands have tab completion.

### Players

| Command | What it does | Permission |
|---|---|---|
| `/burfinal guide` | Guide book: first steps, all bosses and what they need, the story | `burfinal.command.guide` |
| `/burfinal track <structure>` | An arrow to the nearest boss building; `track stop` switches it off | `burfinal.command.track` |
| `/burfinal journal` | Structures and biomes you have discovered | `burfinal.command.journal` |
| `/burfinal rewards` | Collect rewards that did not fit into your inventory | `burfinal.command.rewards` |
| `/burfinal world leave` | Go home from a BurFinal world | `burfinal.command.world.leave` |
| `/burfinal world enter <overworld\|nether\|end>` | Enter a BurFinal world | everybody, or `burfinal.command.world.enter` if `guide.travel-for-everyone: false` |

### Bosses and fights

| Command | What it does | Permission `burfinal.admin.` |
|---|---|---|
| `/burfinal list <bosses\|active\|encounters\|schedules> [page]` | Lists | `list` |
| `/burfinal info <boss\|fight>` | Details | `info` |
| `/burfinal spawn <boss> [x y z] [world]` | Spawn a boss | `spawn` |
| `/burfinal despawn <boss\|fight\|all>` | Remove it without rewards | `despawn` |
| `/burfinal encounter <start\|stop> <id>` | Start or stop a fight | `encounter` |
| `/burfinal give <item> [amount] [player]` | BurFinal items | `give` |
| `/burfinal dungeon list` | List of dungeons | `dungeon.list` |
| `/burfinal dungeon enter <dungeon> [player\|party]` | Go to the entrance of a dungeon | `dungeon.enter` |
| `/burfinal dungeon reset <dungeon\|instance>` | Make a dungeon playable again | `dungeon.reset` |

### Structures, loot, and worlds

| Command | What it does | Permission `burfinal.admin.` |
|---|---|---|
| `/burfinal structure list [dimension\|world] [page]` | A list, or those already found in one world | `structure.list` |
| `/burfinal structure info <structure>` | Details and markers | `structure.info` |
| `/burfinal structure locate <structure> [radius]` | Find the nearest one | `structure.locate` |
| `/burfinal structure spawn <structure> [world] [x y z] [rotation] [preview]` | Build it; `preview` only checks | `structure.spawn` |
| `/burfinal structure remove <instance>` | Remove one that was built by command, and restore the ground | `structure.remove` |
| `/burfinal structure repair` | Repair the building you are standing in; the reply says how many blocks were wrong | `structure.repair` |
| `/burfinal loot status [instance]` | When chests are refilled | `loot.status` |
| `/burfinal loot reset <instance\|profile>` | Refill them now | `loot.reset` |
| `/burfinal discover <player> <structure>` | Mark it as discovered | `discover` |
| `/burfinal biome <list\|info\|locate\|reload>` | Biomes | `biome.list`, `biome.info`, `biome.locate`, `biome.reload` |
| `/burfinal worldgen status [world]` | Whether world generation works | `worldgen.status` |
| `/burfinal worldgen validate` | Check all biomes and structures | `worldgen.validate` |
| `/burfinal world create` | Explains how the worlds are created; changes nothing | `world.create` |

### Other

| Command | What it does | Permission `burfinal.admin.` |
|---|---|---|
| `/burfinal status` | Server, integrations, database, amount of content, load per tick, who uses the resource pack | `status` |
| `/burfinal reload` | Read all files again | `reload` |
| `/burfinal debug <on\|off>` | Detailed messages in the console | `debug` |

Two permissions have no command: `burfinal.admin.loot.break` (break structure chests) and `burfinal.admin.build` (build in an arena during a fight).

Admin commands that change something are recorded in the database, with who ran them, when, and the result.

## 5. Rules worth knowing

- **Who gets rewards:** everybody who contributed enough through damage, taking hits, completing tasks, and time in the fight. The limits are in `config.yml` > `contribution`.
- **Rewards are given once.** If an inventory is full, the items drop and only their owner can pick them up, or they are kept for `/burfinal rewards`
  (`rewards.full-inventory: KEEP`). If the server crashes at the very moment a reward is handed over, that reward may be lost, but it is never doubled.
- **Losing or running away.** The boss stops and keeps its health for the time set in `rules.pause-limit`, then it disappears. Its place can be used again after the cooldown.
- **Altars, seals, and inscription stones** cannot be destroyed by players or explosions. The exception: creative mode with the permission `burfinal.admin.build`.
- **Buildings that nature has damaged** are repaired when a player comes closer. Only the wrong blocks are replaced, a few at a time. This also brings the fixes of a new
  version to old worlds. A building that players have already spent a long time in is only repaired if its altar, seal, or inscription is missing; that also restores blocks
  that players have changed in that building. Otherwise, only half beds are removed there. If a player's chest with items is inside, the building is left alone and the
  reason is written to the console. Buildings that were taken apart do not come back. To switch this off: `exploration.repair-structures: false`.
- **Dungeon doors are never locked**, so that no player can be trapped.
- **A party** is a Minecraft scoreboard team (`/team`).
- Skill attacks ignore the short immunity after a normal hit. Totems, armor, shields, and enchantments still count, except for skills marked with `ignore-armor`.
- **Structure chests** have their own content for every player and are refilled after some time. Chests that players have placed are never touched.
- **Biome hazards** (heat, spores, and so on) can be switched off with `exploration.biome-hazards: false`.

## 6. Hints for players

| When | What the player sees |
|---|---|
| Joining for the first time | One message that the BurFinal worlds exist, and how to get there |
| Entering a BurFinal world for the first time | The book **Wanderer's Guide**. If it is lost, `/burfinal guide` opens the same book |
| Arriving at a boss building | A message: who the boss is, which altar to click, which item is needed, and which boss drops it |
| Near an altar | A floating sign that can be seen through walls. After the boss is defeated, the sign counts down |
| Holding a key item, for example a Rift Shard | Right-click the air: an arrow to the place where the item is used |
| Buildings without a boss | 41 of them have an inscription stone to read. Inscriptions that have been read are added to the book |

Each of these can be switched off in `config.yml` > `guide`. The content of the book, the stories, and the inscriptions are in `guide.yml`, and the other messages are in
`messages.yml` > `guide`. All of it is in English, like every other message, and may be translated right in those files. The list of bosses in the book is created from the
content, so bosses and buildings that you change also change in the book.

The arrow can only search in the world the player is in, up to 12,000 blocks. Searching in an area that has never been generated takes time, so every player may only search
once per 20 seconds (`guide.tracker-cooldown`).

## 7. Rewards from other plugins

**BurEnchant books** are in structure chests if BurEnchant is installed. The rarer the structure, the more often there is a book, and the better it is:

| Structure | Chests with a book | Rarity |
|---|---|---|
| Common | 30% | COMMON, RARE |
| Uncommon | 45% | COMMON, RARE, EPIC |
| Rare | 60% | COMMON, RARE, EPIC |
| Epic | 75% | RARE, EPIC, SAINT |
| Legendary | 90% | RARE, EPIC, SAINT |
| Mythic | 100% | EPIC, SAINT |

These numbers belong to BurFinal, so there is nothing to set up in BurEnchant. Change them in `config.yml`, then run `/burfinal reload`:

```yaml
loot:
  enchantment-books:
    common: 30
    mythic: 100
```

SUPREME is not in the chests, because in BurEnchant that rarity is only sold by librarians. Enchantments that are disabled in BurEnchant do not appear, and new ones appear by themselves.
BurFinal **cannot** see the setting `looting: false` of a single enchantment. Which rarities come out is set through `weight` in `loot/tables/books_*.yml`, see
[KONTEN-YAML.md](KONTEN-YAML.md#chest-loot-loottables-and-lootprofiles). Chests that somebody has already looked into only change when they are refilled, or after
`/burfinal loot reset`.

**Boss rewards** contain no Akashic weapons, BurEnchant books, or commands (such as money) by default. Examples of how to add them are in
[KONTEN-YAML.md](KONTEN-YAML.md#rewards-rewards). A command can only be run if you have written it into `config.yml` yourself:

```yaml
rewards:
  commands:
    coins: "eco give {player} 500"
```

BurFinal has no direct connection to Vault yet. The command above is the way to give money.

## 8. WorldGuard

| Flag | `deny` means |
|---|---|
| `burfinal-bosses` | Bosses cannot appear in this region |
| `burfinal-blocks` | Skills do not place temporary blocks in this region |
| `burfinal-hazards` | Biome hazards (heat, spores, and so on) do not affect players in this region |

Example: `/rg flag spawn burfinal-bosses deny`. The default is `allow`. This part has only been matched with the WorldGuard API, it has **not been tried with a running WorldGuard**.

## 9. PlaceholderAPI

`%burfinal_bosses%`, `%burfinal_encounters%`, `%burfinal_boss%`, `%burfinal_boss_health%`, `%burfinal_boss_health_percent%`, `%burfinal_boss_phase%`,
`%burfinal_share%`, `%burfinal_structures_found%`, `%burfinal_structures_all%`, `%burfinal_biomes_found%`, `%burfinal_biomes_all%`, `%burfinal_structure%`.

## 10. Updating BurFinal

1. Stop the server. Back up the worlds **and** `plugins/BurFinal/`.
2. Replace the JAR, then start.
3. Content files that you have not changed are updated. Those that you have changed are left alone.
4. `burfinal.db` is updated automatically. An old version refuses a database from a newer version, so that nothing gets damaged.
5. `/burfinal worldgen validate`.

## 11. Troubleshooting

| Symptom | Cause and solution |
|---|---|
| The server stops with `Registry loading errors` or `Failed to load datapacks` | The world generation data was refused. Keep `logs/latest.log`. If you have just changed `worldgen/` or `structures/`, restore those files. |
| `[PROBLEM] Datapack disabled` | `/datapack enable "BurFinal/worldgen"`, then restart. |
| `[PROBLEM] World ... not loaded` | Restart once more. If it stays the same, send the log. |
| `/burfinal reload` refuses | The message names the file, the key, and the reason. The old settings stay active until it is fixed. |
| A boss cannot appear | The reply to the command gives the reason. Usually it is a limit in `limits`, a cooldown, a WorldGuard region, or a lack of space. |
| A boss does nothing | `/burfinal debug on`, then look at the console. Usually the player is in creative or spectator mode. |
| No reward | The contribution was below `contribution.least-share` or `least-time`, or the dungeon's `lockout` is still running. |
| There is no altar | Stand inside the building, then `/burfinal structure repair`. If it is refused, the reply gives the reason. |
| The guide book cuts off text | A paragraph in `guide.yml` is longer than about 230 letters. Split it in two. |
| A structure cannot be found | Enter its world first, then `/burfinal structure locate <id>`. Rare ones can be more than 10,000 blocks away; see [KATALOG.md](KATALOG.md). |
| An integration says `does not work` in `/burfinal status` | Its version does not match. BurFinal keeps running without that plugin. |
| High MSPT | `/burfinal status`, row `Time per tick`: how many milliseconds BurFinal needs, and how many the whole server needs. If BurFinal's part is small, the cause is something else: record it with `/spark profiler start --timeout 60`. |
| Lag while exploring | Pre-generate the world, increase `spacing`, or choose the profile `DEFAULT`. |
| Lag during fights | Lower `limits.*`, then record with `/spark profiler start --timeout 60`. |

When you report a problem, include `logs/latest.log` and the output of `/burfinal status`.
