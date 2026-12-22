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
