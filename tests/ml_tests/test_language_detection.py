"""Unit and 200-example accuracy benchmark tests for language detection (#35)."""

from __future__ import annotations

import json
import sys
import unittest
from collections import Counter
from pathlib import Path

ML_SERVICE_DIR = Path(__file__).resolve().parents[2] / "src" / "ml-service"
if str(ML_SERVICE_DIR) not in sys.path:
    sys.path.insert(0, str(ML_SERVICE_DIR))

from app.preprocessing import detect_language, detect_language_details  # noqa: E402

FIXTURE_PATH = Path(__file__).resolve().parent / "fixtures" / "language_detection_eval.jsonl"
EXPECTED_CLASSES = ("ru", "kk", "mixed_ru_kk", "uncertain")


class LanguageDetectionTests(unittest.TestCase):
    def test_detects_standard_russian_and_kazakh(self) -> None:
        self.assertEqual(
            detect_language("Шашлык сочный, подали за 10 минут! Официант вежливый."),
            "ru",
        )
        self.assertEqual(
            detect_language("Тамағы өте дәмді, интерьері де әдемі екен, бірақ бағасы қымбаттау."),
            "kk",
        )

    def test_loanwords_do_not_trigger_false_mixed_label(self) -> None:
        self.assertEqual(
            detect_language("Бешбармак отличный, цены средние по городу, рахмет!"),
            "ru",
        )
        self.assertEqual(
            detect_language("Официантты 20 минут күттік, чекте қате болды."),
            "kk",
        )
        self.assertEqual(
            detect_language("Пиццасы өте дәмді, официант сыпайы екен."),
            "kk",
        )
        self.assertEqual(
            detect_language("Стол өте лас екен, даяшы сыпайы."),
            "kk",
        )
        self.assertEqual(
            detect_language("Взяли бургер макчикен, цыплёнка бройлер и эклер — всё свежее."),
            "ru",
        )

    def test_detects_diacritic_free_kazakh_and_sets_flag(self) -> None:
        no_diacritics = detect_language_details("Тамагы оте дамди, бирак 40 минут куттик.")
        self.assertEqual(no_diacritics.language, "kk")
        self.assertTrue(no_diacritics.kk_no_diacritics)

        standard_plain_kk = detect_language_details("Мейрамхана таза, даяшы сыпайы екен.")
        self.assertEqual(standard_plain_kk.language, "kk")
        self.assertFalse(standard_plain_kk.kk_no_diacritics)

    def test_detects_clause_and_phrase_code_switching(self) -> None:
        self.assertEqual(
            detect_language("Бәрі күшті 👍, но официант перепутал заказ и нагрубил."),
            "mixed_ru_kk",
        )
        self.assertEqual(
            detect_language("Кухня вкусная, бірақ үстелдері лас, дәретханасы да таза емес."),
            "mixed_ru_kk",
        )
        diacritic_free_mixed = detect_language_details(
            "Тамагы оте дамди, но доставку ждали больше часа."
        )
        self.assertEqual(diacritic_free_mixed.language, "mixed_ru_kk")
        self.assertTrue(diacritic_free_mixed.kk_no_diacritics)

    def test_detects_uncertain_for_empty_emojis_foreign_and_short_cognates(self) -> None:
        self.assertEqual(detect_language(None), "uncertain")
        self.assertEqual(detect_language(""), "uncertain")
        self.assertEqual(detect_language("🔥🔥👍"), "uncertain")
        self.assertEqual(detect_language("Супер!"), "uncertain")
        self.assertEqual(detect_language("Ок"), "uncertain")
        self.assertEqual(detect_language("Great food and cozy place!"), "uncertain")

    def test_accuracy_on_hand_labeled_benchmark_at_least_50_per_class(self) -> None:
        records = [
            json.loads(line)
            for line in FIXTURE_PATH.read_text(encoding="utf-8").splitlines()
            if line.strip()
        ]

        counts_by_class = Counter(item["expected_language"] for item in records)
        ids = [item["id"] for item in records]
        self.assertEqual(len(ids), len(set(ids)), "Duplicate example IDs in fixture")

        for label in EXPECTED_CLASSES:
            self.assertGreaterEqual(
                counts_by_class[label],
                50,
                f"Expected at least 50 hand-labeled examples for {label}",
            )

        correct_by_class: Counter[str] = Counter()
        mismatches: list[str] = []
        for item in records:
            expected = item["expected_language"]
            predicted = detect_language(item["text"])
            if predicted == expected:
                correct_by_class[expected] += 1
            else:
                mismatches.append(
                    f"{item['id']} ({item['subcase']}): expected={expected}, got={predicted} | {item['text']}"
                )

        total = len(records)
        total_correct = sum(correct_by_class.values())
        overall_accuracy = total_correct / total

        for label in EXPECTED_CLASSES:
            class_accuracy = correct_by_class[label] / counts_by_class[label]
            self.assertGreaterEqual(
                class_accuracy,
                0.94,
                f"Class {label} accuracy {class_accuracy:.2%} below 94%; mismatches:\n"
                + "\n".join(mismatches),
            )

        self.assertGreaterEqual(
            overall_accuracy,
            0.96,
            f"Overall accuracy {overall_accuracy:.2%} below 96%; mismatches:\n"
            + "\n".join(mismatches),
        )


if __name__ == "__main__":
    unittest.main()
