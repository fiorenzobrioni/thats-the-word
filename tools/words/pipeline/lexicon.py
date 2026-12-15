"""A language's words: the accepted set, the written forms, the lemmas and the solutions (§6.2).

Read from the reduced sources: Hunspell's forms (Italian, Spanish) or SCOWL's (English), widened
by every single word Wiktionary has in the language; Wiktionary's senses say which written forms
are lemmas, which are forms of another, and which are kept out of the solutions by their tags.

No word is ever named here or in a list to keep it out: the editions' own labels decide
(`register.py`), in every edition that has the word.

- **Refused** (not even a guess, `verdict`): a word most of the editions that have it open with
  a coarse sense, or that one edition alone makes coarse, or most of whose senses are coarse,
  the editions' first entries counted together; a word every edition opens with a derogatory
  sense, or one coarse on a condition; an inflection with its lemma (a plural is as plain as its
  singular, whatever slang it has of its own); a form whose every lemma (or Hunspell stem) is
  refused; and a key form whose unaccented written form is refused (a guess is typed without
  accents). A word with such a sense that an edition opens plainly can be typed.
- **Never a solution**: besides the refused, a word with a coarse, mild or derogatory sense
  anywhere, in any edition (*palla*, *colpo* and *rosso* stay guesses, never a word to find), or
  a sense of sexual violence, or whose first sense is intimate.
"""

import dataclasses
import pathlib
import re

import functools

from . import config, folding, frequency, hunspell, register, scowl, sources, wiktionary

# Wiktionary's parts of speech a solution may have. A name, an abbreviation, an affix, a phrase,
# a symbol, an interjection, an article or a contraction never is.
SOLUTION_POS = frozenset({"noun", "verb", "adj", "adv", "pron", "prep", "conj", "num", "det", "participle"})

# Parts of speech whose words are not words of the game at all (not even accepted).
NOT_WORDS = frozenset(
    {"name", "abbrev", "symbol", "character", "prefix", "suffix", "phrase", "punct", "proverb",
     "romanization", "hard-redirect", "unknown", "infix", "interfix", "circumfix", "root"}
)

# A sense with one of these is not a lemma's own: the word is a form, a variant or an error.
_FORM_TAGS = frozenset(
    {"form-of", "alt-of", "compound-of", "contraction", "misspelling", "abbreviation", "initialism",
     "acronym", "clipping"}
)

# Tags that keep a word out when every one of its lemma senses has one: a solution must be a word
# of today's language.
DATED_TAGS = frozenset(
    {"obsolete", "archaic", "dated", "outdated", "rare", "poetic", "dialectal", "nonstandard",
     "proscribed", "Tuscany", "regional", "historical-spelling", "no-gloss", "uncommon"}
)

# A Roman numeral as a dictionary writes it in lower case (*xviii*), not *civil* or *vivid*.
_ROMAN = re.compile(r"^m{0,4}(cm|cd|d?c{0,3})(xc|xl|l?x{0,3})(ix|iv|v?i{0,3})$")


@dataclasses.dataclass
class Entry:
    word: str
    lang: str
    pos: str
    senses: list
    translations: list
    forms: list
    register: str  # the entry's own labels (its categories), as `register` writes them
    extract: str


@dataclasses.dataclass
class Solution:
    key: str
    display: str
    zipf: float
    pos: str
    level: int = 0
    name_homograph: bool = False
    # What else its letters spell (`name_twin`, `form_twin`): its frequency is then not its own.
    shares: tuple = ()
    # Its frequency in wordfreq's list, when its translations' was taken in its place.
    counted: float | None = None
    # The parts of speech it may be described as, its own first (`word_kinds`).
    kinds: tuple = ()
    # The other words its letters are a form of (`form_twins`).
    twins: tuple = ()


@dataclasses.dataclass
class LanguageWords:
    language: str
    length: int
    accepted: set
    displays: dict  # key -> sorted display forms
    lemma_of: dict  # display -> sorted lemmas it is a form of (empty for a lemma)
    lemmas: set  # displays that are lemmas
    solutions: list
    excluded: dict  # reason -> sorted displays
    accepted_by_source: dict
    spelling_keys: set  # the accepted keys the spelling dictionary (Hunspell, SCOWL) has
    refused: int  # keys of this length no guess may be, by the editions' labels (counted, never listed)
    unlisted: int  # lemmas kept out by the labels (counted, never listed)
    set_aside: dict = dataclasses.field(default_factory=dict)  # not a kind of solution: display -> (zipf, pos)


