"""One meaning for each solution, and what the three languages say of it (PLANNING.md §6.4).

    python tools/words/build.py choose

Run by hand when a source or a rule here changes, never by a build: it writes `meanings/`, which the
build reads (`chosen.py`). It needs one package more than the pipeline (`requirements-choose.txt`):
a small model of sentences, run on this machine, that writes nothing. It says how alike two
definitions are, whatever language each is in, and that is all it is asked.

1. **The meaning.** A word's meanings are WordNet's, the same in the three languages. The word's is
   the one its own dictionary's first senses are most like, that its translations agree with (the
   ones two sources give, `glossary.py`) and that is most met.
2. **The definitions.** In English WordNet's own; in Italian and Spanish the most alike among those
   people wrote for that meaning: the wordnets', and Wiktionary's senses of the words that have it.
   Nothing is translated by a machine: it was tried, and wrote what no person would.
3. **What is read.** A word whose definitions are not alike enough (`config.LEAST_LIKENESS`, and less
   for a common word) is left out. The others are written as cards to be read, and none is a solution until it is
   (`reading.py`). A card already read is kept as it is: only what is new is chosen.
"""

import collections
import math
import pickle
import re

from . import build, chosen, config, frequency, glossary, lexicon, register, sources, topics, wordnet, written

MODEL = "sentence-transformers/paraphrase-multilingual-MiniLM-L12-v2"

# How many of a dictionary's first senses are read for a word, and how much less each next weighs.
FIRST_SENSES = 3
_NEXT = 0.12
# A sense set aside: of the past, or that moves away from the word's own.
_PAST = frozenset({"obsolete", "archaic", "dated", "historical"})
_ASIDE = _PAST | {"figuratively", "slang"}
# How many of a word's senses a definition may come from, and how many meanings are tried.
SENSES_READ = 8
MEANINGS_TRIED = 3
# A meaning is no word's when it scores under this, nor when it is this far below the best.
LEAST_SCORE = 1.0
LEAST_SCORE_COMMON = 0.6
FAR_BELOW = 0.2
# A translation shown is a word people use, on wordfreq's scale.
TRANSLATION_ZIPF = 2.0
TRANSLATIONS_SHOWN = 3

_LABEL = re.compile(r"^\([^)]*\)\s*")
# A definition cut where a link or a bracket was taken away: «…compresa fra il tramonto», «…il cui
# frutto», «…che».
_CUT = re.compile(
    r"\b(?:il|la|i|le|el|los|las)?\s?(?:cui|cuyo|cuya|cuyos|cuyas|whose) \w+$|"
    r"\b(?:compres[oaie]|incluid[oa]s?) (?:fra|tra|entre) (?:il |lo |la |l'|el )?\w+$|"
    r"\b(?:che|que|which|that|si|se|è|es|is|sono|son|are)$",
    re.I,
)
# A definition that describes how a word is made, or how a dictionary uses it.
_OF_THE_WORD = re.compile(r"^(?:diminutiv|accrescitiv|aumentativ|dícese)", re.I)


def sound(text: str, words) -> bool:
    """Whether a definition is whole, does not say the word it explains, and is not of sex."""
    if _CUT.search(text) or _OF_THE_WORD.match(text) or register.of_sex(text):
        return False
    folded = glossary._fold(text)
    return not any(re.search(rf"(?<!\w){re.escape(glossary._fold(w))}(?!\w)", folded) for w in words)


def common(g: str, word: str) -> bool:
    return frequency.zipf_table(g).get(word, 0.0) >= config.COMMON_ZIPF


class Likeness:
    """How alike two sentences are, each read once and kept in the cache."""

    def __init__(self, log=print):
        import numpy
        from fastembed import TextEmbedding

        self.numpy, self.log = numpy, log
        folder = sources.cache_dir() / "likeness"
        folder.mkdir(parents=True, exist_ok=True)
        self.model = TextEmbedding(MODEL, cache_dir=str(folder), threads=6)
        self.file = folder / "read.pickle"
        self.at, self.vectors = pickle.loads(self.file.read_bytes()) if self.file.exists() else ({}, [])

    def read(self, texts) -> None:
        new = sorted({t for t in texts if t not in self.at}, key=lambda t: (len(t), t))
        self.log(f"{len(new)} sentences to read")
        for n in range(0, len(new), 8192):
            part = new[n : n + 8192]
            for text, v in zip(part, self.model.embed(part, batch_size=64)):
                self.at[text] = len(self.vectors)
                self.vectors.append((v / self.numpy.linalg.norm(v)).astype("float32"))
            self.log(f"  {n + len(part)}")
        if new:
            self.file.write_bytes(pickle.dumps((self.at, self.vectors)))

    def of(self, a: str, b: str) -> float:
        if a not in self.at or b not in self.at:
            return 0.0
        return float(self.vectors[self.at[a]] @ self.vectors[self.at[b]])


