"""Review text cleaning utilities for Russian, Kazakh, and mixed-language reviews."""

from __future__ import annotations

import html
import re
import unicodedata

# Emoji policy (#34):
# Keep sentiment-bearing emojis as-is instead of stripping them or converting them
# to English CLDR names (e.g., ":fire:").
# Why:
# 1. Short restaurant reviews often express polarity through emojis ("Сервис 👎", "Тағам 🔥").
# 2. Translating emojis into English tokens pollutes Russian/Kazakh/mixed texts and
#    interferes with downstream language identification (#35) and XLM-R tokenization.
# 3. To avoid token bloat, we strip variation selectors (\ufe0e/\ufe0f) and collapse
#    consecutive identical emojis ("🔥🔥🔥" -> "🔥", "👍🏽 👍🏽" -> "👍🏽").

_ZERO_WIDTH_SPACE_RE = re.compile(r"[\u200b\u200c\u2060]")
_INVISIBLE_STRIP_RE = re.compile(r"[\ufeff\xad\ufe0e\ufe0f]")
_BLOCK_HTML_TAG_RE = re.compile(
    r"</?(?:br|p|div|li|ul|ol|tr|td|th|h[1-6]|blockquote|section|article|header|footer)\b[^>]*>",
    re.IGNORECASE,
)
_HTML_COMMENT_RE = re.compile(r"<!--.*?-->", re.DOTALL)
_INLINE_HTML_TAG_RE = re.compile(r"</?[a-zA-Z][a-zA-Z0-9-]*(?:\s+[^>]*)?/?>")
_URL_RE = re.compile(
    r"(?:(?:https?|ftp|tg)://|www\.|mailto:)[^\s<>\"'()\[\]{}]+",
    re.IGNORECASE,
)
_ELLIPSIS_RE = re.compile(r"\.{2,}|…+")
_EXCL_QUEST_RUN_RE = re.compile(r"[!?]{2,}")
_REPEATED_PUNCT_RE = re.compile(r"([,;:\-—])\1+")
_EMOJI_RUN_RE = re.compile(
    r"([\U0001F300-\U0001FAFF\u2600-\u27BF\u2B50\u2B55][\U0001F3FB-\U0001F3FF]?)(?:\s*\1)+"
)
_WHITESPACE_RE = re.compile(r"\s+")


def _strip_html(text: str) -> str:
    """Decode HTML entities and strip comments and tags without gluing block-separated words."""
    decoded = html.unescape(text)
    without_comments = _HTML_COMMENT_RE.sub(" ", decoded)
    with_block_spaces = _BLOCK_HTML_TAG_RE.sub(" ", without_comments)
    return _INLINE_HTML_TAG_RE.sub("", with_block_spaces)


def _collapse_exclamation_question(match: re.Match[str]) -> str:
    """Normalize repeated exclamation/question sequences while preserving mixed '?!/!?'."""
    run = match.group(0)
    if "!" in run and "?" in run:
        return "!?"
    return run[0]


def _normalize_punctuation(text: str) -> str:
    """Collapse repeated punctuation marks without altering single marks or censored '***'."""
    text = _ELLIPSIS_RE.sub("...", text)
    text = _EXCL_QUEST_RUN_RE.sub(_collapse_exclamation_question, text)
    return _REPEATED_PUNCT_RE.sub(r"\1", text)


def _deduplicate_emojis(text: str) -> str:
    """Collapse runs of identical emojis (including optional skin-tone modifiers)."""
    return _EMOJI_RUN_RE.sub(r"\1", text)


def clean_review_text(text: str | None) -> str:
    """Clean raw review text for Russian, Kazakh, and mixed-language analysis.

    Operations applied in order:
    1. Unicode NFC normalization (preserves Russian and Kazakh Cyrillic letters).
    2. Removal of invisible zero-width formatting characters and variation selectors.
    3. HTML entity decoding and HTML tag removal.
    4. URL / link removal.
    5. Repeated punctuation normalization and consecutive identical emoji deduplication.
    6. Collapsing whitespace runs (tabs, newlines, non-breaking spaces) to single spaces.
    """
    if not text:
        return ""

    cleaned = unicodedata.normalize("NFC", text)
    cleaned = _ZERO_WIDTH_SPACE_RE.sub(" ", cleaned)
    cleaned = _INVISIBLE_STRIP_RE.sub("", cleaned)
    cleaned = _strip_html(cleaned)
    cleaned = _URL_RE.sub(" ", cleaned)
    cleaned = _normalize_punctuation(cleaned)
    cleaned = _deduplicate_emojis(cleaned)
    return _WHITESPACE_RE.sub(" ", cleaned).strip()
