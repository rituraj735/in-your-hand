# Heuristic evaluation

Each evaluator should inspect independently before the results are combined. Use the same app build and note the phone model, Android version, chosen hand, and whether usage access was granted. The proposed pool is three to five evaluators.

## Tasks

1. Draw a prefix to find and launch an installed app, such as Maps.
2. Draw an intent, such as `food`, to find and launch an installed relevant app. Record the app chosen and whether it was in the bundled catalog.
3. Correct a recognized letter with the scrub gesture and finish the search.
4. Use the app one-handed and check the position and reachability of suggestions in Auto, Left and Right modes.
5. Draw an unrecognized stroke, observe the feedback, and recover while keeping the existing query.
6. Open More, decline usage access and continue searching. If logging is enabled, use More to mark an incorrect last letter or an incorrect last app after returning to the launcher. Export the latest session or the complete optional log from More.

## Inspection

Check visibility of system status; match with the real world; user control and freedom; consistency and standards; error prevention; recognition rather than recall; flexibility and efficiency; minimalist design; error recovery; and help and documentation. Also consider thumb reach, one-handed operation and gesture discoverability.

For each problem record the task, steps and observed behavior, violated heuristic, and severity from 0 to 4. Use 0 for no usability problem, 1 for cosmetic, 2 for minor, 3 for major, and 4 for a usability catastrophe. Record positive observations separately.

If diagnostic logging is enabled, explicit error marks are recorded as `recognition_error` and `wrong_app`. Successful suggestion selections are recorded as `suggestion_hit`. A stationary tap in the suggestion band that did not activate a suggestion is recorded as `suggestion_area_tap`; it can include a tap intended for another purpose, and taps outside that band are not counted. These events support inspection and do not establish ground-truth error or miss rates by themselves.

## Consolidation

After independent inspection, combine duplicate findings and record each unique problem with affected task, heuristic, evaluator count, individual severity ratings, agreed priority, and proposed change. Re-test changes and record the outcome. Do not infer user speed or comparative performance from this expert inspection.

## Independent evaluator record

Record these details before inspecting:

- Evaluator identifier:
- Date and app build:
- Phone model and Android version:
- Hand used and placement mode:
- Usage access granted or declined:
- Installed apps selected for the prefix and intent tasks:

For each observation, copy this record:

- Task and steps:
- What happened:
- Heuristic or mobile-specific criterion:
- Severity (0–4):
- Suggested change, if any:

Complete the inspection independently before sharing observations with the other evaluators. Do not record personal account details or private message contents.

## Consolidated findings template

| ID | Problem and affected task | Heuristic | Evaluators | Individual severity ratings | Agreed priority | Proposed change | Retest result |
|---|---|---|---|---|---|---|---|
| | | | | | | | |

Keep each evaluator's original record, merge reports that describe the same underlying problem, and discuss disagreements before assigning an agreed priority. Add a retest result after each implemented change. This table remains empty until evaluations are conducted.

## Formative inspection, December 6, 2026

A single Codex-assisted inspection applied [Nielsen's ten usability heuristics](https://www.nngroup.com/articles/ten-usability-heuristics/) and the [0–4 severity scale](https://www.nngroup.com/articles/how-to-rate-the-severity-of-usability-problems/) to the current local prototype (commit `24d5053` plus the uncommitted launcher UI changes). Evidence comes from the Compose implementation and an API 35 emulator with a 1080 × 2400 portrait display. Findings marked **code inspection** describe behavior visible in the implementation. Their effects on users are evaluator judgments.

| Heuristic | Evidence and finding | Severity | Proposed improvement |
|---|---|---:|---|
| 1. Visibility of system status | The launcher shows model setup, the current query, and the active side. The recognition path clears the drawn ink before the result arrives and leaves the prior status in place while recognition runs (**code inspection**). A pause can look like a lost stroke. | 2 | Show “Recognizing…” when recognition starts and replace it with the result. |
| 2. Match between system and real world | App names and installed icons are familiar. “Hand: Auto (Left)” appears even before calibration, when the side comes from prior placement or stroke position (**emulator and code inspection**). “Hand” can imply the app knows which hand is holding the phone. | 2 | Label the control “Suggestions” or “Placement” and state whether Auto follows drawing or calibrated tilt. |
| 3. User control and freedom | Manual Left and Right, Delete, and Clear are available. Clear discards the whole query immediately, without a way to restore it (**code inspection**). | 2 | Provide a brief Undo action after Clear. |
| 4. Consistency and standards | “More” in the header opens settings, while “More apps (1/2)” beneath the arc changes pages (**emulator**). The similar labels perform different actions. | 1 | Use “Settings” for the header menu and reserve app-specific wording for paging. |
| 5. Error prevention | A pointer-down within an occupied wedge goes to the app selector. A longer movement that begins there fails the tap check and never becomes handwriting (**code inspection**). A user can lose part of a letter while drawing near the results. | 2 | Distinguish a stationary tap from a drawing movement before deciding how to use the gesture. |
| 6. Recognition rather than recall | Icons and labels make results recognizable. The idle hint tells the user to draw a letter but gives no examples of a name prefix or an intent keyword (**emulator**). Intent search is hard to discover from the screen alone. | 2 | Provide a short example such as “Try ‘cal’ or ‘food’.” |
| 7. Flexibility and efficiency of use | Scrub and Delete offer two correction methods. Delete, Clear, and results follow the chosen side, but switching sides manually starts at the top of the screen (**emulator**). Whether that control requires a regrip is unverified. | 2 | Test a placement shortcut beside the arc with both hands. |
| 8. Aesthetic and minimalist design | The canvas is mostly open, but Delete and Clear appear active on the empty start screen, when there is no query or pending ink to correct (**emulator and code inspection**). | 1 | Disable correction actions while they have nothing to act on. |
| 9. Help users recognize, diagnose, and recover from errors | A rejected stroke preserves the query and prompts a retry. When recognition accepts the wrong letter, the user can delete it and redraw, but gets no alternative candidates (**code inspection**). A repeatedly confused letter may take several attempts. | 2 | Offer a small set of available alternative letters for the most recent recognition. |
| 10. Help and documentation | The idle hint says “Scribble to delete.” It does not demonstrate the expected motion, and More has no general gesture help entry (**emulator and code inspection**). | 2 | Add a short, replayable example of drawing one letter and scrubbing to delete. |

The ratings are provisional. The highest-impact follow-up is to check whether strokes starting on the arc are often lost during actual one-handed use. Also check whether people understand Auto before calibration and can reach the placement override without changing grip. Phone reach, real handwriting and hand switching require a separate hands-on pass. This inspection supplies no participant data or per-user error rates.

Four supporting emulator checks passed during this inspection. They exercised drawing outside the former drawing panel, scrub and clear, the `food` intent search and fixture launch, and arc paging, manual mirroring and selection. These checks used injected input. A fresh model-download failure, real hand changes, and the diagnostics export flow were outside this inspection.
