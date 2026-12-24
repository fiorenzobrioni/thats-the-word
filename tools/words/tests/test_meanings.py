"""The meanings' rules, on a small wordnet written by hand (no source needed)."""

import collections
import unittest
from unittest import mock

from pipeline import build, choose, chosen, config, glossary, lexicon, reading, topics, wordnet, written


def meaning(number, field, words, links=(), definition="a thing", rank=None, **other):
    m = wordnet.Meaning(
        number, field, collections.defaultdict(list, {"en": words, **other}),
        collections.defaultdict(list, {"en": [definition]}), list(links),
    )
    m.rank.update(rank or {})
    return m


def net(*meanings):
    of_word = collections.defaultdict(list)
    for m in meanings:
        for language, words in m.words.items():
            for word in words:
                of_word[language, word].append(m)
    return wordnet.Wordnet({m.id: m for m in meanings}, dict(of_word))


class WordnetTest(unittest.TestCase):
    def test_a_line_gives_the_words_the_links_and_the_definition_without_its_examples(self):
        line = (
            "04468005 06 n 02 train 0 railroad_train 0 002 @ 04019101 n 0000 + 01 v 0101 "
            '| public transport on rails; drawn by an engine; "express trains"'
        )
        m = wordnet.parse_line(line, "n", ["x"] * 6 + ["noun.artifact"])
        self.assertEqual((m.id, m.kind, m.field), ("04468005-n", "noun", "noun.artifact"))
        self.assertEqual(m.words["en"], ["train", "railroad train"])
        self.assertEqual(m.links, [("@", "04019101-n"), ("+", "01-v")])
        self.assertEqual(m.definitions["en"], ["public transport on rails; drawn by an engine"])

    def test_an_adjective_near_another_is_an_adjective_and_loses_its_position(self):
        line = "00000002 00 s 01 galore(ip) 0 001 & 00000001 a 0000 | existing in abundance"
        m = wordnet.parse_line(line, "a", ["adj.all"])
        self.assertEqual((m.id, m.kind, m.words["en"]), ("00000002-a", "adj", ["galore"]))


class TopicsTest(unittest.TestCase):
    # Made-up words under a topic's real root: the rule reads the place, never the word.
    def setUp(self):
        self.net = net(
            meaning("1-n", "noun.act", ["killing"]),
            meaning("2-n", "noun.act", ["xxxxa"], [("@", "1-n")]),
            meaning("3-n", "noun.act", ["xxxxb"], [("@", "2-n")]),
            meaning("4-a", "adj.pert", ["xxxxc"], [("\\", "3-n")]),
            meaning("5-n", "noun.artifact", ["narcotic"]),
            meaning("6-n", "noun.food", ["alcohol"], [("@", "5-n")]),
            meaning("7-n", "noun.food", ["xxxxd"], [("@", "6-n")]),
            meaning("8-n", "noun.artifact", ["xxxxe"], [("@", "5-n")]),
            meaning("9-n", "noun.artifact", ["xxxxf"], [("+", "1-n")], rank={"xxxxf": (1, 0)}),
            meaning("10-n", "noun.act", ["xxxxf"], [("@", "1-n")], rank={"xxxxf": (2, 0)}),
            meaning("11-n", "noun.artifact", ["xxxxg"], rank={"xxxxg": (1, 20)}),
            meaning("12-n", "noun.act", ["xxxxg"], [("@", "1-n")], rank={"xxxxg": (2, 1)}),
        )
        self.about = topics.Topics(self.net)

    def test_a_meaning_is_of_the_topic_it_is_a_kind_of_however_far(self):
        self.assertEqual(self.about.of("3-n"), topics.NEVER)
        self.assertEqual(self.about.of("8-n"), topics.NOT_DAILY)

    def test_a_root_may_be_named_by_its_number_where_its_word_names_another_meaning_first(self):
        found = net(
            meaning("1-v", "verb.change", ["xxxxh"]),
            meaning("2-v", "verb.change", ["xxxxh"]),
            meaning("3-v", "verb.change", ["xxxxi"], [("@", "2-v")]),
        )
        with mock.patch.object(topics, "ROOTS", {topics.NOT_DAILY: ("2-v", "4-v")}):
            about = topics.Topics(found)
        self.assertEqual((about.of("1-v"), about.of("3-v")), (topics.PLAIN, topics.NOT_DAILY))
        self.assertEqual(about.missing, ["4-v"])

    def test_an_adjective_is_of_the_topic_it_is_said_of(self):
        self.assertEqual(self.about.of("4-a"), topics.NEVER)

    def test_what_lies_outside_a_topic_is_plain_and_so_is_a_noun_only_derived_from_it(self):
        self.assertEqual(self.about.of("7-n"), topics.PLAIN)
        self.assertEqual(self.about.of("9-n"), topics.PLAIN)

    def test_a_word_is_of_a_topic_when_a_fair_share_of_its_use_is(self):
        self.assertEqual(self.about.of_word("en", "xxxxf"), topics.NEVER)
        self.assertEqual(self.about.of_word("en", "xxxxg"), topics.PLAIN)


