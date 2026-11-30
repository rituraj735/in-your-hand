# Codex Build Handoff — One-Handed Gesture App Launcher (Android)

**Owner:** Ritu Raj — graduate HCI course project, Stony Brook University
**Status:** No implementation yet. Stack chosen. This doc is the complete build spec.
**Scope estimate:** ~50–75 hours for the core (phases 1–3 below).
**Date:** 2026-11-19

---

## 1. What you are building

A **launcher-style Android app** for **silent, one-handed** app launching. The user holds the phone in one hand and **draws letters, one at a time, anywhere on a full-screen canvas**. Letters accumulate into a query string. The app shows ranked app suggestions **inside the reachable arc of the holding thumb**, and tapping one launches that app. The user never aims at a small keyboard and never speaks.

Ranking fuses three signals so the user can spell **a name _or_ an intent**:
- **Prefix match** — draw `m-a-p` → Maps
- **Recency / frequency** — recently/often used apps rank higher
- **Semantic similarity** — draw `f-o-o-d` → DoorDash, Uber Eats (apps whose names share no letters with the query)

### Design intent (don't lose this — it's the whole point)
- The target scenario is the moment you're one-handed **and** can't talk: a quiet lecture, a crowded train, a private query. Voice assistants fail exactly there. ~49% of phone use is one-handed, thumb-only (Hoober 2013), yet launchers put search bars and scrolling drawers outside the thumb's arc.
- Two features are the contribution and must not be dropped: **(1)** suggestion placement adapts to the **holding hand** (grounded in Le et al.'s one-handed comfort-zone work), and **(2)** **semantic/intent retrieval** on top of gesture input.
- Prior art to stay distinct from: **Google Gesture Search** (Yang Li, 2010) and **Zhang's _Intelligent Launcher_** thesis both do letter-drawing search + usage ranking. Neither adapts placement to the holding hand, and neither does modern embedding-based intent retrieval. Build those two differentiators deliberately.

### Platform note
Android is deliberate. iOS was ruled out: iOS forbids third-party apps from enumerating installed apps or launching arbitrary apps (only URL schemes you hardcode), and app-usage data is locked behind opaque Screen Time tokens. Android hands you `PackageManager` and `UsageStatsManager` directly. **Do not port to iOS.**

---

## 2. Stack

- **Language:** Kotlin
- **UI:** Jetpack Compose (Material 3)
- **Letter recognition:** **Google ML Kit Digital Ink Recognition** — on-device, off-the-shelf, **no training, no network**. This is the chosen recognizer; do not train a custom model for the core build.
- **Recency data:** `UsageStatsManager`
- **Semantic matching:** **precomputed embeddings + cosine-similarity nearest-neighbor** (details in §5). **No live LLM call in the launch path** — chosen specifically to avoid inference latency on a speed-critical interaction and to keep the app training-free.
- **Launch plumbing:** `PackageManager` (list + launch intents)
- Min SDK: target a recent Android (API 31+ is fine); Digital Ink and UsageStats both require runtime setup (see §7).

---

## 3. Core interaction flow

1. App opens to a **full-screen drawing canvas** (this is the launcher surface).
2. On launch, **detect/assume the holding hand** (§6) and lay out the suggestion region within that thumb's arc.
3. User draws a character anywhere on the canvas.
4. Stroke → ML Kit Digital Ink → candidate character + confidence.
   - If confidence ≥ threshold: append character to the **query string**.
   - If confidence < threshold (invalid/garbled stroke): **reject the stroke** — do **not** insert anything, and do **not** wipe the query. Give subtle feedback.
   - A **dedicated scrub gesture** (a quick back-and-forth scribble) removes the **last** character. (Earlier spec floated "reset on invalid"; that was rejected as too punishing — use reject-stroke + explicit delete instead.)
5. After each accepted character, recompute ranked suggestions (§4) and render them in the thumb-arc region.
6. User taps a suggestion → launch via `PackageManager` launch intent → log the launch (feeds recency + evaluation).

---

## 4. Ranking (score fusion)

For the current query string `q`, score each installed app `a` and sort descending:

```
score(a) = w_prefix * prefixMatch(q, a.label)
         + w_recency * recencyScore(a)        // from UsageStatsManager + internal log
         + w_semantic * cosine(embed(q), a.embedding)   // §5
```

- `prefixMatch` — does `a.label` (or known aliases) start with / contain `q`. Keep it tolerant of ML Kit recognition slips with cheap fuzzy matching (edit distance) — **not** an LLM.
- `recencyScore` — recency + frequency, normalized. Seed from `UsageStatsManager`; also maintain an **internal launch log** (what the user launched through this app) so ranking works even where system stats are thin.
- `cosine` — semantic similarity, §5.
- Make `w_*` weights **tunable constants** (you'll tune them during piloting). Expose them in one config object.

Show top N (≈4–6) suggestions that fit the thumb arc.

---

## 5. Semantic layer (the "AI" — embeddings, not a chatbot)

**Goal:** drawing an intent word surfaces functionally-related apps even when letters don't match the app name.

**Offline, once (build-time):**
- Build a **curated app-description table**. `PackageManager` only exposes the app **label** and a **coarse category**, *not* rich descriptions — so you need a curated `name + short description` per common app (ship it as an asset; fall back to label+category for unlisted apps).
- Embed each app's `name + description` into a vector with an embedding model and **ship the vectors with the app** (e.g., a bundled asset: `appId → float[]`).

**At runtime:**
- Embed the current query string, then cosine-NN against the shipped app vectors.

**Known design gap to resolve (important):** there must be an on-device way to embed the *query* at runtime, since no embedding model ships by default. Two options:
- **(A) Preferred:** bundle a small on-device text embedder (e.g., MediaPipe Text Embedder / a TFLite Universal Sentence Encoder-Lite) to embed the live query. Clean, flexible, still training-free.
- **(B) Simpler fallback:** precompute embeddings for a **fixed intent-word vocabulary** (`food`, `ride`, `pay`, `msg`, …); map the query string to the nearest vocabulary token by string match, then use that token's precomputed vector / app associations. Less flexible, zero runtime model.

Implement (A) if device/APK size allows; otherwise (B). Keep the embedding source behind an interface so it's swappable.

**Explicitly out of scope for the core:** on-device generative LLMs (MediaPipe Gemma, Gemini Nano via AICore). Google labels on-device LLM inference experimental/research-only and the models are too large to bundle in the APK. **Name these as future work only — do not put a generative model in the launch path.**

---

## 6. Hand detection & thumb-arc placement

**Default (core build — no training):** infer thumb reach **directly from where the user draws**. The location of the drawn strokes is itself an authentic signal of the thumb's comfortable region — wherever the thumb naturally draws is wherever it can comfortably reach — so place the suggestions around/near that same area. This needs no separate hand-classification step and no extra sensor. Approaches, primary first:
- **Stroke-location inference (primary):** derive the holding-hand side and reachable region from where strokes land (horizontal position, and optionally stroke curvature), and anchor the suggestion region there. A running average of recent stroke centroids is enough to track it.
- **Optional fallbacks:** a quick **user toggle** (left/right) and/or a one-time **two-tap calibration**, if stroke-location inference proves noisy in piloting.

Whatever the source, the **placement behavior is the deliverable**: suggestions render inside the thumb's reachable arc so drawing and selecting happen with the same thumb, no regrip. Lay out the canvas so the drawing area and the tappable suggestions both fit that arc on a real ~6" screen — sketch this layout early; it gets cramped.

**Stretch goal (optional, highest novelty, highest risk — gate behind a flag, build last):** **sensor-based hand detection + distortion correction.** Use accelerometer + gyroscope (Core Motion equivalent: Android `SensorManager`) and an **SVM** to infer the holding hand, and correct for the systematic skew a left vs. right thumb introduces in a drawn stroke (improving recognition accuracy). Note the risk from the Grasp-gesture prior work: naive cross-user sensor hand-classification collapsed to ~55% on unseen users. Treat this as a research add-on, never a dependency — the app must fully work without it.

---

## 7. Permissions / manifest / setup gotchas

- **UsageStats**: `PACKAGE_USAGE_STATS` is a special-access permission — the user must grant it in system settings (`Settings.ACTION_USAGE_ACCESS_SETTINGS`). Build an onboarding step for this; degrade gracefully (fall back to the internal launch log) if not granted.
- **Querying installed apps**: on modern Android, package visibility is restricted. Since this runs as a normal (not HOME-launcher) app, use appropriate `<queries>` entries or `QUERY_ALL_PACKAGES` — acceptable for a sideloaded research/prototype build that won't ship on the Play Store.
- **ML Kit Digital Ink**: downloads a recognition model per language at runtime — handle the download/initialization state.
- **Decision: run as a normal app, not a HOME launcher**, for the heuristic evaluation. Do **not** register the HOME/launcher intent category — the app opens like any ordinary app.

---

## 8. Instrumentation (for development tuning)

Evaluation is heuristic (§9), so this logging is **not** required for it — but it's cheap to add and valuable for debugging, tuning threshold/weights during piloting, and supporting an optional later user study. Log from the start:
- **Time-to-launch** — from first stroke to successful app launch.
- **Error rate** — mis-recognized characters, wrong-app launches, corrections/scrubs used.
- **One-handed selection accuracy** — tap hits/misses on suggestions.
- Per-session CSV/export of the above, plus the internal launch log (which also feeds recency).
Keep logging modular and toggleable.

---

## 9. Evaluation plan — heuristic evaluation

The project will be evaluated by **heuristic evaluation** (expert usability inspection), not a participant study.

- **Method:** Nielsen-style heuristic evaluation — evaluators inspect the app against a set of usability heuristics and report problems.
- **Evaluators:** **3–5 evaluators** (ideally with some HCI background), each inspecting **independently** before results are combined. ~5 evaluators typically surface the large majority of usability problems.
- **Heuristics:** Nielsen's 10 — visibility of system status; match between system and the real world; user control & freedom; consistency & standards; error prevention; recognition rather than recall; flexibility & efficiency of use; aesthetic & minimalist design; help users recognize/diagnose/recover from errors; help & documentation. Optionally supplement with a few mobile/gesture-specific heuristics (thumb reachability, one-handed operability, gesture discoverability).
- **Procedure:** each evaluator walks a fixed set of task scenarios, lists each usability problem, tags it to the heuristic(s) it violates, and rates it on a **0–4 severity scale**. Results are then aggregated, de-duplicated, and ranked by severity to drive a redesign pass.
- **Task scenarios to give evaluators** (tie to the real flows): launch an app by **prefix** (draw `map` → Maps); launch an app by **intent** (draw `food` → a food app); **correct a mis-recognized letter** via the scrub gesture; perform a **one-handed launch** and judge whether suggestions fall within thumb reach; trigger and recover from a **rejected/low-confidence stroke**.
- **Deliverable:** a consolidated, severity-ranked list of usability problems, each mapped to the heuristic violated, plus the redesign changes they motivate.

**Honest scope note:** heuristic evaluation finds usability problems cheaply without recruiting users, but it does **not** produce empirical speed/workload evidence and does **not** test the core premise that gesture beats typing or voice. If that premise needs substantiating later, a small user study (time-to-launch + error rate vs. drawer-scroll / swipe-to-type baselines, NASA-TLX, SEQ, and a gesture-vs-voice quiet-vs-noisy condition) remains the way to do it — kept here as **optional future work**, not part of the planned evaluation.

---

## 10. Build order (phases)

1. **Launcher core** — Compose canvas; `PackageManager` list + launch; ML Kit Digital Ink wired to a query string; delete gesture + confidence-threshold reject.
2. **Hand-aware placement + ranking** — holding-hand detection (toggle/inferred) → thumb-arc suggestion layout; prefix + recency scoring; internal launch log; UsageStats integration.
3. **Semantic layer** — curated app-description table; shipped app embeddings; runtime query embedding (§5 option A or B); fuse semantic score into ranking; tune weights.
4. **Instrumentation + heuristic evaluation** — logging for tuning; small pilot to tune thresholds/weights; run the heuristic evaluation (§9) and apply the severity-ranked fixes.
5. **Stretch (optional)** — sensor-based hand detection + distortion-correction SVM, behind a flag.

Ship a working end-to-end system at the end of phase 3 before touching phase 5. The stretch is upside, never a single point of failure.

---

## 11. Non-goals / explicit decisions

- No custom-trained recognizer in the core (ML Kit does it). Training the recognizer is an optional showcase, not required.
- No live/generative LLM in the launch path.
- No iOS.
- "Reset entire query on an invalid stroke" is **rejected** — use reject-stroke + explicit delete.
- Recency ranking is a scoring function, not a learned model.

## 12. Open decisions for the developer

- Embedding runtime path: §5 (A) on-device text embedder vs. (B) fixed-vocabulary lookup — pick based on APK-size/device constraints.
- Exact scrub-gesture parameters and reject-feedback affordance.
- Size of the curated app set (a few dozen common apps is enough to demo and evaluate).
- Confirm the evaluator pool (3–5) and the final heuristic set (Nielsen's 10 ± mobile/gesture additions) against the course calendar; expert heuristic evaluation of a prototype typically needs no IRB, but confirm if any real user testing is added later.
