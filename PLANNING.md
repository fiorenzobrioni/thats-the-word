# That's The Word — Technical Planning

> Companion to [VISION.md](VISION.md). This document defines the architecture, the design of the game engine, the words and how they are made, the look of the game, and the delivery phases.
> It is written to be read by humans and by Claude Code.
>
> Keep the phase checklists up to date: tick the boxes as work is merged, and record every decision and deviation with its reason in §15's log. How the log is written and archived is in How it is made, below.

---

## How it is made (12 Nov 2026, as the family's)

- **This file** is the living plan: the architecture and the rules the code keeps (§1 to §10, §12 to §14: living, changed in place with the code, never archived), the phases still open (§11), what is open (§15, Open), and the log of the current period (§15, after Open). New decisions are written **at the end of the log**, one `###` section per intervention, with who asked and the date (and the step, where there is one).
- **`docs/planning/NN-<period>.md`** are the closed periods of the log, with the phases they closed, **frozen**: they are not edited. A decision that changes an old one is written here, naming the one it changes (the file, and the title or the entry's date).
- **`docs/planning/README.md`** is the index of every `##` and `###` heading of the archive, with its line: a reference by name or by date in the code ("PLANNING.md §11 Phase 3", "§15, 12 Nov 2026") that is not in this file is found there. It is written by `python3 tools/planning_index.py`, never by hand, and changes only when archiving. Both arrive in Phase 0, from the family; until the first archive the index is empty.
- **Archive** when the log passes ~80 KB (`sed -n '/^### Log since/,$p' PLANNING.md | wc -c`), or at a release, whichever first. A size and not a count of lines: this file writes a paragraph to a line. The log becomes the next archive file (the same header as the family's: "Frozen on <date>: a closed period of the log, moved here from `PLANNING.md` without changing a line"), and the phases of §11 that closed go with it (a closed phase's open box carried to Open); here an empty log stays with its start date, «Open» is reread, and the index script is run again (`--check` tells if the index is behind).

## State

- **Released**: nothing yet.
- **Done**: Phase 0, the foundations (12 Nov 2026): the vision reviewed and answered, the build, the design system, CI green on GitHub, the debug key and the release key (rehearsed and pinned), the start page in three languages, the mark.
- **Done**: Phase 1, the words (12 Nov 2026): the pipeline (`tools/words/`), the accepted sets, the solutions and their levels, the glossaries of the nine pairs, the daily schedules, the files and their report (`docs/words/README.md`); the owner's go on the meanings, the deny lists and the daily pool.
- **Done**: Phase 2, the game engine (12 Nov 2026): `:core:model`, `:core:domain` (the folding, the marks, `Game` with Hard and the hints, the daily's dates and numbers, free play's draw, streaks, statistics, milestones, the share text, the words' decoder) and `:core:words` (the assets, mapped), every §4.9 case named in a test; the owner's answers to Open 8, 9, 11 and 12.
- **Built**: Phase 3, the game screen (12 Nov 2026): the feedback chosen by the owner (ink and amber), `:core:data` (Room version 1, the settings), the shell on Navigation 3, `:feature:game` (the grid, the keyboard, the refusals, the end card, the motion, the haptics), today's daily from a provisional start page. Its acceptance on a phone (the reveal at the phone's refresh rate with the profiler, TalkBack through a game) is still to be looked at.
- **Built**: Phase 4, the start page (12 Nov 2026): `:feature:home` (today's word in each language with the quick switch, the streak, the calendar of the dailies with the archive's games, free play at a level, Hard), practice replays and another free word from the end card, the change of day seen live, the launcher's shortcuts. Its look on a phone is still to be had, with Phase 3's.
- **Built**: Phase 5, practising a language (13 Nov 2026): the hints in a foreign game, drawn in the rows they spend; the end card's meanings and its notebook marks; `:feature:notebook`; the milestones unlocked and said on the end card. Its look on a phone is still to be had, with Phases 3 and 4.
- **Built**: Phase 6, progress and your data (13 Nov 2026): `:feature:progress` (each language's statistics by mode, the distribution with its latest game, the streaks, hints and Hard counted apart, the milestones reached or how near); the backup file (`BackupCodec`) with Your data's page in `:feature:settings` (a copy saved, a copy read, checked, shown and brought back on the player's yes); the shared picture beside the text. Android's backup with `bmgr`, and the look on a phone, are still to be had.
- **Built**: Phase 7, first run, settings and sound (13 Nov 2026): `:feature:onboarding` (the welcome, the game language, a foreign language's level) and the guided first game (`GuidedGame`, `GuidedLessons`: each rule said once, under the grid); `:feature:settings`' page (how to play, the game, the app's language, the reminder, sound, touch and motion, the appearance, about and the licences); the sounds (`tools/make_sounds.py`, `GameSounds`); the daily reminder (`:core:reminder`). Its look and sound on a phone are still to be had.
- **Built**: Phase 7b, the home-screen card (13 Nov 2026): `:widget` («Today's word», on the family's card: each language's word of today drawn as the start page's tiles, the game language's streak, a row's touch opening its word; its settings page with the real card; redrawn after every game and at midnight), and its row in Settings. Its look on a phone's home screen is still to be had.
- **Built**: Phase 8, accessibility, polish and the README's pictures (13 Nov 2026): two checks more in every screen's tests (no text cut, a heading on every page), the right place's rim on a dark page, the row being typed read back to TalkBack, the lessons' plurals; the hand-written Baseline Profile, checked against the code and compiled into the APK; nine pictures in the README. TalkBack through a whole game and the start-up measured are a phone's.
- **Done**: Phase 1b, the words again (14 Nov 2026; its rules reviewed against the sources and its open questions closed on 15 Dec 2026): no list of words kept anywhere, the editions' labels instead; a whole definition of two lines in the three languages for every solution; every length from 3 to 8 built, measured and shipped in the app (27.2 MB of word files); the daily schedules written anew.
- **Built**: Phase 10, version 1.1's language modes (14 Dec 2026): Translate (§4.10), Review (§4.11, the database's version 2) and Bridge (§4.12, version 3). Their look on a phone, with TalkBack, is still to be had.
- **Built**: Phase 11, version 1.2's first variant, the Ladder (15 Dec 2026; §4.13, the database's version 4): built on Open 31's proposals, which the owner took. Its look on a phone, with TalkBack, and its pool felt by playing are still to be had.
- **Built**: Phase 12, version 1.2's second variant, Several grids (15 Dec 2026; §4.14, the database's version 5): built on Open 32's proposals, which the owner took. Its look on a phone, with TalkBack, the keys' corners and its attempts felt by playing are still to be had.
- **Next**: Phase 9, the 1.0.0 release on GitHub, when the owner asks for it (§15, 14 Dec 2026). What is still open (§15) is needed by the phases it names.
- **Later, and optional**: Google Play, F-Droid (§11).

---

## 1. Tech stack

The family's stack, as Tetto carries it from Tempo and Passo (Tetto ADR 0001), at the latest stable versions of 12 Nov 2026 (ADR 0001 here): a step ahead of the sisters' build, which is theirs to follow when they choose.

| Concern | Choice |
|---|---|
| Language | Kotlin 2.4, compiled by AGP 9's built-in Kotlin, with the Compose compiler Gradle plugin; KSP for Room and Hilt |
| Build | Gradle 9.9 with Kotlin DSL, AGP 9.5; version catalog (`gradle/libs.versions.toml`); convention plugins in `build-logic/` (`thatstheword.*`) |
| JDK | Java 21, `jvmTarget` 21, without a Gradle toolchain |
| SDK levels | `minSdk 34`, `targetSdk 37`, `compileSdk 37` (the family's) |
| UI | Jetpack Compose, Material 3 (1.4, stable) in the family's design language (Chiaro's generated schemes, dynamic colour on request), edge-to-edge; the game's own tiles, keyboard, motion and feedback colours (§7). Stable Material 3, as the sisters' (owner, 12 Nov 2026): Material 3 Expressive's APIs are internal in 1.4 and arrive with 1.5, still a release candidate |
| Architecture | MVVM with unidirectional data flow; coroutines and `Flow` |
| Dependency injection | Hilt |
| Persistence | Room for the games, their guesses, the notebook and the milestones (schema exported, every migration tested); DataStore (Preferences) for the settings |
| The words | Generated by a reproducible script (`tools/words/`, Python) from free sources, shipped as compact files in the APK (`:core:words`), read without copying (§6) |
| Serialization | kotlinx.serialization: the navigation routes and the backup file |
| Background | No service, no worker of the game's own. One inexact alarm a day for the daily reminder, only while the player has it on and its notification can show (§8, the owner, §15, Open 15); one inexact, non-wakeup alarm at midnight for the home-screen card, only while one is placed (§7.8) |
| Home-screen card | Jetpack Glance (`glance-appwidget` 1.2.0, the family's), with the WorkManager it runs on pinned at 2.10.5 (Phase 7b) |
| Navigation | Navigation 3, as the family's shell |
| Time | `java.time`, local dates for the daily word; an injected clock and zone |
| Sound and haptics | `SoundPool` with sounds generated by a script in the repository (`tools/make_sounds.py`, no third-party audio); the view's haptic constants, no `VIBRATE` (§7.5) |
| Testing | JUnit 4, Truth, Turbine, coroutines-test; Robolectric (Room, Compose UI tests); Room's `MigrationTestHelper`; Python tests for the words' script |
| Quality | Android Lint (`checkDependencies`), ktlint through Spotless; a Baseline Profile for the start, the first run, the start page and the game (Phase 8: `app/src/main/baseline-prof.txt`, written by hand, `ProfileRulesTest`) |
| CI | GitHub Actions: formatting, the forbidden-permission check on the merged manifest, unit tests and lint before the APKs. A release workflow on version tags builds the signed APK and publishes it to GitHub Releases |
| License | GPL-3.0-or-later (VISION §3). Every dependency and every data source must have a GPL-3.0-compatible licence and the owner's approval; the name and the mark are not covered (VISION §13) |

Always pick the **latest stable** versions at setup time and record them in the version catalog. Avoid alpha versions unless a phase needs them and says why.

---

## 2. Project structure

```
thats-the-word/
├── app/                    # Application, MainActivity, the shell (Navigation 3), DI entry points
├── build-logic/            # Convention plugins (android-application, library, compose, feature, hilt, room, jvm)
├── core/
│   ├── model/              # Pure Kotlin data classes (no Android deps)
│   ├── domain/             # Pure Kotlin: the game engine, the daily schedule, the words' decoder, streaks, statistics, milestones, the share text, the backup format
│   ├── words/              # The word files in assets (written by tools/words/) and their reader
│   ├── data/               # Room (games, guesses, notebook, milestones), DataStore, repositories exposing Flow
│   ├── reminder/           # The daily reminder's Android half: its inexact alarm, receiver, channel and notification (Phase 7)
│   ├── designsystem/       # M3 theme, typography, motion, the tiles, the keyboard's keys, the feedback colours, icons, sounds and haptics
│   └── testing/            # test-only: the accessibility checks and the page walk the UI tests share
├── feature/
│   ├── home/               # Start: today's word per language, the quick language switch, the calendar (archive), free play
│   ├── game/               # The game: grid, keyboard, hints, the end card, sharing
│   ├── notebook/           # The notebook: the words met, searchable
│   ├── guide/              # The guide: every part of the game, with examples drawn by its own tiles and keys (§7.10)
│   ├── progress/           # Statistics, streaks, milestones
│   ├── onboarding/         # Welcome, the languages, the level (the guided first game is :feature:game's)
│   └── settings/           # Settings (Phase 7: how to play, the game, the app's language, the reminder, the home-screen card, sound, touch, motion, appearance, about, the licences) and Your data (Phase 6)
├── widget/                 # The home-screen cards (Glance, Phase 7b; §7.9): their receivers, their settings page, the midnight alarm
├── tools/                  # the words' script, the sounds' script, the launcher icon script, the planning index script
├── docs/                   # ADRs, the planning archive, the words' report, screenshots
├── keystore/               # the shared debug key (deliberately committed)
├── VISION.md
├── PLANNING.md
└── CLAUDE.md
```

Rules:

- `core:model` and `core:domain` are pure Kotlin/JVM modules. All game logic lives there and is unit-tested without Android. The words' decoder is pure too: `:core:words` only maps the files and hands their bytes over.
- Feature modules depend on `core:*`, never on each other. The guided first game is `:feature:game` in its guided mode, opened by the shell after the first run's pages.
- `:widget` depends on `core:*` and is reached by the features only through `HomeScreenCards` (`:core:data`), which it binds; the doors into the game (`TodayDoor`, `:core:data`) are named where the card, the shortcuts and the reminder can all see them.
- `app` wires everything together.
- A module joins the build in the phase that brings its first code, not before (Phase 0 has `:app`, `:core:model`, `:core:designsystem`, `:core:testing`).

---

## 3. Architecture overview

```mermaid
flowchart LR
    subgraph TOOLS["tools/ (Python, at build time, not in the APK)"]
        SRC["Free sources:<br/>Hunspell, SCOWL, wordfreq,<br/>Wiktionary (kaikki.org)"]
        GEN["tools/words/<br/>(pinned, reproducible)"]
    end

    subgraph PHONE["Android"]
        SAF["Storage Access Framework<br/>(backup file)"]
        ABK["Android backup<br/>(allowlist)"]
        SHARE["Share sheet"]
    end

    subgraph DOMAIN[":core:domain (pure Kotlin)"]
        ALPHA["Alphabets, folding"]
        SCORE["Feedback"]
        GAME["Game: guesses, Hard,<br/>hints, the end"]
        DAILY["Daily schedule, epoch"]
        PROG["Streaks, statistics,<br/>milestones"]
        LEX["Lexicon decoder"]
        CODEC["BackupCodec, ShareText"]
    end

    WORDS[":core:words<br/>(assets, mapped)"]

    subgraph DATA[":core:data"]
        DB[("Room: games, guesses,<br/>notebook, milestones")]
        DS[("DataStore: settings")]
        REPO["GameRepository,<br/>NotebookRepository"]
    end

    UI["Compose screens (:feature:*)"]

    SRC --> GEN --> WORDS
    WORDS --> LEX
    UI --> REPO
    REPO --> GAME
    GAME --> SCORE --> ALPHA
    REPO --> DAILY
    REPO --> PROG
    REPO <--> DB
    UI --> DS
    UI --> CODEC
    CODEC <--> SAF
    CODEC --> SHARE
    DB -.-> ABK
    DS -.-> ABK
```

What is fixed at build time (the words, the daily schedule) never changes on the phone; what the player does (games, guesses, notebook) is in Room; what they chose (languages, options, look) is in DataStore. Nothing runs when the app is not on screen.

---

## 4. The game engine (core design)

All of it in `:core:domain`, pure, test-first, every case of §4.9 named in a test. The engine is general in the word's length and the number of attempts from the first line (1.1's modes and 1.2's lengths need it), while the data of 1.0 is five letters and six attempts (VISION §8).

### 4.1 Languages, alphabets and folding

- A **language** is `IT`, `EN` or `ES` (VISION §5), each with its **keys**: the letters the keyboard has and a guess is made of. English: A–Z. Spanish: A–Z and **Ñ**, a letter of its own with its own key (VISION §6). Italian: A–Z on the keyboard (loanwords such as *taxi* or *jeans* are words a player types), solutions only within the Italian alphabet's 21 letters (the owner, §15, 12 Nov 2026, «Open 6 answered»).
- **Folding** turns a written word into its **key form**, the letters as typed: lower case, Unicode NFD, combining marks dropped, then mapped to the language's keys. In Spanish the ñ is kept before the marks are dropped (*niño* → `NIÑO`, *pingüino* → `PINGUINO`, *árbol* → `ARBOL`); in Italian and English every mark goes (*città* → `CITTA`). A word with anything left outside the keys (an apostrophe, a hyphen, a space, a digit) is not a word of the game.
- The **display form** is the word as written (*città*, *árbol*), kept with its key form in the glossary (§6) and shown at the end of a game (VISION §6, §9). Several display forms can share one key form (Italian *pero* and *però*, Spanish *esta* and *está*): the solution's display form is its own; a guessed key form shows each of its forms.
- In memory a letter is its index in the language's keys and a word an `IntArray` (or a packed `Long` where many are compared): no `Char` or `String` arithmetic in the engine, so Ñ is a letter like any other.

### 4.2 The feedback

Each letter of a guess gets one of three marks: **right place**, **elsewhere** (in the word, not here), **absent**. Duplicates are counted, in two passes:

1. Every letter in its right place is marked so and taken off the solution's count of that letter.
2. Left to right, every other letter is marked elsewhere if the solution still has an unclaimed copy of it (and that copy is claimed), absent otherwise.

So a guess with two E against a solution with one E marks one of them, the right-placed one first, else the leftmost. The keyboard shows each letter's best mark so far (right place over elsewhere over absent over unknown).

### 4.3 A game

- `GameSetup`: language, mode (`Daily(date)`, `Free(level)`, `Guided`; 1.1's `Translate(level)`, §4.10, `Review`, §4.11, and `Bridge`, §4.12; 1.2's `Ladder(level)`, §4.13, and `Grids(count, level)`, §4.14), length, attempts (5 and 6 in 1.0; Translate's 4; a Ladder's rung, the pool left; a set's grids, 7 or 9), Hard on or off, the solution's key form, the interface language at the start (which decides whether hints exist: VISION §5); a Ladder's rung only, the row given (`given`: the last rung's solution, marked as a guess, costing no attempt, counted by the hints and Hard's rule as a row of the grid, never a move).
- `Game`: the setup and its **moves**, the guesses and the hints in the order they were made, and what follows from them: the marks (computed, never stored), the letter a hint revealed, the attempts left (`attempts − guesses − hints`), the state (`Playing`, `Won`, `Lost`). A game is taken up by replaying its moves (`Game.restore`).
- `submit(guess)` answers `Accepted(marks)` or `Refused(reason)`: too short; not a word (§6's accepted set, by key form); Hard's rule not kept (§4.4), naming the first requirement missed (the positions left to right, then the letters). A refused guess costs nothing.
- Won when every letter is in its right place; lost when no attempt is left. A finished game takes nothing more.
- A game is saved after every guess and every hint (Room, §5), and taken up where it was left, on any page, after any restart.

### 4.4 The Hard option

Every clue found must be used (VISION §8): a letter found in its right place stays there; a letter found elsewhere is in every later guess, as many times as it was marked (two E marked, two E needed). A letter revealed by a hint counts as found in its right place. Hard is chosen before a game's first guess and holds for that game; the setting applies to the next game, and to a game opened and not yet tried, which takes the Hard chosen since when it is taken up (§15, 12 Nov 2026, «Phase 4»). The start page says which of its words Hard holds for (the word of today's and free play's titles read "· Hard"), and under its switch whether a word already begun keeps the rule it began with (§15, 13 Nov 2026, «The start page's free play and Hard»). The statistics count a game with Hard apart, and its share text says so.

### 4.5 Hints and what they cost

Only in a game whose language is not the interface's (VISION §5, §9); as proposed, confirmed by the owner (§15, 12 Nov 2026, «Phase 2: the game engine», Open 11). Three kinds, each once a game: **translation** (the solution's translation in the interface language), **definition** (a definition in the interface language), **letter** (the leftmost position no guess has yet found in its right place, at the moment the hint is taken, revealed there: the same letter for every player of a daily at the same point; not offered when every position has been found, though not in one guess). Each costs one attempt: the grid's last empty row is spent, and drawn as the hint's row, so the cost is in sight. No hint when one attempt is left: it would end the game. A word with no translation or definition offers no such hint. Games with hints count for the streak, and are marked in the statistics (VISION §9).

### 4.6 The daily word and the archive

- **The epoch** is the date of daily number 1: **1 November 2026**, fixed by the owner before the release (§15, 12 Nov 2026, «Open 10, Open 22 and VISION Q2 answered»), so the archive holds days to play whenever 1.0 comes; never moved again. The daily of a local date `d` is number `d − epoch + 1`, and its word is the language's frozen schedule at that number (§6.5): the same for every player, from the local date alone, with no server (VISION §8). It changes at local midnight.
- A daily game belongs to the **date it was started on**: one started at 23:58 and finished at 00:03 is the earlier day's, for the calendar and the streak.
- **The archive**: every date from the epoch to today, per language, marked solved, missed or not played; future dates are not playable (a phone's clock set ahead is not checked against anything, and needs not be: nobody is competing).
- **The calendar** (`ArchiveMonth`, `:feature:home`): a month of a language at a time, from the epoch's to today's; each day found, missed, under way or not played, drawn as the game draws a letter (the right place's ink square, the absent tile sunk, elsewhere's amber round, the empty tile), a day caught up later from the archive with a dot; the days ahead and those before the epoch faint, not playable. A past day is touched to play it, take it up or see it.
- **A day's result is its first finished game** (the owner, §15, 12 Nov 2026, «Phase 2: the game engine», Open 9). A day already finished can be played again as practice: not counted, not in the calendar, not in the notebook's marks. It is offered on the end card of the day's game ("Play it again, as practice"); a replay left unfinished is taken up, and its result is not shared.
- The schedule must outlast the app: the script writes at least ten years from the epoch, and a test fails when fewer than three years are left from the build's date.

### 4.7 Free play and the levels

- Four **levels** by frequency (VISION §9), cumulative: Base ⊂ Intermediate ⊂ Advanced ⊂ Complete (the owner, §15, 12 Nov 2026, «Phase 2: the game engine», Open 12). The level is the game language's own (an Italian player can be at Complete in Italian and at Base in Spanish); in a foreign language it starts at Base.
- **Free play** keeps one game under way a language: the start page takes it up, whatever its level, or **leaves it for a new word** at the level chosen (the owner, §15, 13 Nov 2026, «The start page's free play and Hard»): a word tried opens on its own page with the question, over its rows (§15, 13 Nov 2026, «A word left, on its own page»), and on the player's yes is lost, as any move that ends a game is saved: counted as missed, its solution in the notebook, the milestones it reached said on its end card, so no word is left behind unseen, with another word one touch away; a word never tried simply gives way, with no trace. A daily is never left. The end card offers another word at the language's level. It draws a solution at the level, never one of the language's last 200 free games nor one solved in free play before, until the level runs out (then the oldest come back: the word whose last free game is the longest ago). The daily draws from Base and Intermediate only, because it is the same for everyone (VISION §9).

### 4.8 Streaks, statistics and milestones

- **Streak**, per language: the run of consecutive dates, ending today or yesterday, whose daily was won on its own date (§4.6), hints or not. Today's word missed ends it at once, not at midnight (§15, 12 Nov 2026, «Phase 4», Open 22). A daily won from the archive counts in the statistics and the calendar, never in the streak (VISION §11). The longest streak is kept as the statistics' answer, computed, not stored.
- **Statistics**, per language and mode: games, the share won, the distribution of the games won by the attempts they used (a hint is one, §4.5: the number a result shares, «4/6»), the games with hints, the games with Hard. Computed from the games table by query, never kept as counters that could drift.
- **Milestones** (VISION §11): a closed list in the domain, each a predicate over the facts (the games, the notebook) and a sentence in the three languages; checked after every finished game and every notebook change, unlocked once with its date, never taken back. The first list, from the vision: seven dailies in a row (a streak of seven, in one language); a first win in a foreign language (a counted game of any mode); 100 words in the notebook; a day's daily won in all three languages (the date's counted result, from the archive too). Recognition, never a key (VISION §11).

### 4.9 Edge cases (all need unit tests)

| Case | Expected |
|---|---|
| A guess with a letter twice, the solution with it once, one in its right place | That one right place, the other absent |
| A guess with a letter twice, the solution with it once, neither in place | The leftmost elsewhere, the other absent |
| The solution with a letter twice, the guess with it once, out of place | Elsewhere |
| Spanish *ñ* against *n* | Two different letters: `AÑOS` and `ANOS` differ |
| Italian *città* typed as `CITTA` | Accepted; the end card says *città* |
| A key form with two display forms | Both shown for a guess; the solution's own for the solution |
| Hard: a right-place letter moved | Refused, naming the position |
| Hard: an elsewhere letter twice, guessed once | Refused, naming the letter |
| Hard and the letter hint | The revealed letter required in its place |
| A hint with one attempt left | Not offered |
| Three hints, then three wrong guesses | Lost, six attempts used |
| A daily started 23:58, finished 00:03 | The earlier date's, for the streak and the calendar |
| A daily played at 23:59 in Rome and at 00:01 after flying to London | Each local date its own word; no game is moved |
| The daily of a date before the epoch, or after today | Not playable |
| A day finished, then replayed and won | The first result stands |
| Daylight saving's change at night | One date, one word |
| The streak with yesterday's daily won and today's not yet played | Still running |
| The streak with yesterday missed | Ended; today's win starts at 1 |
| The streak with today's word missed | Ended at once (Open 22) |
| An archive win for a missed day | Calendar solved, statistics counted, streak untouched |
| Free play at a level where every word was played | The oldest come back |
| A free word tried, left for a new one | Lost, over, counted as missed; taken up and backed up as left (`lost` with attempts left) |
| A free word never tried, left for a new one | Gone, no trace; a daily is never left |
| The schedule shorter than three years from the build date | A test fails |
| Translate: a word whose translation is itself (*radio*) | Never drawn |
| Translate: a hint, Hard, a word left for another | None of them: the word shown is the hint, Hard is the daily's and free play's, four attempts are short |
| Ladder: the next word | Never the last; the row given holds one of its letters at least, two in their place at most; any other word should none of the level fit |
| Ladder: a word found on the pool's last attempt | The ladder ends there, at the rungs climbed; no rung is drawn with no attempt to play it |
| Ladder: the fifth word found | The top: no sixth rung, the attempts left said |
| Ladder: a word found below the top | The next rung is written in the same transaction as the move, so a ladder is never found between two rungs |
| Ladder: left at a later rung, before a move | Asked first (its row given is a start), then over at the rungs climbed, the rung's word in the notebook as missed |
| Ladder: left at its first rung, never tried | Gone, no trace, as a free word |
| Ladder: a hint with one attempt left in the pool | Not offered, as in any game |
| Several grids: a word typed | Played in every grid not yet found, each with its own marks; refused once, for every grid, by the first open grid's rules |
| Several grids: a grid found | Takes no more words; its rows are the set's up to its word; its keys' corner says nothing more |
| Several grids: a key | Sunk only when its letter is absent from every grid still open |
| Several grids: the last word found on the last attempt | Won, every grid found; the set's attempts are its longest grid's |
| Several grids: the attempts run out | Over: the grids not found lost, the found ones kept, «1 of 4» |
| Several grids: left after a word | Asked first, then every open grid lost with attempts left, the set over; never tried, gone without a trace |
| Several grids: a set's words | A different word a grid; free play's rules over the language's past grids |
| Several grids: a set in a backup | Its grids of one kind, one language, one level, distinct words; each grid's moves the longest one's, cut at its word found; one set under way a language |

### 4.10 Translate (Phase 10a; the owner, §15, 14 Dec 2026)

A word shown in the interface language, its translation to find in the game language (VISION §8): only where the two differ, in free play only (no calendar, no streak), at free play's level of the game language. Five letters, **four attempts** (VISION's «about 4»); no hints (the word shown is the first), no Hard, never left for another (`concede` is free play's). The words it asks (`TranslatePlay`) are the level's that have a translation into the interface language, only a reliable one being in the glossary (§6.4), and none whose translation is the word itself as typed (*radio*, *piano*); it draws by free play's rules (§4.7) over its own games of the language. The word shown is every translation the glossary gives, best first, in the interface language the game started in; the end card explains the word as any game's. It is counted as a mode of its own (`ProgressMode.TRANSLATE`), its solution written in the notebook as any counted game's; one Translate word a language is under way at a time.

### 4.11 Review (Phase 10b; the owner, §15, 14 Dec 2026, Open 27)

The notebook's words come back at growing intervals (VISION §8), each found again as Translate's are: what the word means in the interface language (its translations, none of which is the word itself, then its meaning) above **four attempts**, no hints, no Hard, never left. Only in a language that is not the interface's, the game language's words on its start page. **The intervals**: 1, 3, 7, 14, 30, 60 and 120 days (`Review.INTERVALS`); a word enters at the first, due the day after it was met; a review won moves it one interval on (the last holds), a review missed sends it back to the first; a word met again in a counted game moves the same way, by that game's result: found alone, on; missed, back to the first; found with a hint, it stays where it was (the owner, §15, 14 Dec 2026, «Review: a word met again»). **The day's words** (`Review.due`): those due today or before, the longest overdue first, then the earliest met; at most 20 a language a day, the reviews finished today counted; a word with nothing to show, or of a length the files do not hold, is left out, and never waited for (the card's next date is a word that can come back). A review is **study, not a result**: counted in no statistics, no streak, no milestone, never shared; it writes in the notebook only its word's interval (`review_step`, `review_due`), in the move's transaction. One review a language is under way at a time, always a touch away from the start page, even when its word is no longer due; the end card offers the next word while one is due; the start page says how many come back today, or the date the next does, with no alarm and no notification (§9).

### 4.12 Bridge (Phase 10c; the owner, §15, 14 Dec 2026, Open 28)

One meaning in the player's two or three languages (VISION §8, Open 7), a grid a language, each a game of its own with **six attempts** and its language's keyboard, played in any order from a switcher above the grid; no hints, no Hard; free play only. **The meanings** (`BridgePlay.concepts`) are found in the words' files the app ships, not in a file of their own (the owner, §15, «Phase 10c»): a word of each language, a solution of Base or Intermediate (`Level.INTERMEDIATE`, cumulative) of any length from 3 to 8, each the others' translation both ways in the glossary (only reliable translations are there, §6.4), and **no two written the same as typed** (*bar / bar*, *casa / casa*: the owner's choice). Measured on the files of 1.1: Italian–English 1,975 meanings, Italian–Spanish 1,181, English–Spanish 2,047, the three together 761 (690 with words of different lengths); found once, in 0.1 to 0.3 s, and kept. **The draw** is free play's rules (§4.7) over the past Bridges in the same languages, one crossed when every grid was found. **The languages**: the player's choice on the Bridge's card (two or three), else the game language and the interface's, else, when those are one, all three. **On the page**: the grids' switcher, how many words are found, and the words of the grids already over, in their languages (one found helps with the others); a grid's meanings are said on its end card once every grid is over; the end card offers the next grid still to play, then another Bridge. A Bridge under way is taken up, one at a time. **Counted**: a Bridge's grid is a counted game of its language (`ProgressMode.BRIDGE`, each grid a word found or not, on six attempts); its words are written in the notebook once every grid is over, each with its own result (one written sooner, with its translations, would give the others away), and come back for review at their length; never shared (a grid is part of a game).

---

### 4.13 Ladder (Phase 11; the owner, §15, 15 Dec 2026, Open 31)

Five words of five letters, the **rungs**, on **one pool of eighteen attempts** (VISION §8; `LadderPlay.RUNGS`, `POOL`): the first rung starts empty, every later one with the last rung's solution as its first row, **given** (`GameSetup.given`), marked against its own word and costing no attempt, drawn apart above the grid. A rung is a game of its own (`games.ladder`, its first rung's id) whose attempts are what the pool has left; it takes what it needs (no limit a word), its grid showing six rows with the row given and growing, the row typed kept in sight, when a word needs more. **The next word** (`LadderPlay.draw`) is drawn at free play's level of the game language by free play's rules (§4.7) over the language's past rungs, never the last word, so that the row given holds at least one of its letters and at most two in their place (`fits`); should none of the level fit, any other is drawn. It is written in the move's transaction that finds the word before it (`climbsOn`: found, below the top, with an attempt left). **The end**: the top when the fifth word is found, its attempts to spare said; over when a rung is lost, left, or found on the pool's last attempt, the rungs climbed said (`LadderClimb`). **Free play only**, in every game language, the player's own too; no Hard; a foreign language's hints as free play's, each kind once a rung, each an attempt of the pool, drawn in the rung's grid. One ladder a language is under way at a time, taken up from its card under free play's on the start page, or left for a new one as a free word is: never tried, it goes; tried (a later rung counts as tried), it is asked first, then over. **Counted** as a mode of its own (`ProgressMode.LADDER`), a ladder whole once it is over: played, climbed to the top, the rungs climbed's distribution (0 to 5), the hints apart; no streak, no milestone of its own (a ladder at the top in a foreign language is a first win there). Every rung's word is written in the notebook when its rung ends, as any counted game's, and comes back for review. **Shared** once it is over, never a rung alone: «That's The Word · Ladder · Italian · 4/5 · 16/18», then each rung's attempts («3 · 4 · 2 · 5 · X»); the picture is the five rungs bottom to top, a word found the right place's row, one missed the absent's, a rung never reached an empty frame, the attempts spent under the score. The first time a row is given, one line under the grid says what it is, once on the phone (`ladder_tip_seen`). Its motion: the row given climbs into a rung opened before any move, the pool's count turning as it goes down (§7.4).

### 4.14 Several grids (Phase 12; the owner, §15, 15 Dec 2026, Open 32)

Two words or four of five letters, found in parallel on one count of attempts (VISION §8): **two grids on seven attempts, four on nine** (`GridsPlay.attempts`), the count chosen on the card. Every word typed is played in every grid not yet found (`GridSet.submit`), each grid marking it against its own word; a refusal is said once, for every grid. A grid found takes no more words and closes, its rows kept; the set's attempts are those of its longest grid. Each grid is a game of its own (`GameMode.Grids(count, level)`, `games.grids`, its first grid's id) whose moves are the set's words up to the one that found it, so the marks still follow from the words alone (§4.3) and a set is taken up by replaying its grids. **The words** (`GridsPlay.draw`): a different word a grid, at free play's level of the game language, by free play's rules (§4.7) over the language's past grids. **The end**: won when every grid is found, the attempts it took said; over when the attempts run out, the grids found said («1 of 4») and every word shown with what it means. **Free play only**, in every game language, the player's own too; no Hard, no hints. One set a language is under way at a time, taken up from its card under the Ladder's on the start page, or left for a new one as a free word is: never tried, it goes; tried, it is asked first, then over, every open grid lost. **On the page** (`GridsScreen`, a page of its own): two grids side by side, four in two pairs, the tiles as large as the page allows and never under 20 dp, the page scrolling at a large text size; the row typed the same in every open grid, read once to TalkBack; a grid found settles a shade quieter (0.7) while the others are played, and every grid is read at full strength once the set is over, which keeps only the rows it played. **The keyboard** (`GridsKey`): a key marks each open grid in its own corner (the first top left, the second top right, the third bottom left, the fourth bottom right), the right place a small square with its rim, elsewhere a small dot with a dark ring, and is sunk only when its letter is in no open grid; TalkBack reads each grid's mark («E: right place in grid 1, elsewhere in grid 3»). **Counted** as two modes of their own (`ProgressMode.TWO_GRIDS`, `FOUR_GRIDS`), a set whole once it is over (`GridSets`): played, every grid found, the distribution of the attempts it took (1 to 7, 1 to 9) and the sets not found; no streak, no milestone of its own (a set wholly found in a foreign language is a first win there). Every grid's word is written in the notebook when the set ends, each with its own result (one written sooner would be a clue for nothing, but would split the set's end), and comes back for review. **Shared** once it is over: «That's The Word · Four grids · Italian · 8/9», then the attempt each grid was found on («5 · 8 · 3 · X»); the picture is the grids side by side or in two pairs, each pair as tall as the rows it played, the grids found said under the score when not all were. The first set's line under the grids is said once on the phone (`grids_tip_seen`). Its motion: a word revealed in each open grid one after the other, each two tiles after the one before; a grid found does its wave, then settles quieter (§7.4).

## 5. Data model

### `:core:model` (pure)

`Language`, `Letter` (an index in a language's keys), `Word` (key form), `Mark` (right place, elsewhere, absent), `Guess`, `GameMode`, `GameSetup`, `GameState`, `Level`, `HintKind`, `NotebookEntry`, `Milestone`, the settings enums and `UserSettings`, the appearance (`ThemeMode`, `AppPalette`, `AppFont`); the home-screen card's look (`WidgetLook`, `WidgetGround`, `WidgetCardColor`).

### Room (`ThatsTheWordDatabase`, file `thatstheword.db`, version 5, from Phase 3)

| Table | Columns | Notes |
|---|---|---|
| `games` | `id`, `language`, `mode`, `daily_date` (epoch day, for a daily), `level` (for free play and Translate), `solution` (key form), `length`, `attempts`, `hard`, `ui_language`, `status`, `started_at`, `started_on` (the local date it was started on, an epoch day), `finished_at`, `practice` (0 for the counted game, 1, 2… for a finished day's replays), `bridge` (a Bridge's grid: its first grid's id; version 3, §4.12), `ladder` (a Ladder's rung: its first rung's id; version 4, §4.13), `grids` (a grid of Several grids: its set's first grid's id; version 5, §4.14) | A daily's counted game unique per `(language, daily_date)`: a unique index on `(language, daily_date, practice)` (§15, 12 Nov 2026, «Phase 3: the game screen»). The marks are never stored: they follow from the solution and the guesses. A `status` of `lost` with attempts left is a free word, a Ladder's rung or a set of grids left (§4.7, §4.13, §4.14), the one state the moves cannot say. A set's two kinds are written in `mode` (`two_grids`, `four_grids`), never read from the attempts, so they can be tuned. A rung's row given is not stored: it is the rung before's solution |
| `guesses` | `game_id`, `position`, `word` (key form) | Cascade on the game's delete |
| `hints` | `game_id`, `kind`, `position` | One `position` sequence with the guesses: a game is its moves in order (§4.3), and the letter a hint revealed follows from the guesses before it |
| `notebook` | `language`, `word` (key form), `first_met`, `last_met` (local dates, epoch days), `times_met`, `solved`, `missed`, `with_hints`, `saved_by_hand`; `review_step`, `review_due` (an epoch day; version 2, §4.11) | One row per word and language: the solutions by themselves, written when a counted game ends, in its transaction (a replay changes nothing); a guessed word when the player adds it from the end card (the owner, Open 8), taken back by a second touch while no game hid it. The meanings are read from `:core:words`, never copied (`Notebook`, `Lexicon.meaning`). 1.1's review adds its columns by a tested migration |
| `milestones` | `id` (the milestone's name in lower case), `unlocked_at` (an instant) | Asked after every finished game and every word added, in the same transaction; unlocked once |

Never `fallbackToDestructiveMigration`; the schema is exported to `core/data/schemas/` and committed; every migration has a test, and the upgrade from the first release's schema is tested.

**Migrations**: 1 → 2 (Phase 10b): the notebook's review, `review_step` (0) and `review_due` (the day after `last_met`), nothing else changed (`Migration1To2`, `SchemaTest`). 2 → 3 (Phase 10c): `games.bridge`, null for every game kept (`Migration2To3`). 3 → 4 (Phase 11): `games.ladder`, null for every game kept (`Migration3To4`). 4 → 5 (Phase 12): `games.grids`, null for every game kept (`Migration4To5`).

### DataStore (Preferences), file `settings`

The game language; the level per language; Hard; sound, haptics, reduced motion (the system's by default); the appearance (theme, dress, typeface, wallpaper colours); the first run done; the first-day tips seen; the daily reminder and its hour (`reminder`, `reminder_minute`, minutes from midnight); whether the phone was ever asked for the notification permission (`asked_notifications`, the phone's: neither a backup nor a restore carries it); whether the Ladder's line on the row given was said (`ladder_tip_seen`, the phone's, as the first-day tips), and Several grids' first line (`grids_tip_seen`, the same). The interface language is not here: it is the system's per-app language (`locales_config.xml`), opened from Settings.

### DataStore (Preferences), file `widgets` (Phase 7b)

Each home-screen card's look, by its `appWidgetId`: its ground, its colour, its opacity, its finish, its two switches (the streak, the date), its languages, the notebook card's language (`word_language_<id>`, none when it follows the game language); and the version the picker's preview was published for. **Not backed up**: a restore renews the cards' ids, and a look kept under an old id would dress nothing, or the wrong card. A removed card takes its look with it.

### Backup

- **Android's backup** (`data_extraction_rules.xml`, an allowlist from Phase 0): the database and the settings file. The words ship in the APK and are never copied.
- **The backup file** (VISION §11): the games (each with its moves in order), the notebook, the milestones and the settings, as versioned JSON (`BackupCodec`, kotlinx.serialization, `format` `thatstheword-backup`, version 2 since Translate's games, a version 1 file read as it was written), written and read through the Storage Access Framework. A restore is read whole and checked (not a backup, a newer version, damaged) before anything is written: every word typed in its language's keys, every game replayed into the state it says (a free word left says `lost` and replays under way, with a move at least: no other game may), no move after the end, a day's counted game once and its replays after it, one free game and one Translate word under way a language (Translate never in Hard nor with a hint), a Ladder's rungs in order (the first on the whole pool, each later one after a word found below the top, on what the one before left, one level, never Hard, only the last unfinished or over, one ladder under way a language: `checkLadders`; a rung's row given is the rung before's solution, never written), a set of grids whole (two or four grids of its kind, one language, one level, distinct words, never Hard nor with a hint, each grid's moves the longest one's cut at its word found, a grid left only with its set over, one set under way a language: `checkGridSets`), and every daily the frozen schedule's word of its date (`BackupRepository.fits`). It says what it holds and what it replaces, and replaces only after the player's confirmation, in one transaction, then the choices (the first-day tips stay the phone's), as the family's.

---

## 6. The words

The words are the riskiest part of the game, and the heaviest (VISION §10, §16 questions 3 to 5): Phase 1 builds them first and measures them before anything is drawn.

### 6.1 Sources

| Data | Source | Licence | To check in Phase 1 |
|---|---|---|---|
| Italian words, every form | Hunspell `it_IT` (LibreOffice dictionaries), expanded | GPL-3.0 | The version and its affix rules |
| Spanish words, every form | Hunspell `es` (the RLA-ES project, 2.9: Spain's, Mexico's and the Río de la Plata's), expanded | GPL-3.0-or-later / LGPL-3.0-or-later / MPL-1.1 at the user's choice (checked on the release, `es/LICENSE.md`): used under GPL-3.0-or-later | Done (Phase 1) |
| English words, both spellings | SCOWL 2020.12.07 (up to size 70 for the accepted set), with its British and American lists; a solution must be in both. ENABLE was not needed | SCOWL's own permissive notice | Done (Phase 1) |
| Frequencies | `wordfreq`'s data (frozen since 2024): one list a language, already a blend of subtitles (OpenSubtitles among them), Wikipedia, books, news and the web. No second list is read; a word whose letters spell a name or another word's form too is checked against its translations' frequencies (§6.3; §15, 15 Dec 2026) | CC BY-SA 4.0 | The thresholds of the four levels |
| Meanings, translations, parts of speech, written forms | Wiktionary, as extracted by wiktextract (kaikki.org): the English, Italian and Spanish editions | CC BY-SA 4.0 and GFDL | Coverage per language pair (§6.4) |

The expansion of Hunspell's affixes is done by a tool run at build time, never shipped: the pipeline's own pure-Python expander (`tools/words/pipeline/hunspell.py`, this repository's code). Every source's version, checksum and licence is in `docs/words/README.md`; the choices made on them in `docs/adr/0003-words.md`. Every source is downloaded by the script at a pinned version with its checksum, into a cache outside the repository; what ships is only what the script writes.

### 6.2 The two sets

- **Accepted** (VISION §10): every form of the right length, inflected ones included, as wide as the sources allow: fewer unfair refusals. Folded to key forms (§4.1), duplicates merged.
- **Solutions**: base forms only (a Wiktionary lemma, not a "form of"), no proper nouns, abbreviations, no word with two spellings in English, no Italian word outside its alphabet's 21 letters (§15, 12 Nov 2026, «Open 6 answered»). Every solution is in the accepted set, and has a whole meaning of two lines at most in each of the three interface languages (§6.4): a word without one is not a solution.
- **No list of words to avoid** (the owner, §15, 14 Nov 2026, «Phase 1b»; the rules below, §15, 15 Dec 2026): what keeps a word out is the editions' own labels, read in every edition that has the word (`tools/words/pipeline/register.py`: tags, usage notes, categories; never a word), as five kinds. **Coarse**: vulgar, obscene, offensive, a slur, a swear word (a word vulgar «mildly» is vulgar). **Mild**: coarse on a condition the edition itself writes («sometimes offensive», «possibly offensive», «vulgar in some areas»), or offensive «mildly»; a dysphemism. **Derogatory**: derogatory, pejorative. And two topics, the English edition's (the other two file a body's part under anatomy and no further): **intimate** (sex, the body's private parts and functions) and **sexual violence**. The English extract files a page's categories under the sense it guesses, with how sure it is: a guess is believed for a topic when it is sure (more than 50 in 100), never for a register (a sense that is vulgar has the label in its own tags).
- **A solution** has no coarse, mild or derogatory sense in any edition, and none of sexual violence (*palla*, *colpo*, *rosso* are guesses, never words to find); its first sense is not intimate; and, for an Italian or a Spanish word, the first English translation two sources agree on is neither a word whose first sense is of those topics nor a coarse one (`build.keep_plain`: the word's topic is read where its translation has it). Nor is a solution a word whose meaning says the topic of sex in its own words: the word, its translations or its definitions, in any of the three languages (`register.of_sex`; the owner, §15, 15 Dec 2026). The editions leave whole words of the topic with no category, and what the end card would show is read instead; a biologist's sentence (a young animal «before sexual maturity») is not the topic. Such a word is still typed as a guess: it is a plain word of its language, and the game never shows it of its own.
- **A guess is refused** (the word is not in the game at all; `lexicon.verdict`) when the editions make it coarse: most of the editions that have it open it with a coarse sense; or one edition alone does, most of the senses of its first entry being coarse, in the word's own language's edition, or in another that opens with one of them; or most of its senses are coarse, the editions' first entries counted together. The English edition's say stands against the silence of the word's own (the Italian and the Spanish editions leave many a vulgar word unlabelled) when the label is on the sense's own line: a word it only files among the offensive terms, as an everyday insult is, is not refused against an own edition that has the word and labels nothing of it (*estúpido*); the third edition's one line on a word of another language decides alone only when neither of the two that know the language has the word, or one of them says a sense of it coarse. Or when every edition opens it with a derogatory sense, a mild one or a coarse one: the labels do not tell an insult from a slur, so both go, and a few harmless words with them (a word «sometimes offensive» in its one sense is refused; one that an edition opens plainly stays a guess). One edition's order alone is not a verdict (the Spanish edition opens *bombear* with its slang, the English one opens *casino* with a house the Italian one does not label, the English one gives *sega* two slang senses of three and the Italian one one of six). **A form or a variant shares the verdict of the word it is of**: an inflection is judged with its lemma, whatever senses of its own follow (the feminine and the plural of a refused word are refused; *palle* is as plain as *palla*), and is refused when every lemma it is a form of is (*cessi*, a form of *cessare* too, stays); a variant of a refused word is refused (a word written as one that its page writes as two takes the harshest of the two), a clipping of a plain one is plain; a euphemism is not what it stands for (*caspita*); a word that opens as a form of a refused one and is a plain word in another entry is the plain word. A form Wiktionary does not list goes with its Hunspell stems, when every one is refused. A key form is refused when the written form typed as the key is (a guess is typed without accents), any written form when none is typed so: *paria* is not refused for *paría*. A Spanish «vulgarismo» (a substandard form) is not a coarse label. A refused word is in no file and no list of the report: the report counts, never names, them, and the repository holds no list of them.
- **What a solution is** (the owner, §15, 14 Nov 2026, «Three ideas»): a noun, an adjective or a verb by its first part of speech of today's language (`config.SOLUTION_KINDS`, `lexicon.word_kind`): an entry whose every sense is of the past or of a place is set aside while another is of today (the editions order a word's entries by their age: *gente*, noble, before *gente*, people). An adverb, a pronoun, a preposition, a number stays a guess. A word of several parts of speech is described as the first of them that has the three meanings. A word is of the past (and no solution) only when every edition of its own language dates every sense of it: one edition's tags are not a verdict. At most `config.MAX_SOLUTIONS` a length, the most frequent kept (it binds at eight letters only).

### 6.3 Levels

Each solution gets a frequency (Zipf, from `wordfreq`) and its level from four thresholds per language, chosen in Phase 1 so that Base reads as a learner's first thousand words and Complete takes everything left. The thresholds are written in the script with the counts they give, in the words' report.

**A frequency that is not the word's** (§15, 15 Dec 2026). wordfreq counts letters, not words: *corea*, a dance, has Korea's frequency; *tenia*, the tapeworm, that of *tenía* typed without its accent; *henry*, the unit, Henry's. A solution whose letters spell a name too (an edition has the name, or the spelling dictionary lists it with a capital: Hunspell's, SCOWL's `proper-names` and `upper` lists) or a form of another word (an inflection in an edition, another Hunspell stem, another written form of its key) is weighed against its translations (`build.weigh`): every one two sources agree on, in both other languages, and in a language with none those one source gives for the word's first sense. When the most frequent of them is more than one unit of Zipf below it (ten times rarer), the word takes that frequency and its level; a common word keeps its own (*rosa* against *rose*, *porto* against *port*), and one rare translation lowers nothing while another is common (languages do not count a thing alike: *sharp* is ten times *affilato*). A form of another word is weighed only when that word is about as frequent as it (within the same unit). A translation wordfreq's list does not hold says nothing, nor does a name; one spelled as the word says nothing of a name when it is a name there too (*corea*, in Spanish) or when SCOWL lists the English name as the more common (*henry*), and else is the same word (*bonus*). With no translation to read, English asks SCOWL, which lists names and words apart by size: where the name is the more common the word is Advanced at least. The weighing changes a level and removes no word. The report counts the words weighed so and `docs/words/review/` lists them.

### 6.4 Meanings and translations

What the end card, the hints and the notebook show is always in the **interface language** (VISION §5). For each of the nine pairs (game language × interface language):

- **The same language**: the word's own definition, from its language's Wiktionary edition (an Italian word in Italian from the Italian edition).
- **A foreign word**: its translation into the interface language, and a short meaning in the interface language. The meaning comes **through the translation**: the translation's definition in its own edition and of the word's part of speech, read in the sense whose translation table holds the word (*heart*'s organ, whose table has *cuore*), else in the first sense of its first entry, so the three languages describe one sense; a second or third translation is read only in a sense its table names (*canna* is never read through *porro*'s music). With no reliable translation, the meaning may still be read through what one source gives for the word's first sense; the translation is then not shown. **A translation the game shows** is never a word no guess may be, nor one that the editions of its own language open with a coarse sense; and after the first, a translation that neither edition gives for the word's first sense is left out when the labels mark it (a coarse, mild or derogatory sense anywhere, or an intimate first one): what it names is the word's slang (a chicken is not what its fourth sense calls a young man; §15, 15 Dec 2026). The meaning is read as before, through the first agreed translations: only the card's line changes, about 520 of 600,000. Else the meaning is the interface edition's own gloss of the word, when it defines rather than names (the English edition glosses most Italian words with their translations: «help, assistance, aid» is not a meaning).
- A word whose translation is unreliable (no sense matched, several unrelated senses) has none: the end card shows the meaning alone (VISION §9), and 1.1's Translate and Bridge never use it (VISION §10).

**A meaning** (the owner, §15, 14 Nov 2026, «Phase 1b»): a whole definition of at most 100 characters (two lines on a phone) and two words or more, **never cut with an ellipsis**. A gloss too long is shortened where a clause (`;`) or a sentence ends, its asides in brackets dropped, or, last, at its first comma when what comes before is a phrase of its own (*città*, «centro abitato di grandi dimensioni»: three words of meaning at least, not a qualifier opening with a preposition, not ending on a conjunction); else a finer sense under the first one is read (not a figurative one); never a later, rarer sense in the first one's place (*oveja* read as mutton, *media* as a shipping loss), nor another homograph's than the word's (the one whose table holds the English edition's first gloss, *avión* the aeroplane, not the bird; else the first); else the word has none, and a word without one in each of the three languages is not a solution. Two words of meaning at least, articles and prepositions not counted: «a dog» is a synonym, not a definition. A meaning never comes from a sense the editions label coarse, derogatory or intimate; never holds a word no guess may be; never points elsewhere («synonym of», «plural of», «grafía de») or leans on the sense before it («bulbo de esta planta»); for a foreign word (the hint reads it) never names the word or its stem. It is written with a capital and no final full stop, in every language alike. Its first clause or sentence is preferred when it defines on its own; a fragment is never one (a qualifier opening with a preposition and no verb, a phrase ending on a preposition, a relative clause cut before its verb), nor a quotation, nor a cross-reference number. **An adjective or an adverb is defined by a phrase** (*young*, «in the early part of growth or life»; *joven*, «de poca edad»): the rules on a qualifier opening with a preposition are a noun's and a verb's, not theirs; and a phrase may end on an adverb (*nuovo*, «…mai visto prima»), never on a preposition left hanging. A sense that is a page not written yet («definizione mancante») is no sense: the next one is the word's first. A foreign word's translations come in the order of its part of speech, so a noun is never explained through a verb; when the first cannot be read (its page is not written, or the labels keep its sense from a meaning) the next is: one that two sources agree on and one gives for the word's first sense is read in its own first sense (*cloud* through *nuvola* when *nube* has no definition), any other only in a sense its own table names (§15, 15 Dec 2026). **The part of speech** is written beside the meaning, in the interface language (*sostantivo*, *noun*, *sustantivo*), when the meaning was read in an entry of the word's own part of speech: the glossary's fourth field, shown in italics on the end card and in the notebook.

Phase 1 measured the coverage of each pair on the solutions, and a sample of 50 words per pair is read by a person before the owner decides (VISION Q4); Phase 1b measures it again under these rules.

### 6.5 The daily schedule, frozen

Per language, the list of the dailies' words in order, written by the script from the Base and Intermediate solutions, shuffled with a recorded seed, at least ten years long. It is **append-only** (VISION §10): the script reads the committed file, refuses to change any entry already there, and only adds at its end. A day's word that later leaves the solutions or the daily's levels keeps its day and its glossary entry (the report names it); the build stops if a day's word is no longer accepted as a guess, since its day could not be won: the rule that refused it is read again, never the schedule edited (§15, 15 Dec 2026). (Written anew before 1.0, each time the rules changed: the owner, §15, 14 Nov and 15 Dec 2026; no player had a daily yet.) It stores the words themselves (their key forms), not indices into a list that a later source could reorder. It is not plain text, so a glance at the repository spoils nothing; a determined reader can always decode it (the code is open), which is accepted: nobody is competing.

### 6.6 What ships, and how it is read

Every length from 3 to 8 is built with the same rules, measured in the report's «The lengths», and shipped (`config.LENGTHS`; the owner, §15, 14 Nov 2026, «Every length in the app»): 1.1's Bridge and 1.2's variable length find their words in the app already; five letters are 1.0's game, and the only daily schedule (a length's is written with the mode that plays its dailies). Per language, a few files per length in `:core:words`'s assets, uncompressed in the APK so they can be mapped, not copied: the accepted key forms, sorted and packed (five bits a letter: a five-letter word in four bytes, up to six letters, and eight bytes from seven to twelve), found by binary search; the solutions with their levels; the daily schedule; the written forms of each key form (a solution's own first: §15, 12 Nov 2026, «Phase 2: the game engine»); per interface language, one glossary for every length (meanings, translations), in blocks with an index. The decoder is pure Kotlin in `:core:domain`, tested on the JVM against small files the tests write; `:core:words` maps the assets and hands their bytes over. The sizes are measured in Phase 1 (VISION Q5), the formats chosen then, in `docs/adr/0003-words.md`.

### 6.7 Reproducibility and credit

`tools/words/` is a Python package with its own tests: one command rebuilds every file from the pinned sources, and a second run writes the same bytes. Its report (`docs/words/README.md`) gives each source's version, licence and checksum, the counts per set and level, the coverage per pair, the sizes. Each source is credited in `licenses/README.md` and in Settings, About (VISION §10).

---

## 7. The look and feel of the game

### 7.1 The family's language, and where a game departs

The family's design system, copied (ADR 0002): the generated dresses (Paper and Vivid), Google Sans, Inter or the phone's sans, the shapes, the springs, the page gutter, the accessibility checks; one sentence before a number; every number with the line that says what it means; no dead control. A game departs where it must (VISION §12): capitals with wide tracking for the name and the short lines above a title (`wordmark`, `eyebrow`), tiles, a keyboard, livelier springs for the game's moments (`ThatsTheWordMotion.playful`), sound, and colours of its own for the feedback that never follow the dress or the wallpaper.

### 7.2 The feedback: colour and shape together (the owner's direction, 12 Nov 2026)

The marks are said by colour **and** shape (VISION §6), never colour alone, and the palette is the game's own (VISION §13):

| Mark | Colour | Shape | Letter |
|---|---|---|---|
| Right place | a deep ink blue (`#233A7A`) | the tile stays square (corner 22%) | white |
| Elsewhere | the family's amber | the tile becomes round (corner 50%): "somewhere in the word" | dark ink |
| Absent | the dress's quietest ground, no border | the tile sinks (lower, smaller by 4%) | the quiet ink |

On a dark page (the dark dresses, a dark wallpaper's colours) the right place carries a rim of its own hue, `#9DB0EA`, 1.5 dp on a tile, a key, a badge or a bar, 1 dp on a small glyph (`FeedbackColors.RightPlaceRim`, `rightPlaceRim()`, `markGround`): there the ink blue is nearly as dark as the page and as an absent letter's ground, both square, and the rim keeps it 3:1 from every dark ground (`ContrastTest`); the home-screen card's tiles, which carry no letter, take that tone as their whole fill on a dark ground (§7.8). On a light page, and in the shared picture, there is none (§15, 13 Nov 2026, «Phase 8»).

Square for *here*, round for *somewhere else*: the shape alone says it, in grey, under every colour blindness, and in the share text (§7.6). The two colours are an ink blue and an amber, apart under all three colour blindnesses, tritanopia included, and apart from the genre's well-known green, yellow and grey. Each letter ink is pinned at 4.5:1 on its ground by `ContrastTest` (`FeedbackColors`, `markStyle`). Chosen by the owner on a board of three (§15, 12 Nov 2026, «Phase 3: the game screen»): the berry of the first proposal gave way to the ink, the safest pair. On the keyboard each key takes its letter's mark: the colour, and a small square or dot in its corner for the shape; an absent letter's key sinks into the page.

### 7.3 The grid and the keyboard

- Under the grid, while a game is played, the key of the marks: each mark's tile in small with its words ("Right place", "Elsewhere", "Not in the word"), quiet, wrapping at a large text size (the owner, §15, 12 Nov 2026, «Open 10, Open 22 and VISION Q2 answered»). The row being typed frames its next empty tile as a typed tile's, where the next letter goes. A game in Hard says so above its title ("English · #20 · Hard").
- The grid: the word's length across, the attempts down, the tiles as large as the column allows (56 dp on a phone, never under 44), centred; a hint's row drawn where the spent attempt was, the first hint in the last row and the next above it, so a hint never moves: the letter as a right-place tile in its position (the row's other tiles faint), the translation and the definition as a band the grid's width with the hint's icon.
- The hints (§4.5), in a game whose language is not the interface's: a light bulb in the top bar opens them **in the keyboard's place**, the three with what each gives, where each stands (one attempt, taken, not for this word, not on the last attempt, every place found) and the cost said once above them ("Each costs an attempt: a row of the grid is spent."). A touch takes one and brings the keyboard back: the touch that opened the panel is the first of two, so no hint is taken by a slip. The definition hint shows the meaning alone, never the translation it was read through.
- The keyboard: QWERTY in the three languages, with Ñ beside L in Spanish; Enter and Delete on the bottom row; every key at least 48 dp tall and a full row's share wide; each key in its letter's best mark, by colour and a small mark of its shape. A hardware keyboard types too. The phone's own keyboard is never used: the game's keys are its surface.
- Refusals are said in one line above the keyboard ("Not in the list", "The second letter must be A"), never a toast, and the row shakes.

### 7.4 Motion (VISION §12)

Every moment has its movement, every movement collapses to a fade under reduced motion (the system's setting, or the in-app switch), and no animation gates information.

| Moment | Movement |
|---|---|
| A letter typed | the tile pops (1.08 and back) with the game's spring |
| A row revealed | tile by tile, 70 ms apart, the mark's colour fills from the tile's centre while its corner moves to its shape; never the genre's flip |
| A word refused | the row shakes sideways on a spring, the line above the keyboard says why |
| A word found | the row's tiles lift one by one in a wave and settle, and the line the name stands for arrives: «That's the word.», «Ecco la parola.», «Esa es la palabra.» (VISION §2), in the interface's language; the end card rises |
| A milestone | its sentence arrives on the end card with a soft light across it, once |
| A hint taken | its row arrives on the game's spring where the attempt was spent (the letter revealed as a row's tile is) |
| The start page | the sample word's tiles arrive one by one (Phase 0) |

### 7.5 Haptics and sound

- **Haptics** through the view's constants (`KEYBOARD_TAP` on a key, `SEGMENT_TICK` per revealed tile, `REJECT` on a refusal, `CONFIRM` on a win), so the phone's own touch-feedback setting is followed and no `VIBRATE` is needed; the in-app switch (VISION §12) turns them all off.
- **Sound**: seven short sounds written by `tools/make_sounds.py` from code, the standard library only, the same bytes at every run (`--check`; no third-party audio, no licence to carry), 22,050 Hz 16-bit mono WAV in `:core:designsystem`'s `res/raw` (about 200 KB): a key (a muted wooden tick), a revealed tile (a marimba's note a mark, the right place highest, elsewhere a fifth under, absent a low muted note, so a row plays its result as a phrase), a refusal (two low notes falling), a win (the arpeggio, on a bell), a milestone (a shimmer of bells). Played by `SoundPool` (`GameSounds`, the game's usage) while the game page is started, released when it stops; silent when the phone is on silent or vibrate, read at each sound; the in-app switch turns them off, on by default (the owner, §15, Open 13).

### 7.6 Sharing a result (VISION §11)

Without the word, in the app's own format, from a sheet that shows the picture as it will be sent: a **text** for any messaging app ("That's The Word · #123 · Italian · 4/6", Hard and hints said), with a row of symbols per guess that keep the shapes (🟦 right place, in the right place's ink, 🟠 elsewhere, ▫️ absent: the owner, §15, 12 Nov 2026, «Open 21 and VISION Q1 answered»; never the genre's coloured squares), and an **image** card (the grid's shapes and colours, the date, the language, no letter), shared through a `FileProvider`, which needs no permission. The picture (`ResultPicture`, 1080 × 1350) is drawn on the Paper dress's light ground whatever the player wears (`PictureColors`), the name in its tracked capitals over a short berry rule, the language with the daily's number (or free play), the date, the full grid (the rows not played as empty frames, a row spent on a hint as a quiet band at the foot, as the game draws it), the score and Hard and the hints; written to the cache's `shared/` only, the one folder the provider serves.

### 7.7 Accessibility (VISION §12)

TalkBack reads a row as one sentence ("Row 2: C, elsewhere; A, right place; …"), a key with its letter and mark, the reveal's result once it ends (a polite live region), and every refusal. The row being typed says where the player stands and reads back what is typed, as a text field does (a polite live region: "Row 3 of 6: type a word", "Row 3 of 6, typing: C A"). Every page has a heading on its first screen, for TalkBack's headings navigation. Text at twice its size: the pages scroll, the tiles keep their drawing (their letters are sized by the tile). An open foldable shows a centred column. Every screen's tests run `assertAccessible()` and `walkPage()` (`:core:testing`).

### 7.8 The home-screen card (Phase 7b; the owner, §15, Open 15)

**«Today's word»**, one card on the family's card (`docs/adr/0004-home-screen-card.md`): the launcher's corner, the family's insets (14 dp; 6 dp top and bottom on a row; 8 dp on one cell), its grounds (light, dark, as the phone, one of the family's seven colours, clay by default since 17 Dec 2026), its finish (flat by default, or Glow, Glass, Aurora, the family's: a light computed from the ground's own colour that keeps every ink legible, ADR 0004 decision 8), its opacity and its ink rule (`widgetInk`: the card is its own ground from half opacity, the wallpaper's hint below it), the family's type steps (`WidgetType`). It says today's word in each language, drawn as the start page draws it, in tiles without letters: found, five squares in the right place's ink blue, on a dark ground in its light tone `#9DB0EA` (`CardPalette.found`: there the ink blue is as dark as the card, and the card's tiles carry no letter for it to hold); missed, five sunk tiles; under way, the elsewhere's amber circle leading empty frames; waiting, five empty frames. Then the game language's streak, in words ("6 days in a row in Italian"). The shapes say it with the colours, and every row says it again in words; TalkBack reads a row as one sentence ("Italian: found in 4 attempts").

- **The forms** (`CardFit`, `:core:domain`, pinned by `CardFitTest` at the family's reference grants; one cell 85 dp; rows 85, 189, 293; two, three, four cells 159, 250, 340): **tall** (two rows and up), the eyebrow ("TODAY'S WORD · #13", or "#13" where narrow), the date, a row per language (its name, its five tiles, its status), the streak's line; each part given up, where it does not fit, in the order the card can best spare it (the date, the status, the name for its code, the streak's line), and last the five tiles for the day's one; **a row** (one row high), a column per language (its name or code over its tiles over its status) and the streak's own column (the figure, "in a row") where it fits; **one cell**, the three codes, each with the day's one tile (the calendar's glyph), or at a large text size the game language's alone. A tile is never larger than 28 dp nor smaller than 9 dp (a glyph than 8). Nothing is cut: `WidgetFitTest` lays every form out 5% wider than measured, in the three languages and at larger text sizes; the arithmetic reads the text size off Android's own (non-linear) scaling.
- **Touches**: a language's row opens its word of today (`TodayDoor`, the door the shortcuts and the reminder use); the rest of the card, the game. Before the first run is done, the request waits for its end, as a shortcut's does.
- **Pushed, never polled** (§9): after every game that changes what the card shows (`WidgetUpdater`, from the games' and the settings' flows, once the write is committed; a guess that leaves the day as it stood redraws nothing), at midnight (one `AlarmManager.set(RTC)`, inexact and non-wakeup, a second past the next local midnight, armed after every render while a card is placed, disarmed with the last card), on the exempt broadcasts (the clock, the zone, the language, the game updated) and when the interface's language changes under a running game. Whatever asked stays until the card is drawn (`WidgetRefresh`). A card that cannot read the games says so, never Glance's spinner; a card that cannot be drawn says so in the game's words (`WidgetFailure`).
- **Its settings page** (the launcher's long press, and on placing it; optional): the real card, composed by Glance and inflated as a launcher does, at the size it has and the reference sizes; what it stands on, the colour (seven, in balanced rows where one does not hold them), the opacity; the finish, four tiles of the card's own ground so finished; **its languages**, a box each, the three ticked for a new card and one at least (`WidgetLook.languages`, `TodayWords.on`: the rows chosen in the game's order, led by the game language when it is among them, else by the first of them, whose streak the card says; `CardFit` lays out one to three, the room of the others going to the tiles); what it says, two switches, both on for a new card: **the streak** (its line on a tall card, its column on a row) and **the date** (a tall card's second line), each taking its part away where off and never forcing it in where the grant has no room (`CardSpec.showStreak`, `showDate`), its room going to the tiles; every choice saved and redrawn as made by the process, not the page (`SettingsWork`), and the card redrawn once more as the page closes; «Reset this card», outlined in the error colour, over «Done». In the player's appearance (ADR 0004, decisions 6 and 9).
- **The pin request**: Settings' «Home screen» row adds it where the launcher takes the request, says so once it is there, and says how to add it from the launcher's widgets where it does not.
- **The picker's preview**: from Android 15 the real card, drawn from a sample day (`WidgetSamples`), published once per version; below it, a static layout of the default card.


### 7.9 The notebook card (the owner, §15, Open 34)

**«A word from your notebook»** / «Una parola dal quaderno» / «Una palabra del cuaderno», the second card, on the same card as «Today's word» (its grounds, colours, finishes, opacity, ink rule, type steps, refresh and settings page; `docs/adr/0004-home-screen-card.md`, decision 10). Each day one word met in a language, the game language's unless the card names one in its settings, and what it means in the player's own, as the notebook says it.

- **Which word** (`NotebookPick`, `:core:domain`): a word of that language **met before today** (a word of today only while the notebook holds nothing older), **not due for review** (its answer is the review's), **with something to say** (a translation or a meaning); drawn by the date, the same all day: in turns while the words stay the same, every word once before any comes back; and never the same word two days running, also as new words come in (yesterday's word worked out again from the notebook, a week back, never stored). In the player's own language nothing is due, and the meaning is the definition alone.
- **What it says**, rank by rank: the word (Bold, 22 sp, a step down where the card is short), its translations (16 sp, or 13), its meaning with its lemma first where the word is a form («cantare: …»), the eyebrow («FROM YOUR NOTEBOOK · ITALIAN»), the words to review today. Every part measured at the card's width as a `TextView` lays it out, its real height summed (`NotebookFit`); a part that does not fit whole is left out, in the order the card can best spare it (the eyebrow and the review line first, the word last), never cut.
- **Touches**: the card opens the notebook on the word, its language shown and the word searched for, once (`NotebookDoor.word`, `NotebookRoute`); the review line opens that language's review (`NotebookDoor.review`; with none due any longer, the notebook on that language).
- **With nothing to show** (`NotebookMessage`): an empty notebook says so («Your notebook is still empty», and where its words come from); a notebook whose words are all due says so too, with how many, and a touch opens the review; with the day's reviews done and the rest held back by the day's limit, «Today's review is done» and how many come back tomorrow (`Review.heldBack`), never «0 words to review»; with words that have nothing to say in the player's language and none to review, «No word to show today».
- **Pushed, never polled**, as «Today's word»: after a change of the games, the notebook or the game language (`WidgetUpdater`), at midnight (the same alarm, disarmed only with the last card of either kind), on the exempt broadcasts.
- From two cells wide (`minResizeWidth` 110 dp); placed at four by two. Its picker preview: from Android 15 the real card from a sample word in another language than the interface's; below it, a static layout.


### 7.10 The guide (the owner, §15, 16 Dec 2026)

**«The guide»** / «La guida» / «La guía» (`:feature:guide`): every part of the game in the order a player meets it, reached from a card first in Settings (the family's door, for the day the question comes) and from the guided first game's end card («Read the guide», quiet, under «Start playing», in that game's place: Back lands where the game was opened from), above how to play (Open 17), which stays as the quick reminder with the guided game again. The family's two rules hold it: it never teaches a control (it says what a part is for, never which button to press) and it never justifies an absence (it says what the game does).

- **Its chapters**: a word in six attempts (the marks one by one, a letter twice, only words, the keyboard, Hard); today's word (its day, the calendar, practice, the streak); free play (the levels, a word left); playing in another language (the three hints with their drawings, what a hint costs, the end card); the notebook and Review; the other ways to play (Translate, Bridge, Ladder, Several grids); progress and the milestones; sharing a result; the home-screen cards; your data.
- **Its examples are the game's own** (`GuideSamples`): the tiles (`GameTile`), the keys (`GameKey`, read on a touch), Several grids' key (`GridsKey`), on real words of the interface's language (*plant*, *train*, *paper*, *panel*; *piano*, *vasto*, *poppa*, *pizza*; *campo*, *marco*, *casco*, *capaz*), marked by the engine (`Feedback.marks`), never by hand; the shared text built from the domain's symbols (`ShareText`). Each is captioned as an example, so none reads as the player's game. `GuideSamplesTest` reads the words against the files: each accepted, the words to find solutions, the Ladder's next word one the Ladder could draw (`LadderPlay.fits`), the first try showing the three marks, the try with a letter twice one copy in place and one sunk, its caption naming that letter.
- One page, a heading a chapter for TalkBack, a row read as one sentence; walked whole in the three languages, dark, at twice the text size and on an open foldable (`GuideScreenTest`).

---

## 8. Notifications and system surfaces

- **The daily reminder** (the owner, §15, Open 15; Phase 7): off until the player turns it on in Settings, which asks for the notification permission then and only then. One quiet notification at the player's hour (20:00 until they choose another), only if today's word in the game language is not finished yet, gone at midnight (`setTimeoutAfter`), gone when the app is opened; a touch opens today's word. One inexact alarm a day (`setAndAllowWhileIdle`, no exact-alarm permission), armed again after a boot, an update, a change of the clock or the zone, and of the notifications' state; no alarm at all while it is off or its notification could not show. `:core:reminder`, the family's evening reminder carried over; its channel is `reminder`, its status-bar icon the mark's tiles in one ink.
- **A home-screen card** (the owner, the same answer; Phase 7b): today's word per language and the streak, on the family's card (§7.8).
- **Launcher shortcuts** (no permission): "Today's word" per game language, opening the daily directly, the game language first (Phase 4). Published by code (`TodayShortcuts`), not declared in XML: a static shortcut names its package, and the debug build's is another (`.debug`), as the family's.
- **Predictive back** everywhere (`enableOnBackInvokedCallback`), edge to edge.

---

## 9. Battery rules (non-negotiable)

1. No service of any kind, no polling, no wakelocks, no periodic work, no exact alarms.
2. Nothing runs while the app is not on screen. The change of day is noticed by a ticker in a visible page's lifecycle (the start page, the calendar), never by an alarm.
3. Sounds are loaded while the game page is visible and released when it is not.
4. The words are mapped from the APK, never copied or decompressed into storage at the first launch.
5. The daily reminder (§8): one inexact alarm a day, only while it is on and its notification can show, as the family's.
6. The home-screen card (§7.8): pushed, never polled; one inexact, non-wakeup alarm at midnight, only while a card is placed. Glance draws it on the WorkManager it brings (its jobs and their wake lock are the library's, held while a card is drawn); the game's own code starts no service and holds no wake lock.

---

## 10. Permissions and manifest

| Permission / element | Type | Why |
|---|---|---|
| (none of the game's own) | | |
| `POST_NOTIFICATIONS`, `RECEIVE_BOOT_COMPLETED` | Runtime / normal | The daily reminder (§8, `:core:reminder`): the permission asked only when the player turns it on; the boot broadcast to arm its alarm again |
| `WAKE_LOCK`, `FOREGROUND_SERVICE`, `ACCESS_NETWORK_STATE`, `RECEIVE_BOOT_COMPLETED` | Normal, WorkManager's | Brought by Glance's WorkManager with the home-screen card (§7.8), as in the family's cards: held by its jobs while a card is drawn; `ACCESS_NETWORK_STATE` lets nothing leave the phone (there is no `INTERNET`) |
| `android:allowBackup="true"` + `dataExtractionRules` | Manifest | The database and the settings file only (§5) |
| `android:appCategory="game"` | Manifest | The system's game features (game mode, the launcher's grouping) |

**Forbidden:** `INTERNET`, `ACCESS_*LOCATION`, `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`, `SCHEDULE_EXACT_ALARM`, `USE_EXACT_ALARM`, `com.google.android.gms.permission.AD_ID`, `ACCESS_ADSERVICES_*`, `CAMERA`, `RECORD_AUDIO`, `READ_SMS`, `RECEIVE_SMS`, `SEND_SMS`, `READ_CONTACTS`, `WRITE_CONTACTS`, `GET_ACCOUNTS`, `READ_CALENDAR`, `WRITE_CALENDAR`, `READ_PHONE_STATE`, `READ_EXTERNAL_STORAGE`, `WRITE_EXTERNAL_STORAGE`, `MANAGE_EXTERNAL_STORAGE`, `READ_MEDIA_*`, `QUERY_ALL_PACKAGES`, `ACTIVITY_RECOGNITION`, `HIGH_SAMPLING_RATE_SENSORS`, `BODY_SENSORS*`.

The backup file goes through the Storage Access Framework (`ACTION_CREATE_DOCUMENT`, `ACTION_OPEN_DOCUMENT`), which needs no storage permission; sharing goes through the share sheet and a `FileProvider`; haptics through the view's constants, which need no `VIBRATE`.

`checkForbiddenPermissions` (build-logic, `ForbiddenPermissionPatterns`) checks every variant's merged manifest, is wired to `check`, and runs in CI and in the release workflow. A library that adds one is removed or patched with `tools:node="remove"`.

---

## 11. Delivery phases

Each phase ends with a merged PR, green CI and its acceptance criteria met. Phases 3 to 7b need **a look on a physical device**: the motion at the phone's refresh rate, the haptics, the sounds, TalkBack, a backup restored on a clean install.

**How to run a step** (the family's): one step is one session. Read CLAUDE.md, the step and the files it names; build it with its tests (the domain's first, for anything that decides a mark, a word, a date or a streak); run `spotlessApply`, `test`, `:app:lintDebug` and `:app:checkForbiddenPermissions`; look at the screenshots the step changes (`build/screenshots`); tick the step, record its decisions in §15, and add its line to `CHANGELOG.md`'s Unreleased section in the player's words. A step that changes a decision already recorded says so, and the owner confirms it before anything is built.

Phases 0, 1 and 2 are closed: their steps and acceptance are archived in `docs/planning/01-2026-11-12-to-13.md` (§15, 14 Nov 2026).

### Phase 1b — The words again (the owner, §15, 14 Nov 2026)

- [x] No list of words to avoid, anywhere: the deny lists removed, the editions' labels read in every edition (`tools/words/pipeline/register.py`), a word they keep out counted in the report and never named (14 Nov 2026)
- [x] A refused guess: a word that is first or mostly coarse, or first derogatory in every edition, is not in the game at all, with its forms (14 Nov 2026: 54 Italian, 391 English, 176 Spanish five-letter forms)
- [x] Every solution with a whole meaning of 100 characters at most, never cut, in the three languages, of its first sense or the sense its translation names (14 Nov 2026: 717 Italian, 1,355 English, 1,068 Spanish solutions)
- [x] Every length from 3 to 8 built with the same rules and measured in the report (14 Nov 2026), and shipped in the app, one glossary for them all (the owner, 14 Nov 2026, «Every length in the app»)
- [x] The daily schedules written anew, once, before 1.0 (14 Nov 2026)
- [x] The rules reviewed against the sources, at the owner's request: what is refused, the kinds, the frequencies, the meanings, the schedule's contract (15 Dec 2026, «The words' rules reviewed», ADR 0006: 738 Italian, 1,468 English, 1,086 Spanish five-letter solutions; 54, 422 and 185 five-letter forms refused)
- [x] No word of sex is a word to find, read in the meaning's own words where no label says it; the slang of a word's later sense kept off the cards (15 Dec 2026, «The open questions closed»: 736 Italian, 1,462 English, 1,082 Spanish five-letter solutions)
- [x] **The owner's go** on the new samples (`docs/words/samples/`) and on the daily pool's size (Open 23, 24), and on what the review leaves open (Open 29, 30): given on 15 Dec 2026 by leaving Open 23 to 26, 29 and 30 to the review's advice («The open questions closed»)

**Acceptance:**
- [x] A search of the repository finds no word the labels refuse, in the files the app ships, the report and the lists (14 Nov 2026: checked against every refused word of the three languages)
- [x] A second run of the script writes the same bytes (14 Nov 2026)
- [x] The owner's go (Open 23, 24; 15 Dec 2026).

### Phase 3 — The game screen

- [x] The feedback's colours and shapes drawn on a board (three proposals, light and dark, under the three colour blindnesses and in grey, with the reveal's motion), **chosen by the owner** (B, ink and amber), then `ContrastTest`'s pairs (12 Nov 2026)
- [x] `:core:data`: `ThatsTheWordDatabase` version 1 (§5), the schema exported; `GameRepository` (a game saved after every guess and hint, taken up where it was); `SettingsRepository` (12 Nov 2026)
- [x] The shell (Navigation 3); `:feature:game`: the grid, the keyboard with its marks, the refusals' line, the end card (the solution and its display form, the guesses, share), the hardware keyboard (12 Nov 2026)
- [x] The motion of §7.4, the haptics of §7.5; the reduced motion's fades (12 Nov 2026; the milestone's light is Phase 5's, with the milestones)
- [x] The daily in the game language from a provisional start page (12 Nov 2026)
- [x] UI tests from states, with `assertAccessible()` and `walkPage()` at twice the text size and on an open foldable; TalkBack's sentences; the screenshots looked at (12 Nov 2026)

**Acceptance:**
- [ ] A daily played from start to end, closed in the middle and taken up again. On the JVM (12 Nov 2026: `GameViewModelTest`, through the page's view model, Room and the real words); on a phone, to be looked at.
- [ ] TalkBack reads a revealed row as one sentence; at twice the text size nothing is cut. The sentences and the large-text pages are tested (12 Nov 2026); TalkBack itself, on a phone.
- [ ] The reveal holds the phone's refresh rate on a mid-range device (looked at with the profiler).

### Phase 4 — Start, the daily, the archive and free play

- [x] `:feature:home`: today's word per language (waiting, in progress, solved in n, missed), the quick switch of the game language, the streak, the calendar of the dailies (solved, missed, not played) with the archive's games, free play with its level (12 Nov 2026)
- [x] The Hard option (§4.4), from the start page (12 Nov 2026); from the settings with the settings page, in Phase 7 (since 14 Dec 2026 from Settings alone, the owner's: §15, «Hard's line says where it holds»)
- [x] Practice replays (§4.6); the launcher's shortcuts, published by code (§8) (12 Nov 2026)
- [x] The live change of day while the start page is on screen (`DayTicker`, 12 Nov 2026)

**Acceptance:**
- [x] The calendar of a month with solved, missed, unplayed and archive days reads right in the three languages (12 Nov 2026: `ArchiveMonthTest`, and `HomeScreenTest` reading each day's sentence in English, Italian and Spanish; the screenshots looked at). On a phone, with Phase 3's look.

### Phase 5 — Practising a language: hints, meanings, the notebook

- [x] The hints (§4.5) with their cost drawn (13 Nov 2026: the panel in the keyboard's place, the rows they spend, §7.3)
- [x] The end card's meanings: for the solution and each guess, the meaning, the translation in the interface language, the written form with its accents (VISION §9) (13 Nov 2026: `Lexicon.meaning`)
- [x] `:feature:notebook`: the words met (the solutions, and a guessed word the player adds from the end card: the owner, §15, Open 8), with translation, language and date, solved, missed or with hints, searchable as a small dictionary (13 Nov 2026; from the start page's card)
- [x] Milestones' first list (§4.8) (13 Nov 2026: unlocked in the transaction of the move or the word that reaches them, said once on the end card; the progress page lists them in Phase 6)

**Acceptance:**
- [ ] A foreign daily played with a hint of each kind, its rows drawn and kept, the end explained in the interface's language, the solution in the notebook and a word tried added by hand. On the JVM (13 Nov 2026: `GameViewModelTest`, `NotebookRepositoryTest`, the pages from states in the three languages, at twice the text size and on an open foldable); on a phone, with Phases 3 and 4.

### Phase 6 — Progress and your data

- [x] `:feature:progress`: statistics per language and mode, the distribution, hints and Hard counted apart, the streaks, the milestones (13 Nov 2026: from the start page's streak card; the milestones with how near each is)
- [x] The backup file: `BackupCodec` with its tests (damaged, newer, not a backup, the round trip), export and restore with the confirmation (13 Nov 2026: Your data, `:feature:settings`, from the progress page)
- [ ] Android's backup checked with `bmgr` on a device (a phone's: the allowlist is unchanged since Phase 0)
- [x] Sharing: the text and the image card (§7.6) (13 Nov 2026: a sheet with the picture as it will be sent, and the text)

**Acceptance:**
- [ ] A phone's games, notebook and milestones saved to a file, the app uninstalled, the file brought back on the clean install, every game taken up where it was; `bmgr` the same. On the JVM (13 Nov 2026: `BackupRepositoryTest`, `DataViewModelTest` on real files); on a phone, with Phases 3 to 5's look.

### Phase 7 — First run, settings and sound

- [x] `:feature:onboarding` in the family's frame (no icon): welcome; the game language (the phone's, or another); the level for a foreign language; then **the guided first game** (`:feature:game`'s guided mode: a fixed easy word, each rule said the first time it happens, never a page of instructions: VISION §12) (13 Nov 2026)
- [x] `:feature:settings`: the languages (the interface's through the system's per-app picker), the level, Hard, sound, haptics, motion, appearance (theme, dress, typeface, wallpaper colours, as the family's), your data, about (the privacy statement, "That's The Word sends nothing", the licences and every source's attribution) (13 Nov 2026)
- [x] "How to play" first in Settings (Open 17): three lines and a sample row, and the guided game again (13 Nov 2026)
- [x] The daily reminder (§8, Open 15): `:core:reminder`, its switch and hour in Settings (13 Nov 2026)
- [x] `tools/make_sounds.py` and the sounds of §7.5 (13 Nov 2026)

**Acceptance (a phone's):**
- [ ] The first run on a clean install, the guided game to its end, in a foreign language too; the sounds at the phone's volume, silent in silent mode; the reminder at its hour, quiet on a day already played, after a reboot; the per-app language picker opened and back

### Phase 7b — The home-screen card (the owner, §15, Open 15)

- [x] `:widget`: the family's card (Glance, its corner, insets, grounds, palette and ink rule), today's word in each language (solved, missed, under way, waiting, drawn as the start page's tiles) and the streak; a touch opens today's word; redrawn after every game and at midnight (an inexact, non-wakeup alarm while a card is placed), never on a timer; its gallery test and screenshots (13 Nov 2026: §7.8; its settings page, the pin request in Settings)

**Acceptance (a phone's):**
- [ ] The card placed from the picker and from Settings, at its sizes, beside the sisters' cards; a game found redraws it at once; midnight turns it to the new day with the screen off (`dumpsys alarm`); a row opens its word; TalkBack reads its rows

### Phase 8 — Accessibility, polish and the README's pictures

- [x] The accessibility pass: contrast, labels, targets, twice the text size, foldables (13 Nov 2026: two checks more in every screen's tests, no text cut and a heading on every page; the right place's rim on a dark page; the row being typed read back to TalkBack; the lessons' plurals)
- [x] The Baseline Profile for the start and the game (13 Nov 2026: written by hand, the generator needing a phone; checked against the code by `ProfileRulesTest` and compiled into the release APK)
- [x] README screenshots (`ReadmeScreenshots`, sample games, English) and their table in the README (13 Nov 2026: nine pictures)
- [x] The Spanish and Italian texts read by a native speaker (§15, Open 16): read by the owner (13 Nov 2026)

**Acceptance (a phone's):**
- [ ] The whole game with TalkBack: the first run, a daily to its end with a refusal and a hint, the start page, the calendar, Settings
- [ ] Start-up measured on a clean install, with the profile and without it (`adb shell am start -W`, `TotalTime`; `adb shell cmd package compile -f -m verify` for the run without it)
- [ ] The rim seen on a dark page, on the phone's own dark theme and with the wallpaper's colours

### Phase 9 — Release on GitHub (v1.0.0)

- [ ] The name checked in the stores and the trademark registers (VISION Q1)
- [x] The epoch fixed (§4.6) and the schedules checked against it (12 Nov 2026: 1 November 2026, the owner's; the schedules' 3,654 entries reach to 1 November 2036)
- [ ] `CHANGELOG.md`'s 1.0.0 section; `thatstheword.versionName=1.0.0`; tag `v1.0.0`
- [ ] The README's download link and the release key's fingerprint
- [ ] The sister apps' READMEs name the game in "The family"
- [ ] The log archived, as How it is made says

### Phase 10 — Version 1.1, the language modes (VISION §8; the owner, §15, 14 Dec 2026)

Built before the 1.0.0 release, which waits (Phase 9), in the owner's order: Translate, Review, Bridge, one step at a time. The three are a foreign language's practice (VISION §5, §9): each is offered only where the game language is not the interface's, and none has a daily of its own (the owner: free play only). Their names on screen are VISION Q2's proposal (§15, 12 Nov 2026): Translate / Traduci / Traduce, Review / Ripasso / Repaso, Bridge / Ponte / Puente.

**10a — Translate** (the owner: free play only)
- [x] The domain: `GameMode.Translate(level)`, four attempts (VISION §8, «about 4»), five letters (variable length is 1.2's), no hints (the word shown is the hint already), no Hard (VISION §8 gives Hard to the daily and free play); the draw (`TranslatePlay`), free play's rules over the level's words that have a translation into the interface language, none of which is the word itself (*radio*, *piano*: shown, they would be the answer); counted as a mode of its own in the statistics; the share text names it; the backup file's version 2 (a mode a 1.0 reader would misread) (14 Dec 2026)
- [x] The game page: the word to translate, in the interface language the game started in, above the grid; the end card offers another word (14 Dec 2026)
- [x] The start page: Translate's card under free play's, only when the game language is not the interface's, at free play's level; a word under way taken up, one a language (four attempts are short: no word left for another, unlike free play's) (14 Dec 2026)
- [x] The progress page: Translate's statistics apart, once one is played (14 Dec 2026)

**10b — Review** (the owner: played as Translate)
- [x] The notebook's columns for it (a Room migration with its test, the first schema's upgrade tested: §5) (14 Dec 2026)
- [x] The intervals: 1, 3, 7, 14, 30, 60 and 120 days; a word missed starts again from 1 (14 Dec 2026)
- [x] A word due played as Translate: its meaning in the interface language, and its translation where there is one, above a grid of four attempts (14 Dec 2026)
- [x] The start page says how many words are due today; no alarm, no notification of its own (§9) (14 Dec 2026)
- [x] Open 27 answered before it is built (14 Dec 2026)

**10c — Bridge** (the owner: the grids at the player's choice)
- [x] The concepts: a file written by `tools/words/` (one meaning in two or three languages, each word a solution of its language from 3 to 8 letters, each the others' translation), measured in the words' report before anything is drawn (14 Dec 2026: found in the files the app ships instead, the owner's choice, §15, «Phase 10c»; measured in §4.12, the words' report counts them at its next rebuild)
- [x] The game: one grid a language, the player's languages, two or three (Open 7); played in any order, each with its six attempts and its language's keyboard (Spanish's Ñ); a word found is shown above the other grids; free play only (14 Dec 2026)
- [x] Open 28 answered before it is built (14 Dec 2026)

**Acceptance (a phone's):** each mode played to its end in each of the three interface languages, with TalkBack once; the start page's cards seen with the game language the same as the interface's (none of them drawn) and different.

### Phase 11 — Version 1.2: the Ladder (VISION §8; the owner, §15, 15 Dec 2026)

Built before the 1.0.0 release, as Phase 10 was; the first of 1.2's variants, the others after it. A series of words with one pool of attempts for all of them, each solution the first row of the next word (VISION §8). Its details are Open 31's, the proposals the owner took (§15, 15 Dec 2026, «Phase 11: the Ladder»); built on 15 Dec 2026, §4.13.

- [x] Open 31 answered before it is built
- [x] The domain: `GameMode.Ladder(level)`; a rung is a game whose setup carries the row given (`given`, the last rung's solution, costing no attempt, its marks computed as any guess's and kept by the hints and the refusals); its attempts are the pool left; the draw of the next word (`LadderPlay`), free play's rules over the language's past rungs; a ladder's result (rungs climbed, attempts used); every new case named in a test (§4.9)
- [x] The data: `games.ladder` (a rung's ladder: its first rung's id), the database's version 4 with its tested migration; the backup file's check of a ladder (its rungs in order, each given the last one's solution, each with the pool the last one left, one ladder under way a language)
- [x] The game page: the row given drawn apart and read as given, the pool left in sight, the rungs climbed, the found word climbing into the next grid (§7.4); a rung's grid of six rows, scrolling when a word needs more; the end card of a rung and of the ladder
- [x] The start page: the Ladder's card under free play's, in every game language, at free play's level; a ladder under way taken up, or left for a new one
- [x] The progress page, the notebook, the share text and picture, the first ladder's line said once
- [ ] The pool and the rungs tuned by playing on a phone (Open 31: five rungs, eighteen attempts, from a simulation)

**Acceptance (a phone's):** ladders played to their top and lost, in the three interface languages and in a foreign game language with its hints, once with TalkBack; the pool's size felt, and changed if it is wrong.

### Phase 12 — Version 1.2: Several grids (VISION §8; the owner, §15, 15 Dec 2026)

Built before the 1.0.0 release, as Phases 10 and 11 were; 1.2's second variant. Two or four words found in parallel with the same attempts: every word typed is played in every grid not yet found (VISION §8). Its details are Open 32's, the proposals the owner took (§15, 15 Dec 2026, «Phase 12: Several grids»); built on 15 Dec 2026, §4.14.

- [x] Open 32 answered before it is built
- [x] The domain: `GameMode.Grids(count, level)`; each grid a game of its own, the guesses the same in every grid still open; the attempts (two grids, seven; four, nine); the draw of the words (free play's rules over the language's past grids); a set's result (grids found, attempts used); every new case named in a test (§4.9)
- [x] The data: `games.grids` (a grid's set: its first grid's id), the database's version 5 with its tested migration; the backup file's check of a set (its grids of one kind and one level, the same guesses in each until it is found, one set under way a language)
- [x] The game page: two grids side by side, four in two pairs, the tiles as large as the page allows; a grid found closed and quiet; the keyboard's keys marking each grid in its own corner, by shape; the end card of the set
- [x] The start page: the card of Several grids under the Ladder's, two or four chosen there, at free play's level; a set under way taken up, or left for a new one
- [x] The progress page (two grids and four counted apart), the notebook, the share text and picture, the first line said once
- [ ] The attempts tuned by playing on a phone (Open 32: seven and nine, from a simulation)

**Acceptance (a phone's):** two and four grids played to their end, found and not, in the three interface languages, once with TalkBack; the keys' corners read at a glance; the attempts felt, and changed if wrong.

### Version 1.2 and later — the other variants (VISION §8)

Variable length, the lying row: their attempts tuned by playing prototypes.

### Google Play and F-Droid (optional, later)

As the family's: the same key, the store listing, the data safety form ("no data collected, no data shared"). F-Droid builds from source: the words' files are committed outputs of the script, and the script is in the repository.

---

## 12. Testing strategy

- **Pure Kotlin first.** The folding, the feedback, `Game`, Hard, hints, the daily's number and word, free play's draw, streaks, statistics, milestones, the share text, the words' decoder and `BackupCodec` are tested on the JVM with fixed dates, zones and words, every §4.9 case named in a test.
- **The words' script** has its own Python tests (folding, the expansion, the filters, the append-only schedule), and a second run must write the same bytes.
- **Room under Robolectric.** The repositories on an in-memory database: a game saved and taken up, the unique daily, the cascade. Every migration with `MigrationTestHelper`, and an upgrade test from the first release's schema.
- **Screens from states.** Compose UI tests draw a screen from a state, never from a database, with `assertAccessible()` and `walkPage()` (`:core:testing`), at twice the text size and on an open foldable, in the three languages where words differ in length; their screenshots land in each module's `build/screenshots` and are looked at. `assertAccessible()` checks a finger's targets, every control's label and, from Phase 8, that no text is cut by the room it was given (a text that ends in an ellipsis says so by its `maxLines`); `walkPage()` also wants a heading on the page's first screen. The checks have their own tests (`AccessibilityChecksTest`).
- **On a device**, for what only a device can say: the motion at the phone's refresh rate, the haptics, the sounds and silent mode, TalkBack through a whole game, a backup restored on a clean install.

---

## 13. Working with Claude Code

`CLAUDE.md` holds the operating rules (commands, modules, invariants, design, signing). The workflow, as in the family:

- Work one phase at a time, from its section in §11.
- Write the domain test first for anything that decides a mark, a word, a date or a streak.
- Tick the boxes as work lands; record every decision and deviation, with its reason, in §15, as a `###` section at the end of its log (and as an ADR in `docs/adr/` when it is architectural). The closed periods of the log are archived, frozen, in `docs/planning/` (How it is made, at the top).
- Run `spotlessApply`, `test`, `:app:lintDebug` and `:app:checkForbiddenPermissions` before pushing.

---

## 14. Risks and mitigations

| Risk | Mitigation |
|---|---|
| Meanings and translations too thin in some language pairs | Phase 1 first, a gate: coverage measured per pair, a person reads samples, the owner decides; the meaning through the translation (§6.4); no translation shown when it is unreliable |
| A source's licence unfit to ship | Checked on the exact release in Phase 1; alternatives named (§6.1) |
| An offensive or obscure word as a daily | Lemmas only; the editions' labels in every edition, any harsh sense keeping a word out (no list of words kept anywhere: §6.2); a whole definition in three languages required; the daily from Base and Intermediate only |
| A daily that changes after release | The schedule append-only, the script refuses to rewrite it, a test |
| Spoilers in a public repository | The schedule not in plain text; accepted beyond that |
| The genre's trademark and look (VISION §13) | Its name never written outside VISION §13; the game's own palette, shapes, reveal and share symbols (§7) |
| The APK too large | Five letters only in 1.0; packed files, measured in Phase 1 |
| A game lost to a crash or a restart | Saved after every guess and hint |
| Jank in the reveal | Springs on the GPU's layer, no allocation per frame; the Baseline Profile; looked at on a device |
| Spanish or Italian that reads translated | A native speaker's read before 1.0 (§15, Open); VISION §2's rule: the same rhythm, not the same words |
| An unfair refusal of a real word | The accepted set as wide as the sources allow; 200 common words per language that must pass |

---

## 15. Decisions log and open questions

### Open

What is still to decide or to do, in one place, besides the steps of the phases in §11 (which keep their boxes there): a box opens here, with the reference to the log entry it comes from, and closes here, with the one that closes it. A new question is written here and asked before it is built. The owner answered 1 to 9, 11, 12 and 13 on 12 Nov 2026, and 14 to 17 on 13 Nov 2026, 27 and 28 on 14 Dec 2026; 23 to 26, 29 and 30 were closed on 15 Dec 2026, the owner leaving them to the review's advice, and 31 and 32 the same day, the owner taking their proposals; 33, 34 and 35 on 16 Dec 2026. Nothing is open.

From this review (§15, 12 Nov 2026, «The repository, the vision's review and this plan»), each with a proposal:

- [x] **1. The name, the repository, the package.** Closed by the owner's answer (§15, 12 Nov 2026, «The owner's answers»): *That's The Word*, the owner's latest vision; the repository `thats-the-word`, as VISION §2 names it; the package `com.callbackdev.thatstheword`.
- [x] **2. The documents' language.** English, as the family's (the same entry): VISION.md translated, the owner's Italian original in the history (`0d7cacf`).
- [x] **3. Material 3 Expressive.** Stable Material 3, as the sisters' (the same entry): 1.4 now, with the game's own springs and shapes (§7.4).
- [x] **4. The app's colour and its mark.** Closed by the owner's choice (§15, 12 Nov 2026, «The mark»): the letter blocks, WO / RD, the D amber and just set down, on berry.
- [x] **5. The feedback's colours and shapes** (§7.2). The proposal accepted, with the owner's condition that every solution be a premium app's (the same entry): drawn on a board in Phase 3, with its motion, before it is built.
- [x] **6. Italian's keyboard and its foreign letters.** Proposed: the keyboard has all 26 letters (*taxi*, *jeans*, *yacht* are words a player types); the solutions keep to the Italian alphabet's 21. Closed by the owner (§15, 12 Nov 2026, «Open 6 answered»): the proposal confirmed.
- [x] **7. Bridge needs several lengths before 1.2.** VISION puts Bridge in 1.1 and variable length in 1.2 because each length costs its lists, but *gatto / cat / gato* already has three lengths. Proposed: the accepted sets of every length come with 1.1 (they are cheap: filtered expansions); what 1.2 adds per length is the solutions, their levels and meanings. And Bridge plays the player's chosen languages, two or three, not always all three: a learner of one foreign language should not need the third. Closed by the owner (§15, 12 Nov 2026, «Open 7 answered; longer words' slots»): the proposal confirmed.
- [x] **8. What the notebook gathers.** "The words met" could mean every guess: six a game, mostly words the player knows. Proposed: the solutions by themselves; a guessed word by a touch on the end card ("Add to the notebook"). Closed by the owner (§15, 12 Nov 2026, «Phase 2: the game engine»): the proposal confirmed.
- [x] **9. A day played twice.** Proposed: a day's result is its first finished game; a finished day can be played again as practice, not counted (§4.6); a daily belongs to the date it was started on. Closed by the owner (the same entry): the proposal confirmed.
- [x] **10. The epoch** (daily number 1). Proposed: the day 1.0 is released; until then a provisional epoch for development, fixed in Phase 9. Closed by the owner (§15, 12 Nov 2026, «Open 10, Open 22 and VISION Q2 answered»): 1 November 2026, fixed now.
- [x] **11. Hints' details** (§4.5): each kind once a game; the cost drawn as the last row spent; none with one attempt left; the letter is the leftmost not yet found, the same for every player. Proposed as written. Closed by the owner (the same entry): confirmed as written.
- [x] **12. The levels are cumulative** (Base inside Intermediate, …, Complete everything) and each game language has its own. Proposed as written (§4.7). Closed by the owner (the same entry): confirmed as written.
- [x] **13. Sound and haptics' defaults.** Proposed: both on; sound silent whenever the phone is on silent or vibrate; haptics following the phone's own touch-feedback setting; the in-app switches of VISION §12 turn each off. Closed by the owner (§15, 12 Nov 2026, «Phase 3: the game screen»): confirmed as proposed.
- [x] **14. Settings, two additions.** Proposed: Appearance as the family's (theme, dress, typeface, wallpaper colours; VISION speaks of light and dark only), and the interface language through Android's per-app picker, which Settings opens (the family's way), rather than a list of the app's own. Closed by the owner (§15, 13 Nov 2026, «Phase 7: first run, settings and sound»): as proposed.
- [x] **15. A daily reminder and a home-screen card**, not in VISION. Every sister has its cards, and a daily game is the kind of app a quiet reminder serves. Proposed: the reminder in 1.0 (one inexact alarm, silent on a day already played: the family's code), the card in 1.1; or neither. Closed by the owner (the same entry): **both in 1.0**. The reminder is built with Settings in Phase 7; the card has a phase of its own before the release (§11, Phase 7b).
- [x] **16. A native speaker's read** of the Spanish and Italian texts before 1.0 (VISION §2: the same rhythm, not a translation). Who? Closed by the owner (§15, 13 Nov 2026, «Phase 7b: the home-screen card»): the owner read them.
- [x] **17. A rules reference.** VISION wants the rules learned by playing, no instructions page; the family has a guide first in Settings. Proposed: the guided first game only, and in Settings a short "How to play" card (three lines and a sample row) for whoever comes back after a while; no guide. Closed by the owner (the same entry): as proposed.

From VISION §16, still open:

- [x] **VISION Q1: the name's availability** in the stores and the trademark registers, by hand, before 1.0 (Phase 9); a close name exists, «What's The Word» (VISION §16). Also to look at then: how the launchers show a fifteen-character name under the icon (some cut it to «That's The W…»). Closed by the owner (§15, 12 Nov 2026, «Open 21 and VISION Q1 answered»): the name stays *That's The Word*.
- [x] **VISION Q2: the modes' names** in the three interface languages (with the strings of each phase). Closed for 1.0 by the owner (§15, 12 Nov 2026, «Open 10, Open 22 and VISION Q2 answered»): the names as built; 1.1's and 1.2's proposed there, decided when they are built.
- [x] **VISION Q3: the licences** of the Spanish and English sources and of Wiktionary's data. Closed (§15, 12 Nov 2026, «Phase 1: the words»): RLA-ES tri-licensed, used under GPL-3.0-or-later; SCOWL's permissive notice; Wiktionary CC BY-SA 4.0 (and GFDL), used under CC BY-SA 4.0; wordfreq's data CC BY-SA 4.0.
- [x] **VISION Q4: the definitions' quality** in the three interface languages. Closed by the owner's go on the samples (§15, 12 Nov 2026, «Phase 1 closed»).
- [x] **VISION Q5: the app's size**. Closed (the same entry): 3.3 MB of word files for the three languages, uncompressed in the APK.

From Phase 1 (§15, 12 Nov 2026, «Phase 1: the words»):

- [x] **18. The owner's go on the meanings** (VISION Q4): read `docs/words/samples/` (50 words for each of the nine pairs, 35 of them from the daily pool) and say go, or what to change. With it, whether a translation that one table alone gives (marked *single* in the samples; about a third of the shown translations between Italian, Spanish and English's foreign pairs) stays shown, or only translations two sources agree on (the coverage would drop to the "agreed" column of the report). Closed (§15, 12 Nov 2026, «Phase 1 closed»): go, the samples read; the single-table translations stay, as built.
- [x] **19. The deny lists read by a person**: `tools/words/lists/deny_*.txt` (seeded with seven words, no longer written anywhere: §15, 14 Nov 2026, «Phase 1b») and the candidates in `docs/words/review/` (every solution with an offensive or vulgar sense somewhere, and what each filter kept out). A daily is everyone's. Closed (§15, 12 Nov 2026, «Phase 1 closed»): read, the seven words confirmed.
- [x] **20. The daily pool's size.** The dailies draw from Base and Intermediate (Zipf 3.5 and over): 776 Italian words, 1,302 English, 909 Spanish, so a word returns after about 2.1, 3.6 and 2.5 years. Proposed: keep it (a word every two years is not noticed, and a lower bound brings rarer words); or lower Intermediate to 3.2 for about a third more words. Closed (§15, 12 Nov 2026, «Phase 1 closed»): kept, as proposed.

From Phase 3 (§15, 12 Nov 2026, «Phase 3: the game screen»):

- [x] **21. The share text's right-place symbol** (§7.6). It was proposed as 🟪 to match the berry; the right place is now ink blue. Proposed: 🟦, the blue square, beside 🟠 for elsewhere and ▫️ for absent (the shapes still say it: square, round, small). The genre's well-known squares are green and yellow; a high-contrast variant of it uses blue and orange *squares*, which a round 🟠 keeps apart. Or keep 🟪. Closed by the owner (§15, 12 Nov 2026, «Open 21 and VISION Q1 answered»): 🟦, as proposed.

From Phase 4 (§15, 12 Nov 2026, «Phase 4: the start page»):

- [x] **22. Today's word missed ends the streak at once.** §4.8 said the run ends "today or yesterday", written for a today not yet played; it left open a today already missed, which read literally kept the run until midnight (the start page would have said "3 days in a row" under "Not this time"). Proposed, and built so, one line to undo (`Streaks.current`): a miss today ends it at once; the longest streak keeps the run it was. Or keep the run until midnight. Closed by the owner (the same entry): confirmed as built.

From Phase 1b (§15, 14 Nov 2026, «Phase 1b: the words again»):

- [x] **23. The owner's go on the new meanings**: read `docs/words/samples/` (50 words for each of the nine pairs, as in Open 18) and say go, or what to change. What the sources cannot give is visible there: a meaning read through a translation that is itself a second sense (*asino*, «a fool»), a single table's translation that is wrong (*awful*, *infumable*). Closed (§15, 15 Dec 2026, «The open questions closed»): go. The nine samples of the day's last build were read, 450 words. A word's meaning in its own language is right nearly always (three doubtful in 150); through a translation about one in eleven is of another sense than the word's, one in seven towards Spanish, half of them where one table alone gives the translation (marked *single*). No rule tells those from the right ones without taking more right ones with them (in the samples a single-table translation is right three times in four, and a meaning is read through it whether the card shows it or not); newer dumps are where they mend. One thing was set right on reading them: the slang of a word's later sense is no longer among the translations a card shows (§6.4).
- [x] **24. The daily pool's size.** With a whole meaning in the three languages required, the pool (Base and Intermediate) is 435 Italian words, 817 English, 545 Spanish (after the rules' review of 15 Dec 2026; it was 409, 711 and 512, and Open 20 had 776, 1,302 and 909): an Italian word returns after about 1.2 years, an English one after 2.2, a Spanish one after 1.5. Proposed: keep it, and widen it when the sources grow (a rebuild after 1.0 adds to the schedule's end, never changes a day). Or now: draw the dailies from Advanced too (625, 1,254 and 858: about 1.7, 3.4 and 2.4 years), with rarer words; or relax a rule of the meanings (160 characters instead of 100 added 4 to 7% to the pool, measured on a draft of the rules of 14 Nov 2026; the missing translations, not the length, are what keeps most words out). Closed (§15, 15 Dec 2026, «The open questions closed»): kept, Base and Intermediate: 435 Italian, 815 English and 544 Spanish words after the day's rules (about 1.2, 2.2 and 1.5 years). An Advanced word is a rarer one, and a daily is everyone's; the schedule grows at its end with every later build.
- [x] **25. The history of the repository.** The owner asked, if it causes no trouble, to clean the history of the words that were in the deny lists and the review pages (VISION's first commits up to this phase). Not done: rewriting `main` (a forced push) leaves every merged pull request's commits on GitHub, readable from the pull request's page (GitHub keeps `refs/pull/*`, which no push removes), and breaks the commit hashes the documents cite (`0d7cacf`, VISION's Italian original). GitHub's code search reads only the default branch as it stands, so after this phase is merged a search of the repository finds none of those words. Proposed: leave the history. Or, for a history without them anywhere: a new repository from this tree in one commit (the issues and pull requests are lost, the four signing secrets are added again, the release key unchanged), before 1.0 is published. Closed (§15, 15 Dec 2026, «The open questions closed»): the history is left. Rewriting it would not take the words off GitHub and would break the hashes the documents cite; a new repository from one commit stays possible until 1.0 is published, should the owner want them nowhere.

- [x] **26. A homograph whose first sense is plain.** A search of the repository for the old deny lists' words (not written here) still finds some, in their plain senses: as guesses (a Spanish verb that means «to take» in Spain), as words of another language (an Italian word for a spring of water), inside definitions (the Spanish edition's own definitions use that verb), never as a solution and never in their coarse sense. The labels cannot tell them from *leche*, *palla*, *ball* or *colpo*, whose one coarse sense among many they label the same way. Measured: writing nowhere a word with a coarse sense in any edition of any of the three languages would leave out 4,543 words, among them *pesce*, *uccello*, *come*, *duro*, *piccolo*, *prendere* and *dare*, and take the meanings of 233 Italian, 428 English and 371 Spanish solutions. Proposed: keep them as they are (a word in its plain sense is not the coarse word); or a list of their hashes (no word readable in the repository; refused by the owner's 1a). Closed (§15, 15 Dec 2026, «The open questions closed»): kept as they are: typed in their plain sense, never words to find, never shown by the game of its own accord. What the game writes itself was narrowed the same day (§6.4): a translation that only names a word's slang sense is not shown, nor one that its own language's editions open coarse.
- [x] **27. Review's words** (Phase 10b; the owner chose the intervals and the game, 14 Dec 2026). Proposed: every word the notebook holds in a language that is not the interface's comes to review, the first time the day after it was met; a word met again in a game moves on as a review won would; a review won moves the word one interval on, a review missed sends it back to the first; at most 20 words due a day, the longest overdue first; a review is counted in no mode's statistics and no streak (it is study, not a result), and writes nothing in the notebook but its interval. Closed by the owner (§15, 14 Dec 2026, «Phase 10b: Review»): the proposal confirmed.
- [x] **28. Bridge's details** (Phase 10c). Proposed: the concepts from Base and Intermediate in every language played; the lengths 3 to 8, each word its own; a Bridge is won when every grid is solved, and counted as a mode of its own; a word found is shown above the other grids in its language, with its meaning in the interface language once all are over; the player's two or three languages chosen on Bridge's card, the game language and the interface's at first. Closed by the owner (§15, 14 Dec 2026, «Phase 10c: Bridge»): the proposal confirmed.

From the rules' review (§15, 15 Dec 2026, «The words' rules reviewed»):

- [x] **29. What the labels cannot tell.** The rules read labels, and three kinds of word pass or fall with no label to say so (none is written here; the owner has them from the review, outside the repository). (a) A delicate word the editions do not label: the Italian and Spanish editions have no topic finer than anatomy, and the English one files some parts of the body under anatomy alone; such a word is a word to find when its English translation is not labelled either. (b) A coarse word every edition opens with a plain sense, typed as a guess and never a solution (Open 26, unchanged), and a regional vulgar spelling the English edition lists only as a variant of a word that opens plainly. (c) A harmless word refused as a guess because every edition opens it with a derogatory or a hedged sense (a handful: an everyday insult, a place of pilgrimage said of any place), or because its own edition calls its one sense vulgar. Proposed: keep the rules as they are (they err on the side the owner asked for), and when a word is found that should not be there, change the rule that let it through, never a list. Or, for (a): take out of the solutions every word whose meaning names the body, a rule on the definitions' own words. Measured on 15 Dec 2026 and not built: reading «genital», «sexual» and their like in the three meanings takes about forty solutions a language over every length, half of them wrongly (*fiore*, *noce*, *amber*, *bloom*: a plant has organs too), and two to six of the five-letter dailies. Closed (§15, 15 Dec 2026, «The open questions closed»): the rules stay, and a word found where it should not be changes the rule that let it through, never a list. For (a) the owner asked that the words of sex go too (*genitale*, *sessuale*, «e altre parole simili»): a solution's meaning is read in its own words for that topic (§6.2, `register.of_sex`), narrower than the rule measured above (three adjectives a dictionary defines with: of sex, of its organs, of desire; a biologist's sentence set aside). It takes 14 Italian, 16 English and 26 Spanish solutions of every length, which are still typed as guesses. A part of the body that no label marks and no meaning describes so is still a word to find: to name it would be a list.
- [x] **30. The words weighed.** `docs/words/review/` lists, for each language, the solutions that took their translations' frequency (9 Italian, 75 English, 17 Spanish, of every length), and the six English ones SCOWL advanced. Most are right (*corea*, *alice*, *tenia*, *clara*, *felt*, *amazon*, *miller*, *ford*); some are common words whose translations are rarer in the other two languages (*dent*, *swing*, *acre*, *dato*), which play one level later than they should and are lost to no mode. Proposed: keep the threshold at one unit of Zipf. Or one and a half: fewer of both kinds. Closed (§15, 15 Dec 2026, «The open questions closed»): one unit of Zipf, kept. Where it errs a common word plays one level later, and none is lost.

From Phase 11 (§15, 15 Dec 2026, «Version 1.2 begun: the Ladder planned»):

- [x] **31. The Ladder's details** (answered: every proposal taken, §15, 15 Dec 2026, «Phase 11: the Ladder»; the pool and the rungs still to be felt on a phone, §11 Phase 11's last step), every one proposed (the owner asked for a proposal even where VISION leaves it to playing; the numbers are a simulation's, measured on the five-letter files, to be felt on a phone). (a) **Its shape**: five letters (variable length is its own variant); **five words**, the rungs, and **a pool of eighteen attempts** for all of them; the first rung starts empty, every later one with the last rung's solution as its first row, given, **costing no attempt**, drawn apart from the player's rows. (b) **No limit a word**: a rung takes what it needs from the pool; its grid shows six rows and scrolls when a word needs more (a rare case: under one rung in ten for a weaker player). (c) **Its end**: climbed when the fifth word is found, the attempts left said; over when the pool is empty, the rung's word shown and the rungs climbed said (0 to 4); the rungs never reached are never drawn nor written anywhere. (d) **The next word**: free play's level of the game language, free play's rules (§4.7) over the language's past rungs; never the last word, and drawn so that the row given holds at least one letter of it (right place or elsewhere) and at most two in their right place: drawn at random, one row given in eight to five tells nothing (12% Italian, 20% English, 12% Spanish), and three or more in place would leave little to find; the rule keeps 80 to 88% of the pairs, so no level runs short. (e) **Where and for whom**: free play only, no daily (a daily ladder needs a frozen schedule of its own from `tools/words/`, possible later, as the dailies' are); in every game language, the player's own too (a variant, not a language mode); its card under free play's on the start page; one ladder under way a language, taken up, or left for a new one as a free word is (left after a guess: over, counted at the rungs climbed, the rung's word in the notebook as missed). (f) **Hard**: not offered (VISION §8 gives it to the daily and free play). **Hints** in a foreign language: as free play's, each kind once a rung, each costing one attempt of the pool, drawn as a row of the rung's grid, none when one attempt is left. (g) **Counted**: a mode of its own (`ProgressMode.LADDER`): ladders played, climbed to the top, the rungs climbed's distribution (0 to 5), with hints counted apart; no streak; no new milestone (a ladder climbed in a foreign language is a first win there); every rung's word in the notebook when its rung ends, with its result, and back for review. (h) **Shared**, as text and picture, without the words: «That's The Word · Ladder · Italian · 4/5 · 16/18», then the attempts each rung took («3 · 4 · 2 · 5 · X»), the picture the same as five steps. (i) **Its name**: Ladder / Scala / Escalera (proposed on 12 Nov 2026, VISION Q2). (j) **Its first time**: one line under the grid, said once, when a row is first given: the word found is the next one's first row, and costs nothing. (k) **Its motion**: the word found climbs out of its grid and becomes the next one's first row (§7.4), the pool's count turning with it. Or, simpler or harder: a pool of twenty (easier), six rungs and twenty-two; Hard offered; no hints; the row given costing an attempt.

From Phase 0:

- [x] **The release key's fingerprint** (§11 Phase 0): pinned (§15, 12 Nov 2026, «The release key's fingerprint pinned»).
- [x] **The environment's setup script**: `build-tools;36.0.0` added to its `sdkmanager` line, for every repository of the family (§15, 12 Nov 2026, «The owner's answers»).

---

From Phase 12 (§15, 15 Dec 2026, «Version 1.2 goes on: Several grids planned»):

- [x] **32. Several grids' details** (answered: every proposal taken, §15, 15 Dec 2026, «Phase 12: Several grids»; the attempts still to be felt on a phone, §11 Phase 12's last step), every one proposed, those VISION leaves to playing too, as for the Ladder (the numbers are a simulation's, measured on the five-letter files, to be felt on a phone). (a) **Its shape**: five letters; **two grids on seven attempts**, or **four grids on nine**, the player choosing on the card; every word typed is played in every grid not yet found, a refusal said once; a grid found takes no more rows and closes, quiet, with its rows kept. (b) **The words**: free play's level of the game language, a different word a grid, drawn by free play's rules (§4.7) over the language's past grids; nothing else asked of them. (c) **Its end**: won when every grid is found, the attempts left said; over when the attempts run out, the words not found shown, the grids found said («3 of 4»). (d) **On a phone**: two grids side by side, four in two pairs, the tiles as large as the page allows (about 32 dp for two, 28 dp for four on a phone held upright; larger on an open foldable), the page scrolling when the text is large; each grid's row being typed shows the same letters. (e) **The keyboard**: a key marks each grid in its own corner (the first grid top left, the second top right, the third bottom left, the fourth bottom right), the right place a small square, elsewhere a small dot, as the keys mark one grid now; a key sunk only when its letter is in no open grid; TalkBack says each grid's mark («E: right place in the first, elsewhere in the third»). (f) **Where and for whom**: free play only, no daily; in every game language, the player's own too; its card under the Ladder's on the start page, two or four chosen there; one set under way a language, taken up, or left for a new one as a free word is (left after a guess: over, counted as not found, its words in the notebook as missed). (g) **Hard**: not offered (VISION §8 gives it to the daily and free play; one rule kept in four grids at once would weigh more than it helps). **Hints**: none (a hint is one grid's, the attempts are every grid's; the level and the meanings at the end are the help, as in Bridge). (h) **Counted**: two modes of their own, «Two grids» and «Four grids» (`ProgressMode.TWO_GRIDS`, `FOUR_GRIDS`): played, every grid found, the distribution of the attempts used (1 to 7, 1 to 9) and the sets not found; no streak; no new milestone (a set found in a foreign language is a first win there); every grid's word in the notebook when the set ends, with its own result, and back for review. (i) **Shared**, as text and picture, without the words: «That's The Word · Four grids · Italian · 8/9», then the attempt each grid was found on («5 · 8 · 3 · X»); the picture the grids' shapes, side by side or in two pairs. (j) **Its name**: Several grids / Più griglie / Varias cuadrículas on the start page; its two kinds Two grids / Due griglie / Dos cuadrículas and Four grids / Quattro griglie / Cuatro cuadrículas. (k) **Its first time**: one line under the grids, said once: one word, played in every grid. (l) **Its motion**: a row revealed in each open grid one after the other, its tiles staggered as now; a grid found does its wave, then settles a shade quieter. Or, easier or harder: eight and ten attempts (easier), six and nine (harder); four grids only; the hints, each a grid's, costing an attempt of all.

From the card's settings made the family's (§15, 16 Dec 2026, «The card's settings, the family's»):

- [x] **33. What is left of the family's card settings** (answered: blue kept, the two switches built, both on; §15, 16 Dec 2026, «The card's two switches»), two questions, each with a proposal. (a) **The default colour.** The family's rule since 15 Nov 2026 is that a new card wears the app's own colour (one app's blue, another's green); the game's is the launcher mark's berry, which none of the seven is (plum, `#4A2C63`, is the nearest, and darker and greyer). Proposed: keep blue, as ADR 0004 says, since an eighth colour for one app would break «hex for hex»; or plum, the nearest. (b) **A «Content» group of switches**, as the sisters' cards have (each switch only where it changes something on the card, and the grant still deciding what fits). Proposed: **the streak** (its line on a tall card, its column on a row; on by default) and **the date** (the tall card's second line; on by default). Not proposed: choosing which languages a card shows (the card is «how today stands in each language»; a card of one language is a different card, to ask apart if wanted).
- [x] **34. A card's languages, and a second card** (answered: both, the owner, §15, 16 Dec 2026, «A card's languages»), proposed in reply to the owner's «do you think another widget is needed?». (a) **The languages per card**: a box each in the card's settings, the three ticked for a new card, one at least, in the game's order; with one alone the card is one language's, its tiles larger: the one-language card without a second widget. (b) **A second card, a word from the notebook** (§7.9): each day one word already met in the language being learnt, with what it means in the player's own; a touch opens it in the notebook, or Review when it is due; redrawn at midnight by the alarm already armed, no cost in battery; nothing given away (words already found or missed). The family's pair (a picture card and a words card) was not proposed for itself: the game's card is already its picture card, and a words card would repeat its three rows.

From the first run made the family's (§15, 16 Dec 2026, «The first run beside the family's»):

- [x] **35. The first run's two departures from the family's** (answered: both kept, §15, 16 Dec 2026, «The first run's two departures kept»), each with a proposal. (a) **Where the run stands**: a row of small tiles above the pages (Phase 7's, the game's touch), where the sisters draw nothing and say it to TalkBack only. Proposed: keep it; three pages, drawn as the game draws a row, are the game's own, and the heading says it to TalkBack as the family's does. Or remove it, for the family's frame to the letter. (b) **The notifications in the run**: the sisters ask for them on a page of the run, after saying why (one has five switches on, the other needs them to count); here the daily reminder is off until turned on in Settings, which asks then and only then (Open 15, 13 Nov 2026). Proposed: keep it so, as nothing of the game is on that needs them, and a fourth page and a system dialog would come between a new player and the first word. Or a page «A word every evening?» before the first game, «Remind me at 20:00» asking the permission, «Not now» quiet.

From the card looked at on the owner's phone (§15, 17 Dec 2026, «The card's colours on one row»):

- [x] **36. A word found on a dark card, and the default colour** (answered: both, the owner, §15, 17 Dec 2026, «The light tiles and the clay card»), each with a proposal. (a) **The found tiles on a coloured card**: the right place's ink blue (`#233A7A`) is the cards' own darkness, 1.05:1 from the blue (and in its hue, 12° apart in OKLCH), 1.07 from the plum, 1.19 from the clay, at most 1.36; on the blue the fill vanishes and a word found reads as five white outlines, the drawing of a word waiting made brighter. Proposed: on a dark ground (where the rim is drawn now) a found tile is filled with the right place's light tone, `FeedbackColors.RightPlaceRim` (`#9DB0EA`, the game's own, already the rim on a dark page), solid and without a rim: 5.3:1 on the blue, 3.7 at the least (teal), and the brightest thing on the card, as the word found should be. The navy is there to carry a white letter at 4.5:1; the card's tiles have none, so on a dark ground they take the hue's light tone, as a dark scheme's accents do. The light grounds keep the navy. Or keep it as it is. (b) **The default colour**: blue was kept on 16 Dec 2026 (Open 33); the clay sets the found tiles off by their hue (about 130° from the navy) and was on the owner's phone beside the blue. Proposed: decide (a) first; with it the blue no longer hides the word found, and the clay becomes a matter of taste.

### Log since 14 Nov 2026

The log of 12 and 13 November 2026, with Phases 0, 1 and 2, is archived in `docs/planning/01-2026-11-12-to-13.md` (14 Nov 2026: it had passed 80 KB).

### 14 Nov 2026 — Phase 1b: the words again (owner: "Vorrei una riscrittura completa del motore di lettura del dizionario del gioco e valutazione dei migliori dizionari online [...] niente liste interne [...] con parole offensive, volgari, inappropriate [...] nel dizionario del gioco vorrei solo parole che hanno una definizione [...] di una o due righe e non troncate con i puntini di sospensione [...] in tutte e tre le lingue"; then, on the analysis: "1a (preferisco niente liste in assoluto); 2 sì; 3 lascia; 4 sì; 5 100; 6 A", and to build every length now: "Sono d'accordo con tutto (anche il tuo consiglio sul punto 5) [...] Procedi.")

The owner asked for the words' engine rewritten on safe sources, with no list of offensive words anywhere in the repository, and only words with a short whole definition in the three languages. **The analysis, before building** (the owner's answers in brackets): no free dictionary is clean by construction: every general one describes the coarse words too, and labels them. Wiktionary (kaikki.org's extracts, CC BY-SA 4.0) stays the source: Wikidata's lexemes (CC0) mostly gloss a word in its own language only, the Open Multilingual Wordnet has English definitions but few Italian or Spanish ones, BabelNet is non-commercial, and Treccani, the RAE's, Oxford, Collins and Cambridge have no licence to reuse. So the editions' own labels keep a word out, read in every edition, and no word is ever listed (1a: no list at all, *palla*, *colpo* and *rosso* lost as solutions); a coarse word is refused as a guess too (2, yes); the git history is left (3, then reopened: Open 25); the daily schedules are written anew once (4, yes: the app is on the owner's phone only); a meaning is 100 characters at most, never cut with an ellipsis (5, the proposal), from the sources alone (6, A: no machine translation). Every length the later versions need is built now and measured, five letters shipped (the owner, agreeing with the proposal).

- **No list, anywhere.** `tools/words/lists/deny_*.txt` is deleted; `register.py` reads the editions' labels (tags, usage notes, categories: `vulgar`, «volgare», «malsonante», «Parole volgari-IT», «ES:Términos despectivos», «Sessualità-IT»...) as three kinds, coarse, derogatory and intimate, and names no word. Its first measure found the old category filter wrong both ways: the Spanish edition's «Palabras provenientes del latín vulgar» (415 words of Vulgar Latin origin) matched «vulgar», and the categories were never read at all (the entry's flag was written and not used). The review pages no longer list what the labels keep out, nor the solutions with a harsh sense: they count them. The seven words of Open 19 are no longer written in this file either (Open 19 and «Phase 1 closed», reworded for it); the archived files hold none.
- **A solution** has no coarse or derogatory sense in any edition, and its first sense is not intimate (§6.2; 1a). **A guess is refused** (not a word of the game at all, nor of any file) when most editions that have it open with a coarse sense, or one edition's first entry is mostly coarse, or every edition opens with a harsh sense; a form with its lemmas, or its Hunspell stems (`hunspell.forms_by_stem`): 54 Italian, 391 English, 176 Spanish five-letter forms. Tuned on what it wrongly refused at first: *viejo* (one edition notes its first sense «a veces despectivo»), *leche* and *orso* (an interjection's senses, and figurative derogatory ones, counted in a majority), *teeth* (its «plural of tooth» skipped, so a slang sense read as the first), *bombear* (one edition of three opens with its slang).
- **The meanings** (§6.4), rewritten in `glossary.py`: 100 characters, two words of meaning at least, never an ellipsis; shortened at a clause, a sentence, or the first comma when what comes before stands alone; from the word's first sense (and its finer senses), the homograph the English edition's first sense names, or the sense a translation table names (`aligned_senses`, the Spanish edition's «#1–2» read too), never a later sense in its place; never from a labelled sense, never holding a refused word, never a pointer («synonym of», «plural of», «grafía de», «variante») nor a gloss leaning on the one before («bulbo de esta planta»); for a foreign word, never naming the word or its stem (the hint reads it), but a word in its own language may share its stem («voter», «someone who votes»: shown after the game only); a foreign word's meaning through its translation first, the interface edition's gloss only when it defines (the English edition's «help, assistance, aid» is a translation). Every step was measured and looked at in the samples: reading later senses kept more words and showed *oveja* as mutton, *media* as a shipping loss, *avena* as a bagpipe, so only the first sense is read; the first comma brought back *città*, *cuore*, *heart* and *amigo* (the guided game's words) and a third more solutions.
- **What is lost**, and why (the report's «What keeps a lemma out»): the solutions are 717 Italian, 1,355 English and 1,068 Spanish (1,691, 3,612 and 2,484 before); 914, 2,074 and 1,271 lemmas have no whole definition of two lines in one of the three languages, most for want of a reliable translation into Italian or Spanish (an English word's) or of a short first gloss (the Italian edition's are long). The daily pool is 436, 764 and 559 words (Open 24). A longer limit was measured: 160 characters added 4 to 7% to the pool on a draft of the rules.
- **Every length from 3 to 8** is built with the same rules and measured in the report's «The lengths» (`config.LENGTHS`); only five letters ship (`SHIPPED_LENGTHS`): the others would weigh on 1.0 for nothing, and a daily schedule is frozen only when its mode ships. Seven letters, for instance: 1,601 Italian, 1,965 English and 1,871 Spanish solutions, about 400 KB of glossary each. Hunspell is expanded once, to eleven letters.
- **The daily schedules written anew** (the owner's 4): the three `daily.bin` deleted and rebuilt from the new pools, ten years from 1 November 2026, append-only again from now. The words' sources keep their pins: kaikki.org's five extracts had not moved (their checksums the same as on 12 Nov 2026).
- **The files**: 2.7 MB for the three languages (3.3 MB before); their formats unchanged (ADR 0003), so the app reads them as it did. ADR 0005 records the rules.
- **The repository searched**: every refused word of the three languages (computed from all of Wiktionary's lower-case words, 429 Italian, 4,404 English, 1,041 Spanish) looked for, as a whole word, in the files the app ships and in every file of the repository, each in its own language: none, but homographs of everyday words in another language and a hex checksum's letters. A word whose first sense is plain and a later one coarse is not refused, and is still found (Open 26).
- **Checked**: the pipeline's tests (new: the labels, the refusals, the meanings' rules, the alignment, the outputs' lengths and the three meanings of every solution, no list kept), a second run writing the same bytes (`--check`), the app's tests on the new files (`AssetWordFilesTest`'s counts updated: the words' report's).
- **Raised here**, in Open: 23 (the owner's go on the new samples), 24 (the daily pool's size), 25 (the history), 26 (a homograph whose first sense is plain: what the labels cannot tell apart, measured).

### 14 Nov 2026 — Every length in the app (owner: "Se sono ancora in tempo per dirtelo, metti già ora nell'app anche le altre lunghezze. Non mi importa del peso del apk.")

The owner chose to ship every length now rather than with 1.1 and 1.2 (Phase 1b had built and measured them, and shipped five letters only).

- **Shipped**: `accepted-<n>.bin`, `solutions-<n>.bin` and `forms-<n>.bin` for every length from 3 to 8, per game language; the glossaries (`gloss-<interface>.bin`) describe every length's solutions and every lemma a guess of any length may be or belong to, in one file each, as the app reads them by written form. `config.SHIPPED_LENGTHS` is `config.LENGTHS`. Nothing in the app reads the new lengths yet: `Lexicon(files, language, length)` already opens any length, and `AssetWordFilesTest` now opens each and checks every solution accepted and explained in the three languages.
- **Not shipped**: a daily schedule for the other lengths. A schedule is frozen once written, and how the variable length's dailies work (one length a day, or each its own) is 1.2's to decide with its prototypes (VISION §8); five letters keep the only `daily.bin`. The five-letter files and the schedules are byte for byte the ones of Phase 1b.
- **The size**: 26.2 MB of word files for the three languages (2.7 MB of them five letters'), uncompressed in the APK so they are read in place (ADR 0003, decision 9); the debug APK is 68 MB. The owner does not mind it (VISION Q5 measured 3.3 MB for five letters; the owner's word now). Compressing the longer lengths' forms, the heaviest files, is the first saving if it is ever wanted.
- **Checked**: the pipeline's tests over every shipped length, a second run writing the same bytes, the repository searched again for every refused word (none but capitalised words of their own, *Welsh*, a translation), `test` and `:app:assembleDebug` green.

### 14 Nov 2026 — Three ideas, a refused word that was accepted, and the meanings looked at again (owner: "Senti, ho scritto io uno script per scaricare le parole. Prova a guardarlo e se è il caso proviamo a ripartire da qui."; then, on the review: "Ok, aggiungi le tre idee e misurale nel report. I problemi che ho trovato sono sulle descrizioni alcune volte non valide. Poi mi ha accettato la parola [...] che penso non avrebbe dovuto.")

The owner wrote a script of their own and asked whether to start again from it. Reviewed and not taken (its URLs answer 404; it downloads a list of offensive words and reads a hand-written one; it cuts meanings with an ellipsis; it defines a word in its own language only; its filter reads «vulgar» in a gloss's text and in «latín vulgar»; it accepts no inflection Wiktionary does not list and keeps no accent, level or schedule), but three of its ideas were, each measured in the report's «Three of the owner's ideas, measured»:

- **A solution is a noun, an adjective or a verb**, by its first entry (`config.SOLUTION_KINDS`): it leaves out the grammar words (*anche*, *which*, *desde*: 19 Italian, 37 English, 28 Spanish five-letter words that would have been solutions, nearly all in the daily pool), whose definitions are grammar.
- **At most so many solutions a length** (the owner's numbers, `config.MAX_SOLUTIONS`): it binds at eight letters only (208, 382 and 384 left out); the others have fewer solutions than their cap.
- **The part of speech beside the meaning**, written in the interface language by the pipeline like the meanings (`config.PART_OF_SPEECH`), as the glossary's fourth field, when the meaning was read in an entry of the word's own part of speech (86% to 100% of the five-letter solutions, by pair). The app reads it (`GlossEntry.partOfSpeech`, `WordMeaning.partOfSpeech`) and shows it in italics above the meaning, as a dictionary does: on the end card, for the solution and the words tried, and in the notebook's opened word. A reader of three fields reads the files unchanged.

**The word the owner found accepted** (an Italian obscenity, not written here) was refused, but its key form was kept by a form sharing its letters with an accent, a past tense of a sailors' verb: the key was accepted while any of its forms was. Now a key is refused when any written form of it is refused by Wiktionary's own entries; a form refused only through its Hunspell stem refuses a key when all its forms are (a stem is a weaker witness). Tuned on what the first draft wrongly refused: *abajo*, through *abajar*, whose first sense the Spanish edition notes «vulgarismo» (substandard, not obscene): `register.py` no longer reads that note as coarse (reduced files version 5).

**The meanings looked at again**, on samples drawn at random (the owner gave no example; Open 23 asks for them). What was wrong, and is now a rule (§6.4): a meaning through a translation of another part of speech (*clout*, influence, through *rattoppare*; *count* through *conde*): the translations of the word's part of speech come first; fragments left by a cut or a bracket taken away (*parto*, «Nella specie dei mammiferi»; *justa*, «…en el medievo entre»; *regno*, «…sul quale un signore»; «…number 69: a fairly soft»); a cross-reference number («lanza₁»); an etymology quoted («'Cuchilla…', princ. S. XV»); a gloss of several clauses, now read to its first when that defines; a label matched to a sense by one shared word (*back*, «a support or resource in reserve», for *dorso*): two now. What stays, because the sources say it: a translation that has several senses read in its first (*wrist* through *polso*, the pulse), and a translation one table alone gives that is wrong (*pasta* through *denaro*), the rule the owner kept in Open 18. Measured on the five-letter solutions: of the meanings read through a translation, those whose translation table names the sense are 90% from Italian into English and 93% from Spanish into English, but 10% to 39% in the other four pairs; requiring it would take most of those.

- **The numbers**: 687 Italian, 1,295 English, 1,010 Spanish five-letter solutions; the daily pool 409, 711 and 512 (Open 24, updated); 26.9 MB of word files. The schedules written anew again (the app is still on the owner's phone only, §15, «Phase 1b»).
- **Checked**: the pipeline's tests (new: the key refused by any form, «vulgarismo», the fragments, the first clause, the trailing comma), a second run writing the same bytes, the repository searched again, `test`, `spotlessCheck` and `:app:assembleDebug` green; the end card and the notebook looked at in the three languages, the README's picture of a word found drawn again (it shows *noun*).

### 14 Dec 2026 — Version 1.1 planned before the release (owner: "Dimmi la fase successiva in planning"; then "Volevo per ora saltare il passo di pubblicazione e implementare la fase successiva"; on the four questions asked: the order Translate, Review, Bridge; Translate in free play only; Bridge's grids at the player's choice; Review played as Translate)

- **The release waits**: Phase 9 is left as it stands, its boxes open, until the owner asks for it; the 1.1 modes are built first, as Phase 10 (§11). Nothing is published meanwhile, so the backup's format, the schema and the schedules may still change as 1.1 needs, each by its own rule (§5, §6.5): the database keeps its migrations as if 1.0 had shipped.
- **The four answers**, each the proposal: (1) one mode at a time, **Translate, Review, Bridge**, Bridge last because its concepts are a new file of `tools/words/`; (2) **Translate in free play only**, four attempts, no calendar and no streak of its own, only in a language that is not the interface's, no hints; (3) **Bridge's grids at the player's choice**, each with its own six attempts and its language's keyboard, a word found shown above the others, the player's two or three languages (Open 7), free play only; (4) **Review played as Translate**: the meaning in the interface language (and the translation where there is one) above four attempts; intervals of 1, 3, 7, 14, 30, 60 and 120 days, a miss back to 1; the start page says how many are due, with no alarm.
- **What follows from VISION, not asked**: Translate plays five letters (variable length is 1.2's, VISION §8), offers no Hard (VISION §8 gives it to the daily and free play), and draws at free play's level of the game language (VISION §9: the level is the language's). A word whose translation is itself (*radio*) is never drawn: it would show the answer. Four attempts are short, so a Translate word is not left for another as free play's can be (§4.7): it is taken up until it ends.
- **Still to ask**, written in Open before their step: Review's words and its counting (27), Bridge's details (28).

### 14 Dec 2026 — Phase 10a: Translate (owner: "Volevo per ora saltare il passo di pubblicazione e implementare la fase successiva", the answers of the entry above)

Built as planned (§4.10), the domain first; the end card, the notebook and the share sheet are the other modes', with Translate's name.

- **The words it asks**, measured on the five-letter solutions (Base, Intermediate, Advanced, Complete, of 154, 409, 584, 687 Italian; 254, 711, 1,103, 1,295 English; 184, 512, 805, 1,010 Spanish): Italian shown in English 145, 382, 536, 628; Italian in Spanish 105, 300, 428, 496; English in Italian 248, 662, 1,017, 1,193; English in Spanish 235, 642, 988, 1,153; Spanish in Italian 145, 402, 642, 812; Spanish in English 167, 453, 711, 898. A word whose translation is itself (*radio*) is left out; a test checks every pair on the real files.
- **The word shown is every translation the glossary gives**, best first (*cuore*: «heart, core, essence»; *árbol*: «albero»): more than one narrows the sense, as a dictionary's line does. It is read in the interface language the game started in, as the hints are, and by TalkBack in that language.
- **No database migration**: the mode is the `games` table's text (`translate`), its level in `level`; the schema is unchanged. **The backup file is version 2**: a version 1 reader refuses it (a mode it does not know), as `BackupCodec` says a new mode must; a version 1 file is read as before.
- **The start page's card** is drawn only when the game language is not the interface's, under free play's, at free play's level; the game language's word under way is taken up ("Take up your word"). The README's pictures do not draw it (their player plays in their own language), so none changes.
- **Checked**: the domain's tests (the draw, the game without hints or Hard and never left, four attempts, the statistics apart, the backup's round trip and its refusals), the repository's on the real files, the game page, the start page and the progress page drawn in the three languages, at twice the text size, and looked at.

### 14 Dec 2026 — Phase 10b: Review (owner: "Va bene la proposta, procedi", on Open 27)

Open 27 closed as proposed; built as §4.11 says, the domain first.

- **The database's first migration**, 1 → 2: the notebook's `review_step` and `review_due`, each word kept before due the day after it was last met (an old notebook comes back at once, twenty words a day). Tested from the first schema with a word and a game in it (`SchemaTest`); `2.json` exported and committed. The app opens it with `ThatsTheWordDatabase.MIGRATIONS`.
- **A word met again in a game** moves by that game's result: Open 27 says it «moves on as a review won would»; a game the word was missed in sends it back to the first interval instead, as a review missed does (a word not found is a word not known). Written here for the owner to see.
- **What a review shows** is `Lexicon.meaning` read in the interface language the review started in: the translations (one that is the word itself left out) large, the meaning under them; a word with neither is not offered. A guessed word kept by hand comes back too, when it has something to show.
- **The backup file** keeps each word's interval (two fields of the notebook's words; a file written before them reads each word as due the day after it was last met) and the reviews (mode `review`, never practice, Hard or hints; one under way a language); still version 2, which no release has written.
- **Counted nowhere**: `GameRecord.counted` and the backup's leave a review out, so no statistics, streak, milestone or notebook count moves; Your data's count of games leaves it out too. The share button is not drawn.
- **Checked**: the domain's tests (the intervals, a miss, a game's result, the order and the day's limit, the interface's own language, a word with nothing to show), the migration's, the repository's on the real files (a word met, due the next day, reviewed, moved on, counted nowhere; a review missed), the game page and the start page's card in the three languages, at twice the text size, looked at.

### 14 Dec 2026 — Phase 10c: Bridge (owner: "La proposta a me va bene. Se confermi anche tu la tua [proposta] parti", on Open 28; then, asked: the meanings from the app's files, and the words written the same left out)

Open 28 closed as proposed; built as §4.12 says, the domain first.

- **The meanings from the files the app ships, not a new file of `tools/words/`** (the owner's choice, asked before it was built). The step planned a file written by the pipeline; a rebuild now needs the sources fetched again, and kaikki.org keeps only its latest weekly extracts, so it would mean repinning every Wiktionary source, a month newer, and new solutions and meanings while the owner's go on the samples (Open 23) is still awaited. The shipped files hold every length's solutions with their levels and the nine pairs' translations, which is all a Bridge needs: `BridgePlay.concepts` reads them, as `TranslatePlay` does, and a test measures them on the real files. The words' report counts them at its next rebuild.
- **Words written the same are left out** (the owner's choice): 1,077 triples at Base and Intermediate had included *bar / bar / bar*, *gas*, *zoo*, *euro*, *casa / house / casa*; 761 remain.
- **The database's version 3**: `games.bridge`, the id of the Bridge's first grid; tested from version 2. The backup file keeps a grid's Bridge as its first grid's place among the games, checked (two or three grids, a language each, one day, one Bridge under way), and the player's languages with the choices; still version 2, which no release has written.
- **The words of every length**: `Lexicons.of(language, length)`, five by default; the game page, the notebook and the reviews read a word with its own length's files (a Bridge's *zio* is a three-letter word), so a Bridge's words come back for review too.
- **What Open 28 left open, decided here for the owner to see**: a Bridge's statistics count each grid as a word of its language (the progress page is a language's; «Bridge words: 5 found out of 6», on six attempts); a Bridge is never shared (no picture of several grids is drawn yet: no button before it does something); no Hard (VISION §8 gives it to the daily and free play); a grid's lost word is shown above the others too, as its own end card shows it; a third language is turned on and off with the card's chips, the last two staying. The progress page's four modes are tight in Italian («La parola del giorno» on three lines): readable, to be looked at on a phone.
- **Checked**: the domain's tests (the meanings both ways, two languages and three, the same word left out, the languages played, the draw), the backup's (the round trip, a Bridge of one grid, a language twice, two under way), the migration's, the repository's on the real files (a Bridge drawn, taken up, played to its end, its words in the notebook, counted, every set of languages measured), the restore of a Bridge on another phone; the game page, the start page's card and the progress page in the three languages and at twice the text size, looked at; the README's pictures regenerated, unchanged.

### 14 Dec 2026 — Review: a word met again (owner: "Sulla scelta del Ripasso cosa mi consigli?"; then, on the advice, "Ok.")

- **A word missed in a game goes back to the first interval**, as built in Phase 10b and written there for the owner to see: confirmed. Open 27 said a word met again «moves on as a review won would»; that was written for a word found, and a word not found is a word not known (and missing it in a game must not be better than missing it in a review).
- **A word found again with a hint stays where it was** (the advice, accepted): neither on nor back, its interval and its date unchanged; the game is counted in the word's lines as before (`withHints`). Missed with a hint is missed. Reviews have no hints, so this is only the counted games'. `Notebook.afterGame`, its test in `ReviewTest`; §4.11 says it.

### 14 Dec 2026 — Phase 10 reviewed: seven fixes (owner: "Fai una review di controllo delle implementazioni fatte per verificare se ci sono bug"; then "Sì, correggili tutti")

A review of the branch found five bugs and two smaller faults; each is fixed, with its test.

- **A word with nothing to show held the Review card on «tomorrow» for ever** (a word kept by hand with no meaning in the interface's language): due, never offered, never moved. `Review.next` now waits only for words that can come back (`GameRepository.reviewable`).
- **A Bridge's finished grid gave the others away through the notebook**: its word was written at once, with its translations. A Bridge's words are now written when every grid is over (`GameRepository.afterBridgeGrid`), each with its own result, the milestones asked then.
- **A review under way could be left without a way back** (its word taken out of the notebook, or the interface's language changed): the card now draws its button whenever one is under way, counted as one due.
- **A backup with a word of a length the files do not hold crashed the restore** (`fits` opened a file that is not there): the codec now refuses it as damaged, five letters for the daily, free play, Translate and the guided game, 3 to 8 for a review, a Bridge's grid and a notebook word.
- **A player's own backup could be refused after a trip west**: a review's next date was counted from a date behind the word's last meeting. `Review.after` now counts from the later of the two, and the codec accepts a word due the day it was first met.
- **The reviews' and the Bridge's word lookups ran on the main thread**: the start page's state and the game page's flows for them run on `Dispatchers.Default`; a game that is not a review no longer reads the notebook and every game for it.
- **Two quick touches on the Bridge's languages could undo the first**: the toggle reads and writes the choice in one DataStore edit (`SettingsRepository.toggleBridgeLanguage`).


### 14 Dec 2026 — Hard's line says where it holds (owner, from the phone: "L'opzione Difficile vale per tutte le modalità di gioco?"; then "Sì, correggi la frase di Difficile. Valuta anche se sarebbe meglio spostarla in un altro punto o in impostazioni.")

- **The line under Hard's switch** said «It holds for every word not yet begun», true while the start page had only today's word and free play; with Translate, Review and Bridge drawn above it (none of which has Hard: §4.10 to §4.12), it read as holding for them too. It now names them: «It holds for today's word and free play, for every word not yet begun.» (start page), and Settings' line the same, in the three languages.
- **Where the switch stands** is asked of the owner before anything moves (§15, «The start page's free play and Hard», 13 Nov 2026, in `docs/planning/01-2026-11-12-to-13.md`, kept it on the start page, said there).
- **The switch leaves the start page** (the owner: "Sì, toglila dalla pagina iniziale"), changing «The start page's free play and Hard» (13 Nov 2026, `docs/planning/01-2026-11-12-to-13.md`), which kept it there: Settings had its own switch from Phase 7 (VISION §7 lists Hard among the settings), the start page had grown to nine sections with 1.1's cards, and Hard was the one that opened no game, at the foot of three modes without it. Today's word and free play's cards still say «· Hard» in their titles when it holds for them, and the game page above its title. The lines that said a word begun keeps its rule went with the switch (`HardStanding` keeps only what the cards say); Settings' line says «every word not yet begun».

### 14 Dec 2026 — The CI on this branch (owner: "Poi controlla la CI perché è andata male.")

- **The failures read**: the formatting of the first commit (fixed by the next ones); KSP, now and then, not resolving the classpath (`SettingsViewModel`'s `SettingsRepository` and Android's `Context`; on another run Hilt not finding `:widget`'s binding of `HomeScreenCards`, which KSP generates), on code that passed on other runs of the same commits and in every local build, the release APK included: the CI's, not the code's; and once the guided game's view-model test.
- **The test**: it read the state the moment its row arrived, while the lesson said for that row can come in the next state (the page's state is two nested `combine`s); it now waits for both. The Bridge's flow, moved off the main thread for every game in the review's fixes, now moves only for a Bridge, so no other game's page changes the order its state arrives in.

### 15 Dec 2026 — The words' rules reviewed (owner: "Verifica che siano creati nel modo corretto, che siano complete, che contengano voci adeguate al gioco (niente parole offensive, volgari o altro di simile). Verifica anche se ci sono problemi con gli script di creazione [...]"; then, on the review's eleven points: "non tenere conto a compatibilità di calendario o altro. L'app non è ancora pubblicata e la uso solo su un dispositivo di prova [...] Parti con i punti da 1 a 8 come consigli tu. Ma vorrei fare tutti i punti, anche 9, 10 e 11 [...] Fai sempre attenzione alle parole offensive"; and on the sources: "Le fonti non pusharle su github.")

A review of the shipped files against their sources found eleven faults in the scripts, in both directions: words no guess should be were accepted, everyday words were refused, words of delicate topics were dailies, and a name's frequency made a rare homograph a daily. All eleven are set right; the rules are §6.1 to §6.5 as they now stand, the reasons and what was tried and dropped are `docs/adr/0006-words-rules-reviewed.md`. Nothing was kept for compatibility (the owner: the app is on one test phone), and the three schedules were written anew.

**The eleven points.** (1) SCOWL's `upper` lists were not read: a name in them was a common word. Read now, with `proper-names`. (2, 3) A frequency that is a name's (in Italian and Spanish too) or an unaccented verb form's put a word no one knows in the daily: weighed against the translations (§6.3). (4) A word was «of the past» on one edition's tags: now only when every edition of its language dates every sense. (5) A definition opening with a preposition was refused, and so was one ending on «prima» or «over»: an adjective and an adverb are defined so. (6) Only the first translation was read; a page not written yet («definizione mancante») lost the word: the next agreed translation is read, and a placeholder is no sense. (7) A feminine, a plural, a variant of a refused word was accepted, its first sense being «female equivalent of» with no label: a form and a variant share the verdict of the word they are of. (8) «Every edition opens with a derogatory sense» and «any written form refused» took plain words: the rules of §6.2. (9) A word's kind was its first entry's, which the editions order by age: its first part of speech of today's language. (10) `test_outputs.py` asked every daily to be a solution still, against the tool's README: it asks that a day's word can be typed, and the build stops if one cannot. (11) §6.1 claimed a second frequency list (OpenSubtitles) that the code never read: the text is corrected (wordfreq is already a blend that includes it), no list added.

**What a guess may not be** (§6.2), measured draft by draft on what each wrongly accepted and wrongly refused. The labels are five kinds now (coarse, mild, derogatory, and two topics). Who may decide alone was the hard part: the Italian and Spanish editions leave many a vulgar word unlabelled that the English edition labels, so its label on a sense's own line stands against their silence; a page it only files among the offensive terms does not; the third edition's one line decides only when neither edition that knows the language gainsays it; and the plural of a plain noun is typed whatever one edition lists first. A word every edition opens with a derogatory or a hedged («sometimes offensive») sense is refused: the labels do not tell an insult from a slur, and the owner's priority decides.

**What a word to find may not be.** No coarse, mild or derogatory sense anywhere, none of sexual violence, no intimate first sense; and, new, an Italian or Spanish word whose first agreed English translation is coarse or of those topics (the two editions label no topic finer than anatomy; the English one does).

**Tried and dropped**: letting derogatory words be typed (it freed slurs tagged «derogatory» and nothing more); the kind by the count of senses (*team* and *museum* became verbs); the word's own edition gainsaying any other (it freed what the Italian and Spanish editions do not label); refusing a word built on a refused one (most of what it added was a plain word that only ends like one); a second frequency list; the weighing on the three translations shown (it lowered *sharp*, *bonus*, *dial*).

**The sources** stay in the machine's cache, outside the repository, and are never pushed (the owner); CI never rebuilds the words. `.gitattributes` keeps the tool's files and the report with the script's line endings, so `build.py --check` compares the same bytes on Windows.

- **The numbers** (Italian, English, Spanish). Five-letter solutions: 738, 1,468 and 1,086 (were 687, 1,295 and 1,010); the daily pool 435, 817 and 545 (were 409, 711 and 512; Open 24, updated); five-letter guesses 8,260, 22,497 and 13,096 (were 8,258, 22,528 and 13,083), 54, 422 and 185 forms refused. Every length: 5,348, 8,323 and 6,651 solutions (were 5,063, 7,625 and 6,278). Weighed and lowered: 9, 75 and 17 solutions, 5, 43 and 13 of them out of the daily; 6 English ones advanced by SCOWL. 27.2 MB of word files (26.9).
- **Checked**: the pipeline's 78 tests on the built files; `build.py --check`, a second run writing the same bytes, on Windows; the repository searched for every word the rules refuse in any of the three languages (none written by this change: what the search finds is a plain word of one language spelt like a refused word of another, in the report's lists as before and in ordinary English prose); `./gradlew test` (433 tests; `AssetWordFilesTest`'s counts are the new ones; `SchemaTest` fails on the owner's Windows machine alone, where Room's test helper is handed an absolute path: `:core:data` is untouched and CI runs it on Linux), `spotlessCheck`, `:app:checkForbiddenPermissions` and `:app:assembleDebug`. The README's pictures show no word whose meaning changed. Not done here: lint, and a look on the phone.
- **Left to the owner**: Open 29 and 30; Open 23's samples are new and to be read again.

### 15 Dec 2026 — The open questions closed (owner: "Le decisioni aperte chiudile con i tuoi consigli. Elencameli prima qui in dettaglio. Riguardo alla Open 27 direi che come dici tu va bene ma ad esempio le parole "genitale" e "sessuale" le toglierei dal dizionario. Tu cosa ne dici? Magari se è il caso anche altre parole simili. Il fatto che hai preso decisioni prudenti mi conforta, è proprio quello che voglio per evitare parole indesiderate comparire nell'app.")

The owner left Open 23 to 26, 29 and 30 to the review's advice, after reading the eleven points' results (the owner's «Open 27» is 29 here: the review's two questions were renumbered when this work was set on the 1.1 branch, whose 27 and 28 were taken). Each was listed to the owner first, then closed in the Open list with its reason; Phase 1b is done with them. Two rules came of it, both on the side the owner asked for.

- **No word of sex is a word to find** (§6.2, `register.of_sex`, read by `build.keep_plain`). The labels could not say it: the English edition gives no category at all to whole words of the topic, the other two none finer than anatomy. So the topic is read where the end card would show it, in the word, its translations and its three definitions: three adjectives a dictionary defines with (of sex, of its organs, of desire), a biologist's sentence set aside (a young animal «before sexual maturity»). It names the topic as the categories' names do, and is no list of words. 14 Italian, 16 English and 26 Spanish solutions of every length go, a few plain ones among them (a garment defined by what it covers); all are still typed as guesses, being plain words of their language that the game never shows of its own accord. Told to the owner: a part of the body that no label marks and no meaning describes so is still a word to find.
- **The slang of a later sense is kept off the cards** (§6.4, `glossary.py`). Reading the samples for Open 23 showed a translation that only named a word's slang sense beside the right ones. A translation is not shown when its own language's editions open it coarse, nor, after the first, when neither edition gives it for the word's first sense and the labels mark it. Tried first with the meaning read through the shown translations alone: it changed ten meanings, more for the worse than for the better (a shoe became the farrier's verb), so the reading is as it was and only the card's line changes: about 520 of 600,000 shown translations, some plain ones among them (a second translation that has a slang of its own).
- **Open 23**, the samples: read, 450 words; go, with what the sources cannot give counted (in the Open list). **Open 24**: the pool kept. **Open 25**: the history left. **Open 26**: kept, with the cards narrowed as above. **Open 29**: the rules kept, the words of sex out. **Open 30**: the threshold kept.
- **The numbers** (Italian, English, Spanish). Five-letter solutions: 736, 1,462 and 1,082 (738, 1,468 and 1,086 that morning); the daily pool 435, 815 and 544; every length 5,334, 8,307 and 6,625; the guesses unchanged (8,260, 22,497 and 13,096 of five letters). The three schedules written anew once more (nothing published). 27.2 MB of word files.
- **Checked**: the pipeline's 80 tests; `build.py --check`, the same bytes on a second run; the repository searched again for every refused word (nothing new: plain words of one language spelt like a refused one of another); no solution's word, translations or meanings say the topic (0 of the three languages' solutions, read back from the files); and, with this work set on the 1.1 branch (Phase 10), what CI runs: `spotlessCheck`, `:app:checkForbiddenPermissions`, `test` (505 tests, Translate's, Review's and Bridge's among them, on the new word files; `AssetWordFilesTest` with the new counts), `:app:lintDebug` and `:app:assembleDebug`. `SchemaTest` alone fails, and only on the owner's Windows machine, where Room's helper is handed an absolute path: CI runs it green on Linux. Not done here: a look on the phone.

### 15 Dec 2026 — Version 1.2 begun: the Ladder planned (owner: "Iniziamo la 1.2 con la modalità Ladder. Se ci sono decisioni da ottenere fammi tutti i suggerimenti, anche per quelle che vanno decise giocando dammi un suggerimento comunque secondo quello che pensi sia meglio.")

- **Phase 11** (§11): the Ladder, the first of 1.2's variants, built before the 1.0.0 release as Phase 10 was (Phase 9 still waits for the owner). Nothing is built until Open 31 is answered.
- **Open 31 asked**, every detail with a proposal, those VISION leaves to playing too (the pool, the rungs), as the owner asked: a proposal to start from, felt on a phone and changed if wrong (§11's last step).
- **How the numbers were found**: on the five-letter files the app ships, Base and Intermediate (435 Italian, 815 English, 544 Spanish words), with a player simulated three ways: one who guesses only words consistent with every mark among the level's solutions (strong), one among every accepted word (weaker), and one between (each guess from either at even odds). A word with no row given takes the strong player 3.4 to 3.6 guesses on average, the weaker 4.9 to 5.4; after a row given, 2.4 to 2.6 and 4.1. Five rungs on eighteen attempts are climbed by 94 to 96% of strong players, 72 to 86% of the middle ones, 38 to 55% of the weaker; on twenty, 99 to 100%, 88 to 96%, 60 to 72%. Six rungs halve the middle player's chances at eighteen. Eighteen is proposed: a ladder should be a reach, as six attempts are for one word, and a foreign language's player has the hints (and free play's level) to bring it closer. A random row given holds no letter of the next word in 12% (Italian), 20% (English) and 12% (Spanish) of the pairs; the proposed rule (at least one letter, at most two in place) keeps 86%, 80% and 88%.
- **Not asked, written here for the owner to see**: a rung is a game of its own, as a Bridge's grid is (`games.ladder`, the database's version 4); the row given is not a move but the setup's, computed from the last rung's solution, so nothing new is stored and the marks still follow from the words alone (§4.3); the backup file stays version 2, which no release has written. The home-screen card shows today's words only, so it does not change.

### 15 Dec 2026 — Phase 11: the Ladder (owner: "Va bene, procedi con i tuoi consigli", on Open 31)

- **Open 31 answered**: every proposal taken as written (a to k). Built as §4.13 says; the pool of eighteen and the five rungs are the simulation's, still to be felt on a phone (§11 Phase 11's last step).
- **How it is held**: a rung is a game (`GameMode.Ladder(level)`, `games.ladder`, the database's version 4 with `Migration3To4` tested); the row given is the setup's (`GameSetup.given`), computed from the rung before's solution when a rung is loaded, never stored and never a move, so the marks still follow from the words alone (§4.3). The engine counts it as a row of the grid for the letter hint, the keyboard's marks and Hard's rule (a ladder is never Hard, but the rule stays whole). The backup file stays version 2 (no release wrote it) and checks a ladder whole (§5).
- **Decided in building, within the proposals**: (1) the next rung is written in the transaction of the move that finds the word before it, so a ladder is never found between two rungs, and the end card's «The next rung» opens it once that move is saved; (2) a later rung left before any move counts as tried (its row given is a start): asked first, then over, its word in the notebook as missed, as (e) says of a ladder left after a guess; only a first rung never tried goes without a trace; (3) a word found on the pool's last attempt ends the ladder at the rungs climbed (no rung with nothing to play it); (4) the first win in a foreign language counts a ladder's rungs only once it reached the top (the proposal's «a ladder climbed»); (5) a rung's hints are drawn at its grid's foot as any game's, pushed down a row when the grid grows; (6) the shared picture draws the rungs bottom to top, a rung never reached an empty frame, the attempts spent from the pool under the score; (7) the progress page draws its modes as wrapping chips once there are more than four (five names side by side broke a word in two in Italian), the chosen one in the segments' ink and with a check.

### 15 Dec 2026 — Version 1.2 goes on: Several grids planned (owner: "Passiamo alla prossima variante della 1.2")

- **Phase 12** (§11): Several grids, the next of 1.2's variants in VISION §8's order, built before the 1.0.0 release as Phases 10 and 11 were. Nothing is built until Open 32 is answered.
- **Open 32 asked**, every detail with a proposal, the attempts too, as the owner asked of the Ladder: a proposal to start from, felt on a phone and changed if wrong (§11's last step).
- **How the numbers were found**: on the five-letter files, Base and Intermediate, with the Ladder's three simulated players, each aiming every guess at the open grid with the fewest words left and playing it in every open grid. One word: the strong player finds it in 6 attempts 99 to 100% of the time, the middle one 93 to 98%, the weaker 77 to 82%. Two grids on seven: 99 to 100%, 80 to 90%, 50 to 68%; on eight: 100%, 93 to 100%, 70 to 77%. Four grids on nine: 98 to 99%, 74 to 89%, 18 to 50%; on ten: 99 to 100%, 89 to 98%, 42 to 75%. Seven and nine are proposed: the middle player's reach close to the Ladder's (72 to 86%), the weaker one's a real stretch, eased by free play's level; eight and ten are the easier choice. The weaker player is the simulation's harshest, aiming one grid at a time with any word: a person who plays a guess for two grids at once does better.
- **Not asked, written here for the owner to see**: each grid is a game of its own, as a Bridge's grid and a Ladder's rung are (`games.grids`, the database's version 5), its guesses the set's until it is found, so the marks still follow from the words alone (§4.3) and a set is taken up by replaying its grids; the backup file stays version 2, which no release has written. The home-screen card shows today's words only, so it does not change.

### 15 Dec 2026 — Phase 12: Several grids (owner: "Va bene, procedi con i tuoi consigli", on Open 32)

- **Open 32 answered**: every proposal taken as written (a to l). Built as §4.14 says; the seven and nine attempts are the simulation's, still to be felt on a phone (§11 Phase 12's last step).
- **How it is held**: each grid a game (`GameMode.Grids(count, level)`, `games.grids`, the database's version 5 with `Migration4To5` tested), its moves the set's words up to its own word found (`GridSet` checks it), so the marks still follow from the words alone (§4.3). A set's two kinds are written in `mode` (`two_grids`, `four_grids`), not read from the attempts, which stay free to tune. The backup file stays version 2 (no release wrote it) and checks a set whole (§5, `checkGridSets`), without pinning its attempts for the same reason. The home-screen card does not change.
- **Decided in building, within the proposals**: (1) a page and a view model of their own (`GridsScreen`, `GridsViewModel`, `GridsRoute`, the shell's `GridsKey`): the single grid's page stays as it was, and its parts the set's page shares (the marks' key, the end card's headline and meanings, the refusal's line, the timings) are made internal, not copied; (2) a set's words go in the notebook once every grid is over, in the move's transaction, as a Bridge's do: the set ends as one; (3) a word refused is refused by the first open grid's rules, once (every grid has the same accepted words); (4) the key's corners are 7 dp, the right place's square with its rim on a dark page, elsewhere's dot with a thin dark ring so the amber reads on the light key; a found grid's corner is left empty, so a key says only what still helps; (5) a grid found settles to 0.7 while the others are played (0.55 made its absent letters too faint), and once the set is over every grid comes back to full and keeps only the rows the set played, so the end card follows the last word; the attempts' count above the grids goes when the end card comes; (6) on the start page, two ink buttons for two or four grids; a set under way and tried is taken up first, the two counts then offered as outlined «Two new grids», «Four new grids»; one never tried of the same count is taken up without a question, of the other count it gives way; (7) the shared picture sizes each pair by the rows it played, so a set found early fills the picture as a long one does; (8) the end card's next set is as many grids again, at the language's level now; (9) the first line is set the moment a first set opens, kept for that page (a phone turned keeps it), never said on another.

### 16 Dec 2026 — The card's settings, the family's (owner: "Uniforma Thats-the-word con le altre mie app gemelle [...] le proprietà dei widget [...] Parti prima con le proprietà del widget, e se noti qualcosa anche del disegno del widget se pensi si possa uniformare in qualche modo anche quello.")

- **Compared** with the sisters' cards (their settings pages, looks, stores and painters). The game's card already had the family's corner, insets, grounds, opacity, ink rule, type steps, guarded load and pin request. Missing: the **finish** over the ground (Flat, Glow, Glass, Aurora; the family's since 30 Nov 2026), the **seventh colour** (ochre, `#5C4A0E`, the family's since 15 Nov 2026), the settings **carried out by the process** with the card **settled as the page closes** (the family's since 1 Dec 2026), and the family's order of the page's foot (reset, outlined in the error colour, over «Done»).
- **Built**, the family's code carried over and named in the game's words: `WidgetFinish` (`:core:model`, beside the look that holds it), `finishedGround` (`:core:designsystem`, `WidgetFinish.kt`: the data class is `FinishedGround`, because `WidgetGround` here is already what a card stands on), `GroundPainter` and the card's `PaintedGround` (`:widget`), the finish in the `widgets` file (`finish_<id>`, a card placed before reads flat), `SettingsWork` with `HomeCards.applyLook` and `settle`, the settings page's «Finish» group (four tiles, two over two at a large text size) and its balanced colour rows (`swatchesPerRow`). ADR 0004 amended (decisions 1, 3, 6, 8 and 9); §5 and §7.8 changed in place. The finishes' inks are the card's two (the names, the quiet lines); a word found's rim keeps 3:1 from every shade a finish paints (`WidgetFinishTest`). Strings: Finish / Finitura / Acabado; Flat, Glow, Glass, Aurora / Piatta, Luce, Vetro, Aurora / Plano, Luz, Cristal, Aurora; Ochre / Ocra / Ocre.
- **Tests**: `WidgetFinishTest` (11), `GroundPainterTest` (10), `SettingsWorkTest`, `WidgetLookStoreTest` (new to the game), `WidgetConfigScreenTest` (the finish chosen, ochre, Spanish on a 360 dp phone, the rows' arithmetic), the gallery's `widget-finish-*`; every screenshot looked at. The README's card picture shows two finishes now (plum with Glow, the row in teal with Aurora), regenerated.
- **Left to ask** (Open 33): the default colour, and a «Content» group of switches. On a phone: the finishes beside the sisters' cards on one home screen.

### 16 Dec 2026 — The card's two switches (owner: "1. Restiamo sul blu 2. Ok per gli interruttori entrambi accesi", on Open 33)

- **Open 33 answered**: (a) a new card stays blue, as ADR 0004 says; (b) the «What it says» group, two switches, both on: **your streak** and **the date**.
- **Built**: `WidgetLook.showStreak`, `showDate` (`streak_<id>`, `date_<id>` in the `widgets` file, a card placed before reads both on); `CardSpec.showStreak`, `showDate`, read by `CardFit` alone: off, the tall card drops the line and the row its streak's column, and what they leave goes to the tiles (a four-by-one row with no streak column shows each word's five tiles where it showed the day's one); on, the plan is exactly the one before (`CardFitTest`, at every reference grant). The page's group sits after the finish, before the reset (`WidgetConfigScreen`, its own switch row: `:widget` reaches no feature). Strings: What it says / Che cosa dice / Qué dice; Your streak / La tua serie / Tu racha; The date / La data / La fecha, each with its line.
- **Not built, on purpose**: a card of one language, or the languages chosen (the card is «how today stands in each language»).

### 16 Dec 2026 — A card's languages (owner: "Tutte e due", on Open 34; asked first: "Tu pensi serva un altro widget, onestamente? Oppure riguardo la lingua hai qualcosa che vorresti proporre?")

- **Open 34 answered**: both proposals taken. This entry is (a); (b), the second card, has its own below.
- **Built**: `WidgetLook.languages` (`languages_<id>`, written in the game's order and never empty: a card placed before reads the three); `TodayWords.streaks` (every language's streak) and `TodayWords.on(chosen)`, the day as the card tells it, read by `TodayCardContent` alone; `CardSpec.languages` (one to three), so every form divides its room by the rows it has: one language on a four-by-two reaches the largest tile (28 dp), two on a row stand in two columns. The settings page's «Its languages» group (Its languages / Le sue lingue / Sus idiomas, with its line), after the finish: a box a language, the last ticked disabled, so a card always says something.
- **Decided in building**: where the game language is not among the card's, the first of them leads it, in bold, and its streak is the card's («3 days in a row in English»): a card of the language being learnt says that language's run, not one it does not show.

### 16 Dec 2026 — The notebook card (owner: "Tutte e due", on Open 34)

- **Open 34 (b)**: the second card, «A word from your notebook», built as §7.9 says. `docs/adr/0004-home-screen-card.md` amended (decision 2, one card, now two; decision 10).
- **Built**: `NotebookPick` and `NotebookFit` (`:core:domain`, `NotebookCardTest`); `NotebookDoor` (`:core:data`, the card's two doors, `NotebookDoorTest`); the shell opening them over the start page (`MainActivity`, `ThatsTheWordRoot`: `NotebookKey` now carries a language and a word; `ShellViewModel.openReview`); the notebook opened on a word once (`NotebookViewModel.openOn`); in `:widget` the card (`NotebookCard`, its receiver, `widget_notebook_info.xml`, its static preview), `CardKind`, `NotebookCardDay`, the loader's notebook day (the meaning from `Lexicons`, the words due from `Review.due`), `HomeCards` a household of two (ids, redraws, the alarm disarmed only with the last card of either kind), `WidgetUpdater` listening to the notebook too, both picker previews published, `measureBlock` (lines and their real height, as a `TextView` lays them out), the settings page's «Its language» for this card (the game language's, with which it is now, or one named) in place of the languages and the switches, the preview drawing either card (`CardContent`).
- **Decided in building, within the proposal**: (1) a word due for review is never shown (its answer is the review's), so the review line counts them and a touch opens the review; (2) the word changes once a day, in turns, never twice running; (3) the eyebrow and the review line are the first given up where the card is short, the word and its translations the last; (4) a review line with no word due any longer opens the notebook on the language instead of an empty review; (5) the picker's sample is a word of another language than the interface's (*città* under English, *city* under Italian and Spanish), its meaning a sample's, in the card's own resources.
- **Checked**: nothing cut at every grant from two cells, in the three languages and at 1.3 and 2 times the text size, every line 5% wider (`NotebookCardTest` in `:widget`); the gallery `widget-notebook*` looked at; the README's card picture shows the second card under the first, regenerated.
- **On a phone**: the card beside «Today's word»; the touch into the notebook and into the review; midnight with the card alone on the home screen.

### 16 Dec 2026 — The guide (owner: "Passa alla guida. Una guida chiara e con immagini di esempio.")

- **Built** as §7.10 says, in the family's shape (a module of its own, a card first in Settings, chapters of prose and features, examples drawn by the app's own components and captioned), the game's examples marked by its engine on real words of each interface language. `:feature:guide` joins the build (§2); the shell's `GuideKey` above Settings; `GameIcons.Guide`, the card's drawing.
- **Decided in building**: (1) how to play stays in Settings under the guide's card, the owner's (Open 17), as the quick reminder and the way back to the guided game; (2) the Ladder's example is one the Ladder could draw (at most two letters in place), and the first example words were changed for it (*plane*, *piana*, *calmo* broke the rule or were not words to find); (3) no README picture: the set stays small, the guide is in its features' list.
- **Not yet**: a door from the first run (the onboarding is the owner's next request, and the guide's place in it is asked there).

### 16 Dec 2026 — The first run beside the family's (owner: "Si, passa all'onboarding")

- **Compared** with the sisters' first runs (one's of 18 Oct 2026, the other's of 12 Nov 2026). The game's is already in the family's frame: one page at a time, its words centred above one wide button always in the same place, the quiet way past under it, a slide of a sixth and a fade (a fade alone under reduced motion), the system's way back, the welcome with the name, its line and three promises in words, «Step 2 of 3» heard on each heading, a centred column on an open foldable.
- **Built**: the guide's door from the first run, as one sister has it on its first-day card: the guided first game's end card offers «Read the guide» / «Leggi la guida» / «Lee la guía», quiet, under «Start playing», opening the guide in the game's place (`EndCard`, `GameRoute.onOpenGuide`; `GameScreenTest`: offered at the guided game's end, and nowhere else).
- **The guide and Open 17**: the owner chose on 13 Nov 2026 «the guided first game, and a short How to play card first in Settings; no guide» (`docs/planning/01-2026-11-12-to-13.md`, «Phase 7: first run, settings and sound», Open 17). The guide of 16 Dec 2026 changes that answer at the owner's request («Passa alla guida»); how to play stays, under the guide's card.
- **Asked** (Open 35): the row of tiles that says where the run stands, and the notifications in the run.

### 16 Dec 2026 — The first run's two departures kept (owner: "1. Tienila 2. Lascialo così", on Open 35)

- **Open 35 answered**, both proposals taken: (a) the row of small tiles that says where the run stands stays, the game's own touch, its words for TalkBack on each heading as the family's; (b) no notifications in the run: the daily reminder stays off until turned on in Settings, which asks for the permission then and only then (Open 15 unchanged). Nothing to build: the first run is as it was, with the guide's door at the guided game's end.

### 16 Dec 2026 — The review of the branch, its findings fixed (owner: "Sistema i due problemi da correggere e anche tutti i punti minori")

- **The notebook card at the day's limit**: with the twenty reviews of the day done and every word left due, the card said «Today they are all for review · 0 words to review today» and opened the start page. Now `Review.heldBack` counts the words the limit holds back, and `NotebookMessage` (`:core:domain`) decides what the card says without a word: «Today's review is done» / «Il ripasso di oggi è fatto» / «El repaso de hoy está hecho», with «N words come back tomorrow»; and «No word to show today» where the words have nothing to say and none is due. §7.9 changed in place.
- **The card's settings preview**: choosing the notebook card's language kept the preview on the word of the language it opened with. The settings read the card's day again as its language changes, with the look chosen on the page (`WidgetModelLoader.load(chosen)`), not the one still on its way to the store.
- **Never the same word two days running, as words come in**: a player of every day meets a word a day, so the number of words, and the turn, changed daily, and yesterday's word came back about once in as many days as words. `NotebookPick` now works yesterday's word out again from the notebook (a week back) and takes the next where the draw would repeat it (`NotebookCardTest`, a word met every day for 55 days).
- **The guide's examples by the domain alone**: the keyboard by `Feedback.keyboard`, the shared text by `ShareText.word` (the function `ShareText.of` now writes a game's with), the symbols by `ShareText.symbol`; the guide's own copies of those rules are gone.
- **The guide's data paragraph**: «Your games, your notebook and your settings stay on the phone», right before the backup's paragraph, came near the phrasing CLAUDE.md rules out; now «It keeps your games, your notebook and your settings on the phone» in the three languages.
- **Small things**: Settings' sections arrive one step after the guide's card, not with it; two `if` broken over lines by the formatter written as `when`; `GridsViewModelTest` awaits the state with the tip said (the set and the tip reach the page by two flows, and a loaded run caught the set first: red once in this review, green three in three alone).

### 16 Dec 2026 — The start page that did not open (owner: the debug-signed release of this branch, on a tablet, «Cannot create an instance of class b11» at the end of the first run)

- **What it was**: `b11` was `HomeViewModel` (the run's own R8 mapping, `pg_map_id` 1bd40dec…). In that CI run (49920068389, the pull request's) KSP wrote nothing for `:feature:home`'s release (`compileReleaseJavaWithJavac NO-SOURCE`), with no error: the app's component was assembled without the start page's view model, so Hilt did not know it and the plain factory failed. The push's run of the same commit (49919496603) had it, and its APK opens. Nothing in the old data was at fault: a fresh install crashes too, at the end of the first run, where the start page opens.
- **Measured**: `--rerun-tasks` on every KSP task, the build parallel, wrote nothing for `HomeViewModel` two runs in four (once nothing for `:widget`'s entry point), with KSP incremental or not; four in four clean with `--no-parallel`. KSP2 runs inside Gradle's process, and two of its runs side by side can leave one empty.
- **Built** (`build-logic`): `kspOneAtATime`, applied by the Hilt and Room conventions: every KSP task takes its turn at one shared build service (`maxParallelUsages` 1), everything else stays parallel; six runs in six clean after it. And `KspOutputCheck`, after every variant's KSP run: each class under `@HiltViewModel`, `@EntryPoint`, `@AndroidEntryPoint`, `@HiltAndroidApp`, `@Module`, `@Database` or `@Dao` must be named by a generated file, or the build fails naming them (checked the other way round, pointed at an empty folder: it names `:core:data`'s database, DAOs and modules). A run like the tablet's now fails in CI instead of making an APK.

### 17 Dec 2026 — The card's colours on one row (owner, from the phone: "nelle impostazioni dei widget i sette colori vanno a capo su due righe. Dovrebbero stare su una riga come nelle altre app con lo stesso layout")

- **What it was**: the colour strip was padded 16 dp and 12 dp inside its group, so it had the window less 60 dp and needed 396 dp for seven 48 dp targets; the owner's phone is 384 dp, where the comment said seven fit. The family's strip is padded 10 dp and 2 dp.
- **Built**: the strip starts 12 dp in and runs to the group's edge (the last target's own air is the margin): seven fit from a 380 dp window. The radio and box rows of the page start 4 dp in instead of 8, so the radio's circle and the first disc both stand 18 dp from the group's edge, and the text after them 52 dp, as on the family's page. `WidgetConfigScreenTest` lays the page out at 384 dp in Italian and wants the seven on one row; at 360 dp they are still four over three.
- **Asked** (Open 36): the found tiles on a coloured card, and the default colour.

### 17 Dec 2026 — The light tiles and the clay card (owner: "Applica le caselle chiare sugli sfondi scuri, e metti Terracotta come colore predefinito della card", on Open 36; asked first whether the clay is honestly better than the blue)

- **The found tiles** (`CardPalette.found`, `TilesPainter`): on a dark ground (a colour, the dark card, see-through over a dark wallpaper) a word found's five tiles are filled with the right place's light tone, `FeedbackColors.RightPlaceRim` (`#9DB0EA`), with no rim; on a light ground they keep the ink blue. 5.3:1 on the blue (1.05 before, the fill alone), 3.7 at the least (teal); `ContrastTest` holds 3:1 on the seven colours, `WidgetFinishTest` on every shade a finish paints over the seven and over every dark dress's surface. `CARD_TILE_RIM_ALPHA` is gone. The start page and the game keep the ink blue with its rim: there the tiles carry letters.
- **The clay by default** (`WidgetLook.cardColor`): a new card, and the notebook card, wear the clay; the picker's static preview with them (`widget_preview_card`, the found tile's drawable without its rim, `WidgetProviderTest`). Cards already placed keep the colour they were given. Why, as said to the owner: on the warm ground the blue tiles stand apart by their hue as well as their light, the clay is the nearest of the seven to the app's berry after the plum (56° against the blue's 85°), and a game's card can be warm; the amber disc is warm on warm there, and still 5.1:1. This changes Open 33's blue (16 Dec 2026), at the owner's word. ADR 0004, decisions 1 and 3, amended.
- The README's card picture drawn again.

