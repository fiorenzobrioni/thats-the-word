<div align="center">

# 🔤 That's The Word

**One word a day. Three languages. Played on your phone, sent nowhere.**

Find the hidden word in six attempts, in Italian, English or Spanish: as a calm daily pastime,
or to practise a language you are learning, with its meaning in your own language when the game
ends. Free and open source, no account, no ads, no tracking, and no permission to use the
internet at all.

![Platform](https://img.shields.io/badge/platform-Android-7E1D68?labelColor=FCFAF6)
![Release](https://img.shields.io/github/v/release/fiorenzobrioni/thats-the-word?label=release&labelColor=FCFAF6&color=7E1D68)
![CI](https://img.shields.io/github/actions/workflow/status/fiorenzobrioni/thats-the-word/android-ci.yml?branch=main&label=CI&labelColor=FCFAF6&color=7E1D68)
![License](https://img.shields.io/badge/license-GPL--3.0--or--later-007DB6?labelColor=FCFAF6)
![minSdk](https://img.shields.io/badge/minSdk-34-70569C?labelColor=FCFAF6)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4-F1A000?labelColor=FCFAF6)
![Compose](https://img.shields.io/badge/UI-Compose%20Material%203-007DB6?labelColor=FCFAF6)
![Internet](https://img.shields.io/badge/INTERNET%20permission-none-7E1D68?labelColor=FCFAF6)

</div>

> **Status: in the making.** The foundations are laid (Phase 0), the words are made (Phase 1),
> the game's rules are written and tested (Phase 2); the game, the start page, the practice of
> a language (hints, meanings, the notebook), your progress, your data and sharing, the first run
> with its guided first game, settings, the sounds, the daily reminder and the home-screen cards
> are built (Phases 3 to 7b), with the accessibility pass and a faster start (Phase 8), and have
> been looked at on a phone. The ways to play planned for later versions are built too, ahead of
> the first release: Translate, Review and Bridge (Phase 10), the Ladder, Several grids and words
> of four to seven letters (Phases 11 to 13), these last three with their attempts still to be
> tuned by playing. There is nothing to install yet: see [Roadmap](#roadmap).

## What That's The Word is

You know the feeling: the word is right there, on the tip of your tongue, and then it comes.
"That's the word." The name is that moment, the best one in the game, and the line the game
greets every word found with: *Ecco la parola* in Italian, *Esa es la palabra* in Spanish.

Every day there is a word to find, the same for everyone, one for each language. Each guess must
be a real word; each letter then says whether it is in the right place, somewhere else in the
word, or not in it at all, by its colour and by its shape, never by colour alone. Six attempts,
one word.

What sets the game apart is the other language. Choose to play in a language that is not your
phone's, and the game turns into practice: a few hints, each paid with an attempt, the meaning
and the translation of every word in your own language when the game ends, and a notebook that
keeps the words you met. It is a vocabulary exercise, not a language course, and it says so.

## Screenshots

<table>
  <tr>
    <td align="center" width="33%"><img src="docs/screenshots/home.png" width="250" alt="The start page on Friday 13 November: the name in wide capitals, then today's word in each language, Italian under way with an amber disc, English found in four with an ink square, Spanish waiting with an empty frame; the card of today's word, number 13, its five tiles in ink blue and the line Found in 4 attempts of 6; at its foot the streak, 6 days in a row, each word found on its own day"><br><sub><b>The start page</b>: today's word in three languages</sub></td>
    <td align="center" width="33%"><img src="docs/screenshots/game.png" width="250" alt="Today's English word, two rows in: GREAT with R in its place as an ink square, E and A elsewhere as amber discs, G and T sunk; TRACE with R, A and E in their places; B R A being typed in the third row; under the grid the key of the three marks; the keyboard below with E, R and A in ink, the letters not in the word faded"><br><sub><b>The game</b>: each mark by colour and by shape</sub></td>
    <td align="center" width="33%"><img src="docs/screenshots/word-found.png" width="250" alt="Today's Italian word found from an English phone in three attempts: TORTA, PASTA, CITTA; under the grid the line That's the word.; the card with the word written città, Found in 3 attempts of 6, its translation city, town, Kept in your notebook, and the milestone Your first word found in another language"><br><sub><b>That's the word.</b> Its meaning in your language</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/hints.png" width="250" alt="A Spanish word from an English phone, in the dark theme: two rows played, NUBES with B in its place, its ink square rimmed in light blue, and CARTA with A and R elsewhere; the last row spent on a hint, the translation tree; in the keyboard's place the three hints, Translation taken, Meaning and A letter for one attempt each, under the line Each costs an attempt: a row of the grid is spent"><br><sub><b>Hints</b>, each paid with an attempt</sub></td>
    <td align="center"><img src="docs/screenshots/guided.png" width="250" alt="The first game: REACT against the hidden word, R elsewhere, E, A and T in their places, C not in the word; under the grid each mark is explained beside its tile: Square, in ink: the letter is in its place. Round, in amber: in the word, but somewhere else. Sunk: the letter is not in the word."><br><sub><b>A first game that teaches</b>, one rule at a time</sub></td>
    <td align="center"><img src="docs/screenshots/calendar.png" width="250" alt="The calendar of November 2026: 10 words found, 2 missed, 1 of them caught up later; the days from the 1st to the 13th as tiles, found in ink blue, missed sunk, the 5th caught up later with a dot, the 7th not played in a frame; the days still to come faded; then the key, and free play with its levels below"><br><sub><b>The calendar</b>: every daily, played or still to play</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/notebook.png" width="250" alt="The notebook, 7 words: città, city, town, found on 13 November; torta, cake, pie, tart, kept by hand; árbol, tree, found with hints; fiume, river; nubes, cloud, missed; porta, door, goal; playa, beach, strand; each with its language and how it was met, a search field and two rows of filters above them, All, Italian, Spanish, then All, Missed, With hints, Kept by hand"><br><sub><b>The notebook</b>: the words you met, and what they mean</sub></td>
    <td align="center"><img src="docs/screenshots/progress.png" width="250" alt="Your progress in English, the daily word: 10 found out of 12, 83% of the daily words found, a current streak of 6 and a longest of 6; where the attempts went, three in three, four in four with the latest game marked, three in five, two not found"><br><sub><b>Your progress</b>, every number with its line</sub></td>
    <td align="center"><img src="docs/screenshots/widget.png" width="250" alt="The home-screen card on a wallpaper: at four by two on clay, Today's word number 13 on Friday 13 November, English found in 4 as five light blue squares, Italian under way with an amber disc, Spanish waiting with empty frames, 6 days in a row in English; two smaller cards side by side, in plum with a glow from its upper corner and on a light ground; a one-row card in teal washed with a second hue, its aurora, with the streak's 6 in a row; under them the second card in green glass, From your notebook, Italian: città, city, town, its meaning, and 3 words to review today"><br><sub><b>Two cards for the home screen</b>: today's word, and a word from your notebook</sub></td>
  </tr>
</table>

Drawn by the app's own screens from sample games on Friday 13 November 2026, in English (the
app also speaks Italian and Spanish). The phone's status bar is not in the pictures; the card is
drawn by Glance as a launcher draws it, on a stand-in wallpaper. The command that redraws them is
in [Build](#build).

## Features

What the game does, as it is built today ([VISION.md](./VISION.md) has the full scope):

- 📅 **The daily word**, the same for every player and one for each language, from the date
  alone: no server, nothing to download. It changes at your midnight.
- 🗓️ **The archive**: a calendar of every daily from the first one to today, each marked solved,
  missed or not played; play the ones you missed.
- ♾️ **Free play**, as many games as you like, at the level you choose: Base, Intermediate,
  Advanced or Complete. And at the length you choose: five letters, or four, six or seven, one
  length or several together, each language with its own choice. Six attempts as ever, seven
  for a word of four letters.
- 🧠 **The Hard option**: every clue you found must be used in the next guesses.
- 🌍 **Three languages to play in, three to read in**: Italian, English and Spanish, chosen apart.
  Italian accents and Spanish accents are ignored as you type and shown when the game ends;
  the Spanish ñ is a letter of its own, with its own key.
- 🎓 **Practice in a foreign language**: a translation, a definition or a letter as hints; the
  meaning, the translation and the written form of every word at the end; games with hints
  still keep your streak, and are counted apart.
- 📒 **The notebook**: the words you met, with their translation, language and date, searchable
  like a small dictionary of your own, filtered by how you met them; any word taken out, and
  brought back; a search that also finds the game's words you have not met yet, to add.
- 🔁 **Translate**: a word in your own language, to find in the one you are learning, at your
  level, in four attempts.
- ⏳ **Review**: the notebook's words in the language you are learning come back to you, the day
  after you met them, then at growing intervals up to four months, each to find again from what
  it means; found once more after four months, a word is learned and comes back no more. Twenty
  at most a day, no reminder, and nothing counted against you.
- 🌉 **Bridge**: one meaning, a word in each of your languages (*zio*, *uncle*, *tío*), each in
  its own grid, of its own length. Two languages or all three; every word found helps with the
  others.
- 🪜 **The Ladder**: five words on one pool of eighteen attempts. Each word found is the first
  row of the next.
- 🧩 **Several grids**: two words on seven attempts, or four on nine. Every word you type is
  played in every grid still open, and each key shows its mark in each grid.
- 📈 **Progress**: statistics per language and mode, free play's words counted by their length,
  a streak per language, and milestones that recognise steadiness and learning. Nothing to
  unlock: recognition, never a key.
- 📤 **Share a result** without giving the word away, in the game's own look.
- 💾 **Your data**: a backup file of your games, notebook and milestones, to keep or to move;
  and the notebook as a table, for a spreadsheet or a flashcard app.
- 🎓 **A first game that teaches**: the rules said one at a time, the moment they happen, never a
  page of instructions.
- 📖 **A guide for later**: every part of the game, from the marks to the ways to play, shown
  with the game's own tiles and keys on real words. In Settings, for the day a question comes.
- 🏠 **Two cards for the home screen**: each language's word of today, drawn as the game draws it,
  and your streak, at any size, in the languages you choose; and a word from your notebook, a new
  one each day, with what it means in your language. A touch opens the word. They change after a
  game and at midnight, never on a timer, and wear the family's colours and finishes.
- 🔔 **A daily reminder, if you want one**: one quiet notification at your hour, only while the
  day's word is still to find.
- ✨ **Made to feel good**: tiles and keys with a thickness, a movement for every key moment,
  discreet haptics and sounds, each with its own switch; a word and what it means set in a serif,
  as a dictionary prints them; light and dark, the family's dresses and typefaces.
- 🤝 **For every player**: shapes as well as colours, TalkBack throughout, told how each
  game ended and what it reached, with every way to play walked by what TalkBack hears in the
  tests; text at twice its size, less motion on request, a centred column on an open foldable.

## Principles

| | |
|---|---|
| 🔒 **Offline and private** | no `INTERNET` permission: That's The Word sends nothing. The build fails if a network, location, advertising id, camera, microphone, contacts, accounts, storage or installed-apps permission appears |
| 🎯 **Few things, done very well** | each way to play polished before the next is begun |
| 🌍 **The other language is the heart** | playing in a language not your own without frustration, and leaving with something learnt |
| 📖 **Open** | the code under the GPL, the words from free and documented sources, rebuilt by a script in this repository, the APK built by CI |
| 🎨 **Its own identity** | its name, look, colours and word lists are its own, not taken from any existing game |
| 🔋 **Battery is a feature** | no service, no polling, nothing running while the game is not on screen |

## Install

Android 14 (API 34) or newer. There is no release yet: the first comes with 1.0 (see
[Roadmap](#roadmap)).

When it comes:

1. Download `thats-the-word-vX.Y.Z.apk` from the
   [latest release](https://github.com/fiorenzobrioni/thats-the-word/releases/latest).
2. Open it on the phone and allow installs from that source when Android asks.

**Verify the download.** Put the APK and its `.sha256` file in one folder and run
`sha256sum -c thats-the-word-vX.Y.Z.apk.sha256`. To check that the APK is genuine, compare its
signing certificate (`apksigner verify --print-certs`, or AppVerifier on the phone) with this
SHA-256 fingerprint:

```
14:D4:1B:20:DC:B0:B1:FC:DB:22:42:DE:0B:0C:3D:09:B5:55:07:7E:D5:4D:9B:34:13:F0:00:07:A3:D1:BE:4B
```

**Updates.** That's The Word has no network access, so it cannot check for updates. Use GitHub's
"Watch, Custom, Releases" notifications, or [Obtainium](https://github.com/ImranR98/Obtainium).
Every release will install over the previous one and keep your games and your notebook.

## Roadmap

The phased plan, with every decision and its reason, is in [PLANNING.md](./PLANNING.md) (the
closed periods in [docs/planning](./docs/planning/README.md)):

- **Phase 0**, foundations: the build, the design system, CI, the keys, the mark. *Done.*
- **Phase 1**, the words: three languages, their levels, meanings and translations, from free
  sources, measured before anything is drawn. *Done ([the report](./docs/words/README.md)).*
- **Phase 2**, the game engine: every rule, every edge case tested. *Done.*
- **Phase 3**, the game screen: the grid, the keyboard, the motion. *Done.*
- **Phase 4**, the start page, the daily word, the archive and free play. *Done.*
- **Phase 5**, practising a language: hints, meanings and the notebook. *Done.*
- **Phase 6**, progress, milestones, sharing and your data. *Done.*
- **Phase 7**, the first run (a guided first game), settings, sound and the daily reminder.
  *Done.*
- **Phase 7b**, the home-screen cards: today's word in each language and the streak, then a word
  from your notebook. *Done.*
- **Phase 8**, the accessibility pass, a faster start and these pictures. *Done.*
- **Phase 9**, the 1.0 release on GitHub. *To come.*
- **Phase 10**, the language modes: Translate, Review and Bridge. *Done.*
- **Phase 11**, the Ladder. *Built; its pool of attempts to be tuned by playing.*
- **Phase 12**, Several grids. *Built; its attempts to be tuned by playing.*
- **Phase 13**, free play at four to seven letters. *Built; its attempts to be tuned by playing.*
- **Phase 14**, the notebook completed: a word taken out, the review seen in it and ended for a
  word learned, filters, a file to take away, a search beyond it. *Built; to be looked at on a
  phone.*
- **Phase 15**, everything looked at again as one app: what TalkBack hears, every sentence in the
  three languages, the first page. *Built; to be looked at on a phone.*

Phases 10 to 13 were planned for the versions after 1.0 (the language modes for 1.1, the variants
for 1.2) and built before the release, which waits. One variant is still to come: a row in which
one mark is false.

## Build

Requires JDK 21 (the one bundled with Android Studio works) and the Android SDK.

```bash
./gradlew :app:assembleDebug        # app/build/outputs/apk/debug/app-debug.apk
./gradlew test                      # unit tests, every module
./gradlew :app:lintDebug            # lint, every module
./gradlew spotlessApply             # format the code
./gradlew :app:checkForbiddenPermissions
```

The words are rebuilt from their pinned sources by `tools/words/` (Python, nothing to install;
[its README](./tools/words/README.md)):

```bash
python3 tools/words/build.py           # fetch, build and write every word file and the report
python3 tools/words/build.py --check   # a second run must write the same bytes
```

The pictures above are redrawn from sample games, and only on request:
`./gradlew test -PupdateScreenshots`.

For an installable minified build to test with:
`./gradlew :app:assembleRelease -PsignReleaseWithDebugKey`. It is signed with the debug key
committed in `keystore/`, on purpose, so builds from CI and any machine share one signature.
Debug builds carry `applicationIdSuffix ".debug"` and install side by side with the release.

CI runs formatting, the permission check, the tests and lint **before** building the APKs,
so a red suite never produces an installable artifact. A `vX.Y.Z` tag runs the same gates,
then publishes the signed APK, its checksum and the R8 mapping, with the matching
[CHANGELOG.md](./CHANGELOG.md) section as the release notes.

## Tech stack

- **Kotlin** 2.4, **Jetpack Compose** with Material 3, Gradle 9.9 and AGP 9.5, minSdk **34**
  (Android 14), target and compile SDK **37**
- **Room** (games, the notebook, milestones), **DataStore** (settings), **Hilt**, **Coroutines**
  and **Flow**, **Navigation 3**, **Glance** (the home-screen cards)
- The game engine in pure Kotlin, apart from the interface, with a test for every rule
- The words built by a reproducible Python script from free sources, shipped as compact files
  read in place
- Compose UI tests with Robolectric, accessibility checks included, and the whole app walked from
  its first run by what TalkBack hears

```text
Compose UI → ViewModel → :core:data (Room, DataStore)
                      ↘ :core:domain (pure Kotlin: the rules, the daily word, streaks)
                      ↘ :core:words (the word lists, built by tools/words/)
```

## Project structure

```text
thats-the-word/
├── app/                    # Application, MainActivity, the shell, DI
├── core/
│   ├── model/              # pure Kotlin data classes
│   ├── domain/             # pure Kotlin: the game engine, the daily word, streaks, statistics
│   ├── words/              # the word files and their reader
│   ├── data/               # Room, DataStore, repositories
│   ├── reminder/           # the daily reminder: one inexact alarm, its notification
│   ├── designsystem/       # theme, tiles, keyboard, motion, sounds
│   └── testing/            # shared UI test helpers (accessibility, page walks)
├── feature/                # game, home, notebook, guide, progress, onboarding, settings
├── widget/                 # the home-screen cards (Glance)
├── build-logic/            # convention plugins, the forbidden-permission check
├── tools/                  # the words' script, the sounds' script, the launcher icon, the plan's index
└── keystore/               # the shared debug key (deliberately committed)
```

Each module joins the build with the phase that brings its first code. `:core:model` and
`:core:domain` are pure Kotlin: a class in them that needs a `Context` is in the wrong module.

## Project documentation

| File | Contents |
|---|---|
| [VISION.md](./VISION.md) | the product: principles, modes, practising a language, the words, identity, scope |
| [PLANNING.md](./PLANNING.md) | architecture, the game engine, the words, the look of the game, the phased plan and its decisions |
| [docs/planning](./docs/planning/README.md) | the closed periods of that plan's log, frozen, with an index of every section |
| [docs/adr/](./docs/adr/) | the architecture decision records |
| [docs/words](./docs/words/README.md) | the words: their sources, counts, levels, meanings in nine language pairs, sizes, and the samples a person reads |
| [CHANGELOG.md](./CHANGELOG.md) | what shipped, per version; a section is written before its tag |
| [CLAUDE.md](./CLAUDE.md) | the operating rules for AI-assisted development in this repo |

## The family

That's The Word is one of seven focused apps with the same look and the same rules:
[Chiaro](https://github.com/fiorenzobrioni/chiaro) (weather),
[Passo](https://github.com/fiorenzobrioni/passo) (step counter),
[Tempo](https://github.com/fiorenzobrioni/tempo) (clock and agenda),
[Tetto](https://github.com/fiorenzobrioni/tetto) (budget),
[Saldo](https://github.com/fiorenzobrioni/saldo) (personal finance) and
[That's The Number](https://github.com/fiorenzobrioni/thats-the-number), the number game it is
the twin of. The two are the family's games. Each stands alone.

## License

[GPL-3.0-or-later](./LICENSE) © 2026 Fiorenzo Brioni. The name *That's The Word* and its mark are
not covered by the licence.

[Google Sans](https://fonts.google.com/specimen/Google+Sans),
[Inter](https://github.com/rsms/inter) and
[Newsreader](https://github.com/productiontype/Newsreader) under the SIL Open Font License 1.1.
The word data comes from free sources (the Italian and Spanish Hunspell dictionaries, SCOWL,
wordfreq and Wiktionary), each credited with its licence. Full attributions in
[licenses/](./licenses/).
