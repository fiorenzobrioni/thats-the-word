"""The wordnets: a word's meanings, each the same thing in the three languages (PLANNING.md §6.4).

Princeton's WordNet groups the English words that mean one thing under one number, with its
definition; the Italian wordnets (MultiWordNet, ItalWordNet) and the Spanish one (the Multilingual
Central Repository) hang their own words and definitions on the same numbers. A meaning read here is
therefore one meaning in the three languages, where a translation is only a word, with meanings of
its own: *treno* is the thing on rails, never what *train* also is of a dress.
"""

import collections
import dataclasses
import functools
import re
import zipfile

from . import sources

# The four files of WordNet, by the letter that ends a meaning's number, and the pipeline's names.
FILES = {"n": "noun", "v": "verb", "a": "adj", "r": "adv"}
KIND = {"n": "noun", "v": "verb", "a": "adj", "r": "adv"}
# A sense key's number for each part of speech (5 is an adjective near another).
_KEY_KINDS = {"1": "n", "2": "v", "3": "a", "4": "r", "5": "a"}
# The other languages' wordnets, in the order their words are read.
OTHERS = (("wordnet.it.multi", "it"), ("wordnet.it.ital", "it"), ("wordnet.es", "es"))
# WordNet writes a definition, then its examples between quotation marks.
_EXAMPLE = re.compile(r'; "')
_POSITION = re.compile(r"\([a-z]+\)$")


@dataclasses.dataclass
class Meaning:
    """One meaning: its words and definitions by language, and what it is linked to."""

    id: str  # its number in WordNet 3.0 and its part of speech, «04468005-n»
    field: str  # WordNet's own broad field, «noun.artifact»
    words: dict  # language -> words, the wordnet's order
    definitions: dict  # language -> definitions
    links: list  # (relation, the other meaning's id)
    rank: dict = dataclasses.field(default_factory=dict)  # English word -> (its sense number, its count)

    @property
    def kind(self) -> str:
        return KIND[self.id[-1]]

    @property
    def count(self) -> int:
        """How often the meaning was met in the texts WordNet's makers tagged by hand."""
        return sum(n for _, n in self.rank.values())


@dataclasses.dataclass
class Wordnet:
    meanings: dict  # id -> Meaning
    of_word: dict  # (language, word) -> its meanings, English ones by use

    def of(self, language: str, word: str) -> list:
        return self.of_word.get((language, word), [])


def _id(number: str, kind: str) -> str:
    # An adjective near another («s») is an adjective.
    return f"{number}-{'a' if kind == 's' else kind}"


def _word(text: str) -> str:
    return _POSITION.sub("", text).replace("_", " ")


def parse_line(line: str, kind: str, fields: list) -> Meaning:
    """A meaning, from its line in one of WordNet's data files."""
    left, _, gloss = line.partition(" | ")
    t = left.split()
    count = int(t[3], 16)
    words = [_word(t[4 + 2 * i]) for i in range(count)]
    rest = t[4 + 2 * count :]
    links = [(rest[1 + 4 * i], _id(rest[2 + 4 * i], rest[3 + 4 * i])) for i in range(int(rest[0]))]
    definition = _EXAMPLE.split(gloss.strip())[0].strip(" ;")
    return Meaning(
        _id(t[0], kind), fields[int(t[1])],
        collections.defaultdict(list, {"en": words}), collections.defaultdict(list, {"en": [definition]}), links,
    )


@functools.cache
def read() -> Wordnet:
    meanings: dict = {}
    of_word: dict = collections.defaultdict(list)
    with zipfile.ZipFile(sources.path("wordnet.en")) as archive:
        lines = lambda name: archive.read(f"wordnet/{name}").decode("latin-1").splitlines()  # noqa: E731
        fields = [line.split()[1] for line in lines("lexnames") if line.strip()]
        for kind, name in FILES.items():
            for line in lines(f"data.{name}"):
                if not line.startswith(" "):
                    m = parse_line(line, kind, fields)
                    meanings[m.id] = m
        # Every sense of an English word, numbered by use, with its count.
        for line in lines("index.sense"):
            key, number, order, count = line.split()
            word, _, rest = key.partition("%")
            m = meanings[_id(number, _KEY_KINDS[rest[0]])]
            word = word.replace("_", " ")
            m.rank[word] = (int(order), int(count))
            if m not in of_word["en", word]:
                of_word["en", word].append(m)
    for (language, word), found in of_word.items():
        found.sort(key=lambda m, w=word: (-m.rank[w][1], m.rank[w][0], m.id))
    for key, language in OTHERS:
        for line in sources.path(key).read_text(encoding="utf-8").splitlines():
            t = line.split("\t")
            if line.startswith("#") or len(t) < 3:
                continue
            m = meanings.get(_id(*t[0].split("-")))
            if m is None:
                continue
            if t[1].endswith(":lemma"):
                word = t[2].strip().replace("_", " ")
                if word not in m.words[language]:
                    m.words[language].append(word)
                    of_word[language, word].append(m)
            elif t[1].endswith(":def"):
                m.definitions[language].append(t[3].strip())
    return Wordnet(meanings, dict(of_word))
