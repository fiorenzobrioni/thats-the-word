"""The words' report and the pages a person reads (PLANNING.md §6.7, §11 Phase 1).

Written by the pipeline, never by hand: `docs/words/README.md` (the sources, the counts, the
levels, the lengths measured, the coverage of the nine pairs, the sizes), `docs/words/samples/`
(50 words per pair, to be read before the owner's go), and `docs/words/review/` (how many lemmas
each filter kept out of the solutions, and the solutions weighed).

A word kept out of the solutions, or refused as a guess, is counted and never written, whatever
kept it out: a reason that says nothing of a word (too rare, no meaning read) keeps out words of a
hard topic too, which no label marks (§15, 14 Nov and 24 Dec 2026). Whoever changes a rule reads
the words themselves in the cache, outside the repository (`kept_out`).
"""

import collections
import datetime
import random

from . import config, folding, glossary, lexicon, schedule, sources, written

NAMES = {"it": "Italian", "en": "English", "es": "Spanish"}


def _pct(n: int, d: int) -> str:
    return f"{100 * n / d:.0f}%" if d else "–"


def _kb(n: int) -> str:
    return f"{n / 1024:,.0f} KB" if n >= 1024 else f"{n} B"


def _cell(text) -> str:
    return (text or "").replace("|", "\\|").replace("\n", " ")


def coverage(built, g: str, u: str, solutions) -> tuple[int, int, int, int]:
    table = built.glosses[(g, u)]
    tr = sum(1 for s in solutions if table[s.display].translations)
    agreed = sum(1 for s in solutions if table[s.display].agreed)
    me = sum(1 for s in solutions if table[s.display].meaning)
    either = sum(1 for s in solutions if table[s.display].translations or table[s.display].meaning)
    return tr, agreed, me, either


def render(built) -> dict:
    files = {}
    files[config.REPORT / "README.md"] = _readme(built).encode("utf-8")
    for g in config.LANGUAGES:
        for u in config.LANGUAGES:
            files[config.REPORT / "samples" / f"{g}-{u}.md"] = _samples(built, g, u).encode("utf-8")
        files[config.REPORT / "review" / f"{g}.md"] = _review(built, g).encode("utf-8")
    return files


