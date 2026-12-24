"""Every file the words make, from the pinned sources (PLANNING.md §6, §11 Phase 1).

`run()` fetches what the cache lacks (and refuses a source whose content differs from its pin),
reduces Wiktionary once, builds each language's words, their glossaries in the nine pairs and the
daily schedules, and returns every file it would write, by path, as bytes: `write()` writes them,
`check()` compares them with the files in the repository.
"""

import collections
import dataclasses
import pathlib
import random

from . import (
    chosen, config, folding, frequency, glossary, lexicon, pack, register, report, schedule, scowl, sources, topics,
    wordnet, written,
)


@dataclasses.dataclass
class Built:
    files: dict  # path -> bytes
    words: dict  # language -> LanguageWords, of the shipped length
    glosses: dict  # (g, u) -> {display: Gloss}
    schedules: dict  # language -> list of keys
    dropped: dict  # language -> schedule words no longer solutions
    common_missing: dict  # language -> common words not accepted
    lengths: dict = dataclasses.field(default_factory=dict)  # (language, length) -> LanguageWords
    measured: dict = dataclasses.field(default_factory=dict)  # (language, length) -> the solutions' glossaries' bytes
    # (language, length) -> the keys a day may have
    pools: dict = dataclasses.field(default_factory=dict)
    # language -> how many words have a meaning chosen that waits for a person to read it
    waiting: dict = dataclasses.field(default_factory=dict)


NO_MEANING = "no meaning read as the same in Italian, English and Spanish (§6.4)"
TOO_RARE = "too rare, by its translations' frequency (§6.3)"


class Glosses:
    """The glossary's answers, each asked once: a solution's three meanings decide whether it is
    one, and the same answers are what the files keep."""

    def __init__(self, gl: glossary.Glossary):
        self.gl = gl
        self.cache: dict = {}

    def get(self, g: str, u: str, display: str, pos: tuple = ()) -> glossary.Gloss:
        key = (g, u, display, pos)
        if key not in self.cache:
            self.cache[key] = self.gl.gloss(g, u, display, pos)
        return self.cache[key]


def keep_plain(lw: lexicon.LanguageWords, glosses: Glosses, wikt) -> None:
    """Takes out of the solutions the words of a topic a daily does not open that no label of
    their own says (§6.2).

    A word whose meaning says the topic of sex itself, in any of the three languages: the word,
    its translations and its definitions are what the end card shows, and the editions leave
    whole words of the topic with no category (`register.of_sex`).

    And an Italian or a Spanish word whose English translation is a word of such a topic, or a
    coarse one. The topics are the English edition's alone: the Italian and Spanish ones file a
    body's part under anatomy and no further, so an Italian word's topic is read where its
    translation has it. The first translation two sources agree on is the word's first sense; a
    later one is another sense (a cat is not what its second translation is slang for).

    Counted with the labels' other words, never listed.
    """
    out = set()
    for s in lw.solutions:
        shown = [s.display]
        for u in config.LANGUAGES:
            x = glosses.get(lw.language, u, s.display, (s.pos,))
            shown += [*x.translations, x.meaning or ""]
        if any(register.of_sex(text) for text in shown):
            out.add(s.key)
            continue
        if lw.language == "en":
            continue
        x = glosses.get(lw.language, "en", s.display, (s.pos,))
        agreed = {c["word"] for c in x.candidates if len(c["sources"]) >= 2}
        first = next((t for t in x.translations if t in agreed and t.isalpha()), None)
        if first is None:
            continue
        entries = wikt.entries("en.en", "en", first)
        if lexicon.verdict(wikt, "en", first) == "C" or lexicon.delicate_first(entries):
            out.add(s.key)
    lw.solutions = [s for s in lw.solutions if s.key not in out]
    lw.unlisted += len(out)


