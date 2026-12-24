# Italian: what each filter kept out of the solutions

Written by `tools/words/build.py`. A lemma is counted under the first reason that holds, and named
nowhere in the repository: a build leaves the words in the sources' cache
(`tools/words/README.md`). Change a rule in `tools/words/pipeline/`, never a list.

| Reason | Lemmas |
|---|---|
| a coarse, derogatory or intimate sense (the editions' labels, its English translation's too, or its meaning's own words; counted, never named) | 93 |
| too rare (not in wordfreq's list) | 766 |
| outside the Italian alphabet's 21 letters | 119 |
| not a noun, an adjective or a verb first (an adverb, a pronoun, a preposition...) | 56 |
| not in the spelling dictionary | 72 |
| not a common word's part of speech (a name, an interjection, an affix...) | 15 |
| archaic, obsolete, rare or regional in every sense | 65 |
| an inflected form (every entry opens with one) | 31 |
| too rare, by its translations' frequency (§6.3) | 9 |
| no meaning read as the same in Italian, English and Spanish (§6.4) | 584 |

Written forms refused as guesses: 39.

## A frequency that is not the word's

The solutions, of every length, that took their translations' frequency in place of their
own, a name's or another word's form's (`build.weigh`): the frequency wordfreq counts, and
the one taken. Read them: a word lowered wrongly is a rule to change, not a line to edit.

- **4 letters** (1): stia (4.8 → 3.4)
- **5 letters** (2): credo (5.5 → 4.5), secca (4.0 → 2.9)
- **8 letters** (1): utilizzo (4.7 → 3.5)
