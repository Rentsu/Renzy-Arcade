# APK dependency inventory (preliminary SBOM)

Audit date: 2026-12-23. Input: owner-supplied Renzy_Arcade_signed.apk.
SHA-256: `b22931eda7f11756db58b8823e36155fd6322875fa0451341adac89f79f2a23a`.

Static ZIP and DEX class-definition inspection: 76,502,167 bytes, 57 DEX files,
28 files under assets/licenses, three ARM64 binaries. This is not a complete
SBOM, signature verification, or proof that this APK matches current source.

| Component family | Evidence | Version / notice status |
| --- | --- | --- |
| AndroidX | androidx class definitions | Exact modules/versions and upstream notices pending |
| Kotlin standard library | kotlin classes | Version and notices pending |
| Kotlin coroutines | kotlinx.coroutines classes | Version and notices pending |
| Google Android libraries | com.google.android classes | Artifact mapping and notices pending |
| Apache HTTP | org.apache.http classes | Exact implementation/version and notices pending |
| Apache Commons | org.apache.commons classes | Artifact mapping and notices pending |
| JetBrains annotations | org.jetbrains.annotations classes | Version and notices pending |
| IntelliJ annotations | org.intellij.lang classes | Version and notices pending |
| Error Prone annotations | com.google.errorprone classes | Version and notices pending |
| JBox2D | org.jbox2d classes | 2.2.1.1 documented in source; binary version not independently verified |
| Stockfish | libstockfish.so | Existing notices; exact corresponding source verification required |
| Renzy Chess | librenzy_chess.so | Separate project; license unchanged, redistribution rights to verify |
| Renzy Connect Four | librenzy_connect_four.so | Separate project; license unchanged, redistribution rights to verify |

AndroidX families observed include core, appcompat, activity, fragment,
constraintlayout, recyclerview, emoji2, graphics.shapes, dynamicanimation,
viewpager, viewpager2, lifecycle, vectordrawable, customview, concurrent,
arch.core, loader and coordinatorlayout. Package names are not Maven coordinates.

## Development credits (not a bundled dependency list)

Sketchware Pro, Android SDK/NDK, Clang/LLVM, CMake, Rust/Cargo and Python
are used or documented in the development workflow. Build tools alone do
not imply redistribution of their binaries. Audit linked C++ and Rust
runtime code and compiler support libraries separately.

## Release gate

- Export the resolved Sketchware build dependency graph with exact versions.
- Match APK class families to artifacts and retain applicable upstream
  copyright, license and NOTICE files, including native runtime notices.
- Review existing asset provenance and corresponding engine source obligations.
- Preserve earlier release notices and standalone engine licensing.
- Update the existing packaged notices and ArcadeLicenses viewer only with
  verified attributions; validate packaging and Android rendering.
- Do not describe this inventory as complete or publish a new combined APK
  until unresolved redistribution obligations have been reviewed.
