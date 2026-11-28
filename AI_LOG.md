# AI Log — ReelLog

Record of every GenAI-assisted step (Claude Code, model Claude Opus 5.5). Code produced in a phase is
marked `// Reference: GenAI see prompt (P<n>) in report`.

**How this log is organised**
- **P0** is the full master prompt, given once at the start of the session.
- **P1, P2, …** each show the prompt for that phase: its task from the master prompt (its row in the
  phase table plus the parts of the spec it implements).
- **P1a, P1b, …** are extra prompts I gave during a phase that produced or changed code, design or
  documentation content, copied verbatim. Housekeeping prompts (e.g. "build", workflow or commit-message
  preferences) are not logged.

---

## My role

ReelLog's code was written with Claude Code (Claude Opus 5.5) as a pair programmer. Every phase is logged below,
and AI-assisted code is marked. My part:

- **Design:** wrote the design document (purpose, use cases, screen flow, database design, architecture) that the
  whole build follows. The phased build plan in P0 was drafted from that document.
- **Directing the build:** ran it one phase at a time, reviewed each phase's diff and explanation before
  committing it myself, and kept the commit history incremental (one commit per phase).
- **Testing:** ran every phase on the emulator and my own phone (CRUD, search, offline mode, shake, TalkBack,
  large text, dark mode, Irish) and logged the results under "My changes".
- **Design decisions and fixes:** found that TMDB facts were editable and Save was off-screen on small phones, and
  redesigned the Add/Edit flow (P8a); fixed the compileSdk 37 build failure; chose Room 2.8.5 because of the
  Kotlin 2.2.10 constraint; set the "Watched at" default, the delete button styling, the snackbar duration,
  the star size, the search debounce and the shake threshold from testing and more.
- **Assets:** created the colour theme in Material Theme Builder and 10 icons in Vector Asset Studio.

## P0 — Master prompt (verbatim)

````markdown
# ReelLog — Build Prompt (paste into Claude Code at the root of the Android Studio project)

You are my pair programmer for my Mobile Software Development CA (TU Dublin). I am building **ReelLog**, an offline film diary in Kotlin + Jetpack Compose. My design document is final; build to it. This is assessed individual work: I must be able to **explain and modify every line** in a viva, and the college forbids submitting an entirely AI-generated project. So:

- Work in the **phases below, one at a time**. After each phase: build (`./gradlew assembleDebug`), fix errors, then **stop** and give me (a) what changed, file by file, (b) a plain-English explanation of how the new code works and how the data flows, (c) 3 questions an examiner is likely to ask about it, with short answers. Wait for me to say "next".
- **Do not run `git commit`.** I review and commit myself after each phase, using the commit message you suggest.
- Keep code simple enough for a 3rd-year student to defend. Prefer clear, well-commented code over clever code. Every file gets a header comment explaining its role.
- Mark AI-assisted code with: `// Reference: GenAI see prompt (P<n>) in report`, where `P<n>` is the phase number.
- Maintain two files at the project root as you go:
  - `AI_LOG.md` — per phase: the prompt I gave (copy my message verbatim), a summary of your output, the files touched, and what I changed afterwards (leave a `My changes:` line for me to fill).
  - `DESIGN_CHANGES.md` — any place the implementation differs from the design doc below, and why.
- No hard-coded user-facing text anywhere. Every string goes in `values/strings.xml` **and** `values-ga/strings.xml` (Irish) in the same phase it is introduced.

 - Don't run Gradle while I'm syncing in Android Studio. Ask me before building.

---

## Fixed technical constraints (marks are halved if these are wrong)

- I have already created the project in **Android Studio Quail 2026.1.1 Patch 2** from the *Empty Activity* template. Do not recreate it. Package: `com.example.reellog`.
- `libs.versions.toml`: `agp = "9.2.1"`, `kotlin = "2.2.10"`. compileSdk 37, targetSdk 36, minSdk **33**.
- **Room + KSP at the latest stable versions** compatible with Kotlin 2.2.10 — check the actual current stable versions; do not guess. Use the version catalog for every dependency.
- AGP 9 has built-in Kotlin support; follow its current setup (Compose compiler plugin, KSP) rather than older AGP 8 patterns. If a build fails because of plugin setup, explain the fix.
- Material 3 only. No deprecated APIs (e.g. use `HorizontalDivider`, `SwipeToDismissBox`, type-safe Navigation Compose routes with `@Serializable`).

## Things I do by hand (do not fake them — tell me when it's time)

1. **Material Theme Builder**: I export light + dark schemes to `ui/theme/Color.kt` / `Theme.kt`. Seed colour is the deep red from my design (`#8B1A1A`-ish) with an amber accent. Until then, use placeholders and leave `// TODO: replace with Theme Builder export`.
2. **Vector Asset Studio**: I create the vector drawables (nav bar icons, empty-state illustrations, star icons if needed, app icon). Tell me the exact names you expect (e.g. `ic_diary`, `ic_watchlist`, `ic_empty_diary`) and reference those `R.drawable` names. Do not use `Icons.Default.*` for these specific assets.
3. **TMDB API key**: I put `TMDB_API_KEY=...` in `local.properties`. You expose it via `BuildConfig` and make sure `local.properties` is git-ignored.

---

## The app (from my design document)

**Purpose:** private, offline-first film diary. Log films you've watched (date, where, rating, notes), keep a watchlist, and shake the phone to pick a random film from the watchlist.

### Architecture (keep this layout)

```
com.example.reellog/
├ MainActivity.kt            // Scaffold, NavHost, bottom bar
├ ReelLogApp.kt + AppContainer.kt   // manual DI: database, Retrofit, repository
├ ui/screens/  DiaryScreen, WatchlistScreen, AddEditFilmScreen, FilmDetailScreen
├ ui/components/  StarRating.kt (custom), SwipeFilmRow.kt (swipe + undo), PosterImage.kt
├ ui/theme/  Theme Builder output
├ viewmodel/  FilmViewModel (list + CRUD state), SearchViewModel (TMDB search state)
├ data/local/  Film.kt, FilmDao.kt, AppDatabase.kt, Converters if needed
├ data/remote/  TmdbApi.kt, TmdbDtos.kt (Retrofit + kotlinx.serialization)
├ data/repository/  FilmRepository.kt  // single source of truth
└ sensor/  ShakeDetector.kt  // wraps SensorManager
```

Data flow: Room `Flow` → Repository → ViewModel `StateFlow` → Screen. Events go the other way. Screens never touch the DB or network. ViewModels survive rotation and use `viewModelScope`.

### Database — one table `films` (entity `Film`)

| field | type | notes |
|---|---|---|
| id | Int | PK, autoGenerate |
| tmdbId | Int? | null if added manually |
| title | String | required |
| releaseYear | Int? | |
| posterPath | String? | TMDB path only; Coil loads + caches |
| overview | String? | synopsis |
| status | String | `WATCHED` / `WATCHLIST` (use an enum + TypeConverter or a constant set) |
| rating | Float? | 0.5–5, watched only |
| watchedDate | Long? | epoch millis |
| watchedAt | String? | `CINEMA` / `HOME` / `STREAMING` |
| isRewatch | Boolean | default false |
| notes | String? | |
| dateAdded | Long | for watchlist sort |

DAO: `getByStatus(status): Flow<List<Film>>` (Diary ordered by `watchedDate DESC`, Watchlist by `dateAdded DESC`), `getById(id): Flow<Film?>`, `@Insert`, `@Update`, `@Delete`. All four of INSERT / SELECT / UPDATE / DELETE must be visibly used in the app.

### Screens

