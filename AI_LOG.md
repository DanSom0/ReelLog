# AI Log — ReelLog

Record of every GenAI-assisted phase (Claude Code). Code produced in a phase is marked
`// Reference: GenAI see prompt (P<n>) in report`.

---

## P1 — Dependencies (version catalog + Gradle)

**Prompt (verbatim):**
> The full ReelLog build prompt (pasted at the start of the session, see appendix of report), followed by:
> "Go ahead with P1."

**Summary of output:**
- Checked current stable versions directly in Google Maven and Maven Central (2026-11-28),
  including the kotlin-stdlib each library is built against, to keep the project compatible with
  Kotlin 2.2.10.
- Added Room 2.8.5 (+ Room Gradle plugin, schema export), KSP 2.3.14, Navigation Compose 2.10.2,
  Lifecycle 2.11.1 (runtime-compose, viewmodel-compose), kotlinx-serialization 1.9.0 + plugin,
  Retrofit 3.0.0 + kotlinx-serialization converter, OkHttp 5.5.1 and Coil 3.3.0 (compose + network-okhttp).
- Turned on `buildConfig` and added `BuildConfig.TMDB_API_KEY`, read from git-ignored `local.properties`.
- Header comments added to the Gradle files explaining their role.

**Follow-up prompt (verbatim):**
> "Add an entry to DESIGN_CHANGES.md explaining the Room 2.8.5 vs Room 3 decision and the Coil/serialization versions, with the Kotlin 2.2.10 reason."

**Build:** `./gradlew assembleDebug` succeeded first time, with no compiler warnings. The resolved
kotlin-stdlib is 2.2.21, still on the Kotlin 2.2 line.

**Files touched:** `gradle/libs.versions.toml`, `build.gradle.kts`, `app/build.gradle.kts`,
`AI_LOG.md`, `DESIGN_CHANGES.md`

**My changes:**
None, reviewed versions