class Wiktionary:
    """The reduced extracts, indexed by (extract, language, word)."""

    def __init__(self, log=print):
        self.index: dict = {}
        for extract in wiktionary.EXTRACTS:
            wiktionary.reduce(extract, log)
            count = 0
            for d in wiktionary.entries(extract):
                e = Entry(
                    d["w"], d["l"], d.get("p", ""), d.get("s", []), d.get("tr", []),
                    d.get("fm", []), d.get("r", ""), extract,
                )
                self.index.setdefault((extract, e.lang), {}).setdefault(e.word, []).append(e)
                count += 1
            log(f"loaded {extract}: {count} entries")

    def entries(self, extract: str, lang: str, word: str) -> list:
        return self.index.get((extract, lang), {}).get(word, [])

    def words(self, extract: str, lang: str):
        return self.index.get((extract, lang), {})

    def all_entries(self, lang: str, word: str) -> list:
        """Every entry of a word in a language, in every edition."""
        out = []
        for extract in wiktionary.EXTRACTS:
            out += self.entries(extract, lang, word)
        return out

    def native_extracts(self, lang: str) -> tuple:
        """The extracts where a language's words are headwords: the English edition's and its own."""
        return tuple(dict.fromkeys((f"en.{lang}", lang if lang != "en" else "en.en")))


def lemma_senses(entry: Entry) -> list:
    if entry.pos in NOT_WORDS:
        return []
    out = []
    for s in entry.senses:
        if s.get("f") or s.get("a"):
            continue
        if _FORM_TAGS & set(s.get("t", ())):
            continue
        out.append(s)
    return out


def form_senses(entry: Entry) -> list:
    return [s for s in entry.senses if s.get("f") or _FORM_TAGS & set(s.get("t", ()))]


def mostly_a_form(entries) -> bool:
    """Whether every entry of a word opens with an inflected form.

    Wiktionary orders an entry's senses by use, so an entry whose first sense is "plural of" is a
    form first. *cuori*, *bumps*, *years* and *teeth* have no entry that opens otherwise; *posto*,
    *nulla*, *chica*, *mayor* and *tired* have one that opens with a meaning of its own (a noun, a
    pronoun, an adjective), whatever form shares their letters.
    """
    forms = lemmas = 0
    for e in entries:
        if not e.senses or e.pos in NOT_WORDS:
            continue
        first = e.senses[0]
        if first.get("f") or first.get("a") or _FORM_TAGS & set(first.get("t", ())):
            forms += 1
        else:
            lemmas += 1
    return forms > 0 and lemmas == 0


def sense_labels(sense: dict) -> set:
    return set(sense.get("r", ""))


_HARSH = frozenset({register.COARSE, register.MILD, register.DEROGATORY})

# What a sense says of its word, for a guess: coarse; harsh (derogatory, or coarse on a condition
# the edition writes: «sometimes offensive»); plain.
_COARSE, _HARSHLY, _PLAIN = "C", "H", ""

# A spelling of the past: the editions put it first, by its age, and it says nothing of the word.
_PAST_SPELLING = frozenset({"obsolete", "archaic", "dated"})


# The labels that make a sense harsh, for a guess. A word whose every edition opens with a sense
# «sometimes offensive» is one of those times too often for a game; one that an edition opens
# plainly stays (a mother's breast, to give birth).
_SAID_HARSHLY = frozenset({register.DEROGATORY, register.MILD})


def _plain(word: str) -> str:
    return _PLAIN


def _first_lemma_sense(entries):
    for e in entries:
        senses = lemma_senses(e)
        if senses:
            return e, senses
    return None, []


def _targets(sense: dict, word: str, field: str) -> list:
    """The words a sense points to (the lemma of a form, the word a variant is of): the single
    words when it names any, the extract's leftovers of a longer template left out; else what it
    names in several words (a word written as one that its page writes as two)."""
    named = [t for t in sense.get(field, ()) if t != word]
    return [t for t in named if " " not in t] or named


