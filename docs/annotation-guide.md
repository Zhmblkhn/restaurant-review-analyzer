# Annotation Guide — ReviewLens Gold Set

> Issue `#37` · Milestone `M4. ML` · Schema: [`docs/annotation-schema.json`](annotation-schema.json) · Literature review: [`docs/research/literature-review.md`](research/literature-review.md)

## 1. Purpose and Annotation Unit

This guide defines the rules for human annotation of the ReviewLens gold-standard dataset (`#38`–`#41`). It directly addresses the pre-defense commission request to specify how restaurant reviews are labeled and how Russian, Kazakh, and mixed-language (`mixed_ru_kk`) reviews are handled consistently.

### Unit of annotation
- **One record = one full customer review** (document-level Aspect-Category Sentiment Analysis, following SemEval-2016 Task 5 text-level conventions (Pontiki et al., 2016) and multi-label ABSA framing (Fehle et al., 2023)).
- Each review receives:
  1. A **language stratum** tag: `ru`, `kk`, `mixed_ru_kk`, or `uncertain` (plus the boolean flag `kk_no_diacritics`).
  2. A **polarity assignment across six fixed operational aspects** (`food`, `service`, `price`, `atmosphere`, `cleanliness`, `speed`), where each aspect is labeled `positive`, `neutral`, `negative`, or `null` (*not mentioned / absent*).

### Core principles
1. **Annotate only what is stated or directly implied in the text.** Do not infer unmentioned aspects from the star rating or from general praise. If `rating` metadata exists in the raw export, hide it during labeling whenever possible.
2. **Cleaned text input.** Reviews are cleaned with `clean_review_text` (`#34`) prior to labeling so HTML markup and URLs are removed while casing, punctuation, Kazakh letters (`ә, ғ, қ, ң, ө, ұ, ү, һ, і`), and sentiment-bearing emojis are preserved.
3. **Traceability for branch managers.** Every label must be defensible to a restaurant manager inspecting the underlying review on the dashboard.

---

## 2. The Six Operational Aspects

ReviewLens extends the classic SemEval restaurant category set (Pontiki et al., 2014; Pontiki et al., 2016) with two operational dimensions critical for multi-branch food-service management: `cleanliness` and `speed` (Uysal et al., 2024).

| Aspect | Operational scope | Typical RU cues | Typical KK cues | Excluded (assign elsewhere) |
|---|---|---|---|---|
| `food` | Taste, freshness, temperature of dishes/drinks, ingredients, portion quality, menu variety, food presentation | *вкусно, свежее, холодный суп, пересолено, тесто сырое, вкусный кофе, разнообразное меню* | *тамағы дәмді, сорпасы суық, еті жұмсақ, тұзы көп, шикі, порциясы үлкен, мәзірі бай, шайы керемет* | Dish price (`price`), hair/insect hygiene failure (`cleanliness` + `food`), kitchen wait time (`speed`) |
| `service` | Staff behavior: politeness, friendliness, attentiveness, menu knowledge, order accuracy, conflict handling by waiters/cashiers/hosts | *вежливый официант, нахамили, перепутали заказ, забыли приборы, приветливый персонал, администратор помог* | *қызмет көрсетуі жақсы, даяшы сыпайы, жылы қарсы алды, тапсырысты шатастырды, персонал дөрекі* | How long the food/bill/delivery took (`speed`) |
| `price` | Menu prices, value for money, portion-to-price ratio, discounts/promotions, unexpected surcharges or service fees | *дорого, демократичные цены, за такую цену мало, средний чек, переплата, стоит своих денег, акция* | *бағасы қымбат, бағасы қолжетімді, бағасына сай, арзан, орташа чек, жеңілдік* | Waiter forgetting to bring the bill for 25 minutes (`speed`) |
| `atmosphere` | Interior design, comfort, seating/tables, music/noise level, lighting, room temperature/ventilation, kids' play area, overall coziness | *уютно, красивый интерьер, громкая музыка, душно, неудобные диваны, приятная атмосфера* | *интерьері әдемі, іші жайлы, музыка тым қатты, атмосферасы керемет, іші тар, іші қапырық* | Sticky tables, dirty floor, or smelly restroom (`cleanliness`) |
| `cleanliness` | Hygiene and sanitation of dining room, tables, dishes/cutlery, staff appearance, restrooms, packaging, or foreign objects in food | *чисто, грязный стол, липкое меню, волосы в супе, грязный туалет, посуда со следами помады, таракан* | *таза, тазалық жоқ, үстел лас, ыдысы кір, дәретханасы таза емес, тамақтан шаш шықты* | Worn-out but clean furniture or dim lighting (`atmosphere`) |
| `speed` | Time efficiency: waiting to be seated, waiting for a waiter/menu/bill, kitchen preparation time, queue speed at counter, delivery speed | *быстро подали, ждали заказ 50 минут, долгая доставка, очередь на кассе, счёт несли полчаса* | *тез әкелді, 40 минут күттік, жеткізу баяу, кезек көп, тапсырыс ұзақ дайындалды* | Rude tone while serving (`service`) |