class SoundTest(unittest.TestCase):
    def test_a_definition_is_whole(self):
        for cut in (
            "Ultima parte del giorno compresa fra il tramonto",
            "Pianta rampicante il cui frutto",
            "Formula liturgica della religione cristiana che",
        ):
            self.assertFalse(choose.sound(cut, []), cut)
        for whole in ("Parte del giorno compresa fra il tramonto e l'alba", "Che non si sposta", "Easily broken"):
            self.assertTrue(choose.sound(whole, []), whole)

    def test_a_definition_never_says_the_word_it_explains(self):
        self.assertFalse(choose.sound("Periodo di un inverno", ["inverno"]))
        self.assertFalse(choose.sound("Cada uno de los árboles", ["árboles"]))
        self.assertTrue(choose.sound("Periodo invernale dell'anno", ["inverno"]))

    def test_a_definition_is_not_of_sex(self):
        self.assertFalse(choose.sound("Relativo all'attività sessuale", []))


class FakeGlosses:
    def __init__(self):
        self.cache = {}

    def get(self, g, u, display, pos=()):
        return self.cache.get((g, u, display, pos)) or glossary.Gloss([], "read through a translation", None, [])


def words(*solutions):
    return lexicon.LanguageWords("it", 5, set(), {}, {}, set(), list(solutions), {}, {}, set(), 0, 0)


def of(word, likeness, number="1-n", kind="noun", read=False):
    return chosen.Chosen(
        word, kind, number, likeness, {"it": "in italiano", "en": "in English", "es": "en español"},
        {"en": ["one", "two"], "es": ["uno"]}, read,
    )