1. **Diary** (start destination, list): `LazyColumn` of WATCHED films, newest first — poster thumbnail, title, star rating, date, venue. Tap → Film Detail. **Swipe left to delete** with an **Undo snackbar** (Undo re-INSERTs the same row). FAB "+" → Add Film. Empty state with vector illustration + text.
2. **Watchlist** (list): `LazyColumn` of WATCHLIST films with date added. Banner "Shake to pick a film". FAB "+" → Add Film in watchlist mode. Shake or "Pick for me" button → random film → Film Detail.
3. **Add/Edit Film** (input): TMDB search field with results (poster, title, year) → selecting one pre-fills title/year/poster/synopsis. Then: date picker (`DatePickerDialog`, defaults to today), "Watched at" `ExposedDropdownMenuBox`, custom **StarRating** (half stars, 0.5–5), Rewatch `Switch`, Notes field. Save button disabled until title + rating are valid (rating only required for WATCHED; watchlist mode hides watched-only fields). Edit mode pre-fills from DB and UPDATEs. Back with unsaved changes → "Discard changes?" `AlertDialog`.
4. **Film Detail** (extra): large poster, title (year), rating, date, venue, synopsis, notes. Edit and Delete buttons; Delete asks for confirmation (`AlertDialog`) then DELETEs and returns. For WATCHLIST films, show "Mark as watched" → opens Add/Edit pre-filled, saving UPDATEs status to WATCHED with rating/date.

Bottom `NavigationBar` with Diary + Watchlist tabs (hidden on Add/Edit and Detail). Proper back stack (`popUpTo`, `launchSingleTop`, `restoreState`).

### Technical feature 1 — Network (TMDB)

- Retrofit + kotlinx.serialization converter + OkHttp; `GET /3/search/movie?query=...`. Poster base `https://image.tmdb.org/t/p/w342`.
- Debounce typing (~400 ms) in `SearchViewModel`; expose a sealed UI state: `Idle / Loading / Success(results) / Empty / Error`.
- No internet or API error → message "Can't reach TMDB: enter details manually", and the form still works fully offline (manual entry).
- Coil 3 for posters with placeholder + error vector drawable and `contentDescription` = film title.
- `INTERNET` permission in the manifest.

### Technical feature 2 — Sensor (accelerometer shake)

- `ShakeDetector` wraps `SensorManager`; threshold on acceleration magnitude minus gravity; ignore repeats within 1 s.
- Registered only while Watchlist is on screen (`DisposableEffect` + lifecycle), unregistered on leave — be ready to explain why (battery).
- On shake: pick a random watchlist film, short vibration/haptic feedback, navigate to its Detail.
- Empty watchlist → snackbar "Add films to your watchlist first". No accelerometer → hide shake hint, show "Pick for me" button only.

### Extra UI feature (not in labs)

- Custom `StarRating` composable: tappable + draggable half stars, 48dp touch targets, and semantics so TalkBack reads "Rating: 3.5 out of 5" and supports adjust actions.
- Swipe-to-delete row with animated background + Undo snackbar.

### Polish that moves the grade to "Excellent" (do these in the polish phase, not before)

- Light/dark theme from Theme Builder; respects system setting.
- Meaningful animations: `AnimatedVisibility` for search results/empty states, `animateItem()` in the lists, a shared-element or crossfade transition from list poster to Detail poster if it stays simple.
- Accessibility: `contentDescription` on all images/icons (decorative ones null), headings marked with `semantics { heading() }`, 48dp targets, works at 200% font scale, contrast from Theme Builder, merged semantics on list rows so TalkBack reads a row as one item.
- Irish (`values-ga`) complete for every string, including plurals and content descriptions. Use natural Irish; flag any phrase you're unsure of so I can check it.

---

## Phases (each = one commit I make)

Order is set so a gradable app exists as early as possible.

| # | Phase | Suggested commit |
|---|---|---|
| P1 | Version catalog + Gradle: Room, KSP, Navigation (type-safe), Lifecycle/ViewModel Compose, kotlinx.serialization, Retrofit, OkHttp, Coil 3. Build passes. | `Add dependencies for Room, Navigation, Retrofit, Coil` |
| P2 | `Film` entity, `FilmDao`, `AppDatabase`, `FilmRepository`, `AppContainer`/Application class. | `Add Room database, DAO and repository` |
| P3 | Navigation skeleton: routes, `NavHost`, bottom bar, four placeholder screens, strings in EN + GA. | `Add navigation with bottom bar and screen stubs` |
| P4 | `FilmViewModel` + Diary and Watchlist lists from Room, empty states. | `Show diary and watchlist from Room` |
| P5 | Add/Edit screen with manual entry, date picker, dropdown, switch, validation, INSERT + UPDATE, discard dialog. | `Add add/edit film screen with validation` |
| P6 | Film Detail, delete with confirm, Mark as watched. | `Add film detail with edit, delete, mark watched` |
| P7 | Custom `StarRating` + swipe-to-delete with Undo. | `Add star rating component and swipe to delete with undo` |
| P8 | TMDB search (Retrofit, debounce, states, offline fallback) + Coil posters. | `Add TMDB search and poster loading` |
| P9 | Shake detector + Pick for me + haptics. | `Add shake to pick random watchlist film` |
| P10 | Theme Builder + vector asset hook-up (after I export them), dark mode check. | `Apply Theme Builder theme and vector assets` |
| P11 | Accessibility + animations + complete Irish translation pass. | `Accessibility, animations and Irish translation` |
| P12 | Code review: remove dead code, check every file has comments and references, Logcat clean, final `DESIGN_CHANGES.md` + `AI_LOG.md`. | `Tidy code, comments and documentation` |

---

## After P12, give me

1. **Screencast script (1–3 min, narrated)** that shows every deliverable in order: CRUD (insert, list, update, delete + undo), TMDB search + offline fallback, shake pick, star rating, swipe, Irish language switch, dark mode, TalkBack reading a row, Theme Builder + Vector Asset proof.
2. **Viva crib sheet**: architecture in 5 sentences; how a film goes from the Save tap to the Diary list; why Flow/StateFlow; why the sensor is unregistered; how the API key is kept out of GitHub; what I'd do next (Tag table many-to-many, export/backup).
3. A checklist mapping each brief requirement to the file(s) that satisfy it.

Start with P1. First, read `gradle/libs.versions.toml`, both `build.gradle.kts` files and `AndroidManifest.xml` and tell me what's there before changing anything.
````

**Output:** Read `libs.versions.toml`, both `build.gradle.kts` files, `AndroidManifest.xml`, plus
`settings.gradle.kts`, `gradle.properties`, `.gitignore` and the wrapper, and reported what was there and the
plan for P1. No files changed.

---

## P1 — Dependencies (version catalog + Gradle)

**Prompt:**
> **P1** | Version catalog + Gradle: Room, KSP, Navigation (type-safe), Lifecycle/ViewModel Compose, kotlinx.serialization, Retrofit, OkHttp, Coil 3. Build passes.

> `libs.versions.toml`: `agp = "9.2.1"`, `kotlin = "2.2.10"`. compileSdk 37, targetSdk 36, minSdk **33**.
> **Room + KSP at the latest stable versions** compatible with Kotlin 2.2.10 — check the actual current stable versions; do not guess. Use the version catalog for every dependency.
> AGP 9 has built-in Kotlin support; follow its current setup (Compose compiler plugin, KSP) rather than older AGP 8 patterns.

> **TMDB API key**: I put `TMDB_API_KEY=...` in `local.properties`. You expose it via `BuildConfig` and make sure `local.properties` is git-ignored.

**Summary of output:**
- Checked current stable versions directly in Google Maven and Maven Central (2026-11-28),
  including the kotlin-stdlib each library is built against, to keep the project compatible with
  Kotlin 2.2.10.
- Added Room 2.8.5 (+ Room Gradle plugin, schema export), KSP 2.3.14, Navigation Compose 2.10.2,
  Lifecycle 2.11.1 (runtime-compose, viewmodel-compose), kotlinx-serialization 1.9.0 + plugin,
  Retrofit 3.0.0 + kotlinx-serialization converter, OkHttp 5.5.1 and Coil 3.3.0 (compose + network-okhttp).
