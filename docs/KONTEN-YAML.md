# Changing and adding content

All files are in `plugins/BurFinal/`. After a change, run `/burfinal reload`. If something is wrong, the console and the chat name the file, the key, and the
reason, and **all** of the old settings stay in use until it is fixed. A fight that is already running ends with the rules it started with.

The folder `worldgen/`, the part `placement` in `structures/`, and the part `worldgen` in `config.yml` are only read when the server starts, and they only apply to new chunks.

Default files that you have changed or deleted are never overwritten. Files that you have never changed are updated when you install a newer version of BurFinal. The
original versions are always in the folder `content/` inside the JAR.

## Notation used in every file

| Content | Example |
|---|---|
| ID | `burfinal:null_herald`. Without a prefix it means `burfinal:` |
| Time | `10t` (ticks, 20 per second), `4s`, `5m`, `6h`, `2d` |
| Range | `"4-7"` or `3` |
| Text | [MiniMessage](https://docs.papermc.io/adventure/minimessage/format/), for example `"<red>Watch out!"` |
| Color | `"#8A2BE2"` |

## Bosses: `bosses/`

```yaml
id: burfinal:stone_guardian
name: Stone Guardian
display-name: "<gray><bold>Stone Guardian"
category: MINI_BOSS                 # MINI_BOSS, DUNGEON_BOSS, RAID_BOSS, WORLD_BOSS, CUSTOM_BOSS
entity: {type: IRON_GOLEM, scale: 1.3}
attributes: {max-health: 400, attack-damage: 8, armor: 6, movement-speed: 0.27}
combat:
  mode: HYBRID
  damage-cap: {enabled: true, max-per-hit: 60, max-per-second: 150}
  resistances: {PROJECTILE: 0.3, MAGIC: -0.2}
  factors: {burpath:storm: 1.2}
ai: {profile: AGGRESSIVE_GUARDIAN}
skills: [stone_guardian/slam]
phases:
  - {id: calm, trigger: {type: HEALTH_PERCENT, value: 100}}
  - {id: angry, trigger: {type: HEALTH_PERCENT, value: 40}, modifiers: {speed-multiplier: 1.2}}
rewards: {table: burfinal:stone_guardian}
messages: {appears: "<gray>The stone in front of you stands up."}
```

- `combat.mode`: `VANILLA_ENHANCED` lets the creature fight on its own and adds skills. `HYBRID` uses Minecraft's movement with BurFinal's attacks.
  `FULLY_CUSTOM` controls everything itself.
- `resistances`: 0.3 means 30% less damage, -0.2 means 20% more damage, 1 means immune. Available: `MELEE`, `PROJECTILE`, `MAGIC`, `FIRE`, `FROST`,
  `SOUND`, `VOID`, `EXPLOSION`, `ENVIRONMENT`, and others that the error message lists if you mistype one.
- `factors`: multipliers for attackers with a certain path, weapon, or enchantment: `burpath:<path>`, `akashic:<weapon>`, `burenchant:<enchantment>`.
- `ai.profile`: `AGGRESSIVE_GUARDIAN`, `BERSERKER`, `CASTER`, `SKIRMISHER`, `SENTINEL` (does not move), `FLYER`. Each number can be replaced individually: `speed`,
  `preferred-range`, `melee-reach`, `melee-interval`, `skill-interval`, `decision-interval`, `defend-below`, `reposition-chance`, `hover-height`, and `threat`.
- `phases[].trigger.type`: `HEALTH_PERCENT`, `ELAPSED_TIME`, `PLAYER_COUNT`, `ADD_DEFEATED`, `SKILL_COMPLETED`, `CUSTOM_ENCOUNTER_EVENT`. If several phases
  qualify at the same time, the one with the higher `priority` wins.
- `phases[]` also has `skills` (replaces the list of the boss), `transition`, `actions`, `state` (for model parts), and `ai`.
- `scaling`: `health-per-player` and `damage-per-player` for every player after the first, up to `most-players`.
- `limit`: the highest number of this boss that may be alive at the same time.

## Skills: `skills/`

```yaml
skills:
  stone_guardian/slam:
    name: Slam
    avoid: Step back out of the circle.   # required for skills that hurt
    cooldown: 8s
    cast: 25t                             # time between the warning and the attack, at least 10t
    recover: 15t
    target: AREA_AROUND_BOSS
    area: {shape: CIRCLE, radius: 5}
    distance: "0-6"
    telegraph: {color: "#8a8a8a", sound: minecraft:block.stone.break}
    actions:
      - {type: DAMAGE, amount: 9, kind: [MELEE]}
      - {type: KNOCKBACK, strength: 1.1, lift: 0.4}
```

- `target`: `SELF`, `CURRENT_TARGET`, `NEAREST_PLAYER`, `FARTHEST_PLAYER`, `HIGHEST_THREAT`, `LOWEST_HEALTH_PLAYER`, `RANDOM_VALID_PLAYER`, `AREA_AROUND_BOSS`,
  `AREA_AT_TARGET`, `FIXED_LOCATION`, `ENCOUNTER_PARTICIPANTS`.
- `area.shape`: `CIRCLE`, `RING` (safe in the middle, `inner-radius`), `CONE` (`angle`), `LINE` (`width`), `CROSS` (`width`). The warning lines are drawn exactly on the border.
- `condition`: `health-below`, `health-above`, `players-min`, `players-max`, `adds-min`, `adds-max`. `interrupt-damage` makes it possible to interrupt a skill.
- Every action may have `delay`, `times`, `every`, and `chance`.

| Action | Important keys |
|---|---|
| `DAMAGE` | `amount`, `kind`, `percent-of-health`, `ignore-armor`, `at-edge`, `fire`, `freeze`, `on` |
| `EXPLOSION` | `amount`, `radius`, `at-edge`, `knockback`. Never destroys blocks |
| `HEAL`, `SHIELD` | `amount` or `percent`, `duration` |
| `APPLY_POTION_EFFECT`, `REMOVE_POTION_EFFECT` | `effect`, `duration`, `level`, `on` |
| `KNOCKBACK`, `LEAP`, `TELEPORT` | `strength`, `lift`, `pull` / `speed`, `back` / `to`, `distance` |
| `PROJECTILE` | `count`, `spread`, `speed`, `range`, `homing`, `gravity`, `pierce`, and `actions` on a hit |
| `CREATE_TEMPORARY_HAZARD` | `radius`, `arm`, `duration`, `every`, `at`, `count`, `follows-boss`, and `actions` |
| `SUMMON_ENTITY` | `entity`, `count`, `health`, `damage`, `equipment`, `most-alive`, or `boss` |
| `SET_BLOCK_WITH_REVERT` | `block`, `at`, `height`, `duration`, `most`. The original blocks always come back, even after the server has crashed |
| `MODIFY_BOSS_ATTRIBUTE` | `attribute`, `operation`, `value`, `duration` |
| `ADD_THREAT`, `REMOVE_THREAT` | `amount`, `force` |
| `PARTICLE`, `PLAY_SOUND`, `MESSAGE`, `TITLE`, `ACTION_BAR`, `LIGHTNING`, `ANIMATION`, `ENCOUNTER_EVENT` | Effects and events |

No action runs commands or code.

## Encounters: `encounters/`

They decide how a fight starts and ends.

- `trigger`: `DUNGEON_ENTRY`, `STRUCTURE_DISCOVERY`, `ROOM_CLEAR` (coming close is enough), `STRUCTURE_INTERACTION`, `BOSS_SUMMON` (click the block of the first stage),
  `WORLD_EVENT`, `WORLD_REGION`, `SCRIPTED`.
- `stages`: the steps before the boss, one after the other: `TOUCH`, `SEQUENCE`, `WAVES`, `BOSS`, `OPEN`, `WAIT`. `marker` selects the block: `altar`, `seal`, `relic`,
  `bell`, `key`, `gate`, `pylon`, `room`, `guard`. `/burfinal structure info <id>` shows which markers there are.
- `rules.on-empty`: `PAUSE` (the boss keeps its health), `DESPAWN`, `RESET`, or `CONTINUE`.
- `rules`: `least-players`, `party-required` (a party is a scoreboard team), `time-limit`, `cooldown`, `failure-cooldown`, `late-join-above`, `reconnect-grace`,
  `difficulty` (`EASY`, `NORMAL`, `HARD`, `NIGHTMARE`), `locks-loot`.
- `wards`: the boss is immune until all pylons are destroyed.

## Arenas: `arenas/`

The default arenas follow the size of their building. An arena in a fixed place, for example in the lobby, looks like this:

```yaml
id: burfinal:lobby_arena
world: minecraft:overworld
bounds: {from: [100, 60, 100], to: [150, 90, 150]}
spawn: [125, 64, 125]
edge: PUSH                # IGNORE, WARN, PUSH, or LEAVE
edge-after: 5s
closed: true              # whoever arrives after the start does not take part
building: false
cooldown: 30m
```

Then create an encounter that uses it, and start it with `/burfinal encounter start burfinal:lobby_duel`:

```yaml
id: burfinal:lobby_duel
boss: burfinal:stone_guardian
trigger: SCRIPTED
arena: burfinal:lobby_arena
delay: 5s
rules: {on-empty: RESET, time-limit: 10m, cooldown: 0s}
```

## Rewards: `rewards/`

```yaml
id: burfinal:stone_guardian
guaranteed:
  - {experience: "100-200"}
  - {item: minecraft:diamond, amount: "1-3"}
bonus-rolls: "1-2"
bonus:
  - {item: minecraft:golden_apple, weight: 10}
  - {item: akashic:echo_saber, weight: 1}                       # Akashic weapon
  - {item: burenchant:lifesteal, enchant-level: 2, weight: 2}   # BurEnchant book
first-clear:
  - {command: coins, chance: 0.5}                               # a name from rewards.commands in config.yml
cooldown: 0s
```

Every player who contributed enough gets their own roll. `minimum-share` limits a reward to those who contributed at least that share, `per-encounter` limits
the number for everybody together.

The default boss rewards **deliberately contain no** Akashic weapons and BurEnchant books, so that you decide how rare they are.

## Chest loot: `loot/tables/` and `loot/profiles/`

- `mode`: `PER_PLAYER` (everybody has their own content), `PER_PARTY`, or `SHARED`.
- `reset.mode`: `INSTANCE` (every building has its own time), `GLOBAL_PROFILE` (all buildings with this profile at once), or `DAILY_WINDOW` (every day at `time`).

BurEnchant books can be chosen one by one, or at random from one rarity (`COMMON`, `RARE`, `EPIC`, `SAINT`, `SUPREME`):

```yaml
id: burfinal:library
entries:
  - {item: minecraft:book, weight: 10, amount: 1-3}
  - {item: burenchant:random, rarity: EPIC, weight: 3}         # any EPIC book, random level
  - {item: burenchant:random, weight: 1}                       # any book, including SUPREME
  - {item: burenchant:lifesteal, enchant-level: 2, weight: 1}  # exactly this book
```

The default chests need no change in the tables: `enchantment-books: RARE` in `loot/profiles/` means "one extra book with the chance `rare` from `config.yml` >
`loot.enchantment-books`", and the book comes from `loot/tables/books_rare.yml`. Delete that line from a profile if its chests should not contain books.

`burenchant:random` also works in `rewards/`. Without BurEnchant, the chest draws something else instead.

A reset only refills the chests of structures. Chests that players have placed are never touched.

## Structures, terrains, dungeons, schedules, items

- `structures/`: name, discovery message, loot profile, and `placement` (`enabled`, `weight`, `biomes`). The shape of the building is inside the JAR.
  **Careful:** if `placement.biomes` contains a vanilla biome, for example `minecraft:plains`, the structure also appears in the normal world.
- `terrains/`: messages, XP for the first visit, hazards (`hazards`), and roaming bosses (`roaming-bosses`).
- `dungeons/`: links a structure to an encounter, the text on entering, and `lockout` (time between rewards, per player).
- `spawns/`: bosses at certain hours (`times`, `days`), at regular intervals (`every`), or while players are in an area (`trigger: WORLD_REGION`).
- `items.yml`: custom items, used as `burfinal:<name>`. `guide` is the guide book for players.

## Guide book and story: `guide.yml`

- `first-steps` and `tale`: one line per paragraph.
- `stories`: one story per biome. It only opens in the book after the player has discovered that biome.
- `inscriptions`: the text of the inscription stone per structure. Only structures with a marker `relic` (see `/burfinal structure info <id>`) have such a stone.
- `inscription-experience`: XP for reading an inscription for the first time.

A paragraph has to fit on one page of the book, about 230 letters. The pages are bright, so use dark colors. Chapter titles and altar signs are in `messages.yml` > `guide`.
