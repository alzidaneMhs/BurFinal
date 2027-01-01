"""Writes docs/KATALOG.md, the list of everything that BurFinal contains, from the content files themselves.

    python tools/build_catalog.py

It needs PyYAML. Run it after build_worldgen.py or build_fights.py.
"""

import collections
import json
from pathlib import Path

import yaml

PROJECT = Path(__file__).resolve().parent.parent
# By what players without the resource pack see, and whether there is something else for those who have it.
LOOKS = {("VANILLA", True): "own model", ("HYBRID", True): "own model, decorated creature without the pack", ("RESOURCE_PACK_MODEL", False): "body made of blocks"}
CONTENT = PROJECT / "src/main/resources/content"
INDEX = json.loads((PROJECT / "src/main/resources/structure-index.json").read_text("utf-8"))
DIMENSIONS = ("OVERWORLD", "NETHER", "END")
RANKS = ("COMMON", "UNCOMMON", "RARE", "EPIC", "LEGENDARY", "MYTHIC")
PLACES = {"ground": "ground", "sea": "sea floor", "sky": "sky", "cave": "cave", "water": "water surface"}
STAGES = {"TOUCH": "click the `{marker}`", "WAVES": "defeat the guards", "SEQUENCE": "click every `{marker}` in the right order", "OPEN": "the door `{marker}` opens", "WAIT": "wait a moment",
          "BOSS": "fight the first boss"}


def read(folder):
    found = {}
    for file in sorted((CONTENT / folder).rglob("*.yml")):
        data = yaml.safe_load(file.read_text("utf-8"))
        found[data["id"].removeprefix("burfinal:")] = data
    return found


def short(ids):
    return ", ".join(f"`{one.removeprefix('burfinal:')}`" for one in ids) or "-"


def table(head, rows):
    return ["| " + " | ".join(head) + " |", "|" + "---|" * len(head), *("| " + " | ".join(str(cell) for cell in row) + " |" for row in rows), ""]


def how(fight):
    """The steps before the boss appears."""
    steps = {"DUNGEON_ENTRY": ["approach the `{marker}`"], "ROOM_CLEAR": ["approach the `{marker}`"], "STRUCTURE_DISCOVERY": ["discover the place"]}.get(fight["trigger"], [])
    steps = [step.format(marker=fight.get("entry", {}).get("marker", "altar")) for step in steps]
    for stage in fight.get("stages", []):
        item = stage.get("item")
        steps.append(STAGES[stage["type"]].format(marker=stage.get("marker", "altar")) + (f" with {item['amount']} `{item['id'].removeprefix('minecraft:')}`" if item else ""))
    return ", then ".join(steps)