---

## 3. Aspect Boundary Rules (Disambiguation)

### 3.1 `service` vs. `speed`
Empirical studies of restaurant reviews in Kazakhstan show that service-process complaints dominate negative feedback (Uysal et al., 2024), often mixing staff attitude with waiting time. Managers act on these differently (staff training vs. kitchen/shift staffing), so ReviewLens separates them strictly:

- **`service` = *HOW* staff interacted and *WHETHER* they executed accurately** (politeness, rudeness, attentiveness, forgetting an item, mixing up an order, refusing help).
- **`speed` = *HOW LONG* any step took** (waiting for a table, menu, food preparation, bill, counter queue, or courier delivery).

| Review snippet | `service` | `speed` | Why |
|---|---|---|---|
| *"Официант очень вежливый, но пиццу ждали 50 минут."* | `positive` | `negative` | Polite behavior (`service`) vs. slow preparation (`speed`). |
| *"Даяшы тапсырысты шатастырып алды, бірақ тез ауыстырып берді."* | `negative` | `positive` | Order mix-up is accuracy (`service`); fast replacement is `speed`. |
| *"Счёт несли 25 минут."* | `null` | `negative` | Pure duration complaint; no statement about rudeness. |
| *"Официант игнорировал нас и закатывал глаза."* | `negative` | `null` | Attitude/inattention without a waiting-time claim. |
| *"Кассир грубил, а в очереди простояли полчаса."* | `negative` | `negative` | Both rude behavior and long queue are explicitly present. |

### 3.2 `cleanliness` vs. `atmosphere` and `food`
- **Physical dirt, stains, odor, pests, or unwashed tableware** always map to `cleanliness` (even if the reviewer writes *"портит всю атмосферу"* — unless decor, music, or seating comfort is also evaluated).
- **Foreign object or acute hygiene defect in a dish** (e.g., hair, insect, dirty glass, mold): label **both** `cleanliness: negative` and `food: negative`, because both kitchen hygiene and dish quality failed.
- **Culinary defects without a sanitation issue** (e.g., cold soup, overcooked meat, too salty): label **only** `food: negative` (`cleanliness: null`).

### 3.3 `price` vs. `food`
- *"Маленькая порция"* alone → `food: negative`.
- *"За 6000 тенге порция крошечная"* → `price: negative` and `food: negative` (explicit value-for-money complaint tied to portion size).
- *"Включили в чек лишний напиток"* → `service: negative` (billing accuracy error by staff), unless framed purely as a pricing policy issue (`price: negative`).

---

## 4. Polarity Rules and `absent` vs. `neutral`

### 4.1 Polarity definitions

| Value | Meaning | Examples |
|---|---|---|
| `positive` | Clear praise, satisfaction, recommendation, or positive emoji attached to the aspect | *"Бешбармак просто тает во рту"*, *"Тамағы 🔥"*, *"Чисто и аккуратно"* |
| `neutral` | Aspect is **explicitly mentioned**, with either (a) factual/middling non-emotional assessment or (b) balanced positive and negative remarks with no dominant side | *"Цены средние по Астане"*, *"Еда обычная, ничего особенного"*, *"Ждали минут 15"* (factual, no complaint), *"Бургер отличный, а картошка сухая"* |
| `negative` | Clear criticism, dissatisfaction, defect report, or negative emoji attached to the aspect | *"Кофе холодный"*, *"Сервис 👎"*, *"Бағасы тым қымбат"* |
| `null` (*absent*) | Aspect is **not mentioned** anywhere in the review | Review talks only about food → `service`, `price`, `atmosphere`, `cleanliness`, `speed` are all `null` |

