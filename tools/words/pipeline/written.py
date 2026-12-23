"""The definitions written for the game (PLANNING.md §6.4, ADR 0008).

Every other definition is one people wrote, chosen among the free sources. For the commonest words
no source says well in the three languages (*città*, *musica*, *felice*) the game has its own, in
`meanings/written.txt`, a line a meaning:

    noun | it: città = Centro abitato grande… | en: city = … | es: ciudad, urbe = …

Each language gives the words that have the meaning, best first, then what it says of it. A line
makes a card for each of its words that has none chosen, translated by the other languages' words;
a word with a card already is there as a translation alone. The file is read by every build, and
one line that breaks a rule stops it.
"""

import functools

from . import chosen, config, glossary, register

FILE = "written.txt"
KINDS = {"noun", "adj", "verb"}


def parse_line(line: str) -> tuple:
    """A line's part of speech, its words and its definitions, by language."""
    kind, *parts = [p.strip() for p in line.split("|")]
    words, definitions = {}, {}
    for part in parts:
        language, _, said = part.partition(":")
        listed, _, definition = said.partition(" = ")
        words[language.strip()] = [w.strip() for w in listed.split(",") if w.strip()]
        definitions[language.strip()] = definition.strip()
    if kind not in KINDS or set(words) != set(config.LANGUAGES) or not all(words.values()):
        raise ValueError(f"not a meaning: {line!r}")
    return kind, words, definitions


def faults(kind: str, words: dict, definitions: dict) -> list:
    """What is wrong with a line, for whoever writes it: every definition is a hint too, so none
    says a word of the meaning, in any language."""
    out = []
    every = [w for listed in words.values() for w in listed]
    for u, text in definitions.items():
        if not text or len(text) > config.MEANING_MAX:
            out.append(f"{u}: {len(text)} characters, {config.MEANING_MAX} at most")
        elif text[0] != text[0].upper() or text.endswith(".") or glossary.typography(text) != text:
            out.append(f"{u}: a capital first, no full stop, no loose marks")
        if len(text.split()) < 2:
            out.append(f"{u}: a definition, not a synonym")
        told = [w for w in every if glossary.leaks(text, (w,))]
        if told:
            out.append(f"{u}: says {', '.join(told)}")
        if register.of_sex(text):
            out.append(f"{u}: of a topic no solution has")
    return out


@functools.cache
def lines() -> tuple:
    path = config.MEANINGS / FILE
    if not path.exists():
        return ()
    rows = path.read_text(encoding="utf-8").splitlines()
    return tuple(r for r in rows if r.strip() and not r.startswith("#"))


def read(language: str) -> dict:
    """The cards the written lines give a language's words."""
    out: dict = {}
    for line in lines():
        kind, words, definitions = parse_line(line)
        wrong = faults(kind, words, definitions)
        if wrong:
            raise ValueError(f"{line!r}: {'; '.join(wrong)}")
        others = {u: listed[:3] for u, listed in words.items() if u != language}
        for word in words[language]:
            out.setdefault(word, chosen.Chosen(word, kind, "", 1.0, definitions, others, read=True))
    return out
