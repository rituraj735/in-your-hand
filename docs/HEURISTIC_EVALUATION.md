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
