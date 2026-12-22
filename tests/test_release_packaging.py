"""Packaging and game-catalog regressions; no Android runtime required."""
import importlib.util
import json
from pathlib import Path
import re
import struct
import subprocess
import tempfile
import unittest
from zipfile import ZipFile

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / "sketchware/data/files/java/com/renzy/arcade"
spec = importlib.util.spec_from_file_location("repack_swb", ROOT / "tools/repack_swb.py")
repack = importlib.util.module_from_spec(spec)
spec.loader.exec_module(repack)

class ReleasePackaging(unittest.TestCase):
    def test_catalog(self):
        history = (JAVA / "GameHistory.java").read_text()
        names = re.search(r'String\[\] NAMES = \{([^}]+)\}', history).group(1)
        self.assertEqual(len(re.findall(r'"[^"]+"', names)), 10)
        view = (ROOT / "readable_metadata/view.txt").read_text()
        rows = [json.loads(line) for line in view.splitlines() if line.startswith("{")]
        count = next(row for row in rows if row.get("id") == "home_count")
        self.assertEqual(count["text"]["text"], "10 GAMES")
        ids = {row.get("id") for row in rows}
        for game in (
            "puzzle", "chess", "rush", "rhythm", "tower",
            "tictactoe", "connect4", "mines", "sudoku", "solitaire",
        ):
            self.assertIn("cover_" + game, ids)
        self.assertIn('set(homeShell, "home_count", GameHistory.NAMES.length + " GAMES")',
                      (JAVA / "ArcadeScreen.java").read_text())

    def test_magicpath_adapter(self):
        hub = (JAVA / "ArcadeHubUi.java").read_text()
        screen = (JAVA / "ArcadeScreen.java").read_text()
        self.assertIn("legacy.setVisibility(View.GONE)", hub)
        self.assertIn("oldNav[tab].performClick()", hub)
        self.assertIn("ArcadeCatalog.filter(query,category)", hub)
        self.assertIn("ScaleType.FIT_CENTER", hub)
        self.assertIn("ProgressBackupScreen.open(activity,true)", screen)
        self.assertIn("ProgressBackupScreen.open(activity,false)", screen)
        self.assertIn("profile.achievementFlags()", screen)
        self.assertNotIn("1,164", hub)
        self.assertNotIn("1600 Elo", hub)

    def test_release_metadata(self):
        data = json.loads((ROOT / "readable_metadata/project.json").read_text())
        self.assertEqual(data["sc_ver_code"], "33")
        self.assertEqual(data["sc_ver_name"], "1.0-alpha.1")
        self.assertEqual(data["my_ws_name"], "Renzy Arcade v1.0-alpha.1")
        self.assertEqual(data["my_sc_pkg_name"], "com.renzy.arcade")

    def test_settings_reads_app_version(self):
        source = (JAVA / "ArcadeScreen.java").read_text()
        self.assertNotIn('"Renzy Arcade · v1.0"', source)
        self.assertIn("getPackageInfo(activity.getPackageName(), 0).versionName", source)

    def test_native_free(self):
        with tempfile.TemporaryDirectory() as d:
            output = Path(d) / "compact.swb"
            subprocess.run(["python3", str(ROOT / "tools/repack_swb.py"), str(output)], check=True)
            with ZipFile(output) as z:
                self.assertIsNone(z.testzip())
                self.assertFalse(any(n.startswith("data/files/native_libs/") for n in z.namelist()))

    def test_abi_validation(self):
        # Synthetic headers only, never usable engine binaries.
        with tempfile.TemporaryDirectory() as d:
            for abi, (elf_class, machine) in repack.abis.items():
                with self.subTest(abi=abi):
                    header = bytearray(64)
                    header[:7] = b"\x7fELF" + bytes([elf_class, 1, 1])
                    struct.pack_into("<HH", header, 16, 3, machine)
                    path = Path(d) / "fixture"
                    path.write_bytes(header)
                    entry, _ = repack.engine_entry(f"{abi}={path}")
                    self.assertEqual(entry, f"data/files/native_libs/{abi}/libstockfish.so")
                    for other in repack.abis:
                        if other != abi:
                            with self.assertRaises(ValueError):
                                repack.engine_entry(f"{other}={path}")
            path.write_bytes(b"not-an-elf")
            with self.assertRaises(ValueError):
                repack.engine_entry(f"arm64-v8a={path}")

    def test_connect_four_abi_and_alignment(self):
        with tempfile.TemporaryDirectory() as d:
            path = Path(d) / "librenzy_connect_four.so"
            header = struct.pack("<16sHHIQQQIHHHHHH",
                                 b"\x7fELF\x02\x01\x01", 3, 183, 1, 0, 64,
                                 0, 0, 64, 56, 1, 0, 0, 0)
            load = struct.pack("<IIQQQQQQ", 1, 5, 0, 0, 0, 120, 120, 16384)
            path.write_bytes(header + load)
            entry, _ = repack.connect_four_entry(path)
            self.assertEqual(entry, "data/files/native_libs/arm64-v8a/librenzy_connect_four.so")
            path.write_bytes(header + load[:-8] + struct.pack("<Q", 4096))
            with self.assertRaises(ValueError):
                repack.connect_four_entry(path)
            path.write_bytes(header[:18] + struct.pack("<H", 62) + header[20:] + load)
            with self.assertRaises(ValueError):
                repack.connect_four_entry(path)

    def test_renzy_chess_executable(self):
        with tempfile.TemporaryDirectory() as d:
            path = Path(d) / "rce"
            interp = b"/system/bin/linker64\0"
            offset = 64 + 2 * 56
            header = struct.pack("<16sHHIQQQIHHHHHH",
                                 b"\x7fELF\x02\x01\x01", 3, 183, 1, 0, 64,
                                 0, 0, 64, 56, 2, 0, 0, 0)
            load = struct.pack("<IIQQQQQQ", 1, 5, 0, 0, 0, offset + len(interp),
                               offset + len(interp), 16384)
            program = struct.pack("<IIQQQQQQ", 3, 4, offset, 0, 0,
                                  len(interp), len(interp), 1)
            path.write_bytes(header + load + program + interp)
            entry, _ = repack.renzy_chess_entry(path)
            self.assertEqual(entry, "data/files/native_libs/arm64-v8a/librenzy_chess.so")
            path.write_bytes(header + load + program + b"x" * len(interp))
            with self.assertRaises(ValueError):
                repack.renzy_chess_entry(path)

    def test_engine_absent_ui(self):
        dialogs = (JAVA / "ArcadeDialogs.java").read_text()
        panel = dialogs.split("static void eloPanel", 1)[1]
        self.assertLess(panel.index("if (!StockfishEngine.available(engine))"),
                        panel.index("new SharedPreferencesHolder"))
        hub = (JAVA / "ArcadeScreen.java").read_text()
        block = hub.split("if (needsEngine && !engineAvailable) {", 1)[1]
        self.assertLess(block.index("return;"), block.index("openChess(-1)"))

if __name__ == "__main__":
    unittest.main()
