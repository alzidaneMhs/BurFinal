"""Checks the plans of all structures before anything is generated: half beds and doors, lamps that hang on nothing, plants on the wrong ground, sand over holes.

    python tools/check_structures.py [structure ...]

It needs a Minecraft launcher that has downloaded version 1.21.11, only to ask which blocks exist. Nothing is downloaded. It takes about a minute.
"""
import sys
from multiprocessing import Pool

from burgen import catalog, engine
from burgen.inspect_structures import check


def begin(blocks):
    global known
    known = blocks


def examine(number):
    entry = catalog.everything()[number]
    return entry.id, check(entry, catalog.make(entry), known)


def main():
    only = set(sys.argv[1:])
    numbers = [number for number, entry in enumerate(catalog.everything()) if not only or entry.id in only]
    with Pool(12, begin, (engine.reports()["blocks"],)) as pool:
        results = pool.map(examine, numbers, chunksize=3)
    wrong = [(name, problems) for name, problems in results if problems]
    for name, problems in wrong:
        print(f"{name}: {'; '.join(problems[:8])}")
    print(f"{len(results)} structures, {len(wrong)} with problems")
    return 1 if wrong or not results else 0


if __name__ == "__main__":
    sys.exit(main())
