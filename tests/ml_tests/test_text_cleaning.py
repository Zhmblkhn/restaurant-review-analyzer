"""Unit tests for review text cleaning (#34)."""

from __future__ import annotations

import sys
import unittest
from pathlib import Path

ML_SERVICE_DIR = Path(__file__).resolve().parents[2] / "src" / "ml-service"
if str(ML_SERVICE_DIR) not in sys.path:
    sys.path.insert(0, str(ML_SERVICE_DIR))

from app.preprocessing import clean_review_text  # noqa: E402


class CleanReviewTextTests(unittest.TestCase):
    def test_handles_empty_none_and_whitespace(self) -> None:
        self.assertEqual(clean_review_text(None), "")
        self.assertEqual(clean_review_text(""), "")
        self.assertEqual(clean_review_text("   \t\n\xa0  "), "")

    def test_collapses_extra_whitespace_and_invisible_chars(self) -> None:
        raw = "\ufeff  Очень\t\tвкусный\n\nбеш\xadбармак\xa0и\u200bчай   "
        self.assertEqual(clean_review_text(raw), "Очень вкусный бешбармак и чай")

    def test_removes_urls_without_touching_brand_names(self) -> None:
        raw = (
            "Нашли через 2GIS https://2gis.kz/astana/firm/123 "
            "меню на www.cafe-astana.kz/menu и почта mailto:info@cafe.kz"
        )
        self.assertEqual(
            clean_review_text(raw),
            "Нашли через 2GIS меню на и почта",
        )

    def test_removes_bare_links_and_preserves_trailing_punctuation(self) -> None:
        self.assertEqual(
            clean_review_text("Меню на https://cafe.kz/menu. Еда супер!"),
            "Меню на. Еда супер!",
        )
        self.assertEqual(
            clean_review_text("Ссылка: https://cafe.kz/menu."),
            "Ссылка:.",
        )
        self.assertEqual(
            clean_review_text("Смотрите cafe.kz/menu и 2gis.kz/astana, ждали 5 мин.ждали"),
            "Смотрите и, ждали 5 мин.ждали",
        )

    def test_cleans_html_tags_entities_and_keeps_comparisons(self) -> None:
        raw = (
            '<p class="review">Тағам &amp; сервис<br/><b>Өте&nbsp;дәмді</b></p>'
            '<!-- internal note --> &lt;i&gt;супер&lt;/i&gt; <a href="https://cafe.kz">меню</a>'
        )
        self.assertEqual(
            clean_review_text(raw),
            "Тағам & сервис Өте дәмді супер меню",
        )

        math_text = "Ожидание < 10 минут, средний чек > 3500 тг"
        self.assertEqual(clean_review_text(math_text), math_text)
        self.assertEqual(clean_review_text("a<b и c>d"), "a<b и c>d")
        self.assertEqual(clean_review_text("a<b and c>d"), "a<b and c>d")

    def test_normalizes_repeated_punctuation_and_keeps_censored_stars(self) -> None:
        self.assertEqual(clean_review_text("Очень вкусно!!!!"), "Очень вкусно!")
        self.assertEqual(clean_review_text("Почему так долго????"), "Почему так долго?")
        self.assertEqual(clean_review_text("Сервис ужасный?!?!?!"), "Сервис ужасный!?")
        self.assertEqual(
            clean_review_text("Ждали долго...... но не зря……,,, бағасы--ок"),
            "Ждали долго... но не зря..., бағасы-ок",
        )
        self.assertEqual(clean_review_text("Просто п***ц сервис"), "Просто п***ц сервис")

    def test_keeps_and_deduplicates_emojis(self) -> None:
        self.assertEqual(clean_review_text("Тағам 🔥🔥🔥👍"), "Тағам 🔥👍")
        self.assertEqual(clean_review_text("Отлично ❤️❤️❤️"), "Отлично ❤")
        self.assertEqual(clean_review_text("Сервис 👍🏻 👍🏻"), "Сервис 👍🏻")

    def test_preserves_russian_kazakh_and_mixed_reviews(self) -> None:
        kazakh_letters = "Әә Ғғ Ққ Ңң Өө Ұұ Үү Һһ Іі"
        self.assertEqual(clean_review_text(kazakh_letters), kazakh_letters)

        nfd_text = "Еда\u0020дә\u0438\u0306мді"  # decomposed 'й'
        self.assertEqual(clean_review_text(nfd_text), "Еда дәймді")

        mixed = (
            "  Бәрі күшті 👍👍, но официантты 25 мин күттік... "
            "<br> Подробнее: https://example.com/r/1  "
        )
        self.assertEqual(
            clean_review_text(mixed),
            "Бәрі күшті 👍, но официантты 25 мин күттік... Подробнее:",
        )


if __name__ == "__main__":
    unittest.main()
