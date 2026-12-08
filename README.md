# In Your Hand

In Your Hand is an Android research prototype for finding and launching installed apps with one hand. Draw letters to search by app name (for example, `cal` for Calendar) or by intent (`food` for a delivery app). Suggestions appear in a curved menu on the selected side of the screen. The app runs as a regular Android activity.

## Build and run

1. Clone this repository and open it in Android Studio, or use the included Gradle wrapper. Install JDK 17 and Android SDK Platform 35 with Platform Tools. The app runs on Android 12 (API 31) or later.
2. Start an Android emulator or connect a device with USB debugging enabled. If more than one target is connected, use `adb devices` and add `-s SERIAL` to the install and launch commands.
3. From the repository root, with `JAVA_HOME` and `ANDROID_HOME` set and `adb` on your PATH, run:

   ```sh
   ./gradlew assembleDebug testDebugUnitTest lintDebug
   adb install -r app/build/outputs/apk/debug/app-debug.apk
   adb shell am start -n com.inyourhand/.MainActivity
   ```

The English handwriting model needs an internet connection on first launch. Drawing recognition and intent ranking run on the device after setup. Usage access and local diagnostic logging are optional.

## Try the prototype

- Draw one letter at a time, pause briefly, and tap a result to launch it. **More apps** pages through additional suggestions. Short windows and larger text use a scrollable list.
- To remove the last letter, keep your thumb down and scrub back and forth, or tap **Delete**. **Clear** removes the query and briefly offers **Undo clear**. **Change letter** appears when the recognizer supplies alternative candidates. Replay examples via **Settings → Gesture help**.
- Use **Placement** to choose **Left**, **Right**, or **Auto**. Auto can follow initial stroke position or calibrated tilt. To try tilt, choose **Settings → Calibrate automatic switching** and capture your left and right grips. Similar phone orientations can be difficult to distinguish.
- For intent search, install an app relevant to the query. The test fixture below provides a repeatable `food` example on the emulator.

## Code structure

| Path | Responsibility |
|---|---|
| [Android app module](app/) | Kotlin and Jetpack Compose app, manifest, dependencies, and Android resources. |
| [MainActivity.kt](app/src/main/java/com/inyourhand/MainActivity.kt) | Launcher screen, touch input, ML Kit model setup and recognition, app discovery and launch, and user settings. |
| [Gestures.kt](app/src/main/java/com/inyourhand/Gestures.kt), [GestureHelp.kt](app/src/main/java/com/inyourhand/GestureHelp.kt) | Scrub detection, letter-candidate filtering, and the replayable gesture guide. |
| [SuggestionArc.kt](app/src/main/java/com/inyourhand/SuggestionArc.kt), [Placement.kt](app/src/main/java/com/inyourhand/Placement.kt), [HandSwitching.kt](app/src/main/java/com/inyourhand/HandSwitching.kt) | Arc rendering and touch targets, placement from stroke position, and optional sensor calibration. |
| [Ranking.kt](app/src/main/java/com/inyourhand/Ranking.kt), [SemanticSearch.kt](app/src/main/java/com/inyourhand/SemanticSearch.kt), [IntentMatching.kt](app/src/main/java/com/inyourhand/IntentMatching.kt) | Ranking by name, use history, and intent. MediaPipe embeds queries on device and compares them with app vectors. Fixed intent matches provide a fallback. |
| [Diagnostics.kt](app/src/main/java/com/inyourhand/Diagnostics.kt) | Optional local session logging and CSV export. Tap diagnostics are a proxy for possible misses. |
| [Model assets](app/src/main/assets/), [tools](tools/) | Bundled text embedder, curated app vectors, vector generation, and scripts for emulator checks. |
| [Unit tests](app/src/test/), [Android tests](app/src/androidTest/), [Meals fixture](fixtures/meals/) | Ranking and gesture tests, Android interaction tests, and a separate installable app used to verify semantic launch. |
| [Project docs](docs/) | Prototype rationale, handoff, and the two formative heuristic inspections. |

## Verification

For a repeatable end-to-end check on an API 35 emulator, build and install the app, test APK, and Meals fixture:

```sh
./gradlew assembleDebug assembleDebugAndroidTest :fixture-meals:assembleDebug
adb -s emulator-5554 install -r app/build/outputs/apk/debug/app-debug.apk
adb -s emulator-5554 install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb -s emulator-5554 install -r fixtures/meals/build/outputs/apk/debug/fixture-meals-debug.apk
adb -s emulator-5554 shell am instrument -w com.inyourhand.test/androidx.test.runner.AndroidJUnitRunner
```

Replace `emulator-5554` with your emulator serial as needed. The test APK provides **A Sample Launch** for basic launches. The **Meals sample** fixture has no literal or fixed association with `food` and exercises semantic retrieval. The ordinary emulator suite skips phone-specific checks and the opt-in sensor simulation.

- [Model recovery script](tools/test_model_recovery.sh) uses a disposable API 35 Google APIs ARM64 emulator to verify download failure, retry, and offline use after setup. Set `IYH_TEST_EMULATOR_PORT` to an unused even port if 5560 is occupied.
- [Hand-switching test script](tools/test_hand_switching.sh) sends simulated sensor readings to a running emulator and checks that the arc switches both ways after calibration. Set `IYH_EMULATOR_SERIAL` to override the default serial.
- [Model provenance and checksum](app/src/main/assets/MODEL_LICENSE.txt) identify the bundled text model. To regenerate the curated vectors, use Python 3.11 with `mediapipe==1.2.3` and run `python tools/generate_embeddings.py`.

## Evaluation and limitations

Three formative inspection passes applied Nielsen’s ten heuristics using a Codex-assisted walkthrough, source inspection, and supporting emulator and phone checks. The first pass informed changes to recognition feedback, correction controls, gesture help, and suggestion placement. The second pass identified fast scrub gestures as a remaining reliability issue. These findings describe the inspected flows. Independent human evaluator ratings, real-thumb reach, and real-grip switching are still pending. Semantic ranking was checked with a small curated fixture and remains sensitive to the installed apps and wording of the query.

See the [heuristic evaluation worksheet](docs/HEURISTIC_EVALUATION.md) for findings and evidence, and [PLAN.md](PLAN.md) for verification history. The project is distributed under the [Apache 2.0 license](LICENSE).
