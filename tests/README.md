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
All five Java suites and source-order checks run, excluding Geometry physics.
