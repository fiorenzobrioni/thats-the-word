"""The filters and the glossary's rules, on entries written by hand (no source needed)."""

import unittest
from unittest import mock

from pipeline import build, config, frequency, glossary, lexicon, register, scowl, wiktionary


def entry(word, pos, senses, translations=(), lang="it", extract="en.it", labels=""):
    return lexicon.Entry(word, lang, pos, list(senses), list(translations), [], labels, extract)


class FakeWiktionary:
    def __init__(self, entries):
        self.index = {}
        for e in entries:
            self.index.setdefault((e.extract, e.lang), {}).setdefault(e.word, []).append(e)

    def entries(self, extract, lang, word):
        return self.index.get((extract, lang), {}).get(word, [])

    def words(self, extract, lang):
        return self.index.get((extract, lang), {})

    def native_extracts(self, lang):
        return tuple(dict.fromkeys((f"en.{lang}", lang if lang != "en" else "en.en")))


class LexiconRulesTest(unittest.TestCase):
    def test_a_word_that_only_opens_with_forms_is_a_form(self):
        cuori = [entry("cuori", "noun", [{"g": "plural of cuore", "f": ["cuore"]}, {"g": "hearts (suit)"}])]
        self.assertTrue(lexicon.mostly_a_form(cuori))
        notte = [
            entry("notte", "noun", [{"g": "night"}]),
            entry("notte", "verb", [{"g": "a form", "f": ["nottare"]}]),
        ]
        self.assertFalse(lexicon.mostly_a_form(notte))

    # The words below are made up: the rules read labels, so no test needs a real one.
    def test_a_guess_is_refused_when_the_editions_open_it_coarse_or_most_of_its_senses_are(self):
        # One edition has the word, and opens it coarse.
        first = [entry("xxxxa", "noun", [{"g": "coarse", "r": "C"}, {"g": "plain"}])]
        self.assertTrue(lexicon.refused(FakeWiktionary(first), "it", "xxxxa"))
        # One edition's order is not a verdict: the word's own opens a common verb with its slang...
        own = entry("xxxxp", "verb", [{"g": "c", "r": "C"}, {"g": "plain"}, {"g": "plain"}], lang="es", extract="es")
        english = entry("xxxxp", "verb", [{"g": "plain"}], lang="es", extract="en.es")
        self.assertFalse(lexicon.refused(FakeWiktionary([own, english]), "es", "xxxxp"))
        # ...or the English one opens a house with a label the word's own does not give it.
        house = [
            entry("xxxxq", "noun", [{"g": "c", "r": "C"}, {"g": "plain"}, {"g": "plain"}], lang="es", extract="en.es"),
            entry("xxxxq", "noun", [{"g": "plain"}, {"g": "plain"}], lang="es", extract="es"),
        ]
        self.assertFalse(lexicon.refused(FakeWiktionary(house), "es", "xxxxq"))
        # Most of a word's senses coarse in its own language's edition, whatever its first one and
        # whatever the English edition makes of it.
        mostly = [entry("xxxxb", "noun", [{"g": "small thing"}, {"g": "c", "r": "C"}, {"g": "c", "r": "C"}], extract="it")]
        self.assertTrue(lexicon.refused_in(mostly))
        unlabelled = [entry("xxxxb", "noun", [{"g": "plain"}, {"g": "plain"}], extract="en.it")]
        self.assertTrue(lexicon.refused(FakeWiktionary(mostly + unlabelled), "it", "xxxxb"))
        # Another language's edition decides alone only when it opens with the coarse sense: a
        # tool with two slang senses of three there, and five plain ones in its own, is a tool.
        slang = [entry("xxxxt", "noun", [{"g": "a tool"}, {"g": "c", "r": "C"}, {"g": "c", "r": "C"}], extract="en.it")]
        self.assertFalse(lexicon.refused_in(slang, own_edition=False))
        tool = slang + [entry("xxxxt", "noun", [{"g": "plain"}] * 5 + [{"g": "c", "r": "C"}], extract="it")]
        self.assertFalse(lexicon.refused(FakeWiktionary(tool), "it", "xxxxt"))
        # It does when it opens with it and has little else: the word's own edition's silence
        # does not gainsay it (the editions leave many a vulgar word unlabelled).
        gloss = [
            entry("xxxxj", "noun", [{"g": "a bird's look"}, {"g": "plain"}], lang="en", extract="en.en"),
            entry("xxxxj", "noun", [{"g": "c", "r": "C"}], lang="en", extract="it"),
        ]
        self.assertTrue(lexicon.refused_in(gloss[1:], own_edition=False))
        said = [
            entry("xxxxz", "noun", [{"g": "plain"}, {"g": "plain"}, {"g": "plain"}], lang="es", extract="es"),
            entry("xxxxz", "noun", [{"g": "c", "r": "C", "t": ["vulgar"]}], lang="es", extract="en.es"),
        ]
        self.assertTrue(lexicon.refused(FakeWiktionary(said), "es", "xxxxz"))
        # A word the English edition only files among the offensive terms (no label on the
        # sense's own line) is not refused against its own edition's silence; one labelled is.
        filed = [
            entry("xxxxs", "adj", [{"g": "plain"}, {"g": "plain"}], lang="es", extract="es"),
            entry("xxxxs", "adj", [{"g": "c", "r": "C"}], lang="es", extract="en.es"),
        ]
        self.assertFalse(lexicon.refused(FakeWiktionary(filed), "es", "xxxxs"))
        tagged = [filed[0], entry("xxxxs", "adj", [{"g": "c", "r": "C", "t": ["offensive"]}], lang="es", extract="en.es")]
        self.assertTrue(lexicon.refused(FakeWiktionary(tagged), "es", "xxxxs"))
        noted = [
            entry("xxxxs", "adj", [{"g": "plain", "r": "D"}, {"g": "plain"}], lang="es", extract="es"),
            filed[1],
        ]
        self.assertTrue(lexicon.refused(FakeWiktionary(noted), "es", "xxxxs"))
        self.assertTrue(lexicon.refused(FakeWiktionary(filed[1:]), "es", "xxxxs"))
        # The third edition's one line is not the English edition's: the two that know the
        # language gainsay it when they have the word and say nothing of it coarse...
        third = [
            entry("xxxxj", "noun", [{"g": "a bird's look"}, {"g": "plain"}], lang="en", extract="en.en"),
            entry("xxxxj", "noun", [{"g": "c", "r": "C"}], lang="en", extract="it"),
        ]
        self.assertFalse(lexicon.refused(FakeWiktionary(third), "en", "xxxxj"))
        self.assertTrue(lexicon.refused(FakeWiktionary(third[1:]), "en", "xxxxj"))
        # ...and not when one of them says a sense of it coarse, anywhere.
        known = [
            entry("xxxxq", "noun", [{"g": "plain"}, {"g": "plain"}, {"g": "c", "r": "C"}], lang="en", extract="en.en"),
            entry("xxxxq", "noun", [{"g": "c", "r": "C"}], lang="en", extract="it"),
        ]
        self.assertTrue(lexicon.refused(FakeWiktionary(known), "en", "xxxxq"))
        # Derogatory senses do not make a majority, nor do another entry's senses.
        figurative = [entry("xxxxl", "noun", [{"g": "plain"}, {"g": "d", "r": "D"}, {"g": "d", "r": "D"}])]
        self.assertFalse(lexicon.refused_in(figurative))
        other = [
            entry("xxxxm", "noun", [{"g": "plain"}, {"g": "c", "r": "C"}]),
            entry("xxxxm", "intj", [{"g": "c", "r": "C"}]),
        ]
        self.assertFalse(lexicon.refused_in(other))
        half = [entry("xxxxc", "noun", [{"g": "plain"}, {"g": "coarse", "r": "C"}])]
        self.assertFalse(lexicon.refused_in(half))
        # An entry's own category speaks for its one sense, when the edition has no other entry
        # of the word: a page's category is not every word's on the page.
        lone = [entry("xxxxd", "noun", [{"g": "plain"}], labels="C")]
        self.assertTrue(lexicon.refused_in(lone))
        page = [entry("xxxxd", "adj", [{"g": "of a pale green"}], labels="C"),
                entry("xxxxd", "noun", [{"g": "a plant"}, {"g": "its seed"}, {"g": "c", "r": "C"}], labels="C")]
        self.assertFalse(lexicon.refused_in(page))

    def test_a_guess_is_refused_when_every_edition_opens_it_derogatory(self):
        # The labels do not tell an insult from a slur.
        both = [
            entry("xxxxk", "adj", [{"g": "x", "r": "D"}], lang="es", extract="en.es"),
            entry("xxxxk", "adj", [{"g": "x", "r": "D"}, {"g": "plain"}], lang="es", extract="es"),
            entry("xxxxks", "adj", [{"g": "plural of xxxxk", "f": ["xxxxk"]}], lang="es", extract="en.es"),
            # A variant of a word refused so is no coarse sense of a word that has others.
            entry("xxxxy", "noun", [{"g": "a thing that dabs"}, {"g": "alternative form of xxxxk", "a": ["xxxxk"]},
                                    {"g": "alternative form of xxxxk", "a": ["xxxxk"]}], lang="es", extract="en.es"),
        ]
        wikt = FakeWiktionary(both)
        self.assertEqual(lexicon.verdict(wikt, "es", "xxxxk"), "H")
        self.assertTrue(lexicon.refused(wikt, "es", "xxxxk"))
        self.assertTrue(lexicon.refused(wikt, "es", "xxxxks"))
        self.assertFalse(lexicon.refused(wikt, "es", "xxxxy"))
        # An edition that opens it plain keeps it a guess, and never a solution.
        one = both[:1] + [entry("xxxxk", "adj", [{"g": "plain"}, {"g": "x", "r": "D"}], lang="es", extract="es")]
        wikt = FakeWiktionary(one)
        self.assertFalse(lexicon.refused(wikt, "es", "xxxxk"))
        self.assertTrue(lexicon.labelled(wikt, "es", "xxxxk"))
        # A sense coarse only on a condition is as a derogatory one: refused when every edition
        # opens with it, a guess (and never a solution) when one opens plainly.
        mild = [
            entry("xxxxw", "verb", [{"g": "to give birth", "r": "M"}], lang="es", extract="en.es"),
            entry("xxxxw", "verb", [{"g": "dar a luz"}], lang="es", extract="es"),
        ]
        self.assertFalse(lexicon.refused(FakeWiktionary(mild), "es", "xxxxw"))
        self.assertTrue(lexicon.labelled(FakeWiktionary(mild), "es", "xxxxw"))
        self.assertEqual(lexicon.verdict(FakeWiktionary(mild[:1]), "es", "xxxxw"), "H")

    def test_the_plural_of_a_plain_word_is_typed_whatever_one_edition_lists_first(self):
        egg = entry("yyyyo", "noun", [{"g": "egg"}], lang="es", extract="en.es")
        # Its own edition opens the plural with its slang, an entry apart; the English one with
        # the plural it is.
        plural = [
            entry("yyyyos", "noun", [{"g": "plural of yyyyo", "f": ["yyyyo"]}, {"g": "c", "r": "C"}], lang="es", extract="en.es"),
            entry("yyyyos", "noun", [{"g": "c", "r": "C"}, {"g": "c", "r": "C"}], lang="es", extract="es"),
            entry("yyyyos", "noun", [{"g": "forma del plural de yyyyo", "f": ["yyyyo"]}], lang="es", extract="es"),
        ]
        self.assertTrue(lexicon.refused(FakeWiktionary([egg] + plural[1:]), "es", "yyyyos"))
        self.assertFalse(lexicon.refused(FakeWiktionary([egg] + plural), "es", "yyyyos"))
        self.assertTrue(lexicon.labelled(FakeWiktionary([egg] + plural), "es", "yyyyos"))
        # The third edition's one line does not decide against it either.
        third = plural[:1] + [entry("yyyyos", "noun", [{"g": "c", "r": "C"}], lang="es", extract="it")]
        self.assertFalse(lexicon.refused(FakeWiktionary([egg] + third), "es", "yyyyos"))
        # A coarse noun the edition opens as a form of a plain verb is not the verb's.
        verb = [
            entry("xxxxe", "verb", [{"g": "third person of yyyyar", "f": ["yyyyar"]}], lang="es", extract="en.es"),
            entry("xxxxe", "noun", [{"g": "c", "r": "C"}], lang="es", extract="en.es"),
            entry("xxxxe", "noun", [{"g": "c", "r": "C"}], lang="es", extract="es"),
            entry("yyyyar", "verb", [{"g": "to fix"}], lang="es", extract="en.es"),
        ]
        self.assertTrue(lexicon.refused(FakeWiktionary(verb), "es", "xxxxe"))
        # A form of a refused word is no plain form; nor is a coarse word that is a form of a
        # plain one in a later entry.
        coarse = entry("xxxxo", "noun", [{"g": "c", "r": "C"}], lang="es", extract="en.es")
        of_it = [entry("xxxxos", "noun", [{"g": "plural of xxxxo", "f": ["xxxxo"]}], lang="es", extract="en.es")]
        self.assertTrue(lexicon.refused(FakeWiktionary([coarse] + of_it), "es", "xxxxos"))
        later = [
            entry("xxxxa", "noun", [{"g": "c", "r": "C"}], lang="es", extract="en.es"),
            entry("xxxxa", "verb", [{"g": "third person of yyyyar", "f": ["yyyyar"]}], lang="es", extract="en.es"),
            entry("yyyyar", "verb", [{"g": "to fix"}], lang="es", extract="en.es"),
        ]
        self.assertTrue(lexicon.refused(FakeWiktionary(later), "es", "xxxxa"))

    def test_an_inflection_is_judged_with_its_lemma(self):
        wikt = FakeWiktionary(
            [
                entry("xxxxo", "noun", [{"g": "c", "r": "C"}]),
                # The feminine of a refused word, with a sense of its own after it.
                entry("xxxxa", "noun", [{"g": "female equivalent of xxxxo", "f": ["xxxxo"]}, {"g": "plain"}]),
                # The plural of a plain word: its slang is its lemma's, said of two.
                entry("yyyyo", "noun", [{"g": "a ball"}, {"g": "c", "r": "C"}, {"g": "a sphere"}]),
                entry("yyyyi", "noun", [{"g": "plural of yyyyo", "f": ["yyyyo"]}, {"g": "c", "r": "C"}, {"g": "c", "r": "C"}]),
                # A verb with its pronoun, whose lemma the edition does not name.
                entry("wwwwo", "verb", [{"g": "compound of a verb with lo", "t": ["compound-of"]}, {"g": "c", "r": "C"}, {"g": "c", "r": "C"}]),
                # A spelling of the past of a plain word comes first by its age: the next sense speaks.
                entry("zzzzy", "noun", [{"g": "obsolete form of zzzza", "a": ["zzzza"], "t": ["alt-of", "obsolete"]}]),
                entry("zzzzy", "noun", [{"g": "c", "r": "C"}]),
                entry("zzzza", "noun", [{"g": "a rabbit"}]),
                # A clipping of a plain word is that word, whatever slang comes after.
                entry("zzzzc", "noun", [{"g": "clipping of zzzzanzee", "a": ["zzzzanzee"], "t": ["alt-of", "clipping"]}, {"g": "c", "r": "C"}]),
                # A variant of a refused word is refused; one labelled itself, whatever it is of.
                entry("xxxxu", "noun", [{"g": "alternative form of xxxxo", "a": ["xxxxo"]}]),
                entry("xxxxv", "noun", [{"g": "pronunciation spelling of Xxxxw", "a": ["Xxxxw", "representing a way of speaking"], "r": "C"}]),
                # A word written as one that its page writes as two: the harshest of the two.
                entry("xxxxoboy", "noun", [{"g": "alternative spelling of xxxxo boy", "a": ["xxxxo boy"]}]),
                entry("yyyyoboy", "noun", [{"g": "alternative spelling of yyyyo boy", "a": ["yyyyo boy"]}]),
                # A euphemism is not what it stands for.
                entry("xxxxe", "intj", [{"g": "euphemistic form of xxxxo", "f": ["xxxxo"], "t": ["euphemistic", "form-of"]}, {"g": "good heavens"}]),
                # A form of two lemmas is refused when both are; so is a form that is a plain word
                # of its own in another entry.
                entry("xxxxi", "noun", [{"g": "plural of xxxxo", "f": ["xxxxo"]}]),
                entry("xxxxi", "verb", [{"g": "second-person singular of yyyyare", "f": ["yyyyare"]}]),
                entry("yyyyare", "verb", [{"g": "to cease"}]),
                entry("xxxxare", "noun", [{"g": "plural of xxxxo", "f": ["xxxxo"]}]),
                entry("xxxxare", "verb", [{"g": "to haul a rope"}]),
                entry("xxxxine", "noun", [{"g": "plural of xxxxo", "f": ["xxxxo"]}]),
                entry("xxxxine", "adj", [{"g": "feminine plural of xxxxo", "f": ["xxxxo"]}]),
                # Two forms that point at each other are plain, and the question ends.
                entry("vvvva", "noun", [{"g": "plural of vvvve", "f": ["vvvve"]}]),
                entry("vvvve", "noun", [{"g": "singular of vvvva", "f": ["vvvva"]}]),
            ]
        )
        self.assertTrue(lexicon.refused(wikt, "it", "xxxxa"))
        self.assertFalse(lexicon.refused(wikt, "it", "yyyyo"))
        self.assertFalse(lexicon.refused(wikt, "it", "yyyyi"))
        self.assertFalse(lexicon.refused(wikt, "it", "wwwwo"))
        self.assertTrue(lexicon.refused(wikt, "it", "zzzzy"))
        self.assertFalse(lexicon.refused(wikt, "it", "zzzzc"))
        self.assertTrue(lexicon.refused(wikt, "it", "xxxxu"))
        self.assertTrue(lexicon.refused(wikt, "it", "xxxxv"))
        self.assertTrue(lexicon.refused(wikt, "it", "xxxxoboy"))
        self.assertFalse(lexicon.refused(wikt, "it", "yyyyoboy"))
        self.assertFalse(lexicon.refused(wikt, "it", "xxxxe"))
        self.assertFalse(lexicon.refused(wikt, "it", "xxxxi"))
        self.assertFalse(lexicon.refused(wikt, "it", "xxxxare"))
        self.assertTrue(lexicon.refused(wikt, "it", "xxxxine"))
        self.assertFalse(lexicon.refused(wikt, "it", "vvvva"))

    def test_a_solution_has_no_harsh_sense_anywhere_nor_an_intimate_first_one(self):
        later = [entry("xxxxe", "noun", [{"g": "a fruit"}, {"g": "a tree"}, {"g": "d", "r": "D"}])]
        self.assertFalse(lexicon.refused_in(later))
        self.assertTrue(lexicon.harsh_anywhere(later))
        mild = [entry("xxxxr", "noun", [{"g": "a fruit"}, {"g": "m", "r": "M"}])]
        self.assertTrue(lexicon.harsh_anywhere(mild))
        violent = [entry("xxxxs", "verb", [{"g": "to break a rule"}, {"g": "v", "r": "V"}])]
        self.assertTrue(lexicon.harsh_anywhere(violent))
        intimate = [entry("xxxxf", "noun", [{"g": "anatomy", "r": "S"}, {"g": "plain"}])]
        self.assertTrue(lexicon.intimate_first(intimate))
        self.assertFalse(lexicon.harsh_anywhere(intimate))
        plain = [entry("xxxxg", "noun", [{"g": "plain"}, {"g": "anatomy", "r": "S"}])]
        self.assertFalse(lexicon.intimate_first(plain) or lexicon.harsh_anywhere(plain))

    def test_any_edition_can_keep_a_word_out_of_the_solutions(self):
        wikt = FakeWiktionary(
            [
                entry("xxxxh", "noun", [{"g": "plain"}, {"g": "plain"}], lang="es", extract="en.es"),
                entry("xxxxh", "noun", [{"g": "coarse", "r": "C"}], lang="es", extract="es"),
            ]
        )
        # A word's own edition that calls its one sense coarse is believed, whatever the English
        # edition leaves unsaid.
        self.assertTrue(lexicon.refused(wikt, "es", "xxxxh"))
        self.assertTrue(lexicon.labelled(wikt, "es", "xxxxh"))
        self.assertFalse(lexicon.labelled(wikt, "es", "xxxxi"))
        # One sense in many, anywhere: a guess, never a word to find.
        ball = FakeWiktionary([entry("xxxxn", "noun", [{"g": "plain"}, {"g": "plain"}, {"g": "c", "r": "C"}], lang="es", extract="es")])
        self.assertFalse(lexicon.refused(ball, "es", "xxxxn"))
        self.assertTrue(lexicon.labelled(ball, "es", "xxxxn"))

    def test_dated_only_when_every_sense_is_in_every_edition(self):
        old = entry("aguto", "adj", [{"g": "sharp", "t": ["archaic"]}])
        self.assertTrue(lexicon.dated_in([old]))
        self.assertFalse(lexicon.dated_in([entry("acuto", "adj", [{"g": "sharp"}, {"g": "x", "t": ["archaic"]}])]))
        self.assertTrue(lexicon.is_dated(FakeWiktionary([old]), "it", "aguto"))
        # One edition's tags are not a verdict: the other has the word plain.
        both = [
            entry("gente", "noun", [{"g": "people", "t": ["archaic", "poetic"]}]),
            entry("gente", "noun", [{"g": "insieme di persone"}], extract="it"),
        ]
        self.assertFalse(lexicon.is_dated(FakeWiktionary(both), "it", "gente"))

    def test_a_words_kind_is_its_first_part_of_speech_of_today(self):
        # The editions order a word's entries by their age: the noble *gente* before the people.
        gente = [
            entry("gente", "adj", [{"g": "noble", "t": ["archaic"]}, {"g": "refined", "t": ["archaic"]}]),
            entry("gente", "noun", [{"g": "people"}]),
        ]
        self.assertEqual(lexicon.word_kind(FakeWiktionary(gente), "it", "gente"), "noun")
        # A word of the past in every entry keeps its order.
        old = [entry("aguto", "adj", [{"g": "sharp", "t": ["archaic"]}]), entry("aguto", "noun", [{"g": "nail", "t": ["obsolete"]}])]
        self.assertEqual(lexicon.word_kind(FakeWiktionary(old), "it", "aguto"), "adj")
        # The number of senses says nothing of which part of speech is the commoner.
        team = [entry("team", "noun", [{"g": "a group"}], lang="en", extract="en.en"),
                entry("team", "verb", [{"g": "to form a group"}, {"g": "to convey by a team"}], lang="en", extract="en.en")]
        self.assertEqual(lexicon.word_kind(FakeWiktionary(team), "en", "team"), "noun")
        # The others follow in the edition's order, for a word its first cannot describe.
        # An adverb first stays a guess, whatever follows.
        bene = [entry("bene", "adv", [{"g": "well"}]), entry("bene", "noun", [{"g": "good"}, {"g": "asset"}])]
        self.assertIsNone(lexicon.word_kind(FakeWiktionary(bene), "it", "bene"))
        # How rare a sense is said to be is the frequencies' matter, not the part of speech's.
        grande = [entry("grande", "adj", [{"g": "big", "t": ["rare"]}] * 3), entry("grande", "adv", [{"g": "really"}])]
        self.assertEqual(lexicon.word_kind(FakeWiktionary(grande), "it", "grande"), "adj")

    def test_a_word_shares_its_spelling_with_a_name_or_a_form(self):
        wikt = FakeWiktionary(
            [
                entry("corea", "noun", [{"g": "chorea"}]),
                entry("Corea", "name", [{"g": "Korea"}]),
                entry("pienso", "noun", [{"g": "fodder"}], lang="es", extract="en.es"),
                entry("pienso", "verb", [{"g": "first-person singular of pensar", "f": ["pensar"]}], lang="es", extract="en.es"),
                entry("fiume", "noun", [{"g": "river"}]),
            ]
        )
        with mock.patch.object(lexicon, "spelling_forms", lambda language: {"Malta": set()}):
            self.assertTrue(lexicon.name_twin(wikt, "it", "corea"))
            self.assertTrue(lexicon.name_twin(wikt, "it", "malta"))  # the spelling dictionary's capital
            self.assertFalse(lexicon.name_twin(wikt, "it", "fiume"))
        self.assertTrue(lexicon.form_twin(wikt, "es", "pienso"))
        self.assertTrue(lexicon.form_twin(wikt, "es", "tenia", twins=("tenia", "tenía")))
        self.assertTrue(lexicon.form_twin(wikt, "it", "porto", stems=("portare", "porto")))
        self.assertEqual(lexicon.form_twins(wikt, "es", "pienso", twins=("pienso", "piensó")), ("piensó", "pensar"))
        self.assertFalse(lexicon.form_twin(wikt, "it", "fiume", stems=("fiume",), twins=("fiume",)))

    def test_roman_numerals_are_not_words_but_civil_is(self):
        self.assertTrue(lexicon._ROMAN.match("xviii"))
        self.assertTrue(lexicon._ROMAN.match("mcccx"))
        for word in ("civil", "vivid", "livid", "mild"):
            self.assertIsNone(lexicon._ROMAN.match(word), word)

    def test_levels_follow_the_thresholds(self):
        base, intermediate, advanced = config.LEVEL_THRESHOLDS["it"]
        self.assertEqual(config.level_of("it", base), 0)
        self.assertEqual(config.level_of("it", base - 0.01), 1)
        self.assertEqual(config.level_of("it", intermediate - 0.01), 2)
        self.assertEqual(config.level_of("it", advanced - 0.01), 3)


