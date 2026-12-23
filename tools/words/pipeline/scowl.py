"""English words from SCOWL (PLANNING.md §6.1, §6.2).

SCOWL's lists are already expanded (every plural and every tense is a line) and split by size (10
the most common, 95 the rarest) and by spelling: `english` holds what every spelling shares,
`american`, `british`, `british_z` (the -ize British), `canadian` and `australian` what is one
spelling's own, and `variant_1` to `_3` the variants, from the accepted to the seldom seen.

- **Accepted**: every list, every spelling's variants with them, up to size 80. Both spellings are
  accepted (VISION §6). Up to 70, and with the first variants alone, once Wiktionary's own words were
  cut to those people use, real words were refused (*podia*, *conches*, *cowrote*); 95, the last
  size, is words almost no one has met (PLANNING §15, 23 Dec 2026).
- **One spelling**: a word that both the American and the British lists have (the shared list
  or each spelling's own), at any size. A word that only one of them has is spelled two ways and
  is never a solution (VISION §6): *color*, *colour*, *gray*, *grey*, *ax*, *axe*. (SCOWL's
  variant lists cannot say it alone: they hold *among* beside *amongst*.)
"""

import functools
import re
import tarfile

from . import sources

ACCEPTED_SIZE = 80
# A word's lists, and the two that hold what is written with a capital: `proper-names` (*Trump*,
# *Nick*) and `upper`, where most names are (*Henry*, *Lewis*, *Smith*), with the titles and the
# peoples (*Doctor*, *English*).
_NAME = re.compile(r"final/([a-z_0-9]+)-(words|proper-names|upper)\.(\d+)$")


def _lists():
    with tarfile.open(sources.path("scowl"), "r:gz") as tar:
        for member in sorted(tar.getmembers(), key=lambda m: m.name):
            match = _NAME.search(member.name)
            if not match or not member.isfile():
                continue
            stream = tar.extractfile(member)
            if stream is None:
                continue
            words = stream.read().decode("iso-8859-1").split()
            if match.group(2) == "words":
                yield match.group(1), int(match.group(3)), words
            else:
                yield match.group(1) + "-names", int(match.group(3)), words


def read() -> tuple[set[str], set[str]]:
    """The accepted words (as written) and the words both spellings write the same way."""
    accepted, american, british = set(), set(), set()
    for name, size, words in _lists():
        if not name.endswith("-names") and size <= ACCEPTED_SIZE:
            accepted.update(words)
        if name in ("english", "american"):
            american.update(words)
        if name in ("english", "british"):
            british.update(words)
    return accepted, american & british


@functools.cache
def _sizes() -> tuple[dict, dict]:
    """The smallest size each word and each name is listed at (smaller is more common)."""
    words, names = {}, {}
    for name, size, items in _lists():
        target = names if name.endswith("-names") else words
        for w in items:
            key = w.lower() if target is names else w
            if size < target.get(key, 999):
                target[key] = size
    return words, names


def is_name(word: str) -> bool:
    """Whether SCOWL lists the word with a capital too, at any size."""
    return word.lower() in _sizes()[1]


def name_outranks(word: str) -> bool:
    """Whether SCOWL lists the word with a capital at a more common size than without.

    wordfreq folds case, so *lewis* has Lewis's frequency; SCOWL lists *Lewis* at size 50 and
    *lewis* at 70. A title is listed so too (*Doctor* at 10, *doctor* at 20), so this is read only
    when nothing better says how common the word is (`build.weigh`).
    """
    words, names = _sizes()
    return names.get(word, 999) < words.get(word, 999)
