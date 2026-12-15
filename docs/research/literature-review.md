# Literature Review — ReviewLens

## 1. Scope and search protocol

**Questions the review answers**

1. How is aspect-based sentiment analysis (ABSA) defined and evaluated, especially for restaurant reviews?
2. What Russian, Kazakh and code-switched sentiment resources and models exist?
3. What has already been done for review analytics in Kazakhstan, and where exactly is the gap?
4. How should we measure annotation quality, model accuracy and usability?

**How sources were found**

1. Candidates from the pre-defense report (S1–S15), each re-checked at a primary page.
2. Web-search queries for each research question (ABSA task and restaurants; Russian sentiment; Kazakh and code-switched text; review analytics in Kazakhstan; annotation agreement, significance tests, usability). Every hit was verified at its primary page: ACL Anthology, arXiv, or the publisher's site (MDPI, Springer, Elsevier, IEEE, Dialogue proceedings).
3. Scopus (AITU access, run on 15 Dec 2026) as a completeness check with the two strings below.

**Scopus strings**

```text
TITLE-ABS-KEY(("aspect-based sentiment" OR "aspect-level sentiment"
    OR "aspect category sentiment")
  AND (restaurant* OR "food service" OR hospitality OR "online review*")
  AND (Russian OR Kazakh OR multilingual OR "code-switch*" OR "low-resource"))
  AND PUBYEAR > 2020 AND PUBYEAR < 2027
  AND DOCTYPE(ar OR cp)

TITLE-ABS-KEY(("code-switch*" OR "code-mix*" OR "language identification")
  AND (Kazakh OR "Kazakh-Russian" OR "Russian-Kazakh"))
  AND PUBYEAR > 2018 AND PUBYEAR < 2027
```

**Inclusion:** direct relation to the task, data, language, method or evaluation; bibliographic identity verified at a primary source; experimental context stated for any reported score.
**Exclusion:** duplicate versions; marketing claims; GitHub/blog material without a paper; unverifiable metadata; records outside the topic (speech recognition, OCR, healthcare, ABSA for languages with no restaurant, Turkic or code-switching link).
**Counting rule:** preprints and model cards are listed but do **not** count toward the "≥ 8 scientific sources" requirement.

**Scopus screening (title and abstract)**

| Step | Records | Notes |
|---|---|---|
| Found by the two strings | 40 | 28 + 12, no duplicates between them |
| Already in the matrix | 1 | L19 |
| Added to the matrix | 5 | L23, L25, L26, L27, L28 |
| Moved to "read later" | 5 | section 7 |
| Excluded as off-topic | 29 | speech, OCR, offensive language, healthcare, English-only methods |

L24 (DimABSA) was not in the Scopus export; it was found in a follow-up web check and verified at ACL Anthology.

## 2. What changed since the pre-defense report

| Report item | Decision | Reason |
|---|---|---|
| S5 Smetanin & Komarov 2019 (CNN, clothing reviews) | **Replaced** by L9 Smetanin & Komarov 2021 | 2019 paper is a CNN on star-labelled clothing reviews; the 2021 journal paper compares transformer baselines on 7 Russian datasets, which is what our method choice needs |
| S7 rubert-tiny2 model card | **Moved out of the table** | A model card is not a scientific source; cite it only in the E4 experiment description |
| S9 BERTopic | **Moved out of the table** | Topic modelling is not part of the MVP; L21 already covers topic modelling of restaurant reviews in Almaty |
| S10 SentimentLens "preprint" | **Corrected** | Accepted at IEEE IRI 2026 according to the authors; keep the arXiv link until proceedings pages/DOI appear |
| S14 SentiRuEval described as "differs from product labels" | **Corrected** | Task 1 of SentiRuEval-2015 was aspect-oriented analysis of **restaurant** and car reviews in Russian — the closest Russian precedent |
| Matrix had only 3 columns | **Fixed** | Added task, data, languages, method and reported result for every source |
| No code-switching sources | **Fixed** | L14–L17 |
| No Kazakhstan-specific review-analytics work | **Fixed** | L13, L19–L21 — these change the research-gap claim (Section 6) |
| No sources for annotation agreement, significance testing, usability | **Fixed** | M1–M6 |
| No evidence of a database search | **Fixed** | Scopus run on 15 Dec 2026 as a completeness check; it added L23 and L25–L28 (section 1) |