class ScowlTest(unittest.TestCase):
    def test_a_guess_is_in_any_spelling_s_list_up_to_the_size_and_one_spelling_is_both_nations(self):
        lists = [
            ("english", 80, ["shared"]), ("english", 95, ["unmet"]), ("australian_variant_2", 60, ["variant"]),
            ("american", 10, ["color"]), ("british", 10, ["colour"]), ("english-names", 10, ["Henry"]),
        ]
        with mock.patch.object(scowl, "_lists", return_value=lists):
            accepted, one_spelling = scowl.read()
        self.assertEqual(accepted, {"shared", "variant", "color", "colour"})
        self.assertEqual(one_spelling, {"shared", "unmet"})


class FakeGlosses:
    """The translations of a word, by interface language: those two sources agree on, and (after
    a bar) those one source gives for its first sense."""

    def __init__(self, translations):
        self.translations = translations

    def get(self, g, u, display, pos=()):
        words = self.translations.get((display, u), [])
        bar = words.index("|") if "|" in words else len(words)
        candidates = [{"word": w, "sources": {"a table", "a gloss"}, "first": set()} for w in words[:bar]]
        candidates += [{"word": w, "sources": {"a table"}, "first": {"a table"}} for w in words[bar + 1 :]]
        return glossary.Gloss(list(words[:bar]), None, None, candidates)


