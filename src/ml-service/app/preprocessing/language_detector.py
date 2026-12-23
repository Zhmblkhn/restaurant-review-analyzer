"""Language detection for Russian, Kazakh, and code-switched reviews (#35).

Assigns each review to one of the four ReviewLens language strata:
- ``ru``: Russian (including single integrated Kazakh culinary nouns or courtesy tokens).
- ``kk``: Kazakh (standard Cyrillic, diacritic-free Cyrillic typed on a Russian keyboard,
  or Kazakh Latin script, including single integrated Russian hospitality loanwords).
- ``mixed_ru_kk``: Intra-review Russian-Kazakh code-switching at clause or multi-word
  phrase level, following the loanword-vs-switch boundary in ``docs/annotation-guide.md``
  (Savelyev, 2026).
- ``uncertain``: Emoji/number/punctuation-only text, third languages (e.g., English,
  Turkish, German), or 1-2 word shared cognates ambiguous between RU and KK.
"""

from __future__ import annotations

import re
from dataclasses import dataclass
from typing import Literal

from .text_cleaner import clean_review_text

LanguageLabel = Literal["ru", "kk", "mixed_ru_kk", "uncertain"]

_WORD_RE = re.compile(r"[A-Za-zА-Яа-яЁёӘәҒғҚқҢңӨөҰұҮүҺһІіÇçĞğİıÖöŞşÜüÄäẞßÉéÈèÊêÀàÙùÇç]+")
_CYRILLIC_CHAR_RE = re.compile(r"[А-Яа-яЁёӘәҒғҚқҢңӨөҰұҮүҺһІі]")
_LATIN_CHAR_RE = re.compile(r"[A-Za-zÇçĞğİıÖöŞşÜüÄäẞßÉéÈèÊêÀàÙù]")
_KK_SPECIFIC_CHAR_RE = re.compile(r"[әғқңөұүһі]", re.IGNORECASE)

# Split into clauses on sentence/clause punctuation or before adversative switch conjunctions.
_CLAUSE_SPLIT_RE = re.compile(
    r"[.!?;,\n—]+|\s+(?=(?:но|зато|хотя|однако|бірақ|бирак|алайда|дегенмен)\b)",
    re.IGNORECASE,
)

# Borrowed hospitality stems inflected with unambiguous Kazakh suffixes
# (carefully excludes Russian homographs such as "официантка", "залы", "рестораны", "столы").
_BORROWED_STEM_KK_SUFFIX_RE = re.compile(
    r"^(?:"
    r"официант(?:ты|тан|тар|тары|тарга)|"
    r"администратор(?:ды|дан|лар|лары)|"
    r"менеджер(?:ди|ден|лер|лери)|"
    r"кассир(?:ди|ден|лер)|"
    r"курьер(?:ди|ден|лер)|"
    r"чек(?:те|тен|ти|тер)|"
    r"пицца(?:сы|ны|дан|лар|лары)|"
    r"порция(?:сы|ны|дан|лар|лары)|"
    r"доставка(?:сы|ны|дан)|"
    r"меню(?:си|ди|ден|де|ге)|"
    r"интерьер(?:и|де|ден|ге)|"
    r"атмосфера(?:сы|да|дан)|"
    r"музыка(?:сы|ны|дан)|"
    r"сервис(?:и|те|тен|ке)|"
    r"персонал(?:ы|ды|дан)|"
    r"касса(?:да|дан|сы)|"
    r"зал(?:да|дан)|"
    r"заказ(?:ды|дан|дар|бен)|"
    r"кухня(?:сы|да|дан)|"
    r"кофе(?:си|ни|ден)|"
    r"кафе(?:си|де|ден|ге)|"
    r"ресторан(?:да|нан)|"
    r"стол(?:да|дар|дары|ды)|"
    r"суши(?:ди|ден|ы)|"
    r"бургер(?:ди|ден|и|лер)"
    r")$",
    re.IGNORECASE,
)

