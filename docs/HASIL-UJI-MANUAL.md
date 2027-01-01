# Manual test results

Filled in by the project owner. The results of the automated tests are in [HASIL-UJI-OTOMATIS.md](HASIL-UJI-OTOMATIS.md).

## Versions 0.9 to 0.12: testing in progress

What is already filled in comes from nine screenshots of version 0.9.0, and from five screenshots and the message "1, 2, 3 fine" from the project owner for version
0.10.0. Parts G and H **have never been tried in the game**: 0.11.0 was never installed, and 0.12.0 contains both.

- Date: December 31, 2026 and January 1, 2027
- Server and build: Paper 1.21.11 build 133
- Java: 21.0.13.1.1
- Seed: `11` (so that the coordinates in [LOKASI-UJI.md](LOKASI-UJI.md) match)
- Other plugins: Akashic, BurCore, BurEnchant, BurPath, ResourcePackManager

**Preparation.** A test server with a new world folder, `level-seed=11` in `server.properties`, and `BurFinal-0.12.0.jar` in `plugins/`. Make yourself an operator.

Simply write `passed` or `failed`. If something failed: a screenshot, the coordinates, and `logs/latest.log`.

### A. Server (5 minutes)

| # | What to check | How | Passed if | Result |
|---|---|---|---|---|
| 1 | The plugin starts | Read the console | No `ERROR`, every line of the report is `[OK]` | passed |
| 2 | Status | `/burfinal status` | Storage and world generation are green, the other installed plugins show `works` | passed. Storage and world generation green, 4 plugins `works` |
| 3 | Everything is registered | `/burfinal worldgen validate` | No problems | passed. 65 biomes, 152 structures, 59 loot profiles found |
| 4 | Survives a restart | `stop`, then start again | Rows 1 and 2 are still the same, the BurFinal worlds are still there | |
| 5 | World settings | Set `worldgen.profile: DEFAULT`, restart, check the console, then set it back to `EXTREME` and restart | The console mentions the profile DEFAULT, no errors | |

### B. World (20 minutes)

Enter with `/burfinal world enter overworld` (then `nether`, `end`), switch to spectator, and use the `/tp` commands from [LOKASI-UJI.md](LOKASI-UJI.md).

| # | What to check | Passed if | Result |
|---|---|---|---|
| 6 | 10 main biomes | The terrain fits its description in [KATALOG.md](KATALOG.md), sky and water have their own color, no broken parts | |
| 7 | Sky color of the Void Wastes | Dark purple (**turn shaders off first**) | passed. The sky of the Void Wastes is purple in a screenshot of version 0.10.0 |
| 8 | The rest of the Overworld | Several biomes from the table look different from each other | passed. Obsidian Divide, Celestial Monolith Fields, Cloudsea Plateaus, and Shattered Sky Archipelago are clearly different |
| 9 | Nether without a roof | You can fly freely, there is a lava ocean, no bedrock above | |
| 10 | End | An archipelago, no Ender Dragon | |
| 11 | Structures on the ground | Visit 5 from the table: complete, standing on the ground, the doors can be entered | partly, 1 of 5. Fallen Hero Memorial is complete and stands on the ground (X 4626, Z 807) |
| 12 | Structures in the sky and underground | Visit `gravity_anomaly_station` (End, in the sky) and `abandoned_mine_complex` (Overworld, underground): complete and accessible | partly. The village on a floating island is complete (X 4461, Y 205, Z 497), and so is `abandoned_mine_complex` underground. `gravity_anomaly_station` not yet |
| 13 | Discovery message | In survival mode, approach a new structure: the title appears once | partly. Title and chat message appear (while flying). Not checked yet whether only once |
| 14 | Chests | Open several structure chests: they are filled, and sometimes contain a BurEnchant book that can be applied to an item. A second player gets their own content | partly. Filled, with a BurEnchant book (Harpoon I), and the message says 7 hours 59 minutes until the refill. **The books were too rare**, fixed in 0.11.0. Second player not checked yet |
| 15 | Going home | `/burfinal world leave` takes you back to where you were | |
| 16 | Load | Fly to new areas for 5 minutes, then `/mspt` | MSPT is below 50 again after you stop | **failed in 0.10.0**: MSPT 178. Fixed in 0.12.0, see rows 53 to 55 |

### C. Bosses (20 minutes)

Survival mode with diamond armor. `/burfinal spawn <id>` in a wide open place.

