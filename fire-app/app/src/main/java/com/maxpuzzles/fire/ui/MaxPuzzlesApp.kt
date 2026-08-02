package com.maxpuzzles.fire.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.maxpuzzles.fire.R
import com.maxpuzzles.fire.data.PlayerStore
import com.maxpuzzles.fire.data.ProgressPdf
import com.maxpuzzles.fire.game.AdvancedCircuitPuzzle
import com.maxpuzzles.fire.game.CircuitPdf
import com.maxpuzzles.fire.ui.screens.CircuitModuleScreen
import com.maxpuzzles.fire.ui.screens.CometWriterParityModuleScreen
import com.maxpuzzles.fire.ui.screens.DotToDotParityModuleScreen
import com.maxpuzzles.fire.ui.screens.AppSplashScreen
import com.maxpuzzles.fire.ui.screens.HubScreen
import com.maxpuzzles.fire.ui.screens.MissionControlScreen
import com.maxpuzzles.fire.ui.screens.OnboardingScreen
import com.maxpuzzles.fire.ui.screens.ProfilePickerScreen
import com.maxpuzzles.fire.ui.screens.PlayTimerExpiredScreen
import com.maxpuzzles.fire.ui.screens.SettingsScreen
import com.maxpuzzles.fire.ui.screens.StarSpellerModuleScreen
import kotlinx.coroutines.delay

private enum class Destination {
    SPLASH,
    ONBOARDING,
    PROFILES,
    HUB,
    SETTINGS,
    MISSION_CONTROL,
    CIRCUIT,
    DOT_TO_DOT,
    STAR_SPELLER,
    COMET_WRITER,
}