# Unambiguous Kazakh morphological endings that do not collide with Russian words.
_RU_HOMOGRAPH_EXCEPTIONS: frozenset[str] = frozenset(
    {
        "доллар",
        "триллер",
        "бестселлер",
        "дилер",
        "кулер",
        "эклер",
        "бройлер",
        "бойлер",
        "спойлер",
        "трейлер",
        "контроллер",
        "киллер",
        "филлер",
        "роллер",
        "манекен",
        "рентген",
        "коллаген",
        "аллерген",
        "абориген",
        "канцероген",
        "патоген",
        "макчикен",
        "хейнекен",
    }
)
_KK_MORPH_SUFFIX_RE = re.compile(
    r"^[а-яё]{3,}(?:"
    r"лар|лер|лары|лери|дары|дери|тары|тери|ларга|лерге|ларда|лерде|лардан|лерден|"
    r"атын|етин|йтын|йтин|ген|кен|"
    r"маган|меген|баган|беген|паган|пеген|"
    r"майды|мейди|байды|бейди|пайды|пейди|"
    r"маймыз|меймиз|баймыз|беймиз|паймыз|пеймиз|"
    r"мыз|миз|быз|биз|ныздар|низдер"
    r")$",
    re.IGNORECASE,
)
_KK_FRONT_SUFFIX_MISSING_I_RE = re.compile(
    r"(?:лери|дери|тери|лерге|лерде|лерден|етин|йтин|меген|беген|пеген|мейди|бейди|пейди|миз|биз|низдер)$",
    re.IGNORECASE,
)

# Shared hospitality nouns, dish names, units, cities, and short cognates that can appear
# uninflected in both Russian and Kazakh without signaling code-switching on their own.
_NEUTRAL_CYRILLIC_TOKENS: frozenset[str] = frozenset(
    {
        # Short shared cognates / interjections
        "ок",
        "окей",
        "супер",
        "класс",
        "норм",
        "топ",
        "вау",
        "браво",
        "плюс",
        "минус",
        # Venue & hospitality nouns borrowed across RU and KK
        "кафе",
        "ресторан",
        "бар",
        "паб",
        "кофейня",
        "пиццерия",
        "фастфуд",
        "зал",
        "меню",
        "интерьер",
        "атмосфера",
        "музыка",
        "сервис",
        "персонал",
        "официант",
        "администратор",
        "админ",
        "менеджер",
        "кассир",
        "курьер",
        "повар",
        "шеф",
        "бариста",
        "хостес",
        "чек",
        "касса",
        "заказ",
        "доставка",
        "порция",
        "акция",
        "бонус",
        "туалет",
        "терраса",
        "веранда",
        "парковка",
        "локация",
        "филиал",
        "кондиционер",
        "гардероб",
        "караоке",
        "кальян",
        "кабинка",
        "вип",
        "комбо",
        "сет",
        # Dishes & drinks (international + Kazakh dishes commonly named in Russian reviews)
        "пицца",
        "бургер",
        "чизбургер",
        "суши",
        "ролл",
        "роллы",
        "филадельфия",
        "калифорния",
        "паста",
        "карбонара",
        "болоньезе",
        "стейк",
        "рибай",
        "салат",
        "цезарь",
        "суп",
        "рамен",
        "том",
        "ям",
        "фо",
        "бо",
        "кофе",
        "капучино",
        "латте",
        "американо",
        "эспрессо",
        "раф",
        "матча",
        "чай",
        "шай",
        "лимонад",
        "мохито",
        "кола",
        "пепси",
        "фанта",
        "спрайт",
        "сок",
        "морс",
        "компот",
        "десерт",
        "торт",
        "чизкейк",
        "тирамису",
        "круассан",
        "вафли",
        "мороженое",
        "шаурма",
        "донер",
        "кебаб",
        "плов",
        "лагман",
        "манты",
        "самса",
        "шашлык",
        "люля",
        "бешбармак",
        "беш",
        "баурсак",
        "баурсаки",
        "бауырсак",
        "казы",
        "куырдак",
        "сорпа",
        "шубат",
        "кумыс",
        "кымыз",
        "айран",
        "коже",
        "чебурек",
        "чебуреки",
        "пельмени",
        "вареники",
        "блины",
        "борщ",
        "солянка",
        "окрошка",
        "фри",
        "наггетсы",
        "соус",
        "кетчуп",
        # Units, platforms, and Kazakhstan city names
        "мин",
        "минут",
        "сек",
        "секунд",
        "тг",
        "тенге",
        "кзт",
        "км",
        "кг",
        "гр",
        "мл",
        "шт",
        "астана",
        "алматы",
        "шымкент",
        "караганда",
        "актобе",
        "атырау",
        "актау",
        "павлодар",
        "семей",
        "тараз",
        "костанай",
        "уральск",
        "петропавловск",
        "кокшетау",
        "талдыкорган",
        "туркестан",
        "кызылорда",
        "каспи",
        "каспий",
        "яндекс",
        "гугл",
        "инстаграм",
        "тикток",
        "гис",
    }
)

