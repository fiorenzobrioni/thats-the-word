# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in
this repository.

## What this repository is

**That's The Word** (what one says when the word on the tip of the tongue finally comes; the
line the game greets every word found with) is a private, offline Android word game (Kotlin /
Jetpack Compose Material 3): a hidden word to find in a few attempts, in Italian, English or
Spanish, as a daily pastime or to practise a language being learnt. The interface speaks the same
three languages; the language a game is played in is chosen apart, and when the two differ the
game turns into practice: hints, meanings in the player's own language, a notebook of the words
met. No account, no ads, no tracking, no internet permission at all. It belongs to a small family
of single-purpose apps by callbackdev, with **Chiaro** (weather), **Passo** (step counter),
**Tempo** (clock and agenda), **Tetto** (budget), **Saldo** (finance) and its twin, **That's The
Number** (number games, built from this game's design system): same developer identity,
same build and release setup, and the same visual language, from which a game departs only where
it must (more motion, tiles, sound). Its build and structure are Tetto's (itself Tempo's and
Passo's).

**State (23 Dec 2026): Phases 0, 1, 1b, 2, 3, 4, 5, 6, 7, 7b, 8 and 10 are done, Phases 11, 12, 13 and 14 are built**: the words (`tools/words/`,
their files in `core/words/src/main/assets/words/`, their report `docs/words/README.md`) were
rebuilt in Phase 1b with no list of words kept anywhere (the editions' labels decide,
`tools/words/pipeline/register.py`, ADR 0005) and a whole meaning of two lines in the three
languages for every solution, every length from 3 to 8 built and shipped (five letters are 1.0's game); their rules were
reviewed against the sources on 15 Dec 2026 (what is refused, the kinds, the frequencies, the
meanings: ADR 0006, PLANNING §6.2 to §6.5; made anew on 23 Dec 2026, one meaning for each solution, the
same in the three languages, every card read: ADR 0008) and their open questions closed the same day, the owner
leaving them to the review's advice (no word of sex is a word to find; no slang of a later sense
among a card's translations; PLANNING §15, nothing open); the game engine (`:core:domain`) reads them through `:core:words`, every PLANNING §4.9
case tested; the game screen (`:feature:game`) plays a daily, a replay or a free word,
saved in Room (`:core:data`) after every move, its feedback the owner's choice (ink and amber); the
start page (`:feature:home`) shows today's word in each language, the streak, the calendar of the
dailies with the archive, free play at a level and Hard, and sees midnight come; a foreign game has
its hints (drawn in the rows they spend), the end card explains every word in the interface's
language and keeps the solution in the notebook (`:feature:notebook`), and the milestones are
unlocked and said once; the progress page (`:feature:progress`) counts each language's modes apart,
with the distribution, the streaks and how near each milestone is; Your data (`:feature:settings`)
saves a copy to a file and brings one back after the player's yes; a result is shared as a picture
or as text; the first run ends in a guided first game that says each rule once, as it happens;
Settings holds how to play, the game, the app's language (the system's picker), the daily
reminder (`:core:reminder`), sound, touch and motion, the appearance, your data, about (version, developer, copyright, licence, source code, the
family's rows), the credits and the licences; the
sounds are the game's own (`tools/make_sounds.py`); the home-screen card «Today's word»
(`:widget`, PLANNING §7.8) shows each language's word of today and the streak, redrawn after a game
and at midnight; Phase 8 brought the accessibility pass (no text cut and a heading on every page,
checked in every screen's tests; the right place's rim on a dark page; the typed row read back to
TalkBack), the hand-written Baseline Profile (`app/src/main/baseline-prof.txt`) and the README's
nine pictures. Phases 3 to 8 and 10 had their look on a phone (the reveal with the profiler, TalkBack,
`bmgr`, the sounds, the reminder, the card, the start-up measured: the owner's word, PLANNING §15,
19 Dec 2026, no measure written down); Phase 10, version 1.1's
language modes, was built before the release at the owner's wish (PLANNING §15, 14 Dec 2026):
Translate, Review (the notebook's words at growing intervals, the database's version 2) and Bridge
(one meaning in two or three languages, a grid each, version 3); Phase 11, 1.2's
Ladder, was built the same way on Open 31's proposals, which the owner took (PLANNING §4.13, §15,
15 Dec 2026): five words on one pool of eighteen attempts, each found the next one's first row
(`LadderPlay`, the database's version 4), its pool still to be felt on a phone; Phase 12, 1.2's
Several grids, was built the same way on Open 32's proposals (PLANNING §4.14, §15, 15 Dec 2026):
two grids on seven attempts or four on nine, every word typed played in every grid not yet found,
on a page of its own (`GridsScreen`, `GridSet`, the database's version 5), its attempts still to be
felt on a phone; the premium pass (the owner, PLANNING §15, 17 Dec 2026, ADR 0007) gave the tiles and the keys a thickness (§7.2, §7.3) and the start page its order (§7.11), and spent the app's colour inside it, the «mora», on three things (§7.12), made the warm Paper dress the one a new player finds (`AppPalette.DEFAULT`), gave a word found its moment and the pieces their small gestures (§7.4), and set a word and its meaning in a serif, Newsreader (§7.13); Phase 13, 1.2's variable length, was built the same way on Open 39's proposals, the attempts measured again at the owner's doubt, and on Open 40 to 42's answers (PLANNING §4.7, §11, §15, 18 Dec 2026): free play's letters, four to seven, each game language its own and five alone until chosen (`FreePlay.LENGTHS`, `attempts`, `letters`, `pool`; `UserSettings.letters`, `letters_<language>` in the settings and the backup file, `GameRepository.freeGame` drawing among them, no migration), the grid at every length (`tileSize`, `gridsTile`: a tile's side in whole pixels, a long word's row whole on a phone), the choice (`LettersChoice`, the four grids in small in free play's row and beside the level in Settings, PLANNING §7.14, its look the owner's from a board of three, Open 41), the game page (a new word's first row arriving when the letters are several, `Opening`, PLANNING §7.4; the grid's shape in the title for TalkBack, `FreePlay.saysShape`, §7.7), Translate at free play's letters (its words pooled over them, `TranslatePlay.words`, on its four attempts at every length, PLANNING §4.10), the progress page (free play's words found by their letters, `ByLetters`, `LettersRows`, a length's distribution chosen there, PLANNING §7.15; the fifth milestone, «Every length», `Milestone.EVERY_LENGTH`, on the end card and the progress page; the shared picture whole at every shape, §7.6) and the guide (the letters and a short word's seventh attempt in free play's chapter, the milestones counted five, §7.10), its attempts still to be felt on a phone, Translate's four at seven letters first; Phase 14, the notebook completed, was built the same way on Open 43's proposals (PLANNING §11, §15, 20 Dec 2026): a word taken out from its opened row and brought back by «Undo» in its place, the words to review today at the notebook's top and each word's place in its review, the filters by how a word was met (`WordKind`), a word learned out of the review (found again at the last interval, or «I know it»; `notebook.learned`, the database's version 6; §4.11), the notebook as a CSV table from Your data, its sources credited in it (`NotebookTable`), and a search beyond the notebook among the solutions alone (`Dictionary`, `Dictionaries`), its look still to be had on a phone; Phase 15, everything looked at again as one app (PLANNING §11, §15, 22 Dec 2026), brought the page's voice, whole games and the whole app walked by what TalkBack hears, the strings read again in the three languages and the schedules pinned, its look on a phone still to be had; Phase 9 (the 1.0.0 release) waits for the owner. The modules in the build are `:app`, `:core:model`, `:core:domain`, `:core:words`,
`:core:data`, `:core:reminder`, `:core:designsystem`, `:core:testing`, `:feature:game`,
`:feature:guide`, `:feature:home`, `:feature:notebook`, `:feature:onboarding`, `:feature:progress`,
`:feature:settings` and `:widget`. The owner answered every question of the review (16, the Italian
and Spanish texts, read by the owner on 13 Nov 2026).

Source of truth:

- `VISION.md`: the product, as the owner approved it on 12 Nov 2026, in English with «The owner's
  answers» (the owner's Italian original is in the history, `0d7cacf`). Principles, the modes of 1.0, 1.1 and 1.2, practising a language, the
  words and their sources, progression, the premium experience, identity and the legal notes,
  what is out of scope, its own open questions.
- `PLANNING.md`: the architecture, the game engine (§4), the data model (§5), the words (§6), the
  look and feel of the game (§7), notifications (§8), battery rules (§9), permissions (§10), and
  the phased plan with checkable steps (§11). **Keep it updated as work progresses**: tick the
  boxes, and record every decision and deviation with its reason in §15 (and as an ADR in
  `docs/adr/` when it is architectural). It is kept as the family's:
  - **Write only in `PLANNING.md`**: a new `###` section at the end of §15's log, dated, with
    who asked. A box ticked or opened goes in §11 (a phase's step) or in §15's Open list.
    §1-§10 and §12-§14 are the living specification: they change in place, with the code.
  - **`docs/planning/NN-<period>.md` is the archive**, the closed periods of the log with the
    phases they closed, **frozen**: never edit it. A decision that changes an archived one is
    written in `PLANNING.md`, naming the archived file and the section or entry it changes.
  - **To find a section** cited by name or date in the code ("PLANNING.md §11 Phase 3",
    "§15, 12 Nov 2026"), grep `PLANNING.md` first, then `docs/planning/README.md`, the index of
    every archived heading and dated entry with its file and line, and read from that line.
    Never load an archive file whole.
  - **Archive** when the log passes ~80 KB or at a release, whichever first, as `PLANNING.md`
    "How it is made" says, then run `python3 tools/planning_index.py` (`--check` tells if the
    index is behind).

Work one phase at a time, starting from the phase's section in PLANNING.md §11. A new question is
written in PLANNING §15's Open list and asked before it is built. Never invent an answer the owner
has not given.

## Build and commands

Stack: Kotlin 2.4 (compiled by AGP 9's built-in Kotlin), Compose Material 3, Hilt, Room (KSP, from
Phase 3), DataStore, kotlinx.serialization, Navigation 3; Gradle 9.9 / AGP 9.5, version catalog
in `gradle/libs.versions.toml`, convention plugins in `build-logic/`. Package/applicationId:
`com.callbackdev.thatstheword`. minSdk 34, compile/targetSdk 37 (the
family's). Java 21.

- Build debug APK: `./gradlew :app:assembleDebug` (output: `app/build/outputs/apk/debug/app-debug.apk`)
- All unit tests: `./gradlew test`
- One module: `./gradlew :core:designsystem:test`; one class: `--tests "com.callbackdev.thatstheword.core.designsystem.ContrastTest"`
- Lint (every module, via `checkDependencies`): `./gradlew :app:lintDebug`
- Format: `./gradlew spotlessApply` (CI runs `spotlessCheck`; rules in `.editorconfig`)
- Forbidden-permission check on the merged manifests: `./gradlew :app:checkForbiddenPermissions`
- Installable minified build: `./gradlew :app:assembleRelease -PsignReleaseWithDebugKey`
- **KSP runs one at a time** (`kspOneAtATime` in `build-logic`, PLANNING §15, 16 Dec 2026): two KSP2
  runs side by side once wrote nothing for `HomeViewModel`, and the APK crashed at the start page.
  After each run `KspOutputCheck` fails the build if a Hilt or Room class has no generated code:
  a module with a new kind of generated class adds its annotation there.
- The Baseline Profile is `app/src/main/baseline-prof.txt`, written by hand by package (no device
  here to generate one); `ProfileRulesTest` refuses a rule that names code no longer there. A
  package moved or added to the start or the game's path is a line there.
- Launcher icon (and the reminder's status-bar icon): `python3 tools/draw_launcher_icon.py`
- The sounds: `python3 tools/make_sounds.py` (`--check`: a rebuild must write the same bytes); never
  edit `core/designsystem/src/main/res/raw/sound_*.wav` by hand.
- The words: `python3 tools/words/build.py` (`--check`: a rebuild must write the same bytes),
  tests `python3 -m unittest discover -s tools/words/tests -t tools/words`; `tools/words/README.md`.
  `build.py choose`, `cards` and `read` make `tools/words/meanings/`, the meaning each solution has
  (ADR 0008; run by hand, with `requirements-choose.txt`): a word is a solution once its card is read.
  Never edit its outputs by hand (`core/words/src/main/assets/words/`, `docs/words/`). Its sources
  live in a cache outside the repository and are never committed (the owner, 15 Dec 2026).
- On a machine with no system JDK, prepend `JAVA_HOME="/c/Program Files/Android/Android Studio/jbr"`.
- **Maven Central answers HTTP 429** (Too Many Requests; it happens in the Claude Code cloud
  sandbox): add `--init-script gradle/google-maven-mirror.init.gradle.kts` to any command. It
  puts Google's mirror of Maven Central first, and points Robolectric's own `android-all`
  download at it, for that run only; nothing in the build changes. In the sandbox the SDK is at
  `/opt/android-sdk` (`local.properties`, not committed). AGP 9.5 builds with the SDK's
  build-tools 36.0.0 and downloads them at the first build if the environment lacks them.

**Convention plugins** (`build-logic/convention`): `thatstheword.android.application`,
`thatstheword.android.library`, `thatstheword.android.compose`, `thatstheword.android.feature`,
`thatstheword.android.hilt`, `thatstheword.android.room`, `thatstheword.jvm.library`. SDK levels and the
Java version live in `ThatsTheWordSdk` / `ThatsTheWord.kt`; a module's own build file only says what is
specific to it. The forbidden-permission list is `ForbiddenPermissionPatterns` in
`ForbiddenPermissions.kt`.

**Version**: `thatstheword.versionName` in `gradle.properties` is the only place it is written;
`versionCode` is derived (major * 10000 + minor * 100 + patch). `release.yml` refuses a tag
that does not match it.

## Modules (PLANNING.md §2)

| Module | Kind | Holds |
|---|---|---|
| `:core:model` | pure Kotlin/JVM | data classes shared by everything: the appearance's enums (Phase 0); `Language`, `Letter`, `Word`, `Mark`, `Guess`, `GameMode`, `GameSetup`, `GameState`, `Level`, `HintKind`, `NotebookEntry`, `Milestone`, `UserSettings` (Phase 2); the card's look (`WidgetLook`, `WidgetGround`, `WidgetCardColor`, `WidgetFinish`, Phase 7b) |
| `:core:domain` | pure Kotlin/JVM (Phase 2) | the game engine: alphabets and folding, the feedback, `Game` (guesses, refusals, Hard, hints, the end), the guided first game (`GuidedGame`, `GuidedLessons`), the reminder's hour (`ReminderSchedule`), the daily's number and word, the calendar's month (`ArchiveMonth`), free play's draw, its letters and their attempts (`FreePlay`), streaks, statistics, milestones, the share text, the words' decoder and what a word means (`Lexicon.meaning`), 1.1's modes (`TranslatePlay`, `Review`, `BridgePlay`), 1.2's Ladder (`LadderPlay`, `LadderClimb`, `Ladders`) and Several grids (`GridsPlay`, `GridSet`, `GridSets`), the notebook's rules and search (`Notebook`), its table and its search among the solutions (`NotebookTable`, `Dictionary`), a language's progress (`LanguageProgress`, `ProgressMode`, `Milestones.progress`; free play by its letters, `ByLetters`), the backup file (`BackupCodec`, `Backup`); today in each language (`TodayWords`, `DayStanding`) and the card's arithmetic (`CardFit`, `WidgetType`); the notebook card's word and fit (`NotebookPick`, `NotebookFit`) |
| `:core:words` | Android library (Phase 2) | the word files in assets, written by `tools/words/`, mapped (`AssetWordFiles`, stored uncompressed: `noCompress` in `:app`) and handed to the decoder |
| `:core:data` | Android library (Phase 3) | Room (`ThatsTheWordDatabase`: games, guesses, hints, notebook, milestones; schema exported to `core/data/schemas/`), DataStore (`settings`), the repositories (a daily, its practice replays, free play's game; `NotebookRepository`: the words met and the milestones, written in the move's transaction), `DayTicker` (the change of day, while a page collects it), `Dictionaries` (the solutions read once an interface language, for the search beyond the notebook), `BackupRepository` (a copy out, a copy checked against the schedule and brought back), `TodayDoor` (the one door into a language's word of today: the shortcuts, the reminder, the card), `NotebookDoor` (the notebook card's: a word in the notebook, a language's review), `HomeScreenCards` (the card's pin request, bound by `:widget`) |
| `:core:reminder` | Android library (Phase 7) | the daily reminder's Android half: `DailyReminder` (started by the application), its inexact alarm, `ReminderReceiver` (the alarm, boot, update, time and zone, the notifications' block states), the `reminder` channel and its notification (`ic_stat_word`, drawn by the icon script), `ReminderAccess` (whether it can show, and the page that fixes it) |
| `:core:designsystem` | Android library | M3 theme (Chiaro's dresses through the sisters), typography with the game's roles (`wordmark`, `eyebrow`, `tileLetter`, `heroNumber`; the dictionary's, `foundWord`, `entryTitle`, `entryWord`, `entryKind`, `entryMeaning`), shapes, motion (the family's springs and the game's `playful` one), page gutter (`PageWidth.kt`), the feedback (`FeedbackColors`, `markStyle`), `LetterTile`, `GameTile`, the keyboard's keys (`GameKey`; Several grids' `GridsKey`, a mark in each grid's corner), free play's letters (`LettersChoice`: each length the grid it is played on, in small), the page's voice (`Voice`, `Announcer`), a date with its article (`words/`: `onDate()`, `sinceDate()`), a page's parts (`PageGroup`, `Eyebrow`, `PageTopBar`, `inkButtonColors`, `Modifier.arrive`), the shared picture's colours (`PictureColors`), the game's few icons (`GameIcons`: the keys, the hints, the notebook's mark, the search, a check, a copy saved and opened, settings, a page outside the app), `ChoiceSegments`, the sounds (`GameSounds`, `rememberGameSounds`, the WAVs of `tools/make_sounds.py`), the dresses' colours for a preview (`dressScheme`) and the faces (`fontFamilyOf`), the card's seven colours and dress (`WidgetPalette.kt`) and its finishes (`WidgetFinish.kt`, `finishedGround`) |
| `:core:testing` | Android library, test-only | `assertAccessible()` (labels, 48dp touch targets, no text cut, no button read as not selected, no words covered), `walkPage()` and `TalkBack` (what the phone would speak of a page as it is played, and a page read as a swipe reads it), shared by the UI tests as `testImplementation` |
| `:feature:*` | Android library (from Phase 3) | `game` (Phase 3: the grid, the keyboard, the refusals, the end card with what comes next; Phase 5: the hints in the keyboard's place, the meanings, the notebook's marks, the milestone said; Phase 12: Several grids' own page, `GridsScreen`); `home` (Phase 4: the start page, the calendar, free play, Hard; the notebook's card); `notebook` (Phase 5: the words met, searched, by language); `progress` (Phase 6: statistics, distribution, streaks, milestones; Phase 13: free play by its letters, `LettersRows`); `settings` (Phase 6: Your data; Phase 7: Settings and the licences); `onboarding` (Phase 7: the welcome, the game language, a foreign language's level; the guided game is `game`'s); `guide` (the guide, PLANNING §7.10: every part of the game, its examples the game's own tiles and keys marked by the engine, `GuideSamples`; its words and the numbers it writes out checked against the files and the domain, `GuideSamplesTest`). `game` also shares the result as a picture (`share/`: `ResultPicture`, the sheet, its `FileProvider`) |
| `:widget` | Android library (Phase 7b) | the home-screen cards (Glance): «Today's word», `TodayCard` and its receiver, its forms (`TodayCardContent`); «A word from your notebook», `NotebookCard` (PLANNING §7.9); `HomeCards`, the two as one household; the tiles painted (`TilesPainter`), the family's card and ink rule (`WidgetCard.kt`, `WidgetInk`), its finished ground painted (`GroundPainter`), its settings page with the real card (`config/`), its choices saved and redrawn by the process (`SettingsWork`), its looks (`WidgetLookStore`, the `widgets` file, not backed up), the refresh (`WidgetUpdater`, the midnight alarm, the exempt broadcasts), the pin request (`PinnedCards`), the generated preview (`WidgetSamples`); its gallery test draws every form to `widget/build/screenshots` |
| `:app` | application | `Application` (starts the reminder and the card's listener), `MainActivity` (the player's appearance), the shell (Navigation 3: the first run, the start page, the game, the notebook, the progress, Settings, the licences, Your data), the launcher's shortcuts (`TodayShortcuts`), DI entry points; wires everything |

Rules: `:widget` is reached by the features only through `HomeScreenCards`. `:core:model` and `:core:domain` stay pure Kotlin/JVM; if a class there needs a `Context`
or a `Resources`, it is in the wrong module. Feature modules depend on `core:*`, never on each
other. All game logic lives in `:core:domain`, with unit tests. A module joins the build in the
phase that brings its first code.

## Invariants (non-negotiable)

- **Never add a forbidden permission** (PLANNING.md §10): `INTERNET`, any `ACCESS_*LOCATION`,
  `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`, `SCHEDULE_EXACT_ALARM`, `USE_EXACT_ALARM`, the
  advertising id (`com.google.android.gms.permission.AD_ID`, `ACCESS_ADSERVICES_*`), `CAMERA`,
  `RECORD_AUDIO`, the SMS permissions, `READ_CONTACTS`, `WRITE_CONTACTS`, `GET_ACCOUNTS`,
  `READ_CALENDAR`, `WRITE_CALENDAR`, `READ_PHONE_STATE`, the storage permissions
  (`READ_`/`WRITE_`/`MANAGE_EXTERNAL_STORAGE`, `READ_MEDIA_*`), `QUERY_ALL_PACKAGES`,
  `ACTIVITY_RECOGNITION`, `HIGH_SAMPLING_RATE_SENSORS`, `BODY_SENSORS*`. The build fails on the
  merged manifest; a library that adds one is removed or patched with `tools:node="remove"`.
  Files go through the Storage Access Framework, sharing through the share sheet.
- **No ads, no analytics, no accounts, no Play Services, no proprietary library** (VISION §3,
  §13), and nothing that phones home.
- **The genre's trademark** (VISION §13): the name of the newspaper's game that made the genre
  famous is written **nowhere** in this repository but VISION §13 and its reference: not in the
  app, the README, the release notes, the code, the comments, the tests, this file or PLANNING.
  No code, text, word list or drawing of that origin; the game's palette, shapes, reveal and
  share symbols are its own (PLANNING §7). Say "the genre" when one must be named.
- **The feedback is said by colour and shape together**, never by colour alone (VISION §6): in
  the grid, on the keys, in the share text, to TalkBack.
- **The engine is the domain's, and only the domain's** (PLANNING §4): the folding, the marks
  (two passes, duplicates counted), Hard's rule, the hints' cost, the daily's number. Don't change
  it without its tests for every edge case in PLANNING.md §4.9. Marks are computed from the
  solution and the guesses, never stored.
- **Dates are local dates** from an injected clock and zone; a daily belongs to the date it was
  started on; its word is the frozen schedule's at `date − epoch + 1`. The epoch is 1 December
  2026 (`DailyCalendar.EPOCH`, the owner's, 23 Dec 2026): never moved after 1.0.0.
- **The words are generated, never hand-edited** (PLANNING §6): `tools/words/` writes every file
  from pinned, free, credited sources, the same bytes on a second run. **No list of words to
  avoid exists anywhere in the repository** (the owner, PLANNING §15, 14 Nov 2026): the editions'
  labels keep a word out (`register.py`), and so does a topic's place in WordNet's tree (`topics.py`),
  the report counts and never names what they keep out,
  and no file, test, comment or document writes such a word. A word the owner keeps from the days alone
  has that mark on its own card (`"daily": false` in `tools/words/meanings/`, ADR 0008), with no reason. **The daily schedule is
  append-only**: no entry already published is ever changed (`ScheduleContractTest` pins its days). Every source's licence is
  GPL-3.0-compatible and recorded in `licenses/README.md` and in the app's About.
- **The database is a contract.** The Room schema is exported and committed; every migration has
  a test (`MigrationTestHelper`) and the upgrade from the first release's schema is tested.
  Never `fallbackToDestructiveMigration`.
- **Battery first** (PLANNING.md §9): no service of any kind, no polling, no wakelocks, no exact
  alarms, no periodic workers. Nothing runs while the app is off screen; the change of day is seen
  by a ticker in a visible page's lifecycle. Sounds are loaded only while the game is on screen.
- **Backup is an allowlist** (`app/src/main/res/xml/data_extraction_rules.xml`): the database and
  the settings file, nothing else. Android sends the copy, so the no-`INTERNET` rule stands; say
  "That's The Word sends nothing", never "nothing leaves the phone". A restore from a file is read
  whole and checked before anything is written, and replaces only after the player's confirmation.
- **Every user-facing string is a resource, in English, Italian and Spanish** (`values/`,
  `values-it/`, `values-es/`), with plurals where counts appear, each written in its language with
  the same rhythm, never translated word for word (VISION §2). The name stays *That's The Word* in
  every language (`translatable="false"`). The interface language follows the system per-app
  language picker (`locales_config.xml`); the game language is the player's choice in the app.
  Dates are formatted with the locale's own patterns, never a hard-coded order.
- **The voice** (VISION §2): short, calm, a little theatrical. Short sentences, no exclamation
  marks, no gamer slang. Capitals are drawn (`uppercase(locale)`), never written in a string, so
  TalkBack reads words.
- **No new third-party dependency without approval**, and its license must be
  GPL-3.0-compatible (Apache-2.0, MIT, BSD).

## Code style

Kotlin official style (ktlint `intellij_idea` via Spotless), no `!!`, `Flow` over `LiveData`,
immutable UI state, MVVM with unidirectional data flow. Code and documentation in English.
Comments explain *why*, not what. In the code a guess is a `Guess`, a letter's verdict a `Mark`
(right place, elsewhere, absent), the word to find the `solution`, a word as typed its key form
and as written its display form (PLANNING §4.1).

## Design

The game keeps the visual language of Chiaro, Passo, Tempo and Tetto, for its pages, so the family
reads as one (`docs/adr/0002-design-language.md`), and departs from it where a game must (PLANNING
§7.1): capitals with wide tracking for its name and its short lines, tiles, a keyboard, livelier
springs, sound. `:core:designsystem` holds it as roles (color, type, shape), never as hexes inside
a composable: Chiaro's two generated dresses (`theme/Scheme.kt`, copied through the sisters, never
hand-edited), Google Sans / Inter / system type, the family's shapes and springs, and every
animation collapses to a fade under reduced motion (the system's setting, and the in-app switch
when it comes). **The feedback's colours are the game's own** and follow neither the dress nor the
wallpaper; each letter ink on them is pinned at 4.5:1 by `ContrastTest`. On a dark page the right
place's ink blue takes its rim (`rightPlaceRim()`, drawn with `markGround`, PLANNING §7.2):
anything new that draws the right place draws it so. **What is played with has a thickness** (ADR 0007, PLANNING §7.2, §7.3): a tile set down and a key stand on an edge of a deeper colour (`TILE_LIP`, `KEY_LIP`, `MarkStyle.lip`, `Color.lip()`), an absent letter's lie flat, and the edge is never under a letter; the pages stay the family's, flat. **A tile's corner is a share of its side** (22% square, 50% round, `TileCorner` in `GameTile`, read off the drawing by `GameTileTest`), never a length: a shape given a percent as a `Float` reads it as pixels, so a percent that is not a whole number goes through a corner size of its own. The start page is one card with a game's button, today's word, and a way to play is added as a row of its group, never as one more card (§7.11). **The accent** (`accent()`, `accentButtonColors()`, PLANNING §7.12) is the mark's berry one step deeper, fixed like the feedback's colours and pinned by `ContrastTest`: it is spent on today's button while the word is to find, on the line a word found is greeted with and on a milestone reached, and on nothing else without the owner's word; every other button is ink (`inkButtonColors()`). **Free play's letters are drawn as what they choose** (PLANNING §7.14): `LettersChoice`, four grids in small, a length chosen told by its squares full and an ink rim, never by the chosen segment's ink nor by a mark's colour; the same component on the start page and in Settings. **A word and what it means are set in the dictionary's face** (PLANNING §7.13): the serif Newsreader, through the entry's type roles (`foundWord`, `entryTitle`, `entryWord`, `entryKind`, `entryMeaning`), never by naming a font in a composable; the app's own lines stay in the sans, and the phone's own face, when the player chose it, draws both. The principles hold: one
sentence before any number, every number with the line that says what it means, no dead tab and
no switch for a feature that has not shipped, no button drawn before it does something. A short
text that stands on its own takes `balanced()`: no line ends on one word alone, in any of the
three languages.

The launcher mark (four letter tiles spelling WO / RD, the last one, the D, amber and turned as if
just set down, on the app's berry: the owner's idea and choice, 12 Nov 2026) is written by
`tools/draw_launcher_icon.py`, in the family's series of 9 Nov 2026 (the app's colour as the
ground, a white symbol with one amber accent, within the 28-unit keyline): change the script and
re-run it, never the XML. Its letters are Google Sans Bold's outlines, written into the script. The
app shows its mark nowhere inside itself.

**Motion is a feature here** (VISION §12): every key moment has its movement (a letter set, a row
revealed, a word refused, a word found, a milestone, a new word of several lengths saying its length), on `ThatsTheWordMotion`'s springs, the row's
tiles staggered; never the genre's flip; no animation ever gates information.

**Accessibility and foldables** (the family's, from the start): a screen's tests call
`assertAccessible()` on what they draw (targets, labels, and no text cut unless it ends in an
ellipsis on purpose), and walk the page at twice the text size and on an open foldable
(`walkPage()`, which also wants a heading on the page's first screen); text inks are pinned at
4.5:1 by `ContrastTest`. A page leaves
`pageGutter()` on each side (in a list's content padding, never by narrowing the list), so an open
foldable shows a centred column. A tile's letter is sized by its tile, not by the text size. TalkBack
reads a row as one sentence, a key with its mark. **What a page says by itself goes through its voice**
(`Voice`, PLANNING §7.7): a node that appears with its words is never spoken, so it is never a live
region of its own. After a change of words, read what `WholeAppTalkBackTest` writes to
`app/build/talkback`. A sentence never writes an article before a date (`onDate()`), and a resource's
name belongs to one module (`ResourceNamesTest`): the app keeps one of two, without a word.

The Compose UI tests write screenshots to each module's `build/screenshots`: look at them after
changing a screen, **every one the change draws, before committing**, in the three languages where
the words differ in length.

**README screenshots** (`docs/screenshots/`, shown in the root `README.md`, from Phase 8): drawn by
`ReadmeScreenshots` test classes from realistic sample games, in English, and only on request:
`./gradlew test -PupdateScreenshots` (plus the mirror init script in the sandbox). The family's
standing rules: **regenerate them** whenever a change alters what an existing one shows, and look
at them before committing; **add one** when a phase brings something worth showing, with its
caption in the README's table; keep the set small.

## The family in the code

The sister apps (Chiaro, Passo, Tempo, Tetto, Saldo, That's The Number) are named **only** in the root `README.md`
(«The family») and in the project's documents (VISION, PLANNING, the ADRs, this file): never in a
string the app shows, and never in the code, comments and tests included (the family's rule). A
comment says why a value is what it is, not which sister has it too; where a value's provenance
matters (the generated schemes), it is written in its ADR.

## Signing and CI

- **Debug signing**: `keystore/debug.keystore` is intentionally committed (alias
  `thatstheword-debug`, passwords `android`; the game's own, made in Phase 0, not a copy of a
  sister's) so debug APKs from CI and any machine share one signature. Do not regenerate it.
  Debug builds carry `applicationIdSuffix ".debug"`. Debug builds and the debug-signed release
  carry a crash page (`app/src/crashpage`): an uncaught exception shows its stack trace, to copy or
  share, so a test device can report a crash without adb. Never in a release signed with the
  release key.
- **Release signing**: the real keystore lives OUTSIDE the repo; the `release` signingConfig is
  created only when the four `THATSTHEWORD_KEYSTORE*` / `THATSTHEWORD_KEY_*` properties are all set
  (from `~/.gradle/gradle.properties` locally, from `ORG_GRADLE_PROJECT_*` env vars in CI). Without
  them the release build is unsigned; `-PsignReleaseWithDebugKey` signs it with the debug key for
  testing only. **The release key** was made by the owner for this app alone and put in the four
  secrets on 12 Nov 2026 (`CN=callbackdev`). Its SHA-256 fingerprint (PLANNING §15, 12 Nov 2026) is
  `14:D4:1B:20:DC:B0:B1:FC:DB:22:42:DE:0B:0C:3D:09:B5:55:07:7E:D5:4D:9B:34:13:F0:00:07:A3:D1:BE:4B`:
  published in `keystore/README.md` and the root README, and pinned in `release.yml`, which refuses
  an APK signed by any other key. Never regenerate it: a future Google Play listing reuses it, and
  a new key would mean no player could update without uninstalling.
- **Release key in CI**: the four repository secrets `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`,
  `KEY_ALIAS`, `KEY_PASSWORD` (the same names as the sister apps'); `release.yml` decodes the
  keystore into the runner's temp folder and fails by name if one is missing. Never commit the
  real key.
- **CI** (`.github/workflows/android-ci.yml`, every push and PR): formatting, forbidden
  permissions, unit tests and lint run *before* the APKs; a red suite must never produce an
  installable artifact. **Release** (`release.yml`, on `v*` tags): the same gates, then the signed
  APK, its SHA-256 and the R8 mapping on a GitHub Release, with the body taken from the tag's
  `CHANGELOG.md` section (write it before tagging).

## Writing `README.md` (root file only)

**No em dashes (`—`) or en dashes (`–`) in the root `README.md`.** Rewrite the sentence rather
than swapping in a hyphen: use a colon when the clause explains, a full stop when the thoughts
are separate, parentheses for an aside. Same house style as the family, deliberately scoped to
that one file: every other file keeps normal punctuation.