class WeighTest(unittest.TestCase):
    ZIPF = {
        "en": {"chorea": 1.8, "rose": 4.7, "robot": 4.2, "tapeworm": 2.5, "sharp": 4.5, "korea": 5.0},
        "es": {"corea": 4.5, "rosa": 4.6, "robot": 4.0, "afilado": 3.1, "agudo": 3.9, "bonus": 3.6},
        "it": {"tenia": 2.6, "affilato": 3.0, "bonus": 4.5, "premio": 4.6},
    }
    NAMES = {("es", "corea"), ("es", "rosa")}

    def weigh(self, language, solution, translations):
        lw = lexicon.LanguageWords(language, 5, set(), {}, {}, set(), [solution], {}, {}, set(), 0, 0)
        with (
            mock.patch.object(frequency, "zipf_table", lambda u: self.ZIPF[u]),
            mock.patch.object(lexicon, "name_twin", lambda wikt, u, word: (u, word) in self.NAMES),
            mock.patch.object(build.scowl, "name_outranks", lambda word: word == "henry"),
        ):
            build.weigh(lw, FakeGlosses(translations), None)
        return lw

    def solution(self, display, zipf, shares):
        return lexicon.Solution(display, display, zipf, "noun", config.level_of("it", zipf), shares=shares)

    def test_a_name_s_frequency_gives_way_to_the_translations(self):
        # The dance has the country's frequency; the Spanish word is the same name, and says
        # nothing; nor does a name among the English ones.
        s = self.solution("corea", 4.33, ("a name",))
        self.weigh("it", s, {("corea", "en"): ["chorea", "Korea"], ("corea", "es"): ["|", "corea"]})
        self.assertEqual((s.zipf, s.counted, s.level), (1.8, 4.33, 3))

    def test_a_form_s_frequency_gives_way_to_the_translations(self):
        s = self.solution("tenia", 4.71, ("a form of another word",))
        self.weigh("es", s, {("tenia", "en"): ["tapeworm"], ("tenia", "it"): ["tenia"]})
        self.assertEqual((s.zipf, s.level), (2.6, 3))

    def test_a_common_word_keeps_its_own_frequency(self):
        rosa = self.solution("rosa", 4.9, ("a name",))
        self.weigh("it", rosa, {("rosa", "en"): ["rose"], ("rosa", "es"): ["rosa"]})
        self.assertEqual((rosa.zipf, rosa.counted, rosa.level), (4.9, None, 0))
        # A word that shares nothing is never weighed, whatever its translations.
        robot = self.solution("corea", 4.33, ())
        self.weigh("it", robot, {("corea", "en"): ["chorea"]})
        self.assertEqual(robot.zipf, 4.33)

    def test_one_rare_translation_lowers_nothing_while_another_is_common(self):
        # Every agreed translation is read, in both languages; one a source gives for the first
        # sense only where a language has none agreed.
        sharp = self.solution("sharp", 4.5, ("a name",))
        self.weigh("en", sharp, {("sharp", "it"): ["affilato"], ("sharp", "es"): ["afilado", "agudo"]})
        self.assertIsNone(sharp.counted)
        alone = self.solution("sharp", 4.5, ("a name",))
        self.weigh("en", alone, {("sharp", "it"): ["affilato"], ("sharp", "es"): ["afilado", "|", "agudo"]})
        self.assertEqual(alone.zipf, 3.1)
        given = self.solution("sharp", 4.5, ("a name",))
        self.weigh("en", given, {("sharp", "it"): ["affilato"], ("sharp", "es"): ["|", "agudo"]})
        self.assertIsNone(given.counted)

    def test_a_translation_spelled_as_the_word_is_the_word_unless_it_is_the_name(self):
        bonus = self.solution("bonus", 4.5, ("a name",))
        self.weigh("en", bonus, {("bonus", "it"): ["bonus"], ("bonus", "es"): ["bonus"]})
        self.assertIsNone(bonus.counted)
        # SCOWL lists the name as the more common: its spelling abroad is the name's, and with
        # nothing else to read the word is Advanced at least.
        henry = self.solution("henry", 4.7, ("a name",))
        self.weigh("en", henry, {("henry", "it"): ["|", "bonus"], ("henry", "es"): ["unlisted"]})
        self.assertIsNone(henry.counted)
        henry = self.solution("henry", 4.7, ("a name",))
        lw = self.weigh("en", henry, {("henry", "it"): ["|", "henry"], ("henry", "es"): ["unlisted"]})
        self.assertEqual((henry.level, henry.name_homograph, len(lw.solutions)), (2, True, 1))

    def test_a_translation_the_list_does_not_hold_says_nothing(self):
        s = self.solution("corea", 4.33, ("a name",))
        lw = self.weigh("it", s, {("corea", "en"): ["unlisted"]})
        self.assertEqual((s.zipf, s.counted, len(lw.solutions)), (4.33, None, 1))