class KeepChosenTest(unittest.TestCase):
    def test_a_solution_says_what_was_chosen_and_waits_until_its_card_is_read(self):
        lw = words(*(lexicon.Solution(w, w, 4.0, "verb") for w in ("treno", "sfondo", "altro")))
        glosses = FakeGlosses()
        choice = {"treno": of("treno", 0.7, read=True), "sfondo": of("sfondo", 0.9)}
        build.keep_chosen(lw, glosses, choice)
        self.assertEqual([(s.key, s.pos) for s in lw.solutions], [("treno", "noun")])
        self.assertEqual(sorted(lw.excluded[build.NO_MEANING]), ["altro", "sfondo"])
        en, it = glosses.get("it", "en", "treno", ("noun",)), glosses.get("it", "it", "treno", ("noun",))
        self.assertEqual((en.translations, en.meaning, en.meaning_via, en.pos), (["one", "two"], "in English", "one", "noun"))
        self.assertEqual((it.translations, it.meaning, it.meaning_via), ([], "in italiano", None))

    def test_a_day_has_no_word_of_a_hard_topic(self):
        lw = words(*(lexicon.Solution(w, w, 4.0, "noun", level=n) for w, n in (("xxxxa", 1), ("xxxxe", 1), ("xxxxb", 2))))
        about = topics.Topics(net(
            meaning("5-n", "noun.artifact", ["narcotic"]),
            meaning("8-n", "noun.artifact", ["e"], [("@", "5-n")], it=["xxxxe"]),
            meaning("9-n", "noun.artifact", ["a"], it=["xxxxa", "xxxxb"]),
        ))
        choice = {"xxxxa": of("xxxxa", 1, "9-n"), "xxxxe": of("xxxxe", 1, "8-n"), "xxxxb": of("xxxxb", 1, "9-n")}
        self.assertEqual(build.daily_pool(lw, choice, about), ["xxxxa"])

    def test_a_day_has_no_word_whose_card_was_kept_from_the_days(self):
        lw = words(*(lexicon.Solution(w, w, 4.0, "noun", level=1) for w in ("xxxxa", "xxxxb")))
        about = topics.Topics(net(meaning("9-n", "noun.artifact", ["a"], it=["xxxxa", "xxxxb"])))
        choice = {
            "xxxxa": of("xxxxa", 1, "9-n", read=True),
            "xxxxb": chosen.replace(of("xxxxb", 1, "9-n", read=True), daily=False),
        }
        self.assertEqual(build.daily_pool(lw, choice, about), ["xxxxa"])
        # It is a solution still, for free play.
        build.keep_chosen(lw, FakeGlosses(), choice)
        self.assertEqual([s.key for s in lw.solutions], ["xxxxa", "xxxxb"])

    def test_a_card_says_it_is_kept_from_the_days_only_when_it_is(self):
        self.assertNotIn("daily", chosen.line(of("xxxxa", 1, read=True)))
        self.assertIn('"daily": false', chosen.line(chosen.replace(of("xxxxa", 1, read=True), daily=False)))

    def test_a_word_too_rare_once_weighed_is_no_solution(self):
        lw = words(lexicon.Solution("corea", "corea", config.MIN_ZIPF - 0.1, "noun"), lexicon.Solution("treno", "treno", 4.0, "noun"))
        build.keep_common(lw)
        self.assertEqual([s.key for s in lw.solutions], ["treno"])


class FormsTest(unittest.TestCase):
    def test_a_key_opens_with_its_solution_s_form_or_with_the_one_most_used(self):
        lw = words(lexicon.Solution("gatto", "gatto", 4.0, "noun"))
        lw.accepted = {"gatto", "citta"}
        lw.displays = {"gatto": ["gatto", "gattò"], "citta": ["citta", "città"]}
        with mock.patch.object(build.frequency, "zipf_table", return_value={"città": 5.8, "citta": 2.0, "gattò": 9.0}):
            records = build.forms_records(lw)
        self.assertEqual([[f[0] for f in records[k]] for k in ("gatto", "citta")], [["gatto", "gattò"], ["città", "citta"]])


class WrittenTest(unittest.TestCase):
    LINE = "noun | it: città = Centro abitato grande, con molte case e strade | en: city, town = A large place where many people live | es: ciudad = Población grande, con muchas casas y calles"

    def test_a_line_makes_a_card_for_each_of_its_words(self):
        with mock.patch.object(written, "lines", return_value=(self.LINE,)):
            town, city = written.read("en")["town"], written.read("it")["città"]
        self.assertEqual((town.kind, town.read, town.translations), ("noun", True, {"it": ["città"], "es": ["ciudad"]}))
        self.assertEqual((city.translations["en"], city.definitions["en"]), (["city", "town"], "A large place where many people live"))

    def test_a_line_that_breaks_a_rule_stops_the_build(self):
        self.assertEqual(written.faults(*written.parse_line(self.LINE)), [])
        for wrong in (
            self.LINE.replace("Centro abitato", "Una città"),  # its own word
            self.LINE.replace("Población", "Ciudad"),
            self.LINE.replace("A large place where many people live", "Town"),
            self.LINE.replace("A large", "a large"),
            self.LINE.replace("many people live", "many people live."),
            self.LINE.replace("A large", "A " + "very " * 20 + "large"),
        ):
            with mock.patch.object(written, "lines", return_value=(wrong,)), self.assertRaises(ValueError):
                written.read("it")
        with self.assertRaises(ValueError):
            written.parse_line("noun | it: città = Centro | en: city = A place")

    def test_every_line_of_the_file_keeps_the_rules(self):
        for g in config.LANGUAGES:
            written.read(g)


