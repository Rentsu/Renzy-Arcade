# Test-only regression harness

Compile using Java 8+ (Java 21 source/target 8 works). The complete application
source is in sketchware/ Use the real JBox2D jar to compile
the production GeometryGame for actual Geometry tests. This project's
non-Geometry JVM tests may instead use the included fail-fast shim.

Usage:
```
bash tests/run_non_geometry_jvm.sh sketchware
```

The script never modifies the extracted application. The shim is not app code.
The harness runs seven Java suites plus Renzy Chess regression and the source
checks, excluding Geometry physics. Pass a host Renzy Chess executable as the
second argument to exercise actual UCI calls, as CI does.

`last_run.txt` and `source_archive_run.txt` are historical release-baseline
outputs, not the latest CI results. See [QA evidence](../docs/QA_RECORD.md).
CI preserves raw JVM and packaging output and generates `QA_REPORT.md` from
successful commands; failed or incomplete output must not be treated as a pass.