## 3. Literature matrix

Abbreviations: ACD — aspect category detection; ACSA — aspect-category sentiment analysis; LID — language identification; CS — code-switched; PR — peer-reviewed.

### A. ABSA task definition

| ID | Source | Type | Task | Data | Lang | Method | Reported result | Limitation for ReviewLens | What we take |
|---|---|---|---|---|---|---|---|---|---|
| L1 | Pontiki et al. 2014, SemEval-2014 Task 4 | PR, shared task | Aspect terms, aspect categories and their polarity | Restaurant and laptop review sentences; categories annotated for restaurants only | en | Shared task with common evaluation | Established the restaurant category set (food, service, price, ambience, misc.) | English, sentence-level, no "speed" or "cleanliness" | Base of our 6-aspect scheme; we add `cleanliness` and `speed` |
| L2 (S1) | Pontiki et al. 2016, SemEval-2016 Task 5 | PR, shared task | Sentence- and text-level ABSA | 19 train / 20 test sets, 8 languages, 7 domains; restaurants in en, nl, fr, **ru**, es, tr | 8 incl. ru | Shared task, 245 submissions from 29 teams | Common annotation guidelines across languages | No Kazakh; conventions differ from branch-level reviews | Text-level `{aspect, polarity}` set per review = our output format |
| L3 (S2) | Hua et al. 2024, *Artificial Intelligence Review* 57:296 | PR, systematic review | Survey of ABSA | 727 primary studies screened from 8,550 records | — | Systematic literature review | Finds systemic lack of dataset/domain diversity and domain mismatch | Does not measure any model on our data | Report target-domain results; do not reuse benchmark scores as expected scores |
| L4 (S12) | Fehle et al. 2023, KONVENS | PR | ABSA as multi-label classification | 4,254 German TripAdvisor hotel sentences, 5,617 aspect tuples | de | gbert-large and other German BERTs | Aspect: micro-F1 0.906; aspect+polarity (15 classes): micro-F1 0.809, macro-F1 0.659; Krippendorff α 0.43–0.61 | Different language and domain | Multi-label framing (aspect×polarity classes); expect macro ≪ micro on rare classes |
| L5 (S11) | Scaria et al. 2024, NAACL (short) | PR | Instruction-tuned ABSA subtasks | SemEval 2014–2016 | en | Instruction tuning of Tk-Instruct | Beats prior SOTA, e.g. +5.69 pts Rest14 term extraction, +9.59 pts Rest15 term sentiment | English only; no RU/KK evidence | Future-work option only after the E1/E3 baselines |

### B. Russian

