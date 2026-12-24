# English: what each filter kept out of the solutions

Written by `tools/words/build.py`. A lemma is counted under the first reason that holds, and named
nowhere in the repository: a build leaves the words in the sources' cache
(`tools/words/README.md`). Change a rule in `tools/words/pipeline/`, never a list.

| Reason | Lemmas |
|---|---|
| a coarse, derogatory or intimate sense (the editions' labels, its English translation's too, or its meaning's own words; counted, never named) | 310 |
| too rare (not in wordfreq's list) | 4,265 |
| not a noun, an adjective or a verb first (an adverb, a pronoun, a preposition...) | 170 |
| archaic, obsolete, rare or regional in every sense | 613 |
| an inflected form (every entry opens with one) | 96 |
| not in the spelling dictionary | 124 |
| spelled two ways (British and American) | 37 |
| not a common word's part of speech (a name, an interjection, an affix...) | 58 |
| too rare, by its translations' frequency (§6.3) | 33 |
| no meaning read as the same in Italian, English and Spanish (§6.4) | 1,356 |

Written forms refused as guesses: 193.

## A frequency that is not the word's

The solutions, of every length, that took their translations' frequency in place of their
own, a name's or another word's form's (`build.weigh`): the frequency wordfreq counts, and
the one taken. Read them: a word lowered wrongly is a rule to change, not a line to edit.

- **3 letters** (1): won (5.2 → 3.5)
- **4 letters** (4): will (6.5 → 4.8), nick (4.6 → 3.3), ford (4.5 → 3.0), auto (4.5 → 3.4)
- **5 letters** (5): going (5.9 → 4.7), found (5.7 → 3.9), thank (5.5 → 4.1), china (5.1 → 3.5), flint (3.8 → 2.7)
- **6 letters** (4): amazon (4.5 → 2.8), miller (4.5 → 2.8), riding (4.5 → 3.1), potter (4.1 → 2.7)
- **7 letters** (6): minutes (5.3 → 4.2), pointed (4.5 → 2.8), android (4.4 → 3.0), pulling (4.3 → 2.8), scratch (4.2 → 3.1), shaking (4.1 → 2.8)
- **8 letters** (4): changing (4.8 → 3.5), offering (4.6 → 3.5), pressing (4.1 → 3.1), clearing (4.0 → 2.9)

Advanced at least by SCOWL's sizes (4): dutch, german, pascal, rand