def _readme(built) -> str:
    out = []
    w = out.append
    w("# The words: the report\n")
    w("Written by `tools/words/build.py` (PLANNING.md §6, §11 Phase 1): do not edit it by hand. It answers")
    w("VISION's questions 3 (the licences), 4 (the meanings' quality) and 5 (the size) with numbers;")
    w("the samples a person reads before the owner's go are in [`samples/`](samples/), and how many")
    w("lemmas each filter kept out of the solutions in [`review/`](review/). No list of words to avoid")
    w("exists: a word kept out, whatever the reason, is counted here and never named.\n")

    w("## The sources (VISION Q3)\n")
    w("Every source is fetched at the version below and checked against its SHA-256 before a build;")
    w("each licence is compatible with the app's GPL-3.0-or-later, and each source is credited in")
    w("`licenses/README.md` and, from the phase that draws it, in Settings, About.\n")
    w("| Source | Version | Licence | Used for |")
    w("|---|---|---|---|")
    for o in sources.ORIGINS:
        w(f"| [{o.name}]({o.home}) | {o.version} | {o.licence} | {o.note} |")
    w("\n<details><summary>The files and their checksums</summary>\n")
    w("| Key | File | SHA-256 of the content | Bytes |")
    w("|---|---|---|---|")
    for key, s in sources.SOURCES.items():
        w(f"| `{key}` | {s.url} | `{s.sha256}` | {s.size:,} |")
    w("\n</details>\n")

    w("## The words\n")
    w(f"Five letters, {config.ATTEMPTS} attempts (VISION §8). **Accepted** is every form a guess may be;")
    w("**refused** is what the spelling dictionaries or Wiktionary hold that no guess may be, because")
    w("most editions open it with a coarse sense, or most of its senses are coarse (in its own")
    w("language's edition, or in the editions together), or every edition opens it with a coarse or")
    w("derogatory one (an inflection with its lemma); **solutions** are the lemmas a game may hide")
    w("(§6.2), each with a whole definition in the three languages; the **glossary** describes the")
    w("solutions and every lemma a guess may be or belong to.\n")
    w("| | Accepted | from the spelling dictionary | from Wiktionary only | Refused | Solutions | Glossary words |")
    w("|---|---|---|---|---|---|---|")
    for g in config.LANGUAGES:
        lw = built.words[g]
        spelling = len(lw.spelling_keys)
        wikt_only = len(lw.accepted) - spelling
        described = len(built.glosses[(g, g)])
        w(f"| {NAMES[g]} | {len(lw.accepted):,} | {spelling:,} | {wikt_only:,} | {lw.refused:,} | {len(lw.solutions):,} | {described:,} |")
    w("")
    w("**The common words that must be accepted** (`tools/words/lists/common_*.txt`, 200 a language,")
    w("lemmas and inflected forms): ")
    parts = []
    for g in config.LANGUAGES:
        missing = built.common_missing[g]
        n = len(lexicon.read_list(f"common_{g}.txt"))
        parts.append(f"{NAMES[g]} {n - len(missing)} of {n}" + (f" (missing: {', '.join(missing)})" if missing else ""))
    w("; ".join(parts) + ".\n")

    w("### What keeps a lemma out of the solutions\n")
    w("Each lemma of the right length is checked in this order; the first reason that holds keeps it")
    w("out. The labels come first, so a word they keep out is counted under no other reason. The words")
    w("themselves are not written in the repository: a build leaves them in the sources' cache.\n")
    reasons = sorted({r for g in config.LANGUAGES for r in built.words[g].excluded})
    w("| Reason | " + " | ".join(NAMES[g] for g in config.LANGUAGES) + " |")
    w("|---|" + "---|" * len(config.LANGUAGES))
    w(f"| {lexicon.LABELLED} | " + " | ".join(f"{built.words[g].unlisted:,}" for g in config.LANGUAGES) + " |")
    for r in reasons:
        w(f"| {r} | " + " | ".join(f"{len(built.words[g].excluded.get(r, [])):,}" for g in config.LANGUAGES) + " |")
    w("")

    w("## The levels\n")
    w("By the solution's Zipf frequency in wordfreq (§6.3): Base from "
      + ", Intermediate from ".join(
          f"{t}" for t in config.LEVEL_THRESHOLDS["it"][:2]
      ) + f", Advanced from {config.LEVEL_THRESHOLDS['it'][2]}, Complete below. Cumulative (§15 Open 12): a level")
    w("plays its own words and those of the levels before it. The daily pool is Base and Intermediate,")
    w("less the words of a hard topic (death, drugs, grave illness: `topics.py`).\n")
    w("| | " + " | ".join(config.LEVEL_NAMES) + " | Daily pool |")
    w("|---|" + "---|" * (len(config.LEVEL_NAMES) + 1))
    for g in config.LANGUAGES:
        c = collections.Counter(s.level for s in built.words[g].solutions)
        cells = [f"{c[i]:,}" for i in range(len(config.LEVEL_NAMES))]
        w(f"| {NAMES[g]} | " + " | ".join(cells) + f" | {len(built.pools[(g, config.LENGTH)]):,} |")
    w("")
    w("Examples, the most common of each level:\n")
    for g in config.LANGUAGES:
        sols = built.words[g].solutions
        line = []
        for i, name in enumerate(config.LEVEL_NAMES):
            top = sorted((s for s in sols if s.level == i), key=lambda s: (-s.zipf, s.display))[:6]
            line.append(f"{name}: " + ", ".join(f"*{s.display}*" for s in top))
        w(f"- **{NAMES[g]}**. " + "; ".join(line) + ".")
    w("")

    w("### A frequency that is not the word's\n")
    w("wordfreq counts letters, not words: a word also written as a name (*corea*, *henry*) or as a")
    w("form of another word (*tenia*, typed for *tenía*) has their frequency, and a level cut on it")
    w("would put a word no one knows in the daily. Such a word is weighed against its translations")
    w("(§6.3, `build.weigh`: every one two sources agree on, in both other languages; in a language")
    w(f"with none, those one source gives for its first sense): when the most frequent of them is more than {config.SHARED_GAP:g}")
    w("below it (ten times rarer), the word takes that frequency and its level; a common word keeps")
    w("its own (*rosa* against *rose*, *porto* against *port*). A form is weighed only when the other")
    w("word is about as frequent as it. With no translation to read, English asks SCOWL, which lists")
    w("names and words apart: where the name is the more common, the word is Advanced at least.")
    w("Every length together; the words are in [`review/`](review/).\n")
    w("| | Solutions | Also a name | Also a form | Lowered | of them out of the daily | By SCOWL (English) | The most frequent lowered |")
    w("|---|---|---|---|---|---|---|---|")
    for g in config.LANGUAGES:
        sols = [s for n in config.LENGTHS for s in built.lengths[(g, n)].solutions]
        lowered = sorted((s for s in sols if s.counted is not None), key=lambda s: (-s.counted, s.display))
        left = [s for s in lowered if config.level_of(g, s.counted) in config.DAILY_LEVELS and s.level not in config.DAILY_LEVELS]
        top = ", ".join(f"*{s.display}* ({s.counted:.1f} → {s.zipf:.1f})" for s in lowered[:6])
        w(f"| {NAMES[g]} | {len(sols):,} | {sum(1 for s in sols if 'a name' in s.shares):,} "
          f"| {sum(1 for s in sols if 'a form of another word' in s.shares):,} | {len(lowered):,} | {len(left):,} "
          f"| {sum(1 for s in sols if s.name_homograph):,} | {top} |")
    w("")

    w("## The lengths (for 1.1 and 1.2)\n")
    w("Every length the later versions may play (VISION §8: Bridge in 1.1, variable length in 1.2),")
    w("built with the same rules and shipped in the app already (§15, 14 Nov 2026); five letters are")
    w("1.0's game and have its daily schedule. The glossary column is the solutions' meanings and")
    w("translations in the three interface languages (the glossary files hold them with every guess's")
    w("lemma, all lengths together).\n")
    w("| | Letters | Accepted | Refused | Solutions | Daily pool | Solutions' glossaries |")
    w("|---|---|---|---|---|---|---|")
    for g in config.LANGUAGES:
        for length in config.LENGTHS:
            lw = built.lengths[(g, length)]
            pool = len(built.pools[(g, length)])
            shipped = " (1.0's game)" if length == config.LENGTH else ("" if length in config.SHIPPED_LENGTHS else " (not shipped)")
            w(f"| {NAMES[g]} | {length}{shipped} | {len(lw.accepted):,} | {lw.refused:,} | {len(lw.solutions):,} | {pool:,} | {_kb(built.measured[(g, length)])} |")
    w("")

    w("## Two of the owner's ideas, measured\n")
    w("Asked by the owner on 14 Nov 2026 (PLANNING §15, «Three ideas»).\n")
    w("**At most so many solutions a length**, the most frequent kept ("
      + ", ".join(f"{k} letters {v:,}" for k, v in config.MAX_SOLUTIONS.items()) + "). What it leaves out:\n")
    w("| | " + " | ".join(f"{n} letters" for n in config.LENGTHS) + " |")
    w("|---|" + "---|" * len(config.LENGTHS))
    for g in config.LANGUAGES:
        cells = []
        for length in config.LENGTHS:
            lw = built.lengths[(g, length)]
            cap = config.MAX_SOLUTIONS.get(length)
            cells.append(f"{len(lw.excluded.get(f'beyond the {cap:,} most frequent of its length', [])):,}" if cap else "–")
        w(f"| {NAMES[g]} | " + " | ".join(cells) + " |")
    w("")
    w("**The part of speech beside the meaning**, in the interface language (sostantivo, noun,")
    w("sustantivo...), when the meaning was read in an entry of the word's own part of speech. The")
    w("share of five-letter solutions whose meaning carries it:\n")
    w("| Game → interface | With the part of speech |")
    w("|---|---|")
    for g in config.LANGUAGES:
        sols = built.words[g].solutions
        for u in config.LANGUAGES:
            table = built.glosses[(g, u)]
            n = sum(1 for s in sols if table[s.display].pos == s.pos)
            w(f"| {NAMES[g]} → {NAMES[u]} | {_pct(n, len(sols))} |")
    w("")

    w("## The meanings and translations (VISION Q4)\n")
    w("Each solution has one meaning, the same in the three languages (§6.4): WordNet's number for it,")
    w("written with what each language says of it in `tools/words/meanings/`. A **translation** is a word")
    w("of that meaning, marked *single* in the samples when no two sources agree on it; a **meaning** is a")
    w(f"whole definition written by people, at most {config.MEANING_MAX} characters, never cut. A word is a")
    w("solution once its card was read, one by one (ADR 0008); still to be read: ")
    w("; ".join(f"{NAMES[g]} {built.waiting[g]:,}" for g in config.LANGUAGES) + ".\n")
    w("| Game → interface | Solutions | Translation | of which agreed | Meaning | Either | Daily pool: translation | Daily pool: meaning |")
    w("|---|---|---|---|---|---|---|---|")
    for g in config.LANGUAGES:
        sols = built.words[g].solutions
        pool = [s for s in sols if s.level in config.DAILY_LEVELS]
        for u in config.LANGUAGES:
            tr, agreed, me, either = coverage(built, g, u, sols)
            ptr, _, pme, _ = coverage(built, g, u, pool)
            if g == u:
                w(f"| {NAMES[g]} → {NAMES[u]} | {len(sols):,} | (the same language) | | {_pct(me, len(sols))} | {_pct(me, len(sols))} | | {_pct(pme, len(pool))} |")
            else:
                w(f"| {NAMES[g]} → {NAMES[u]} | {len(sols):,} | {_pct(tr, len(sols))} | {_pct(agreed, len(sols))} | {_pct(me, len(sols))} | {_pct(either, len(sols))} | {_pct(ptr, len(pool))} | {_pct(pme, len(pool))} |")
    w("")

    w(f"For {len(written.lines()):,} meanings of the commonest words no source says well in the three languages, the")
    w("definitions are the game's own (`tools/words/meanings/written.txt`).\n")
    w("How long the solutions' meanings are, in characters:\n")
    w("| Interface | Shortest | Median | Longest |")
    w("|---|---|---|---|")
    for u in config.LANGUAGES:
        sizes = sorted(
            len(built.glosses[(g, u)][s.display].meaning)
            for g in config.LANGUAGES
            for s in built.words[g].solutions
        )
        if sizes:
            w(f"| {NAMES[u]} | {sizes[0]} | {sizes[len(sizes) // 2]} | {sizes[-1]} |")
    w("")

    w("## The daily schedules\n")
    w(f"Per language, {len(next(iter(built.schedules.values()))):,} dailies: ten years from the epoch,")
    w(f"{config.EPOCH.isoformat()} (§15, 23 Dec 2026). Append-only: a rebuild keeps every entry and only adds")
    w("(written anew before 1.0, each time the rules changed: §15, 14 Nov, 15 Dec and 23 Dec 2026; from")
    w("the 25th day alone on 24 Dec 2026, the days already played kept).")
    w("Each word comes once before any comes twice, so a word returns after the whole pool has passed.\n")
    w("| | Dailies | Pool | A word returns after | Words that left the solutions |")
    w("|---|---|---|---|---|")
    for g in config.LANGUAGES:
        sched = built.schedules[g]
        pool = len(built.pools[(g, config.LENGTH)])
        w(f"| {NAMES[g]} | {len(sched):,} | {pool:,} | about {pool / 365.25:.1f} years | {len(built.dropped[g]) or 'none'} |")
    w("")

    w("## The size (VISION Q5)\n")
    w("The files, stored uncompressed in the APK so they are read in place (§6.6, ADR 0003):\n")
    by_lang = collections.defaultdict(dict)
    for path, data in built.files.items():
        if config.ASSETS in path.parents:
            by_lang[path.parent.name][path.name] = len(data)
    names = sorted({n for d in by_lang.values() for n in d})
    w("| File | " + " | ".join(NAMES[g] for g in config.LANGUAGES) + " |")
    w("|---|" + "---|" * len(config.LANGUAGES))
    for n in names:
        w(f"| `{n}` | " + " | ".join(_kb(by_lang[g].get(n, 0)) for g in config.LANGUAGES) + " |")
    totals = [sum(by_lang[g].values()) for g in config.LANGUAGES]
    w("| **Total** | " + " | ".join(f"**{_kb(t)}**" for t in totals) + " |")
    w(f"\nAll three languages: **{sum(totals) / 1024 / 1024:.1f} MB** in the APK.\n")
    return "\n".join(out)