# Formulaic Kazakh courtesy words commonly dropped into otherwise pure Russian reviews.
_COURTESY_KK_TOKENS: frozenset[str] = frozenset({"рахмет", "рахмеет", "салем"})

# Valid standard-orthography Kazakh words that naturally contain none of [әғқңөұүһі].
_KK_NATIVE_PLAIN_WORDS: frozenset[str] = frozenset(
    {
        "таза",
        "лас",
        "арзан",
        "баяу",
        "тез",
        "даяшы",
        "даяшылар",
        "даяшысы",
        "орташа",
        "нашар",
        "керемет",
        "тамаша",
        "екен",
        "емес",
        "болды",
        "болмады",
        "болады",
        "болып",
        "жатыр",
        "отыр",
        "отырмыз",
        "мейрамхана",
        "мейрамханасы",
        "асхана",
        "асханасы",
        "сорпасы",
        "шайы",
        "тапсырыс",
        "тапсырысты",
        "алды",
        "шатастырды",
        "шатастырып",
        "дайындады",
        "дайындалды",
        "ауыстырды",
        "ауыстырып",
        "орын",
        "орындар",
        "орындары",
        "ыдыс",
        "ыдысы",
        "ыдыстары",
        "кезек",
        "кезекте",
        "сапа",
        "сапасы",
        "сапалы",
        "достар",
        "отбасы",
        "отбасымызбен",
        "сыпайы",
        "жайлы",
        "жылы",
        "тар",
        "тойымды",
        "ащы",
        "мен",
        "бен",
        "пен",
        "мына",
        "осы",
        "анау",
        "сонда",
        "онда",
        "солай",
        "олай",
        "неге",
        "неше",
        "ал",
        "де",
        "да",
        "ма",
        "ме",
        "ба",
        "бе",
        "па",
        "пе",
        "керек",
        "шаш",
        "алмаймыз",
        "тым",
        "орны",
        "наны",
        "бала",
        "сол",
        "ол",
        "тек",
    }
)

