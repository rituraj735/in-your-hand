# Project instructions

- Read `docs/CLAUDE_HANDOFF.md` and `PLAN.md` before implementation. Record decisions, verification, and blockers in `PLAN.md`.
- Use Kotlin and Jetpack Compose. Keep the app a normal launchable activity without registering HOME.
- Keep recognition and semantic inference on device after model setup. Do not add a generative model to the launch path.
- Preserve the query when recognition fails and support deletion. Handle unavailable models and denied usage access.
- Keep ranking weights centralized and ranking logic testable. Store usage and diagnostic data locally and make diagnostics optional.
- Run `./gradlew assembleDebug testDebugUnitTest lintDebug`. Run `./gradlew connectedDebugAndroidTest` when a device is available for Android integration changes.
- Verify gesture input, placement, and launching on a target device. Report checks that could not be run.
