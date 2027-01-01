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
LOOKS = {("VANILLA", True): "model sendiri", ("HYBRID", True): "model sendiri, tanpa pack makhluk berhias", ("RESOURCE_PACK_MODEL", False): "badan dari balok"}
CONTENT = PROJECT / "src/main/resources/content"
INDEX = json.loads((PROJECT / "src/main/resources/structure-index.json").read_text("utf-8"))
DIMENSIONS = ("OVERWORLD", "NETHER", "END")
RANKS = ("COMMON", "UNCOMMON", "RARE", "EPIC", "LEGENDARY", "MYTHIC")
PLACES = {"ground": "tanah", "sea": "dasar laut", "sky": "udara", "cave": "gua", "water": "permukaan air"}
STAGES = {"TOUCH": "klik `{marker}`", "WAVES": "kalahkan penjaga", "SEQUENCE": "klik `{marker}` dalam urutan yang benar", "OPEN": "pintu `{marker}` terbuka", "WAIT": "tunggu sebentar",
          "BOSS": "lawan boss pertama"}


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
    steps = {"DUNGEON_ENTRY": ["mendekati `{marker}`"], "ROOM_CLEAR": ["mendekati `{marker}`"], "STRUCTURE_DISCOVERY": ["menemukan tempatnya"]}.get(fight["trigger"], [])
    steps = [step.format(marker=fight.get("entry", {}).get("marker", "altar")) for step in steps]
    for stage in fight.get("stages", []):
        item = stage.get("item")
        steps.append(STAGES[stage["type"]].format(marker=stage.get("marker", "altar")) + (f" dengan {item['amount']} `{item['id'].removeprefix('minecraft:')}`" if item else ""))
    return ", lalu ".join(steps)


def main():
    terrains, structures, bosses, encounters, dungeons = (read(name) for name in ("terrains", "structures", "bosses", "encounters", "dungeons"))
    skills = sum(len(yaml.safe_load(file.read_text("utf-8"))["skills"]) for file in (CONTENT / "skills").rglob("*.yml"))
    fight_of = {fight["structure"].removeprefix("burfinal:"): fight for fight in encounters.values() if "structure" in fight}
    dungeon_of = {dungeon["structure"].removeprefix("burfinal:") for dungeon in dungeons.values()}
    lines = ["# Katalog konten BurFinal", "", "Halaman ini ditulis oleh `tools/build_catalog.py` dari file konten di dalam JAR. Jangan diedit langsung.", "",
             f"Isinya: {len(terrains)} terrain ({sum(1 for one in terrains.values() if one.get('signature'))} biome utama), {len(structures)} structure, {len(bosses)} boss dengan {skills} skill, "
             f"{len(encounters)} encounter, dan {len(dungeons)} dungeon.", "", "ID ditulis tanpa awalan `burfinal:`. Koordinat contoh ada di [LOKASI-UJI.md](LOKASI-UJI.md).", ""]
    lines += ["## Terrain", ""]
    for dimension in DIMENSIONS:
        here = {name: one for name, one in terrains.items() if one["dimension"] == dimension}
        lines += [f"### {dimension.capitalize()} ({len(here)})", ""]
        lines += table(("Nama", "ID", "Bahaya", "Boss yang berkeliaran", "XP pertama"),
                       [(f"**{one['name']}**" if one.get("signature") else one["name"], f"`{name}`", short(hazard["id"] for hazard in one.get("hazards", [])),
                         short(rule["boss"] for rule in one.get("roaming-bosses", [])), one.get("first-visit-experience", 0))
                        for name, one in sorted(here.items(), key=lambda pair: (not pair[1].get("signature"), pair[1]["name"]))])
    lines += ["Nama yang ditebalkan adalah 10 biome utama dari spesifikasi.", "", "## Structure", "",
              "Bobot menentukan seberapa sering sebuah structure dipilih dibanding yang lain di grup yang sama. Jarak antar-structure diatur di `worldgen/dimensions/`.", ""]
    for dimension in DIMENSIONS:
        here = {name: one for name, one in structures.items() if one["dimension"] == dimension}
        ranks = collections.Counter(one["rarity"] for one in here.values())
        lines += [f"### {dimension.capitalize()} ({len(here)})", "", ", ".join(f"{ranks[rank]} {rank.lower()}" for rank in RANKS if ranks[rank]) + ".", ""]
        lines += table(("Nama", "ID", "Tingkat", "Tempat", "Ukuran", "Bobot", "Biome", "Peti", "Profil loot", "Boss", "Mulai"),
                       [(one["name"], f"`{name}`", one["rarity"].lower(), PLACES[INDEX[name]["place"]], "x".join(map(str, INDEX[name]["size"])), one["placement"]["weight"],
                         short(one["placement"]["biomes"]), len(INDEX[name]["chests"]), short([one["loot-profile"]] if one.get("loot-profile") else []),
                         short([fight_of[name]["boss"]]) + (" (dungeon)" if name in dungeon_of else "") if name in fight_of else "-", how(fight_of[name]) if name in fight_of else "-")
                        for name, one in sorted(here.items(), key=lambda pair: (RANKS.index(pair[1]["rarity"]), pair[1]["name"]))])
    where = collections.defaultdict(list)
    for name, fight in fight_of.items():
        where[fight["boss"].removeprefix("burfinal:")].append(name)
    for name, one in terrains.items():
        for rule in one.get("roaming-bosses", []):
            where[rule["boss"].removeprefix("burfinal:")].append(f"{name} (berkeliaran)")
    for one in read("spawns").values():
        where[one["encounter"].removeprefix("burfinal:")].append(f"jadwal {one['id'].removeprefix('burfinal:')}")
    lines += ["## Boss", ""]
    for category, title in (("MINI_BOSS", "Mini boss"), ("DUNGEON_BOSS", "Boss dungeon"), ("RAID_BOSS", "Boss raid"), ("WORLD_BOSS", "World boss")):
        here = [(name, one) for name, one in bosses.items() if one["category"] == category]
        lines += [f"### {title} ({len(here)})", ""]
        lines += table(("Nama", "ID", "Makhluk", "Nyawa", "Fase", "Skill", "Tampilan", "Muncul di"),
                       [(one["name"], f"`{name}`", one["entity"]["type"].lower(), one["attributes"]["max-health"], len(one["phases"]), len(one["skills"]),
                         LOOKS[one["visual"]["mode"], "with-pack" in one["visual"]], ", ".join(f"`{place}`" if " " not in place else place for place in where[name]) or "command")
                        for name, one in sorted(here, key=lambda pair: (pair[1]["attributes"]["max-health"], pair[1]["name"]))])
    lines += ["Nyawa di atas untuk satu pemain. Jumlahnya naik kalau pesertanya lebih banyak, sesuai bagian `scaling` di file boss.", "", "## Dungeon", ""]
    lines += table(("Nama", "ID", "Structure", "Boss", "Jeda hadiah per pemain"),
                   [(one["name"], f"`{name}`", short([one["structure"]]), short([encounters[one["encounter"].removeprefix("burfinal:")]["boss"]]),
                     "tidak ada" if str(one.get("lockout", "0s")) == "0s" else one["lockout"]) for name, one in dungeons.items()])
    (PROJECT / "docs/KATALOG.md").write_text("\n".join(lines), encoding="utf-8", newline="\n")
    homeless = [name for name in bosses if not where[name]]
    print(f"OK: {len(lines)} lines. Bosses that only appear by command: {homeless or '-'}")


if __name__ == "__main__":
    main()
