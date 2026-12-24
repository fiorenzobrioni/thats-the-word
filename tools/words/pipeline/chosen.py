"""The meanings chosen for the solutions, as the build reads them (PLANNING.md §6.4).

`choose.py` writes `tools/words/meanings/<language>.jsonl`: for each word that can be a solution, the
one meaning it has in the game, and what the three languages say of it. The choice needs a small
model that measures how alike two sentences are; the build does not: it reads the file, so a
rebuild writes the same bytes on every machine. A word is a solution once its card was read
(`reading.py`).
"""

import dataclasses
import json

from . import config


@dataclasses.dataclass(frozen=True)
class Chosen:
    word: str
    kind: str  # noun, adj, verb
    meaning: str  # WordNet's number for it; none when it was written for the game (`written.py`)
    likeness: float  # how alike the three definitions are, the least alike of them (0 to 1)
    definitions: dict  # interface language -> the definition
    translations: dict  # the other two languages -> words, best first
    read: bool = False  # whether its card was read, and nothing in it was wrong
    daily: bool = True  # whether a day may have it: a reader leaves a card to the other ways to play
    refused: dict = dataclasses.field(default_factory=dict)  # language -> definitions a reader refused
    tried: list = dataclasses.field(default_factory=list)  # the meanings a reader threw out before this


def replace(c: Chosen, **changes) -> Chosen:
    return dataclasses.replace(c, **changes)


def path(language: str):
    return config.MEANINGS / f"{language}.jsonl"


def line(c: Chosen) -> str:
    said = dataclasses.asdict(c)
    for told in ("refused", "tried"):
        # What was refused matters only until the card is right.
        if c.read or not said[told]:
            del said[told]
    if c.daily:
        del said["daily"]
    return json.dumps(said, ensure_ascii=False, separators=(", ", ": "))


def write(language: str, found) -> None:
    path(language).parent.mkdir(parents=True, exist_ok=True)
    rows = sorted(found, key=lambda c: (len(c.word), c.word))
    path(language).write_bytes("".join(line(c) + "\n" for c in rows).encode("utf-8"))


def read(language: str) -> dict:
    """Every chosen meaning of a language's words, by word."""
    out = {}
    for row in path(language).read_text(encoding="utf-8").splitlines():
        c = Chosen(**json.loads(row))
        out[c.word] = c
    return out