# Kazakh words typed on a Russian keyboard layout where mandatory Kazakh letters [әғқңөұүһі]
# were replaced by Russian equivalents (а/э, г, к, н, о, у, х, и/ы).
_KK_MISSING_DIACRITIC_WORDS: frozenset[str] = frozenset(
    {
        "тамак",
        "тамагы",
        "тамактары",
        "тагам",
        "тагамы",
        "тагамдары",
        "оте",
        "дамди",
        "дамсиз",
        "кызмет",
        "кызмети",
        "кызметкер",
        "кызметкерлери",
        "корсету",
        "корсетуи",
        "корсетти",
        "бирак",
        "алайда",
        "дегенмен",
        "жане",
        "ойткени",
        "себеби",
        "сондыктан",
        "арине",
        "мулдем",
        "мулде",
        "бага",
        "багасы",
        "багалары",
        "кымбат",
        "кымбаттау",
        "колжетимди",
        "женилдик",
        "куттик",
        "кутти",
        "кутип",
        "кушти",
        "бари",
        "барлык",
        "барлыгы",
        "унады",
        "унамады",
        "унайды",
        "унамайды",
        "устел",
        "устели",
        "устелдер",
        "устелдери",
        "даретхана",
        "даретханасы",
        "тазалык",
        "сакталмаган",
        "кир",
        "адеми",
        "капырык",
        "шики",
        "тузды",
        "татти",
        "дореки",
        "мейиримди",
        "укыпты",
        "жогары",
        "томен",
        "жеткизу",
        "жеткизуи",
        "узак",
        "иши",
        "ишинде",
        "келемиз",
        "келмеймиз",
        "бармаймыз",
        "барамыз",
        "бардык",
        "келди",
        "келдик",
        "берди",
        "бердик",
        "алдык",
        "жедик",
        "иштик",
        "кеттик",
        "кетти",
        "кордик",
        "акелди",
        "акелмеди",
        "акелип",
        "шыкты",
        "шыгады",
        "айтты",
        "сурады",
        "шакырдык",
        "тапсырдык",
        "отырдык",
        "калдык",
        "кешикти",
        "умытып",
        "сиз",
        "сизге",
        "сиздер",
        "сиздерге",
        "сиздин",
        "биз",
        "бизге",
        "бизди",
        "биздин",
        "маган",
        "саган",
        "оган",
        "олардын",
        "озим",
        "ози",
        "ушин",
        "аркылы",
        "бойынша",
        "дейин",
        "шейин",
        "кейин",
        "бурын",
        "бугин",
        "кеше",
        "ертен",
        "казир",
        "тагы",
        "аркашан",
        "ештене",
        "ешкашан",
        "ешкандай",
        "кандай",
        "калай",
        "канша",
        "кашан",
        "кайда",
        "жок",
        "жаксы",
        "жаман",
        "ыстык",
        "суык",
        "жумсак",
        "катты",
        "коп",
        "улкен",
        "кишкентай",
        "мазир",
        "мазири",
        "уакыт",
        "сагат",
        "денгей",
        "денгейде",
        "конил",
        "алгыс",
        "конак",
        "конактар",
        "усынамын",
        "кенес",
        "беремин",
        "миндетти",
        "турде",
        "карсы",
        "ети",
        "сутти",
        "нанды",
        "писпеген",
        "енди",
        "бул",
        "ари",
    }
)

# Brand, menu, and short international Latin words that may appear inside RU/KK reviews
# or stand alone as ambiguous short reviews.
_NEUTRAL_LATIN_TOKENS: frozenset[str] = frozenset(
    {
        "ok",
        "okay",
        "super",
        "wow",
        "top",
        "vip",
        "qr",
        "pos",
        "wifi",
        "wi",
        "fi",
        "bbq",
        "kfc",
        "bk",
        "mcdonalds",
        "starbucks",
        "costa",
        "dodo",
        "bahandi",
        "salam",
        "bro",
        "hardees",
        "wendys",
        "subway",
        "kaspi",
        "wolt",
        "glovo",
        "yandex",
        "google",
        "instagram",
        "insta",
        "tiktok",
        "telegram",
        "whatsapp",
        "gis",
        "menu",
        "combo",
        "set",
        "box",
        "burger",
        "cheeseburger",
        "pizza",
        "sushi",
        "roll",
        "steak",
        "ribeye",
        "medium",
        "rare",
        "well",
        "done",
        "latte",
        "cappuccino",
        "americano",
        "espresso",
        "raf",
        "matcha",
        "mojito",
        "cola",
        "pepsi",
        "fanta",
        "sprite",
        "cafe",
        "lounge",
        "bar",
        "pub",
        "grill",
        "coffee",
        "halal",
        "astana",
        "almaty",
        "shymkent",
    }
)