def weigh(lw: lexicon.LanguageWords, glosses: Glosses, wikt) -> None:
    """Sets right the frequency of a solution whose letters spell something else too (§6.3).

    wordfreq counts letters, not words: *corea*, a dance of ancient Greece, has Korea's frequency;
    *tenia*, the tapeworm, that of a verb form typed without its accent; *henry*, the unit, Henry's.
    A level cut on such a number puts a word no one knows among the first a learner meets, and in
    the daily. For a word that shares its spelling (`lexicon.name_twin`, `form_twins`), its
    translations say how common the thing is: when the most frequent of them is more than
    `config.SHARED_GAP` below the word (ten times rarer), the word takes its frequency and its
    level. A common word keeps its own: *rosa* is read against *rose*, *porto* against *port*.

    The translations read are every one two sources agree on, in both other languages; in a
    language with none, those one source gives for the word's first sense. Languages do not
    count a thing alike (*sharp* is ten times *affilato*), so one rare translation lowers nothing
    while another is common. A translation wordfreq's list does not hold says nothing, nor does
    a name (a capital). One spelled as the word says nothing of a name when it is a name there
    too (*corea*, in Spanish), or when SCOWL lists the English name as the more common
    (*henry*); else it is the same word (*bonus*, *bikini*). With no translation to read, English
    asks SCOWL: where the name is the more common the word is Advanced at least, never a daily.
    """
    g = lw.language
    for s in lw.solutions:
        if not s.shares:
            continue
        named = "a name" in s.shares
        by_name = named and g == "en" and scowl.name_outranks(s.display)
        best = None
        for u in config.LANGUAGES:
            if u == g:
                continue
            x = glosses.get(g, u, s.display, (s.pos,))
            table = frequency.zipf_table(u)

            def read(c):
                word = c["word"]
                if not word.isalpha() or not word.islower():
                    return None
                same = glossary._fold(word) == glossary._fold(s.display)
                if named and same and (by_name or lexicon.name_twin(wikt, u, word)):
                    return None
                return table.get(word)

            agreed = [read(c) for c in x.candidates if len(c["sources"]) >= 2]
            given = [z for z in agreed if z is not None] or [
                z for z in (read(c) for c in x.candidates if c.get("first")) if z is not None
            ]
            if given:
                best = max(given + ([] if best is None else [best]))
        if best is not None and s.zipf - best > config.SHARED_GAP:
            s.counted, s.zipf = s.zipf, best
            s.level = config.level_of(g, s.zipf)
        elif best is None and by_name:
            s.level = max(s.level, 2)
            s.name_homograph = True


def keep_chosen(lw: lexicon.LanguageWords, glosses: Glosses, choice: dict) -> None:
    """Keeps as solutions the words whose card was read (§6.4): one meaning, the same in the three
    languages; each with what was chosen for it (`choose.py`, read by `chosen.py`): from here on the
    glossary says that of it, and nothing read through a translation's first sense."""
    missing = set()
    for s in lw.solutions:
        c = choice.get(s.display)
        if c is None or not c.read:
            missing.add(s.key)
            continue
        s.pos = c.kind
        for u in config.LANGUAGES:
            into = c.translations.get(u, [])
            found = glosses.get(lw.language, u, s.display, (s.pos,)).candidates
            glosses.cache[(lw.language, u, s.display, (s.pos,))] = glossary.Gloss(
                list(into), c.definitions[u], into[0] if into else None, found, s.pos
            )
    lexicon.without(lw, missing, NO_MEANING)


def keep_common(lw: lexicon.LanguageWords) -> None:
    """Takes out the words whose own frequency, once weighed, is too rare for any level."""
    lexicon.without(lw, {s.key for s in lw.solutions if s.zipf < config.MIN_ZIPF}, TOO_RARE)


def daily_pool(lw: lexicon.LanguageWords, choice: dict, about: topics.Topics) -> list:
    """The solutions a day may have: those of the daily's levels, but for a hard topic's (death,
    drugs, grave illness: `topics.py`) and those whose card a reader kept from the days
    (`Chosen.daily`), which free play alone gives."""
    return [
        s.key for s in lw.solutions
        if s.level in config.DAILY_LEVELS
        and choice[s.display].daily
        and (not choice[s.display].meaning or about.of(choice[s.display].meaning) == topics.PLAIN)
        and about.of_word(lw.language, s.display) == topics.PLAIN
    ]


