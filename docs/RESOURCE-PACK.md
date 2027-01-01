# Boss models and resource pack

Every boss has its own look: 52 with a model and texture in the resource pack, and 7 whose bodies are made of Minecraft blocks (the Prism Golem uses both).

![The 52 bosses with a model in the resource pack](pratinjau-boss.png)

This image was made by `tools/preview_models.py`, it is not taken from the game.

The resource pack is optional. Without it, all bosses can still be seen and fought, and give the same rewards. Only their look is different.

## 1. Who sees what

| Situation | What can be seen |
|---|---|
| No player with the pack is near the boss | The Minecraft creature with its equipment or decorations, as in earlier versions |
| A player with the pack is within 128 blocks | That player sees the new model. Other players there see a simple shape made of blocks |
| The 7 bosses made of blocks | Always the body made of blocks |

Why players without the pack do not keep seeing the creature: Paper can only hide a creature from **all** players at once. If the creature stayed visible,
players with the pack would see two bosses on top of each other. The look of a boss does not change back in the middle of a fight.

This is set in the file of the boss, under `visual`:

| `mode` | What can be seen | Example among the defaults |
|---|---|---|
| `VANILLA` | A normal Minecraft creature, possibly with its own size and equipment | `bosses/mini/pale_huntress.yml` |
| `HYBRID` | A Minecraft creature, with decorations attached to its body | `bosses/mini/null_herald.yml` |
| `RESOURCE_PACK_MODEL` | The creature is invisible and replaced by a body made of parts | `bosses/dungeon/prism_golem.yml` |

```yaml
visual:
  mode: HYBRID                             # without the pack
  model: burfinal:null_herald              # a file in the folder models/, not needed for VANILLA
  with-pack: burfinal:null_herald_pack     # a file in the folder models/pack/, used as soon as a player with the pack is near
```

Delete the line `with-pack` if a boss should look like a Minecraft creature for everybody.

The parts are item displays. Players cannot hit them, pick them up, or bump into them. Whether an attack hits is always decided by the real creature
(`entity.width` and `entity.height`). The creature's armor and weapons are hidden while the model from the pack is in use, but they still work.

If a model cannot be attached, for example because it has more parts than `limits.model-parts-per-boss`, the boss appears as its real creature and the console says
why. No boss ever becomes invisible.

## 2. Installing the pack

`BurFinal-ResourcePack.zip` (1.4 MB) appears in `plugins/BurFinal/` by itself when the server starts. Choose **one** way.

### With ResourcePackManager

1. Copy `plugins/BurFinal/BurFinal-ResourcePack.zip` to `plugins/ResourcePackManager/mixer/`.
2. `/rspm reload`, then leave the server and join again.
3. `/burfinal status`. The row `Boss models` has to count you, for example `1 of 1 players have the resource pack`.
4. `/burfinal spawn pale_huntress`.

`packs.yml` needs no change (`policy: DISABLED`). BurFinal recognizes the merged pack and checks whether its models are in there. **Repeat steps 1 and 2
every time you update BurFinal.**

### With your own address

1. Upload the ZIP to a place from which it can be downloaded directly, without a login and without a page in between. BurFinal does not provide hosting.
2. Fill in `plugins/BurFinal/resourcepacks/packs.yml`:
   ```yaml
   burfinal:visuals:
     policy: OPTIONAL
     version: 2
     url: "https://your-address/BurFinal-ResourcePack.zip"
     sha1: ""        # empty = the unchanged default file
     prompt: "<gray>The bosses of BurFinal have their own models. Do you want to see them?"
   ```
3. `/burfinal reload`, then leave the server and join again.
4. Accept the pack, then `/burfinal spawn pale_huntress`.

| `policy` | What happens |
|---|---|
| `DISABLED` | The pack is not offered (default). Also for ResourcePackManager |
| `OPTIONAL` | Players are asked and may decline |
| `REQUIRED` | Players who decline are kicked by Minecraft. Only use this after you have tried the address yourself |
| `EXTERNAL` | Something else sends the pack to all players, for example `resource-pack` in `server.properties`. BurFinal assumes that every player has the pack, and those who do not will see purple and black cubes |

Minecraft 1.21.11 can load several packs at once, and the file names of BurFinal do not clash with Akashic or BurEnchant.

If you change the content of the ZIP, enter the new `sha1` every time the file at that address changes. `version` only goes up if new models need it.

## 3. Making your own model with Blockbench

There are examples to copy in the folder [`resourcepack/`](../resourcepack). The JSON files in `models/item/` can be opened in Blockbench directly.

The models of the 52 default bosses are made by a script: their shapes, colors, and movements are in `tools/burgen/looks_*.py`. After a change, run `python tools/build_fights.py`
and `python tools/build_pack.py`. For a preview: `python tools/preview_models.py image.png null_herald --views front,back`.

1. In Blockbench, create a new model of the type **Java Block/Item**. Other types, such as *Modded Entity*, cannot be used.
2. Rules for the shape:
   - All cubes are between -16 and 32.
   - The center of a part is `8, 8, 8`. That is where the part is attached and around which it turns.
   - **North** is the front of the boss.
   - A size of 16 in Blockbench is 1 block, before it is multiplied by `scale` in the model file.
   - Parts that move on their own (head, arms) have to be separate models.