_RANK = {"": 0, "H": 1, "C": 2}


def _verdict_of_named(target: str, verdict_of) -> str:
    """A target's verdict: its own, or for one of several words the harshest of its words'."""
    if " " not in target:
        return verdict_of(target)
    return max((verdict_of(t) for t in target.split()), key=_RANK.__getitem__, default=_PLAIN)


def _is_inflection(sense: dict, word: str) -> bool:
    """Whether a sense is an inflection («plural of», «feminine of», a verb with its pronoun): it
    names its lemma, or is tagged a form and names no word it is a variant of."""
    if _targets(sense, word, "f"):
        return True
    return bool(_FORM_TAGS & set(sense.get("t", ()))) and not _targets(sense, word, "a")


def _word_entries(entries):
    return [e for e in entries if e.senses and e.pos not in NOT_WORDS]


def _says(entry: Entry, sense: dict, verdict_of, alone: bool = False) -> str | None:
    """What one sense says of its word: by its own labels, and by the word it is a form or a
    variant of, whose verdict it shares (the feminine of a refused word is refused; a clipping of
    a plain word is plain). A euphemism is not what it stands for (*caspita*). An entry's own
    category speaks for its sense when the edition has no other of the word (`alone`): a page's
    category is not the pale green's that shares the page with a pea and its slang. None for a
    spelling of the past of a plain word, which says nothing."""
    tags = set(sense.get("t", ()))
    labels = sense_labels(sense)
    if alone and len(entry.senses) == 1:
        labels = labels | set(entry.register)
    own = _COARSE if register.COARSE in labels else _HARSHLY if labels & _SAID_HARSHLY else _PLAIN
    if own == _COARSE or "euphemistic" in tags:
        return own
    variants = _targets(sense, entry.word, "a")
    targets = _targets(sense, entry.word, "f") + variants
    if targets:
        verdicts = [_verdict_of_named(t, verdict_of) for t in targets]
        if all(v == _COARSE for v in verdicts):
            return _COARSE
        if all(verdicts):
            return _HARSHLY
    if variants and tags & _PAST_SPELLING and not own:
        return None
    return own


def _first_say(entries, verdict_of) -> tuple:
    """An edition's first say on a word, and the entry that says it: its first entry that is a
    word decides, by its first sense. A word that is a form or a variant of a refused one there,
    and a plain word in another entry, is the plain word: a form is refused with its lemmas, when
    every one of them is (*cessi*, a form of *cessare* too; a sailor's verb that is also the
    plural of a noun)."""
    entries = _word_entries(entries)
    alone = len(entries) == 1
    for i, e in enumerate(entries):
        for s in e.senses:
            say = _says(e, s, verdict_of, alone)
            if say is None:
                continue
            by_its_target = say and s is e.senses[0] and not sense_labels(s) & {register.COARSE, register.DEROGATORY}
            if by_its_target and (_targets(s, e.word, "f") or _targets(s, e.word, "a")):
                for other in entries[i + 1 :]:
                    if not _says(other, other.senses[0], verdict_of):
                        return _PLAIN, other
            return say, e
    return _PLAIN, None


def opening(entries, verdict_of=_plain) -> str:
    """An edition's first say on a word. An inflection is judged with its lemma, whatever senses
    of its own follow: a plural is as plain as its singular (the slang a plural has is its
    lemma's, said of two)."""
    return _first_say(entries, verdict_of)[0]


def opens_coarse(entries, verdict_of=_plain) -> bool:
    return opening(entries, verdict_of) == _COARSE


def coarse_share(entries, verdict_of=_plain) -> tuple:
    """How many of the senses of an edition's first entry of a word are coarse, and how many it
    has: a word's other entries (an interjection, a homograph) are other words, and derogatory
    senses do not count (*orso* has two, a bear stays a bear). An inflection counts as one sense,
    its lemma's."""
    say, e = _first_say(entries, verdict_of)
    if e is None:
        return 0, 0
    if _is_inflection(e.senses[0], e.word):
        return (1 if say == _COARSE else 0), 1
    alone = len(_word_entries(entries)) == 1
    says = [x for x in (_says(e, s, verdict_of, alone) for s in e.senses) if x is not None]
    return sum(1 for x in says if x == _COARSE), len(says)