- Turned on `buildConfig` and added `BuildConfig.TMDB_API_KEY`, read from git-ignored `local.properties`
  (checked with `git check-ignore`; the file isn't tracked).
- Header comments added to the Gradle files explaining their role.
- Build: `./gradlew assembleDebug` succeeded first time, with no compiler warnings. The resolved
  kotlin-stdlib is 2.2.21, still on the Kotlin 2.2 line.

**Files touched:** `gradle/libs.versions.toml`, `build.gradle.kts`, `app/build.gradle.kts`,
`AI_LOG.md`, `DESIGN_CHANGES.md`

### P1a — Document the version decisions
**Prompt (verbatim):**
> "Add an entry to DESIGN_CHANGES.md explaining the Room 2.8.5 vs Room 3 decision and the Coil/serialization versions, with the Kotlin 2.2.10 reason."

**Output:** Rewrote the P1 section of `DESIGN_CHANGES.md` into one entry: the Kotlin 2.2.10 constraint,
a version table (newest stable vs version used, and why) for Coil, kotlinx-serialization and Room, and three
reasons for Room 2.8.5 over Room 3 (Kotlin version, separate API, viva-defensible).
**Files touched:** `DESIGN_CHANGES.md`

**My changes:**
- Build failed after the template sync with AAR metadata errors: core-ktx 1.19.1, core 1.19.1 and lifecycle-runtime-compose 2.11.0 require compileSdk 37. I raised compileSdk to 37 (installed SDK Platform 37) and kept targetSdk 36 / minSdk 33, because the brief requires targetSdk 36 and compileSdk only controls which APIs are available at compile time.
- My Mac was crashing during Gradle sync (Android Studio left a 2.2 GB java_error_in_studio.hprof heap dump). I limited Gradle memory in gradle.properties (-Xmx2g, MaxMetaspaceSize 512m, kotlin daemon 1g, workers.max=2, parallel=false), pointed the terminal JAVA_HOME at Android Studio's bundled JBR so only one Gradle daemon runs, and freed disk space (11 GB → 38 GB free).
- Reviewed the dependency versions. Accepted Room 2.8.5 over Room 3, Coil 3.3.0 and kotlinx-serialization 1.9.0, because newer releases are compiled with Kotlin 2.3/2.4 and the brief fixes Kotlin at 2.2.10. Room 2 also matches the lab code.
- Updated the P0 prompt to state compileSdk 37 so later phases didn't revert it.

---

## P2 — Room database, DAO and repository

**Prompt:**
> **P2** | `Film` entity, `FilmDao`, `AppDatabase`, `FilmRepository`, `AppContainer`/Application class.

> **Database — one table `films` (entity `Film`)**: id (Int, PK, autoGenerate), tmdbId (Int?, null if added manually), title (String, required), releaseYear (Int?), posterPath (String?, TMDB path only; Coil loads + caches), overview (String?, synopsis), status (String, `WATCHED` / `WATCHLIST` (use an enum + TypeConverter or a constant set)), rating (Float?, 0.5–5, watched only), watchedDate (Long?, epoch millis), watchedAt (String?, `CINEMA` / `HOME` / `STREAMING`), isRewatch (Boolean, default false), notes (String?), dateAdded (Long, for watchlist sort)
>
> DAO: `getByStatus(status): Flow<List<Film>>` (Diary ordered by `watchedDate DESC`, Watchlist by `dateAdded DESC`), `getById(id): Flow<Film?>`, `@Insert`, `@Update`, `@Delete`.

> `ReelLogApp.kt + AppContainer.kt   // manual DI: database, Retrofit, repository` … `data/repository/  FilmRepository.kt  // single source of truth`
>
> Data flow: Room `Flow` → Repository → ViewModel `StateFlow` → Screen. Events go the other way. Screens never touch the DB or network.

**Summary of output:**
- `Film` entity matching the design table, with `FilmStatus` and `WatchedAt` enums.
- `Converters` stores the enums as their names (TEXT).
- `FilmDao` with `getByStatus` (one query; a `CASE` sorts the Diary by `watchedDate` and the
  Watchlist by `dateAdded`, newest first), `getById`, and `@Insert` / `@Update` / `@Delete` as
  suspend functions. Reads return `Flow`.
- `AppDatabase` (version 1, schema exported to `app/schemas/`).
- `FilmRepository` wraps the DAO, the only data entry point for ViewModels.
- `AppContainer` (manual DI, lazy database) and `ReelLogApp` (Application class), registered in the manifest.
- No UI or strings in this phase.
- Build: `./gradlew assembleDebug` succeeded with no warnings. Room exported the schema to
  `app/schemas/com.example.reellog.data.local.AppDatabase/1.json`; the generated `CREATE TABLE` matches
  the design table (enums stored as TEXT, `isRewatch` as INTEGER 0/1).

**Files touched:** `data/local/Film.kt`, `data/local/Converters.kt`, `data/local/FilmDao.kt`,
`data/local/AppDatabase.kt`, `data/repository/FilmRepository.kt`, `AppContainer.kt`, `ReelLogApp.kt`,
`AndroidManifest.xml`, `AI_LOG.md`, `DESIGN_CHANGES.md`, `app/schemas/.../1.json` (generated)

### P2a — Restructure the AI log
**Prompt (verbatim):**
> "In AI_LOG.md: add the full master prompt once at the top as P0. For each phase entry, write the prompt as the specific task for that phase (quoted from the master prompt's phase table and spec), not just "next". Also log any extra prompts I give (fixes, questions) as sub-entries like P2a, P2b."

**Output:** Restructured this file: P0 holds the full master prompt; each phase quotes its task from P0
and lists the short message that started it as the trigger; extra prompts are logged as lettered
sub-entries (P1a, P2a).
**Files touched:** `AI_LOG.md`

**My changes:**
- Reviewed the Film entity against my design document's database table. Fields, types and nullability match. Status and watchedAt are enums stored as text through a TypeConverter instead of raw strings (recorded in DESIGN_CHANGES.md).
- Committed the exported Room schema (app/schemas/.../1.json) so future migrations can be checked against it.
- Restructured this AI log: P0 holds the master prompt, each phase quotes its task, extra prompts are sub-entries, and housekeeping prompts are left out.
- Set the workflow so Android Studio sync and terminal Gradle builds never run at the same time (memory issue from P1).

---

## P3 — Navigation skeleton

**Prompt:**
> **P3** | Navigation skeleton: routes, `NavHost`, bottom bar, four placeholder screens, strings in EN + GA.

> Bottom `NavigationBar` with Diary + Watchlist tabs (hidden on Add/Edit and Detail). Proper back stack (`popUpTo`, `launchSingleTop`, `restoreState`).

> Material 3 only. No deprecated APIs (e.g. use `HorizontalDivider`, `SwipeToDismissBox`, type-safe Navigation Compose routes with `@Serializable`).

> **Vector Asset Studio**: I create the vector drawables (nav bar icons, empty-state illustrations, star icons if needed, app icon). Tell me the exact names you expect (e.g. `ic_diary`, `ic_watchlist`, `ic_empty_diary`) and reference those `R.drawable` names. Do not use `Icons.Default.*` for these specific assets.

> No hard-coded user-facing text anywhere. Every string goes in `values/strings.xml` **and** `values-ga/strings.xml` (Irish) in the same phase it is introduced.

**Summary of output:**
- `ui/navigation/Routes.kt`: `@Serializable` routes: `DiaryRoute`, `WatchlistRoute` (data objects),
  `AddEditRoute(filmId?, watchlistMode, markAsWatched)` covering add / add-to-watchlist / edit / mark-as-watched,
  and `DetailRoute(filmId)`.
- `MainActivity.kt`: outer `Scaffold` with a `NavigationBar` (shown only on the two tabs), a `NavHost`
  with `composable<Route>` entries and `toRoute()` for arguments, and a `navigateToTab()` helper using
  `popUpTo(start) { saveState }`, `launchSingleTop`, `restoreState`. `consumeWindowInsets` stops the
  system-bar padding being applied twice.
- Four placeholder screens, each with its own `Scaffold` + `TopAppBar`, and buttons wired to real navigation
  (FABs to Add/Edit, Back, Edit, and a temporary "Open sample film details" button on Diary to test the Detail route).
- `values/strings.xml` + new `values-ga/strings.xml`. Uncertain Irish is marked `CHECK`.
- Temporary placeholder vector drawables `ic_diary`, `ic_watchlist`, `ic_add`, `ic_arrow_back`, `ic_edit`,
  each with a TODO to replace via Vector Asset Studio under the same name.
- Build: passed; two Kotlin annotation-target warnings fixed with `@param:`. `lintDebug`: no missing-translation
  or hard-coded-text issues.

**Files touched:** `MainActivity.kt`, `ui/navigation/Routes.kt`, `ui/screens/DiaryScreen.kt`,
`ui/screens/WatchlistScreen.kt`, `ui/screens/AddEditFilmScreen.kt`, `ui/screens/FilmDetailScreen.kt`,
`res/values/strings.xml`, `res/values-ga/strings.xml`, `res/drawable/ic_diary.xml`, `ic_watchlist.xml`,
`ic_add.xml`, `ic_arrow_back.xml`, `ic_edit.xml`, `AI_LOG.md`, `DESIGN_CHANGES.md`

### P3a — Placeholder drawable list
**Prompt (verbatim):**
> "Keep a list of every placeholder drawable you create (name + where it's used) at the bottom of DESIGN_CHANGES.md, so I can replace them all in Vector Asset Studio at P10."

**Output:** Added a "Placeholder drawables to replace" table as the last section of `DESIGN_CHANGES.md`:
name, where it's used, what it is, suggested Material Symbol, phase added, and a replaced checkbox for the
five P3 placeholders. Future placeholders are added to the same table.
**Files touched:** `DESIGN_CHANGES.md`

**My changes:**
- Tested on device: switching between the Diary and Watchlist tabs keeps each tab's state, + opens Add Film, Back returns to the tab I came from, and the bottom bar is hidden on Add/Edit and Detail.
- Switched the phone language to Irish and checked the tab labels and screen titles use values-ga/strings.xml.
- Kept Claude's placeholder vector drawables so the build works. I'll replace them with my own Vector Asset Studio icons (same names) in P10, and the list is tracked in DESIGN_CHANGES.md.

---

## P4 — Diary and Watchlist lists from Room

**Prompt:**
> **P4** | `FilmViewModel` + Diary and Watchlist lists from Room, empty states.

> 1. **Diary** (start destination, list): `LazyColumn` of WATCHED films, newest first — poster thumbnail, title, star rating, date, venue. Tap → Film Detail. […] FAB "+" → Add Film. Empty state with vector illustration + text.
> 2. **Watchlist** (list): `LazyColumn` of WATCHLIST films with date added. […] FAB "+" → Add Film in watchlist mode.

> Data flow: Room `Flow` → Repository → ViewModel `StateFlow` → Screen. Events go the other way. Screens never touch the DB or network. ViewModels survive rotation and use `viewModelScope`.

**Summary of output:**
- `viewmodel/FilmViewModel.kt`: `diaryState` / `watchlistState` built from the repository Flows with
  `stateIn(viewModelScope, WhileSubscribed(5_000), …)`; `FilmListUiState(films, isLoading)`; a
  `ViewModelProvider.Factory` that gets the repository from `ReelLogApp.container` (manual DI).
- `DiaryScreen` / `WatchlistScreen` collect state with `collectAsStateWithLifecycle()` and show a
  `LazyColumn` of Material 3 `ListItem` rows (keyed by id, `HorizontalDivider` between rows), tap → Detail.
  Diary row: title, "date · venue", "★ rating". Watchlist row: "Title (year)", "Added <date>".
- `ui/components/EmptyState.kt` (illustration + title + hint) and `ui/components/FilmFormatting.kt`
  (locale-aware date and rating, venue → string resource).
- Strings for empty states, row text and venues in EN + GA (uncertain Irish marked `CHECK`); removed the
  temporary "Open sample film details" button and string.
- Placeholder drawables `ic_empty_diary`, `ic_empty_watchlist` (added to the table in `DESIGN_CHANGES.md`).
- Build and lint: passed with no warnings from the new code; EN and GA string keys match.

**Files touched:** `viewmodel/FilmViewModel.kt`, `ui/screens/DiaryScreen.kt`, `ui/screens/WatchlistScreen.kt`,
`ui/components/EmptyState.kt`, `ui/components/FilmFormatting.kt`, `res/values/strings.xml`,
`res/values-ga/strings.xml`, `res/drawable/ic_empty_diary.xml`, `res/drawable/ic_empty_watchlist.xml`,
`AI_LOG.md`, `DESIGN_CHANGES.md`

**My changes:**
- Changed the date style in FilmFormatting.kt from MEDIUM to LONG so the month is written in full ("28 November 2026"), which reads more naturally for a diary. Kept ofLocalizedDate so dates follow the device language (Irish month names).
- Reworded the Diary and Watchlist empty-state messages in values/ and values-ga/strings.xml so they tell the user what to do next, not just that the list is empty.

---

## P5 — Add/Edit film screen with validation

**Prompt:**
> **P5** | Add/Edit screen with manual entry, date picker, dropdown, switch, validation, INSERT + UPDATE, discard dialog.

> 3. **Add/Edit Film** (input): […] date picker (`DatePickerDialog`, defaults to today), "Watched at" `ExposedDropdownMenuBox`, custom **StarRating** (half stars, 0.5–5), Rewatch `Switch`, Notes field. Save button disabled until title + rating are valid (rating only required for WATCHED; watchlist mode hides watched-only fields). Edit mode pre-fills from DB and UPDATEs. Back with unsaved changes → "Discard changes?" `AlertDialog`.

> No internet or API error → […] the form still works fully offline (manual entry).

**Summary of output:**
- `viewmodel/FilmFormState.kt` (new): the form's fields as an immutable data class; validation
  (`isTitleValid`, `isYearValid`, `isRatingValid`, `canSave`); `toFilm()` / `fromFilm()`; `todayUtcMillis()`.
- `FilmViewModel`: `formState` StateFlow; `startForm()` (new film, or loads the film once with `first()` for
  edit / mark-as-watched, guarded against rotation); `updateForm { it.copy(…) }`; `hasUnsavedChanges()`;
  `saveForm()` → `repository.insert()` (new) or `repository.update()` (edit), then `isSaved = true`.
- `AddEditFilmScreen`: scrolling form: title, year (digits only), and for watched films only: date
  (`DatePickerDialog`, today by default, no future dates), venue (`ExposedDropdownMenuBox`), temporary rating
  `Slider` (P7 replaces it), Rewatch `Switch` row (`toggleable`, 48dp); notes; Save `Button` enabled by `canSave`.
  `BackHandler` + top-bar back show a "Discard changes?" `AlertDialog` when there are unsaved changes.
  `LaunchedEffect(isSaved)` closes the screen after saving.
- `FilmFormatting`: new `formatWatchedDate()` (UTC, matching the DatePicker); the Diary uses it.
- Strings for the form and dialog in EN + GA (uncertain Irish marked `CHECK`); Irish empty-state titles updated
  to match my edited English titles; removed unused `stub_coming_soon`. Placeholder drawable `ic_calendar`.
- Build and lint: passed; one false-positive `PluralsCandidate` (years, not counts) suppressed on that string.

**Files touched:** `viewmodel/FilmFormState.kt`, `viewmodel/FilmViewModel.kt`, `ui/screens/AddEditFilmScreen.kt`,
`ui/screens/DiaryScreen.kt`, `ui/components/FilmFormatting.kt`, `res/values/strings.xml`,
`res/values-ga/strings.xml`, `res/drawable/ic_calendar.xml`, `AI_LOG.md`, `DESIGN_CHANGES.md`

**My changes:**
- Tested INSERT: added a film manually and it appeared at the top of the Diary straight away (Room Flow → StateFlow).
- Tested validation: Save stays disabled until a title and rating are entered, and the field shows an error message.
- Tested the "Discard changes?" dialog on Back with unsaved edits, both the Discard and Keep editing options.
- Checked watchlist mode hides the watched-only fields (date, venue, rating, rewatch) and saves with status WATCHLIST.
- Rotated the phone mid-form and my typing was kept, because startForm() returns early if the form already exists in the ViewModel.
- Changed the default "Watched at" to HOME in FilmFormState (new films, and watchlist films being marked as watched via `?: WatchedAt.HOME` in fromFilm), because most of my viewing is at home, so it saves a tap. Editing an existing film still keeps its saved venue.
---

## P6 — Film detail with edit, delete and mark as watched

**Prompt:**
> **P6** | Film Detail, delete with confirm, Mark as watched.

> 4. **Film Detail** (extra): large poster, title (year), rating, date, venue, synopsis, notes. Edit and Delete buttons; Delete asks for confirmation (`AlertDialog`) then DELETEs and returns. For WATCHLIST films, show "Mark as watched" → opens Add/Edit pre-filled, saving UPDATEs status to WATCHED with rating/date.

> DAO: […] All four of INSERT / SELECT / UPDATE / DELETE must be visibly used in the app.

**Summary of output:**
- `FilmViewModel`: `FilmDetailUiState(film, isLoading, isDeleted)`; `startDetail(id)` collects
  `repository.getFilm(id)` in `viewModelScope` (guarded against rotation, so Detail stays up to date after
  Edit / Mark as watched); `deleteFilm(film)` → `repository.delete()` (DELETE), then `isDeleted = true`.
- `FilmDetailScreen` (replaces the stub): title (year); for watched films: rating, date watched, venue, and
  rewatch; for watchlist films: date added and a "Mark as watched" `Button`; then synopsis and notes when present.
  Top bar: Back, Edit and Delete icons. Delete opens a confirmation `AlertDialog` naming the film;
  `LaunchedEffect(isDeleted)` returns to the list after the DELETE.
- `MainActivity`: Detail's `onMarkWatched` → `AddEditRoute(filmId, markAsWatched = true)`; saving there
  UPDATEs the row to WATCHED (P5 form logic).
- All four SQL operations are now used in the UI: SELECT (lists, Detail), INSERT (Add), UPDATE (Edit,
  Mark as watched), DELETE (Detail).
- Strings for Detail and the delete dialog in EN + GA (uncertain Irish marked `CHECK`); removed the last
  temporary stub strings. Placeholder drawable `ic_delete`.
- `DESIGN_CHANGES.md`: P6 notes, including my HOME default for "Watched at".
- Build and lint: passed with no warnings from the new code; EN and GA string keys match.

**Files touched:** `viewmodel/FilmViewModel.kt`, `ui/screens/FilmDetailScreen.kt`, `MainActivity.kt`,
`res/values/strings.xml`, `res/values-ga/strings.xml`, `res/drawable/ic_delete.xml`, `AI_LOG.md`,
`DESIGN_CHANGES.md`

**My changes:**

- Tested UPDATE: edited a film's rating and notes from Detail. Detail and the Diary showed the new values straight away, because startDetail() keeps collecting getFilm(id) as a Flow.
- Tested Mark as watched: the film moved from the Watchlist to the Diary with its rating and date, an UPDATE of the same row (status WATCHLIST → WATCHED) rather than a new insert. "Watched at" started on Home from my P5 change.
- Tested DELETE from Detail: Cancel keeps the film, and confirming removes it and returns to the list. All four of INSERT/SELECT/UPDATE/DELETE are now used in the app.
- Coloured the dialog's Delete button with the theme's error colour (ButtonDefaults.textButtonColors) so the destructive action stands out from Cancel, following Material 3 guidance.

## P7 — Star rating component and swipe to delete with undo

**Prompt:**
> **P7** | Custom `StarRating` + swipe-to-delete with Undo.

> - Custom `StarRating` composable: tappable + draggable half stars, 48dp touch targets, and semantics so TalkBack reads "Rating: 3.5 out of 5" and supports adjust actions.
> - Swipe-to-delete row with animated background + Undo snackbar.

> 1. **Diary** […] **Swipe left to delete** with an **Undo snackbar** (Undo re-INSERTs the same row).

> `ui/components/  StarRating.kt (custom), SwipeFilmRow.kt (swipe + undo), PosterImage.kt`

**Summary of output:**
- `ui/components/StarRating.kt` (new): input mode = five 48dp boxes; `pointerInput` with
  `detectTapGestures` and `detectHorizontalDragGestures` converts the touch x-position to 0.5–5 (rounded up to
  the next half, mirrored for RTL); `rememberUpdatedState` for the callback. Display mode = small read-only
  stars. Semantics: `clearAndSetSemantics` with `stateDescription` "Rating: 3.5 out of 5",
  `progressBarRangeInfo` (0–5, 9 steps) and `setProgress` for TalkBack adjust gestures; display mode uses a
  content description.
- `ui/components/SwipeFilmRow.kt` (new): `SwipeToDismissBox` (end-to-start only, Material 3 1.4 `onDismiss`
  overload); background colour (`animateColorAsState`) and bin icon scale (`animateFloatAsState`) animate when
  the swipe passes the threshold; a "Delete" `CustomAccessibilityAction` for TalkBack.
- `FilmViewModel.restoreFilm(film)`: Undo re-INSERTs the same `Film`, keeping its original id.
- `DiaryScreen`: rows wrapped in `SwipeFilmRow`; `deleteWithUndo()` DELETEs, then `showSnackbar(…, "Undo")`,
  and on `ActionPerformed` calls `restoreFilm`. Rows show display-mode stars instead of "★ 3.5".
- `AddEditFilmScreen`: temporary `Slider` replaced by `RatingInput` (label + `StarRating`).
  `FilmDetailScreen`: rating shown as stars.
- Strings in EN + GA: spoken rating, deleted snackbar, Undo (Irish Undo marked `CHECK`); removed unused
  `rating_value`. Placeholder drawables `ic_star`, `ic_star_half` (auto-mirrored), `ic_star_outline`.
- Build and lint: passed with no warnings from the new code; EN and GA string keys match.

**Files touched:** `ui/components/StarRating.kt`, `ui/components/SwipeFilmRow.kt`, `viewmodel/FilmViewModel.kt`,
`ui/screens/DiaryScreen.kt`, `ui/screens/AddEditFilmScreen.kt`, `ui/screens/FilmDetailScreen.kt`,
`res/values/strings.xml`, `res/values-ga/strings.xml`, `res/drawable/ic_star.xml`, `ic_star_half.xml`,
`ic_star_outline.xml`, `AI_LOG.md`, `DESIGN_CHANGES.md`

### P7a — Fix empty-state titles and delete message
**Prompt (verbatim):**
> Fix two string issues in values/strings.xml and values-ga/strings.xml, change nothing else, and log it as P7a in AI_LOG.md:
>
> 1. Empty states: the titles repeat the "Tap +" hint that's already in the message. Make the titles short and keep the hint only in the message:
>    - diary_empty_title: "No films yet" / "Níl aon scannán fós"
>    - watchlist_empty_title: "Your watchlist is empty" / "Tá do liosta folamh"
>    Leave diary_empty_message and watchlist_empty_message as they are.
>
> 2. delete_message: add a second sentence saying the action can't be undone:
>    - EN: "“%1$s” will be removed from ReelLog. This can’t be undone."
>    - GA: "Bainfear “%1$s” de ReelLog. Ní féidir é seo a chealú."
>
> Then build and tell me when it's done.

**Output:** Shortened `diary_empty_title` and `watchlist_empty_title` in EN and GA so the "Tap +" hint
appears only in the empty-state messages (left unchanged). Added "This can’t be undone." /
"Ní féidir é seo a chealú." to `delete_message` in EN and GA, using `\u` escapes like the other quoted
strings. No other changes. Build passed.
**Files touched:** `res/values/strings.xml`, `res/values-ga/strings.xml`, `AI_LOG.md`

**My changes:**

- P6 and P7 were committed together because the phases ran back to back before I committed P6.
- Tested StarRating on device: tapping and dragging both set half-star values, and the Save button only enables once a rating is set.
- Increased the input star size from 36dp to 40dp in StarRating.kt so the stars are easier to see and hit, while each still sits in a 48dp touch target.
- Tested swipe-to-delete: the background turns red and the bin icon grows once the swipe passes the threshold, and releasing deletes the row.
- Tested Undo: the film comes back in the same position, because restoreFilm() re-INSERTs the same Film with its original id.
- Changed the Undo snackbar from SnackbarDuration.Short to Long so users (especially TalkBack users) have enough time to tap Undo.
- Reviewed the running app and found my P4 empty-state edit had put the "Tap +" hint in both the title and the message, so I asked for the titles to be shortened (P7a).

---

## P8 — TMDB search and poster loading

**Prompt:**
> **P8** | TMDB search (Retrofit, debounce, states, offline fallback) + Coil posters.

> ### Technical feature 1 — Network (TMDB)
> - Retrofit + kotlinx.serialization converter + OkHttp; `GET /3/search/movie?query=...`. Poster base `https://image.tmdb.org/t/p/w342`.
> - Debounce typing (~400 ms) in `SearchViewModel`; expose a sealed UI state: `Idle / Loading / Success(results) / Empty / Error`.
> - No internet or API error → message "Can't reach TMDB: enter details manually", and the form still works fully offline (manual entry).
> - Coil 3 for posters with placeholder + error vector drawable and `contentDescription` = film title.
> - `INTERNET` permission in the manifest.

> 3. **Add/Edit Film** (input): TMDB search field with results (poster, title, year) → selecting one pre-fills title/year/poster/synopsis.

> **TMDB API key**: I put `TMDB_API_KEY=...` in `local.properties`. You expose it via `BuildConfig` and make sure `local.properties` is git-ignored.

**Summary of output:**
- `data/remote/TmdbDtos.kt` (new): `@Serializable` `TmdbSearchResponse` and `TmdbMovieDto` (`@SerialName` for
  `release_date` / `poster_path`; computed `releaseYear`).
- `data/remote/TmdbApi.kt` (new): Retrofit interface `searchMovies(query)` for `GET 3/search/movie`; base and
  poster URL constants; `TmdbAuthInterceptor` adds `BuildConfig.TMDB_API_KEY` to every request (v3 key as
  `api_key`, or a read-access token as a Bearer header).
- `AppContainer`: builds `OkHttpClient` (interceptor, no logging), `Json { ignoreUnknownKeys = true }`, Retrofit
  with the kotlinx.serialization converter, and `TmdbApi`; passes it to `FilmRepository`.
- `FilmRepository.searchTmdb(query)`: the only place the network is called.
- `viewmodel/SearchViewModel.kt` (new): sealed `SearchUiState` (Idle / Loading / Success / Empty / Error);
  `onQueryChange()` debounces by cancelling the previous `Job` and `delay(400)`; catches `IOException`,
  `HttpException` and `SerializationException` as `Error`; `clear()`; factory.
- `FilmFormState`: new `tmdbId`, `posterPath`, `overview` fields, saved and loaded with the film.
  `FilmViewModel.applySearchResult()` pre-fills title, year, poster and synopsis.
- `AddEditFilmScreen`: when adding, `TmdbSearchSection` at the top: search field, progress bar,
  result rows (poster, title, year; max 8), "No films found", or the offline message in the error colour.
  Choosing a result fills the form and clears the search. New poster preview and optional Synopsis field.
- `ui/components/PosterImage.kt` (new): Coil 3 `AsyncImage` with placeholder / error / fallback vector drawables
  and `contentDescription` = film title. Used on Diary and Watchlist rows (thumbnail), Detail (large),
  search results and the form preview.
- `AndroidManifest.xml`: `INTERNET` permission.
- Strings in EN + GA (Irish error message marked `CHECK`); placeholder drawables `ic_search`,
  `ic_poster_placeholder`, `ic_poster_error`.
- Checked the key from `local.properties` against TMDB with one terminal request: HTTP 200 (key not printed).
- Build and lint: passed with no warnings from the new code; EN and GA string keys match.

**Files touched:** `data/remote/TmdbDtos.kt`, `data/remote/TmdbApi.kt`, `AppContainer.kt`,
`data/repository/FilmRepository.kt`, `viewmodel/SearchViewModel.kt`, `viewmodel/FilmFormState.kt`,
`viewmodel/FilmViewModel.kt`, `ui/components/PosterImage.kt`, `ui/screens/AddEditFilmScreen.kt`,
`ui/screens/DiaryScreen.kt`, `ui/screens/WatchlistScreen.kt`, `ui/screens/FilmDetailScreen.kt`,
`AndroidManifest.xml`, `res/values/strings.xml`, `res/values-ga/strings.xml`, `res/drawable/ic_search.xml`,
`ic_poster_placeholder.xml`, `ic_poster_error.xml`, `AI_LOG.md`, `DESIGN_CHANGES.md`

### P8a — Redesign the Add/Edit form around the chosen film
**Prompt (verbatim):**
> Redesign the Add/Edit form (log it as P8a, and add a DESIGN_CHANGES.md entry):
>
> 1. When adding, show only the TMDB search box at first. Picking a result shows a read-only film card (poster, title, year, synopsis) with a "Change film" button. Title, year and synopsis are NOT editable for TMDB films.
> 2. Add a "Can't find it? Enter manually" text button under the search. Only that reveals the editable title and year fields (the offline fallback). Also show this automatically with the existing "Can't reach TMDB" message.
> 3. When editing a film that has a tmdbId, show the same read-only card. Only the personal fields (date, watched at, rating, rewatch, notes) are editable.
> 4. Move Save into a fixed bottom bar (Scaffold bottomBar) so it's always visible, disabled until valid.
> 5. Keep all strings in EN + GA.

**Output:**
- `FilmFormState`: new `isManualEntry` (true when editing a film without a `tmdbId`) and computed
  `hasFilm = tmdbId != null || isManualEntry`.
- `FilmViewModel`: `applySearchResult()` clears `isManualEntry`; new `startManualEntry()` and
  `clearFilmChoice()` ("Change film"); `hasUnsavedChanges()` ignores `isManualEntry`.
- `AddEditFilmScreen`: `FilmCard` (read-only `OutlinedCard`: poster, title, year, synopsis, "Change film"
  only when adding) for TMDB films; otherwise the search section (adding only) with a
  "Can't find it? Enter manually" `TextButton`, and `ManualFilmFields` (title, year, synopsis) once manual entry
  is on. `LaunchedEffect(searchState)` turns manual entry on when the state is `Error`. Personal fields show
  only when `hasFilm`. Save moved into `SaveBar` in the Scaffold `bottomBar` (with `imePadding`, so it sits
  above the keyboard).
- Strings `action_change_film` and `action_enter_manually` in EN + GA (Irish marked `CHECK`).
- `DESIGN_CHANGES.md`: new P8a section.
- Build and lint: passed with no warnings from the new code; EN and GA string keys match.
**Files touched:** `viewmodel/FilmFormState.kt`, `viewmodel/FilmViewModel.kt`, `ui/screens/AddEditFilmScreen.kt`,
`res/values/strings.xml`, `res/values-ga/strings.xml`, `AI_LOG.md`, `DESIGN_CHANGES.md`

**My changes:**

- Tested the Add screen on device and found two design problems: TMDB facts (title, year, synopsis) were still editable after picking a result, which lets users enter wrong data, and Save was off-screen on small phones. I redesigned the flow so TMDB films show as a read-only card, manual entry is behind "Can't find it? Enter manually" (offline fallback), and Save sits in a fixed bottom bar (P8a).
- Tested TMDB search on my phone: typing a title lists results with posters, and picking one fills the read-only card. "Change film" returns to the search.
- Tested offline with Airplane mode: the "Can't reach TMDB" message appears and manual entry opens automatically, so a film can still be logged without internet (as promised in my design).
- Checked the Save bar stays visible above the keyboard, and posters load in the Diary and on Detail through Coil (cached, so they reappear offline after the first load).
- Changed the search debounce from 400 ms to 500 ms in SearchViewModel, because on my phone 400 ms fired a request mid-word while typing. 500 ms sends fewer TMDB requests and still feels instant.
- Added my TMDB API key to local.properties (git-ignored) and confirmed it isn't in the repo.

---

## P9 — Shake to pick a random watchlist film

**Prompt:**
> **P9** | Shake detector + Pick for me + haptics.

> ### Technical feature 2 — Sensor (accelerometer shake)
> - `ShakeDetector` wraps `SensorManager`; threshold on acceleration magnitude minus gravity; ignore repeats within 1 s.
> - Registered only while Watchlist is on screen (`DisposableEffect` + lifecycle), unregistered on leave — be ready to explain why (battery).
> - On shake: pick a random watchlist film, short vibration/haptic feedback, navigate to its Detail.
> - Empty watchlist → snackbar "Add films to your watchlist first". No accelerometer → hide shake hint, show "Pick for me" button only.

> 2. **Watchlist** (list): […] Banner "Shake to pick a film". […] Shake or "Pick for me" button → random film → Film Detail.

**Summary of output:**
- `sensor/ShakeDetector.kt` (new): `SensorEventListener` around `SensorManager`'s accelerometer;
  `sqrt(x² + y² + z²) − GRAVITY_EARTH > 12 m/s²` counts as a shake; 1 s cooldown with
  `SystemClock.elapsedRealtime()`; `start()` / `stop()` (register / unregister, `SENSOR_DELAY_UI`);
  `isAvailable` is false with no accelerometer.
- `FilmViewModel.randomWatchlistFilm()`: `watchlistState.value.films.randomOrNull()`.
- `WatchlistScreen`: `DisposableEffect` with a `LifecycleEventObserver` (start on `ON_RESUME`, stop on
  `ON_PAUSE` and in `onDispose`); `rememberUpdatedState` so the detector always calls the latest callback;
  `pickRandomFilm()` shared by shake and the button: haptic `Confirm` and navigate to Detail, or a snackbar
  when the watchlist is empty (only one at a time). `PickBanner` above the list: "Shake to pick a film" plus a
  "Pick for me" `FilledTonalButton`; hint hidden without an accelerometer.
- `AndroidManifest.xml`: `<uses-feature android:name="android.hardware.sensor.accelerometer" android:required="false" />`.
- Strings in EN + GA (two Irish phrases marked `CHECK`). No new drawables.
- Build and lint: passed with no warnings from the new code; EN and GA string keys match.

**Files touched:** `sensor/ShakeDetector.kt`, `viewmodel/FilmViewModel.kt`, `ui/screens/WatchlistScreen.kt`,
`AndroidManifest.xml`, `res/values/strings.xml`, `res/values-ga/strings.xml`, `AI_LOG.md`, `DESIGN_CHANGES.md`

**My changes:**

- Tested shake on my phone with 3 films in the Watchlist: a shake opens a random film's Detail with a short vibration, and repeated shakes within 1 second don't open several screens.
- Tested with an empty watchlist: shaking shows "Add films to your watchlist first".
- Checked the sensor only listens on the Watchlist tab: shaking on Diary or Detail does nothing, because the listener is unregistered when the screen leaves (saves battery).
- Tuned SHAKE_THRESHOLD in ShakeDetector.kt from 12f to 14f because on my phone walking triggered it. 
- Tested the "Pick for me" button gives the same random pick without shaking.
---

## P10 — Apply Theme Builder theme and vector assets

**Prompt:**
> **P10** | Theme Builder + vector asset hook-up (after I export them), dark mode check.

> 1. **Material Theme Builder**: I export light + dark schemes to `ui/theme/Color.kt` / `Theme.kt`. Seed colour is the deep red from my design (`#8B1A1A`-ish) with an amber accent. […]
> 2. **Vector Asset Studio**: I create the vector drawables (nav bar icons, empty-state illustrations, star icons if needed, app icon). Tell me the exact names you expect […] and reference those `R.drawable` names. Do not use `Icons.Default.*` for these specific assets.

> - Light/dark theme from Theme Builder; respects system setting.

**Summary of output:**
- **Theme:** my Theme Builder export (a zip saved as `~/Downloads/Theme.kt`, containing `ui/theme/Color.kt`, `Theme.kt`
  and `Type.kt`) copied into `ui/theme`, replacing the template purple theme. Colours and roles are unchanged.
  Edits:
  - package name fixed, and `AppTheme` renamed to `ReelLogTheme`
  - `dynamicColor` default set to `false`, so the red/amber scheme shows instead of wallpaper colours on Android 12+
  - the always-true `SDK_INT >= S` check removed (lint `ObsoleteSdkInt`)
  - header comments added
- **Window theme:** `values-night/themes.xml` added, so the launch splash and window background are dark in dark
  mode. The template's unused `values/colors.xml` was deleted (lint `UnusedResources`).
- **Icons:** checked that every drawable is drawn with Compose `Icon`, whose tint overrides the
  `android:tint="#000000"` in the Vector Asset Studio files, so icons follow the theme in light and dark. The two
  poster drawables (Coil) keep their fixed grey, which is visible on `surfaceVariant` in both schemes. No screen
  hard-codes a colour.
- Build and lint: passed with no warnings from the new code. The template's `UnusedResources` and
  `ObsoleteSdkInt` warnings are now gone.

**Files touched:** `ui/theme/Color.kt`, `ui/theme/Theme.kt`, `ui/theme/Type.kt`, `res/values/themes.xml`,
`res/values-night/themes.xml` (new), `res/values/colors.xml` (deleted), `AI_LOG.md`, `DESIGN_CHANGES.md`

### P10a — Apply my icons and Theme Builder export
**Prompt (verbatim):**
> I've made 10 icons in Vector Asset Studio (ic_add, ic_arrow_back, ic_calendar, ic_delete, ic_diary, ic_edit, ic_empty_diary, ic_empty_watchlist, ic_star, ic_watchlist), overwriting the placeholders. I'm keeping the placeholders for ic_star_half, ic_star_outline, ic_search, ic_poster_placeholder and ic_poster_error — update the table in DESIGN_CHANGES.md to show which were replaced and note why the rest were kept. My Theme Builder export is at ~/Downloads/Theme.kt (check ~/Downloads for a matching Color.kt or Type.kt too, or a folder/zip with that name). Apply it to ui/theme/ (fix the package name, keep ReelLogTheme as the function name, light + dark). Then do P10: hook everything up, make sure icons tint correctly in light and dark mode, and build.

**Output:**
- Found that `~/Downloads/Theme.kt` is a zip archive (no separate `Color.kt` or `Type.kt`). Extracted it and
  applied it as described in the P10 summary.
- `DESIGN_CHANGES.md`: placeholder table updated (10 ✅ Replaced, 5 kept), with a note on why each kept one
  still works in both themes. Also a new P10 section on the theme, dynamic colour, the night window theme and icon tinting.
- No code changes were needed for the 10 new icons, because they use the same `R.drawable` names.

**Files touched:** as in the P10 summary.

**My changes:**

- Created the theme in Material Theme Builder (primary #8B1A1A deep red from my design, secondary #F2A93B amber) and exported it for Jetpack Compose (screenshot kept as proof).
- Created 10 icons in Vector Asset Studio (ic_add, ic_arrow_back with auto-mirroring, ic_calendar, ic_delete, ic_diary, ic_edit, ic_empty_diary, ic_empty_watchlist, ic_star, ic_watchlist), replacing the generated placeholders under the same names. Kept 5 placeholders where no matching icon was available in my Vector Asset Studio icon set (recorded in DESIGN_CHANGES.md).
- Recovered drawables that were accidentally deleted while replacing icons, using git restore, so the launcher icon and remaining placeholders came back without losing the new icons.
- Tested on my phone in light and dark mode: colours switch with the system setting and all icons stay visible, because Compose tints them from the theme.

---

## P11 — Accessibility, animations and Irish translation

**Prompt:**
> **P11** | Accessibility + animations + complete Irish translation pass.

> - Meaningful animations: `AnimatedVisibility` for search results/empty states, `animateItem()` in the lists, a shared-element or crossfade transition from list poster to Detail poster if it stays simple.
> - Accessibility: `contentDescription` on all images/icons (decorative ones null), headings marked with `semantics { heading() }`, 48dp targets, works at 200% font scale, contrast from Theme Builder, merged semantics on list rows so TalkBack reads a row as one item.
> - Irish (`values-ga`) complete for every string, including plurals and content descriptions. Use natural Irish; flag any phrase you're unsure of so I can check it.

**Summary of output:**
- **Accessibility:**
  - `semantics { heading() }` on all screen titles, the Detail film title and the empty-state titles.
  - `PosterImage` takes an explicit `contentDescription`: the film title on the Detail poster, `null` in rows,
    search results and the film card, where the title is already text (avoids TalkBack reading it twice).
  - `onClickLabel` on list rows ("open details") and search results ("choose this film").
  - Polite live regions on "No films found" and "Can't reach TMDB".
- **Animations:**
  - `animateItem()` on Diary and Watchlist rows.
  - `AnimatedVisibility` fade for empty states, and expand for the manual and personal fields in Add/Edit.
  - `AnimatedContent` (keyed by state type) for the search states.
  - An explicit 300ms cross-fade on the `NavHost`. Shared-element poster transition skipped as not "simple"
    (reason in DESIGN_CHANGES).
- **Irish:** every key present in both languages; two wordings improved (`CHECK`); new click-label strings.
  No plurals needed (no counted strings).
- Build and lint: passed with no warnings from the new code; EN and GA string keys match.

**Files touched:** `ui/components/PosterImage.kt`, `ui/components/EmptyState.kt`, `ui/screens/DiaryScreen.kt`,
`ui/screens/WatchlistScreen.kt`, `ui/screens/FilmDetailScreen.kt`, `ui/screens/AddEditFilmScreen.kt`,
`MainActivity.kt`, `res/values/strings.xml`, `res/values-ga/strings.xml`, `AI_LOG.md`, `DESIGN_CHANGES.md`

**My changes:**

- Tested "Rating: X out of 5" and can be adjusted.
- Tested at the largest font size: text wraps and nothing is cut off.
- Reviewed the Irish strings marked CHECK in values-ga/

---

## P12 — Tidy code, comments and documentation

**Prompt:**
> **P12** | Code review: remove dead code, check every file has comments and references, Logcat clean, final `DESIGN_CHANGES.md` + `AI_LOG.md`.

**Summary of output:**
- **Dead code:**
  - Scanned every Kotlin file for unused imports and declarations. The app's own code had none; the only
    unused imports were in the Theme Builder files, and they were removed.
  - Removed `backup_rules.xml` and `android:fullBackupContent` (only read on Android 11 and below; minSdk 33).
  - Removed the activity's redundant `android:label` (lint `RedundantLabel`).
- **Comments and references:**
  - Every Kotlin file starts with a header comment; every AI-written file has `Reference: GenAI see prompt (P<n>)`.
  - Headers added to `settings.gradle.kts`, `AndroidManifest.xml` and the two template tests.
  - The template TODO in `data_extraction_rules.xml` was replaced with the backup decision.
  - The 5 kept placeholder drawables say "kept on purpose" instead of "TODO".
  - The `ShakeDetector` threshold comment was corrected to about 1.4 g (14f).
- **Logcat:** installed on the emulator and clicked through Diary → Watchlist → Add → TMDB search. No exceptions or
  warnings from the app, and the TMDB key never appears in Logcat. The crash buffer only held an emulator
  hardware service (`android.hardware…`), not ReelLog.
- **Docs:** `DESIGN_CHANGES.md` has a final P12 section (including the 14 m/s² threshold update to P9). This entry
  completes the log.
- Build, lint and unit tests: passed, 0 lint errors. The 9 lint warnings left all come from the fixed constraints
  (AGP 9.2.1, targetSdk 36, and library versions pinned for Kotlin 2.2.10).

**Files touched:** `ui/theme/Theme.kt`, `ui/theme/Type.kt`, `sensor/ShakeDetector.kt`, `AndroidManifest.xml`,
`res/xml/data_extraction_rules.xml`, `res/xml/backup_rules.xml` (deleted), `res/drawable/ic_star_half.xml`,
`ic_star_outline.xml`, `ic_search.xml`, `ic_poster_placeholder.xml`, `ic_poster_error.xml`, `settings.gradle.kts`,
`test/.../ExampleUnitTest.kt`, `androidTest/.../ExampleInstrumentedTest.kt`, `AI_LOG.md`, `DESIGN_CHANGES.md`

**My changes:**

- Final run-through on my phone of every screen and feature (add via search and manually, edit, mark watched, delete + undo, shake, Irish, dark mode) with Logcat filtered to the app: no crashes or errors.
- Reviewed the cleanup: header comments on every file, the unused backup_rules.xml template file removed, and the kept placeholder drawables marked as intentional.

---

## After P12 — Screencast script, viva crib sheet and requirements checklist

**Prompt:**
> ## After P12, give me
>
> 1. **Screencast script (1–3 min, narrated)** that shows every deliverable in order: CRUD (insert, list, update, delete + undo), TMDB search + offline fallback, shake pick, star rating, swipe, Irish language switch, dark mode, TalkBack reading a row, Theme Builder + Vector Asset proof.
> 2. **Viva crib sheet**: architecture in 5 sentences; how a film goes from the Save tap to the Diary list; why Flow/StateFlow; why the sensor is unregistered; how the API key is kept out of GitHub; what I'd do next (Tag table many-to-many, export/backup).
> 3. A checklist mapping each brief requirement to the file(s) that satisfy it.

**Summary of output:**
- `FINAL_DELIVERABLES.md` (new), with three parts:
  1. **Screencast script:** about 2:45, with a setup checklist and a timed table of what's on screen and what to
     say, in the requested order.
  2. **Viva crib sheet:** the five items asked for, traced through the real function names, plus quick answers to
     likely follow-ups.
  3. **Requirements → files checklist:** covers the master prompt's requirements. ⚠️ marks the documented
     differences (P8a redesign, decorative row posters, crossfade instead of shared element, 5 kept
     placeholders and the template app icon).
- Facts checked against the code, DESIGN_CHANGES and the git history. No app code changed, so no build was needed.

**Files touched:** `FINAL_DELIVERABLES.md` (new), `AI_LOG.md`

**My changes:**

---

## P13 — Per-app language support

**Prompt:**
> add per language support

**Summary of output:**
- Turned on Android 13+ per-app language. `app/build.gradle.kts` sets `androidResources { generateLocaleConfig = true }`,
  and the new `res/resources.properties` (`unqualifiedResLocale=en`) says the default `values` folder is English.
  AGP generates a locale list (`en`, `ga`) and adds `android:localeConfig` to the merged manifest. Android then
  shows Settings → Apps → ReelLog → Language. No Kotlin code or new strings were needed (minSdk 33).
- Tested on the emulator by setting only ReelLog to Irish (`cmd locale set-app-locales … ga`). The tabs, content
  descriptions and dates showed in Irish while the phone stayed in English, and the app was then set back to follow
  the system language.
- `DESIGN_CHANGES.md`: new P13 section (an extra, not in the design). `FINAL_DELIVERABLES.md`: checklist row added,
  and per-app language removed from "what I'd do next".
- Build and lint: passed (0 errors; the same 9 version warnings from the fixed constraints).

**Files touched:** `app/build.gradle.kts`, `res/resources.properties` (new), `DESIGN_CHANGES.md`,
`FINAL_DELIVERABLES.md`, `AI_LOG.md`

**My changes:**