def keep_most_frequent(lw: lexicon.LanguageWords) -> None:
    """Keeps the most frequent `config.MAX_SOLUTIONS` of a length."""
    cap = config.MAX_SOLUTIONS.get(lw.length)
    if cap is not None and len(lw.solutions) > cap:
        ranked = sorted(lw.solutions, key=lambda s: (-s.zipf, s.key))
        lexicon.without(lw, {s.key for s in ranked[cap:]}, f"beyond the {cap:,} most frequent of its length")


def record(g: str, u: str, gloss, pos: str | None) -> list:
    """A glossary record: the translations, the meaning, the word it was read through, and the
    part of speech in the interface language, when the meaning was read in the word's own."""
    label = config.PART_OF_SPEECH[u].get(pos) if pos and gloss.meaning and gloss.pos == pos else None
    return [gloss.translations, gloss.meaning or "", gloss.meaning_via or "", label or ""]


def asset(*parts: str) -> pathlib.Path:
    return config.ASSETS.joinpath(*parts)


def glossary_words(lw: lexicon.LanguageWords) -> list[str]:
    """The written forms a glossary describes: the solutions, every lemma among the accepted
    words the spelling dictionary knows, and every lemma such a form belongs to (of any length:
    *canti* → *cantare*)."""
    out = {s.display for s in lw.solutions}
    for key, forms in lw.displays.items():
        if key not in lw.spelling_keys:
            # A form only Wiktionary knows is accepted, but too rare to describe.
            continue
        for d in forms:
            if d in lw.lemmas:
                out.add(d)
            out.update(lw.lemma_of.get(d, ()))
    return sorted(out)


def forms_records(lw: lexicon.LanguageWords) -> dict:
    """Per accepted key, its written forms and the lemmas each is a form of, where that says more
    than the key itself (a lemma written as its key needs no record: its glossary is by key).

    A solution's own written form comes first in its record, the others after it in their order:
    the app reads a solution's display form there (PLANNING.md §4.1), and several lemmas can share
    a key (*citta* and *città*, *gatto* and *gattò*), the most frequent being the solution's. A key
    that is no solution's has its most frequent form first, for the same reason: a player who typed
    CITTA meant *città*."""
    solution_display = {s.key: s.display for s in lw.solutions}
    zipf = frequency.zipf_table(lw.language)
    records = {}
    for key in sorted(lw.accepted):
        displays = lw.displays.get(key, [key])
        own = solution_display.get(key) or min(displays, key=lambda d: (-zipf.get(d, 0.0), d))
        displays = [own] + [d for d in displays if d != own]
        items = []
        informative = displays != [key]
        for d in displays:
            lemmas = [x for x in lw.lemma_of.get(d, ()) if x != d]
            if lemmas:
                informative = True
            items.append([d] + lemmas)
        if informative:
            records[key] = items
    return records