_PLURAL = re.compile(r"\bplurale?\b", re.I)


def opens_as_a_plain_plural(entries, verdict_of=_plain) -> bool:
    """Whether an edition opens a word as the plural of a plain noun (of an egg, of a ball):
    whatever slang the plural has of its own, in a later sense or in an entry apart, it is that
    noun's plural first. Only a noun's plural: a coarse noun that is also a form of a plain verb
    is not the verb's."""
    entries = _word_entries(entries)
    if not entries or entries[0].pos != "noun":
        return False
    e, first = entries[0], entries[0].senses[0]
    plural = "plural" in first.get("t", ()) or bool(_PLURAL.search(first.get("g", "")))
    return plural and bool(_targets(first, e.word, "f")) and _says(e, first, verdict_of) == _PLAIN


def coarse_anywhere(entries, verdict_of=_plain) -> bool:
    """Whether an edition says any sense of a word coarse, its own or the word's it is a form or
    a variant of."""
    words = _word_entries(entries)
    return any(
        _says(e, s, verdict_of, len(words) == 1) == _COARSE for e in words for s in e.senses
    )


# What an edition writes on a sense's own line when the sense is coarse. A page only filed
# among a language's offensive terms has none of them: so is an everyday insult filed.
_SAID_TAGS = frozenset({"vulgar", "offensive", "obscene", "slur", "swear-word", "profanity", "blasphemous"})


def said_in(entries, verdict_of=_plain) -> bool:
    """Whether an edition's first entry of a word has a coarse sense said so in so many words
    (a label on the sense's own line), or coarse by the word it is a form or a variant of: not
    one that is coarse by its page's category alone."""
    say, e = _first_say(entries, verdict_of)
    if e is None:
        return False
    alone = len(_word_entries(entries)) == 1
    for s in e.senses:
        if _says(e, s, verdict_of, alone) != _COARSE:
            continue
        own = register.COARSE in sense_labels(s) or (alone and len(e.senses) == 1 and register.COARSE in e.register)
        if not own or _SAID_TAGS & {t.lower() for t in s.get("t", ())}:
            return True
    return False


def labelled_in(entries) -> bool:
    """Whether an edition labels a word coarse, mild or derogatory anywhere."""
    return any(set(e.register) & _HARSH or any(sense_labels(s) & _HARSH for s in e.senses) for e in entries)


def refused_in(entries, verdict_of=_plain, own_edition: bool = True) -> bool:
    """Whether one edition alone makes a word one no guess may be: most of the senses of its
    first entry are coarse, and the edition is the word's own language's or opens with one of
    them. Another language's edition that opens a word plainly and goes on to its slang does not
    decide (the English edition gives *sega*, a saw, two slang senses of three; the Italian one,
    one of six)."""
    coarse, senses = coarse_share(entries, verdict_of)
    return coarse * 2 > senses and (own_edition or opens_coarse(entries, verdict_of))


def harsh_anywhere(entries) -> bool:
    """Whether any sense, or the entry itself, is coarse, mild or derogatory, or any sense is of
    sexual violence: such a word is never a solution (the owner's choice, §15, 14 Nov 2026:
    *rosso*, *palla* and *colpo* go too)."""
    for e in entries:
        if set(e.register) & _HARSH:
            return True
        if any(sense_labels(s) & (_HARSH | {register.VIOLENT}) for s in e.senses):
            return True
    return False


def intimate_first(entries) -> bool:
    _, senses = _first_lemma_sense(entries)
    return bool(senses) and register.INTIMATE in sense_labels(senses[0])


def delicate_first(entries) -> bool:
    """Whether a word's first sense is of a topic a daily does not open: intimate, or of sexual
    violence."""
    _, senses = _first_lemma_sense(entries)
    return bool(senses) and bool(register.TOPICS & sense_labels(senses[0]))


def todays_senses(entry: Entry, aside=DATED_TAGS) -> list:
    """An entry's own senses that are of today's language."""
    return [s for s in lemma_senses(entry) if not aside & set(s.get("t", ()))]


def dated_in(entries) -> bool:
    """Whether one edition dates every sense a word has of its own."""
    return any(lemma_senses(e) for e in entries) and not any(todays_senses(e) for e in entries)


