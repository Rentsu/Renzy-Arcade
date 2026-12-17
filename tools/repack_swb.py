#!/usr/bin/env python3
"""Repackage the canonical source tree into a compact Sketchware backup."""
from pathlib import Path
from zipfile import ZipFile, ZIP_DEFLATED
import sys
root = Path(__file__).resolve().parent.parent
source = root / "sketchware"
target = Path(sys.argv[1]) if len(sys.argv) > 1 else root / "RenzyArcade_v1.0_compact.swb"
if target.exists():
    raise SystemExit("Output already exists; choose a new path.")
if not (source / "project").is_file():
    raise SystemExit("Missing canonical Sketchware project.")
if source.resolve() in target.resolve().parents:
    raise SystemExit("Place the output outside the sketchware source directory.")
files = sorted(p for p in source.rglob("*") if p.is_file())
with ZipFile(target, "x", compression=ZIP_DEFLATED, compresslevel=6) as z:
    for path in files:
        z.write(path, path.relative_to(source).as_posix())
with ZipFile(target) as z:
    if z.testzip() is not None:
        raise SystemExit("Archive validation failed.")
    if any(z.read(p.relative_to(source).as_posix()) != p.read_bytes() for p in files):
        raise SystemExit("Archive validation failed.")
print("Created", target, "with", len(files), "entries.")
