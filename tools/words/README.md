# tools/words: the words, made from free sources

That's The Word's words are generated, never edited by hand (PLANNING.md §6, CLAUDE.md). This
directory is the pipeline that makes them: Python 3.11 or later, its standard library alone,
nothing to install.

```bash
python3 tools/words/build.py
```

```bash
python3 tools/words/build.py --check
```

```bash
python3 -m unittest discover -s tools/words/tests -t tools/words
```

The first writes every file; the second rebuilds in memory and fails if a committed file differs
(a second run must write the same bytes); the third runs the pipeline's tests (the last of them
read the committed files, as the app will).

## What it does

1. **Fetch** (`pipeline/sources.py`): every source at a pinned version, checked against the
   SHA-256 of its content, into a cache outside the repository (`~/.cache/thats-the-word/words`,
   or `$THATSTHEWORD_WORDS_CACHE`; about 1 GB). A source whose content differs is refused.
2. **Reduce** (`pipeline/wiktionary.py`): the five Wiktionary extracts (5 GB of JSON) are read
   once and kept in the cache as what the game reads: single words of the three languages, each
   sense's gloss, tags, links and the lemma it is a form of, and the translation tables into the
   other two languages. About ten minutes, once.
3. **The words** (`pipeline/lexicon.py`): the accepted set (Hunspell expanded by
   `pipeline/hunspell.py` for Italian and Spanish, SCOWL for English, widened by Wiktionary's
   single words that people use), less what the labels refuse (`pipeline/register.py`); the written forms of
   each key form; the lemmas; the solutions and why each other lemma is kept out; the levels
   (`pipeline/frequency.py` reads wordfreq's data). For every length of `config.LENGTHS`.
4. **The glossary**. A solution says what was chosen for it: one meaning, the same in the three
   languages, read from `meanings/` (`pipeline/chosen.py`; see «The meanings» below); a word with
   none that is sure is no solution. A guess says what `pipeline/glossary.py` finds: its
   translations (agreed by two sources, or given by one table for the first sense) and what the
   interface language's own edition says of it.
   The translations also say two things of a solution (`pipeline/build.py`): its topic, read
   where its English translation has it and in the meanings' own words (`keep_plain`), and its
   frequency, when its letters spell a name or another word's form too (`weigh`).
5. **The daily schedules** (`pipeline/schedule.py`): append-only; the committed file is read
   first and no entry in it ever changes. A day's word that left the solutions keeps its day;
   the build stops if one could no longer be typed.
6. **The files** (`pipeline/pack.py`, its formats in `docs/adr/0003-words.md`) into
   `core/words/src/main/assets/words/`, and **the report** (`pipeline/report.py`) into
   `docs/words/`: the counts, the levels, the coverage, the sizes, the samples a person reads and
   the words a person decides on.

A build after the first takes about five minutes (every length from 3 to 8) and about 7.5 GB of
memory.

## The meanings

`meanings/<language>.jsonl` holds, a line a word, the meaning each solution has: WordNet's number
for it, a definition in each of the three languages, its translations, and how alike the
definitions are. It is written by a command run by hand, when a source or a rule of
`pipeline/choose.py`, `pipeline/topics.py` or the glossary changes, and committed:

```bash
python3 -m pip install -r tools/words/requirements-choose.txt
```

```bash
python3 tools/words/build.py choose
```

It needs that one package more: a small model (220 MB, fetched into the cache) that says how alike
two sentences are, on this machine, and writes nothing. The build never runs it.

A word is a solution once its card was read (ADR 0008). `choose` writes the cards unread, and keeps
those already read. Then:

```bash
python3 tools/words/build.py cards
```

deals the unread ones into files in the cache, a line a card; a reader answers beside each file with
a line for every card that is not right (the marks are in `pipeline/reading.py`), and

```bash
python3 tools/words/build.py read
```

takes the answers: a card with none is read; the others are mended with what other people wrote, and
dealt again, until none is left or nothing better exists.

A card with `"daily": false` is kept from the days, at the owner's word (ADR 0008, decision 10): the
word is a solution in every other way to play. Without the mark a card says nothing of it.

### The definitions written for the game

`meanings/written.txt` holds them, for the commonest words that no source says well: a line a
meaning, its words and its definition in each of the three languages (`pipeline/written.py`, which
checks every line: 100 characters at most, and no word of the line in any definition, since a
definition is a hint too). To add a word, add its line and rebuild.

## What a person writes

`lists/` holds the only words written by hand: `common_<language>.txt`, 200 common words a
language, lemmas and inflected forms, that must all be accepted (the build fails if one is not).

**There is no list of words to avoid** (PLANNING.md §6.2, ADR 0005 and 0006): the editions' own labels keep
a word out of the solutions, or out of the game, in `pipeline/register.py` (the labels, five
kinds: coarse, coarse on a condition, derogatory, and the topics, intimate and of sexual violence)
and `pipeline/lexicon.py` (what they decide), and a topic's place in WordNet's tree does in
`pipeline/topics.py`. None names a word to avoid; the report counts what they
keep out and never lists it, nor what any other filter keeps out (a word too rare may be of a hard
topic too); a test fails if `lists/` holds anything else, or if the report names one. A word wrongly kept or
wrongly let in is answered by a rule, never by a list.

To see why a word is in or out, read its entries as the rules do, in a Python shell from this
directory (`lexicon.Wiktionary()`, then `lexicon.editions`, `opening`, `coarse_share`, `refused`,
`labelled`), and keep what it prints out of the repository. The words the other filters kept out are
in the cache after a build, `review/<language>.txt`, a list a reason: they stay there.

The choices (the levels' thresholds, the daily's levels and seed, the epoch, the Spanish
dictionaries read, the lengths built and shipped, the meanings' length and words) are in
`pipeline/config.py`, each with its reason. Change one, rebuild, read the report and the samples,
and record it in PLANNING.md §15.

## The lengths

Every length in `config.LENGTHS` (3 to 8) is built with the same rules, measured in the report's
«The lengths», and shipped (`config.SHIPPED_LENGTHS`): `accepted-<n>.bin`, `solutions-<n>.bin`
and `forms-<n>.bin` per length, and one `gloss-<interface>.bin` for every length. Only five letters
have a daily schedule (`daily.bin`): a length's is written with the mode that plays its dailies,
and is append-only from its first build.

## When a source moves

kaikki.org republishes its Wiktionary extracts every week and does not keep the old ones. Once a
pinned extract can no longer be fetched (on a machine whose cache lacks it):

```bash
python3 tools/words/build.py fetch --repin wiktionary.en.en wiktionary.en.it wiktionary.en.es wiktionary.it wiktionary.es
```

prints the new checksums, to be written in `pipeline/sources.py` with the dump's date in
`ORIGINS`; then rebuild and read the report. Meanings and translations may change; a daily never
does (the schedule is append-only, and a word that left the solutions keeps its day and its
glossary entry, named in the report). If a day's word is no longer accepted at all the build
stops: the rule that refused it is read again, never the schedule edited.

## On Windows

`python`, not `python3`, and `python -X utf8` when the output is read in a console. The reports
are written with Unix line endings on every machine (`.gitattributes` keeps git from changing
them, so `--check` compares the same bytes).
