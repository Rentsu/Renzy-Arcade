#!/usr/bin/env python3
"""Generate a host QA report from successful CI test output, not fixed counts."""
import argparse
import re
from pathlib import Path

SUITES = (
    ("Achievements", r"PASS (\d+) achievement assertions"),
    ("Portable backup", r"PASS (\d+) assertions; \d+ non-Geometry save slots round-tripped;.*"),
    ("Backup edge cases", r"PASS (\d+) edge assertions"),
    ("Catalog and breakpoints", r"PASS (\d+) catalog and responsive breakpoint assertions"),
    ("Theme", r"PASS (\d+) theme assertions"),
    ("Gameplay palette", r"PASS (\d+) gameplay palette assertions"),
    ("Near-miss", r"PASS (\d+) near-miss assertions"),
    ("Renzy Chess", r"PASS (\d+) Renzy Chess assertions"),
)


def count(log, pattern):
    matches = re.findall(pattern, log, re.MULTILINE)
    if len(matches) != 1 or int(matches[0]) <= 0:
        raise ValueError("Missing, duplicate or empty test summary: " + pattern)
    return int(matches[0])


def report(jvm, packaging, commit, run):
    rows = [(name, count(jvm, "^" + pattern + "$")) for name, pattern in SUITES]
    ui = count(jvm, r"^PASS (\d+) gameplay UI source checks$")
    source_checks = (
        "Geometry writes before delayed presentation",
        "Geometry idempotent save and normal-only flag",
        "Geometry terminal threshold considered",
        "Geometry retry resets guards",
        "Rhythm writes before posted presentation",
        "Rhythm idempotent save and normal-only combo recovery",
        "Rhythm retry resets guards",
        "Tower terminal saves before UI callback",
        "Hub restores on load and tab change",
    )
    for check in source_checks:
        if jvm.splitlines().count("PASS " + check) != 1:
            raise ValueError("Missing or duplicate source-order check: " + check)
    source = len(source_checks)
    tests = count(packaging, r"^Ran (\d+) tests? in .*s$")
    if not re.search(r"^OK$", packaging, re.MULTILINE):
        raise ValueError("Packaging test summary is not OK")
    lines = [
        "# Host QA report",
        "",
        f"Source commit: `{commit}`",
        f"CI run: {run}",
        "",
        "| JVM suite | Passed assertions |",
        "| --- | ---: |",
    ]
    lines.extend(f"| {name} | {n:,} |" for name, n in rows)
    lines.extend([
        f"| **Total** | **{sum(n for _, n in rows):,}** |",
        "",
        f"- Source-order checks: {source}",
        f"- Gameplay UI static checks: {ui}",
        f"- Packaging unittest cases: {tests}",
        "",
        "Generated from the two successful host regression commands.",
        "Backup edge subtotals are included in the edge total, not counted twice.",
        "Geometry uses a fail-fast shim; real physics is not tested.",
        "This report does not certify native JNI, Android installation, device QA,",
        "signed APKs or the overall workflow conclusion.",
        "Raw test output is attached alongside this report.",
        "",
    ])
    return "\n".join(lines)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("jvm", type=Path)
    parser.add_argument("packaging", type=Path)
    parser.add_argument("output", type=Path)
    parser.add_argument("--commit", required=True)
    parser.add_argument("--run", required=True)
    args = parser.parse_args()
    try:
        result = report(args.jvm.read_text(), args.packaging.read_text(), args.commit, args.run)
    except ValueError as exc:
        parser.exit(1, f"QA report error: {exc}\n")
    args.output.write_text(result)