class KeepPlainTest(unittest.TestCase):
    # Made-up words again: the rule reads a translation's labels, and no test needs a real one.
    def test_a_word_is_read_where_its_translation_has_its_topic(self):
        wikt = FakeWiktionary(
            [
                entry("yyyyy", "noun", [{"g": "a part of the body", "r": "S"}], lang="en", extract="en.en"),
                entry("zzzzz", "noun", [{"g": "an animal"}, {"g": "slang", "r": "S"}], lang="en", extract="en.en"),
                entry("wwwww", "noun", [{"g": "c", "r": "C"}], lang="en", extract="en.en"),
                # A derogatory translation says the word is one, not that it is no word to find
                # (the word's own labels say that).
                entry("vvvvv", "noun", [{"g": "one who hoards", "r": "D"}], lang="en", extract="en.en"),
            ]
        )
        words = {"xxxxa": ["yyyyy"], "xxxxb": ["zzzzz", "yyyyy"], "xxxxc": ["wwwww"], "xxxxd": [], "xxxxe": ["vvvvv"]}
        solutions = [lexicon.Solution(w, w, 4.0, "noun") for w in words]
        lw = lexicon.LanguageWords("it", 5, set(), {}, {}, set(), solutions, {}, {}, set(), 0, 2)
        build.keep_plain(lw, FakeGlosses({(w, "en"): t for w, t in words.items()}), wikt)
        # A later translation is another sense; the kept words are named, the others only counted.
        self.assertEqual([s.key for s in lw.solutions], ["xxxxb", "xxxxd", "xxxxe"])
        self.assertEqual((lw.unlisted, lw.excluded), (4, {}))

    def test_a_meaning_that_says_the_topic_itself_keeps_the_word_out(self):
        # No edition labels these: the topic is in the words the end card would show, in any of
        # the three languages; a sentence of biology is not the topic.
        meanings = {
            ("xxxxa", "it"): "Relativo all'attività sessuale",
            ("xxxxb", "en"): "A young animal, especially before sexual maturity",
            ("xxxxc", "es"): "Relativo a los órganos genitales",
            ("xxxxd", "en"): "A seat for one person",
        }

        class Meanings:
            def get(self, g, u, display, pos=()):
                # The fifth word's translation says it, the definitions do not.
                translations = ["erotic"] if (display, u) == ("xxxxe", "en") else []
                return glossary.Gloss(translations, meanings.get((display, u)), None, [])

        solutions = [lexicon.Solution(w, w, 4.0, "noun") for w in ("xxxxa", "xxxxb", "xxxxc", "xxxxd", "xxxxe")]
        for language in ("en", "it"):
            lw = lexicon.LanguageWords(language, 5, set(), {}, {}, set(), list(solutions), {}, {}, set(), 0, 0)
            build.keep_plain(lw, Meanings(), FakeWiktionary([]))
            self.assertEqual([s.key for s in lw.solutions], ["xxxxb", "xxxxd"])
            self.assertEqual(lw.unlisted, 3)
        self.assertFalse(register.of_sex("Congenitally lacking a pigment"))
        self.assertTrue(register.of_sex("ERÓTICO"))