def is_dated(wikt, language: str, word: str) -> bool:
    """Whether a word is of the past in every sense: in every edition where it is a headword and
    has a sense a solution may have. One edition's tags are not a verdict: the English edition
    tags every sense of *gente* poetic and the first of *ferro* rare, and the Italian one has
    neither."""
    found = False
    for extract in wikt.native_extracts(language):
        entries = [e for e in wikt.entries(extract, language, word) if e.pos in SOLUTION_POS]
        if not any(lemma_senses(e) for e in entries):
            continue
        if not dated_in(entries):
            return False
        found = True
    return found


def headword_entries(wikt: Wiktionary, language: str, word: str) -> list:
    """A word's entries in the English edition, or in its own edition when the English has none."""
    for extract in wikt.native_extracts(language):
        entries = wikt.entries(extract, language, word)
        if entries:
            return entries
    return []


def editions(wikt, language: str, word: str) -> list:
    """A word's entries, edition by edition: every extract that has it as a word of its language
    (the English edition, its own, and the third, which glosses it in its own language)."""
    out = []
    for extract in wiktionary.EXTRACTS:
        entries = wikt.entries(extract, language, word)
        if entries:
            out.append(entries)
    return out


def _verdicts(wikt) -> dict:
    cache = getattr(wikt, "_register_verdicts", None)
    if cache is None:
        cache = {}
        wikt._register_verdicts = cache
    return cache


def verdict(wikt, language: str, word: str) -> str:
    """Whether a word is no word of the game, by the editions' labels, and how: coarse, any of

    - most of the editions that have it open it with a coarse sense: one edition's order is not a
      verdict (the Spanish edition opens *bombear*, to pump, with its slang; the English one
      opens *casino* with a house the Italian one does not label);
    - one edition alone makes it coarse (`refused_in`): most of its senses are, in its own
      language's edition, or in another that opens with one. The English edition's say stands
      against the word's own edition's silence (the Italian and Spanish editions leave many a
      vulgar word unlabelled, which the English one labels), when it says so on the sense's own
      line (`said_in`): a word it only files among the offensive terms is not refused against
      an own edition that has the word and labels nothing of it (*estúpido*). The third
      edition's say does not stand so: its one line on another language's word decides alone
      only when neither of the two that know the language has the word, or one of them says a
      sense of it coarse. And no edition decides alone against one that knows the language and
      opens the word as the plural of a plain noun (`opens_as_a_plain_plural`): the plural of
      an egg is typed, whatever its own edition lists first;
    - most of its senses are coarse, the editions' first entries counted together;

    or harsh: every edition opens it with a derogatory sense, or a coarse one. The labels do not
    tell an insult from a slur, so both go. Else plain, the empty string.
    """
    key = ("verdict", language, word)
    cache = _verdicts(wikt)
    if key not in cache:
        # A form's verdict asks its lemma's: a lemma that points back is plain meanwhile.
        cache[key] = _PLAIN
        of = lambda t: verdict(wikt, language, t)  # noqa: E731
        groups = [g for g in editions(wikt, language, word) if _word_entries(g)]
        own = [wiktionary.EDITION.get(g[0].extract) == language for g in groups]
        says = [opening(entries, of) for entries in groups]
        shares = [coarse_share(entries, of) for entries in groups]
        coarse, senses = sum(c for c, _ in shares), sum(n for _, n in shares)
        # The editions that know the language: its own, and the English one.
        knows = [g[0].extract in wikt.native_extracts(language) for g in groups]
        third_decides = not any(knows) or any(coarse_anywhere(g, of) for g, k in zip(groups, knows) if k)
        # The word's own edition has it and labels nothing of it.
        unlabelled = any(own) and not any(labelled_in(g) for g, native in zip(groups, own) if native)
        a_plain_form = any(opens_as_a_plain_plural(g, of) for g, k in zip(groups, knows) if k)
        if groups and (
            sum(1 for say in says if say == _COARSE) * 2 > len(groups)
            or not a_plain_form
            and (
                any(
                    refused_in(g, of, native)
                    for g, native, k in zip(groups, own, knows)
                    if (k or third_decides) and (native or not unlabelled or said_in(g, of))
                )
                or coarse * 2 > senses
            )
        ):
            cache[key] = _COARSE
        elif groups and all(says):
            cache[key] = _HARSHLY
    return cache[key]