# Kazakh words in common Latin transliterations (official Qazaq Latin + colloquial).
_KK_LATIN_WORDS: frozenset[str] = frozenset(
    {
        "tamagy",
        "tamağy",
        "tamak",
        "tamaq",
        "tagam",
        "tağam",
        "ote",
        "öte",
        "damdi",
        "dämdi",
        "qyzmet",
        "kyzmet",
        "korsetu",
        "körsetu",
        "jaqsy",
        "zhaksy",
        "jaksy",
        "jaman",
        "zhaman",
        "biraq",
        "birak",
        "bagasy",
        "bağasy",
        "qymbat",
        "kymbat",
        "arzan",
        "tez",
        "baiau",
        "bayau",
        "uzaq",
        "uzak",
        "kuttik",
        "küttik",
        "daiashy",
        "dayashy",
        "sypaiy",
        "sypayy",
        "doreki",
        "döreki",
        "taza",
        "tazalyq",
        "tazalyk",
        "las",
        "ustel",
        "üstel",
        "darethana",
        "därethana",
        "keremet",
        "tamasha",
        "kushti",
        "küşti",
        "bari",
        "bäri",
        "unady",
        "unamady",
        "oryn",
        "kelemiz",
        "sizderge",
        "sizge",
        "rahmet",
        "rakhmet",
        "raqmet",
        "boldy",
        "eken",
        "emes",
        "joq",
        "zhok",
        "jane",
        "zhane",
        "ushin",
        "üshin",
        "jetkizu",
        "zhetkizu",
        "tapsyrys",
        "kezek",
        "ademi",
        "ädemi",
        "jaily",
        "zhaily",
        "ishi",
        "ishinde",
        "sorpa",
        "sorpasy",
        "shai",
        "shaiy",
        "meyramhana",
        "meiramhana",
        "ashana",
        "pizzasy",
        "oficiantty",
    }
)


@dataclass(frozen=True)
class LanguageDetectionResult:
    """Detailed language classification output for a review."""

    language: LanguageLabel
    kk_no_diacritics: bool
    ru_token_count: int
    kk_token_count: int


def _classify_token(token: str) -> tuple[str, bool]:
    """Classify a lowercased alphabetic word token.

    Returns ``(category, is_missing_kk_diacritic)`` where ``category`` is one of:
    ``"kk"``, ``"ru"``, ``"courtesy_kk"``, ``"neutral"``, or ``"foreign_latin"``.
    """
    has_cyr = bool(_CYRILLIC_CHAR_RE.search(token))
    has_lat = bool(_LATIN_CHAR_RE.search(token))

    if has_cyr and not has_lat:
        if _KK_SPECIFIC_CHAR_RE.search(token):
            return ("kk", False)
        if token in _COURTESY_KK_TOKENS:
            return ("courtesy_kk", False)
        if token in _KK_MISSING_DIACRITIC_WORDS:
            return ("kk", True)
        if token in _KK_NATIVE_PLAIN_WORDS:
            return ("kk", False)
        if _BORROWED_STEM_KK_SUFFIX_RE.match(token):
            missing_diacritic = token.endswith(("ти", "ди", "си", "ни", "лери", "ери"))
            return ("kk", missing_diacritic)
        if token not in _RU_HOMOGRAPH_EXCEPTIONS and _KK_MORPH_SUFFIX_RE.match(token):
            missing_diacritic = bool(_KK_FRONT_SUFFIX_MISSING_I_RE.search(token))
            return ("kk", missing_diacritic)
        if token in _NEUTRAL_CYRILLIC_TOKENS:
            return ("neutral", False)
        # Single-letter Cyrillic tokens: 'и', 'в', 'с', 'к', 'у', 'о', 'а' are Russian function words;
        # other isolated 1-letter Cyrillic initials are treated as neutral.
        if len(token) == 1 and token not in {"и", "в", "с", "к", "у", "о", "а"}:
            return ("neutral", False)
        return ("ru", False)

    if has_lat and not has_cyr:
        if token in _KK_LATIN_WORDS:
            return ("kk", False)
        if token in _NEUTRAL_LATIN_TOKENS or len(token) == 1:
            return ("neutral", False)
        return ("foreign_latin", False)

    # Mixed-script token (e.g. accidental Latin/Cyrillic homoglyph inside one word)
    if _KK_SPECIFIC_CHAR_RE.search(token):
        return ("kk", False)
    return ("neutral", False)