| # | What to check | Boss | Passed if | Result |
|---|---|---|---|---|
| 17 | Fighting | `null_herald` | The boss bar appears, the boss moves and attacks | passed |
| 18 | Skill warnings | `null_herald` | Marks appear on the ground before an attack, and leaving the marks means you are not hit | passed |
| 19 | Phases | `null_herald` | Below 45% there is a message, a sound, and new skills | passed |
| 20 | Rewards | `null_herald` | Rewards and a summary after the victory, only once | passed. "Your part: 38%", 4 items and 189 XP: diamond, crying obsidian, rift shard |
| 21 | Model made of blocks | `prism_golem` | The body is in one piece without gaps, faces you, and moves | |
| 22 | Large boss | `winter_sovereign` | Feels hard but fair. Write down skills that hurt too much or cannot be avoided | |
| 23 | Flying boss | `aerial_sentinel` | It flies, and can still be hit | |
| 24 | Blocks come back | `winter_sovereign` | Ice or blocks from skills are gone after the fight | |
| 25 | Running away | any | Go far away: the boss stops. Come back: it still has the same health | |
| 26 | Server stops during a fight | any | `stop` in the middle of a fight, start again: no boss or blocks are left behind | |

### D. Dungeons and altars (15 minutes)

| # | What to check | How | Passed if | Result |
|---|---|---|---|---|
| 27 | Altar | Bring an ender pearl to the altar of a Rift Obelisk, click | The Null Herald appears | passed |
| 28 | Dungeon | `/burfinal dungeon enter null_temple`, `/burfinal give rift_shard 2`, then click the altar inside | The title of the dungeon appears on entering, the shards are used up, the boss appears | **failed in 0.10.0**: the title appeared, but there was no altar. It was buried by a rock from the neighbouring chunk. Fixed in 0.11.0, see row 45 |
| 29 | Doors | Try to leave during a fight | You can always get out | |
| 30 | Build it yourself | `/burfinal structure spawn rift_obelisk`, then `/burfinal structure remove <instance>` | The building appears, and afterwards the ground is as it was before | partly. The building appears. Removing it not checked yet |

### E. Other plugins and resource pack (if used)

| # | What to check | Passed if | Result |
|---|---|---|---|
| 31 | BurPath, BurEnchant, Akashic | Their damage and skills still work on bosses | |
| 32 | WorldGuard: `/rg flag <region> burfinal-bosses deny` | `/burfinal spawn` is refused in that region | |
| 33 | WorldGuard: `/rg flag <region> burfinal-hazards deny` | Heat or spores of a biome do not hurt in that region | |
| 34 | PlaceholderAPI: `/papi parse me %burfinal_bosses%` | Shows a number | |
| 35 | Purpur 1.21.11 | Part A passes | |

### F. Boss models (15 minutes)