def run(log=print, wikt=None) -> Built:
    wrong = sources.fetch(log=lambda *a: None)
    if wrong:
        raise SystemExit(
            "These sources differ from their pins: " + ", ".join(wrong) +
            ". Run `build.py fetch --repin " + " ".join(wrong) + "` to take the current ones."
        )
    wikt = wikt or lexicon.Wiktionary(log=log)
    glosses = Glosses(glossary.Glossary(wikt))
    files: dict = {}
    words, tables, schedules, dropped, common_missing = {}, {}, {}, {}, {}
    lengths, measured, pools = {}, {}, {}
    # A card chosen among the sources comes before one written for the game.
    choice = {g: written.read(g) | chosen.read(g) for g in config.LANGUAGES}
    about = topics.Topics(wordnet.read())
    days = schedule.days_needed()
    for g in config.LANGUAGES:
        for length in config.LENGTHS:
            lw = lexicon.build(g, wikt, length, log)
            keep_plain(lw, glosses, wikt)
            weigh(lw, glosses, wikt)
            keep_common(lw)
            keep_chosen(lw, glosses, choice[g])
            keep_most_frequent(lw)
            pools[(g, length)] = daily_pool(lw, choice[g], about)
            lengths[(g, length)] = lw
            measured[(g, length)] = sum(
                len(pack.table("glossary", g, 0, {
                    s.display: record(g, u, x, s.pos)
                    for s in lw.solutions
                    for x in [glosses.get(g, u, s.display, (s.pos,))]
                }, folding.LANGUAGE_CODE[u]))
                for u in config.LANGUAGES
            )
            log(f"{g}-{length}: {len(lw.solutions)} solutions described in the three languages")
        lw = lengths[(g, config.LENGTH)]
        words[g] = lw
        common = lexicon.read_list(f"common_{g}.txt")
        common_missing[g] = [w for w in common if folding.fold(w, g) not in lw.accepted]

        # The daily schedule is five letters' (1.0's daily): a schedule is frozen once written, so a
        # length's comes with the mode that plays its dailies, not before.
        daily_path = asset(g, "daily.bin")
        existing = pack.read_daily(daily_path.read_bytes(), g) if daily_path.exists() else []
        pool = pools[(g, config.LENGTH)]
        planned = schedule.extend(g, existing, pool, days)
        schedule.check_append_only(existing, planned)
        schedules[g] = planned
        dropped[g] = sorted({k for k in planned if k not in {s.key for s in lw.solutions}})
        # A day's word that left the solutions stays where it was, with its meaning. One that no
        # guess may be any more could not be typed on its day: no rule settles that, a person does.
        unplayable = [k for k in dropped[g] if k not in lw.accepted]
        if unplayable:
            raise SystemExit(
                f"{g}: {len(unplayable)} words of the daily schedule are no longer accepted as guesses. "
                "The schedule is append-only and the day could not be won: see tools/words/README.md."
            )
        files[daily_path] = pack.daily(g, config.LENGTH, planned)

        # Every shipped length's words, and one glossary for all of them: it is read by written
        # form, whatever the form's length.
        described: set = set()
        pos_of: dict = {}
        for length in config.SHIPPED_LENGTHS:
            lx = lengths[(g, length)]
            files[asset(g, f"accepted-{length}.bin")] = pack.accepted(g, length, lx.accepted)
            files[asset(g, f"solutions-{length}.bin")] = pack.solutions(g, length, lx.solutions)
            files[asset(g, f"forms-{length}.bin")] = pack.table("forms", g, length, forms_records(lx))
            described.update(glossary_words(lx))
            pos_of.update({s.display: (s.pos,) for s in lx.solutions})
        # A word of the schedule that left the solutions keeps its glossary entry.
        display_of = {s.key: s.display for s in lw.solutions}
        for k in dropped[g]:
            described.add(display_of.get(k, lw.displays.get(k, [k])[0]))
        described = sorted(described)
        for u in config.LANGUAGES:
            table = {}
            records = {}
            for d in described:
                # A guess that is no solution has no meaning chosen: what the interface's own
                # dictionary says of it, and its translations; never a translation's first sense.
                x = glosses.get(g, u, d, pos_of[d]) if d in pos_of else glosses.gl.gloss(g, u, d, through=False)
                table[d] = x
                if x.translations or x.meaning:
                    records[d] = record(g, u, x, pos_of[d][0] if d in pos_of else lexicon.word_kind(wikt, g, d))
            tables[(g, u)] = table
            files[asset(g, f"gloss-{u}.bin")] = pack.table("glossary", g, 0, records, folding.LANGUAGE_CODE[u])
            log(f"{g}->{u}: {len(records)} of {len(described)} words described")
    waiting = {g: sum(1 for c in choice[g].values() if not c.read) for g in config.LANGUAGES}
    built = Built(files, words, tables, schedules, dropped, common_missing, lengths, measured, pools, waiting)
    files.update(report.render(built))
    return built


def write(built: Built) -> None:
    for path, data in sorted({**built.files, **report.kept_out(built)}.items()):
        path.parent.mkdir(parents=True, exist_ok=True)
        if not path.exists() or path.read_bytes() != data:
            path.write_bytes(data)


def check(built: Built) -> list[pathlib.Path]:
    """The files whose bytes in the repository differ from a fresh build's."""
    return [p for p, data in sorted(built.files.items()) if not p.exists() or p.read_bytes() != data]


def sample(items, n: int, seed: str):
    items = sorted(items)
    return sorted(random.Random(seed).sample(items, min(n, len(items))))


def level_counts(lw) -> collections.Counter:
    return collections.Counter(s.level for s in lw.solutions)