class Chooser:
    def __init__(self, wikt, glosses, net: wordnet.Wordnet, likeness):
        self.wikt, self.glosses, self.net, self.likeness = wikt, glosses, net, likeness
        self.topics = topics.Topics(net)
        self._shown: dict = {}

    # ---- the meaning

    def first_senses(self, g: str, word: str) -> list:
        """The word's first senses in its own edition and in the English one, with their weight."""
        out = []
        for extract in dict.fromkeys((glossary.own_extract(g), f"en.{g}")):
            senses = [
                s for e in self.wikt.entries(extract, g, word) for s in e.senses
                if s.get("g") and not s.get("f") and not s.get("a") and not _PAST & set(s.get("t", ()))
            ]
            out += [(s["g"][:200], 1 - _NEXT * n) for n, s in enumerate(senses[:FIRST_SENSES])]
        return out

    def _said(self, g: str, m: wordnet.Meaning) -> list:
        return m.definitions["en"][:1] + (m.definitions[g][:1] if g != "en" else [])

    def ranked(self, g: str, s, without=()) -> list:
        """The word's meanings that may be its own, best first, with their score; none of those
        `without` names."""
        senses = self.first_senses(g, s.display)
        out = []
        for m in self.net.of(g, s.display):
            if m.id in without:
                continue
            alike = max((w * self.likeness.of(t, d) for t, w in senses for d in self._said(g, m)), default=0.0)
            agreed = 0.0
            for u in config.LANGUAGES:
                if u != g:
                    words = {glossary._fold(w) for w in m.words[u]}
                    given = self.glosses.get(g, u, s.display, (s.pos,)).translations
                    agreed += max((0.5 / (1 + 0.4 * i) for i, t in enumerate(given) if glossary._fold(t) in words), default=0)
            if g == "en":
                order, count = m.rank[s.display]
                met = 0.45 / order + 0.12 * math.log10(1 + count)
            else:
                met = 0.22 * math.log10(1 + m.count)
            out.append((alike + agreed + met + (0.15 if m.kind == s.pos else 0), m))
        out.sort(key=lambda x: (-x[0], x[1].id))
        least = LEAST_SCORE_COMMON if common(g, s.display) else LEAST_SCORE
        return [x for x in out if x[0] >= max(least, out[0][0] - FAR_BELOW)][:MEANINGS_TRIED]

    # ---- what the languages say of it

    def _plain(self, u: str, word: str) -> bool:
        # A word of this very meaning: that another of its senses is labelled takes nothing from it
        # (a bear is a bear, whatever else a bear is said of), unless its editions open with that.
        return not lexicon.refused(self.wikt, u, word) and not glossary.opened_coarse(self.wikt, u, word)

    def translations(self, g: str, u: str, s, m: wordnet.Meaning, refused=frozenset(), wide=False) -> list:
        """The meaning's words in another language: those the word's translations agree with, or
        the most used one; `wide`, as many as are shown, for a reader to choose among."""
        key = (g, u, s.display, m.id, frozenset(refused), wide)
        if key not in self._shown:
            given = {glossary._fold(t): i for i, t in enumerate(self.glosses.get(g, u, s.display, (s.pos,)).translations)}
            zipf = frequency.zipf_table(u)
            words = [
                w for w in m.words[u]
                if w.isalpha() and w.islower() and glossary._fold(w) not in refused and zipf.get(w, 0) >= TRANSLATION_ZIPF
                and self.wikt.entries(glossary.own_extract(u), u, w) and self._plain(u, w)
            ]
            words.sort(key=lambda w: (given.get(glossary._fold(w), 99), -zipf[w], w))
            agreed = [w for w in words if glossary._fold(w) in given]
            self._shown[key] = (words if wide else agreed or words[:1])[:TRANSLATIONS_SHOWN]
        return self._shown[key]

    def _written(self, g: str, u: str, s, m: wordnet.Meaning) -> list:
        """Every definition people wrote in a language that may be the meaning's."""
        out = list(m.definitions[u][:2])
        for w in [s.display] if u == g else self.translations(g, u, s, m):
            for e in self.wikt.entries(glossary.own_extract(u), u, w):
                if e.pos == m.kind:
                    out += [
                        x["g"] for x in e.senses[:SENSES_READ]
                        if x.get("g") and not (x.get("f") or x.get("a") or x.get("r") or _ASIDE & set(x.get("t", ())))
                    ]
        return out

    def definition(self, g: str, u: str, s, m: wordnet.Meaning, refused=()) -> tuple | None:
        """The definition most like the meaning's own, as the app may show it, and how alike; none
        that a reader refused."""
        own = u == g
        avoid = [s.display] if own else [s.display, *self.translations(g, u, s, m)]
        best = None
        least = config.LEAST_LIKENESS_COMMON if common(g, s.display) else config.LEAST_LIKENESS
        for written in self._written(g, u, s, m):
            english = u == "en" and written == m.definitions["en"][0]
            alike = 1.0 if english else self.likeness.of(written, m.definitions["en"][0])
            if alike < least or (best and alike <= best[1]):
                continue
            text = glossary.fit(_LABEL.sub("", written), () if own else (s.display,), not own, m.kind)
            if text and text not in refused and sound(text, avoid) and not glossary.names_refused(self.wikt, u, text):
                best = (text, alike)
        return best

    def another(self, g: str, u: str, c: chosen.Chosen, refused) -> str | None:
        """The next definition of a chosen meaning, in place of those a reader refused."""
        s = lexicon.Solution(c.word, c.word, 0.0, c.kind)
        found = self.definition(g, u, s, self.net.meanings[c.meaning], refused)
        return found[0] if found else None

    def other_words(self, g: str, u: str, c: chosen.Chosen, refused) -> list:
        """A chosen meaning's words, as many as are shown, but for those a reader refused."""
        s = lexicon.Solution(c.word, c.word, 0.0, c.kind)
        gone = {glossary._fold(w) for w in refused}
        return self.translations(g, u, s, self.net.meanings[c.meaning], gone, wide=True)

    def other_meaning(self, g: str, c: chosen.Chosen) -> chosen.Chosen | None:
        """A card for the word's next meaning, when a reader threw out the ones before."""
        tried = [*c.tried, c.meaning]
        found, _ = self.choose(g, lexicon.Solution(c.word, c.word, 0.0, c.kind), tried)
        return chosen.replace(found, tried=tried) if found else None

    def sentences(self, g: str, solutions) -> set:
        out = set()
        for s in solutions:
            out.update(t for t, _ in self.first_senses(g, s.display))
            for m in self.net.of(g, s.display):
                out.update(self._said(g, m))
        return out

    def written(self, g: str, solutions) -> set:
        return {
            t for s in solutions for _, m in self.ranked(g, s) for u in config.LANGUAGES for t in self._written(g, u, s, m)
        }

    def choose(self, g: str, s, without=()) -> tuple:
        """A word's meaning, or None and why it has none."""
        found = self.ranked(g, s, without)
        if not found:
            return None, "no meaning that is surely its own"
        if self.topics.of_word(g, s.display) == topics.NEVER or any(
            self.topics.of(m.id) == topics.NEVER for _, m in found
        ):
            return None, "a topic that is never a word to find"
        best = None
        for score, m in found:
            said = {u: self.definition(g, u, s, m) for u in config.LANGUAGES}
            into = {u: self.translations(g, u, s, m) for u in config.LANGUAGES if u != g}
            if not all(said.values()) or not all(into.values()) or m.kind not in config.SOLUTION_KINDS:
                continue
            least = min(alike for _, alike in said.values())
            if best is None or score + 0.3 * least > best[0]:
                best = (score + 0.3 * least, chosen.Chosen(
                    s.display, m.kind, m.id, round(least, 2), {u: text for u, (text, _) in said.items()}, into,
                ))
        return (best[1], None) if best else (None, "not described alike in the three languages")


