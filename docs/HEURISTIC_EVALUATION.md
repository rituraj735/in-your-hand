# Heuristic evaluation

Each evaluator should inspect independently before the results are combined. Use the same app build and note the phone model, Android version, chosen hand, and whether usage access was granted. The proposed pool is three to five evaluators.

## Tasks

1. Draw a prefix to find and launch an installed app, such as Maps.
2. Draw an intent, such as `food`, to find and launch an installed relevant app. Record the app chosen and whether it was in the bundled catalog.
3. Correct a recognized letter with the scrub gesture and finish the search.
4. Use the app one-handed and check the position and reachability of suggestions in Auto, Left and Right modes.
5. Draw an unrecognized stroke, observe the feedback, and recover while keeping the existing query.
6. Open Settings, decline usage access, and continue searching. If logging is enabled, use Settings to mark an incorrect last letter or the last opened app. Export the latest session or the complete optional log from Settings.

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

## Changes after the first inspection

| Findings | Change | Follow-up question for hands-on evaluation |
|---|---|---|
| 1 and 5. Recognition status and stroke routing | Ink stays visible during recognition and the status shows “Recognizing…”. A movement beginning over an occupied wedge can become handwriting once it passes the touch movement threshold. A stationary tap still opens the app. | Can users draw naturally across the arc and tell when a letter is still being processed? |
| 2, 4 and 7. Placement and labels | Placement now sits below the suggestions and explains whether Auto follows drawing or calibrated tilt. Settings and More apps have distinct labels. | Can users find and reach Placement with either hand, and do they understand what Auto uses? |
| 3 and 8. Correction controls | Clear offers a six-second Undo when there is text to restore. Delete and Clear are disabled when there is no text or pending ink. | Do users notice Undo in time and understand when the correction controls are available? |
| 6 and 10. Discoverability and help | The blank search shows two example queries. Settings includes replayable drawing and scrub demonstrations. | Can a new user discover intent search and learn the scrub gesture without prompting? |
| 9. Recovery from wrong letters | Change letter offers up to three other letters when the recognizer supplies alternatives. | Do the alternatives help users recover from letters that are repeatedly misrecognized? |

## Second formative inspection, December 6, 2026

This follow-up reviewed the revised prototype against the same ten heuristics and 0–4 severity scale. The inspected build was local commit `c1fc089` plus the uncommitted UI and scrub changes (debug APK SHA-256 `b470b1c3d13fce2ef078afe749c27a804e748e5a1dc732af8b3674647286ce28`). Evidence includes the running API 35 emulator, source inspection, the latest recorded OnePlus NE2211 checks, and the project owner's report that the previous scrub revision still entered a letter. This was one follow-up inspection with supporting automated input. Severity ratings concern remaining issues and are provisional.

Seven fresh emulator checks passed in 42 seconds. They covered gesture help, handwriting and correction, Undo, arc drawing and selection, intent launch, placement stability, and preservation of the query after activity recreation. The emulator's UI hierarchy also confirmed that the two correction controls are disabled on the empty screen. The monitored phone results are from the preceding scrub-fix session on this APK.

| Heuristic | Finding on the revised build | Remaining severity |
|---|---|---:|
| 1. Visibility of system status | Source inspection shows that ink stays visible and “Recognizing…” is announced as status while inference runs. After Clear, the status returns to the general drawing hint while the Undo control appears separately. A brief “Search cleared” message would make the result easier to notice. | 1 |
| 2. Match between system and real world | Placement names the side and describes whether Auto uses drawing or calibrated tilt. The calibration dialog explains that similar angles may look alike to the phone. Whether first-time users understand those modes remains open. | 0 in this inspection |
| 3. User control and freedom | The emulator restored a cleared query through Undo and deleted a letter using scrub. Direct Delete remains available. The Undo window is six seconds, and its timing has yet to be assessed with users. | 0 in this inspection |
| 4. Consistency and standards | Settings opens configuration and help. More apps pages through results. The labels now point to distinct actions. | 0 in this inspection |
| 5. Error prevention | A scrub starting on a populated wedge routed to drawing, and a separate tap opened the app. The project owner reported that an earlier scrub revision entered a letter. On the latest APK, a compact injected scrub passed on the OnePlus with more samples, while a faster injection along the same path missed. A missed scrub can still enter handwriting recognition. | 2 |
| 6. Recognition rather than recall | The idle screen offers a name example and an intent example. The `food` task surfaced and opened the Meals fixture, whose name does not contain the query. The example improves visibility of the feature, and its discoverability with new users remains open. | 0 in this inspection |
| 7. Flexibility and efficiency of use | Manual side selection is next to the result arc and mirrors the options. Scrub offers a shortcut and Delete provides a direct route. Reach and ease of switching while holding the phone need hands-on validation. | 0 in this inspection |
| 8. Aesthetic and minimalist design | Correction buttons are visibly disabled when there is no query or pending ink. The idle hints leave the drawing surface open. | 0 in this inspection |
| 9. Help users recognize, diagnose, and recover from errors | The implementation offers Change letter when alternative candidates exist and preserves the query after a rejected stroke. If scrub is accepted as handwriting, the status reports the resulting letter without a specific recovery hint. A scrub on an empty query also reports “Last character removed” even though the query was already empty. Prefer contextual feedback and keep Delete available as a clear fallback. | 2 (same scrub issue as row 5, plus a minor feedback defect) |
| 10. Help and documentation | The evaluator could open, replay, and dismiss Gesture help. Its animation shows a continuous scrub, but the text omits that cue. Add “Keep your thumb down” and show how a short back-and-forth motion should look. | 1 |

A rating of 0 means the original issue was not found in the inspected flow. It does not measure user performance or establish that the heuristic has been met in every context. Count the scrub failure under rows 5 and 9 once when aggregating findings. The next evaluation priority is to observe the owner's normal scrub, capture whether it is continuous, and see if it deletes without adding a character. The separate two-hand reach and Auto calibration tasks still require a person holding the phone.
