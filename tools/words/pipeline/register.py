"""A sense's register, read from the labels Wiktionary's editors give it (PLANNING.md §6.2).

The game keeps no list of words to avoid: what keeps a word out is the editions' own labels, read
here as five kinds. Every pattern below names a *label* (a tag, a usage note, a category), never
a word, so the rules can be read, tested and changed without writing an offensive word anywhere.

- **Coarse** (`C`): vulgar, obscene, offensive, a slur, a swear word, blasphemous. A vulgar
  word said to be so «mildly» is vulgar still.
- **Mild** (`M`): coarse on a condition the edition itself writes («sometimes offensive»,
  «possibly offensive», «vulgar in some areas»), or offensive only «mildly»; a dysphemism.
- **Derogatory** (`D`): derogatory or pejorative.

  A solution may have none of the three anywhere, in any edition (*rosso*, whose one sense in
  many is derogatory, is never a word to find). A guess is refused when the editions make the
  word coarse, or when every one of them opens it with a coarse, mild or derogatory sense
  (`lexicon.verdict`).
- **Intimate** (`S`): the editions' topics of sex and of the body's private functions. A
  solution's first sense may not be one (a daily is everyone's); a guess is never refused for it.
- **Violent** (`V`): the editions' topics of sexual violence. A solution may have no such sense
  anywhere; a guess is never refused for it.

The three editions write their labels differently: the English edition's tags are regular
(`vulgar`, `derogatory`); the Italian and Spanish editions add usage notes in their own words
(«dispregiativo», «malsonante») and categories («Parole volgari-IT», «ES:Términos despectivos»).
The topics are the English edition's, the finest of the three (the other two file a body's part
under anatomy and no further). Where no edition labels the topic at all, a solution's meaning is
read in its own words (`of_sex`).
"""

import re

COARSE = "C"
MILD = "M"
DEROGATORY = "D"
INTIMATE = "S"
VIOLENT = "V"

_COARSE_TAGS = frozenset({"vulgar", "offensive", "slur", "obscene", "swear-word", "profanity", "blasphemous"})
# A slur is never mild, whatever else its line says («sometimes capitalised, ethnic slur»).
_NEVER_MILD_TAGS = frozenset({"slur", "swear-word", "obscene"})
_DEROGATORY_TAGS = frozenset({"derogatory", "pejorative", "disparaging"})
# A condition as the line of labels writes it, beside the label it is set on: the tag alone
# could belong to another label («sometimes capitalised, slur»; «possibly attributive, vulgar»),
# so a sense whose line the extract did not keep is as its label says, with no condition.
_CONDITION = re.compile(
    r"\b(?:sometimes|possibly|potentially|occasionally)\s+(?:now\s+)?(?:vulgar|offensive|obscene)\b|"
    r"\b(?:vulgar|offensive|obscene)\s+in\s+some\s+(?:areas|regions|countries|dialects|contexts)\b",
    re.I,
)
# A degree softens an offence (how a word is taken), not a vulgarity (what the word is).
_DEGREE_TAGS = frozenset({"mildly", "somewhat"})

# Usage notes, as the Italian and Spanish editions write them: the label's stem.
_COARSE_NOTE = re.compile(
    r"vulgar|volgar|malsonante|ofensiv|offensiv|insult|blasfem|bestemmi|osceno|obscen|sexista|slur|"
    r"profanit|swear",
    re.I,
)
# A note that names the label to deny it, or to speak of a language's history, or of a form that
# is only substandard: a Spanish «vulgarismo» is a word of the street, not an obscenity
# (*abajar*, to go down).
_NOT_A_LABEL = re.compile(
    r"\bnon volgar|lat[ií]n vulgar|latino volgare|antiguamente vulgar|incorrecto o vulgar|"
    r"vulgarism|volgarism|desprovist|of an offen[cs]e|of an offensive|criminal offen",
    re.I,
)
_DEROGATORY_NOTE = re.compile(r"despectiv|dispregiativ|spregiativ|derogativ|derogator|pejorativ|peggiorativ", re.I)
# A note that hedges itself («potenzialmente offensivo», «a volte spregiativo» stays derogatory).
_MILD_NOTE = re.compile(r"potenzialmente|a volte|talvolta|a veces|en algunos|in alcun", re.I)