| ID | Source | Type | Task | Data | Lang | Method | Reported result | Limitation for ReviewLens | What we take |
|---|---|---|---|---|---|---|---|---|---|
| L6 (S14) | Loukachevitch et al. 2015, SentiRuEval, *Dialogue* | PR, shared task | Aspect-oriented review analysis; reputation of tweets | **Restaurant** and car reviews; bank/telecom tweets | ru | Shared task | Defines Russian ABSA subtasks: aspect terms, polarity, aspect category | 2015 data and methods; no Kazakh | Russian restaurant ABSA is not new — cite as precedent, not gap |
| L7 (S13) | Rybakov & Malafeev 2018, AIST (CEUR 2268) | PR | ABSA of hotel reviews | word2vec trained on 50,329 reviews; tested on 6,876 texts | ru | Lexicon expansion in embedding space | Lexicon-based aspect sentiment scoring | Hotel categories; pre-transformer | Lexicon seed lists can help pre-annotation |
| L8 (S3) | Rogers et al. 2018, COLING | PR, dataset | Post-level sentiment | 31,185 VK posts | ru | Baselines + released embeddings | Fleiss' κ 0.58 with 3 annotators per post | Social media, not aspects | Detailed guideline + agreement reporting as a model for our guide |
| L9 (new, replaces S5) | Smetanin & Komarov 2021, *Information Processing & Management* 58(3):102484 | PR, journal | Sentiment baselines | 7 Russian datasets incl. RuSentiment, RuReviews, SentiRuEval | ru | Fine-tuned mBERT, RuBERT, multilingual USE | RuBERT best in most cases; Russian-specific model generally above multilingual BERT | Document-level | Justifies a Russian-only diagnostic (E4) next to multilingual XLM-R |
| L10 (S4) | Kotelnikova et al. 2022, AIST 2021 (LNCS 13217) | PR | Lexicon vs BERT | 16 Russian corpora | ru | SO-CAL, SentiStrength vs RuBERT | RuBERT better on average; SO-CAL wins on 4 of 16 corpora | Document-level | Keep an interpretable baseline (E0/E1) under identical test conditions |
| L11 (S6) | Zmitrovich et al. 2024, LREC-COLING | PR | Pretrained Russian LMs | — | ru | 13 models: ruBERT, ruRoBERTa, ruELECTRA, ruGPT-3, ruT5, FRED-T5 | Model family release | Pretraining is not domain validation | Candidate pool for the RU-only diagnostic |

### C. Kazakh, code-switching and multilingual encoders

| ID | Source | Type | Task | Data | Lang | Method | Reported result | Limitation for ReviewLens | What we take |
|---|---|---|---|---|---|---|---|---|---|
| L12 (S8) | Yeshpanov & Varol 2024, KazSAnDRA, LREC-COLING | PR, dataset | Polarity and 1–5 score | 180,064 reviews: app store, market, mapping, bookstore (no restaurants) | kk (with ru words, Latin/Cyrillic mix) | mBERT, XLM-R, RemBERT, mBART-50 | Polarity F1 0.81 (XLM-R, RemBERT); score F1 0.39 | Review-level labels only | Possible pre-training data for kk; expect weak fine-grained performance |
| L13 (new) | Nurlybayeva et al. 2022, *Southeast Europe J. of Soft Computing* 11(2):29–39 | PR, journal | Binary review polarity | **2,000 Kazakh restaurant reviews from 2GIS (Almaty)**, 1,000 pos / 1,000 neg | kk | Neural bag-of-words + MLP | Binary scoring best; TF-IDF least stable (figures only) | Document-level; small; no aspects | Closest data precedent: 2GIS restaurant reviews are a viable source |
| L14 (new) | Yeshpanov 2026, arXiv 2605.08600 | **Preprint** | Polarity and score | 100,502 kino.kz movie reviews; manual language label (ru/kk/CS) | ru, kk, CS | TF-IDF/BoW vs mBERT, XLM-R, RemBERT | Transformers beat classical baselines on polarity | Movies; not peer-reviewed yet | Precedent for a manual language label incl. a CS class |
| L15 (new) | Savelyev 2026, arXiv 2608.00581 | **Preprint** | kk/ru/mixed LID; sentiment on mixed messages | 3,076-doc gold LID set; ~420k Telegram, Kaspi, 2GIS texts | kk, ru, CS | fastText, Lingua, HeLI, char-NB, XLM-R | XLM-R LID macro-F1 0.966 vs fastText 0.632–0.709; off-the-shelf LID over-labels "mixed" | Single annotator, no agreement | **Definition of `mixed_ru_kk`:** integrated Russian loanwords count as Kazakh; "mixed" only for clause-level switches. Do not trust fastText alone in #15 |
| L16 (new) | Winata et al. 2023, Findings of ACL | PR, survey | Code-switching in NLP | 400+ papers | many | Systematic survey | Maps CS tasks, languages, methods | No kk-ru | Terminology and evaluation framing for the CS subset |
| L17 (new) | Aguilar et al. 2020, LinCE, LREC | PR, benchmark | LID, NER, POS, sentiment on CS text | 10+ corpora, 4 language pairs | es-en, ne-en, hi-en, msa-ea | Benchmark | Centralised CS evaluation | No kk-ru | Evaluate the CS subset separately, as LinCE does per pair |
| L18 (S15) | Conneau et al. 2020, XLM-R, ACL | PR | Multilingual pretraining | CC-100, 100 languages; **Kazakh included** (476M tokens, 6.4 GiB) | 100 incl. kk, ru | Transformer MLM, Base 270M / Large 550M params | XNLI 80.9% avg (zero-shot) | Not validated on kk-ru restaurant ABSA | Main multilingual candidate (E3); start with Base for compute |

