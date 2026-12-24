# The words: the report

Written by `tools/words/build.py` (PLANNING.md §6, §11 Phase 1): do not edit it by hand. It answers
VISION's questions 3 (the licences), 4 (the meanings' quality) and 5 (the size) with numbers;
the samples a person reads before the owner's go are in [`samples/`](samples/), and how many
lemmas each filter kept out of the solutions in [`review/`](review/). No list of words to avoid
exists: a word kept out, whatever the reason, is counted here and never named.

## The sources (VISION Q3)

Every source is fetched at the version below and checked against its SHA-256 before a build;
each licence is compatible with the app's GPL-3.0-or-later, and each source is credited in
`licenses/README.md` and, from the phase that draws it, in Settings, About.

| Source | Version | Licence | Used for |
|---|---|---|---|
| [Italian Hunspell dictionary (LibreItalia)](https://github.com/LibreOffice/dictionaries/tree/master/it_IT) | 5.1.1 (7 Nov 2022), LibreOffice/dictionaries at c0865a85eb | GPL-3.0 | Every Italian form the game accepts, expanded from its affixes by this pipeline. |
| [Spanish Hunspell dictionaries (RLA-ES)](https://github.com/sbosio/rla-es) | 2.9, es_ES, es_MX and es_AR, LibreOffice/dictionaries at c0865a85eb | GPL-3.0-or-later, LGPL-3.0-or-later or MPL-1.1, at the user's choice: used under GPL-3.0-or-later | Every Spanish form the game accepts, expanded from its affixes by this pipeline. |
| [SCOWL (Spell Checker Oriented Word Lists), Kevin Atkinson](http://wordlist.aspell.net/) | 2020.12.07 | SCOWL's own permissive licence (MIT-like, with the notices of its sources kept) | Every English form the game accepts, every spelling, up to size 80. |
| [wordfreq, Robyn Speer](https://github.com/rspeer/wordfreq) | 3.1.1 (its data frozen in 2024) | Code Apache-2.0 (not used); data CC BY-SA 4.0 | How common a word is: the four levels. |
| [Wiktionary, through wiktextract (kaikki.org)](https://kaikki.org/) | the English edition's dump of 1 Oct 2026; the Italian and Spanish editions' of Oct 2026 | CC BY-SA 4.0 (and GFDL); used under CC BY-SA 4.0, one-way compatible with GPL-3.0 | Which words are lemmas, their meanings and translations, their written forms, the tags that keep a word out. |
| [WordNet, Princeton University](https://wordnet.princeton.edu/) | 3.0, nltk/nltk_data at 550b6625bc | The WordNet 3.0 licence (permissive, its notice kept) | The meaning each solution has, its English definition, and the topics that keep a word out. |
| [MultiWordNet, Fondazione Bruno Kessler](https://multiwordnet.fbk.eu/) | 1.5.0, omwn/omw-data at 406bf83b3c | CC BY 3.0 | The Italian words of each meaning, and some of their definitions. |
| [ItalWordNet, Istituto di Linguistica Computazionale (CNR)](http://datahub.io/dataset/iwn) | omwn/omw-data at 406bf83b3c | ODC-By 1.0 | Italian definitions. |
| [Multilingual Central Repository, IXA group (UPV/EHU) and others](https://adimen.si.ehu.es/web/MCR/) | 3.0, omwn/omw-data at 406bf83b3c | CC BY 3.0 | The Spanish words of each meaning, and their definitions. |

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
| `wordnet.en` | https://raw.githubusercontent.com/nltk/nltk_data/550b6625bcef1f2abff2ff770a5a0d272c9c6b2a/packages/corpora/wordnet.zip | `cbda5ea6eef7f36a97a43d4a75f85e07fccbb4f23657d27b4ccbc93e2646ab59` | 10,775,600 |
| `wordnet.it.multi` | https://raw.githubusercontent.com/omwn/omw-data/406bf83b3c507a3d1f26e88252d5d66893fd36bf/wns/ita/wn-data-ita.tab | `251ac0097ef81a7ed0d283f6852953106a37dbb8c1b9f93d87079641c271eafa` | 2,296,486 |
| `wordnet.it.ital` | https://raw.githubusercontent.com/omwn/omw-data/406bf83b3c507a3d1f26e88252d5d66893fd36bf/wns/iwn/wn-data-ita.tab | `4cbf3aa2f49b1abe0fbaa8e4e27a5254bd53f308fbdf04f24e38e8fd3a648d92` | 1,667,478 |
| `wordnet.es` | https://raw.githubusercontent.com/omwn/omw-data/406bf83b3c507a3d1f26e88252d5d66893fd36bf/wns/mcr/wn-data-spa.tab | `0ec37ce94ee2acc63ad6b120e1051f9841d172778cc24adc0023fb8dccf0a7cd` | 5,995,146 |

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
| Italian | 6,780 | 6,068 | 712 | 39 | 582 | 26,913 |
| English | 13,518 | 11,358 | 2,160 | 193 | 809 | 62,579 |
| Spanish | 10,208 | 8,927 | 1,281 | 123 | 688 | 32,338 |

**The common words that must be accepted** (`tools/words/lists/common_*.txt`, 200 a language,
lemmas and inflected forms): 
Italian 200 of 200; English 200 of 200; Spanish 200 of 200.

### What keeps a lemma out of the solutions

Each lemma of the right length is checked in this order; the first reason that holds keeps it
out. The labels come first, so a word they keep out is counted under no other reason. The words
themselves are not written in the repository: a build leaves them in the sources' cache.

| Reason | Italian | English | Spanish |
|---|---|---|---|
| a coarse, derogatory or intimate sense (the editions' labels, its English translation's too, or its meaning's own words; counted, never named) | 93 | 310 | 218 |
| an inflected form (every entry opens with one) | 31 | 96 | 43 |
| archaic, obsolete, rare or regional in every sense | 65 | 613 | 111 |
| no meaning read as the same in Italian, English and Spanish (§6.4) | 584 | 1,356 | 749 |
| not a common word's part of speech (a name, an interjection, an affix...) | 15 | 58 | 34 |
| not a noun, an adjective or a verb first (an adverb, a pronoun, a preposition...) | 56 | 170 | 56 |
| not in the spelling dictionary | 72 | 124 | 186 |
| outside the Italian alphabet's 21 letters | 119 | 0 | 0 |
| spelled two ways (British and American) | 0 | 37 | 0 |
| too rare (not in wordfreq's list) | 766 | 4,265 | 1,948 |
| too rare, by its translations' frequency (§6.3) | 9 | 33 | 18 |

## The levels

By the solution's Zipf frequency in wordfreq (§6.3): Base from 4.5, Intermediate from 3.5, Advanced from 3.1, Complete below. Cumulative (§15 Open 12): a level
plays its own words and those of the levels before it. The daily pool is Base and Intermediate,
less the words of a hard topic (death, drugs, grave illness: `topics.py`).

| | Base | Intermediate | Advanced | Complete | Daily pool |
|---|---|---|---|---|---|
| Italian | 190 | 262 | 70 | 60 | 440 |
| English | 278 | 345 | 113 | 73 | 610 |
| Spanish | 211 | 310 | 92 | 75 | 510 |

Examples, the most common of each level:

- **Italian**. Base: *stato*, *fatto*, *parte*, *tempo*, *volta*, *mondo*; Intermediate: *abito*, *bomba*, *cassa*, *email*, *mappa*, *poeta*; Advanced: *salmo*, *solco*, *panca*, *ranch*, *tuffo*, *dogma*; Complete: *garza*, *gulag*, *tibia*, *bruco*, *melma*, *pigna*.
- **English**. Base: *other*, *first*, *think*, *right*, *being*, *still*; Intermediate: *pride*, *rough*, *smell*, *topic*, *sharp*, *chart*; Advanced: *dutch*, *icing*, *mural*, *deter*, *envoy*, *rinse*; Complete: *foyer*, *heron*, *acorn*, *howdy*, *brine*, *revue*.
- **Spanish**. Base: *hacer*, *mejor*, *mismo*, *gente*, *mundo*, *tener*; Intermediate: *extra*, *turno*, *vacío*, *ciclo*, *conde*, *falso*; Advanced: *soler*, *abeja*, *curro*, *dique*, *tecla*, *aleta*; Complete: *errar*, *alado*, *freír*, *hedor*, *álamo*, *latón*.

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
| Italian | 3,542 | 525 | 618 | 4 | 2 | 0 | *credo* (5.5 → 4.5), *stia* (4.8 → 3.4), *utilizzo* (4.7 → 3.5), *secca* (4.0 → 2.9) |
| English | 4,374 | 1,610 | 282 | 24 | 16 | 4 | *will* (6.5 → 4.8), *going* (5.9 → 4.7), *found* (5.7 → 3.9), *thank* (5.5 → 4.1), *minutes* (5.3 → 4.2), *won* (5.2 → 3.5) |
| Spanish | 3,897 | 494 | 720 | 6 | 4 | 0 | *pasa* (5.5 → 3.1), *haya* (5.3 → 3.3), *dicha* (4.8 → 3.8), *dejado* (4.8 → 3.6), *ecuador* (4.8 → 3.3), *córdoba* (4.6 → 2.8) |

## The lengths (for 1.1 and 1.2)

Every length the later versions may play (VISION §8: Bridge in 1.1, variable length in 1.2),
built with the same rules and shipped in the app already (§15, 14 Nov 2026); five letters are
1.0's game and have its daily schedule. The glossary column is the solutions' meanings and
translations in the three interface languages (the glossary files hold them with every guess's
lemma, all lengths together).

| | Letters | Accepted | Refused | Solutions | Daily pool | Solutions' glossaries |
|---|---|---|---|---|---|---|
| Italian | 3 | 523 | 1 | 39 | 35 | 9 KB |
| Italian | 4 | 2,353 | 11 | 254 | 208 | 59 KB |
| Italian | 5 (1.0's game) | 6,780 | 39 | 582 | 440 | 136 KB |
| Italian | 6 | 15,511 | 66 | 687 | 508 | 160 KB |
| Italian | 7 | 35,891 | 138 | 978 | 662 | 230 KB |
| Italian | 8 | 67,194 | 230 | 1,002 | 641 | 239 KB |
| English | 3 | 2,397 | 37 | 207 | 179 | 46 KB |
| English | 4 | 7,059 | 121 | 650 | 551 | 151 KB |
| English | 5 (1.0's game) | 13,518 | 193 | 809 | 610 | 187 KB |
| English | 6 | 21,878 | 225 | 948 | 660 | 222 KB |
| English | 7 | 31,565 | 262 | 956 | 634 | 229 KB |
| English | 8 | 38,718 | 245 | 804 | 510 | 197 KB |
| Spanish | 3 | 806 | 16 | 68 | 56 | 16 KB |
| Spanish | 4 | 3,398 | 58 | 309 | 242 | 72 KB |
| Spanish | 5 (1.0's game) | 10,208 | 123 | 688 | 510 | 156 KB |
| Spanish | 6 | 22,760 | 212 | 864 | 609 | 200 KB |
| Spanish | 7 | 44,178 | 292 | 1,007 | 668 | 238 KB |
| Spanish | 8 | 68,669 | 361 | 961 | 633 | 230 KB |

## Two of the owner's ideas, measured

Asked by the owner on 14 Nov 2026 (PLANNING §15, «Three ideas»).

**At most so many solutions a length**, the most frequent kept (3 letters 600, 4 letters 1,800, 5 letters 2,500, 6 letters 2,500, 7 letters 2,000, 8 letters 1,500). What it leaves out:

| | 3 letters | 4 letters | 5 letters | 6 letters | 7 letters | 8 letters |
|---|---|---|---|---|---|---|
| Italian | 0 | 0 | 0 | 0 | 0 | 0 |
| English | 0 | 0 | 0 | 0 | 0 | 0 |
| Spanish | 0 | 0 | 0 | 0 | 0 | 0 |

**The part of speech beside the meaning**, in the interface language (sostantivo, noun,
sustantivo...), when the meaning was read in an entry of the word's own part of speech. The
share of five-letter solutions whose meaning carries it:

| Game → interface | With the part of speech |
|---|---|
| Italian → Italian | 100% |
| Italian → English | 100% |
| Italian → Spanish | 100% |
| English → Italian | 100% |
| English → English | 100% |
| English → Spanish | 100% |
| Spanish → Italian | 100% |
| Spanish → English | 100% |
| Spanish → Spanish | 100% |

## The meanings and translations (VISION Q4)

Each solution has one meaning, the same in the three languages (§6.4): WordNet's number for it,
written with what each language says of it in `tools/words/meanings/`. A **translation** is a word
of that meaning, marked *single* in the samples when no two sources agree on it; a **meaning** is a
whole definition written by people, at most 100 characters, never cut. A word is a
solution once its card was read, one by one (ADR 0008); still to be read: 
Italian 0; English 0; Spanish 0.

| Game → interface | Solutions | Translation | of which agreed | Meaning | Either | Daily pool: translation | Daily pool: meaning |
|---|---|---|---|---|---|---|---|
| Italian → Italian | 582 | (the same language) | | 100% | 100% | | 100% |
| Italian → English | 582 | 100% | 93% | 100% | 100% | 100% | 100% |
| Italian → Spanish | 582 | 100% | 61% | 100% | 100% | 100% | 100% |
| English → Italian | 809 | 100% | 84% | 100% | 100% | 100% | 100% |
| English → English | 809 | (the same language) | | 100% | 100% | | 100% |
| English → Spanish | 809 | 100% | 80% | 100% | 100% | 100% | 100% |
| Spanish → Italian | 688 | 100% | 65% | 100% | 100% | 100% | 100% |
| Spanish → English | 688 | 100% | 93% | 100% | 100% | 100% | 100% |
| Spanish → Spanish | 688 | (the same language) | | 100% | 100% | | 100% |

For 609 meanings of the commonest words no source says well in the three languages, the
definitions are the game's own (`tools/words/meanings/written.txt`).

How long the solutions' meanings are, in characters:

| Interface | Shortest | Median | Longest |
|---|---|---|---|
| Italian | 10 | 45 | 100 |
| English | 7 | 44 | 100 |
| Spanish | 10 | 48 | 100 |

## The daily schedules

Per language, 3,654 dailies: ten years from the epoch,
2026-12-01 (§15, 23 Dec 2026). Append-only: a rebuild keeps every entry and only adds
(written anew before 1.0, each time the rules changed: §15, 14 Nov, 15 Dec and 23 Dec 2026; from
the 25th day alone on 24 Dec 2026, the days already played kept).
Each word comes once before any comes twice, so a word returns after the whole pool has passed.

| | Dailies | Pool | A word returns after | Words that left the solutions |
|---|---|---|---|---|
| Italian | 3,654 | 440 | about 1.2 years | none |
| English | 3,654 | 610 | about 1.7 years | none |
| Spanish | 3,654 | 510 | about 1.4 years | none |

## The size (VISION Q5)

The files, stored uncompressed in the APK so they are read in place (§6.6, ADR 0003):

| File | Italian | English | Spanish |
|---|---|---|---|
| `accepted-3.bin` | 2 KB | 9 KB | 3 KB |
| `accepted-4.bin` | 9 KB | 28 KB | 13 KB |
| `accepted-5.bin` | 26 KB | 53 KB | 40 KB |
| `accepted-6.bin` | 61 KB | 85 KB | 89 KB |
| `accepted-7.bin` | 280 KB | 247 KB | 345 KB |
| `accepted-8.bin` | 525 KB | 302 KB | 536 KB |
| `daily.bin` | 14 KB | 14 KB | 14 KB |
| `forms-3.bin` | 4 KB | 18 KB | 6 KB |
| `forms-4.bin` | 26 KB | 42 KB | 46 KB |
| `forms-5.bin` | 96 KB | 105 KB | 191 KB |
| `forms-6.bin` | 235 KB | 198 KB | 511 KB |
| `forms-7.bin` | 563 KB | 361 KB | 1,108 KB |
| `forms-8.bin` | 964 KB | 496 KB | 1,909 KB |
| `gloss-en.bin` | 725 KB | 3,165 KB | 732 KB |
| `gloss-es.bin` | 501 KB | 777 KB | 1,397 KB |
| `gloss-it.bin` | 1,029 KB | 753 KB | 539 KB |
| `solutions-3.bin` | 172 B | 844 B | 288 B |
| `solutions-4.bin` | 1 KB | 3 KB | 1 KB |
| `solutions-5.bin` | 2 KB | 3 KB | 3 KB |
| `solutions-6.bin` | 3 KB | 4 KB | 3 KB |
| `solutions-7.bin` | 8 KB | 7 KB | 8 KB |
| `solutions-8.bin` | 8 KB | 6 KB | 8 KB |
| **Total** | **5,082 KB** | **6,678 KB** | **7,502 KB** |

All three languages: **18.8 MB** in the APK.
