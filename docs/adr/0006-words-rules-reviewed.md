# ADR 0006: The words' rules reviewed (what is refused, the kinds, the frequencies)

- Status: accepted by the owner's go on the review (PLANNING §15, 15 Dec 2026, «The words' rules
  reviewed»); what is left for the owner to say is in §15's Open list (27, 28).
  Amends ADR 0005's decisions 1, 2, 3, 8 and 9; its other decisions stand.
- Date: 2026-12-15

## Context

A review of the shipped word files against their sources found the rules of ADR 0005 wrong in
both directions. Words no guess should be were accepted: the feminine, the plural and the
diminutive of a refused word (their first sense is «female equivalent of», which no label marks),
variants and respellings of one. Everyday words were refused: a saw, a pea, a ball's plural, a
verb with its pronoun, a common Spanish verb whose page (not whose sense) is in a category of
swear words. Words of delicate topics were dailies (a body's private parts, in the three
languages). A name's frequency made a rare homograph a daily (*corea*, *alice*, *henry*), and an
unaccented verb form's did the same (*tenia*). The part of speech was the first entry's, which the
editions order by age (*gente* an adjective). The owner asked for all of it to be set right, with
no compatibility to keep (nothing is published) and one priority: no offensive word in the game.

Three facts about the sources decided the rules:

- The English extract (wiktextract) files a page's categories under the sense it guesses, and
  says how sure it is (a weight out of 100 for each sense). A body's part is filed under its one
  sense at 98; a slang sense's topic under a common word's first sense at 15; a page's «swear
  words» under the sense with the longest gloss, often the plain one.
- The editions hedge their own labels («sometimes offensive», «vulgar in some areas»), and the
  extract keeps the hedge as a tag beside the label.
- The Italian and Spanish editions have no topic finer than anatomy; the English edition has
  (sex, genitalia, and a dozen more), for English words only.

## Decisions

1. **Five kinds of label** (`register.py`): coarse, mild, derogatory, and two topics, intimate
   and sexual violence. Mild is a coarse label on a condition the edition writes, an offence said
   to be mild, or a dysphemism; a vulgar word said to be so «mildly» stays coarse. A guessed
   category is believed for a topic when the extract is sure (more than 50 in 100), never for a
   register: a sense that is vulgar has the label in its own tags. A guessed register is the
   entry's, and speaks for a sense only when the edition has one entry of one sense for the word.
2. **A solution** has no coarse, mild or derogatory sense in any edition and none of sexual
   violence; its first sense is not intimate; and an Italian or Spanish word's first agreed
   English translation is neither intimate in its first sense nor coarse (`build.keep_plain`):
   the topic is read where the translation has it, since its own editions do not say. And no
   solution's meaning says the topic of sex in its own words (`register.of_sex`: the word, its
   translations, its three definitions). The owner asked for it on the review's results: the
   editions give no category at all to whole words of the topic (the English one has none for a
   relation between relatives, nor for the adjective of the organs), so no label could be read.
   The rule names the topic, three adjectives a dictionary defines with, as the categories'
   names do; it is no list of words, and a word it keeps out is counted and never written. It
   takes a few plain words with it (a garment defined by what it covers), the price of the
   owner's priority; a sentence of biology is set aside. A guess is not refused for it.
3. **A guess is refused** (`lexicon.verdict`) as coarse when most editions open it so; or one
   edition alone makes it so (most senses of its first entry), its own language's, or another
   that opens with the coarse sense; or most of its senses are coarse, the editions counted
   together. And as harsh when every edition opens it with a derogatory, mild or coarse sense
   (a draft let a mild sense refuse nothing: words «sometimes offensive» in their only sense
   were typed, a few dozen of them slurs with a hedge). One edition's order is never a verdict
   by itself. **Who may decide alone** was measured twice. A
   draft let a word's own edition gainsay any other that labelled it, to free a Spanish word the
   Italian edition's one line called vulgar: it also freed every vulgar word the Spanish and
   Italian editions leave unlabelled, which the English edition labels (the two leave many). So:
   the English edition's label on a sense's own line stands against the own edition's silence;
   a page it only files among the offensive terms, as an everyday insult is, does not, when the
   own edition has the word and labels nothing of it; and the third edition (the Italian one on
   a Spanish or English word, and so on) decides alone only when neither edition that knows the
   language has the word, or one of them says a sense of it coarse. Refusing a word built on a
   refused one (a compound, a derivative the editions list without a label) was measured and
   dropped: of what it added to the labels, most was a plain word that only ends like one.
