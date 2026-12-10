#!/usr/bin/env python3
"""Writes the all-air GameTest structures (src/gametest/resources/.../structure/*.nbt)."""
import gzip
import struct
import sys
from pathlib import Path

DATA_VERSION = 3955  # 1.21.1
FIELDS = {"field": (12, 4, 7), "long_field": (40, 3, 3)}


def s(text):
    raw = text.encode()
    return struct.pack(">H", len(raw)) + raw


def structure(size):
    out = b"\x0a" + s("")
    out += b"\x03" + s("DataVersion") + struct.pack(">i", DATA_VERSION)
    out += b"\x09" + s("size") + b"\x03" + struct.pack(">i", 3) + b"".join(struct.pack(">i", v) for v in size)
    out += b"\x09" + s("palette") + b"\x0a" + struct.pack(">i", 1) + b"\x08" + s("Name") + s("minecraft:air") + b"\x00"
    out += b"\x09" + s("blocks") + b"\x0a" + struct.pack(">i", 0)
    out += b"\x09" + s("entities") + b"\x0a" + struct.pack(">i", 0)
    return out + b"\x00"


def main(out_dir):
    out = Path(out_dir)
    out.mkdir(parents=True, exist_ok=True)
    for name, size in FIELDS.items():
        (out / f"{name}.nbt").write_bytes(gzip.compress(structure(size), mtime=0))
        print(name, size)


if __name__ == "__main__":
    main(sys.argv[1] if len(sys.argv) > 1 else "src/gametest/resources/data/ifsouls_wireless_surge/structure")
