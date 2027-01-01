"""Writes YAML that people like to edit: sections in blocks, small things on one line."""

import re

PLAIN = re.compile(r"[A-Za-z0-9_][A-Za-z0-9_./:+-]*( [A-Za-z0-9_./+-]+)*")
WORDS = {"true", "false", "yes", "no", "on", "off", "null", "y", "n", "~"}


def scalar(value):
    if value is True or value is False:
        return "true" if value else "false"
    if isinstance(value, float):
        return f"{value:.3f}".rstrip("0").rstrip(".") if value != int(value) else str(int(value))
    if isinstance(value, int):
        return str(value)
    text = str(value)
    if PLAIN.fullmatch(text) and text.lower() not in WORDS and ": " not in text and not text.endswith(":") and not re.fullmatch(r"[0-9.:+-]+|0x.*|\d+e\d+", text):
        return text
    return '"' + text.replace("\\", "\\\\").replace('"', '\\"').replace("\n", "\\n") + '"'


def flow(value):
    if isinstance(value, dict):
        return "{" + ", ".join(f"{key}: {flow(one)}" for key, one in value.items()) + "}"
    if isinstance(value, (list, tuple)):
        return "[" + ", ".join(flow(one) for one in value) + "]"
    return scalar(value)


def block(value, indent=0, width=150):
    """A section. What fits on one line and has no sections of its own is written on one line."""
    lines = []
    space = "  " * indent
    for key, one in value.items():
        name = scalar(key)
        short = f"{space}{name}: {flow(one)}"
        if isinstance(one, dict) and (len(short) > width or any(isinstance(inner, (dict, list)) for inner in one.values())) and one:
            lines.append(f"{space}{name}:")
            lines.append(block(one, indent + 1, width))
        elif isinstance(one, list) and one and (len(short) > width or any(isinstance(inner, dict) for inner in one)):
            lines.append(f"{space}{name}:")
            lines.extend(item(inner, indent + 1, width) for inner in one)
        else:
            lines.append(short)
    return "\n".join(lines)


def item(value, indent, width):
    space = "  " * indent
    short = f"{space}- {flow(value)}"
    if not isinstance(value, dict) or len(short) <= width and not any(isinstance(one, list) and any(isinstance(inner, dict) for inner in one) for one in value.values()):
        return short
    lines = block(value, indent + 1, width).split("\n")
    return f"{space}- " + lines[0].strip() + ("\n" + "\n".join(lines[1:]) if len(lines) > 1 else "")


def write(path, value, *comments):
    path.parent.mkdir(parents=True, exist_ok=True)
    text = "".join(f"# {line}\n" for line in comments) + block(value) + "\n"
    path.write_text(text, "utf-8", newline="\n")
