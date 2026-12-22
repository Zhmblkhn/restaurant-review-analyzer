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
_HTML_ATTR_PATTERN = (
    r"""(?:\s+(?:[a-zA-Z_:][a-zA-Z0-9_.:-]*\s*=\s*(?:"[^"]*"|'[^']*'|[^\s"'=<>`]+)|hidden|nowrap))*\s*"""
)
_BLOCK_HTML_NAMES = (
    r"(?:br|hr|p|div|li|ul|ol|tr|td|th|table|thead|tbody|h[1-6]|"
    r"blockquote|section|article|header|footer|pre)"
)
_INLINE_HTML_NAMES = (
    r"(?:a|abbr|b|bdi|bdo|big|cite|code|data|del|dfn|em|font|i|img|ins|kbd|label|"
    r"mark|q|s|samp|small|span|strike|strong|sub|sup|time|tt|u|var|wbr)"
)
_BLOCK_HTML_TAG_RE = re.compile(
    rf"<(?:{_BLOCK_HTML_NAMES}{_HTML_ATTR_PATTERN}/?|/{_BLOCK_HTML_NAMES}\s*)>",
    re.IGNORECASE,
)
_HTML_COMMENT_RE = re.compile(r"<!--.*?-->", re.DOTALL)
_INLINE_HTML_TAG_RE = re.compile(
    rf"<(?:{_INLINE_HTML_NAMES}{_HTML_ATTR_PATTERN}/?|/{_INLINE_HTML_NAMES}\s*)>",
    re.IGNORECASE,
)
_KNOWN_TLDS = (
    r"(?:kz|ru|com|net|org|io|me|app|info|biz|co|uz|kg|by|ua|su|tv|online|site|store|rest|cafe)"
)
_SCHEMED_URL_PATTERN = r"(?:(?:https?|ftp|tg)://|www\.|mailto:)[^\s<>\"'()\[\]{}]+"
_BARE_URL_PATTERN = (
    rf"(?<![@\w.-])(?:[a-zA-Z0-9](?:[a-zA-Z0-9-]{{0,61}}[a-zA-Z0-9])?\.)+{_KNOWN_TLDS}"
    r"(?=$|[\s<>\"'()\[\]{}.,!?;:/])"
    r"(?:/[^\s<>\"'()\[\]{}]*|[.,!?;:]+)?"
)
_URL_RE = re.compile(
    rf"(?P<lead>[ \t]*)(?P<url>{_SCHEMED_URL_PATTERN}|{_BARE_URL_PATTERN})",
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


def _replace_url(match: re.Match[str]) -> str:
    """Strip matched URL while keeping any trailing sentence punctuation intact."""
    lead = match.group("lead")
    raw_url = match.group("url")
    trimmed_url = raw_url.rstrip(".,!?;:")
    if not trimmed_url:
        return match.group(0)
    trailing_punct = raw_url[len(trimmed_url) :]
    if trailing_punct:
        return trailing_punct
    return " " if lead else ""


def _strip_urls(text: str) -> str:
    """Remove schemed and bare domain links without swallowing trailing sentence punctuation."""
    return _URL_RE.sub(_replace_url, text)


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
    cleaned = _strip_urls(cleaned)
    cleaned = _normalize_punctuation(cleaned)
    cleaned = _deduplicate_emojis(cleaned)
    return _WHITESPACE_RE.sub(" ", cleaned).strip()