3. Textures have a size that is a multiple of 16, in PNG format.
4. **File > Export > Export Block/Item Model** to `assets/burfinal/models/item/name.json`, then save the texture in `assets/burfinal/textures/item/`.
5. Check the part `textures` in the JSON. It has to say `burfinal:item/texture_name`, not the name of a file on your computer.
6. Create `assets/burfinal/items/name.json`:
   ```json
   {"model": {"type": "minecraft:model", "model": "burfinal:item/name"}}
   ```
7. Use it in a BurFinal model file: `item-model: burfinal:name`.
8. ZIP the **content** of the folder, so that `pack.mcmeta` is at the top level and not inside another folder. `gradlew resourcePack` does this for the folder `resourcepack/`.
9. Calculate the hash: `Get-FileHash BurFinal-ResourcePack.zip -Algorithm SHA1`.

`pack.mcmeta` for Minecraft 1.21.11 uses format 75:

```json
{"pack": {"description": "Models of BurFinal bosses", "min_format": 75, "max_format": 75}}
```

Keep the `.bbmodel` file for later changes. Minecraft does not read it.

## 4. Model files

One file per model in `plugins/BurFinal/models/`.

```yaml
id: burfinal:example
resource-pack: {pack-id: burfinal:visuals, least-version: 2}   # only if there is an item-model
view-range: 1.5
parts:
  - {id: body, item: minecraft:stone, position: [0, 1.5, 0], scale: [1, 1.2, 0.6]}
  - {id: head, parent: body, item: minecraft:gold_block, item-model: burfinal:my_head, position: [0, 1, 0], pivot: [0, -0.4, 0]}
animations:
  idle:
    length: 40t
    loop: true
    tracks:
      head:
        - {at: 0t, rotation: [0, 0, 0]}
        - {at: 20t, rotation: [0, 12, 0]}
        - {at: 40t, rotation: [0, 0, 0]}
```

| Key of a part | Meaning | Default |
|---|---|---|
| `id` | Name, only once per model | required |
| `parent` | The part it follows. It moves and turns along, but does not grow along | - |
| `item` | A Minecraft item or block. If there is an `item-model`, this is what players without the pack see | - |
| `item-model` | A model in the resource pack, only for players who have loaded the pack | - |
| `without-pack` | `position` (from the center of the part) and `scale` for `item`, if its size differs from the `item-model` | same as the part |
| `position` | In blocks, from the center of the `parent`, or from the feet of the boss. The order is left, up, front. At most 32 away | `[0, 0, 0]` |
| `rotation` | In degrees | `[0, 0, 0]` |
| `scale` | 0 to 32 | `[1, 1, 1]` |
| `pivot` | The point it turns around, from the center of the part | `[0, 0, 0]` |
| `looks` | `true`: this part turns to where the boss is looking, and the rest of the body follows. For heads | `false` |
| `states` | Only visible in phases with this `state` | all phases |
| `light` | 0 to 15, to make it glow in the dark | light of the surroundings |
| `glowing`, `enchanted`, `color` | Outline, enchantment glint, color for items that can be dyed | - |

Every part needs an `item`, an `item-model`, or both. Fill in `item` for **every** part, so that players without the pack still see a complete boss.

Animations that are played automatically: `idle`, `walk`, `attack`, `cast`, `hurt`, `phase-transition`, and `death`. Other names can be played with the skill action `ANIMATION`.
`linear: true` makes a movement run at constant speed, which suits things that keep turning. `smooth: true` keeps a repeated movement from stopping at every point.
`tilts: true` at the top level of the file makes the whole model lean up and down, for bosses based on a Phantom.

Wrong names, parents that go in circles, sizes outside the limits, and typing mistakes are reported with the file name and the key on `/burfinal reload`. The old settings
stay in use until everything is correct. What the server **cannot** check is the content of the resource pack: if `burfinal:name` is not in the pack, the client shows
purple and black cubes.

## 5. If it does not work

| Symptom | Cause and solution |
|---|---|
| The pack is not offered | `policy` is still `DISABLED`, or `/burfinal reload` refused the file. Look at the console. |
| `url: must be a complete address` | The address has to start with `https://` or `http://`. |
| `could not be loaded by ...: FAILED_DOWNLOAD` | The address cannot be downloaded directly, or the `sha1` does not match the file. The client does not say which. Open the address in a browser: the download has to start right away. |
| `FAILED_RELOAD` | The file was downloaded, but its content is broken. Usually `pack.mcmeta` is inside another folder. |
| Purple and black cubes | A name in `items/`, `models/`, or `textures/` does not match. All names have to be lowercase. |
| The boss looks like it is made of normal blocks | You have not loaded the pack, but another player near you has. |
| The boss looks like a Minecraft creature although the pack is installed | Look at the row `Boss models` in `/burfinal status`. If you are not counted: the pack is not loaded yet, it is not in `mixer/` followed by `/rspm reload`, or `version` in `packs.yml` is still 1. If you are counted, read the console: `... looks like its creature, because ...`. |
| Purple and black cubes after an update of BurFinal | The pack that is sent is still the old one. Copy or upload the ZIP from `plugins/BurFinal/` again. |
| The model faces backwards | Its front has to point north in Blockbench. |

`/burfinal status` shows how many players use the pack right now (`Boss models`), and how often the pack was accepted, declined, or failed since the server started.
