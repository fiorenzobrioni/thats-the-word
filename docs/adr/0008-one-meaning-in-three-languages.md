# ADR 0008: One meaning in three languages, and the topics read from a tree

- Status: accepted by the owner (PLANNING §15, 23 Dec 2026, «The words by their meaning»). Amends
  ADR 0005's decisions 5 and 6 (where a meaning comes from) and ADR 0006's decision 2 (what keeps a
  word out of the solutions); their other decisions stand.
- Date: 2026-12-23

## Context

The owner found many of the dictionaries' meanings wrong, some missing, and words that do not
belong in the game among the solutions. The shipped files were read and measured:

- **The meanings in another language were wrong between one time in seven and one in three.** A
  foreign word was explained through its translation, read in that word's first sense: *treno* as
  what a *train* is of a dress, *mamma* as an embalmed *mummy*, *widow* as a flower. A translation is
  a word, with meanings of its own: no rule on words could mend it.
- **The editions' labels leave most words of a hard topic without any.** A word of the body's
  private parts was a day's word; nothing kept death, drugs or violence out of the dailies.
- **Two English guesses in three came from Wiktionary alone**, most of them words no one uses.

No free dictionary of the three languages is ready to use: the publishers' are closed, the open
ones derive from Wiktionary. The wordnets are open, and hang the words of each language on the same
numbered meanings: Princeton's WordNet, MultiWordNet and ItalWordNet, the Multilingual Central
Repository. They have 95 to 99 in 100 of the words that can be solutions.

## Decisions

1. **A solution has one meaning, WordNet's number for it**, and the three languages describe that
   one (`tools/words/pipeline/wordnet.py`, `choose.py`). It is the one the word's own dictionary's
   first senses are most like, its translations agree with, and the texts meet most.
2. **A definition is one people wrote**, but for decision 9: WordNet's in English; in Italian and Spanish the
   wordnets' or Wiktionary's, whichever is most like the meaning's own. Machine translation was tried
   and dropped: it made a donkey descend from a vulgar word.
3. **How alike two sentences are is measured by a small model run on the machine that chooses**
   (`paraphrase-multilingual-MiniLM-L12-v2`, Apache-2.0, 220 MB). It writes nothing and ships
   nowhere. Its choices are committed, `tools/words/meanings/<language>.jsonl`, and the build reads
   them with Python's standard library alone, so a rebuild writes the same bytes everywhere.
4. **A word is a solution once its card was read** (`reading.py`). A card is all the game says of a
   word: three definitions and its translations. Each was read by Claude (Opus), the owner's choice,
   in the conversation this was made in; nothing in the build or the app calls a model. A reader
   writes no definition: one that is wrong gives way to the next most alike of those people wrote,
   on a card read again; a wrong translation is taken away; a card thrown out comes back with more
   translations, then with the word's next meaning, and then is gone, and no file names it.
   Likeness only says what is worth a reading: 0.5 of 1, and 0.3 for a common word.
5. **A topic is a place in WordNet's tree** (`topics.py`): a rule names the topic at its root, never
   the words under it, so no list of words to avoid exists still. Sex, the body's private parts and
   functions, hatred and violence are never words to find; death, drugs and grave illness are words
   of free play, never of a day. The editions' labels go on deciding as before.
6. **Fewer words, surer**: a solution's frequency starts at 2.7 of Zipf (it was 1.5). Complete, the
   last level, now begins at 3.1, so the four levels all have words of their own.
7. **A guess that only Wiktionary knows** is accepted when wordfreq's list has it from 1.5.
8. **A guess that is no solution** shows its translations and what the interface's own dictionary
   says of it, never a translation's first sense: a meaning missing is better than one wrong.

9. **The commonest words have the game's own words where the sources fail** (the owner, 23 Dec 2026).
   *Città*, *musica*, *felice*, *city* had no good free definition in one language or another. Theirs
   are in `tools/words/meanings/written.txt`, a line a meaning, written by Claude for this game and
   checked line by line by readers who had not written them. One line serves every word of its meaning
   in the three languages. A card chosen among the sources comes before it, the build refuses a line
   that breaks a rule (`written.py`), and the app's credits say that some are the game's own.
10. **A card may be kept from the days** (the owner, 24 Dec 2026). A word can be a fair one to find and
   still not be one for everybody's day; a topic's root says that of many words at once, and the owner
   chose a few. Such a card has `"daily": false` in `meanings/`, with no reason beside it: the word
   is a solution in every other way to play. It is a mark on what the game says of a word, as its
   level is, not a list of words to avoid, and only the owner's word puts it there.

## Consequences

- The words' report (`docs/words/README.md`) counts the solutions, the daily pool and the meanings
  that wait to be read.
- A choice is run by hand (`build.py choose`, then `cards` and `read`) when a source or a rule
  changes, with one package more than the build (`tools/words/requirements-choose.txt`). Cards
  already read are kept.
- 609 lines of the game's own (decision 9) add 1,115 solutions to the 10,699 chosen among the sources.
- Before the reading one card in three had something to mend, mostly the sources' own text, which no
  rule can see. After it, 102 approved cards drawn at random were read once more: two had a
  definition of another sense, about six a lesser fault.
- Four sources more to credit, all compatible with the GPL-3.0 (`licenses/README.md`).