def refused(wikt, language: str, word: str) -> bool:
    """Whether a word is no word of the game (`verdict`)."""
    return bool(verdict(wikt, language, word))


def labelled(wikt, language: str, word: str) -> bool:
    """Whether a lemma may not be a solution by the labels: refused; coarse, mild or derogatory
    in any sense of any edition, or of sexual violence; or intimate in its first sense in one."""
    key = ("labelled", language, word)
    cache = _verdicts(wikt)
    if key not in cache:
        groups = editions(wikt, language, word)
        cache[key] = refused(wikt, language, word) or any(
            harsh_anywhere(entries) or intimate_first(entries) for entries in groups
        )
    return cache[key]


# What sets a sense aside when a word's parts of speech are weighed: of the past, or of a place.
# How rare a sense is, is left to the frequencies (the English edition's line for an adjective of
# two genders tags every sense of *grande* rare).
_ASIDE_TAGS = DATED_TAGS - {"rare", "uncommon"}


def _weighed_senses(entry: Entry) -> list:
    return todays_senses(entry, _ASIDE_TAGS)


def parts_of_speech(wikt, language: str, word: str) -> list:
    """A word's parts of speech, of those a solution may have, as its headword edition orders
    its entries. An entry whose every sense is of the past is left out while another is of today:
    the editions order a word's entries by their age (*gente*, noble, before *gente*, people)."""
    entries = [e for e in headword_entries(wikt, language, word) if e.pos in SOLUTION_POS]
    return list(dict.fromkeys(e.pos for e in entries if _weighed_senses(e))) or list(
        dict.fromkeys(e.pos for e in entries if lemma_senses(e))
    )


def word_kind(wikt, language: str, word: str) -> str | None:
    """A lemma's part of speech, when it is one a solution may have (`config.SOLUTION_KINDS`): its
    first of today's language (`parts_of_speech`). An adverb first stays a guess (the owner's
    choice). The number of senses says nothing of which is the commoner: *team* and *museum*
    have more as verbs than as nouns."""
    order = parts_of_speech(wikt, language, word)
    return order[0] if order and order[0] in config.SOLUTION_KINDS else None


def word_kinds(wikt, language: str, word: str) -> tuple:
    """The parts of speech a solution may be described as: its kind first (`word_kind`), then its
    others in the edition's order. A word is described as one part of speech in the three
    languages (`build.keep_described`), the first of these that has the three meanings."""
    order = parts_of_speech(wikt, language, word)
    if not order or order[0] not in config.SOLUTION_KINDS:
        return ()
    return tuple(p for p in order if p in config.SOLUTION_KINDS)


def name_twin(wikt, language: str, word: str) -> bool:
    """Whether a word is also written as a name: an edition has the name (*Corea*, *Alice*,
    *Ramón*), or the spelling dictionary lists it (Hunspell's capitals, SCOWL's)."""
    capital = word[:1].upper() + word[1:]
    for extract in wikt.native_extracts(language):
        for written in (capital, word):
            if any(e.pos == "name" for e in wikt.entries(extract, language, written)):
                return True
    if language == "en":
        return scowl.is_name(word)
    return capital in spelling_forms(language)


def form_twins(wikt, language: str, word: str, stems=(), twins=()) -> tuple:
    """The other words a word is also written as a form of: the lemmas an edition has it as an
    inflection of (*pienso*, of *pensar*), the other stems the spelling dictionary makes it from,
    the other words typed with its letters (*tenia* and *tenía*: who writes without accents
    writes both)."""
    others = [t for t in twins if t != word] + [t for t in stems if t != word]
    for extract in wikt.native_extracts(language):
        for e in wikt.entries(extract, language, word):
            for s in e.senses:
                others += [t for t in s.get("f", ()) if t != word and " " not in t]
    return tuple(dict.fromkeys(others))


def form_twin(wikt, language: str, word: str, stems=(), twins=()) -> bool:
    return bool(form_twins(wikt, language, word, stems, twins))


def common_lists() -> list[str]:
    return sorted(p.name for p in config.LISTS.glob("common_*.txt"))