def detect_language_details(text: str | None) -> LanguageDetectionResult:
    """Detect the ReviewLens language group and diacritic status for a raw or cleaned review."""
    cleaned = clean_review_text(text)
    if not cleaned:
        return LanguageDetectionResult("uncertain", False, 0, 0)

    clauses = [segment.strip() for segment in _CLAUSE_SPLIT_RE.split(cleaned) if segment.strip()]
    if not clauses:
        return LanguageDetectionResult("uncertain", False, 0, 0)

    total_ru = 0
    total_kk = 0
    total_courtesy_kk = 0
    total_foreign_latin = 0
    missing_diacritic_tokens = 0
    has_ru_clause = False
    has_kk_clause = False

    for clause in clauses:
        tokens = [match.group(0).lower() for match in _WORD_RE.finditer(clause)]
        if not tokens:
            continue

        clause_ru = 0
        clause_kk = 0
        for tok in tokens:
            category, missing_diacritic = _classify_token(tok)
            if category == "ru":
                clause_ru += 1
                total_ru += 1
            elif category == "kk":
                clause_kk += 1
                total_kk += 1
                if missing_diacritic:
                    missing_diacritic_tokens += 1
            elif category == "courtesy_kk":
                total_courtesy_kk += 1
            elif category == "foreign_latin":
                total_foreign_latin += 1

        # A monolingual clause contains >= 1 language-specific token and zero tokens
        # from the other language (neutral dish/brand tokens and courtesy words do not count).
        if clause_ru >= 1 and clause_kk == 0:
            has_ru_clause = True
        elif clause_kk >= 1 and clause_ru == 0:
            has_kk_clause = True

    # Courtesy tokens ("рахмет", "салем") count toward Kazakh only when no Russian grammar
    # is present alongside other Kazakh words; alone or inside Russian reviews they do not switch.
    if total_ru == 0 and total_kk >= 1 and total_courtesy_kk >= 1:
        total_kk += total_courtesy_kk

    # Foreign-language reviews (e.g., English, Turkish, German) -> uncertain.
    if total_foreign_latin >= 2 and total_foreign_latin > (total_ru + total_kk):
        return LanguageDetectionResult("uncertain", False, total_ru, total_kk)

    # Single Latin Kazakh overlap word (e.g. "rahmet" or "taza" in Turkish) without Cyrillic context.
    if (
        not _CYRILLIC_CHAR_RE.search(cleaned)
        and total_kk == 1
        and (total_foreign_latin >= 1 or len(_WORD_RE.findall(cleaned)) == 1)
    ):
        return LanguageDetectionResult("uncertain", False, total_ru, total_kk)

    if total_ru == 0 and total_kk == 0:
        return LanguageDetectionResult("uncertain", False, 0, 0)

    kk_no_diacritics = missing_diacritic_tokens >= 1

    if total_ru > 0 and total_kk == 0:
        return LanguageDetectionResult("ru", False, total_ru, 0)

    if total_kk > 0 and total_ru == 0:
        return LanguageDetectionResult("kk", kk_no_diacritics, 0, total_kk)

    # Both Russian and Kazakh tokens are present: apply the loanword-vs-switch boundary.
    total_lang_tokens = total_ru + total_kk
    minority_share = min(total_ru, total_kk) / total_lang_tokens

    is_clause_switch = bool(has_ru_clause and has_kk_clause)
    is_phrase_switch = total_ru >= 2 and total_kk >= 2 and minority_share >= 0.20
    is_balanced_short_switch = total_ru == 1 and total_kk == 1 and len(clauses) >= 2

    if is_clause_switch or is_phrase_switch or is_balanced_short_switch:
        return LanguageDetectionResult("mixed_ru_kk", kk_no_diacritics, total_ru, total_kk)

    if total_kk > total_ru:
        return LanguageDetectionResult("kk", kk_no_diacritics, total_ru, total_kk)
    return LanguageDetectionResult("ru", False, total_ru, total_kk)


def detect_language(text: str | None) -> LanguageLabel:
    """Return the ReviewLens language group (``ru``, ``kk``, ``mixed_ru_kk``, ``uncertain``)."""
    return detect_language_details(text).language