def main():
    terrains, structures, bosses, encounters, dungeons = (read(name) for name in ("terrains", "structures", "bosses", "encounters", "dungeons"))
    skills = sum(len(yaml.safe_load(file.read_text("utf-8"))["skills"]) for file in (CONTENT / "skills").rglob("*.yml"))
    fight_of = {fight["structure"].removeprefix("burfinal:"): fight for fight in encounters.values() if "structure" in fight}
    dungeon_of = {dungeon["structure"].removeprefix("burfinal:") for dungeon in dungeons.values()}
    lines = ["# Catalog of the content in BurFinal", "", "This page is written by `tools/build_catalog.py` from the content files inside the JAR. Do not edit it by hand.", "",
             f"It lists {len(terrains)} terrains ({sum(1 for one in terrains.values() if one.get('signature'))} main biomes), {len(structures)} structures, {len(bosses)} bosses with {skills} skills, "
             f"{len(encounters)} encounters, and {len(dungeons)} dungeons.", "", "IDs are written without the prefix `burfinal:`. Example coordinates are in [LOKASI-UJI.md](LOKASI-UJI.md).", ""]
    lines += ["## Terrains", ""]
    for dimension in DIMENSIONS:
        here = {name: one for name, one in terrains.items() if one["dimension"] == dimension}
        lines += [f"### {dimension.capitalize()} ({len(here)})", ""]
        lines += table(("Name", "ID", "Hazards", "Roaming bosses", "First visit XP"),
                       [(f"**{one['name']}**" if one.get("signature") else one["name"], f"`{name}`", short(hazard["id"] for hazard in one.get("hazards", [])),
                         short(rule["boss"] for rule in one.get("roaming-bosses", [])), one.get("first-visit-experience", 0))
                        for name, one in sorted(here.items(), key=lambda pair: (not pair[1].get("signature"), pair[1]["name"]))])
    lines += ["The names in bold are the 10 main biomes of the specification.", "", "## Structures", "",
              "The weight decides how often a structure is chosen compared to the others in its group. The distance between structures is set in `worldgen/dimensions/`.", ""]
    for dimension in DIMENSIONS:
        here = {name: one for name, one in structures.items() if one["dimension"] == dimension}
        ranks = collections.Counter(one["rarity"] for one in here.values())
        lines += [f"### {dimension.capitalize()} ({len(here)})", "", ", ".join(f"{ranks[rank]} {rank.lower()}" for rank in RANKS if ranks[rank]) + ".", ""]
        lines += table(("Name", "ID", "Rarity", "Place", "Size", "Weight", "Biomes", "Chests", "Loot profile", "Boss", "How it starts"),
                       [(one["name"], f"`{name}`", one["rarity"].lower(), PLACES[INDEX[name]["place"]], "x".join(map(str, INDEX[name]["size"])), one["placement"]["weight"],
                         short(one["placement"]["biomes"]), len(INDEX[name]["chests"]), short([one["loot-profile"]] if one.get("loot-profile") else []),
                         short([fight_of[name]["boss"]]) + (" (dungeon)" if name in dungeon_of else "") if name in fight_of else "-", how(fight_of[name]) if name in fight_of else "-")
                        for name, one in sorted(here.items(), key=lambda pair: (RANKS.index(pair[1]["rarity"]), pair[1]["name"]))])
    where = collections.defaultdict(list)
    for name, fight in fight_of.items():
        where[fight["boss"].removeprefix("burfinal:")].append(name)
    for name, one in terrains.items():
        for rule in one.get("roaming-bosses", []):
            where[rule["boss"].removeprefix("burfinal:")].append(f"{name} (roaming)")
    for one in read("spawns").values():
        where[one["encounter"].removeprefix("burfinal:")].append(f"schedule {one['id'].removeprefix('burfinal:')}")
    lines += ["## Bosses", ""]
    for category, title in (("MINI_BOSS", "Mini bosses"), ("DUNGEON_BOSS", "Dungeon bosses"), ("RAID_BOSS", "Raid bosses"), ("WORLD_BOSS", "World bosses")):
        here = [(name, one) for name, one in bosses.items() if one["category"] == category]
        lines += [f"### {title} ({len(here)})", ""]
        lines += table(("Name", "ID", "Creature", "Health", "Phases", "Skills", "Look", "Appears in"),
                       [(one["name"], f"`{name}`", one["entity"]["type"].lower(), one["attributes"]["max-health"], len(one["phases"]), len(one["skills"]),
                         LOOKS[one["visual"]["mode"], "with-pack" in one["visual"]], ", ".join(f"`{place}`" if " " not in place else place for place in where[name]) or "command")
                        for name, one in sorted(here, key=lambda pair: (pair[1]["attributes"]["max-health"], pair[1]["name"]))])
    lines += ["The health above is for one player. It rises with the number of participants, as set under `scaling` in the file of the boss.", "", "## Dungeons", ""]
    lines += table(("Name", "ID", "Structure", "Boss", "Time between rewards, per player"),
                   [(one["name"], f"`{name}`", short([one["structure"]]), short([encounters[one["encounter"].removeprefix("burfinal:")]["boss"]]),
                     "none" if str(one.get("lockout", "0s")) == "0s" else one["lockout"]) for name, one in dungeons.items()])
    (PROJECT / "docs/KATALOG.md").write_text("\n".join(lines), encoding="utf-8", newline="\n")
    homeless = [name for name in bosses if not where[name]]
    print(f"OK: {len(lines)} lines. Bosses that only appear by command: {homeless or '-'}")


if __name__ == "__main__":
    main()
