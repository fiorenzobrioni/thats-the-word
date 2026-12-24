"""The committed files, as the app will read them (no source needed: they are in the repository)."""

import datetime
import re
import unittest

from pipeline import config, folding, lexicon, pack, schedule


def read(language, name):
    return (config.ASSETS / language / name).read_bytes()


def accepted(language, length=config.LENGTH):
    return set(pack.read_words(read(language, f"accepted-{length}.bin")))


def solutions(language, length=config.LENGTH):
    return {v >> 2: v & 3 for v in pack.read_words(read(language, f"solutions-{length}.bin"))}


@unittest.skipUnless(config.ASSETS.exists(), "the words are not built")
class OutputsTest(unittest.TestCase):
    def test_every_header_names_its_language_and_kind(self):
        for g in config.LANGUAGES:
            h = pack.read_header(read(g, "daily.bin"))
            self.assertEqual((h["kind"], h["language"], h["length"]), ("daily", folding.LANGUAGE_CODE[g], config.LENGTH))
            for n in config.SHIPPED_LENGTHS:
                for name, kind in ((f"accepted-{n}.bin", "accepted"), (f"solutions-{n}.bin", "solutions"), (f"forms-{n}.bin", "forms")):
                    h = pack.read_header(read(g, name))
                    self.assertEqual(
                        (h["kind"], h["language"], h["version"], h["length"]), (kind, folding.LANGUAGE_CODE[g], 1, n), name
                    )
            for u in config.LANGUAGES:
                h = pack.read_header(read(g, f"gloss-{u}.bin"))
                self.assertEqual((h["kind"], h["language"], h["extra"]), ("glossary", folding.LANGUAGE_CODE[g], folding.LANGUAGE_CODE[u]))

    def test_the_schedule_outlasts_the_build_by_three_years(self):
        # PLANNING.md §4.6: a test fails when fewer than three years are left from the build's date.
        today = datetime.date.today()
        for g in config.LANGUAGES:
            count = pack.read_header(read(g, "daily.bin"))["count"]
            left = schedule.years_left(count, config.EPOCH, today)
            self.assertGreaterEqual(left, 3, f"{g}: {left:.1f} years of dailies left")

    def test_every_daily_can_be_typed(self):
        # The schedule is append-only (PLANNING.md §6.5): a word that left the solutions or the
        # daily's levels after its day was written keeps its day, so a day's word is not asked to
        # be a solution still. It is asked to be a guess: a day whose word is refused cannot be won.
        for g in config.LANGUAGES:
            acc = accepted(g)
            for i, key in enumerate(pack.read_daily(read(g, "daily.bin"), g)):
                self.assertIn(folding.pack(key, g), acc, f"{g} daily {i + 1}: {key}")

    def test_a_schedule_draws_every_word_of_the_daily_levels_before_any_comes_twice(self):
        # What the schedule is drawn from, read where it shows: a daily that is a solution of
        # another level, or of none, is one that left after its day was written, and the report
        # names it. Most of a schedule is its pool.
        for g in config.LANGUAGES:
            pool = {folding.unpack(v, config.LENGTH, g) for v, level in solutions(g).items() if level in config.DAILY_LEVELS}
            daily = pack.read_daily(read(g, "daily.bin"), g)
            # A word of a hard topic is free play's alone (`topics.py`): a few of the pool, no more.
            kept_for_free_play = len(pool - set(daily))
            self.assertLess(kept_for_free_play, len(pool) // 10, g)
            left = [key for key in daily if key not in pool]
            self.assertLess(len(left), len(daily) // 10, f"{g}: {len(set(left))} words of the schedule left the daily's levels")

    def test_every_solution_is_accepted_and_italian_ones_keep_to_its_alphabet(self):
        for g in config.LANGUAGES:
            for n in config.SHIPPED_LENGTHS:
                acc = accepted(g, n)
                sols = solutions(g, n)
                self.assertTrue(sols, f"{g}-{n}")
                for value in sols:
                    self.assertIn(value, acc)
                    if g == "it":
                        self.assertTrue(folding.within_italian_alphabet(folding.unpack(value, n, g)))

    def test_the_common_words_are_accepted(self):
        for g in config.LANGUAGES:
            acc = accepted(g)
            common = lexicon.read_list(f"common_{g}.txt")
            self.assertEqual(len(common), 200, g)
            missing = [w for w in common if folding.pack(folding.fold(w, g), g) not in acc]
            self.assertEqual(missing, [], g)

    def test_every_solution_has_a_whole_short_meaning_in_the_three_languages(self):
        # PLANNING.md §6.4, §15 (14 Nov 2026): a definition of two lines at most, never cut; every
        # shipped length's solutions, in the one glossary.
        for g in config.LANGUAGES:
            glossaries = {u: pack.read_table(read(g, f"gloss-{u}.bin")) for u in config.LANGUAGES}
            for n in config.SHIPPED_LENGTHS:
                self.check_meanings(g, n, glossaries)

    def check_meanings(self, g, n, glossaries):
        forms = pack.read_table(read(g, f"forms-{n}.bin"))
        for value in solutions(g, n):
            key = folding.unpack(value, n, g)
            record = forms.get(key)
            display = (record[0] if isinstance(record[0], str) else record[0][0]) if record else key
            for u in config.LANGUAGES:
                entry = glossaries[u].get(display)
                self.assertIsNotNone(entry, f"{g} {display} in {u}")
                meaning = entry[1]
                self.assertTrue(meaning, f"{g} {display}: no meaning in {u}")
                self.assertLessEqual(len(meaning), config.MEANING_MAX, f"{g} {display} in {u}")

    def test_no_meaning_is_cut(self):
        for g in config.LANGUAGES:
            for u in config.LANGUAGES:
                for word, fields in pack.read_table(read(g, f"gloss-{u}.bin")).items():
                    meaning = fields[1] if len(fields) > 1 else ""
                    self.assertNotIn("…", meaning, f"{g} {word} in {u}")
                    self.assertLessEqual(len(meaning), config.MEANING_MAX, f"{g} {word} in {u}")

    def test_no_list_of_words_to_avoid_is_kept(self):
        # The editions' labels keep a word out (`register.py`); no file names one (§15, 14 Nov 2026).
        self.assertEqual(sorted(p.name for p in config.LISTS.iterdir() if not p.name.startswith("common_")), [])

    def test_the_review_names_no_word_kept_out_of_the_solutions(self):
        # §15, 24 Dec 2026: a word kept out is counted, whatever kept it out. The one list left is of
        # words to find, those whose frequency was weighed.
        for g in config.LANGUAGES:
            page = (config.REPORT / "review" / f"{g}.md").read_text(encoding="utf-8")
            counts, weighed = page.split("## A frequency that is not the word's")
            rows = [line for line in counts.splitlines() if line.startswith("|")][2:]
            self.assertTrue(rows, g)
            for row in rows:
                self.assertRegex(row, r"^\| .+ \| [\d,]+ \|$", g)
            self.assertNotIn("<details>", page, g)
            named = re.findall(r"([^\W\d_]+) \(\d\.\d → \d\.\d\)", weighed)
            by_scowl = re.search(r"SCOWL's sizes \(\d+\): (.+)", weighed)
            named += by_scowl[1].split(", ") if by_scowl else []
            for word in named:
                key = folding.fold(word, g)
                self.assertIn(folding.pack(key, g), solutions(g, len(key)), f"{g}: a word that is none to find")


if __name__ == "__main__":
    unittest.main()