class ReadingTest(unittest.TestCase):
    def test_an_answer_throws_out_or_refuses_and_silence_is_a_yes(self):
        found = reading.parse("3 x\n7 i s\n9 -tale -reo e # why\n\n# end\n")
        self.assertEqual(found[3]["out"], True)
        self.assertEqual(found[7]["definitions"], {"it", "es"})
        self.assertEqual((found[9]["definitions"], found[9]["translations"]), ({"en"}, {"tale", "reo"}))
        for wrong in ("x 3", "3 maybe"):
            with self.assertRaises(ValueError):
                reading.parse(wrong)

    class Chooser:
        """What the chooser would answer: a second definition, a second word, another meaning."""

        def another(self, g, u, c, gone):
            return "un'altra" if len(gone) < 2 else None

        def other_words(self, g, u, c, refused):
            return {"es": ["uno", "dos"], "en": ["one", "two"]}[u] if not refused else ["dos"] if "uno" in refused else []

        def other_meaning(self, g, c):
            return chosen.replace(c, meaning="2-n", tried=[*c.tried, c.meaning]) if not c.tried else None

    def corrected(self, c, said):
        return reading.corrected("it", c, reading.parse(f"0 {said}")[0] if said else None, self.Chooser())

    def test_a_refused_definition_gives_way_to_the_next_and_the_card_is_read_again(self):
        c = of("treno", 0.7)
        self.assertTrue(self.corrected(c, None).read)
        again = self.corrected(c, "i")
        self.assertEqual((again.definitions["it"], again.definitions["en"], again.read), ("un'altra", "in English", False))
        self.assertEqual(again.refused, {"it": ["in italiano"]})
        # With no definition left the word's next meaning is tried, and then nothing is.
        other = self.corrected(again, "i")
        self.assertEqual((other.meaning, other.tried, other.read), ("2-n", ["1-n"], False))

    def test_a_card_thrown_out_comes_back_with_more_words_then_with_another_meaning_then_never(self):
        first = self.corrected(of("treno", 0.7), "x")
        self.assertEqual((first.meaning, first.translations["es"], first.read), ("1-n", ["uno", "dos"], False))
        second = self.corrected(first, "x")
        self.assertEqual((second.meaning, second.tried, second.read), ("2-n", ["1-n"], False))
        self.assertIsNone(self.corrected(second, "x"))

    def test_a_translation_taken_away_leaves_the_card_read_unless_it_was_the_only_one(self):
        c = of("treno", 0.7)
        less = self.corrected(c, "-one")
        self.assertEqual((less.translations["en"], less.read), (["two"], True))
        other = self.corrected(c, "-uno")
        self.assertEqual((other.translations["es"], other.meaning, other.read), (["dos"], "1-n", False))
        with self.assertRaises(ValueError):
            self.corrected(c, "-tre")

    def test_a_card_read_forgets_what_was_refused(self):
        c = chosen.replace(of("treno", 0.7, read=True), refused={"it": ["x"]}, tried=["9-n"])
        self.assertNotIn("refused", chosen.line(c))
        self.assertNotIn("tried", chosen.line(c))


class ChosenFileTest(unittest.TestCase):
    def test_what_is_written_is_what_is_read_in_one_order(self):
        import pathlib
        import tempfile

        with tempfile.TemporaryDirectory() as folder, mock.patch.object(config, "MEANINGS", pathlib.Path(folder)):
            chosen.write("it", [of("treno", 0.7), of("età", 0.6), of("abete", 0.9)])
            first = chosen.path("it").read_bytes()
            self.assertEqual(list(chosen.read("it")), ["età", "abete", "treno"])
            chosen.write("it", reversed(list(chosen.read("it").values())))
            self.assertEqual(chosen.path("it").read_bytes(), first)
            self.assertNotIn(b"\r", first)


if __name__ == "__main__":
    unittest.main()
