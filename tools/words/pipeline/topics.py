"""What a meaning is about, read from WordNet's own tree (PLANNING.md §6.2).

The editions' labels say how a word is taken (`register.py`); they leave most words of a hard topic
without any. WordNet puts every noun and verb under what it is a kind of, so a topic is a place in
that tree: a rule names the topic at its root, never the words under it, and no list of words to
avoid exists here either. Two weights (the owner, PLANNING §15, 23 Dec 2026):

- **Never** a word to find: sex, the body's private parts and functions, hatred, violence.
- **Not a daily**, a word of free play alone: death, drugs, grave illness.

A guess is never refused for its topic.
"""

import collections

from . import wordnet

NEVER, NOT_DAILY, PLAIN = 2, 1, 0

# A topic's roots: a meaning is named by its first word and its field in WordNet, and where the files
# have another meaning of that name before the one meant, by its number.
ROOTS = {
    NEVER: (
        # sex
        ("sexual activity", "noun.act"), ("sexual relation", "noun.act"),
        "00854717-n",  # perversion, of sex; not the turning of a thing to a wrong use
        ("sexual desire", "noun.feeling"),
        ("reproductive organ", "noun.body"), ("sex organ", "noun.body"), ("erogenous zone", "noun.body"),
        ("prostitute", "noun.person"), ("libertine", "noun.person"), ("brothel", "noun.artifact"),
        ("copulate", "verb.contact"),
        # the body's private parts and functions, and what covers them
        ("body waste", "noun.substance"), ("excretion", "noun.process"), ("excrete", "verb.body"),
        ("buttocks", "noun.body"), ("breast", "noun.body"), ("mammary gland", "noun.body"),
        ("anus", "noun.body"), ("undergarment", "noun.artifact"),
        # hatred
        ("racism", "noun.cognition"), ("racism", "noun.act"), ("racist", "noun.person"),
        ("bigotry", "noun.cognition"), ("Nazi", "noun.person"), ("fascism", "noun.cognition"),
        ("genocide", "noun.act"),
        ("slave", "noun.person"), ("slavery", "noun.state"), ("slavery", "noun.act"),
        # violence
        ("torture", "noun.act"), ("sexual assault", "noun.act"), ("rape", "verb.contact"), ("rape", "verb.social"),
        ("murder", "noun.act"), ("killing", "noun.act"), ("kill", "verb.contact"), ("massacre", "noun.act"),
        ("murderer", "noun.person"), ("killer", "noun.person"),
        ("terrorism", "noun.act"), ("terrorist", "noun.person"),
    ),
    NOT_DAILY: (
        # death
        ("death", "noun.event"), ("death", "noun.state"),
        "00358431-v",  # to die, of the body; not of the soul
        ("dead person", "noun.person"), ("dead body", "noun.body"), ("cadaver", "noun.body"),
        ("burial", "noun.act"), ("coffin", "noun.artifact"), ("grave", "noun.artifact"),
        # drugs
        ("drug of abuse", "noun.artifact"), ("narcotic", "noun.artifact"), ("controlled substance", "noun.artifact"),
        ("drug addict", "noun.person"), ("drug addiction", "noun.state"),
        # grave illness
        ("malignancy", "noun.state"), ("malignant tumor", "noun.state"), ("tumor", "noun.state"),
        ("plague", "noun.state"), ("sexually transmitted disease", "noun.state"),
        ("leprosy", "noun.state"), ("mental illness", "noun.state"),
    ),
}
# Places under those roots that the topic does not reach: a drink, a smoke, an embrace, a sweat.
OUTSIDE = (
    ("alcohol", "noun.food"), ("tobacco", "noun.artifact"), ("smoking", "noun.act"),
    ("kiss", "noun.act"), ("caressing", "noun.act"), ("caress", "noun.act"), ("embrace", "noun.act"),
    ("perspiration", "noun.substance"), ("perspiration", "noun.process"), ("sweat", "noun.substance"),
    ("lover", "noun.person"), ("sufferer", "noun.person"),
)
# WordNet's own usage labels, as it links a meaning to them.
LABELS = frozenset({"ethnic slur", "obscenity", "disparagement"})
# The relations read: a kind of; an adjective of, an attribute of, much the same as.
_KIND_OF = ("@", "@i")
_SAID_OF = ("\\", "=", "&")
_DERIVED = "+"
_USAGE = ";u"

# A word is of a topic when this share of its use is, whatever meaning it is described with.
SHARE = 0.35


class Topics:
    def __init__(self, net: wordnet.Wordnet):
        self.net = net
        named = collections.defaultdict(list)
        # A root is named by a meaning's first word before any other of its words.
        for m in net.meanings.values():
            named[m.words["en"][0], m.field].append(m)
        for m in net.meanings.values():
            for word in m.words["en"][1:]:
                named[word, m.field].append(m)
        self.roots: dict = {}
        self.missing = []
        for weight, roots in ROOTS.items():
            for root in roots:
                found = root if root in net.meanings else named[root][0].id if root in named else None
                if found is None:
                    self.missing.append(root)
                    continue
                self.roots.setdefault(found, weight)
        self.outside = {named[root][0].id for root in OUTSIDE if root in named}
        self._weights: dict = {}

    def _up(self, meaning: str) -> int:
        """The heaviest root a meaning is a kind of."""
        weight, left, seen = PLAIN, [meaning], set()
        while left:
            here = left.pop()
            if here in seen or here in self.outside or here not in self.net.meanings:
                continue
            seen.add(here)
            weight = max(weight, self.roots.get(here, PLAIN))
            left += [other for relation, other in self.net.meanings[here].links if relation in _KIND_OF]
        return weight

    def of(self, meaning: str) -> int:
        """A meaning's topic: its own, and for an adjective, which is a kind of nothing, that of
        what it is said of."""
        if meaning not in self._weights:
            weight = self._up(meaning)
            for relation, other in self.net.meanings[meaning].links:
                derived = relation == _DERIVED and meaning[-1] == "a" and other[-1] == "n"
                if relation in _SAID_OF or derived:
                    weight = max(weight, self._up(other))
                if relation == _USAGE and LABELS & set(self.net.meanings[other].words["en"][:1]):
                    weight = NEVER
            self._weights[meaning] = weight
        return self._weights[meaning]

    def of_word(self, language: str, word: str) -> int:
        """A word's topic: the heaviest one that a fair share of its use is of."""
        share = collections.Counter()
        for m in self.net.of(language, word):
            share[self.of(m.id)] += 1 + (m.rank[word][1] if language == "en" else m.count)
        total = sum(share.values())
        return max((t for t, n in share.items() if n >= SHARE * total), default=PLAIN)