def read_list(name: str) -> list[str]:
    path = config.LISTS / name
    if not path.exists():
        return []
    out = []
    for line in path.read_text(encoding="utf-8").splitlines():
        out += line.split("#", 1)[0].split()
    return out


@functools.cache
def spelling_forms(language: str) -> dict:
    """Every written form the spelling dictionaries give, of any length the game may use, with the
    stems it comes from (none for English: SCOWL lists forms, not stems)."""
    longest = max(config.LENGTHS) + 3
    if language == "en":
        accepted, _ = scowl.read()
        return {form: set() for form in accepted}
    out: dict = {}
    for name in config.HUNSPELL[language]:
        keep = lambda f: "'" not in f and len(f) <= longest  # noqa: E731
        found = hunspell.forms_by_stem(sources.path(f"{name}.dic"), sources.path(f"{name}.aff"), keep)
        for form, stems in found.items():
            out.setdefault(form, set()).update(stems)
    return out


def _source_forms(language: str, length: int) -> tuple[dict, dict, dict]:
    """Written forms of the right length from the spelling sources, by key, their source, and the
    stems each comes from."""
    by_key: dict = {}
    origin: dict = {}
    stems: dict = {}
    source = "SCOWL" if language == "en" else "Hunspell"
    for form, from_stems in spelling_forms(language).items():
        if form[:1].isupper() or _ROMAN.match(form):
            continue
        key = folding.fold(form, language)
        if key is None or len(key) != length:
            continue
        low = form.lower()
        by_key.setdefault(key, set()).add(low)
        origin.setdefault(source, set()).add(key)
        stems.setdefault(low, set()).update(from_stems)
    return by_key, origin, stems


NOT_A_KIND = "not a noun, an adjective or a verb first (an adverb, a pronoun, a preposition...)"
LABELLED = "a coarse, derogatory or intimate sense (the editions' labels, its English translation's too, or its meaning's own words; counted, never listed)"


