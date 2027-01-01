"""Every boss with a model of its own in the resource pack. The looks are in the files looks_*.py."""

from . import sculpt, yamlish

PACK = {"pack-id": "burfinal:visuals", "least-version": 2}
ALL = {}


def look(id, tall, pixels, comment):
    """tall: height in blocks, as in the file of the boss. pixels: the height of the design."""
    def keep(paint):
        assert id not in ALL, id
        ALL[id] = tall, pixels, comment, paint
        return paint
    return keep


def make(id):
    tall, pixels, comment, paint = ALL[id]
    result = sculpt.Sculpt(id, tall, pixels, comment)
    paint(result)
    known = {"idle", "walk", "attack", "cast", "hurt", "phase-transition", "death"}
    assert result.moves.keys() == known, f"{id} does not have {known - result.moves.keys()}"
    return result


def names():
    from . import looks_dungeon, looks_mini, looks_raid, looks_world  # noqa: F401
    return ALL


def write(content):
    """The files that tell the plugin which parts there are."""
    for id in names():
        made = make(id)
        yamlish.write(content / "models/pack" / f"{id}.yml", made.yaml(PACK), made.comment,
                      "For players with the resource pack. Everybody else sees the item of each part. Made by tools/burgen/looks_*.py.")
