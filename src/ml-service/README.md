# ReviewLens ML Service

Python preprocessing and NLP inference service for Russian, Kazakh, and mixed-language restaurant reviews.

## Requirements

- Python 3.11+

## Run Tests

From the repository root:

```bash
python -m unittest discover -s tests/ml_tests -v
```

Or with `pytest` from `src/ml-service`:

```bash
pip install -e ".[dev]"
pytest
```

## Text Cleaning Rules (`#34`)

Implemented in `app/preprocessing/text_cleaner.py` (`clean_review_text`):

1. **Unicode & invisible chars:** normalizes text to `NFC`, converts zero-width space separators to spaces, and strips BOM, soft hyphens, and variation selectors.
2. **HTML:** decodes HTML entities (`&amp;`, `&nbsp;`, etc.), removes HTML comments and known HTML tags while preserving spaces across block tags (`<br>`, `<p>`, `<div>`, `<li>`), and leaves numeric/angle-bracket expressions like `< 10`, `> 3500`, or `a<b и c>d` untouched.
3. **Links:** removes `http://`, `https://`, `ftp://`, `tg://`, `www.`, `mailto:`, and bare domain links (`cafe.kz/menu`, `2gis.kz/astana`) without swallowing trailing sentence punctuation or plain brand mentions such as `2GIS`.
4. **Punctuation:** normalizes `..+` and `…` to `...`, collapses repeated `!` / `?` runs (`!!!` → `!`, `???` → `?`, `!?!?` → `!?`), and collapses repeated `,`, `;`, `:`, `-`, `—` while leaving censored `***` unchanged.
5. **Emoji policy:** keeps sentiment-bearing emojis (instead of stripping or converting them to English CLDR names, which would add English tokens before `#35` language detection) and collapses consecutive identical emojis (`🔥🔥🔥` → `🔥`).
6. **Whitespace & scripts:** collapses runs of spaces, tabs, newlines, and non-breaking spaces to single spaces while preserving Russian, Kazakh (`ә, ғ, қ, ң, ө, ұ, ү, һ, і`), and mixed text.

## Language Detection (`#35`)

Implemented in `app/preprocessing/language_detector.py` (`detect_language` and `detect_language_details`), aligned with Section 5 of [`docs/annotation-guide.md`](../../docs/annotation-guide.md) and Savelyev (2026).

### Output classes
Each review is mapped to one of `ru`, `kk`, `mixed_ru_kk`, or `uncertain` (plus `kk_no_diacritics: bool` in `LanguageDetectionResult`):

1. **Pre-cleaning & clause segmentation:** cleans raw text via `clean_review_text` (`#34`) and segments into clauses on sentence/clause punctuation (`. ! ? ; , —`) and adversative switch conjunctions (`но`, `зато`, `хотя`, `однако`, `бірақ`, `бирак`, `алайда`, `дегенмен`).
2. **Token-level evidence:**
   - **`kk` markers:** Kazakh-specific Cyrillic letters (`ә, ғ, қ, ң, ө, ұ, ү, һ, і`), standard plain-script Kazakh words (*таза, лас, даяшы, керемет, екен, емес...*), Russian-keyboard diacritic-dropped Kazakh vocabulary (*тамагы, оте, дамди, бирак, куттик, багасы...* — also sets `kk_no_diacritics=True`), borrowed hospitality stems inflected with unambiguous Kazakh suffixes (*официантты, пиццасы, чекте, доставкасы, менюден*), Kazakh plural/participial/verbal suffixes (*-лар/-лер, -атын/-йтын, -маған/-меген, -майды/-мейді, -мыз/-міз*), and Kazakh Latin tokens (*tamagy, ote, damdi, qyzmet...*).
   - **`neutral` shared hospitality vocabulary:** uninflected venue/service nouns (*кафе, ресторан, меню, интерьер, официант, чек, заказ, доставка*), international and Kazakh dish names (*пицца, суши, бургер, бешбармак, баурсаки, лагман, казы, куырдак, сорпа*), city/platform names (*Астана, Алматы, 2GIS, Kaspi, Wolt*), and short cognates (*ок, супер, норм, класс*). Formulaic courtesy tokens (*рахмет, салем*) do not trigger code-switching inside Russian sentences.
   - **`ru` markers:** Cyrillic words not belonging to `kk` or `neutral` (excluding Russian homograph loanwords such as *эклер, бройлер, аллерген, макчикен*).
   - **`foreign_latin`:** non-Kazakh, non-brand Latin words (English, Turkish, German, French, etc.).
3. **Loanword vs. code-switching decision rule:**
   - **`uncertain`:** zero `ru` and zero `kk` tokens (empty, emoji/number/URL-only, non-Cyrillic scripts, or 1–2 word shared cognates like *"Супер!"*, *"Ок"*, *"Пицца 🔥"*), or texts dominated by foreign Latin tokens (*"Great food and cozy place!"*).
   - **`ru` / `kk`:** only one language's tokens are present, or an isolated single borrowed token appears inside a sentence dominated by the other language (*"Бешбармак отличный, рахмет!"* → `ru`; *"Официантты 20 минут күттік, чекте қате болды."* → `kk`).
   - **`mixed_ru_kk`:** both Russian and Kazakh contribute clause-level switches (at least one pure `ru` clause and one pure `kk` clause) or multi-word phrase switches (`ru_tokens >= 2`, `kk_tokens >= 2`, minority share ≥ 20%).

### Development-Set Evaluation (200 Hand-Labeled Examples)

> **This is a development set, not a held-out result.** The rules and these 200 examples were written together, so 100% is expected and only shows that the detector follows the annotation guide. Accuracy on unseen reviews will be reported separately on the gold set (`#39`, `#40`) once it is annotated, including reviews that mix in English (e.g. *"Плов норм, but expensive"* → `uncertain`).

Evaluated in `tests/ml_tests/test_language_detection.py` against `tests/ml_tests/fixtures/language_detection_eval.jsonl` (**50 hand-labeled examples per class**, 200 total, covering standard RU, RU with Kazakh dish/courtesy loans, standard KK, KK with Russian hospitality loanwords, diacritic-free KK, Latin KK, inter/intra-sentential `mixed_ru_kk`, emoji/number-only, shared short cognates, and EN/TR/DE/FR/ZH/AR reviews):

| Class | Support | Precision | Recall | F1 |
|---|---:|---:|---:|---:|
| `ru` | 50 | 100.0% | 100.0% | 100.0% |
| `kk` | 50 | 100.0% | 100.0% | 100.0% |
| `mixed_ru_kk` | 50 | 100.0% | 100.0% | 100.0% |
| `uncertain` | 50 | 100.0% | 100.0% | 100.0% |
| **Total / Macro** | **200** | **100.0%** | **100.0%** | **100.0%** |
