# QA evidence — source snapshot, 2026-12-22

Verified against [CI run 51004927207](https://github.com/Rentsu/Renzy-Arcade/actions/runs/51004927207),
job 157466715858, source commit
[`a2794375c3e65a5e2e98975e13f45da217cd3eaf`](https://github.com/Rentsu/Renzy-Arcade/commit/a2794375c3e65a5e2e98975e13f45da217cd3eaf).
Workflow conclusion: **success**. Counts below were read from the job log.
This is a source snapshot, not a test report for the published APK or future
commits.

| JVM suite | Passed assertions |
| --- | ---: |
| Achievement regression | 17,534 |
| Portable backup (30 save slots) | 122 |
| Backup edge regression | 469 |
| Catalog and responsive breakpoints | 2,334 |
| Theme regression | 338 |
| Gameplay palette | 429 |
| Near-miss | 28 |
| Renzy Chess | 36 |
| **Total** | **21,290** |

The backup edge total already includes 74 provider, 379 corrupt-save isolation,
3 default-only and 13 merge-precedence assertions. Do not count them twice.

Other verified results (not included in JVM total):

- 29 upstream UCI assertions.
- 9 source-order checks and 36 gameplay UI static checks.
- 9 packaging unittest cases.
- Native Connect Four tests: missing library, host JNI and bundled opening book.
- ARM64 engine ELF alignment and combined SWB packaging steps succeeded.

## Documentation audit

| Record | Finding |
| --- | --- |
| [TEST_REPORT.md](TEST_REPORT.md) | 20,704 is consistent with the original five-suite baseline logs, not current source. Historical packaging/capture claims were not independently replayed in this audit. |
| [tests/README.md](../tests/README.md) | Earlier five-suite description was stale; current harness includes eight Java suites. |
| [QA_CHECKLIST.md](QA_CHECKLIST.md) | Manual device items remain unmarked. Record persistence, newer engines and theme/audio need physical-device evidence. |
| [UI_AUDIT.md](UI_AUDIT.md) | Dated static audit; not evidence of rendered UI or accessibility certification. |
| [RENZY_CHESS_INTEGRATION.md](RENZY_CHESS_INTEGRATION.md) | Earlier pilot snapshot; not current whole-app verification. |
| [SAHUR_THEME.md](SAHUR_THEME.md) | Theme and near-miss counts match this CI run; Android/audio behavior stays unverified. |

The existing published release's checksum manifest and APK are not updated by
this source-only audit.

## Ongoing verification

Each CI run generates a host QA Markdown summary from its actual JVM and
packaging test output, attaches the raw logs, commit and run link as the
`RenzyArcade-host-qa` artifact, and displays the report in the run summary.
A report only certifies those host commands, not subsequent workflow jobs.
An absent report or failed workflow must not be treated as a full pass.
Artifacts are retained for seven days; link the run when recording results.
Never check a manual item without recorded observations.

**Needs Improvement:** Host regressions passed for the snapshot above.
Geometry physics, actual Android build/install, record durability under
process death, native execution on device, and visual/audio QA remain pending.
No version bump or release promotion. Prioritize device testing over further
feature additions.