### D. Review analytics in Kazakhstan and related systems (gap-critical)

| ID | Source | Type | Task | Data | Lang | Method | Reported result | Limitation for ReviewLens | What we take |
|---|---|---|---|---|---|---|---|---|---|
| L19 (new) | Murzakhmetov et al. 2026, *Computers* 15(9):600 | PR, journal | ABSA of tourist reviews, 11 aspects (food, service, price, cleanliness, queues…) | 571,153 reviews from **2GIS**, Booking, TripAdvisor, GetYourGuide; gold set 1,500 (600 ru / 450 kk / 450 en) | ru, kk, en | Lexicon → TF-IDF+linear SVM → multilingual transformer | κ aspect presence 0.60 (ru 0.64, kk 0.55); aspect sentiment macro-F 0.543; aspect identification ru 0.413 vs **kk 0.288** | Tourism, not restaurant chains; CS reviews not evaluated separately | **Closest prior work.** Same baseline ladder as ours; shows kk aspect detection is the weak point; κ ≈ 0.6 is realistic |
| L20 (new) | Bapanov et al. 2026, *Informatics* 13(10):164 | PR, journal | Aspect sentiment triplet extraction | 39,612 Booking hotel reviews (Almaty, Astana, Shymkent) | kk, en, ru | Qwen2.5-7B + QLoRA vs RoBERTa / mT5 pipelines | Triplet F1 0.869 vs 0.770 (RoBERTa-large); κ 0.81–0.84; Russified Kazakh slang = 42% of opinion-term errors | Hotels; generative 7B model too heavy for our CPU inference | Error category "Russified Kazakh slang" for our error analysis |
| L21 (new) | Uysal et al. 2024, *Academica Turistica* 17(2):143–162 | PR, journal | Topic modelling + sentiment | 13,208 TripAdvisor restaurant reviews, Almaty, 2010–2023 | en, ru | NMF topics + VADER | "Service process" has the lowest share of positive reviews | No Kazakh; topics, not aspects; lexicon sentiment | Evidence that service is the main pain point for Almaty restaurants (supports the `service`/`speed` split) |
| L22 (S10) | Jayakody et al. 2026, SentimentLens, IEEE IRI (arXiv 2606.00084) | Conference (accepted; pages TBD) | ABSA analytics system | 10,000+ hotel reviews | en | Aspect extraction + sentiment + category assignment, multi-level dashboards | Region/hotel/category-level analysis | Hotels; not our languages | Multi-level aggregation pattern for the branch dashboard |

### E. Added after the Scopus check (15 Dec 2026)

L23 and L25–L28 come from the Scopus export; L24 comes from a follow-up web check.