_COARSE_CATEGORY = re.compile(
    r"swear words|slurs\b|parole volgari|t[ée]rminos malsonantes|t[ée]rminos vulgares|vulgarities|"
    r"offensive terms|profanit|blasfemi",
    re.I,
)
_DEROGATORY_CATEGORY = re.compile(
    r"t[ée]rminos despectivos|dispregiativ|^derogatory |derogatory terms|pejorative terms", re.I
)
# A harsher name for a thing than the thing needs (a graveyard's, of bones): not a word to find,
# and no insult to anyone.
_MILD_CATEGORY = re.compile(r"dysphemisms", re.I)
# The topics as each edition names them: «Sex» (English), «ES:Sexualidad» (Spanish), «Sessualità-IT»
# (Italian); and the English edition's finer ones.
_INTIMATE_CATEGORY = re.compile(
    r"^(?:[a-z]{2}:)?(?:sex|sexuality|sex positions|sexual acts|sexology|sexual slang|sexualidad|"
    r"sessualit[àa]|sesso|pornograf[ií]a|genitalia|male genitalia|female genitalia|bdsm|"
    r"prostitution|pornography|japanese pornography|erotic literature|masturbation|incest|feces|"
    r"urine)(?:-[a-z]{2,3})?$",
    re.I,
)
_VIOLENT_CATEGORY = re.compile(r"^(?:rape|pedophilia)$", re.I)

# How sure the English extract must be that a category belongs to a sense, out of 100. It files a
# page's categories under the sense it guesses and says how sure it is: a body's part under the
# word's one sense at 98, a slang sense's topic under a common word's first sense at 15.
SURE = 50


def of_tags(tags, line: str = "") -> set[str]:
    """The register a sense's tags and usage notes give it; `line` is the sense's own line of
    labels, as the edition writes it before the gloss, when the extract kept it."""
    out = set()
    lows = [tag.lower().strip() for tag in tags or ()]
    conditional = bool(_CONDITION.search(line))
    by_degree = bool(_DEGREE_TAGS & set(lows))
    never_mild = bool(_NEVER_MILD_TAGS & set(lows))
    for low in lows:
        if low in _COARSE_TAGS:
            mild = conditional or (by_degree and low == "offensive")
            out.add(MILD if mild and not never_mild else COARSE)
        elif low in _DEROGATORY_TAGS:
            out.add(DEROGATORY)
        elif _NOT_A_LABEL.search(low):
            continue
        elif _COARSE_NOTE.search(low):
            out.add(MILD if _MILD_NOTE.search(low) else COARSE)
        elif _DEROGATORY_NOTE.search(low):
            out.add(DEROGATORY)
    return out


def of_categories(names) -> set[str]:
    """The register a sense's or an entry's categories give it."""
    out = set()
    for name in names or ():
        name = name.strip()
        if _NOT_A_LABEL.search(name):
            continue
        if _COARSE_CATEGORY.search(name):
            out.add(COARSE)
        elif _DEROGATORY_CATEGORY.search(name):
            out.add(DEROGATORY)
        elif _MILD_CATEGORY.search(name):
            out.add(MILD)
        elif _VIOLENT_CATEGORY.search(name):
            out.add(VIOLENT)
        elif _INTIMATE_CATEGORY.search(name):
            out.add(INTIMATE)
    return out


def guessed(category) -> bool:
    """Whether the extract filed a page's category under a sense by guessing (by the words the
    gloss and the category share), and not because the sense's own templates gave it."""
    return isinstance(category, dict) and category.get("source") == "w+disamb"


def sure(category) -> bool:
    """Whether a category the extract files under a sense is that sense's: one the sense's own
    templates gave it (a plain name, or a page with one sense), or one the extract guessed with
    more than `SURE` in a hundred.

    A guess, however sure, is believed for a topic and never for a register (`TOPICS`): a sense
    that is vulgar has the label in its own tags, and the guess files a page's «swear words»
    under the sense with the longest gloss, a word's plain first one."""
    if not guessed(category):
        return True
    weights = [int(x) for x in str(category.get("_dis") or category.get("_dis1") or "").split() if x.isdigit()]
    return bool(weights) and max(weights) > SURE


# The labels that are topics: what a sense is about, not how the word is taken.
TOPICS = frozenset({INTIMATE, VIOLENT})


# The topic of sex as a meaning says it itself, in the three languages: the adjectives a
# dictionary defines with (of sex, of its organs, of desire). The editions leave whole words of
# the topic with no category (a relation between relatives, an adjective of the organs), and such
# a word is no word to find (the owner, PLANNING.md §15, 15 Dec 2026). These name the topic, as
# the categories above do, and no word a rule keeps out.
_OF_SEX = re.compile(r"\b(?:sexual|sessual|genital|er[oó]tic)", re.I)
# A biologist's sentence is not the topic: a young animal is one «before sexual maturity».
_OF_LIFE = re.compile(
    r"sexual (?:reproduction|maturity)|sexually (?:im)?mature|riproduzione sessuale|"
    r"maturità sessuale|reproducción sexual|madurez sexual",
    re.I,
)


def of_sex(text: str) -> bool:
    """Whether a word, a translation or a definition says the topic of sex in its own words."""
    return bool(_OF_SEX.search(_OF_LIFE.sub("", text)))


def code(labels) -> str:
    """The labels as the reduced files keep them: their letters, sorted."""
    return "".join(sorted(labels))
