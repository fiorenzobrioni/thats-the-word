"""The pipeline's choices, in one place, each with its reason (PLANNING.md §6, docs/words/README.md).

Changing a value here changes what the app ships: rebuild, read the report, and record the change
in PLANNING.md §15.
"""

import datetime
import pathlib

TOOLS = pathlib.Path(__file__).resolve().parent.parent
ROOT = TOOLS.parent.parent
LISTS = TOOLS / "lists"
MEANINGS = TOOLS / "meanings"
ASSETS = ROOT / "core" / "words" / "src" / "main" / "assets" / "words"
REPORT = ROOT / "docs" / "words"

LANGUAGES = ("it", "en", "es")
# The length 1.0 plays, and its daily schedule's (PLANNING.md §6.5).
LENGTH = 5
ATTEMPTS = 6
# The lengths the pipeline builds, measures and ships: 1.1's Bridge (*gatto / cat / gato*) and
# 1.2's variable length (VISION §8: 4 to 7 letters) need them, and the owner wanted them in the app
# already (§15, 14 Nov 2026, «Every length in the app»). Each has its accepted words, solutions and
# written forms; one glossary per interface language describes them all. A length's daily schedule
# is written with the mode that plays its dailies: once written it never changes.
LENGTHS = (3, 4, 5, 6, 7, 8)
SHIPPED_LENGTHS = LENGTHS

# The Spanish dictionaries read: Spain's, Mexico's and the Río de la Plata's (its voseo).
HUNSPELL = {"it": ("it_IT",), "es": ("es_ES", "es_MX", "es_AR")}

# Below this Zipf value a word is too rare to be fair even in Complete (from 1.5: the owner chose
# fewer words and surer ones, §15, 23 Dec 2026).
MIN_ZIPF = 2.7
# A guess that only Wiktionary knows is accepted when people use it: it is in wordfreq's list, from
# this value. Without it two English guesses in three were words no one has met, with no meaning to
# show and no one's eyes on them (§15, 23 Dec 2026).
MIN_ZIPF_GUESS = 1.5

# What a solution is, by its first entry's part of speech: a noun, an adjective or a verb (the
# owner's choice, §15, 14 Nov 2026). An adverb, a pronoun or a preposition stays a guess: its
# definition is grammar (*anche*, *which*, *desde*), not a thing to find.
SOLUTION_KINDS = ("noun", "adj", "verb")

# At most this many solutions a length, the most frequent kept (the owner's numbers): the rest of
# the words with a meaning stay guesses.
MAX_SOLUTIONS = {3: 600, 4: 1800, 5: 2500, 6: 2500, 7: 2000, 8: 1500}

# The part of speech shown beside a meaning, in the interface language (the glossary's fourth
# field): written by the pipeline like the meanings, as the word's own entry has it.
PART_OF_SPEECH = {
    "it": {"noun": "sostantivo", "adj": "aggettivo", "verb": "verbo"},
    "en": {"noun": "noun", "adj": "adjective", "verb": "verb"},
    "es": {"noun": "sustantivo", "adj": "adjetivo", "verb": "verbo"},
}

# The four levels' lower bounds, as Zipf frequencies (§6.3): Base, Intermediate, Advanced; Complete
# takes what is left. The same in the three languages, so that a level means the same frequency
# everywhere: Base from 4.5 (a word met about thirty times in a million, among a learner's first
# words), Intermediate from 3.5, Advanced from 3.1; Complete ends at `MIN_ZIPF`. The counts are in
# the report.
LEVEL_NAMES = ("Base", "Intermediate", "Advanced", "Complete")
LEVEL_THRESHOLDS = {
    "it": (4.5, 3.5, 3.1),
    "en": (4.5, 3.5, 3.1),
    "es": (4.5, 3.5, 3.1),
}


# A word whose letters spell something else too (a name, a form of another word) takes its
# translations' frequency when the most frequent of them is this far below its own: one unit of
# Zipf, ten times rarer (§6.3, `build.weigh`). Languages count a thing a little differently, never
# by so much.
SHARED_GAP = 1.0


def level_of(language: str, zipf: float) -> int:
    for level, bound in enumerate(LEVEL_THRESHOLDS[language]):
        if zipf >= bound:
            return level
    return len(LEVEL_THRESHOLDS[language])


# The daily schedule (§6.5): drawn from Base and Intermediate, shuffled with this seed, at least
# ten years long from the epoch: daily number 1, fixed by the owner (§15, 23 Dec 2026, which moved
# it from 1 November) and never moved after 1.0.0. The schedule's entries are by number, so it chose no word.
DAILY_LEVELS = (0, 1)
DAILY_SEED = "thats-the-word daily schedule, 12 Nov 2026"
EPOCH = datetime.date(2026, 12, 1)
SCHEDULE_YEARS = 10
# A meaning (§6.4), as the end card, the hint and the notebook show it: at most two lines on a
# phone (about 100 characters at the default text size), never cut with an ellipsis: a definition
# too long is shortened only where a clause or a sentence ends, else another sense is read, else
# the word has none (§15, 14 Nov 2026). A single word is a synonym or a translation, not a
# definition (*lungi*, «lontano»; *pooch*, «a dog»); two words of meaning can define (*tizio*,
# «individuo qualsiasi»), articles and prepositions not counted.
MEANING_MAX = 100
MEANING_MIN_WORDS = 2
# A meaning is read in a word's first sense and the finer senses under it (at most this many),
# or in the sense a translation table names: a later, rarer sense read in the first one's place
# showed *oveja* as mutton and *media* as a shipping loss (§15, 14 Nov 2026).
MEANING_SENSES = 5
# With no reliable translation, the meaning may still be read through the first candidates one
# source gives for the word's first sense (the translation itself is not shown).
MEANING_THROUGH_SINGLE = 2

# Whether a translation that one translation table alone gives, in the word's first sense, is shown
# (§6.4). Two agreeing sources are always enough.
SINGLE_TABLE_TRANSLATIONS = True

# How alike a solution's definitions must be to the meaning they define, from 0 to 1, as the model
# of `choose.py` measures it, for its card to be worth a reading: under it most are wrong. Read by
# hand on 120 words, 23 Dec 2026: one card in ten was wrong from 0.6 up, one in five from 0.5 to 0.6.
# A common word, of the daily's levels, is worth a reading on less: *cuore*, *gatto* and *gente* were
# lost to two dictionaries that say the same thing in other words.
LEAST_LIKENESS = 0.5
LEAST_LIKENESS_COMMON = 0.3
COMMON_ZIPF = 3.5
