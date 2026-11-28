# Design Changes — ReelLog

Places where the implementation differs from (or adds detail to) the design document, and why.

---

## P1

### Library versions chosen to work with Kotlin 2.2.10

**The constraint.** The project uses Kotlin **2.2.10**, the version AGP 9.2.1's built-in Kotlin support
uses. The brief fixes it, so it cannot be raised. A Kotlin compiler can read libraries built with its own
version or one minor version newer: Kotlin 2.2 can read 2.3 libraries but not 2.4 ones. Libraries that
require a newer kotlin-stdlib also pull that newer standard library into the build, so the standard
library would no longer match the compiler. So for each library I used the newest stable release whose
published POM / Gradle module file requires kotlin-stdlib **2.2.x or older**. I checked this on Google
Maven and Maven Central on 2026-11-28.

| Library | Newest stable | Built with / requires | Used | Why |
|---|---|---|---|---|
| Coil 3 | 3.6.3 | 3.5+ → Kotlin 2.4; 3.4 → 2.3.10 | **3.3.0** (Kotlin 2.2.0) | 3.5+ cannot be read by Kotlin 2.2; 3.4 would pull in a 2.3 standard library |
| kotlinx-serialization-json | 1.13.0 | 1.12+ → 2.4.10; 1.11 → 2.3.20; 1.10 → 2.3.0 | **1.9.0** (Kotlin 2.2.0) | Same as Coil. The serialization runtime also has to match the serialization compiler plugin, which ships with Kotlin 2.2.10 |
| Room | 3.0.3 (`androidx.room3`) / 2.8.5 (`androidx.room`) | room3-compiler → 2.3.20; Room 2.8.5 → 2.1.20 | **2.8.5** | See below |

The lost features don't matter for ReelLog: Coil 3.3 already has the Compose `AsyncImage`, placeholders
and memory + disk caching, and serialization 1.9 covers everything needed for TMDB JSON and
`@Serializable` navigation routes. If the project moves to Kotlin 2.3+ later, these can be upgraded in
`libs.versions.toml` alone.

### Room 2 (androidx.room 2.8.5), not Room 3
- **Design:** Room at the latest stable version.
- **Implementation:** `androidx.room:room-runtime:2.8.5`, the latest stable release of Room 2.
- **Why:**
  1. **Kotlin version:** Room 3's compiler (`room3-compiler` 3.0.3) is built against Kotlin 2.3.20.
     Room 2.8.5 is built against 2.1.20, which works with Kotlin 2.2.10 and KSP 2.3.14 with no
     version gap.
  2. **A different library, not an upgrade:** Room 3 is published under a new group and package
     (`androidx.room3`). It has a different API: DAOs must be `suspend` or `Flow`, a SQLite driver must
     be configured, and the SupportSQLite APIs are gone. Using it would change the planned DAO and
     database code.
  3. **Easier to explain:** Room 2 matches the module labs and most Android documentation, so I can
     explain every line in the viva.
  - Room 2.8.5 is the newest stable release of the `androidx.room` library, and it supports everything
    the design needs (entity, `Flow` queries, `@Insert` / `@Update` / `@Delete`, KSP).

### TMDB API key exposed in P1 (planned for P8)
- `BuildConfig.TMDB_API_KEY` is set up in the Gradle phase because it is build configuration. If the key
  is missing it defaults to an empty string, so the build never fails without a key.

---

## P2

### `status` and `watchedAt` are Kotlin enums with TypeConverters
- **Design:** "`WATCHED` / `WATCHLIST` (use an enum + TypeConverter or a constant set)".
- **Implementation:** enums `FilmStatus` and `WatchedAt`, stored as TEXT by `Converters.kt`.
- **Why:** with enums the compiler rejects invalid values (a typo like `"WATCHLST"` can't compile), while
  the database still holds readable text. The column type is still a string, as in the design table.

### Repository has named methods for each list
- `FilmRepository.getDiary()` / `getWatchlist()` call the design's single DAO query `getByStatus(status)`.
  This keeps the ViewModels simple and the DAO exactly as designed.

### AppContainer holds only the database and repository for now
- The design puts Retrofit in `AppContainer` too. It's added in P8 with the TMDB code, so no unused
  network objects exist before then.

---

## P3

### Extra file: `ui/navigation/Routes.kt`
- Not in the design's file layout. The four `@Serializable` route types are kept in their own file so
  `MainActivity.kt` stays focused on the Scaffold, NavHost and bottom bar (as the design describes it).

### Icons are vector drawables, not `Icons.*`
- Material 3 1.4 (from the Compose BOM) no longer includes the `material-icons` library, and Google now
  recommends Material Symbols as vector drawables. So, besides the design's nav icons, the Back, Add and
  Edit icons are also `R.drawable` assets (`ic_arrow_back`, `ic_add`, `ic_edit`) made in Vector Asset Studio.
- Until then, they are temporary placeholder shapes, each marked `TODO` in the XML, like the
  Theme Builder placeholder approach.

### One Add/Edit route for four modes
- `AddEditRoute(filmId, watchlistMode, markAsWatched)` serves add-watched, add-to-watchlist, edit and
  mark-as-watched, matching the design's single Add/Edit screen.

---

## P4

### Extra files: `ui/components/EmptyState.kt` and `ui/components/FilmFormatting.kt`
- Not in the design's file layout. `EmptyState` is shared by the Diary and Watchlist (illustration + title +
  hint) so the two empty states look the same. `FilmFormatting` holds the date / rating / venue formatting
  used by the lists, and later by Detail and Add/Edit, so each value is shown the same way everywhere.