@Composable
fun MaxPuzzlesApp() {
    val context = LocalContext.current
    val store = remember { PlayerStore(context.applicationContext) }
    var revision by remember { mutableIntStateOf(0) }
    var backgroundMusicPaused by remember { mutableStateOf(false) }
    var pendingPrintPuzzle by remember { mutableStateOf<AdvancedCircuitPuzzle?>(null) }
    var pendingPrintBatch by remember { mutableStateOf<List<AdvancedCircuitPuzzle>?>(null) }
    var pendingPrintAnswers by remember { mutableStateOf(false) }
    var pendingCometNumber by rememberSaveable { mutableStateOf<Int?>(null) }
    val pdfLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf"),
    ) { uri ->
        val batch = pendingPrintBatch
        val puzzle = pendingPrintPuzzle
        if (uri != null && batch != null) {
            context.contentResolver.openOutputStream(uri)?.use { CircuitPdf.writeBatch(batch, pendingPrintAnswers, it) }
        } else if (uri != null && puzzle != null) {
            context.contentResolver.openOutputStream(uri)?.use { CircuitPdf.write(puzzle, it) }
        }
        pendingPrintPuzzle = null
        pendingPrintBatch = null
        pendingPrintAnswers = false
    }
    val progressPdfLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf"),
    ) { uri ->
        if (uri != null) {
            context.contentResolver.openOutputStream(uri)?.use { ProgressPdf.write(store, it) }
        }
    }
    var timerNow by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var destinationName by rememberSaveable {
        mutableStateOf(Destination.SPLASH.name)
    }
    var missionControlInitialPage by rememberSaveable { mutableStateOf("OVERVIEW") }
    var missionControlSkipGate by rememberSaveable { mutableStateOf(false) }
    var missionControlReturnName by rememberSaveable { mutableStateOf(Destination.SETTINGS.name) }
    var profilePickerCanGoBack by rememberSaveable { mutableStateOf(false) }
    val destination = Destination.entries.firstOrNull { it.name == destinationName } ?: Destination.HUB
    val activeProfile = remember(revision) { store.activeProfile() }
    val profiles = remember(revision) { store.profiles() }
    val soundEnabled = remember(revision) { store.soundEnabled }
    val soundVolume = remember(revision) { store.soundEffectsVolume }
    val voiceEnabled = remember(revision) { store.voiceEnabled }
    val voiceVolume = remember(revision) { store.voiceVolume }
    val musicEnabled = remember(revision) { store.musicEnabled }
    val musicVolume = remember(revision) { store.musicVolume }
    val timerState = remember(revision) { store.playTimerState() }
    val timerExpired = timerState?.remainingMillis(timerNow) == 0L
    val playTimerStatus = when {
        timerState == null -> "No time limit"
        timerExpired -> "Time is up"
        else -> "${((timerState.remainingMillis(timerNow) + 59_999L) / 60_000L).coerceAtLeast(1)} min remaining"
    }

    LaunchedEffect(timerState) {
        while (timerState != null && timerState.remainingMillis() > 0L) {
            delay(1_000)
            timerNow = System.currentTimeMillis()
        }
    }

    BackgroundMusic(
        track = when (destination) {
            Destination.SPLASH, Destination.ONBOARDING, Destination.PROFILES, Destination.HUB, Destination.SETTINGS,
            Destination.MISSION_CONTROL -> R.raw.hub_music
            else -> R.raw.game_music
        },
        enabled = musicEnabled && !backgroundMusicPaused,
        volume = musicVolume,
    )

    fun navigate(next: Destination) {
        destinationName = next.name
    }

    BackHandler(
        enabled = destination !in listOf(Destination.SPLASH, Destination.ONBOARDING, Destination.HUB) &&
            !(destination == Destination.PROFILES && !profilePickerCanGoBack),
    ) {
        navigate(
            when (destination) {
                Destination.PROFILES, Destination.SETTINGS, Destination.MISSION_CONTROL, Destination.CIRCUIT,
                Destination.DOT_TO_DOT, Destination.STAR_SPELLER, Destination.COMET_WRITER -> Destination.HUB
                else -> Destination.HUB
            },
        )
    }

    when (destination) {
        Destination.SPLASH -> AppSplashScreen {
            navigate(
                when {
                    !store.hasCompletedOnboarding || store.profiles().isEmpty() -> Destination.ONBOARDING
                    store.profiles().size > 1 -> Destination.PROFILES.also { profilePickerCanGoBack = false }
                    else -> Destination.HUB
                },
            )
        }
        Destination.ONBOARDING -> OnboardingScreen { name ->
            store.createProfile(name)
            revision++
            profilePickerCanGoBack = false
            navigate(Destination.PROFILES)
        }
        Destination.PROFILES -> ProfilePickerScreen(
            profiles = profiles,
            activeId = store.activeProfileId,
            canGoBack = profilePickerCanGoBack,
            onSelect = {
                store.selectProfile(it)
                revision++
                navigate(Destination.HUB)
            },
            onAdd = { name, hand ->
                store.createProfile(name, hand)
                revision++
                navigate(Destination.HUB)
            },
            onBack = { navigate(Destination.HUB) },
        )
        Destination.HUB -> HubScreen(
            profile = activeProfile,
            playTimerStatus = playTimerStatus,
            onProfiles = {
                profilePickerCanGoBack = true
                navigate(Destination.PROFILES)
            },
            onPlayTimer = {
                missionControlInitialPage = "TIMER"
                missionControlSkipGate = false
                missionControlReturnName = Destination.HUB.name
                navigate(Destination.MISSION_CONTROL)
            },
            onSettings = { navigate(Destination.SETTINGS) },
            onCircuit = { navigate(Destination.CIRCUIT) },
            onDotToDot = { navigate(Destination.DOT_TO_DOT) },
            onStarSpeller = { navigate(Destination.STAR_SPELLER) },
            onCometWriter = { navigate(Destination.COMET_WRITER) },
        )
        Destination.SETTINGS -> SettingsScreen(
            profile = activeProfile,
            soundEnabled = soundEnabled,
            soundVolume = soundVolume,
            voiceEnabled = voiceEnabled,
            voiceVolume = voiceVolume,
            musicEnabled = musicEnabled,
            musicVolume = musicVolume,
            playTimerStatus = playTimerStatus,
            onSoundChanged = { store.soundEnabled = it; revision++ },
            onSoundVolumeChanged = { store.soundEffectsVolume = it; revision++ },
            onVoiceChanged = { store.voiceEnabled = it; revision++ },
            onVoiceVolumeChanged = { store.voiceVolume = it; revision++ },
            onMusicChanged = { store.musicEnabled = it; revision++ },
            onMusicVolumeChanged = { store.musicVolume = it; revision++ },
            onRename = { name -> store.renameActive(name).also { if (it) revision++ } },
            onPlayTimer = {
                missionControlInitialPage = "TIMER"
                missionControlSkipGate = false
                missionControlReturnName = Destination.SETTINGS.name
                navigate(Destination.MISSION_CONTROL)
            },
            onMissionControl = {
                missionControlInitialPage = "OVERVIEW"
                missionControlSkipGate = false
                missionControlReturnName = Destination.SETTINGS.name
                navigate(Destination.MISSION_CONTROL)
            },
            onClearData = {
                store.clearAll()
                revision++
                navigate(Destination.ONBOARDING)
            },
            onBack = { navigate(Destination.HUB) },
        )
        Destination.MISSION_CONTROL -> MissionControlScreen(
            store = store,
            initialPage = missionControlInitialPage,
            skipGate = missionControlSkipGate,
            onDataChanged = { revision++ },
            onExportPdf = {
                progressPdfLauncher.launch("Max Puzzles - ${store.activeProfile()?.name ?: "Progress"}.pdf")
            },
            onBack = {
                navigate(Destination.entries.firstOrNull { it.name == missionControlReturnName } ?: Destination.HUB)
            },
        )
        Destination.CIRCUIT -> CircuitModuleScreen(
            store = store,
            soundEnabled = soundEnabled,
            soundVolume = soundVolume,
            musicEnabled = musicEnabled,
            onMusicChanged = { store.musicEnabled = it; revision++ },
            onBackgroundMusicPaused = { backgroundMusicPaused = it },
            onPuzzleComplete = {
                store.recordCompletedPuzzle(it)
                revision++
            },
            onPrintPuzzle = { puzzle ->
                pendingPrintPuzzle = puzzle
                pdfLauncher.launch("Max Puzzles - ${puzzle.settings.name}.pdf")
            },
            onPrintBatch = { puzzles, answers ->
                pendingPrintBatch = puzzles
                pendingPrintAnswers = answers
                pdfLauncher.launch("Max Puzzles - Circuit Challenge Worksheets.pdf")
            },
            onBack = { navigate(Destination.HUB) },
        )
        Destination.DOT_TO_DOT -> DotToDotParityModuleScreen(
            store = store,
            voiceEnabled = voiceEnabled,
            voiceVolume = voiceVolume,
            soundEffectsEnabled = soundEnabled,
            soundEffectsVolume = soundVolume,
            onPuzzleComplete = {
                store.recordCompletedPuzzle(10)
                revision++
            },
            onPractiseNumber = { number ->
                pendingCometNumber = number
                navigate(Destination.COMET_WRITER)
            },
            onBack = { navigate(Destination.HUB) },
        )
        Destination.STAR_SPELLER -> StarSpellerModuleScreen(
            store = store,
            voiceEnabled = voiceEnabled,
            voiceVolume = voiceVolume,
            soundEffectsEnabled = soundEnabled,
            soundEffectsVolume = soundVolume,
            onVoiceChanged = { store.voiceEnabled = it; revision++ },
            onPuzzleComplete = {
                store.recordCompletedPuzzle(10)
                revision++
            },
            onManageWords = {
                missionControlInitialPage = "WORDS"
                missionControlSkipGate = false
                missionControlReturnName = Destination.STAR_SPELLER.name
                navigate(Destination.MISSION_CONTROL)
            },
            onProgress = {
                missionControlInitialPage = "OVERVIEW"
                missionControlSkipGate = false
                missionControlReturnName = Destination.STAR_SPELLER.name
                navigate(Destination.MISSION_CONTROL)
            },
            onBack = { navigate(Destination.HUB) },
        )
        Destination.COMET_WRITER -> CometWriterParityModuleScreen(
            store = store,
            voiceEnabled = voiceEnabled,
            voiceVolume = voiceVolume,
            startingCharacter = pendingCometNumber?.toString(),
            onPuzzleComplete = {
                store.recordCompletedPuzzle(10)
                revision++
            },
            onStartingCharacterFinished = pendingCometNumber?.let {
                {
                    pendingCometNumber = null
                    navigate(Destination.DOT_TO_DOT)
                }
            },
            onMissionControl = { initialPage ->
                missionControlInitialPage = initialPage
                missionControlSkipGate = true
                missionControlReturnName = Destination.COMET_WRITER.name
                navigate(Destination.MISSION_CONTROL)
            },
            onBack = {
                if (pendingCometNumber != null) {
                    pendingCometNumber = null
                    navigate(Destination.DOT_TO_DOT)
                } else {
                    navigate(Destination.HUB)
                }
            },
        )
    }

    if (timerExpired && destination !in listOf(
            Destination.SPLASH,
            Destination.ONBOARDING,
            Destination.PROFILES,
            Destination.MISSION_CONTROL,
        )
    ) {
        PlayTimerExpiredScreen(
            verifyPasscode = store::verifyParentPasscode,
            onStartTimer = { minutes ->
                store.startPlayTimer(minutes)
                timerNow = System.currentTimeMillis()
                revision++
            },
            onRemoveTimer = {
                store.removePlayTimer()
                timerNow = System.currentTimeMillis()
                revision++
            },
            onRecoverPasscode = {
                missionControlInitialPage = "TIMER"
                missionControlSkipGate = false
                missionControlReturnName = destination.name
                navigate(Destination.MISSION_CONTROL)
            },
        )
    }
}