### 4.2 Why `absent` (`null`) is NEVER `neutral`
In ReviewLens dashboards, branch-level negative share for aspect $a$ is computed over **mentioned** reviews only:

$$\text{NegativeShare}(a) = \frac{N_{\text{negative}}(a)}{N_{\text{positive}}(a) + N_{\text{neutral}}(a) + N_{\text{negative}}(a)}$$

If unmentioned aspects were labeled `neutral`, rare but high-priority operational issues such as `cleanliness` (mentioned in roughly 10–15% of reviews) would have their negative share artificially diluted toward zero. Therefore:

- **"Еда вкусная."** → `food: "positive"`, all other 5 aspects: `null`.
- **"Еда вкусная, цены средние."** → `food: "positive"`, `price: "neutral"`, remaining 4 aspects: `null`.

### 4.3 General praise or criticism without a specific aspect
Reviews often express overall satisfaction or frustration without naming any of the six aspects:
- *"Керемет жер, бәрі ұнады! Рахмет!"* → **all six aspects are `null`**.
- *"Ужасное заведение, больше никогда не придём!"* → **all six aspects are `null`**.

Do **not** default general praise/complaints to `food` or `service`.

### 4.4 Mixed sentiment within the same aspect, sarcasm, and emojis
1. **Dominant takeaway wins:** *"Интерьер симпатичный, хотя свет чуть тусклый"* → `atmosphere: "positive"`. *"Подача красивая, но курица внутри сырая"* → `food: "negative"`.
2. **Critical defect precedence:** Any health, safety, hygiene, or blatant rudeness failure overrides minor positives within the same aspect (`negative`).
3. **Balanced conflict:** When two items under the same aspect receive equal opposite evaluations with no critical defect (*"Стейк супер, но лимонад невкусный"*), assign `neutral`.
4. **Sarcasm and irony:** Annotate the **intended** polarity, not literal surface words (*"Спасибо, прождали официанта всего-то 45 минут!"* → `speed: "negative"`, `service: null`).
5. **Emojis:** When an emoji directly modifies a named aspect (*"Сервис 👎, тамағы 🔥"*), use it as a polarity cue (`service: "negative"`, `food: "positive"`). Standalone emojis without aspect words (*"👍👍🔥"*) leave all six aspects `null`.

---

## 5. Language and Code-Switching Rules

Each review receives exactly one `language` label (`#35`) so model accuracy can be evaluated separately on Russian, Kazakh, and code-switched reviews (`#46`).

| Label | Definition | Examples |
|---|---|---|
| `ru` | Review written in Russian. Single integrated Kazakh culinary/cultural nouns or formulaic courtesy words do **not** make it mixed. | *"Бешбармак и баурсаки отличные, рахмет повару!"* |
| `kk` | Review written in Kazakh (standard Cyrillic, Cyrillic without Kazakh diacritics on a Russian keyboard, or Latin script). Single integrated Russian loanwords, service terms, or brand/dish names inflected or embedded in Kazakh syntax stay `kk` (Savelyev, 2026; Bapanov et al., 2026). | *"Пиццасы өте дәмді, официант сыпайы екен."* / *"Тамагы оте дамди, кызмети жаксы."* |
| `mixed_ru_kk` | Genuine intra-review code-switching: **both Russian and Kazakh contribute clause-level or multi-word phrase-level content** (inter-sentential or intra-sentential) (Savelyev, 2026). | *"Тамағы өте дәмді болды, но заказ ждали почти час."* / *"Обслуживание хорошее, бірақ бағасы тым қымбат екен."* |
| `uncertain` | Language cannot be assigned to `ru`, `kk`, or `mixed_ru_kk`: emoji/number-only reviews, reviews in third languages (e.g., English, Turkish), or 1–2 word cognates identical across RU and KK. | *"🔥🔥👍"*, *"Great food and cozy place!"*, *"Супер!"*, *"Ок"* |

### 5.1 Loanword vs. Code-Switching Boundary (Savelyev, 2026)
Off-the-shelf language detectors frequently misclassify urban Kazakh reviews as mixed because everyday hospitality vocabulary borrows Russian stems (*официант, администратор, чек, доставка, заказ, пицца, суши, зал, меню, кухня*). Follow these two tests:

1. **Single-stem / proper-noun test:** If removing dish names, brand names (`2GIS`, `Kaspi`, `KFC`), and single borrowed nouns leaves one grammatical matrix language (all verbs, postpositions/prepositions, conjunctions, and predicates belong to one language), label that single language (`kk` or `ru`), **not** `mixed_ru_kk`.
   - *"Официантты 20 минут күттік, чекте қате болды."* → `kk` (Kazakh case suffixes `-ты` and `-те` on borrowed stems, Kazakh verbs `күттік`, `болды`).
   - *"Вкусный лагман и казы, рахмет!"* → `ru` (Russian syntax + single courtesy word `рахмет`).
2. **Clause / multi-word phrase switch test:** Label `mixed_ru_kk` when the author switches language for at least one clause or multi-word predicate/modifier phrase:
   - *"Бәрі күшті 👍, но доставку ждали очень долго."* → `mixed_ru_kk` (Kazakh clause + Russian clause).
   - *"Еда вкусная, даяшы өте сыпайы қызмет көрсетті."* → `mixed_ru_kk` (Russian clause + Kazakh clause).

### 5.2 Kazakh without Diacritics (`kk_no_diacritics`)
Many users type Kazakh on a Russian keyboard layout without `ә, ғ, қ, ң, ө, ұ, ү, һ, і` (e.g., *"Тамагы дамди, бирак жеткизу узак"*).
- Set `language: "kk"` (or `"mixed_ru_kk"` if combined with a Russian clause).
- Set `kk_no_diacritics: true` whenever Kazakh words in the review omit Kazakh-specific letters. For standard Kazakh orthography, pure Russian (`ru`), or `uncertain`, set `kk_no_diacritics: false`.

---

## 6. Worked End-to-End Examples

| # | Cleaned review text | `language` | `kk_no_diacritics` | Active `{aspect: polarity}` labels (unlisted = `null`) | Key rule illustrated |
|---|---|---|---|---|---|
| 1 | *Шашлык сочный, подали за 10 минут! Официант вежливый.* | `ru` | `false` | `food: positive`, `speed: positive`, `service: positive` | Standard multi-aspect `ru` |
| 2 | *Тамағы өте дәмді, интерьері де әдемі екен, бірақ бағасы қымбаттау.* | `kk` | `false` | `food: positive`, `atmosphere: positive`, `price: negative` | Standard multi-aspect `kk` |
| 3 | *Тамагы оте дамди, бирак 40 минут куттик.* | `kk` | `true` | `food: positive`, `speed: negative` | Kazakh typed without diacritics |
| 4 | *Официантты ұзақ күттік, пиццасы суық болып келді.* | `kk` | `false` | `speed: negative`, `food: negative` | Borrowed nouns (*официант, пицца*) in `kk` grammar ≠ mixed; waiting = `speed` |
| 5 | *Бешбармак отличный, цены средние по городу, рахмет!* | `ru` | `false` | `food: positive`, `price: neutral` | Single courtesy word *рахмет* stays `ru`; middling price = `neutral` |
| 6 | *Бәрі күшті 👍, но официант перепутал заказ и нагрубил.* | `mixed_ru_kk` | `false` | `service: negative` | Clause-level switch = `mixed_ru_kk`; general *бәрі күшті* has no aspect; order mix-up + rudeness = `service` |
| 7 | *Кухня вкусная, бірақ үстелдері лас, дәретханасы да таза емес.* | `mixed_ru_kk` | `false` | `food: positive`, `cleanliness: negative` | RU + KK clauses; table & restroom hygiene = `cleanliness` |
| 8 | *В супе попался волос, хотя официантка сразу извинилась и убрала блюдо из счёта.* | `ru` | `false` | `food: negative`, `cleanliness: negative`, `service: positive` | Foreign object in food triggers both `food` and `cleanliness`; polite recovery = `service: positive` |
| 9 | *Бургер отличный, а картошка фри резиновая и холодная.* | `ru` | `false` | `food: neutral` | Balanced opposite evaluations within the same aspect (`food`) |
| 10 | *Спасибо за «молниеносную» подачу — ждали чай полчаса!* | `ru` | `false` | `speed: negative` | Sarcasm labeled by intended meaning |
| 11 | *Керемет орын, міндетті түрде тағы келеміз!* | `kk` | `false` | *(all six `null`)* | General praise without specific aspects |
| 12 | *🔥🔥👍* | `uncertain` | `false` | *(all six `null`)* | Emoji-only review → `uncertain`, no aspects |

