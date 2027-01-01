"""Writes structure templates. The same input always gives the same bytes."""

import gzip
import struct

DATA_VERSION = 4671  # Minecraft 1.21.11
BYTE, INT, DOUBLE, STRING, LIST, COMPOUND = 1, 3, 6, 8, 9, 10


def tag(value):
    """The NBT type and the bytes of a value. Only the types that templates need."""
    if isinstance(value, bool):
        return BYTE, struct.pack(">b", value)
    if isinstance(value, int):
        return INT, struct.pack(">i", value)
    if isinstance(value, float):
        return DOUBLE, struct.pack(">d", value)
    if isinstance(value, str):
        data = value.encode()
        return STRING, struct.pack(">H", len(data)) + data
    if isinstance(value, dict):
        body = b"".join(bytes([kind]) + tag(key)[1] + data for key, (kind, data) in
                        ((key, tag(item)) for key, item in value.items()))
        return COMPOUND, body + b"\0"
    items = [tag(item) for item in value]
    kind = items[0][0] if items else 0
    return LIST, bytes([kind]) + struct.pack(">i", len(items)) + b"".join(data for _, data in items)


def write_template(path, size, blocks):
    """Blocks are {(x, y, z): (name, properties, data)}. Properties are sorted pairs, data is a dictionary or None."""
    palette = sorted({(name, properties) for name, properties, _ in blocks.values()})
    number = {state: index for index, state in enumerate(palette)}
    states = [{"Name": name, **({"Properties": dict(properties)} if properties else {})} for name, properties in palette]
    entries = []
    for pos, (name, properties, data) in sorted(blocks.items(), key=lambda entry: (entry[0][1], entry[0][2], entry[0][0])):
        entry = {"state": number[name, properties], "pos": list(pos)}
        if data:
            entry["nbt"] = data
        entries.append(entry)
    root = {"DataVersion": DATA_VERSION, "size": list(size), "palette": states, "blocks": entries, "entities": []}
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(gzip.compress(b"\x0a\0\0" + tag(root)[1], mtime=0))
