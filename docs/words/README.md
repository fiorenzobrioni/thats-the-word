# The words: the report

Written by `tools/words/build.py` (PLANNING.md §6, §11 Phase 1): do not edit it by hand. It answers
VISION's questions 3 (the licences), 4 (the meanings' quality) and 5 (the size) with numbers;
the samples a person reads before the owner's go are in [`samples/`](samples/), and what each
filter kept out of the solutions in [`review/`](review/). No list of words to avoid exists: the
editions' own labels keep a word out, and a word they keep out is counted here, never named.

## The sources (VISION Q3)

Every source is fetched at the version below and checked against its SHA-256 before a build;
each licence is compatible with the app's GPL-3.0-or-later, and each source is credited in
`licenses/README.md` and, from the phase that draws it, in Settings, About.

| Source | Version | Licence | Used for |
|---|---|---|---|
| [Italian Hunspell dictionary (LibreItalia)](https://github.com/LibreOffice/dictionaries/tree/master/it_IT) | 5.1.1 (7 Nov 2022), LibreOffice/dictionaries at c0865a85eb | GPL-3.0 | Every Italian form the game accepts, expanded from its affixes by this pipeline. |
| [Spanish Hunspell dictionaries (RLA-ES)](https://github.com/sbosio/rla-es) | 2.9, es_ES, es_MX and es_AR, LibreOffice/dictionaries at c0865a85eb | GPL-3.0-or-later, LGPL-3.0-or-later or MPL-1.1, at the user's choice: used under GPL-3.0-or-later | Every Spanish form the game accepts, expanded from its affixes by this pipeline. |
| [SCOWL (Spell Checker Oriented Word Lists), Kevin Atkinson](http://wordlist.aspell.net/) | 2020.12.07 | SCOWL's own permissive licence (MIT-like, with the notices of its sources kept) | Every English form the game accepts, American and British, up to size 70. |
| [wordfreq, Robyn Speer](https://github.com/rspeer/wordfreq) | 3.1.1 (its data frozen in 2024) | Code Apache-2.0 (not used); data CC BY-SA 4.0 | How common a word is: the four levels. |
| [Wiktionary, through wiktextract (kaikki.org)](https://kaikki.org/) | the English edition's dump of 1 Oct 2026; the Italian and Spanish editions' of Oct 2026 | CC BY-SA 4.0 (and GFDL); used under CC BY-SA 4.0, one-way compatible with GPL-3.0 | Which words are lemmas, their meanings and translations, their written forms, the tags that keep a word out. |

<details><summary>The files and their checksums</summary>

| Key | File | SHA-256 of the content | Bytes |
|---|---|---|---|
| `it_IT.dic` | https://raw.githubusercontent.com/LibreOffice/dictionaries/c0865a85eb67dc377f2cf8e8fe2c4fa9e53f0dcb/it_IT/it_IT.dic | `bae1e3501dcd2a923669592493b3fde6c02aae7c7aab83bf5e5b49077e73dd64` | 1,295,083 |
| `it_IT.aff` | https://raw.githubusercontent.com/LibreOffice/dictionaries/c0865a85eb67dc377f2cf8e8fe2c4fa9e53f0dcb/it_IT/it_IT.aff | `951afaa19272f13555b8823e8bcf9ccf78f8fe1a07835bdfb912ab3e4d537c2b` | 70,054 |
| `it_IT.readme` | https://raw.githubusercontent.com/LibreOffice/dictionaries/c0865a85eb67dc377f2cf8e8fe2c4fa9e53f0dcb/it_IT/README_it_IT.txt | `34c3e93595cf3cf5f3afc9bc0d98eea12593750383f1e82ed1d3ca29f9681283` | 38,902 |
| `es_ES.dic` | https://raw.githubusercontent.com/LibreOffice/dictionaries/c0865a85eb67dc377f2cf8e8fe2c4fa9e53f0dcb/es/es_ES.dic | `6975dddec3d5d2c676069537bc67b4b5f786c65c5d4cf6703a82acf779ac9ec1` | 715,989 |
| `es_ES.aff` | https://raw.githubusercontent.com/LibreOffice/dictionaries/c0865a85eb67dc377f2cf8e8fe2c4fa9e53f0dcb/es/es_ES.aff | `e73a9bf8e1383f4986a5dc9e2fbed49371c0c61f511c626d15586bd433c1cad9` | 169,202 |
| `es_MX.dic` | https://raw.githubusercontent.com/LibreOffice/dictionaries/c0865a85eb67dc377f2cf8e8fe2c4fa9e53f0dcb/es/es_MX.dic | `44ce35af220962c68f97962776639bef271f7d90a85ba924b539a36e33315f82` | 723,507 |
| `es_MX.aff` | https://raw.githubusercontent.com/LibreOffice/dictionaries/c0865a85eb67dc377f2cf8e8fe2c4fa9e53f0dcb/es/es_MX.aff | `d966cb748e4a688ed75ec84b50c0835ac438e5325ee4fce703a093794f9cba7e` | 160,081 |
| `es_AR.dic` | https://raw.githubusercontent.com/LibreOffice/dictionaries/c0865a85eb67dc377f2cf8e8fe2c4fa9e53f0dcb/es/es_AR.dic | `4fe3e193425bb3841ee218d36a9fc95d85b8daa8909363bdbba55a2f9f4e3d1d` | 707,817 |
| `es_AR.aff` | https://raw.githubusercontent.com/LibreOffice/dictionaries/c0865a85eb67dc377f2cf8e8fe2c4fa9e53f0dcb/es/es_AR.aff | `e9a96514295f8664db270d024c345700ccb9410a384eb71aec0fe5f0931d8c70` | 171,527 |
| `es.license` | https://raw.githubusercontent.com/LibreOffice/dictionaries/c0865a85eb67dc377f2cf8e8fe2c4fa9e53f0dcb/es/LICENSE.md | `2b70fd5cb8d3b34cc6ae322c969557a2270b99017594addb2531ef5ffd9e1b17` | 991 |
| `scowl` | https://downloads.sourceforge.net/wordlist/scowl-2020.12.07.tar.gz | `5587667caa20c4891390c2d42dbb4d5c4c3f41bee77af1457ece3ba23fb859cc` | 2,569,810 |
| `wordfreq` | https://files.pythonhosted.org/packages/24/61/62835c475d69872d30689f284497853fe33fe1d6dd18f57346d13305861d/wordfreq-3.1.1-py3-none-any.whl | `4b1c6ecffc6198be3396d5cf871c4423ca71c907c231348d352dd54d62b97473` | 56,834,549 |
| `wiktionary.en.it` | https://kaikki.org/dictionary/Italian/kaikki.org-dictionary-Italian.jsonl | `f112deb9747b7f33f4247da4999dfba0aa739bb4aaff9dd42fdf0615918a9c11` | 779,439,733 |
| `wiktionary.en.es` | https://kaikki.org/dictionary/Spanish/kaikki.org-dictionary-Spanish.jsonl | `336903d1290968d77bd361c620d7d799ad7a7a9bc6ad353ec35954f2e15fbe6f` | 1,119,672,965 |
| `wiktionary.en.en` | https://kaikki.org/dictionary/English/kaikki.org-dictionary-English.jsonl | `ce2b80e5ad1132f14cedd2f531a606e1f0c6aeab422d50515e88db13a16a59a7` | 3,431,211,190 |
| `wiktionary.it` | https://kaikki.org/dictionary/downloads/it/it-extract.jsonl.gz | `9f35d5ac30f2fbab4774eb3e81ec6394806bd2723f802b405e7e9901185d5229` | 43,849,715 |
| `wiktionary.es` | https://kaikki.org/dictionary/downloads/es/es-extract.jsonl.gz | `0a7a02456ecf34dd3419e0d5adf4f18da5531487dde31829d126afe86eade861` | 103,226,090 |

</details>

## The words

Five letters, 6 attempts (VISION §8). **Accepted** is every form a guess may be;
**refused** is what the spelling dictionaries or Wiktionary hold that no guess may be, because
most editions open it with a coarse sense, or most of its senses are coarse (in its own
language's edition, or in the editions together), or every edition opens it with a coarse or
derogatory one (an inflection with its lemma); **solutions** are the lemmas a game may hide
(§6.2), each with a whole definition in the three languages; the **glossary** describes the
solutions and every lemma a guess may be or belong to.

| | Accepted | from the spelling dictionary | from Wiktionary only | Refused | Solutions | Glossary words |
|---|---|---|---|---|---|---|
| Italian | 8,260 | 6,068 | 2,192 | 54 | 736 | 26,913 |
| English | 22,497 | 6,513 | 15,984 | 422 | 1,462 | 37,201 |
| Spanish | 13,096 | 8,927 | 4,169 | 185 | 1,082 | 32,338 |

**The common words that must be accepted** (`tools/words/lists/common_*.txt`, 200 a language,
lemmas and inflected forms): 
Italian 200 of 200; English 200 of 200; Spanish 200 of 200.

### What keeps a lemma out of the solutions

Each lemma of the right length is checked in this order; the first reason that holds keeps it
out. The labels come first, so a word they keep out is in no other list. The lists are in
[`review/`](review/).

| Reason | Italian | English | Spanish |
|---|---|---|---|
| a coarse, derogatory or intimate sense (the editions' labels, its English translation's too, or its meaning's own words; counted, never listed) | 95 | 344 | 226 |
| an inflected form (every entry opens with one) | 35 | 114 | 48 |
| archaic, obsolete, rare or regional in every sense | 129 | 1,292 | 211 |
| no whole definition of two lines in Italian, English and Spanish | 869 | 1,870 | 1,222 |
| not a common word's part of speech (a name, an interjection, an affix...) | 20 | 135 | 65 |
| not a noun, an adjective or a verb first (an adverb, a pronoun, a preposition...) | 66 | 239 | 74 |
| not in the spelling dictionary | 249 | 1,645 | 751 |
| outside the Italian alphabet's 21 letters | 142 | 0 | 0 |
| spelled two ways (British and American) | 0 | 75 | 0 |
| too rare (not in wordfreq's list) | 430 | 5,267 | 1,753 |

## The levels

By the solution's Zipf frequency in wordfreq (§6.3): Base from 4.5, Intermediate from 3.5, Advanced from 2.7, Complete below. Cumulative (§15 Open 12): a level
plays its own words and those of the levels before it.

| | Base | Intermediate | Advanced | Complete | Daily pool (Base and Intermediate) |
|---|---|---|---|---|---|
| Italian | 166 | 269 | 190 | 111 | 435 |
| English | 290 | 525 | 434 | 213 | 815 |
| Spanish | 197 | 347 | 312 | 226 | 544 |

Examples, the most common of each level:

- **Italian**. Base: *stato*, *fatto*, *parte*, *tempo*, *volta*, *mondo*; Intermediate: *abito*, *bomba*, *cassa*, *mappa*, *poeta*, *ovest*; Advanced: *pappa*, *salmo*, *edile*, *osare*, *panca*, *tuffo*; Complete: *clava*, *gorgo*, *uscio*, *anice*, *asola*, *bignè*.
- **English**. Base: *would*, *first*, *think*, *right*, *being*, *still*; Intermediate: *pride*, *rough*, *smell*, *topic*, *sharp*, *chart*; Advanced: *henry*, *cling*, *icing*, *jihad*, *lapse*, *mural*; Complete: *adder*, *bream*, *coder*, *rivet*, *tardy*, *twirl*.
- **Spanish**. Base: *hacer*, *parte*, *mejor*, *mismo*, *gente*, *mundo*; Intermediate: *extra*, *vacío*, *ciclo*, *conde*, *falso*, *norma*; Advanced: *jaque*, *sesgo*, *apego*, *curro*, *aleta*, *chavo*; Complete: *apnea*, *bemol*, *visir*, *brida*, *cuate*, *gnomo*.

### A frequency that is not the word's

wordfreq counts letters, not words: a word also written as a name (*corea*, *henry*) or as a
form of another word (*tenia*, typed for *tenía*) has their frequency, and a level cut on it
would put a word no one knows in the daily. Such a word is weighed against its translations
(§6.3, `build.weigh`: every one two sources agree on, in both other languages; in a language
with none, those one source gives for its first sense): when the most frequent of them is more than 1
below it (ten times rarer), the word takes that frequency and its level; a common word keeps
its own (*rosa* against *rose*, *porto* against *port*). A form is weighed only when the other
word is about as frequent as it. With no translation to read, English asks SCOWL, which lists
names and words apart: where the name is the more common, the word is Advanced at least.
Every length together; the words are in [`review/`](review/).

| | Solutions | Also a name | Also a form | Lowered | of them out of the daily | By SCOWL (English) | The most frequent lowered |
|---|---|---|---|---|---|---|---|
| Italian | 5,334 | 666 | 802 | 9 | 5 | 0 | *credo* (5.5 → 4.5), *euro* (5.3 → 4.1), *scoperto* (5.0 → 2.8), *stia* (4.8 → 3.4), *corea* (4.3 → 1.8), *averla* (4.3 → 2.4) |
| English | 8,307 | 2,502 | 649 | 75 | 43 | 6 | *will* (6.5 → 4.8), *going* (5.9 → 4.7), *found* (5.7 → 3.9), *thank* (5.5 → 4.1), *bit* (5.4 → 3.7), *minutes* (5.3 → 4.2) |
| Spanish | 6,625 | 647 | 1,052 | 17 | 13 | 0 | *pasa* (5.5 → 3.1), *haya* (5.3 → 3.3), *dicha* (4.8 → 3.8), *ecuador* (4.8 → 3.3), *clara* (4.7 → 2.8), *tenia* (4.7 → 2.5) |

## The lengths (for 1.1 and 1.2)

Every length the later versions may play (VISION §8: Bridge in 1.1, variable length in 1.2),
built with the same rules and shipped in the app already (§15, 14 Nov 2026); five letters are
1.0's game and have its daily schedule. The glossary column is the solutions' meanings and
translations in the three interface languages (the glossary files hold them with every guess's
lemma, all lengths together).

| | Letters | Accepted | Refused | Solutions | Daily pool (Base and Intermediate) | Solutions' glossaries |
|---|---|---|---|---|---|---|
| Italian | 3 | 541 | 1 | 41 | 30 | 10 KB |
| Italian | 4 | 2,619 | 11 | 294 | 201 | 71 KB |
| Italian | 5 (1.0's game) | 8,260 | 54 | 736 | 435 | 176 KB |
| Italian | 6 | 20,392 | 93 | 1,075 | 518 | 260 KB |
| Italian | 7 | 47,560 | 213 | 1,688 | 679 | 411 KB |
| Italian | 8 | 87,028 | 316 | 1,500 | 681 | 368 KB |
| English | 3 | 2,515 | 40 | 304 | 228 | 71 KB |
| English | 4 | 9,363 | 176 | 1,036 | 697 | 249 KB |
| English | 5 (1.0's game) | 22,497 | 422 | 1,462 | 815 | 349 KB |
| English | 6 | 42,702 | 732 | 2,005 | 881 | 480 KB |
| English | 7 | 67,451 | 1,219 | 2,000 | 852 | 487 KB |
| English | 8 | 90,766 | 1,502 | 1,500 | 706 | 370 KB |
| Spanish | 3 | 840 | 17 | 84 | 62 | 20 KB |
| Spanish | 4 | 3,909 | 71 | 457 | 263 | 110 KB |
| Spanish | 5 (1.0's game) | 13,096 | 185 | 1,082 | 544 | 257 KB |
| Spanish | 6 | 31,064 | 396 | 1,549 | 618 | 368 KB |
| Spanish | 7 | 61,724 | 598 | 1,953 | 702 | 470 KB |
| Spanish | 8 | 98,534 | 819 | 1,500 | 693 | 368 KB |

## Three of the owner's ideas, measured

Asked by the owner on 14 Nov 2026 (PLANNING §15, «Three ideas»).

**A solution is a noun, an adjective or a verb**, by its first entry (noun, adj, verb). What it
leaves out: the words that would otherwise have been solutions (a whole meaning in the three
languages, in wordfreq's list), with those of the daily's levels; the most frequent named.

| | Letters | Left out | of them daily | The most frequent |
|---|---|---|---|---|
| Italian | 3 | 24 | 24 | *che*, *non*, *per*, *più*, *gli*, *tra*, *suo*, *due* |
| Italian | 4 | 15 | 14 | *come*, *loro*, *dopo*, *ogni*, *dove*, *oggi*, *meno*, *però* |
| Italian | 5 | 19 | 19 | *anche*, *tutto*, *molto*, *senza*, *altro*, *quale*, *oltre*, *quasi* |
| Italian | 6 | 33 | 31 | *questo*, *quando*, *perché*, *quello*, *ancora*, *quanto*, *stesso*, *contro* |
| Italian | 7 | 18 | 14 | *qualche*, *durante*, *insieme*, *davvero*, *infatti*, *quattro*, *davanti*, *milione* |
| Italian | 8 | 22 | 16 | *qualcosa*, *qualcuno*, *soltanto*, *entrambi*, *incontro*, *chiunque*, *quindici*, *medesimo* |
| English | 3 | 23 | 22 | *the*, *you*, *not*, *but*, *all*, *his*, *out*, *who* |
| English | 4 | 35 | 33 | *that*, *this*, *from*, *your*, *what*, *when*, *more*, *also* |
| English | 5 | 40 | 32 | *about*, *their*, *there*, *which*, *after*, *where*, *never*, *every* |
| English | 6 | 61 | 40 | *really*, *around*, *always*, *almost*, *anyone*, *nearly*, *nobody*, *easily* |
| English | 7 | 70 | 43 | *because*, *through*, *between*, *another*, *without*, *against*, *someone*, *already* |
| English | 8 | 78 | 44 | *anything*, *together*, *probably*, *yourself*, *recently*, *tomorrow*, *multiple*, *directly* |
| Spanish | 3 | 19 | 19 | *que*, *los*, *por*, *las*, *una*, *más*, *sin*, *qué* |
| Spanish | 4 | 27 | 26 | *como*, *pero*, *todo*, *bien*, *esto*, *nada*, *algo*, *cada* |
| Spanish | 5 | 26 | 26 | *sobre*, *entre*, *desde*, *hasta*, *ahora*, *donde*, *menos*, *nunca* |
| Spanish | 6 | 19 | 15 | *cuando*, *aunque*, *contra*, *además*, *mañana*, *cuatro*, *arriba*, *apenas* |
| Spanish | 7 | 19 | 18 | *también*, *siempre*, *después*, *durante*, *alguien*, *nuestro*, *todavía*, *tampoco* |
| Spanish | 8 | 8 | 6 | *entonces*, *nosotros*, *adelante*, *nosotras*, *cuarenta*, *despacio*, *anteayer*, *vilmente* |

**At most so many solutions a length**, the most frequent kept (3 letters 600, 4 letters 1,800, 5 letters 2,500, 6 letters 2,500, 7 letters 2,000, 8 letters 1,500). What it leaves out:

| | 3 letters | 4 letters | 5 letters | 6 letters | 7 letters | 8 letters |
|---|---|---|---|---|---|---|
| Italian | 0 | 0 | 0 | 0 | 0 | 338 |
| English | 0 | 0 | 0 | 0 | 75 | 476 |
| Spanish | 0 | 0 | 0 | 0 | 0 | 471 |

**The part of speech beside the meaning**, in the interface language (sostantivo, noun,
sustantivo...), when the meaning was read in an entry of the word's own part of speech. The
share of five-letter solutions whose meaning carries it:

| Game → interface | With the part of speech |
|---|---|
| Italian → Italian | 98% |
| Italian → English | 99% |
| Italian → Spanish | 98% |
| English → Italian | 94% |
| English → English | 98% |
| English → Spanish | 93% |
| Spanish → Italian | 98% |
| Spanish → English | 99% |
| Spanish → Spanish | 98% |

## The meanings and translations (VISION Q4)

On the solutions, for each pair (game language → interface language): a **translation** is
shown when two sources agree on it, or when one translation table gives it for the word's first
sense (one translation only, marked *single* in the samples); a **meaning** is a whole
definition in the interface language (§6.4), at most 100 characters, never cut: every solution
has one in the three languages. The daily pool is the words most players meet.

| Game → interface | Solutions | Translation | of which agreed | Meaning | Either | Daily pool: translation | Daily pool: meaning |
|---|---|---|---|---|---|---|---|
| Italian → Italian | 736 | (the same language) | | 100% | 100% | | 100% |
| Italian → English | 736 | 99% | 98% | 100% | 100% | 100% | 100% |
| Italian → Spanish | 736 | 99% | 61% | 100% | 100% | 100% | 100% |
| English → Italian | 1,462 | 98% | 80% | 100% | 100% | 99% | 100% |
| English → English | 1,462 | (the same language) | | 100% | 100% | | 100% |
| English → Spanish | 1,462 | 99% | 71% | 100% | 100% | 99% | 100% |
| Spanish → Italian | 1,082 | 99% | 58% | 100% | 100% | 100% | 100% |
| Spanish → English | 1,082 | 99% | 97% | 100% | 100% | 100% | 100% |
| Spanish → Spanish | 1,082 | (the same language) | | 100% | 100% | | 100% |

How long the solutions' meanings are, in characters:

| Interface | Shortest | Median | Longest |
|---|---|---|---|
| Italian | 8 | 44 | 100 |
| English | 8 | 46 | 100 |
| Spanish | 9 | 50 | 100 |

## The daily schedules

Per language, 3,654 dailies: ten years from the epoch,
2026-11-01 (§15 Open 10). Append-only: a rebuild keeps every entry and only adds
(written anew before 1.0, each time the rules changed: §15, 14 Nov and 15 Dec 2026).
Each word comes once before any comes twice, so a word returns after the whole pool has passed.

| | Dailies | Pool | A word returns after | Words that left the solutions |
|---|---|---|---|---|
| Italian | 3,654 | 435 | about 1.2 years | none |
| English | 3,654 | 815 | about 2.2 years | none |
| Spanish | 3,654 | 544 | about 1.5 years | none |

## The size (VISION Q5)

The files, stored uncompressed in the APK so they are read in place (§6.6, ADR 0003):

| File | Italian | English | Spanish |
|---|---|---|---|
| `accepted-3.bin` | 2 KB | 10 KB | 3 KB |
| `accepted-4.bin` | 10 KB | 37 KB | 15 KB |
| `accepted-5.bin` | 32 KB | 88 KB | 51 KB |
| `accepted-6.bin` | 80 KB | 167 KB | 121 KB |
| `accepted-7.bin` | 372 KB | 527 KB | 482 KB |
| `accepted-8.bin` | 680 KB | 709 KB | 770 KB |
| `daily.bin` | 14 KB | 14 KB | 14 KB |
| `forms-3.bin` | 4 KB | 21 KB | 7 KB |
| `forms-4.bin` | 31 KB | 74 KB | 53 KB |
| `forms-5.bin` | 123 KB | 214 KB | 239 KB |
| `forms-6.bin` | 337 KB | 465 KB | 681 KB |
| `forms-7.bin` | 838 KB | 868 KB | 1,525 KB |
| `forms-8.bin` | 1,478 KB | 1,246 KB | 2,710 KB |
| `gloss-en.bin` | 1,783 KB | 2,081 KB | 1,793 KB |
| `gloss-es.bin` | 882 KB | 1,392 KB | 1,385 KB |
| `gloss-it.bin` | 1,013 KB | 1,347 KB | 944 KB |
| `solutions-3.bin` | 180 B | 1 KB | 352 B |
| `solutions-4.bin` | 1 KB | 4 KB | 2 KB |
| `solutions-5.bin` | 3 KB | 6 KB | 4 KB |
| `solutions-6.bin` | 4 KB | 8 KB | 6 KB |
| `solutions-7.bin` | 13 KB | 16 KB | 15 KB |
| `solutions-8.bin` | 12 KB | 12 KB | 12 KB |
| **Total** | **7,713 KB** | **9,306 KB** | **10,833 KB** |

All three languages: **27.2 MB** in the APK.