def _samples(built, g: str, u: str) -> str:
    sols = [s for s in built.words[g].solutions]
    rng = random.Random(f"samples/{g}/{u}")
    pool = sorted(s.display for s in sols if s.level in config.DAILY_LEVELS)
    rest = sorted(s.display for s in sols if s.level not in config.DAILY_LEVELS)
    picked = sorted(rng.sample(pool, min(35, len(pool)))) + sorted(rng.sample(rest, min(15, len(rest))))
    level = {s.display: config.LEVEL_NAMES[s.level] for s in sols}
    kind = {s.display: s.pos for s in sols}

    def labelled_meaning(x, d):
        label = config.PART_OF_SPEECH[u].get(kind[d]) if x.pos == kind[d] else None
        return (f"*{label}* · " if label and x.meaning else "") + (x.meaning or "")
    table = built.glosses[(g, u)]
    out = [f"# {NAMES[g]} words, read in {NAMES[u]}\n"]
    out.append("Written by `tools/words/build.py`: 50 solutions drawn at random (35 from the daily pool, 15")
    out.append("from the other levels), with what the end card, the hints and the notebook would show.")
    out.append("Read each line and mark what is wrong; the owner's go on their quality closes PLANNING")
    out.append("§11 Phase 1 (VISION Q4).\n")
    if g == u:
        out.append("| Word | Level | Definition |")
        out.append("|---|---|---|")
        for d in picked:
            x = table[d]
            out.append(f"| *{d}* | {level[d]} | {_cell(labelled_meaning(x, d)) or '—'} |")
    else:
        out.append("| Word | Level | Translation | Meaning |")
        out.append("|---|---|---|---|")
        for d in picked:
            x = table[d]
            tr = ", ".join(x.translations)
            if tr and not x.agreed:
                tr += " *(single)*"
            meaning = labelled_meaning(x, d)
            if meaning and x.meaning_via:
                meaning = f"({x.meaning_via}) {meaning}"
            out.append(f"| *{d}* | {level[d]} | {_cell(tr) or '—'} | {_cell(meaning) or '—'} |")
    return "\n".join(out) + "\n"


