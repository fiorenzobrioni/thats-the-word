"""The reading of the cards (PLANNING.md §6.4, ADR 0008): a word is a solution once its card is read.

A card is all the game says of a solution: its meaning in the three languages and its translations.
`choose.py` writes them unread. `cards` puts the unread ones in files, a line a card; a reader
answers with a line for each card that is not right, and none for the others; `apply` takes the
answers. A reader writes no definition: one that is wrong is refused, and the next most alike of
those people wrote takes its place, on a card to be read again; so do the meaning's other words
when the only translation is refused. A card thrown out comes back once with more translations to
choose among, for a common word is often lost to a bad one alone, then with the word's next meaning. A word with none
left is only taken away: no file says which it was, nor why, so none is a list of words to avoid.

    <number> x            the word is not one to find (its topic, its rarity), or its meaning is not
                          the word's, or no language describes it well
    <number> i e s        the definition is wrong in Italian, in English, in Spanish (any of them)
    <number> -word        this translation is wrong

The answers to `cards-07.txt` are `answers-07.txt`, beside it, and end with the line `# end`: silence
is a yes, so a file missing or left halfway stops the taking of them.
"""

import json
import re

from . import build, chosen, choose, config, glossary, lexicon, sources, wordnet

LETTERS = {"i": "it", "e": "en", "s": "es"}


def folder():
    return sources.cache_dir() / "cards"


def card(number: int, g: str, c: chosen.Chosen) -> str:
    said = []
    for letter, u in LETTERS.items():
        into = ", ".join(c.translations.get(u, ()))
        said.append(f"{letter}: {into + ' = ' if into else ''}{c.definitions[u]}")
    return f"{number} {g} {c.word.upper()} | " + " | ".join(said)


def deal(size: int, log=print) -> list:
    """Writes the unread cards, `size` a file, and which card each number is."""
    folder().mkdir(parents=True, exist_ok=True)
    for old in (*folder().glob("cards-*.txt"), *folder().glob("answers-*.txt")):
        old.unlink()
    unread = [(g, c) for g in config.LANGUAGES for c in chosen.read(g).values() if not c.read]
    files = []
    for n in range(0, len(unread), size):
        path = folder() / f"cards-{n // size + 1:02d}.txt"
        lines = [card(n + i, g, c) for i, (g, c) in enumerate(unread[n : n + size])]
        path.write_text("\n".join(lines) + "\n", encoding="utf-8", newline="\n")
        files.append(path)
    (folder() / "index.json").write_text(json.dumps([[g, c.word] for g, c in unread]), encoding="utf-8")
    log(f"{len(unread)} cards to read, {len(files)} files in {folder()}")
    return files


_ANSWER = re.compile(r"^(\d+)\s+(.+)$")


def parse(text: str) -> dict:
    """The answers, by card number: thrown out, the languages refused, the translations refused."""
    out: dict = {}
    for line in text.splitlines():
        if not line.strip() or line.strip().startswith("#"):
            continue
        m = _ANSWER.match(line.strip())
        if not m:
            raise ValueError(f"not an answer: {line!r}")
        number, said = int(m.group(1)), m.group(2).split("#")[0]
        answer = out.setdefault(number, {"out": False, "definitions": set(), "translations": set()})
        words = re.findall(r"-([^-\s]+)", said)
        answer["translations"].update(words)
        for mark in re.sub(r"-[^-\s]+", " ", said).split():
            if mark == "x":
                answer["out"] = True
            elif mark in LETTERS:
                answer["definitions"].add(LETTERS[mark])
            else:
                raise ValueError(f"not an answer: {line!r}")
    return out


def answers() -> dict:
    """The answers to every file dealt, or an error that names those not finished."""
    texts, missing = [], []
    for path in sorted(folder().glob("cards-*.txt")):
        answered = folder() / path.name.replace("cards", "answers")
        text = answered.read_text(encoding="utf-8") if answered.exists() else ""
        if text.rstrip().splitlines()[-1:] != ["# end"]:
            missing.append(answered.name)
        dealt = {int(line.split()[0]) for line in path.read_text(encoding="utf-8").splitlines()}
        strangers = sorted(set(parse(text)) - dealt)
        if strangers:
            # A reader once numbered the cards by their line in the file.
            raise SystemExit(f"{answered.name}: numbers of no card of its own: {strangers[:5]}")
        texts.append(text)
    if missing or not texts:
        raise SystemExit(f"not finished: {', '.join(missing) or 'no cards dealt'}")
    return parse("\n".join(texts))


def corrected(g: str, c: chosen.Chosen, answer: dict | None, chooser) -> chosen.Chosen | None:
    """The card after its reading: read, when nothing was wrong; unread, with what the chooser gives
    in place of what was refused, or with the word's next meaning; None when it has no other."""
    if answer is None:
        return chosen.replace(c, read=True)
    mended = _with_more_words(g, c, chooser) if answer["out"] else _mended(g, c, answer, chooser)
    return mended or chooser.other_meaning(g, c)


def _with_more_words(g: str, c: chosen.Chosen, chooser) -> chosen.Chosen | None:
    into = {u: chooser.other_words(g, u, c, ()) or words for u, words in c.translations.items()}
    known = all(set(words) <= set(c.translations[u]) for u, words in into.items())
    return None if known else chosen.replace(c, translations=into, read=False)


def _mended(g: str, c: chosen.Chosen, answer: dict, chooser) -> chosen.Chosen | None:
    new = bool(answer["definitions"])
    refused = {glossary._fold(w) for w in answer["translations"]}
    strangers = refused - {glossary._fold(w) for words in c.translations.values() for w in words}
    if strangers:
        raise ValueError(f"{c.word}: no such translation: {', '.join(sorted(strangers))}")
    into = {}
    for u, words in c.translations.items():
        into[u] = [w for w in words if glossary._fold(w) not in refused]
        if not into[u]:
            # The only one was wrong: the meaning's next word, to be read.
            into[u], new = chooser.other_words(g, u, c, refused), True
    if not all(into.values()):
        return None
    definitions = dict(c.definitions)
    gone = {u: [*c.refused.get(u, []), c.definitions[u]] for u in sorted(answer["definitions"])}
    for u, told in gone.items():
        definitions[u] = chooser.another(g, u, c, told)
        if definitions[u] is None:
            return None
    # A translation taken away from others leaves nothing new to read.
    return chosen.replace(c, translations=into, definitions=definitions, refused={**c.refused, **gone}, read=not new)


def apply(answers: dict, log=print) -> dict:
    """Takes the answers to every card dealt; returns the counts."""
    dealt = [tuple(x) for x in json.loads((folder() / "index.json").read_text(encoding="utf-8"))]
    strangers = [n for n in answers if n >= len(dealt)]
    if strangers:
        raise ValueError(f"no such cards: {strangers[:5]}")
    wikt = lexicon.Wiktionary(log=log)
    chooser = choose.Chooser(wikt, build.Glosses(glossary.Glossary(wikt)), wordnet.read(), choose.Likeness(log))
    counts = {"read": 0, "to read again": 0, "out": 0}
    choice = {g: chosen.read(g) for g in config.LANGUAGES}
    for n, (g, word) in enumerate(dealt):
        c = corrected(g, choice[g][word], answers.get(n), chooser)
        if c is None:
            del choice[g][word]
            counts["out"] += 1
        else:
            choice[g][word] = c
            counts["read" if c.read else "to read again"] += 1
    for g in config.LANGUAGES:
        chosen.write(g, choice[g].values())
    log(str(counts))
    return counts
