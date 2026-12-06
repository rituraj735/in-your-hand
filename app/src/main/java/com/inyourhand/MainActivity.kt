package com.inyourhand

import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.provider.Settings
import android.os.Process
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ApplicationInfo
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.core.view.WindowCompat
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.vision.digitalink.recognition.DigitalInkRecognition
import com.google.mlkit.vision.digitalink.recognition.DigitalInkRecognitionModel
import com.google.mlkit.vision.digitalink.recognition.DigitalInkRecognitionModelIdentifier
import com.google.mlkit.vision.digitalink.recognition.DigitalInkRecognizerOptions
import com.google.mlkit.vision.digitalink.recognition.Ink
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume
import java.util.Locale

class MainActivity : ComponentActivity() {
    private var apps by mutableStateOf<List<LaunchableApp>>(emptyList())

    override fun onResume() {
        super.onResume()
        apps = loadApps()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = true
        setContent {
            var message by remember { mutableStateOf("") }
            MaterialTheme {
                LauncherScreen(apps, message, onLaunch = { app ->
                    try {
                        startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                            .setClassName(app.packageName, app.className).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        message = ""
                        true
                    } catch (exception: ActivityNotFoundException) {
                        message = "This app is no longer available."
                        apps = loadApps()
                        false
                    } catch (exception: SecurityException) {
                        message = "This app cannot be opened."
                        apps = loadApps()
                        false
                    }
                })
            }
        }
    }