def kept_out(built) -> dict:
    """The words the report only counts, a file a language, for whoever changes a rule: they go to
    the sources' cache, never to the repository. Those the labels keep out are not here either."""
    files = {}
    for g in config.LANGUAGES:
        lists = dict(built.words[g].excluded)
        if built.dropped[g]:
            lists["days' words that left the solutions"] = built.dropped[g]
        text = "\n".join(f"{reason}: {len(words):,}\n{', '.join(words)}\n" for reason, words in lists.items())
        files[sources.cache_dir() / "review" / f"{g}.txt"] = text.encode("utf-8")
    return files


def _review(built, g: str) -> str:
    lw = built.words[g]
    out = [f"# {NAMES[g]}: what each filter kept out of the solutions\n"]
    out.append("Written by `tools/words/build.py`. A lemma is counted under the first reason that holds, and named")
    out.append("nowhere in the repository: a build leaves the words in the sources' cache")
    out.append("(`tools/words/README.md`). Change a rule in `tools/words/pipeline/`, never a list.\n")
    out.append("| Reason | Lemmas |")
    out.append("|---|---|")
    out.append(f"| {lexicon.LABELLED} | {lw.unlisted:,} |")
    for reason, words in lw.excluded.items():
        out.append(f"| {reason} | {len(words):,} |")
    out.append(f"\nWritten forms refused as guesses: {lw.refused:,}.\n")
    out.append("## A frequency that is not the word's\n")
    out.append("The solutions, of every length, that took their translations' frequency in place of their")
    out.append("own, a name's or another word's form's (`build.weigh`): the frequency wordfreq counts, and")
    out.append("the one taken. Read them: a word lowered wrongly is a rule to change, not a line to edit.\n")
    for n in config.LENGTHS:
        lowered = sorted((s for s in built.lengths[(g, n)].solutions if s.counted is not None), key=lambda s: (-s.counted, s.display))
        if lowered:
            out.append(f"- **{n} letters** ({len(lowered):,}): " + ", ".join(f"{s.display} ({s.counted:.1f} → {s.zipf:.1f})" for s in lowered))
    by_list = sorted(s.display for n in config.LENGTHS for s in built.lengths[(g, n)].solutions if s.name_homograph)
    if by_list:
        out.append(f"\nAdvanced at least by SCOWL's sizes ({len(by_list):,}): " + ", ".join(by_list))
    return "\n".join(out) + "\n"
