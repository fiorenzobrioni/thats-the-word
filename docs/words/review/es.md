# Spanish: what each filter kept out of the solutions

Written by `tools/words/build.py`. A lemma is counted under the first reason that holds, and named
nowhere in the repository: a build leaves the words in the sources' cache
(`tools/words/README.md`). Change a rule in `tools/words/pipeline/`, never a list.

| Reason | Lemmas |
|---|---|
| a coarse, derogatory or intimate sense (the editions' labels, its English translation's too, or its meaning's own words; counted, never named) | 218 |
| not in the spelling dictionary | 186 |
| too rare (not in wordfreq's list) | 1,948 |
| not a noun, an adjective or a verb first (an adverb, a pronoun, a preposition...) | 56 |
| archaic, obsolete, rare or regional in every sense | 111 |
| not a common word's part of speech (a name, an interjection, an affix...) | 34 |
| an inflected form (every entry opens with one) | 43 |
| too rare, by its translations' frequency (§6.3) | 18 |
| no meaning read as the same in Italian, English and Spanish (§6.4) | 749 |

Written forms refused as guesses: 123.

## A frequency that is not the word's

The solutions, of every length, that took their translations' frequency in place of their
own, a name's or another word's form's (`build.weigh`): the frequency wordfreq counts, and
the one taken. Read them: a word lowered wrongly is a rule to change, not a line to edit.

- **4 letters** (2): pasa (5.5 → 3.1), haya (5.3 → 3.3)
- **5 letters** (1): dicha (4.8 → 3.8)
- **6 letters** (1): dejado (4.8 → 3.6)
- **7 letters** (2): ecuador (4.8 → 3.3), córdoba (4.6 → 2.8)
