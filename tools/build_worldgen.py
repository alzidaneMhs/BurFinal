"""Writes the embedded datapack and the content files that belong to it.

Usage: python tools/build_worldgen.py
Needs Python 3 with NumPy. The same input always gives the same files.
"""

import json
import shutil
import time
from pathlib import Path

from burgen import catalog, gameplay, loot, structures, worldgen

RESOURCES = Path(__file__).resolve().parent.parent / "src/main/resources"

if __name__ == "__main__":
    began = time.time()
    terrains, index = worldgen.build(RESOURCES / "burfinal_worldgen")
    content = RESOURCES / "content"
    for name in ("structures", "loot", "terrains"):
        shutil.rmtree(content / name, ignore_errors=True)
    structures.write_yaml(content / "structures", index)
    loot.write_yaml(content / "loot")
    gameplay.write_yaml(content / "terrains", terrains, catalog.everything())
    path = RESOURCES / "structure-index.json"
    path.write_text(json.dumps(index, separators=(",", ":")).replace('},"', '},\n"') + "\n", "utf-8", newline="\n")
    print(f"{len(terrains)} terrains, {len(index)} structures, {time.time() - began:.0f} s")