Install the pack first: [how to do it](RESOURCE-PACK.md#2-installing-the-pack). Compare with the [preview image](pratinjau-boss.png).

| # | What to check | How | Passed if | Result |
|---|---|---|---|---|
| 36 | The pack is recognized | `/burfinal status` | The row `Boss models` counts you | passed |
| 37 | Shape and color | `/burfinal spawn pale_huntress`, then `null_herald`, `astral_smith`, `dying_sun`, `winter_sovereign` | Same as in the image, no purple and black cubes, no separated parts | passed |
| 38 | The real creature is hidden | The same bosses, also from up close | No armor, weapon, or mob body can be seen along with the model | passed |
| 39 | Glowing eyes | `null_herald`, `void_stalker`, `shardwing`, `crown_of_the_tempest` | The eyes of the Enderman, Spider, Phantom, or Breeze do not shine through the model | passed |
| 40 | Movement | Run around any boss | The head turns first and the body follows, it walks smoothly, and it moves when it attacks | passed |
| 41 | Phases | `first_bloom` or `magma_tyrant` until the last phase | Its look changes | |
| 42 | Without the pack | A second player without the pack stands near you | They see a boss made of blocks and can fight it | |
| 43 | Arriving later | The boss is already alive when you join the server | The boss looks complete | |
| 44 | Teleporting | `outer_dark`, fight for a while | When the boss changes its place, the whole model comes along | |

### G. Hints for players and repaired buildings (15 minutes, new in 0.11.0)

Best tried with an account that is **not** an operator, so that you see exactly what a normal player sees.

| # | What to check | How | Passed if | Result |
|---|---|---|---|---|
| 45 | The altar of the Null Temple is back | In the same world as last time (seed 11): `/burfinal dungeon enter null_temple` | The altar and the sign "Altar" are there, and `2 × Rift Shard` is written on it. The console says `burfinal:null_temple ... is whole again` | |
| 46 | Fight in the Null Temple | Click the altar with 2 Rift Shards | The Hollow Sovereign appears | |
| 47 | Invitation | Join with an account that has never been in a BurFinal world | One message about the three worlds, only once | |
| 48 | Book | Enter with `/burfinal world enter overworld` | You get the Wanderer's Guide. Every page is readable, no text is cut off, and the links can be clicked | |
| 49 | Arrow | Click one of the buildings in the book, or right-click the air with a Rift Shard | The arrow above the hotbar points in the right direction until you arrive | |
| 50 | Load of a search | While the arrow searches for a building far away, look at `/mspt` | The server never noticeably stops | |
| 51 | Inscription | `/burfinal structure locate void_gate_ruins`, then click the stone | The text appears in the chat and on the last pages of the book | |
| 52 | BurEnchant books | Open about 10 **new** chests | About half of them contain a book, more often in rare buildings | |

### H. Buildings and server load (30 minutes, new in 0.12.0)

Buildings in chunks that **have already been generated** are only repaired if players have not spent long there. To see the real result, use a new world folder
(`level-seed=11`), or go to an area that nobody has visited yet.

| # | What to check | How | Passed if | Result |
|---|---|---|---|---|
| 53 | Searching for a building | `/burfinal structure locate null_temple`, while watching `/mspt` | No spike, and the position is exactly at the building | |
| 54 | Building and removing | `/burfinal structure spawn worldtree_hollow` in a wide place, then `/burfinal structure remove <instance>` | The building appears bit by bit, the server keeps running smoothly, and the ground comes back | |
| 55 | Load of BurFinal | `/burfinal status` after playing for a few minutes | `Time per tick` is only a few milliseconds, and the console has no warning about the time per tick | |
| 56 | Beds | In the Nether: `/burfinal structure locate lost_expedition_station` | All beds are complete. In old buildings, half beds are gone | |
| 57 | Inscription stone | The lodestone in `broken_portal_nexus` | There is a sign "Inscription", and the story appears when you click it. It is not meant to be an altar | |
| 58 | 8 dungeons | `/burfinal dungeon enter` for `null_temple`, `the_outer_dark_citadel`, `heart_of_the_end_sanctum`, `solar_crucible`, `the_first_flame_sanctum`, `crystalheart_sanctum`, `skygrave_citadel`, `the_drowned_dominion` | In all of them: the door is open, the altar is there, and the boss can be summoned | |
| 59 | Doors of buildings | Any 5 buildings on a slope or mountain | You can get in without digging, and there is no earth or tree inside the rooms | |

Most important if there is little time: **53, 54, 55, 58, 59**, then 45, 46, 48, 49, and 52.

---

## Version 0.1.0 (proof of concept)

**Conclusion of the project owner: passed.** The notes were written from three screenshots and the `latest.log`
(server started at 17:40) that the project owner sent. Still open at that time: the sky color and Purpur.

- Date: December 30, 2026
- BurFinal: 0.1.0
- Paper 1.21.11 build: 133 (`55000b1`), Linux
- Java: 21.0.13 (Azul Zulu)
- Seed: not recorded
- Other plugins on the server: Akashic, BurCore, BurEnchant, BurPath, ResourcePackManager
- Client: with shaders

| # | What to check | Result (passed / failed) | Notes, coordinates, screenshots |
|---|---|---|---|
| 1 | The plugin is loaded | passed | BurFinal is green in `/plugins`, together with 5 other plugins |
| 2 | The datapack is found | passed | Log: `Found the embedded datapack BurFinal/worldgen (COMPATIBLE)` |
| 3 | The datapack is enabled | passed | Log: `[OK] Datapack enabled` |
| 4 | The biome is registered | passed | Log: `[OK] Biome registered: burfinal:void_wastes`. The client HUD says "Void Wastes" |
| 5 | The biome is in the new world | passed | Seen around X 102 Z 55 and X 337 Z 171, with blackstone ground. The sky looks blue, probably because of the shaders. The purple sky is checked later |
| 6 | The terrain feature appears by itself | passed | Many leaning rocks with purple cracks at both places |
| 7 | The structure appears by itself | passed | An obelisk with 4 pillars, standing on the ground, near both places |
| 8 | No critical errors in the console | passed | No `ERROR` in the log, and no `WARN` from BurFinal or worldgen. Every line of BurFinal's report is `[OK]` |
| 9 | Still there after a restart | passed | Confirmed by the project owner. Log: `[OK] World burfinal:poc loaded` |
| 10 | Reasonable performance | passed | TPS 20.0 (15 minutes: 19.96). Ticks within 1 minute: median 1.1 ms, 95% below 3.1 ms, longest 30.1 ms |

Purpur 1.21.11 (separate from Paper): not tested yet.
