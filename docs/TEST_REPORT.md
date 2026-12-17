# v1.0 release verification

## Release basis
Build 032 (v0.5.15, code 28) was accepted by the beta testers according
to the owner. Its entire application payload was retained unchanged.
This report does not certify specific devices or infer completed individual
device test cases from the owner's summary.

## Re-run on exact v1.0 source
| Suite | Passed assertions |
|---|---:|
| AchievementRegression | 17,534 |
| BackupRegression | 116 |
| BackupEdgeRegression | 449 |
| Total | 18,099 |

Edge tests: 74 provider simulation, 359 corrupt-slot isolation, 3 default-only,
13 merge precedence. BackupRegression round-tripped 28 non-Geometry slots.
Nine source-order checks passed; 61 Java files parsed with Java 8 source
syntax, and 25 XML files parsed. Tests were run using Java 8 source/target
settings on a Java 21 JVM. A test-only fail-fast Geometry shim is used
because JBox2D runtime is absent. Neither application backup includes the shim.
The tests do not verify Geometry physics or Android runtime behavior.

## Packaging
Both SWBs pass ZIP integrity checks. Full SWB has 270 entries, compact has 269.
Full differs from Build 032 solely in the project metadata: versionName,
versionCode and Sketchware workspace display name. All Java, XML, gameplay,
art, stored asset and native library entry bytes are identical.
Compact differs from full solely by omission of the ARM64 Stockfish binary.
Stockfish SHA-256 (unchanged):
1c9f0d198577c4ea09db1d0d02a5ae152ea22d88a4675f4441f253f7ce5ed11f

## Scope and limits
No Android SDK, signed APK, device or JBox2D runtime was available to the
packaging environment. No claim is made that the final v1.0 APK was compiled,
signed, or installed independently here. Real document providers, device
lifecycle, process-death recovery, engine execution and launcher/rendering
must be verified on-device. The user reported beta acceptance; the actual
device checklist records are not available. Public distribution has not been
performed and licensing clearance remains a separate owner responsibility.

## Pre-release compatibility correction (December 17, 2026)

The earlier checks apply to the original v1.0 promotion above. Source changes
afterward derive the visible count from the ten-game catalog and provide safe
Chess UI behavior when the optional native engine is absent. Re-ran the
18,099 non-Geometry Java assertions and nine source-order checks successfully.
Five additional catalog, version, native-free packaging, optional ABI header and
engine-absent UI tests passed. Java syntax and XML validation also passed.
Android compilation, signed APK metadata, install compatibility, and actual
Stockfish execution on each ABI remain device-test gates for this revision.

## MagicPath UI candidate

Re-ran all 18,099 existing non-Geometry JVM assertions, 2,334 catalogue / responsive breakpoint assertions, nine source-order checks and six packaging/source tests. Parsed 63 Java files and validated XML and Sketchware metadata. The UI adapter itself requires Android compilation and real-device validation; no runtime/device parity is claimed.
