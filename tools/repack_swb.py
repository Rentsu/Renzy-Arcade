#!/usr/bin/env python3
"""Repackage the source as a native-free SWB, or add local ABI-specific engines."""
from argparse import ArgumentParser
from pathlib import Path
from zipfile import ZipFile, ZIP_DEFLATED
import struct

root = Path(__file__).resolve().parent.parent
source = root / "sketchware"
abis = {"armeabi-v7a": (1, 40), "arm64-v8a": (2, 183),
        "x86": (1, 3), "x86_64": (2, 62)}

def engine_entry(spec):
    abi, sep, filename = spec.partition("=")
    if not sep or abi not in abis:
        raise ValueError("Expected ABI=PATH; supported ABIs: " + ", ".join(abis))
    path = Path(filename)
    with path.open("rb") as f:
        h = f.read(64)
    elf_class, machine = abis[abi]
    if (len(h) < (52 if elf_class == 1 else 64) or
            h[:4] != b"\x7fELF" or h[4:7] != bytes([elf_class, 1, 1]) or
            struct.unpack_from("<H", h, 18)[0] != machine or
            struct.unpack_from("<H", h, 16)[0] not in (2, 3)):
        raise ValueError(f"Engine ELF type or architecture does not match {abi}: {path}")
    return f"data/files/native_libs/{abi}/libstockfish.so", path

def arm64_entry(filename, library, executable=False):
    path = Path(filename)
    data = path.read_bytes()
    if len(data) < 64 or data[:7] != b"\x7fELF\x02\x01\x01":
        raise ValueError("Native engine requires an ELF64 little-endian ARM64 file.")
    header = struct.unpack_from("<16sHHIQQQIHHHHHH", data)
    if header[1:3] != (3, 183):
        raise ValueError("Native engine requires an AArch64 ET_DYN file.")
    phoff, phentsize, phnum = header[5], header[9], header[10]
    if phentsize != 56 or phoff + phentsize * phnum > len(data):
        raise ValueError("Invalid native engine program headers.")
    loads = 0
    interpreter = False
    for index in range(phnum):
        kind, _, offset, address, _, filesz, _, alignment = struct.unpack_from(
            "<IIQQQQQQ", data, phoff + index * phentsize)
        if kind == 3:
            interpreter = (offset + filesz <= len(data)
                           and data[offset:offset + filesz] == b"/system/bin/linker64\0")
        if kind == 1:
            loads += 1
            if (alignment < 16384 or alignment & (alignment - 1)
                    or offset % 16384 != address % 16384):
                raise ValueError("Native engine LOAD segments must have 16 KiB alignment.")
    if loads == 0:
        raise ValueError("Native engine has no LOAD segments.")
    if executable and not interpreter:
        raise ValueError("Renzy Chess requires an Android ARM64 PIE executable with linker64.")
    return f"data/files/native_libs/arm64-v8a/{library}", path


def connect_four_entry(filename):
    return arm64_entry(filename, "librenzy_connect_four.so")


def renzy_chess_entry(filename):
    return arm64_entry(filename, "librenzy_chess.so", executable=True)

def main():
    parser = ArgumentParser(description=__doc__)
    parser.add_argument("output", nargs="?", type=Path)
    parser.add_argument("--stockfish", action="append", default=[], metavar="ABI=PATH",
                        help="Optional locally built Stockfish executable; repeat per ABI")
    parser.add_argument("--connect-four", type=Path, metavar="ARM64_SO",
                        help="Optional Renzy Connect Four ARM64 shared library")
    parser.add_argument("--renzy-chess", type=Path, metavar="ARM64_EXECUTABLE",
                        help="Optional Renzy Chess Android ARM64 UCI PIE executable")
    args = parser.parse_args()
    target = args.output or root / "RenzyArcade_v1.0-alpha.1_compact.swb"
    if target.exists():
        parser.error("Output already exists; choose a new path.")
    if not (source / "project").is_file():
        parser.error("Missing canonical Sketchware project.")
    if source.resolve() in target.resolve().parents:
        parser.error("Place the output outside the sketchware source directory.")
    files = {p.relative_to(source).as_posix(): p for p in sorted(source.rglob("*")) if p.is_file()}
    if any(n.startswith("data/files/native_libs/") for n in files):
        parser.error("Canonical source must be native-free; pass engines explicitly.")
    try:
        for spec in args.stockfish:
            name, path = engine_entry(spec)
            if name in files:
                raise ValueError("Duplicate engine ABI: " + name)
            files[name] = path
        if args.connect_four:
            name, path = connect_four_entry(args.connect_four)
            files[name] = path
        if args.renzy_chess:
            name, path = renzy_chess_entry(args.renzy_chess)
            files[name] = path
    except (ValueError, OSError) as exc:
        parser.error(str(exc))
    if args.stockfish:
        print("Local engine build: ELF architecture checked only; execution and licensing still need review.")
    with ZipFile(target, "x", compression=ZIP_DEFLATED, compresslevel=6) as z:
        for name, path in sorted(files.items()):
            z.write(path, name)
    with ZipFile(target) as z:
        if z.testzip() is not None or set(z.namelist()) != set(files):
            raise SystemExit("Archive validation failed.")
        if any(z.read(name) != p.read_bytes() for name, p in files.items()):
            raise SystemExit("Archive validation failed.")
    print("Created", target, "with", len(files), "entries.")

if __name__ == "__main__":
    main()
