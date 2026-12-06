# In Your Hand

An Android prototype for searching launchable apps by drawing letters. See `docs/CLAUDE_HANDOFF.md` for product intent and `PLAN.md` for current progress and limitations.

## Build and run

Install JDK 17 and Android SDK platform 35. Set `JAVA_HOME` and `ANDROID_HOME`, connect an Android device with USB debugging enabled, then run:

```sh
./gradlew assembleDebug testDebugUnitTest lintDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.inyourhand/.MainActivity
```

The English handwriting model requires a network connection for its first download. After it is available, drawing recognition runs on the device. Draw on the open canvas; controls and suggestions receive taps in their own areas. Usage access, diagnostic logging and CSV export are available from Settings. Usage access is optional. To enable automatic hand switching, choose **Settings → Calibrate automatic switching**, then capture each hand while holding still. The app stores the two phone orientations locally and switches after a sustained, confident sensor reading; it will reject calibration if the angles are too similar. Phone angle is only a proxy for the hand, so results may vary with posture and cannot distinguish identical orientations. Without calibration, Auto uses the first substantial stroke as a position hint and keeps that side for the search. The placement control shows the active side and lets you choose Auto, Left or Right; manual choices persist. Intent search uses a bundled on-device text model and precomputed vectors for a curated list of apps. It computes label/category vectors for other installed apps and retains a fixed-vocabulary fallback. Similarity may need tuning during evaluation. Diagnostic logging is optional. Settings can export the latest session or the complete log, both with local launch-history aggregates. Older events recorded before session-specific exports remain available in the complete log. When logging is enabled, Settings provides explicit controls for marking the last recognized letter or launched app as incorrect. Suggestion-area taps are a limited proxy for misses, not a ground-truth error measure.

The bundled model source, license and checksum are listed in `app/src/main/assets/MODEL_LICENSE.txt`. To regenerate the curated vectors, use Python 3.11 with `mediapipe==1.2.3` and run `python tools/generate_embeddings.py`.

Suggestions appear with their app icons in a four-slot arc at the chosen side of the screen; tap an occupied segment to launch its app. When more matches are available, **More apps** cycles through them. Delete and Clear are placed below the suggestions and move with the selected side. Use Placement below the suggestions to choose Auto, Left, or Right. After Clear, Undo clear briefly restores the query. Change letter appears when the recognizer has alternatives for the last letter. Settings → Gesture help shows replayable drawing and scrub examples. In a short window such as landscape or with larger text, suggestions switch to a scrollable list so labels and touch targets remain usable. Long labels may be abbreviated; accessibility services can read the complete name.

## Emulator launch fixture

`app/src/androidTest/assets/emulator_apps.json` describes a sample launch target. The Android test APK supplies the matching `A Sample Launch` activity, so it must be installed on the emulator before the launcher can discover it. Build both APKs with `./gradlew assembleDebug assembleDebugAndroidTest`, then install them on the emulator:

```sh
adb -s emulator-5554 install -r app/build/outputs/apk/debug/app-debug.apk
adb -s emulator-5554 install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb -s emulator-5554 shell am start -n com.inyourhand/.MainActivity
```

Select **A Sample Launch** from the app's suggestions to open the sample screen. Its position depends on launch history; drawing its name can also find it. The automated `EmulatorLaunchTest` reads the JSON, verifies the target is visible, and taps it through the launcher.

## Model-download recovery test

With the Android emulator and the API 35 Google APIs ARM64 system image installed, run `tools/test_model_recovery.sh` after building the debug APK. The script creates a disposable virtual device, checks the offline timeout and retry after reconnecting, then removes the device. Set `IYH_TEST_EMULATOR_PORT` to an unused even-numbered emulator port if 5560 is occupied.

For an end-to-end semantic launch check, build `:fixture-meals:assembleDebug` and install `fixtures/meals/build/outputs/apk/debug/fixture-meals-debug.apk` on the emulator. The test-only app is named **Meals sample**. `EmulatorSemanticFlowTest` draws `food`, checks that this uncatalogued app appears through its semantic embedding, and opens it. Its package is separate from the real launcher and it does not need to be installed on a phone.

To exercise automatic hand calibration and both switch directions with simulated emulator sensor readings, build the debug and Android-test APKs and run `tools/test_hand_switching.sh`. The script defaults to `emulator-5554`; set `IYH_EMULATOR_SERIAL` to select another running emulator. It restores the emulator's original acceleration and the test restores existing calibration preferences. Simulated readings do not validate real hand-held accuracy.