class GlossaryRulesTest(unittest.TestCase):
    def test_clean_drops_the_editions_notes_and_empty_glosses(self):
        self.assertIsNone(glossary.clean("casa ( approfondimento) f sing", "casa"))
        self.assertIsNone(glossary.clean("definizione mancante; se vuoi, aggiungila tu", "dolce"))
        self.assertEqual(glossary.clean("ampio corso d'acqua ( tassonomia)", "fiume"), "Ampio corso d'acqua")

    def test_a_gloss_is_typed_as_it_should_have_been_its_words_untouched(self):
        for written, typed in (
            ("Punto piu` alto di una collina", "Punto più alto di una collina"),
            ("Un`entrata coperta", "Un'entrata coperta"),
            ("Di composto dell' azoto", "Di composto dell'azoto"),
            ("Columna de luz ( como de un faro )", "Columna de luz (como de un faro)"),
            ("Persona ^( ) que lee^([definición imprecisa]) libros", "Persona que lee libros"),
            ("Sentire l'odore,, specialmente nei cani", "Sentire l'odore, specialmente nei cani"),
            ("modificare, terminare,un rapporto", "modificare, terminare, un rapporto"),
            ("Un millón, 1,5 veces; 1.000", "Un millón, 1,5 veces; 1.000"),
        ):
            self.assertEqual(glossary.typography(written), typed)

    def test_a_meaning_is_never_cut_only_shortened_where_a_clause_ends(self):
        clause = "piccolo felino domestico; " + "parola " * 30
        self.assertEqual(glossary.fit(clause), "Piccolo felino domestico")
        sentence = "A small domestic feline. " + "More words here " * 10 + "."
        self.assertEqual(glossary.fit(sentence), "A small domestic feline")
        self.assertIsNone(glossary.fit("parola " * 30))
        città = "centro abitato di grandi dimensioni, dove si accentrano attività amministrative, sociali, economiche e culturali"
        self.assertEqual(glossary.fit(città), "Centro abitato di grandi dimensioni")
        horse = "di cavalli o altri quadrupedi, procedere a passo di ambio, muovendo alternativamente le zampe ora dell'uno ora dell'altro lato"
        self.assertIsNone(glossary.fit(horse))
        self.assertEqual(glossary.fit("En este instante, en este momento"), "En este instante, en este momento")
        self.assertEqual(glossary.fit("Firm in standing or position; not tottering or shaking; fixed"), "Firm in standing or position")
        self.assertIsNone(glossary.fit("Nella specie dei mammiferi, il momento in cui la madre espelle il feto dal proprio corpo dopo la gestazione completa"))
        self.assertIsNone(glossary.fit("Pelea que se practicaba en el medievo entre"))
        regno = "territorio o nazione sul quale un signore, generalmente detto re, esercita la propria sovranità secondo le leggi"
        self.assertIsNone(glossary.fit(regno))
        città = "centro abitato di grandi dimensioni dove si accentrano attività amministrative, sociali, economiche, culturali e religiose"
        self.assertEqual(glossary.fit(città), "Centro abitato di grandi dimensioni dove si accentrano attività amministrative")
        self.assertEqual(glossary.fit("Persona que combate con la espada₁"), "Persona que combate con la espada")
        self.assertEqual(glossary.fit("Volver más pequeño,"), "Volver más pequeño")
        self.assertEqual(glossary.fit("The third letter (Γγ), preceded by beta"), "The third letter, preceded by beta")
        self.assertEqual(glossary.fit("The third letter of the alphabet (Γγ), preceded by beta and followed by delta, in the Greek alphabet used today"), "The third letter of the alphabet")
        # A phrase opening with a preposition defines an adjective, not a noun or a verb.
        self.assertIsNone(glossary.fit("De poca edad"))
        self.assertEqual(glossary.fit("De poca edad", kind="adj"), "De poca edad")
        young = "In the early part of growth or life; born not long ago"
        self.assertEqual(glossary.fit(young, kind="adj"), "In the early part of growth or life")
        self.assertIsNone(glossary.fit("Nel gioco degli scacchi; pezzo che muove in diagonale per tutta la scacchiera e oltre ancora, fino a dove trova posto", kind="noun"))
        # A phrase may end on an adverb, never on a preposition left hanging.
        self.assertEqual(glossary.fit("qualcosa mai visto prima"), "Qualcosa mai visto prima")
        self.assertEqual(glossary.fit("To knock something over"), "To knock something over")
        self.assertIsNone(glossary.fit("'Cuchilla ensartada para segar la hierba', princ. S. XV (Corominas)"))
        self.assertIsNone(glossary.fit("una definizione già tagliata…"))
        for text in ("x " * 200, "a, b, c, " * 40):
            out = glossary.fit(text)
            self.assertTrue(out is None or (len(out) <= config.MEANING_MAX and "…" not in out))

    def test_a_meaning_is_a_definition_and_never_names_the_word(self):
        self.assertIsNone(glossary.fit("heart"))  # a translation, not a definition
        self.assertIsNone(glossary.fit("A dog"))  # a synonym with its article
        self.assertIsNone(glossary.fit("casa f sing"))
        self.assertEqual(glossary.fit("individuo qualsiasi"), "Individuo qualsiasi")
        self.assertIsNone(glossary.fit("Synonym of something else entirely"))
        self.assertIsNone(glossary.fit("vedasi la definizione in alto"))
        self.assertIsNone(glossary.fit("Participio pasado del verbo comer"))
        self.assertIsNone(glossary.fit("femminile di nano"))
        self.assertIsNone(glossary.fit("Bulbo de esta planta, utilizado como condimento"))
        self.assertEqual(glossary.fit("small fish, such as an anchovy"), "Small fish, such as an anchovy")
        self.assertTrue(glossary.names_only("Help, assistance, aid"))
        self.assertTrue(glossary.names_only("Coconut palm (Cocos nucifera)"))
        self.assertFalse(glossary.names_only("A muscular organ that pumps blood"))
        self.assertIsNone(glossary.fit("un piccolo gattino di casa", ("gatto",)))
        self.assertIsNone(glossary.fit("il verso del gatto domestico", ("gatto",)))
        self.assertEqual(glossary.fit("il verso del cane domestico", ("gatto",)), "Il verso del cane domestico")
        self.assertEqual(glossary.fit("(zoology) small domestic feline (Felis catus)"), "Small domestic feline")

    def test_register_reads_a_condition_beside_its_label(self):
        self.assertEqual(register.of_tags(["offensive", "possibly"], "possibly offensive"), {register.MILD})
        # The tag alone could be another label's («possibly attributive, vulgar»).
        self.assertEqual(register.of_tags(["attributive", "possibly", "vulgar"]), {register.COARSE})
        self.assertEqual(register.of_tags(["ambitransitive", "vulgar"], "ambitransitive, vulgar in some areas"), {register.MILD})
        self.assertEqual(register.of_tags(["offensive", "sometimes"], "now sometimes offensive"), {register.MILD})
        # «sometimes» that is another label's softens nothing here, and a slur is never mild.
        self.assertEqual(register.of_tags(["offensive", "sometimes"], "sometimes figurative, offensive"), {register.COARSE})
        self.assertEqual(register.of_tags(["offensive", "possibly", "slur"]), {register.COARSE})
        # A degree softens an offence, not a vulgarity.
        self.assertEqual(register.of_tags(["derogatory", "mildly", "offensive"]), {register.DEROGATORY, register.MILD})
        self.assertEqual(register.of_tags(["mildly", "slang", "vulgar"]), {register.COARSE})
        self.assertEqual(register.of_tags(["potenzialmente offensivo"]), {register.MILD})

    def test_register_reads_a_category_only_where_the_extract_is_sure_of_its_sense(self):
        self.assertTrue(register.sure("Parole volgari-IT"))
        self.assertTrue(register.sure({"name": "x", "source": "w"}))
        self.assertTrue(register.sure({"name": "x", "source": "w+disamb", "_dis": "98 2"}))
        self.assertTrue(register.guessed({"name": "x", "source": "w+disamb", "_dis": "98 2"}))
        self.assertFalse(register.guessed({"name": "x", "source": "w"}) or register.guessed("x"))
        self.assertFalse(register.sure({"name": "x", "source": "w+disamb", "_dis": "2 14 2 2 15 2"}))
        self.assertFalse(register.sure({"name": "x", "source": "w+disamb"}))
        raw = {
            "word": "xxxxv",
            "lang_code": "es",
            "pos": "verb",
            "senses": [
                # The page's category, filed under every sense: the entry's, not the first sense's.
                {"glosses": ["to do a plain thing"], "categories": [{"name": "Spanish swear words", "source": "w+disamb", "_dis": "23 12 17"}]},
                {"glosses": ["a coarse thing"], "raw_glosses": ["(vulgar) a coarse thing"], "tags": ["vulgar"]},
                {"glosses": ["a street word"], "raw_glosses": ["(slang, sometimes offensive) a street word"], "tags": ["offensive", "slang", "sometimes"]},
                # A topic the extract only guessed is nobody's.
                {"glosses": ["a common thing"], "categories": [{"name": "Genitalia", "source": "w+disamb", "_dis": "2 14 2 15"}]},
                {"glosses": ["a part of the body"], "categories": [{"name": "Genitalia", "source": "w+disamb", "_dis": "2 2 2 2 92"}]},
                # A register is never a sense's by a guess, however sure: the sense's own tags say it.
                {"glosses": ["fine particles of a dry substance"], "categories": [{"name": "Spanish vulgarities", "source": "w+disamb", "_dis": "5 5 5 5 5 67"}]},
                {"glosses": ["a word of abuse"], "categories": [{"name": "Spanish vulgarities", "source": "w"}]},
            ],
        }
        reduced = wiktionary.reduce_entry(raw, "en.es")
        self.assertEqual(reduced["r"], "C")
        self.assertEqual([s.get("r", "") for s in reduced["s"]], ["", "C", "M", "", "S", "", "C"])

    def test_register_reads_labels_not_words(self):
        self.assertEqual(register.of_tags(["vulgar", "slang"]), {register.COARSE})
        self.assertEqual(register.of_tags(["derogatory"]), {register.DEROGATORY})
        self.assertEqual(register.of_tags(["Malsonante"]), {register.COARSE})
        self.assertEqual(register.of_tags(["usualmente despectivo"]), {register.DEROGATORY})
        self.assertEqual(register.of_tags(["non volgare"]), set())
        self.assertEqual(register.of_tags(["vulgarismo"]), set())  # substandard, not obscene
        self.assertEqual(register.of_categories(["ES:Palabras provenientes del latín vulgar"]), set())
        self.assertEqual(register.of_categories(["Parole volgari-IT"]), {register.COARSE})
        self.assertEqual(register.of_categories(["English ethnic slurs"]), {register.COARSE})
        self.assertEqual(register.of_categories(["ES:Términos despectivos"]), {register.DEROGATORY})
        self.assertEqual(register.of_categories(["Sex"]), {register.INTIMATE})
        self.assertEqual(register.of_categories(["Sessualità-IT"]), {register.INTIMATE})
        self.assertEqual(register.of_categories(["Genitalia"]), {register.INTIMATE})
        self.assertEqual(register.of_categories(["Anatomy", "Bodily fluids", "Buttocks"]), set())
        self.assertEqual(register.of_categories(["English dysphemisms"]), {register.MILD})
        self.assertEqual(register.of_categories(["Places in Essex, England", "Sexual orientations"]), set())

    def test_candidates_lose_their_articles(self):
        self.assertEqual(glossary._candidate("to love", "en"), "love")
        self.assertEqual(glossary._candidate("il cane", "it"), "cane")
        self.assertEqual(glossary._candidate("el perro (animal)", "es"), "perro")
        self.assertIsNone(glossary._candidate("a long explanation of many words", "en"))

    def test_two_sources_make_a_translation_reliable_one_table_a_single_one(self):
        wikt = FakeWiktionary(
            [
                # The Spanish edition glosses the Italian word: one source.
                entry("gatto", "noun", [{"g": "Gato."}], lang="it", extract="es"),
                # The Italian edition's table: a second source.
                entry("gatto", "noun", [{"g": "piccolo felino domestico"}], [["es", "gato", "felino", -1]], "it", "it"),
                # A word only one table translates, in its first sense.
                entry("guado", "noun", [{"g": "passaggio di un fiume"}], [["es", "vado", "fiume", -1]], "it", "it"),
                # A word only one gloss names: not shown.
                entry("tondo", "adj", [{"g": "redondo"}], lang="it", extract="es"),
                entry("gato", "noun", [{"g": "Mamífero felino doméstico."}], lang="es", extract="es"),
            ]
        )
        gl = glossary.Glossary(wikt)
        gatto = gl.gloss("it", "es", "gatto")
        self.assertEqual(gatto.translations, ["gato"])
        self.assertTrue(gatto.agreed)
        self.assertEqual(gatto.meaning_via, "gato")
        self.assertEqual(gatto.meaning, "Mamífero felino doméstico")
        guado = gl.gloss("it", "es", "guado")
        self.assertEqual(guado.translations, ["vado"])
        self.assertFalse(guado.agreed)
        self.assertEqual(gl.gloss("it", "es", "tondo").translations, [])

    def test_a_later_sense_s_translation_that_the_labels_mark_is_not_shown(self):
        # Made-up words: a bird whose fourth sense is a slang. Two sources agree on each of the
        # three translations; only the labelled one of the later sense is left out.
        wikt = FakeWiktionary(
            [
                entry("xxpollo", "noun", [{"g": "xxhen"}, {"g": "xxfuss"}, {"g": "xxslang"}], lang="es", extract="en.es"),
                entry("xxhen", "noun", [{"g": "A bird"}], [["es", "xxpollo", "bird", -1]], "en", "en.en"),
                entry("xxfuss", "noun", [{"g": "A scene"}], [["es", "xxpollo", "scene", -1]], "en", "en.en"),
                entry("xxslang", "noun", [{"g": "A light"}, {"g": "a person", "r": "D"}], [["es", "xxpollo", "person", -1]], "en", "en.en"),
                # Its own language's edition opens it coarse; the third edition's plain line
                # keeps it a guess, and it is no translation the game writes.
                entry("xxtieso", "adj", [{"g": "xxstiff"}, {"g": "xxrude"}], lang="es", extract="en.es"),
                entry("xxstiff", "adj", [{"g": "Rigid"}], [["es", "xxtieso", "rigid", -1]], "en", "en.en"),
                entry("xxrude", "noun", [{"g": "coarse", "r": "C"}, {"g": "a mistake"}, {"g": "a tool"}], [["es", "xxtieso", "c", -1]], "en", "en.en"),
                entry("xxrude", "noun", [{"g": "error"}], lang="en", extract="es"),
            ]
        )
        gl = glossary.Glossary(wikt)
        self.assertEqual(gl.gloss("es", "en", "xxpollo").translations, ["xxhen", "xxfuss"])
        self.assertFalse(lexicon.refused(wikt, "en", "xxrude"))
        self.assertEqual(gl.gloss("es", "en", "xxtieso").translations, ["xxstiff"])

    def test_the_same_language_shows_the_definition_alone(self):
        wikt = FakeWiktionary([entry("fiume", "noun", [{"g": "ampio corso d'acqua"}], lang="it", extract="it")])
        g = glossary.Glossary(wikt).gloss("it", "it", "fiume")
        self.assertEqual((g.translations, g.meaning), ([], "Ampio corso d'acqua"))

    def test_the_meaning_through_a_translation_is_the_sense_its_table_names(self):
        wikt = FakeWiktionary(
            [
                entry("cuore", "noun", [{"g": "heart"}], lang="it", extract="en.it"),
                entry("cuore", "noun", [{"g": "organo che pompa il sangue"}], [["en", "heart", "organo", -1]], "it", "it"),
                entry(
                    "heart",
                    "noun",
                    [{"g": "Emotions, kindness, moral effort, or spirit in general"}, {"g": "A muscular organ that pumps blood"}],
                    [["it", "cuore", "", 1]],
                    "en",
                    "en.en",
                ),
            ]
        )
        g = glossary.Glossary(wikt).gloss("it", "en", "cuore")
        self.assertEqual(g.translations, ["heart"])
        self.assertEqual(g.meaning, "A muscular organ that pumps blood")
        self.assertEqual(g.meaning_via, "heart")

    def test_a_page_not_written_yet_is_no_sense_and_the_next_agreed_translation_is_read(self):
        missing = "definizione mancante; se vuoi, aggiungila tu"
        wikt = FakeWiktionary(
            [
                # The word's own page opens with a sense not written yet: the next is its first.
                entry("piano", "noun", [{"g": missing}, {"g": "superficie priva di rilievi"}], lang="it", extract="it"),
                # The first translation's page is not written; the second is agreed and of the
                # word's first sense.
                entry("cloud", "noun", [{"g": "A visible mass of water droplets suspended in the air"}],
                      [["it", "nube", "mass", 0], ["it", "nuvola", "mass", 0]], "en", "en.en"),
                entry("cloud", "noun", [{"g": "nube, nuvola"}], lang="en", extract="it"),
                entry("nube", "noun", [{"g": missing}], lang="it", extract="it"),
                entry("nuvola", "noun", [{"g": "massa visibile di goccioline d'acqua sospese nell'aria"}], lang="it", extract="it"),
            ]
        )
        gl = glossary.Glossary(wikt)
        self.assertEqual(gl.gloss("it", "it", "piano").meaning, "Superficie priva di rilievi")
        cloud = gl.gloss("en", "it", "cloud")
        self.assertEqual(cloud.translations, ["nube", "nuvola"])
        self.assertEqual((cloud.meaning_via, cloud.meaning), ("nuvola", "Massa visibile di goccioline d'acqua sospese nell'aria"))

    def test_a_word_s_own_meaning_looks_past_an_entry_with_nothing_to_read(self):
        missing = "definizione mancante; se vuoi, aggiungila tu"
        wikt = FakeWiktionary(
            [
                # The English edition calls it a numeral, its own an adjective.
                entry("xxdue", "num", [{"g": "two"}], lang="it", extract="en.it"),
                entry("xxdue", "noun", [{"g": "il segno del numero xxdue"}], lang="it", extract="it"),
                entry("xxdue", "adj", [{"g": "numero naturale che segue l'uno"}], lang="it", extract="it"),
                # Its first entry is a line not written yet.
                entry("xxcontro", "adv", [{"g": missing}], lang="it", extract="it"),
                entry("xxcontro", "prep", [{"g": "verso qualcosa, con ostilità"}], lang="it", extract="it"),
                # Read through a translation, a word keeps the part of speech asked.
                entry("xxbook", "noun", [{"g": "libro"}], lang="en", extract="it"),
                entry("libro", "verb", [{"g": "prima persona di un verbo qualsiasi"}], lang="it", extract="it"),
            ]
        )
        gl = glossary.Glossary(wikt)
        self.assertEqual(gl.gloss("it", "it", "xxdue").meaning, "Numero naturale che segue l'uno")
        self.assertEqual(gl.gloss("it", "it", "xxcontro").meaning, "Verso qualcosa, con ostilità")
        self.assertIsNone(glossary.definition(wikt, "it", "libro", ("noun",), avoid=("xxbook",), only_preferred=True))

    def test_a_name_in_a_meaning_is_judged_as_it_is_written(self):
        wikt = FakeWiktionary(
            [
                entry("xxxxa", "verb", [{"g": "c", "r": "C"}], lang="en", extract="en.en"),
                # A name, and the oath it also is.
                entry("Xxxxa", "name", [{"g": "a people"}], lang="en", extract="en.en"),
                entry("Xxxxa", "intj", [{"g": "c", "r": "C"}], lang="en", extract="en.en"),
                # A coarse word the language writes with a capital is no name.
                entry("Yyyya", "noun", [{"g": "c", "r": "C"}], lang="en", extract="en.en"),
            ]
        )
        self.assertTrue(glossary.names_refused(wikt, "en", "One of the Yyyya"))
        self.assertFalse(glossary.names_refused(wikt, "en", "A fish of the genus Zzzza"))
        self.assertTrue(glossary.names_refused(wikt, "en", "To xxxxa someone"))
        self.assertTrue(glossary.names_refused(wikt, "en", "Xxxxa someone"))  # a sentence's capital
        self.assertFalse(glossary.names_refused(wikt, "en", "The dispersion of the Xxxxa"))

    def test_a_translation_no_guess_may_be_is_never_shown(self):
        wikt = FakeWiktionary(
            [
                entry("xxxxj", "noun", [{"g": "yyyyy"}, {"g": "zzzzz"}], lang="it", extract="en.it"),
                entry("xxxxj", "noun", [{"g": "una parola qualsiasi"}], [["en", "yyyyy", "", -1], ["en", "zzzzz", "", -1]], "it", "it"),
                entry("yyyyy", "noun", [{"g": "harsh", "r": "C"}], lang="en", extract="en.en"),
            ]
        )
        self.assertEqual(glossary.Glossary(wikt).gloss("it", "en", "xxxxj").translations, ["zzzzz"])


if __name__ == "__main__":
    unittest.main()