### One `FilmViewModel` exposes both lists
- `diaryState` and `watchlistState` are separate `StateFlow<FilmListUiState>` in the one `FilmViewModel`
  named in the design. `FilmListUiState` has an `isLoading` flag so the empty-state message doesn't flash
  before Room's first result arrives.

### Rating shown as text on Diary rows until P7
- Rows show "★ 3.5" for now; the custom `StarRating` component replaces it in P7. Posters are added in P8.

---

## P5

### Form state lives in `FilmViewModel`, with rules in a new `viewmodel/FilmFormState.kt`
- The design lists only `FilmViewModel` ("list + CRUD state"), so the Add/Edit form state is kept there
  (each screen gets its own instance, scoped to its back-stack entry). The form's fields, validation
  (`canSave`) and the Film ↔ form conversion are in a separate data class file so the ViewModel stays short
  and the rules can be unit-tested without the UI.

### Temporary rating slider until P7
- The design's custom half-star `StarRating` is built in P7. Until then a `Slider` (0–5, half steps,
  0 = not rated) provides the rating, so the "rating required for watched films" check already works.

### `watchedDate` is stored as UTC midnight
- Material 3's `DatePicker` works with UTC-midnight millis for a calendar day. `watchedDate` is stored in
  that form and shown with `formatWatchedDate()` (UTC), so a film watched on 5 March shows as 5 March in
  every time zone. `dateAdded` is a real timestamp and still uses the phone's time zone.

### Validation details not specified in the design
- Release year is optional; if entered it must be 1888 (the first films) to current year + 5 (announced
  films on the watchlist). Digits only, max 4.