def build(language: str, wikt: Wiktionary, length: int = 5, log=print) -> LanguageWords:
    by_key, origin, stems = _source_forms(language, length)
    spelling_keys = set(by_key)

    # Wiktionary's single words widen the accepted set, but never with a name or an abbreviation.
    wikt_keys = set()
    for extract in wikt.native_extracts(language):
        for word, entries in wikt.words(extract, language).items():
            if word[:1].isupper() or _ROMAN.match(word):
                continue
            if all(e.pos in NOT_WORDS for e in entries):
                continue
            key = folding.fold(word, language)
            if key is None or len(key) != length:
                continue
            by_key.setdefault(key, set()).add(word)
            wikt_keys.add(key)
    origin["Wiktionary"] = wikt_keys

    # Lemmas and the forms of a lemma. The English edition says it when it has the word (its tags
    # are the most regular); the language's own edition only when the English one has no entry.
    lemma_of: dict = {}
    lemmas = set()
    for key, forms in by_key.items():
        for display in forms:
            entries = headword_entries(wikt, language, display)
            if any(lemma_senses(e) for e in entries):
                lemmas.add(display)
                lemma_of[display] = []
                continue
            targets = []
            for e in entries:
                for s in e.senses:
                    for t in list(s.get("f", ())) + list(s.get("a", ())):
                        if t not in targets and t != display:
                            targets.append(t)
            lemma_of[display] = targets

    # What no guess may be: a refused lemma; a form whose every lemma is refused, or whose every
    # Hunspell stem is (an inflection the editions do not list is judged with its stem).
    def refused_by_wiktionary(display: str) -> bool:
        if refused(wikt, language, display):
            return True
        targets = lemma_of.get(display, [])
        return bool(targets) and all(refused(wikt, language, t) for t in targets)

    def refused_form(display: str) -> bool:
        if refused_by_wiktionary(display):
            return True
        from_stems = stems.get(display, ())
        return bool(from_stems) and all(
            s != display and refused(wikt, language, s) for s in from_stems
        )

    # A guess is typed as its key form, with no accents. The word written as the key decides for
    # it (a refused noun's key is not saved by an accented verb form that shares its letters, a
    # past tense of a sailors' verb; and *paria* is not lost to an accented form of a verb). With
    # no word written so, any written form refused by Wiktionary's own entries refuses the key. A
    # form judged only by its Hunspell stem refuses a key when every form of it is refused: a stem
    # is a weaker witness (*abajó*'s stem must not take *abajo* away).
    refused_keys = 0
    displays = {}
    for key, forms in by_key.items():
        typed = [d for d in forms if d == key] or forms
        if any(refused_by_wiktionary(d) for d in typed) or all(refused_form(d) for d in forms):
            refused_keys += 1
        else:
            displays[key] = sorted(forms)
    accepted = set(displays)
    spelling_keys &= accepted
    kept = {d for forms in displays.values() for d in forms}
    lemmas &= kept
    lemma_of = {d: [t for t in ts if not refused(wikt, language, t)] for d, ts in lemma_of.items() if d in kept}

    zipf = frequency.zipf_table(language)
    _, one_spelling = scowl.read() if language == "en" else (None, set())

    excluded: dict = {}
    set_aside: dict = {}
    unlisted = 0
    candidates: dict = {}
    for key, forms in sorted(displays.items()):
        for display in forms:
            if display not in lemmas:
                continue
            entries = headword_entries(wikt, language, display)
            pos = parts_of_speech(wikt, language, display)
            kind = word_kind(wikt, language, display)
            reason = None
            if labelled(wikt, language, display):
                unlisted += 1
                continue
            if not pos:
                reason = "not a common word's part of speech (a name, an interjection, an affix...)"
            elif kind is None:
                reason = NOT_A_KIND
                set_aside[display] = (zipf.get(display, 0.0), pos[0])
            elif mostly_a_form(entries):
                reason = "an inflected form (every entry opens with one)"
            elif is_dated(wikt, language, display):
                reason = "archaic, obsolete, rare or regional in every sense"
            elif language == "it" and not folding.within_italian_alphabet(key):
                reason = "outside the Italian alphabet's 21 letters"
            elif zipf.get(display, 0) < config.MIN_ZIPF:
                reason = "too rare (not in wordfreq's list)"
            elif key not in spelling_keys:
                reason = "not in the spelling dictionary"
            elif language == "en" and display not in one_spelling:
                reason = "spelled two ways (British and American)"
            if reason:
                excluded.setdefault(reason, []).append(display)
                continue
            z = zipf.get(display, 0.0)
            current = candidates.get(key)
            if current is None or z > current.zipf:
                candidates[key] = Solution(key, display, z, kind, kinds=word_kinds(wikt, language, display))
    solutions = sorted(candidates.values(), key=lambda s: s.key)
    for s in solutions:
        s.level = config.level_of(language, s.zipf)
        # wordfreq counts a word with whatever else its letters spell, a name (*corea*, *cisco*)
        # or a form of another word (*tenia*): the build weighs such a frequency against the
        # translations' (`build.weigh`), once the glossary has them.
        shares = []
        if name_twin(wikt, language, s.display):
            shares.append("a name")
        s.twins = form_twins(wikt, language, s.display, stems.get(s.display, ()), displays.get(s.key, ()))
        # The other word must be common enough to be what the frequency counts: *estivo* is not
        # frequent for the sake of a verb no one uses.
        if any(zipf.get(t, 0.0) > s.zipf - config.SHARED_GAP for t in s.twins):
            shares.append("a form of another word")
        s.shares = tuple(shares)
    for reason in excluded:
        excluded[reason] = sorted(set(excluded[reason]))
    log(f"{language}-{length}: {len(accepted)} accepted ({refused_keys} refused), {len(lemmas)} lemmas, "
        f"{len(solutions)} candidate solutions")
    return LanguageWords(
        language, length, accepted, displays, lemma_of, lemmas, solutions, excluded,
        {k: len(v & accepted) for k, v in origin.items()},
        spelling_keys,
        refused_keys,
        unlisted,
        set_aside,
    )


def without(lw: LanguageWords, keys: set, reason: str) -> None:
    """Moves solutions out, for a reason found after the lexicon (a meaning missing)."""
    out = [s for s in lw.solutions if s.key in keys]
    lw.solutions = [s for s in lw.solutions if s.key not in keys]
    if out:
        lw.excluded[reason] = sorted(set(lw.excluded.get(reason, [])) | {s.display for s in out})
