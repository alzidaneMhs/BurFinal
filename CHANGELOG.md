# Changelog

## 0.12.0 (unreleased)

Buildings, checked with the real engine of Minecraft: all 152 kinds, in the landscape in which they are generated.

- Fixed: trees, rocks and lakes could bury altars and chests. Buildings now come after everything that grows, and landmarks of neighbouring chunks keep off them.
- Fixed: on a slope, earth filled halls and closed doors. Rooms, arenas and the way to every chest and altar are free now, and there is a yard in front of the doors.
- Fixed: half beds, lanterns that hung on nothing, ladders without a wall, sand and gravel over holes, and plants on the wrong ground. In worlds that exist already, half beds disappear.
- Lava and water in Lavafall Citadel and Hanging Garden Sanctuary no longer run out.
- Buildings in existing worlds are still recognized. Those that nobody has visited yet are brought up to date when somebody comes closer.

Together with BurCore, damage that a player throws back at a boss during one of its skills, for example with the enchantment Reflect, no longer counts as the same kind as the
skill. Bosses that resist their own element took less of it, or nothing.

The server no longer has to wait for the plugin.

- Searching for a structure is calculated from the seed. `/locate` of Minecraft stops the server for up to a second and more. This concerns `structure locate`, `dungeon enter` and the
  arrow of the guide, which now also lead to the exact middle of a building.
- `structure spawn`, `structure remove` and `structure repair` work in small steps, at most 3 ms in every tick. If the server stops, they are finished first.
- Repairing compares every block and only replaces those that are wrong. It does not begin while there is a fight.
- `/burfinal status` shows how many milliseconds BurFinal needs in every tick and what for. If it is ever more than 25 ms, the console says so.
- Blocks that are changed for a while are not searched any more whenever a chunk is loaded.

The README and all pages in `docs/` are in English now.

## 0.11.0 (test version)

- Players are told what there is to do. `/burfinal guide` and the Wanderer's Guide, a book that everybody gets in the worlds of BurFinal, explain the first steps, list every boss with what
  it needs and who drops that, and tell the story of the ten rulers. Its texts are in `guide.yml`.
- Floating signs above altars and seals, visible through walls, and a message about what a building wants. 41 buildings without a boss have an inscription to read.
- `/burfinal track <structure>` shows the way to the closest building of a kind. So do the links in the guide, and a right-click with a key item such as a Rift Shard.
- Everybody can use `/burfinal world enter` unless a fight is going on. `guide.travel-for-everyone: false` keeps it to those with the permission.
- Fixed: rocks and trees of a neighbouring chunk could bury the altar or a chest of a building. Such buildings are made whole again when somebody comes closer, also in worlds that exist
  already. `/burfinal structure repair` does it at once, and `exploration.repair-structures: false` turns it off.
- Altars, seals and inscriptions cannot be broken or blown up any more.
- Many more books of BurEnchant: 30% of the chests in common structures have one, up to every chest in mythic ones. `loot.enchantment-books` in `config.yml` changes that.

## 0.10.0

- 52 bosses have their own models, textures and animations in the resource pack, with changes from phase to phase. The other seven are put together from blocks, as before.
- `visual.with-pack` in the file of a boss names its model for players with the resource pack. As soon as one of them is near, the model takes the place of the creature. Players
  without the pack see a simpler body made of blocks. If nobody has the pack, everything looks as it did.
- The resource pack is inside the plugin, which puts it into `plugins/BurFinal/`. BurFinal notices when ResourcePackManager delivers it. `policy: EXTERNAL` is for packs that something
  else sends to everybody.
- Models: `without-pack`, `looks`, `tilts` and `smooth`. `/burfinal status` shows how many players have the pack.
- Fixed: players who joined, or came from another world, while a boss was alive did not see those of its parts that have a model in the resource pack.
- Fixed: bosses that are phantoms pointed up when they looked down at somebody.

## 0.9.1

- Chests of structures can hold enchanted books of BurEnchant, from about 10% of the common chests to 42% of the mythic ones. Files in `loot/tables/` that nobody has changed are
  updated by themselves.
- `item: burenchant:random` with an optional `rarity` chooses any enchantment that BurEnchant has, in loot and reward tables.
- If the plugin that an item comes from is missing, a chest gets something else instead of one thing less.

## 0.9.0 (test version, 2026-12-31)

The whole plugin.

### World generation

- Three worlds, `burfinal:overworld`, `burfinal:nether` and `burfinal:end`, with 65 biomes (10 of them signature biomes) and 152 structures. The test world `burfinal:poc` of 0.1.0 is no
  longer created.
- `worldgen/` changes how extreme the terrain is, how far structures are apart, how large biomes are, and turns biomes off. No datapack has to be edited.

### Fights

- 59 bosses with 382 skills, 55 encounters and 8 dungeons, all in YAML files that can be changed and reloaded.
- Phases, threat, telegraphs, temporary hazards and blocks, scaling with the number of players, and damage caps.
- Rewards for everybody who has helped enough, exactly once per fight, stored until they are collected.
- Schedules, roaming bosses and fixed arenas.

### Structures and biomes

- Messages and progress when players find a structure or a biome for the first time, and `/burfinal journal`.
- Chests with loot for every player that are filled again after some time.
- Dangers of biomes, such as heat and spores, with ways to protect oneself.

### Models

- Bosses made of item displays that need no resource pack, with animations. An optional sample pack shows how to use own models.

### For administrators and developers

- Commands below `/burfinal` (`/bf`), each with its own permission. Changes are written into an audit log.
- Optional support for BurCore, BurPath, BurEnchant, Akashic, WorldGuard and PlaceholderAPI.
- `BurFinal-api-1.0.0.jar` for other plugins.

### Changed since 0.1.0

- `worldgen.enabled: false` is no longer recommended as a way out for worlds that matter. See the admin guide.

## 0.1.0

- Proof of concept for world generation: one JAR brings its own datapack through the Datapack Discovery API of Paper.
- The world `burfinal:poc` with the biome The Void Wastes, leaning void spires and the Rift Obelisk.
- `/burfinal worldgen status` and the same report in the console after every start.
- `worldgen.enabled` in `config.yml` turns the world generation off when a server does not start because of it.