- The date picker doesn't allow future dates (you can't have watched a film tomorrow).
- "Watched at" is optional (only title and rating are required, as in the design).
- Notes are shown in both watched and watchlist mode (they aren't watched-only in the design).
- "Title is required" appears only after the user has typed in the field, so a new empty form doesn't
  open full of errors; Save stays disabled either way.

---

## P6

### "Watched at" defaults to HOME (my change after P5)
- This replaces the P5 note that "Watched at" is optional. New watched films, and watchlist films being
  marked as watched, start with venue HOME (`FilmFormState`), because most of my viewing is at home and it
  saves a tap. The dropdown can't be cleared, so every watched film now has a venue.
- Side effect: editing an older film saved without a venue fills in HOME (`fromFilm` uses `?: WatchedAt.HOME`).

### Edit and Delete are icon buttons in the top bar
- The design says "Edit and Delete buttons". They are top-bar `IconButton`s with content descriptions
  ("Edit", "Delete film"), the usual Material 3 place for screen actions. "Mark as watched" is a full-width
  `Button` in the body because it's the main action for a watchlist film.

### Detail keeps watching the film in Room
- `FilmViewModel.startDetail()` collects `getById(id)` for as long as the Detail screen is on the back stack,
  so after Edit or Mark as watched the screen already shows the updated film when you return. The design
  doesn't specify this.

### Delete from Detail has no Undo
- As in the design: the confirmation dialog is the safety step. Undo is for swipe-to-delete on the Diary (P7).

### Poster and stars not yet on Detail
- The large poster is added in P8 (Coil) and the rating is text until the `StarRating` component in P7.

---

## P7

### Temporary rating UI replaced by `StarRating`
- The P5 temporary `Slider` and the P4 "★ 3.5" text are gone. `StarRating` is used for input on Add/Edit
  (tap or drag, half stars, 48dp targets) and for display on Diary rows and Film Detail.

### Star images are vector drawables
- The brief lists "star icons if needed" under Vector Asset Studio, so the stars are `ic_star`,
  `ic_star_half` and `ic_star_outline` (placeholders until P10) rather than shapes drawn in code.
  `ic_star_half` is auto-mirrored, and touch positions are mirrored too, for right-to-left languages.

### How TalkBack handles `StarRating`
- The design asks for "Rating: 3.5 out of 5" and adjust actions. In input mode the stars are one node with
  `stateDescription` (the spoken sentence), `progressBarRangeInfo` (0–5, 10 steps) and `setProgress`, so
  TalkBack treats it like a slider: swipe up/down (or volume keys) changes the rating by 0.5. In display mode
  it's one image with that sentence as its content description.

### Swipe-to-delete also has a TalkBack action
- Not in the design: a swipe gesture can't be performed with TalkBack, so each Diary row also has a "Delete"
  custom accessibility action that does the same delete + Undo.

### Swipe-to-delete is on the Diary only
- As in the design (Diary: "Swipe left to delete"). Watchlist films are deleted from Film Detail.
- Undo re-INSERTs the same `Film` object; because its id isn't 0, Room restores it with its original id.
  Swiping several films quickly queues their snackbars, one at a time.

---

## P8

### Retrofit is now in `AppContainer`
- This completes the P2 note: `AppContainer` builds the `OkHttpClient`, Retrofit and `TmdbApi`, and passes
  `TmdbApi` to `FilmRepository` with the DAO, as in the design.

### How the debounce is written
- The design asks for ~400 ms debounce in `SearchViewModel`. It's done with a coroutine `Job`: each keystroke
  cancels the previous job and starts one that does `delay(400)` before searching. This behaves like
  `Flow.debounce()` but avoids its `@FlowPreview` opt-in, and also cancels a request that's already running if
  the user keeps typing.
- Queries shorter than 2 characters aren't sent (state stays `Idle`). At most 8 results are shown.

### One error state for "offline" and "TMDB error"
- `Error` covers no internet (`IOException`), an HTTP error such as a missing or invalid key (`HttpException`),
  and an unreadable response. All show the design's "Can't reach TMDB: enter details manually", and the form
  still works. Only these exceptions are caught, so coroutine cancellation still works.

### API key handling
- `TmdbAuthInterceptor` adds the key to every request, so it's never in screen or ViewModel code. It accepts
  either TMDB key type: a v3 API key (as an `api_key` parameter) or a read-access token (as a Bearer header).
- No HTTP logging interceptor, because it would print the key to Logcat.

### Search only when adding; synopsis field and poster preview on the form
- The TMDB search box appears when adding a film (watched or watchlist), not when editing or marking as
  watched, since those already have their film.
- The design says choosing a result pre-fills the synopsis but doesn't list a synopsis field. The form has an
  optional "Synopsis" field so manual entries can have one too, and shows the chosen poster as a preview.
- Search results are used as `TmdbMovieDto` directly (no separate domain model), to keep the code short.

### Poster placeholders
- `PosterImage` (Coil `AsyncImage`) shows `ic_poster_placeholder` while loading or when a film has no poster
  (manual entry), and `ic_poster_error` if the download fails. They are drawn in mid grey (#888888) on a
  `surfaceVariant` box so they show in both light and dark themes. Coil caches posters, so ones already seen
  still show offline.
- Diary and Watchlist rows show a 48×72dp thumbnail; Detail shows a 180dp-wide poster.

---

## P8a

### Add/Edit form redesigned around the chosen film (my request after P8)
- **Design:** a TMDB search field whose result pre-fills title/year/poster/synopsis, followed by the form
  fields, with a Save button.
- **Implementation:**
  1. **Adding:** at first only the TMDB search box is shown. Picking a result shows a **read-only film card**
     (poster, title, year, synopsis) with a **"Change film"** button that goes back to the search. Title,
     year and synopsis can't be edited for TMDB films.
  2. **"Can't find it? Enter manually"** under the search is the only thing that reveals the editable title
     and year fields (plus the optional synopsis kept from P8). This is the offline fallback, so it also
     opens automatically when the "Can't reach TMDB" message appears.
  3. **Editing / marking as watched** a film with a `tmdbId` shows the same read-only card (without "Change
     film"); only the personal fields (date, watched at, rating, rewatch, notes) can be edited. Films without
     a `tmdbId` show the editable manual fields as before.
  4. **Save** is in a fixed `Scaffold` bottom bar, always visible and disabled until the form is valid. It
     moves above the keyboard while typing.
  5. Personal fields appear only once there's a film (chosen from TMDB or entered by hand).
- **Why:** films from TMDB keep TMDB's exact title, year and synopsis (no accidental edits), the screen starts
  simple (one search box), and Save no longer has to be scrolled to.
- **How it works:** `FilmFormState.isManualEntry` (set by the button, by the TMDB error state, or by editing a
  film without a `tmdbId`) and `hasFilm = tmdbId != null || isManualEntry` decide what's shown. Opening the
  manual fields on its own doesn't count as an unsaved change. This replaces the P8 notes on the editable
  synopsis field and poster preview for TMDB films.

---

## P9

### Shake detection details
- Threshold: the phone counts as shaken when the acceleration vector's length minus gravity
  (`SensorManager.GRAVITY_EARTH`) is over **12 m/s²** (about 1.2 g). Repeats within 1 s are ignored, as in the
  design. `SENSOR_DELAY_UI` (about 60 ms between readings) is enough for a shake and uses less battery
  than faster rates.
- Lifecycle: a `DisposableEffect` adds a `LifecycleEventObserver` to the Watchlist's back-stack entry.
  `ON_RESUME` starts the sensor, `ON_PAUSE` stops it (e.g. Detail opened on top, or app in background), and
  `onDispose` stops it when the Watchlist leaves the screen (e.g. switching to the Diary tab).
- `AndroidManifest.xml` declares the accelerometer with `<uses-feature … android:required="false" />`, so
  the app still installs on devices without one.

### Haptic feedback instead of the vibrator
- The design says "short vibration/haptic feedback". The pick uses Compose's `LocalHapticFeedback`
  (`HapticFeedbackType.Confirm`), which needs no `VIBRATE` permission and follows the user's system
  touch-feedback setting.

### Banner and "Pick for me"
- The banner ("Shake to pick a film" + "Pick for me") is shown above the list when the watchlist has films.
  When it's empty, the empty state shows instead, but shaking still works and gives the design's snackbar
  "Add films to your watchlist first" (one snackbar at a time, however many shakes).
- Without an accelerometer, the hint text is hidden and only the "Pick for me" button shows, as in the design.

---

## P10

### Theme Builder theme applied
- My Material Theme Builder export (deep red seed, amber accent) replaces the template purple theme in
  `ui/theme/Color.kt`, `Theme.kt` and `Type.kt`. Colour values and role assignments are exactly as exported.
  Changes: package name, `AppTheme` renamed to `ReelLogTheme`, and the redundant Android 12 version check removed.
- **Dynamic colour off (`dynamicColor = false`).** The export defaults to Material You wallpaper colours on
  Android 12+, and every supported device is 12+ (minSdk 33), so the brand colours would never show. The
  red/amber scheme from my design is used instead, in light and dark, following the system setting.
- The export also includes medium- and high-contrast schemes. They're kept as exported but not wired up
  (that would need Android 14's contrast setting); the standard schemes already meet Material contrast.
- Type scale: Theme Builder's default Material 3 typography (no custom font).

### Dark mode window theme
- Added `values-night/themes.xml` (`android:Theme.Material.NoActionBar`), so the launch splash and window
  background are dark in dark mode instead of flashing white before Compose draws.
- Removed the template's unused `values/colors.xml` (purple/teal), which nothing referenced.

### Icons tint with the theme
- Every icon is drawn with Compose `Icon`, which applies the theme colour as a tint, so the Vector Asset
  Studio `android:tint="#000000"` is overridden and icons are never black on dark backgrounds. Colours in use:
  - bars and buttons: `LocalContentColor` (e.g. `onSurface`, `onPrimaryContainer` on the FAB)
  - stars: `primary`
  - swipe delete: `onErrorContainer`
  - empty states: `onSurfaceVariant`
- No screen uses hard-coded colours; everything comes from `MaterialTheme.colorScheme`.

---

## P11

### Accessibility
- **Headings:** every screen title, the Detail film title and the empty-state titles use
  `semantics { heading() }`, so TalkBack users can jump between them.
- **Posters:** the design says a poster's `contentDescription` is the film title. That's kept for the large
  Detail poster. Small posters in list rows, search results and the Add/Edit film card are now decorative
  (`null`), because the title is shown as text right next to them. Otherwise, with the row's merged semantics,
  TalkBack would read the title twice ("Dune, Dune (2021), …").
- **Rows:** `clickable` already merges each row into one TalkBack item. Added `onClickLabel`, so TalkBack
  says "Double-tap to open details" (lists) or "Double-tap to choose this film" (search).
- **Search messages:** "No films found" and "Can't reach TMDB" are polite live regions, so TalkBack
  announces them when they appear, without moving focus away from the search box.
- Already in place from earlier phases: 48dp touch targets (IconButtons, StarRating boxes, Material
  buttons); StarRating's "Rating: 3.5 out of 5" with adjust actions; the swipe-delete custom action; every
  icon either labelled or decorative (`null`). Contrast comes from the Theme Builder scheme. At 200% font
  size, text wraps rather than clipping (no fixed heights on text; weighted rows such as the Watchlist banner).

### Animations
- `Modifier.animateItem()` on Diary and Watchlist rows: rows fade and slide into place on insert, delete
  and Undo.
- `AnimatedVisibility` (fade) for both empty states, e.g. after deleting the last film.
- `AnimatedVisibility` (expand/shrink) for the Add/Edit manual fields and personal fields when they appear.
- Search states use `AnimatedContent` (AnimatedVisibility's sibling for swapping between contents):
  Loading → results/"No films found"/offline message cross-fade and the height animates. Keyed by state type,
  so new results while typing update in place.
- **Screen transitions:** an explicit 300ms cross-fade in the `NavHost` (Navigation's default is 700ms).
  The design's shared-element poster transition was **not** done, because it would mean passing two
  animation scopes through every list and Detail composable. The prompt allowed it only "if it stays simple",
  so the cross-fade is the transition from list to Detail.
- All Compose animations follow the system "Remove animations" / animator-duration setting automatically.

### Irish translation pass
- Every key in `values/strings.xml` is in `values-ga/strings.xml`, including all content descriptions and
  the new TalkBack click labels.
- Two wordings improved (still marked `CHECK`): "Marcáil mar **fheicthe**" (lenition after *mar*), and
  "Tá teideal ag teastáil" instead of "Tá teideal riachtanach".
- No plurals are needed: no string contains a count. Irish has five plural forms (one/two/few/many/other)
  if a counted string is added later.

---

## P12

### Final review
- **Shake threshold (update to P9):** `SHAKE_THRESHOLD` is **14 m/s²** (about 1.4 g), not the 12 m/s² noted in
  P9. I tuned it on my phone because walking triggered a pick (see AI_LOG P9 "My changes").
- **Backup:** the template's `backup_rules.xml` and `android:fullBackupContent` were removed, because Android only
  reads them on Android 11 and below and minSdk is 33. `data_extraction_rules.xml` now states the decision: back
  up and transfer everything, including the Room database, so a user's diary survives a phone change. No
  secrets are stored on the device.
- **Manifest:** removed the activity's redundant `android:label` (it inherits the app's), clearing the last lint
  warning that came from the template.
- **Theme Builder files:** unused imports removed. Otherwise as exported (including the unused contrast schemes,
  see P10).
- **Kept placeholders:** their comments now say "kept on purpose" instead of "TODO: replace".
- **Not changed:** the Android Studio template tests (`ExampleUnitTest`, `ExampleInstrumentedTest`) are kept as a
  starting point for tests, with a header comment saying so.
- **Lint at the end:** 0 errors. The 9 remaining warnings come from the fixed constraints (AGP 9.2.1, targetSdk 36, and
  library versions pinned for Kotlin 2.2.10: newer versions available).
- **Logcat:** checked on the emulator (launch, tabs, Add, TMDB search). No exceptions or app warnings, only
  system and emulator output. The TMDB key never appears in Logcat (no HTTP logging), and `local.properties`
  is git-ignored.

---

## P13

### Per-app language (extra, after P12)
- **Not in the design:** added so Irish can be chosen for ReelLog alone, under **Settings → Apps → ReelLog →
  Language**, without switching the whole phone to Irish. It also makes the Irish part of the screencast quicker.
- **How:** `androidResources { generateLocaleConfig = true }` in `app/build.gradle.kts`, plus
  `res/resources.properties` (`unqualifiedResLocale=en`). At build time AGP generates a locale list from the
  `values` (English) and `values-ga` (Irish) folders and adds `android:localeConfig` to the manifest. minSdk 33
  means the framework's per-app language support (Android 13) is always there, so no AppCompat or code is needed.
- **No in-app language picker.** The system setting is the standard Android 13+ place for this, and a picker would
  add a screen and strings to maintain. It could be added later with `LocaleManager.applicationLocales`.
- Tested on the emulator: with only ReelLog set to `ga`, the tabs, TalkBack descriptions and dates
  ("28 Samhain 2026") switch to Irish while the phone stays in English. Afterwards it was set back to follow the system.

---

## Placeholder drawables to replace (Vector Asset Studio, P10)

Temporary placeholder vectors created so the app builds before the real assets exist. Each file has a
`TODO: TEMPORARY PLACEHOLDER` comment. To replace one: **File → New → Vector Asset**, type the exact name
below, and overwrite. No code changes are needed because the code already uses these `R.drawable` names.
*(This section stays at the bottom of the file and is updated whenever a placeholder is added.)*

| Name | Used in | What it is | Suggested Material Symbol | Added | Replaced? |
|---|---|---|---|---|---|
| `ic_diary` | `MainActivity.kt` (bottom bar) | Diary tab icon | Book / Menu book | P3 | ✅ Replaced (P10) |
| `ic_watchlist` | `MainActivity.kt` (bottom bar) | Watchlist tab icon | Bookmark | P3 | ✅ Replaced (P10) |
| `ic_add` | `DiaryScreen.kt`, `WatchlistScreen.kt` (FABs) | "+" Add film button | Add | P3 | ✅ Replaced (P10) |
| `ic_arrow_back` | `AddEditFilmScreen.kt`, `FilmDetailScreen.kt` (top bar) | Back button | Arrow back (tick *Enable auto mirroring*) | P3 | ✅ Replaced (P10) |
| `ic_edit` | `FilmDetailScreen.kt` (top bar) | Edit button | Edit | P3 | ✅ Replaced (P10) |
| `ic_empty_diary` | `DiaryScreen.kt` (via `EmptyState`) | Empty Diary illustration (shown at 120dp) | Movie / Theaters | P4 | ✅ Replaced (P10) |
| `ic_empty_watchlist` | `WatchlistScreen.kt` (via `EmptyState`) | Empty Watchlist illustration (shown at 120dp) | Bookmark add / Playlist add | P4 | ✅ Replaced (P10) |
| `ic_calendar` | `AddEditFilmScreen.kt` (Date watched field) | Opens the date picker | Calendar month / Calendar today | P5 | ✅ Replaced (P10) |
| `ic_delete` | `FilmDetailScreen.kt` (top bar), `SwipeFilmRow.kt` (swipe background) | Delete button / swipe-to-delete icon | Delete | P6 | ✅ Replaced (P10) |
| `ic_star` | `StarRating.kt` | Full star | Star (filled) | P7 | ✅ Replaced (P10) |
| `ic_star_half` | `StarRating.kt` | Half star (left half filled) | Star half (tick *Enable auto mirroring*) | P7 | Kept: placeholder (see below) |
| `ic_star_outline` | `StarRating.kt` | Empty star | Star (outlined) / Star border | P7 | Kept: placeholder (see below) |
| `ic_search` | `AddEditFilmScreen.kt` (TMDB search field) | Search icon | Search | P8 | Kept: placeholder (see below) |
| `ic_poster_placeholder` | `PosterImage.kt` (lists, Detail, search results, form) | Poster while loading / no poster | Movie / Image (set colour to grey #888888) | P8 | Kept: placeholder (see below) |
| `ic_poster_error` | `PosterImage.kt` | Poster failed to load | Broken image (set colour to grey #888888) | P8 | Kept: placeholder (see below) |

**Status after P10:** 10 of 15 replaced with my own Vector Asset Studio exports (same names, so no code
changes). The other 5 are deliberately kept as the placeholders:
- **`ic_star_half`, `ic_star_outline`:** they still work in both themes, because `StarRating` draws them with
  `Icon(tint = colorScheme.primary)`. *Known gap:* the new `ic_star` is a different shape from these two
  placeholders, so the three rating states don't yet match visually.
- **`ic_search`:** a simple search glyph that already reads clearly. `OutlinedTextField` tints it with the
  theme's `onSurfaceVariant`, so it adapts to light and dark like the replaced icons.
- **`ic_poster_placeholder`, `ic_poster_error`:** these are drawn by Coil's `AsyncImage`, not `Icon`, so they
  can't be tinted by the theme (a `colorFilter` would also tint the real posters). They were already made a
  fixed mid-grey (#888888) that stays visible on `surfaceVariant` in both schemes (about 2.7:1 on light
  `#F5DDDB` and 2.6:1 on dark `#534341`), which is fine for a decorative image.