| ID | Source | Type | Task | Data | Lang | Method | Reported result | Limitation for ReviewLens | What we take |
|---|---|---|---|---|---|---|---|---|---|
| L23 (new) | Matlatipov et al. 2024, UzABSA, SIGUL @ LREC-COLING, pp. 394–403 | PR, dataset | ABSA: aspect terms, term polarity, aspect category, category polarity | Online reviews of Uzbek restaurants: 3,500 reviews (document level), 6,100+ sentences | uz (Turkic) | KNN classifier to check the dataset; Cohen's κ and Krippendorff's α for annotation | Accuracy 72–88% across tasks (KNN baseline) | Uzbek, not Kazakh; weak baseline; no code-switching | Closest Turkic restaurant ABSA resource; reports both κ and α, as we plan to |
| L24 (new) | Lee, Yu, Loukachevitch, Alimova et al. 2026, DimABSA, ACL 2026 (long), arXiv 2601.23022 | PR, dataset | Dimensional ABSA: aspect terms, categories, opinion terms plus valence–arousal scores | 76,958 aspect instances in 42,590 sentences; 6 languages (zh, en, ja, **ru**, **tt**, uk), 4 domains incl. restaurants (a Tatar–Restaurant track exists) | ru, tt and 4 others | Benchmark of prompted and fine-tuned LLMs | Fine-tuned large LLMs (70B, 120B) improve results; performance varies across languages and domains | Continuous valence–arousal instead of our categorical polarity | 2026 evidence that Russian and Tatar (Turkic) are covered in a multilingual ABSA benchmark; reminder that scores differ strongly by language |
| L25 (new) | Bui et al. 2026, *Decision Analytics Journal* 19:100717 | PR, journal | Paragraph-level target–aspect–sentiment triplet extraction plus a decision-support system | SemEval-2016 Restaurant reformulated to paragraph level, six languages (nl, en, fr, ru, es, tr, per a secondary summary; confirm in the full text); Yelp for the demo | ru among 6 | LoRA fine-tuning of open LLMs (Gemma 2 9B IT best) vs mT5-base and zero-shot | F1 70.29% (fine-tuned) vs 58.54% (mT5-base) vs 45.71% (zero-shot) | 9B model too heavy for our CPU inference; triplets, not category pairs; not Kazakhstan | Restaurant ABSA with Russian included reaches about 0.70 F1 with a fine-tuned LLM; keeps LLMs as future work |
| L26 (new) | Fong & Mallikarachchi 2026, ICSIPA 2026 | PR, conference | Cross-lingual aspect sentiment quad prediction plus a restaurant review summarisation web system (Eatlytics) | XASQP Rest16: SemEval Rest16 plus 280 annotated Mandarin restaurant reviews | en, zh | mT5 fine-tuned cross-lingually; T5-base inside the web system | F1 31.70 → 37.34 (cross-lingual test), 33.22 → 37.72 (English test); system F1 54.66% on Rest16; 90% of participants likely to use it again | Mandarin; very small data; quad extraction | A restaurant review web system with a user-acceptance test: precedent for our usability study (#40) and entry for the systems comparison (#5) |
| L27 (new) | Šmíd, Přibáň & Král 2026, Czech ABSA with opinion terms, LREC 2026, pp. 7973–7984 (arXiv 2602.22730) | PR, dataset | ABSA with opinion terms (three tasks) | Czech restaurant-domain dataset | cs (Slavic) | Transformers and LLMs in monolingual, cross-lingual and multilingual settings; LLM translation plus label alignment | Translation–alignment gives consistent gains; errors concentrate on subtle opinion terms | Czech; opinion terms are outside our scope | Slavic low-resource restaurant ABSA; translation–alignment is an option for building Kazakh training data from Russian later |
| L28 (new) | Yessenbayev, Kozhirbayev & Makazhanov 2020, KazNLP, SPECOM 2020 (LNCS 12335), pp. 657–666 | PR, conference | Pipeline for Kazakh text: normalisation, tokenisation, language identification, morphology, NER, spell check | Kazakh user-generated text with transliteration and code-switching | kk | Open-source Python library | Tool overview with performance levels; no single benchmark | 2020; language identification not designed for clause-level ru–kk switches (compare L15) | Candidate pre-processing step (normalisation, transliteration) before the model; compare its language identification with fastText in #15 |

## 4. Methodology sources (annotation, statistics, usability)

| ID | Source | Type | What it gives us | Used in |
|---|---|---|---|---|
| M1 | Cohen 1960, *Educ. Psychol. Measurement* 20(1):37–46 | PR | Cohen's κ for two annotators | #17, #26 agreement report |
| M2 | Artstein & Poesio 2008, *Computational Linguistics* 34(4):555–596 | PR, survey | Choice and interpretation of κ / α | annotation guide #7 |
| M3 | Dror et al. 2018, ACL | PR | Choosing significance tests (bootstrap, permutation) for model comparison | evaluation plan #8, report #35 |
| M4 | Donhauser et al. 2026, arXiv 2605.03624 | **Preprint** | German restaurant ABSA: experts vs students vs crowd vs LLM annotators; LLM labels near experts for ACSA, IAA alone is not quality | LLM pre-annotation decision for #17 |
| M5 | Bangor, Kortum & Miller 2008, *IJHCI* 24(6):574–594 | PR | ~10 years of SUS data; how to interpret scores | usability test #40, SUS ≥ 70 target |
| M6 | Brooke 1996, in *Usability Evaluation in Industry* | Book chapter | The original 10-item SUS | #40 |

## 5. Synthesis

**ABSA format.** SemEval (L1, L2) and the multi-label work of Fehle et al. (L4) support our output: a set of `{aspect, polarity}` pairs per review, with "not mentioned" kept separate from "neutral". L4 also warns that macro-F1 falls far below micro-F1 once rare aspect-polarity classes appear (0.659 vs 0.809), so both must be reported.

**Russian is covered, Kazakh is thin.** Russian has restaurant ABSA precedents (L2, L6), aspect lexicon work (L7) and strong transformer baselines (L9–L11). Kazakh has polarity datasets (L12, L13) but almost no aspect-level labels; the one study with Kazakh aspect labels in Kazakhstan (L19) finds Kazakh aspect identification well below Russian (0.288 vs 0.413). Turkic neighbours show the same pattern at small scale: UzABSA (L23) is a restaurant ABSA set of 3,500 Uzbek reviews with both κ and α reported, and DimABSA (L24) adds Russian and Tatar to a 2026 multilingual benchmark.

**Code-switching is the open edge.** New 2026 work releases kk/ru/CS labels (L14) and shows that the definition of "mixed" matters more than the model: off-the-shelf LID treats Russian loanwords as switches (L15). Neither study does aspect-level sentiment. L19 handles CS reviews with the same model but does not evaluate them separately.

**Method choice.** A transparent TF-IDF linear baseline stays essential: in L19 it matched the transformer on aspect identification (0.457 vs 0.452), and in L10 a lexicon method beat RuBERT on 4 of 16 corpora. XLM-R (L18) is the right main candidate because it was pretrained on Kazakh; Russian-only models (L9, L11) serve only as an RU diagnostic. Generative LLM approaches (L5, L20) score higher but are too heavy for our deployment target and stay as future work. L25 confirms the ordering for restaurants in six languages including Russian: a fine-tuned 9B model reaches F1 70.29 against 58.54 for mT5-base, but at a size we cannot serve on CPU.

**Annotation and evaluation.** Realistic agreement for this kind of data is κ ≈ 0.55–0.65 for aspect presence (L19, L8, L4); κ ≥ 0.6 is a reasonable target, with Kazakh likely lowest. Model comparisons need significance tests or bootstrap CIs (M3).

## 6. Research gap and contribution (revised)

The pre-defense report claimed a need to evaluate multilingual ABSA transfer into a Kazakhstan food-service workflow. After this review the claim must be narrowed, because:

- multilingual ABSA on Kazakhstan reviews already exists for tourism (L19) and hotels (L20), including 2GIS data;
- Kazakh restaurant reviews from 2GIS have been classified, but only at document level (L13);
- Almaty restaurant reviews have been analysed, but only with topics and lexicon sentiment in English and Russian (L21).

**Gap (revised).** No reviewed study provides (1) **aspect-level** sentiment for **restaurant-chain** reviews in Kazakhstan with an aspect set built for branch operations (food, service, price, atmosphere, cleanliness, speed), (2) a **separately evaluated code-switched stratum** with an explicit loanword-versus-switch rule, and (3) a **branch-comparison workflow** that links each aggregated figure to the original reviews and is tested with managers.

**Contribution.** (i) A six-aspect annotation scheme and a gold test set balanced across RU / KK / mixed, with per-language κ; (ii) an E0 → E1 → E3 comparison (frequency → TF-IDF+LR → XLM-R) with per-language and per-aspect metrics, bootstrap CIs and the mixed-vs-RU gap; (iii) a map-first multi-branch analytics prototype; (iv) a small task-based usability study with SUS.

**Consequences for other issues**

- **#7 annotation guide:** adopt the L15 rule for `mixed_ru_kk`; keep "not mentioned" ≠ "neutral".
- **#8 evaluation plan:** report micro- *and* macro-F1. The current target "aspect Micro-F1 ≥ 0.70" needs a written justification: the closest study (L19) reports macro-F around 0.45 for aspect identification on 11 aspects, which is not directly comparable but shows the target is ambitious.
- **#15 language detection:** compare fastText with a fine-tuned classifier; fastText alone over-labels mixed text (L15); also try the language identification and normalisation of KazNLP (L28).
- **#5 existing systems (Serik):** L22, L26 (Eatlytics) and the dashboard part of L19 can feed the comparison matrix.

## 7. Read later (in Zotero, not in the table yet)

| Source | Why |
|---|---|
| Wu et al. 2025, M-ABSA, EMNLP | 21-language parallel ABSA set; check whether ru/kk are included |
| Nugumanova et al. 2022, SIST (IEEE), DOI 10.1109/SIST54437.2022.9945811 | Kazakh review sentiment with transfer learning, data from 2GIS; full text needed |
| Borisov, Kozhirbayev & Malykh 2025, arXiv 2503.20007 | KRCS: 618 kk-ru code-switched sentences annotated by two bilingual annotators |
| Grootendorst 2022, BERTopic, arXiv | Was S9; for an optional topic-discovery feature |
| cointegrated/rubert-tiny2 model card | Was S7; technical reference for E4 only |
| Van Thin et al. 2022, RIVF, pp. 130–135 | Monolingual PhoBERT vs multilingual BERT for aspect category detection on Vietnamese restaurant and hotel data; supports the E4 vs E3 comparison |
| Suryabrata et al. 2026, *Ingénierie des Systèmes d'Information* 31(1):123–135 | mBERT vs XLM-R for ABSA on 96,000+ multilingual Jakarta hotel reviews; check how aspects were labelled |
| Zhao 2025, EITCE, pp. 397–402 | Active learning cuts annotation by 60% on Chinese food-delivery reviews; may help the annotation budget in #17 |
| Iswari & Afriliana 2025, *J. Applied Data Sciences* 6(3):2192–2206 | Indonesian–English code-mixed tourism reviews with data augmentation, κ = 0.78; only 398 reviews |
| Tripathy & Sharaff 2026, *Computer Science Review* 60:100885 | Second ABSA survey next to L3; optional |

## 8. Counts against issue #4

- Domain sources in the matrix: **28** (≥ 12 required). Peer-reviewed among them: **25** (≥ 8 required); preprints: L14, L15; accepted conference paper with pages pending: L22.
- Methodology sources: 6 (5 peer-reviewed or book, 1 preprint).
- Total for the final defense: **34** (≥ 20 required).
- Read later: 10.
- Open checks: the language list of L25 (taken from a secondary summary); pages and DOI of L22; full texts of the read-later items.