4. **A form or a variant shares the verdict of the word it is of.** An inflection is judged with
   its lemma whatever senses of its own follow, and is refused when every lemma is; a variant of
   a refused word is refused (a word written as one that its page writes as two takes the
   harshest of the two); a clipping of a plain word is plain; a euphemism is not what it stands
   for; a word that is also a plain word in another entry is that word. A word refused only as
   harsh passes on a harsh verdict, not a coarse one.
5. **Derogatory words stay refused**, when every edition opens them so, and a hedged offence
   («sometimes offensive», a mild label) counts with them. A first draft let them be typed, to
   free a handful of mild words (for one who hoards, for one who is clumsy); it also freed
   sexist and homophobic words the editions tag «derogatory» and nothing more, and words of
   hatred an edition hedges. The labels do not tell the two apart, and the owner's priority
   decides: both go.
6. **A key is refused by the form that is typed as the key** (*paria*, not *paría*), any form
   when none is.
7. **A word's kind is its first part of speech of today's language**: entries whose every sense
   is of the past or of a place are set aside while another is of today. «Rare» is not such a
   tag (frequencies say it better). The count of senses was tried and dropped: *team* and
   *museum* have more senses as verbs. A word is described as the first of its parts of speech
   that has the three meanings.
8. **A word is dated only when every edition of its own language dates every sense** (*gente*,
   *ferro*, *lindo*).
9. **A frequency is checked where the letters spell something else** (`build.weigh`): a name
   (an edition's, Hunspell's capitals, SCOWL's `proper-names` and `upper`) or a form of another
   word about as frequent as it. The translations' frequencies are read; when the most frequent
   is one unit of Zipf below (ten times rarer) the word takes it, and its level. The first
   draft read the three translations shown, and lowered *sharp*, *bonus*, *dial* and *bikini*:
   languages do not count a thing alike, and one translation is a thin witness. So every
   translation two sources agree on is read, in both languages (in a language with none, those
   one source gives for the first sense); one the list does not hold says nothing; one spelled
   as the word is the same word unless it is a name there too, or SCOWL lists the English name
   as the more common. The weighing changes a level and removes no word. SCOWL's sizes are the
   English fallback. No second frequency list: wordfreq is already a blend, and a second list
   would count the same letters.
10. **The meanings**: an adjective or adverb is defined by a phrase, so the rule against a
    qualifier opening with a preposition is not theirs; a phrase may end on an adverb; a page not
    written yet is no sense; the translations after the first are tried when it cannot be read;
    a word explained in its own language looks past an entry with nothing to read (the editions
    do not name the parts of speech alike); a capital inside a definition writes a name, judged
    as it is written and not as the common word of the same letters. Of the translations a
    card shows, none is a word its own language's editions open coarse, and after the first
    none is another sense's that the labels mark: it would name the word's slang (the owner's
    priority again; the price is a plain second translation now and then, about 520 of 600,000
    shown, and no meaning changes: the reading goes on through the first agreed ones).
11. **The schedule's contract is that a day's word can be typed**, not that it is still a
    solution: a word that leaves the solutions keeps its day (as the tool's README always said),
    the committed files' test asks for that, and the build stops if a day's word is no longer
    accepted. The schedules were written anew once more with these rules.
12. **The report's line endings are the script's** on every machine (`.gitattributes`), so
    `build.py --check` compares the same bytes on Windows.

## Consequences

- Five-letter solutions: 738 Italian, 1,468 English, 1,086 Spanish (were 687, 1,295 and 1,010);
  the daily pool 435, 817 and 545 (were 409, 711 and 512). The meanings' rules for adjectives
  and the later translations are most of the gain; the delicate words and the words read
  through a refused one are the loss.
- Five-letter forms refused: 54, 422 and 185 (were 54, 391 and 176): the forms and variants of
  refused words on one side, the plain words set free on the other.
- 9 Italian, 75 English and 17 Spanish solutions took their translations' frequency, and 6
  English ones were advanced by SCOWL's sizes; `docs/words/review/` lists them (Open 30).
- The three schedules were written anew: no day's word is what it was. Nothing was published.
- The same day the owner left the open questions to the review's advice (PLANNING §15, «The
  open questions closed») and asked that the words of sex go: with decision 2's last rule the
  five-letter solutions are 736, 1,462 and 1,082, the daily pool 435, 815 and 544.

- What the labels miss is still not caught, and the review found which kind: the Italian and
  Spanish editions label no topic, and the English one files some body parts and fluids under
  anatomy alone. Such a word, when its translation is not labelled either and its meaning
  does not say the topic of sex, is a word to find. A rule cannot name it (Open 29, closed so).
- A few harmless words are refused as guesses (decision 5), and a few coarse ones are accepted
  where every edition opens them with a plain sense (ADR 0005's Open 26, unchanged).