    private fun loadApps(): List<LaunchableApp> {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        @Suppress("DEPRECATION")
        return packageManager.queryIntentActivities(intent, PackageManager.MATCH_ALL)
            .filter { it.activityInfo.packageName != packageName }
            .map {
                val label = it.loadLabel(packageManager).toString()
                val category = ApplicationInfo.getCategoryTitle(this, it.activityInfo.applicationInfo.category)?.toString().orEmpty()
                LaunchableApp(label, it.activityInfo.packageName, it.activityInfo.name, "$label $category".trim())
            }
            .sortedBy { it.label.lowercase(Locale.ROOT) }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalComposeUiApi::class)
@Composable
private fun LauncherScreen(apps: List<LaunchableApp>, launchMessage: String, onLaunch: (LaunchableApp) -> Boolean) {
    val context = LocalContext.current
    val preferences = remember { context.getSharedPreferences("launcher", android.content.Context.MODE_PRIVATE) }
    var hand by remember { mutableStateOf(preferences.getString("hand", "auto") ?: "auto") }
    var inferredRight by rememberSaveable { mutableStateOf(preferences.getBoolean("auto_right", true)) }
    var autoSideLocked by rememberSaveable { mutableStateOf(false) }
    var calibration by remember { mutableStateOf(HandCalibration.load(preferences)) }
    val handDetector = remember(calibration) { calibration?.let(::HandSwitchDetector) }
    var calibrationOpen by remember { mutableStateOf(false) }
    var calibrationStep by remember { mutableIntStateOf(0) }
    var capturePhase by remember { mutableIntStateOf(0) }
    var calibrationLeft by remember { mutableStateOf<GravityVector?>(null) }
    var calibrationMessage by remember { mutableStateOf("") }
    var calibrationSamples by remember { mutableStateOf<MutableList<GravityVector>?>(null) }
    var touchingArc by remember { mutableStateOf(false) }
    var usageRevision by remember { mutableIntStateOf(0) }
    var launchRevision by remember { mutableIntStateOf(0) }
    val diagnostics = remember { Diagnostics(context) }
    var diagnosticsEnabled by remember { mutableStateOf(diagnostics.enabled) }
    var lastRecognizedCharacter by rememberSaveable { mutableStateOf<String?>(null) }
    var lastRecognizedSessionId by rememberSaveable { mutableStateOf<String?>(null) }
    var lastLaunchedPackage by rememberSaveable { mutableStateOf<String?>(null) }
    var lastLaunchedSessionId by rememberSaveable { mutableStateOf<String?>(null) }
    var exportSessionId by rememberSaveable { mutableStateOf<String?>(null) }
    var suggestionBounds by remember { mutableStateOf<Rect?>(null) }
    var arcActive by remember { mutableStateOf(false) }
    var suggestionHitRevision by remember { mutableIntStateOf(0) }
    var menuExpanded by remember { mutableStateOf(false) }
    var handMenuExpanded by remember { mutableStateOf(false) }
    var firstStrokeAt by remember { mutableLongStateOf(0L) }
    var status by remember { mutableStateOf("Preparing handwriting model…") }
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) {
            try {
                val csv = if (exportSessionId == null) diagnostics.csv()
                    else diagnostics.sessionCsv(exportSessionId!!) ?: throw java.io.IOException("Session unavailable")
                val stream = context.contentResolver.openOutputStream(uri)
                    ?: throw java.io.IOException("Unable to open destination")
                stream.bufferedWriter().use { it.write(csv) }
                status = "Log exported."
            } catch (_: java.io.IOException) {
                status = "Could not export log. Try another destination."
            } catch (_: SecurityException) {
                status = "Could not access the selected destination."
            }
        }
    }
    var query by rememberSaveable { mutableStateOf("") }
    var clearedQuery by rememberSaveable { mutableStateOf("") }
    var alternatives by remember { mutableStateOf<List<String>>(emptyList()) }
    var alternativesOpen by remember { mutableStateOf(false) }
    var helpOpen by remember { mutableStateOf(false) }
    LaunchedEffect(clearedQuery) {
        if (clearedQuery.isNotEmpty()) {
            delay(6000)
            clearedQuery = ""
        }
    }
    var ready by remember { mutableStateOf(false) }
    var modelDownloadFailed by remember { mutableStateOf(false) }
    var retry by remember { mutableIntStateOf(0) }
    var strokes by remember { mutableStateOf<List<List<InkPoint>>>(emptyList()) }
    var revision by remember { mutableIntStateOf(0) }
    val liveInk = remember { mutableStateListOf<InkPoint>() }
    var recognizingInk by remember { mutableStateOf<List<List<InkPoint>>>(emptyList()) }
    var busy by remember { mutableStateOf(false) }
    var drawing by remember { mutableStateOf(false) }
    var generation by remember { mutableIntStateOf(0) }
    val model = remember {
        DigitalInkRecognitionModel.builder(DigitalInkRecognitionModelIdentifier.fromLanguageTag("en-US")!!).build()
    }
    val recognizer = remember { DigitalInkRecognition.getClient(DigitalInkRecognizerOptions.builder(model).build()) }
    DisposableEffect(recognizer) { onDispose { recognizer.close() } }
    LaunchedEffect(retry) {
        ready = false
        modelDownloadFailed = false
        status = "Preparing handwriting model…"
        val downloaded = withTimeoutOrNull(30_000) {
            suspendCancellableCoroutine { continuation ->
                RemoteModelManager.getInstance().download(model, DownloadConditions.Builder().build())
                    .addOnSuccessListener { if (continuation.isActive) continuation.resume(true) }
                    .addOnFailureListener { if (continuation.isActive) continuation.resume(false) }
            }
        } ?: false
        ready = downloaded
        modelDownloadFailed = !downloaded
        status = if (downloaded) "Draw a letter. Scribble to delete."
        else "Model download failed. Check your connection and retry."
    }
    LaunchedEffect(revision, ready, busy, drawing, touchingArc) {
        if (strokes.isEmpty() || !ready || busy || drawing || touchingArc) return@LaunchedEffect
        delay(700)
        val captured = strokes
        strokes = emptyList()
        recognizingInk = captured
        run {
            val builder = Ink.builder()
            captured.forEach { stroke ->
                val inkStroke = Ink.Stroke.builder()
                stroke.forEach { inkStroke.addPoint(Ink.Point.create(it.x, it.y, it.time)) }
                builder.addStroke(inkStroke.build())
            }
            busy = true
            val requestGeneration = generation
            recognizer.recognize(builder.build())
                .addOnSuccessListener { result ->
                    if (generation == requestGeneration) {
                        val letters = letterCandidates(result.candidates.map { it.text })
                        val character = letters.firstOrNull()
                        if (character != null) {
                            diagnostics.log("recognized", character)
                            if (diagnosticsEnabled) {
                                lastRecognizedCharacter = character
                                lastRecognizedSessionId = diagnostics.activeSessionId()
                            }
                            alternatives = letters.drop(1).take(3)
                            query += character
                            status = "Added $character."
                        } else { diagnostics.log("rejected"); status = "Character not recognized. Try again." }
                    }
                    recognizingInk = emptyList()
                    busy = false
                }
                .addOnFailureListener {
                    if (generation == requestGeneration) status = "Recognition failed. Try again."
                    recognizingInk = emptyList()
                    busy = false
                }
        }
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    val onGravity by rememberUpdatedState<(GravityVector, Long) -> Unit> { reading, timestamp ->
        calibrationSamples?.add(reading)
        val detector = handDetector
        if (hand == "auto" && detector != null && !drawing && !touchingArc && !calibrationOpen && !menuExpanded && !handMenuExpanded && !helpOpen && !alternativesOpen) {
            val nextRight = detector.update(reading, timestamp, inferredRight)
            if (nextRight != inferredRight) {
                inferredRight = nextRight
                preferences.edit().putBoolean("auto_right", nextRight).apply()
            }
        } else detector?.reset()
    }
    val gravityMonitor = remember(context) { GravityMonitor(context) { reading, timestamp -> onGravity(reading, timestamp) } }
    var sensorRunning by remember { mutableStateOf(false) }
    DisposableEffect(lifecycleOwner, gravityMonitor, hand, calibrationOpen, calibration) {
        fun start() { if ((hand == "auto" && calibration != null || calibrationOpen) && !sensorRunning) sensorRunning = gravityMonitor.start() }
        fun stop() { gravityMonitor.stop(); sensorRunning = false; handDetector?.reset() }
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_START) start()
            if (event == Lifecycle.Event.ON_STOP) stop()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) start()
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer); stop() }
    }
    LaunchedEffect(capturePhase, calibrationOpen) {
        if (!calibrationOpen || capturePhase == 0) return@LaunchedEffect
        val phase = capturePhase
        delay(1600)
        val samples = mutableListOf<GravityVector>()
        calibrationSamples = samples
        delay(1400)
        calibrationSamples = null
        val result = GravityVector.average(samples)
        when {
            result == null -> calibrationMessage = "Could not get a stable reading. Hold still and try again."
            phase == 1 -> { calibrationLeft = result; calibrationStep = 1; calibrationMessage = "" }
            else -> {
                val next = calibrationLeft?.let { HandCalibration(it, result) }
                if (next == null || !next.usable()) {
                    calibrationLeft = null
                    calibrationStep = 0
                    calibrationMessage = "The two grips had nearly the same phone angle. Try again with distinct, comfortable angles."
                } else {
                    next.save(preferences)
                    calibration = next
                    hand = "auto"
                    inferredRight = true
                    autoSideLocked = false
                    preferences.edit().putString("hand", "auto").putBoolean("auto_right", true).apply()
                    calibrationOpen = false
                    status = "Automatic switching calibrated. Test both hands."
                }
            }
        }
        capturePhase = 0
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) usageRevision++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val usageManager = remember { context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager }
    val appOps = remember { context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager }
    val usageAllowed = remember(usageRevision) { appOps.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName) == AppOpsManager.MODE_ALLOWED }
    val systemUsage = remember(usageAllowed, usageRevision) {
        if (usageAllowed) {
            try {
                usageManager.queryAndAggregateUsageStats(System.currentTimeMillis() - 30L * 86_400_000, System.currentTimeMillis())
            } catch (_: SecurityException) {
                emptyMap()
            }
        } else emptyMap()
    }
    var semanticScores by remember { mutableStateOf<Map<String, Double>>(emptyMap()) }
    var semanticIndexRevision by remember { mutableIntStateOf(0) }
    val semanticSearch by produceState<SemanticSearch?>(initialValue = null) {
        var search: SemanticSearch? = null
        try {
            withContext(Dispatchers.Default) {
                search = try { SemanticSearch(context.applicationContext) } catch (_: Exception) { null }
            }
            value = search
            awaitCancellation()
        } finally {
            withContext(NonCancellable + Dispatchers.Default) { search?.close() }
        }
    }
    LaunchedEffect(semanticSearch, apps) {
        val search = semanticSearch
        if (search != null) {
            val descriptions = apps.associate { it.packageName to it.description }
            val indexed = withContext(Dispatchers.Default) {
                try { search.index(descriptions) { isActive } } catch (_: Exception) { false }
            }
            if (indexed) semanticIndexRevision++
        }
    }
    LaunchedEffect(query, semanticSearch, apps, semanticIndexRevision) {
        semanticScores = emptyMap()
        val search = semanticSearch
        if (query.length >= 3 && search != null) {
            val currentQuery = query
            semanticScores = withContext(Dispatchers.Default) {
                try { search.scores(currentQuery) } catch (_: Exception) { emptyMap() }
            }
        }
    }
    val suggestions = remember(apps, query, launchRevision, systemUsage, semanticScores) {
        val now = System.currentTimeMillis()
        val usageScores = apps.associate { app ->
            val count = preferences.getInt("count:${app.packageName}", 0)
            val last = preferences.getLong("last:${app.packageName}", 0L)
            val systemLast = systemUsage[app.packageName]?.lastTimeUsed ?: 0L
            val systemScore = if (systemLast > 0L) usageScore(1, systemLast, now) else 0.0
            app.packageName to maxOf(usageScore(count, last, now), systemScore)
        }
        rankApps(apps, query, usageScores, semanticScores)
    }
    var suggestionPage by rememberSaveable { mutableIntStateOf(0) }
    LaunchedEffect(query) { suggestionPage = 0 }
    val pageCount = maxOf(1, (suggestions.size + 3) / 4)
    val page = suggestionPage.coerceIn(0, pageCount - 1)
    val visibleSuggestions = suggestions.drop(page * 4).take(4)
    LaunchedEffect(suggestions.isEmpty()) { if (suggestions.isEmpty()) { suggestionBounds = null; arcActive = false } }
    val rightSide = hand == "right" || hand == "auto" && inferredRight
    val selectSuggestion: (LaunchableApp) -> Unit = { app ->
        suggestionHitRevision++
        diagnostics.log("suggestion_hit", app.packageName)
        if (onLaunch(app)) {
            diagnostics.log("launch", "${app.packageName},elapsed_ms=${if (firstStrokeAt == 0L) -1 else System.currentTimeMillis() - firstStrokeAt}")
            if (diagnosticsEnabled) {
                lastLaunchedPackage = app.packageName
                lastLaunchedSessionId = diagnostics.activeSessionId()
            }
            diagnostics.log("session_end", "launched")
            firstStrokeAt = 0L
            clearedQuery = ""
            autoSideLocked = false
            preferences.edit().putInt("count:${app.packageName}", preferences.getInt("count:${app.packageName}", 0) + 1)
                .putLong("last:${app.packageName}", System.currentTimeMillis()).apply()
            launchRevision++
        } else diagnostics.log("launch_failed", app.packageName)
    }
    val scrubDistance = with(LocalDensity.current) { 12.dp.toPx() }
    val placementStrokeDistance = with(LocalDensity.current) { 24.dp.toPx() }
    Box(Modifier.fillMaxSize().pointerInput(diagnosticsEnabled) {
        if (diagnosticsEnabled) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                val initialHitRevision = suggestionHitRevision
                var moved = false
                var ended = false
                do {
                    val event = awaitPointerEvent(PointerEventPass.Final)
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    if ((change.position - down.position).getDistance() > viewConfiguration.touchSlop) moved = true
                    if (!change.pressed) ended = true
                } while (change.pressed)
                val bounds = suggestionBounds
                if (ended && !moved && initialHitRevision == suggestionHitRevision &&
                    bounds != null && down.position.y >= bounds.top && down.position.y <= bounds.bottom
                ) {
                    diagnostics.log("suggestion_area_tap")
                }
            }
        }
    }) {
        val latestSuggestions by rememberUpdatedState(visibleSuggestions)
        val latestRightSide by rememberUpdatedState(rightSide)
        val latestSelect by rememberUpdatedState(selectSuggestion)
        Canvas(Modifier.fillMaxSize().background(Color.White).pointerInput(ready) {
            awaitEachGesture {
                val down = awaitFirstDown()
                val startBounds = suggestionBounds
                val startRight = latestRightSide
                val segment = if (arcActive) startBounds?.let {
                    arcSegmentAt(it, startRight, down.position.x, down.position.y)
                } else null
                val app = segment?.let { latestSuggestions.getOrNull(it) }
                if (!ready && app == null) return@awaitEachGesture

                val downAt = System.currentTimeMillis()
                val points = mutableListOf(InkPoint(down.position.x, down.position.y, down.uptimeMillis))
                var moved = false
                var completed = false
                touchingArc = app != null
                drawing = ready && app == null
                down.consume()
                try {
                    do {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (change.isConsumed) break
                        val firstNewPoint = points.size
                        for (sample in change.historical) {
                            points.add(InkPoint(sample.position.x, sample.position.y, sample.uptimeMillis))
                        }
                        points.add(InkPoint(change.position.x, change.position.y, change.uptimeMillis))
                        val newPoints = points.subList(firstNewPoint, points.size)
                        if (!moved && newPoints.any {
                            (Offset(it.x, it.y) - down.position).getDistance() > viewConfiguration.touchSlop
                        }) moved = true
                        if (ready && (app == null || moved)) {
                            drawing = true
                            liveInk.addAll(if (liveInk.isEmpty()) points else newPoints)
                        }
                        change.consume()
                        completed = !change.pressed
                    } while (!completed)
                } finally {
                    liveInk.clear()
                    drawing = false
                    touchingArc = false
                }
                if (!completed) return@awaitEachGesture
                if (app != null && segment != null && startBounds != null && !moved) {
                    val end = points.last()
                    if (arcActive && startBounds == suggestionBounds && startRight == latestRightSide &&
                        latestSuggestions.getOrNull(segment) == app &&
                        arcSegmentAt(startBounds, startRight, end.x, end.y) == segment
                    ) latestSelect(app)
                    return@awaitEachGesture
                }
                if (!ready) return@awaitEachGesture
                clearedQuery = ""
                if (firstStrokeAt == 0L) {
                    firstStrokeAt = downAt
                    diagnostics.log("session_start")
                    diagnostics.log("first_stroke")
                }
                if (isScrub(points, scrubDistance)) {
                    alternatives = emptyList()
                    recognizingInk = emptyList()
                    diagnostics.log("scrub")
                    generation++
                    strokes = emptyList()
                    query = query.dropLast(1)
                    if (query.isEmpty()) autoSideLocked = false
                    status = "Last character removed."
                    revision++
                } else {
                    val strokeLength = points.zipWithNext().sumOf { (a, b) ->
                        kotlin.math.hypot((b.x - a.x).toDouble(), (b.y - a.y).toDouble())
                    }
                    if (hand == "auto" && (calibration == null || !sensorRunning) && !autoSideLocked && strokeLength >= placementStrokeDistance) {
                        val centroid = points.map { it.x }.average().toFloat() / size.width
                        inferredRight = initialAutoSide(centroid, inferredRight)
                        preferences.edit().putBoolean("auto_right", inferredRight).apply()
                        autoSideLocked = true
                    }
                    strokes = strokes + listOf(points)
                    revision++
                }
            }
        }) {}
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(16.dp)) {
            Text("In Your Hand", style = MaterialTheme.typography.headlineSmall)
            Text(if (query.isEmpty()) "Draw to search" else query, style = MaterialTheme.typography.headlineMedium)
            Text(
                when {
                    recognizingInk.isNotEmpty() -> "Recognizing…"
                    launchMessage.isNotEmpty() -> launchMessage
                    else -> status
                },
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                style = MaterialTheme.typography.bodyMedium
            )
            if (ready && query.isEmpty()) {
                Text("Try cal for Calendar or food for delivery.", style = MaterialTheme.typography.bodySmall)
            }
            FlowRow {
                if (alternatives.isNotEmpty() && !busy && strokes.isEmpty()) {
                    TextButton(onClick = { alternativesOpen = true }) { Text("Change letter") }
                }
                Box {
                    TextButton(onClick = { menuExpanded = true }) { Text("Settings") }
                    DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                        DropdownMenuItem(text = { Text("Gesture help") }, onClick = {
                            menuExpanded = false
                            helpOpen = true
                        })
                        DropdownMenuItem(text = { Text("Calibrate automatic switching") }, onClick = {
                            menuExpanded = false
                            calibrationStep = 0
                            calibrationLeft = null
                            calibrationMessage = ""
                            capturePhase = 0
                            calibrationOpen = true
                        })
                        DropdownMenuItem(text = { Text("Usage access") }, onClick = {
                            menuExpanded = false
                            context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
                            usageRevision++
                        })
                        DropdownMenuItem(text = { Text(if (diagnosticsEnabled) "Logging on" else "Logging off") }, onClick = {
                            menuExpanded = false
                            if (diagnosticsEnabled && firstStrokeAt != 0L) diagnostics.log("session_end", "logging disabled")
                            diagnosticsEnabled = !diagnosticsEnabled
                            diagnostics.enabled = diagnosticsEnabled
                            lastRecognizedCharacter = null
                            lastRecognizedSessionId = null
                            lastLaunchedPackage = null
                            lastLaunchedSessionId = null
                            firstStrokeAt = 0L
                        })
                        if (diagnosticsEnabled && lastRecognizedCharacter != null) {
                            DropdownMenuItem(text = { Text("Mark last letter incorrect") }, onClick = {
                                diagnostics.log("recognition_error", lastRecognizedCharacter.orEmpty(), lastRecognizedSessionId)
                                lastRecognizedCharacter = null
                                lastRecognizedSessionId = null
                                menuExpanded = false
                                status = "Recognition error recorded."
                            })
                        }
                        if (diagnosticsEnabled && lastLaunchedPackage != null) {
                            DropdownMenuItem(text = { Text("Mark last app incorrect") }, onClick = {
                                diagnostics.log("wrong_app", lastLaunchedPackage.orEmpty(), lastLaunchedSessionId)
                                lastLaunchedPackage = null
                                lastLaunchedSessionId = null
                                menuExpanded = false
                                status = "Wrong app recorded."
                            })
                        }
                        val latestSessionId = diagnostics.latestSessionId()
                        if (latestSessionId != null) {
                            DropdownMenuItem(text = { Text("Export last session") }, onClick = {
                                menuExpanded = false
                                exportSessionId = latestSessionId
                                export.launch("launcher-session.csv")
                            })
                        }
                        DropdownMenuItem(text = { Text("Export log") }, onClick = {
                            menuExpanded = false
                            exportSessionId = null
                            export.launch("launcher-events.csv")
                        })
                    }
                }
            }
            if (hand == "auto" && calibration == null) {
                Text("Auto follows your first stroke. Calibrate in Settings to use tilt.", style = MaterialTheme.typography.bodySmall)
            } else if (hand == "auto" && !sensorRunning) {
                Text("Motion sensor unavailable. Auto follows your first stroke.", style = MaterialTheme.typography.bodySmall)
            } else if (hand == "auto") {
                Text("Auto follows calibrated tilt.", style = MaterialTheme.typography.bodySmall)
            }
            if (modelDownloadFailed) {
                TextButton(onClick = { retry++ }) { Text("Retry download") }
            }
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                val sideAlignment = if (rightSide) Alignment.End else Alignment.Start
                val boxAlignment = if (rightSide) Alignment.BottomEnd else Alignment.BottomStart
                val pageControlHeight = if (pageCount > 1 && suggestions.isNotEmpty()) 48.dp else 0.dp
                val radius = minOf(170.dp, maxWidth, ((maxHeight - pageControlHeight - 96.dp) / 2).coerceAtLeast(0.dp))
                val listWidth = minOf(220.dp, maxWidth)
                val largeText = LocalDensity.current.fontScale >= 1.25f
                Column(Modifier.align(boxAlignment), horizontalAlignment = sideAlignment) {
                    when {
                        suggestions.isEmpty() -> {
                            Text(if (apps.isEmpty()) "No launchable apps found." else "No matching apps.")
                        }
                        radius < 120.dp || largeText -> {
                            SideEffect { arcActive = false }
                            LazyColumn(Modifier.width(listWidth).weight(1f, fill = false)
                                .semantics { contentDescription = "App suggestions" }
                                .onGloballyPositioned { suggestionBounds = it.boundsInRoot() }) {
                                items(suggestions, key = { "${it.packageName}/${it.className}" }) { app ->
                                    TextButton(onClick = { selectSuggestion(app) }, modifier = Modifier.fillMaxWidth()) {
                                        AppIcon(app, 24.dp)
                                        Spacer(Modifier.width(8.dp))
                                        Text(app.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                        else -> {
                            SideEffect { arcActive = true }
                            SuggestionArc(visibleSuggestions, rightSide,
                                modifier = Modifier.size(radius, radius * 2)
                                    .semantics { contentDescription = "App suggestions" }
                                    .onGloballyPositioned { suggestionBounds = it.boundsInRoot() },
                                onSelect = selectSuggestion)
                            if (pageCount > 1) {
                                TextButton(onClick = { suggestionPage = (page + 1) % pageCount }) {
                                    Text("More apps (${page + 1}/$pageCount)")
                                }
                            }
                        }
                    }
                    Row {
                        val canCorrect = query.isNotEmpty() || strokes.isNotEmpty() || recognizingInk.isNotEmpty()
                        TextButton(enabled = canCorrect, onClick = {
                            diagnostics.log("delete")
                            generation++
                            query = query.dropLast(1)
                            alternatives = emptyList()
                            if (query.isEmpty()) autoSideLocked = false
                            strokes = emptyList()
                            recognizingInk = emptyList()
                            status = if (query.isEmpty()) "Draw a letter. Scribble to delete." else "Last letter deleted."
                            revision++
                        }) { Text("Delete") }
                        if (clearedQuery.isNotEmpty()) {
                            TextButton(onClick = {
                                query = clearedQuery
                                clearedQuery = ""
                                status = "Search restored."
                                diagnostics.log("undo_clear")
                            }) { Text("Undo clear") }
                        } else {
                            TextButton(enabled = canCorrect, onClick = {
                                diagnostics.log("clear")
                                if (firstStrokeAt != 0L) diagnostics.log("session_end", "cleared")
                                firstStrokeAt = 0L
                                generation++
                                clearedQuery = query
                                query = ""
                                alternatives = emptyList()
                                strokes = emptyList()
                                recognizingInk = emptyList()
                                autoSideLocked = false
                                status = "Draw a letter. Scribble to delete."
                                revision++
                            }) { Text("Clear") }
                        }
                    }
                    Box {
                        TextButton(onClick = { handMenuExpanded = true }) {
                            Text(when (hand) { "left" -> "Placement: Left"; "right" -> "Placement: Right"; else -> if (inferredRight) "Placement: Auto (Right)" else "Placement: Auto (Left)" })
                        }
                        DropdownMenu(expanded = handMenuExpanded, onDismissRequest = { handMenuExpanded = false }) {
                            listOf("auto", "left", "right").forEach { choice ->
                                DropdownMenuItem(text = { Text(choice.replaceFirstChar { it.uppercase() }) },
                                    leadingIcon = { if (choice == hand) Text("✓") else Spacer(Modifier.width(24.dp)) }, onClick = {
                                    val previousHand = hand
                                    hand = choice
                                    if (hand != "auto") inferredRight = hand == "right"
                                    else if (previousHand != "auto") inferredRight = previousHand == "right"
                                    autoSideLocked = query.isNotEmpty() || strokes.isNotEmpty() || busy || drawing
                                    preferences.edit().putString("hand", hand).putBoolean("auto_right", inferredRight).apply()
                                    handMenuExpanded = false
                                })
                            }
                        }
                    }
                }
            }
        }
        Canvas(Modifier.fillMaxSize()) {
            (recognizingInk + strokes + listOf(liveInk)).forEach { stroke ->
                stroke.zipWithNext().forEach { (a, b) ->
                    drawLine(Color(0xFF405E59), Offset(a.x, a.y), Offset(b.x, b.y), strokeWidth = 5.dp.toPx())
                }
            }
        }
        if (helpOpen) GestureHelp(onDismiss = { helpOpen = false })
        if (alternativesOpen) {
            AlertDialog(
                onDismissRequest = { alternativesOpen = false },
                title = { Text("Change last letter") },
                text = {
                    Row {
                        alternatives.forEach { letter ->
                            TextButton(onClick = {
                                query = query.dropLast(1) + letter
                                alternatives = emptyList()
                                alternativesOpen = false
                                status = "Changed last letter to $letter."
                                diagnostics.log("replace_letter", letter)
                            }) { Text(letter.uppercase(Locale.ROOT)) }
                        }
                    }
                },
                confirmButton = { TextButton(onClick = { alternativesOpen = false }) { Text("Cancel") } }
            )
        }
        if (calibrationOpen) {
            fun dismissCalibration() {
                calibrationSamples = null
                capturePhase = 0
                calibrationOpen = false
            }
            AlertDialog(
                onDismissRequest = { dismissCalibration() },
                title = { Text("Calibrate hand switching") },
                text = {
                    Column {
                        Text(if (calibrationStep == 0) "Hold the phone naturally in your left hand, tap Capture left, then hold still for 3 seconds."
                        else "Hold it naturally in your right hand, tap Capture right, then hold still for 3 seconds.")
                        Spacer(Modifier.height(8.dp))
                        Text("Switching uses phone angle and may not work when both grips have a similar angle.", style = MaterialTheme.typography.bodySmall)
                        if (!gravityMonitor.available || !sensorRunning) Text("Motion sensor unavailable. Use manual Left or Right placement.")
                        if (calibrationMessage.isNotEmpty()) Text(calibrationMessage)
                        if (capturePhase != 0) Text("Hold still…")
                    }
                },
                confirmButton = {
                    TextButton(enabled = capturePhase == 0 && sensorRunning, onClick = {
                        calibrationMessage = ""
                        capturePhase = if (calibrationStep == 0) 1 else 2
                    }) { Text(if (calibrationStep == 0) "Capture left" else "Capture right") }
                },
                dismissButton = { TextButton(onClick = { dismissCalibration() }) { Text("Cancel") } }
            )
        }
    }
}
