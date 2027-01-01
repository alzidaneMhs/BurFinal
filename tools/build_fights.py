"""Writes the bosses and everything that belongs to them into the content folder.

Usage: python tools/build_fights.py
Run tools/build_worldgen.py first if structures have changed. The same input always gives the same files.
"""

import json
import shutil
from pathlib import Path

from burgen import bosses, fights, looks, models

RESOURCES = Path(__file__).resolve().parent.parent / "src/main/resources"

if __name__ == "__main__":
    content = RESOURCES / "content"
    for name in ("arenas", "bosses", "dungeons", "encounters", "models", "rewards", "skills", "spawns"):
        shutil.rmtree(content / name, ignore_errors=True)
    index = json.loads((RESOURCES / "structure-index.json").read_text("utf-8"))
    bosses.write(content, models.visuals())
    models.write(content)
    looks.write(content)
    fights.write(content, index)
    count = {name: len(list((content / name).rglob("*.yml"))) for name in ("bosses", "skills", "encounters", "dungeons", "rewards", "models", "arenas", "spawns")}
    print(", ".join(f"{number} {name}" for name, number in count.items()))