def run(log=print) -> dict:
    """Chooses every word's meaning and writes `meanings/`; returns the counts, by language."""
    wikt = lexicon.Wiktionary(log=log)
    glosses = build.Glosses(glossary.Glossary(wikt))
    chooser = Chooser(wikt, glosses, wordnet.read(), Likeness(log))
    if chooser.topics.missing:
        raise SystemExit(f"WordNet has no such root: {chooser.topics.missing}")
    solutions = {}
    for g in config.LANGUAGES:
        solutions[g] = []
        for length in config.LENGTHS:
            lw = lexicon.build(g, wikt, length, log)
            build.keep_plain(lw, glosses, wikt)
            build.weigh(lw, glosses, wikt)
            solutions[g] += [s for s in lw.solutions if s.zipf >= config.MIN_ZIPF]
    chooser.likeness.read(set().union(*(chooser.sentences(g, solutions[g]) for g in config.LANGUAGES)))
    chooser.likeness.read(set().union(*(chooser.written(g, solutions[g]) for g in config.LANGUAGES)))
    counts = {}
    for g in config.LANGUAGES:
        # A card dealt and not read yet keeps what its readers refused.
        kept = chosen.read(g) if chosen.path(g).exists() else {}
        found, why = list(kept.values()), collections.Counter({"chosen already": len(kept)})
        for s in solutions[g]:
            if s.display in kept or s.display in written.read(g):
                continue
            c, reason = chooser.choose(g, s)
            why[reason or "to be read"] += 1
            if c:
                found.append(c)
        chosen.write(g, found)
        counts[g] = dict(why)
        log(f"{g}: {len(solutions[g])} words, {dict(why)}")
    return counts