### Sample JSONL record (`docs/annotation-schema.json`)
```json
{
  "review_id": "rev_0007",
  "source_platform": "2gis",
  "dataset_name": null,
  "branch_external_id": "astana_branch_03",
  "rating": 3.5,
  "text": "Кухня вкусная, бірақ үстелдері лас, дәретханасы да таза емес.",
  "language": "mixed_ru_kk",
  "kk_no_diacritics": false,
  "aspects": {
    "food": "positive",
    "service": null,
    "price": null,
    "atmosphere": null,
    "cleanliness": "negative",
    "speed": null
  },
  "annotator_id": "annotator_1",
  "notes": null
}
```

---

## 7. Annotation Workflow and Inter-Annotator Agreement (`#38`–`#41`)

1. **Stratified sampling (`#38`):** Deduplicate cleaned reviews before sampling and build a gold corpus targeting balanced evaluation across `ru`, `kk`, and `mixed_ru_kk` (with a balanced held-out test split in `#42`).
2. **Calibration pilot:** Both annotators — Annotator 1 (Dinmukhamed, `#39`) and Annotator 2 (Serik, `#40`) — independently label an initial calibration batch of **150 reviews** (50 `ru`, 50 `kk`, 50 `mixed_ru_kk`) without seeing each other's labels. If overall aspect-presence Cohen's $\kappa < 0.60$, boundary rules in Sections 3–5 are clarified before continuing.
3. **Independent overlap pass (`#39`, `#40`):** At least **300 reviews** in the main corpus are double-annotated independently to estimate final reliability.
4. **Agreement metrics (`#41`):** Following Cohen (1960) and Artstein & Poesio (2008), report:
   - **Aspect-presence $\kappa$** (binary *mentioned* vs. *absent* per aspect and macro-averaged across the 6 aspects);
   - **4-state aspect-polarity $\kappa$** (`positive`, `neutral`, `negative`, `null`) and **conditional polarity $\kappa$** on co-mentioned aspects;
   - **Language stratum $\kappa$** across `ru`, `kk`, `mixed_ru_kk`, `uncertain`;
   - **Per-language breakdown** of aspect $\kappa$ (`ru` vs. `kk` vs. `mixed_ru_kk`), targeting overall $\kappa \ge 0.60$ (benchmark reference: Murzakhmetov et al. (2026) report $\kappa = 0.60$ overall, $0.64$ on RU and $0.55$ on KK).
5. **Adjudication (`#41`):** Disagreements on the overlap set are resolved jointly against Sections 2–5 of this guide and saved with `annotator_id: "adjudicated"`, while raw pre-adjudication labels are preserved for $\kappa$ reproduction.

---

## 8. References

Full bibliographic entries and BibTeX records are maintained in [`docs/research/literature-review.md`](research/literature-review.md) and [`docs/research/ReviewLens-literature.bib`](research/ReviewLens-literature.bib):

- **Artstein & Poesio (2008)** — *Inter-Coder Agreement for Computational Linguistics*. Computational Linguistics, 34(4), 555–596.
- **Bapanov et al. (2026)** — *A Generative Aspect Sentiment Triplet Extraction Approach Using Fine-Tuned LLMs*. Informatics, 13(10), 164.
- **Cohen (1960)** — *A Coefficient of Agreement for Nominal Scales*. Educational and Psychological Measurement, 20(1), 37–46.
- **Fehle et al. (2023)** — *Aspect-Based Sentiment Analysis as a Multi-Label Classification Task on the Domain of German Hotel Reviews*. KONVENS 2023, 202–218.
- **Murzakhmetov et al. (2026)** — *Aspect-Based Semantic Analysis of Tourist Preferences Across Multilingual Review Platforms: Evidence from Kazakhstan*. Computers, 15(9), 600.
- **Pontiki et al. (2014)** — *SemEval-2014 Task 4: Aspect Based Sentiment Analysis*. SemEval 2014, 27–35.
- **Pontiki et al. (2016)** — *SemEval-2016 Task 5: Aspect Based Sentiment Analysis*. SemEval-2016, 19–30.
- **Savelyev (2026)** — *Loanword or Switch? The Annotation Boundary, Not the Model, Drives Kazakh-Russian Code-Switching Identification*. arXiv:2608.00581.
- **Uysal et al. (2024)** — *Analysis of Almaty's Restaurant Reviews through Topic Modelling*. Academica Turistica, 17(2), 143–162.
