# v1.0-alpha.1 test report (historical release baseline)

This report describes the original release source, not the latest `main`.
See [current source QA evidence](QA_RECORD.md) and the per-run CI artifact.
The published APK has not been rebuilt by later source-only changes.

Release source: Build 033 Java 7 compatibility hotfix, version code 33.

| JVM suite | Passed assertions |
| --- | ---: |
| Achievement regression | 17,534 |
| Portable backup regression | 116 |
| Backup edge regression | 449 |
| Catalog and responsive breakpoints | 2,334 |
| Theme regression | 271 |
| **Total** | **20,704** |

Nine source-order checks and six packaging tests passed. The Java 7
capture audit reported no non-final local captures. The JVM harness uses
a fail-fast test-only Geometry shim; it does not test real physics.

The owner supplied an installed signed APK and screenshots of the
Arcade and Crimson themes. The inspected APK has package
`com.renzy.arcade`, version `1.0`, code 33, min SDK 26 and target SDK 33.
Its ZIP integrity and JAR signature entries were checked; an independent
Android SDK build, APK v2/v3 signature verification, broad device matrix,
and real document-provider and process-death tests were not performed.

The release APK contains the original ARM64 Stockfish 17.1 executable.
Both network files in the accompanying Stockfish source archive exactly
match embedded bytes in that binary. No independent engine rebuild or
binary reproducibility check was performed.
