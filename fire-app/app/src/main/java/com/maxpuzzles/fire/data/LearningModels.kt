package com.maxpuzzles.fire.data

import java.util.UUID

enum class WritingHand(val title: String) {
    LEFT("Left"),
    RIGHT("Right"),
}

enum class TraceAssistance(val title: String, val instruction: String) {
    FOLLOW_GLOW("Follow Glow", "Stay on the comet trail."),
    CONNECT_STARS("Connect Stars", "Fly through each star in order."),
    FLY_SOLO("Fly Solo", "Start anywhere and write it in your own size."),
}

enum class MasteryLevel(val title: String) {
    NEW("New"),
    PRACTISING("Practising"),
    SECURE("Secure"),
    MASTERED("Mastered"),
}

enum class WritingMissionMode {
    GUIDED,
    RECALL,
    WORD,
    PHONICS,
    ALIEN_MAIL,
    FLIGHT_SCHOOL,
    PAPER_TRANSFER,
    DAILY_MISSION,
}

data class NormalizedPoint(val x: Float, val y: Float)

data class ScoreBreakdown(
    val pathAccuracy: Int,
    val formation: Int,
    val linePlacement: Int,
    val smoothness: Int,
    val independence: Int,
) {
    val total: Int
        get() = pathAccuracy + formation + linePlacement + smoothness + independence
}

data class WritingAttempt(
    val id: String = UUID.randomUUID().toString(),
    val profileId: String,
    val character: String,
    val assistance: TraceAssistance,
    val score: Int,
    val pointsEarned: Int = (score / 10).coerceAtLeast(1),
    val breakdown: ScoreBreakdown,
    val trace: List<NormalizedPoint>,
    val corrections: Set<String> = emptySet(),
    val mode: WritingMissionMode = WritingMissionMode.GUIDED,
    val timestamp: Long = System.currentTimeMillis(),
)

data class SpellingAttempt(
    val id: String = UUID.randomUUID().toString(),
    val profileId: String,
    val word: String,
    val checkAttempts: Int,
    val errorCount: Int,
    val hintUses: Int,
    val wasSuccessful: Boolean,
    val points: Int,
    val timestamp: Long = System.currentTimeMillis(),
) {
    val firstTry: Boolean
        get() = wasSuccessful && errorCount == 0 && hintUses == 0
}

data class CustomWord(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val context: String? = null,
    val recordingFile: String? = null,
)

data class CircuitLevelRecord(
    val chapter: Int,
    val level: Int,
    val stars: Int,
    val bestTimeMillis: Long?,
    val attempts: Int,
)

data class ActiveSpellingSession(
    val group: String,
    val words: List<String>,
    val currentIndex: Int,
    val score: Int,
    val readyForHandwriting: Boolean,
)

data class PlayTimerState(
    val limitMinutes: Int,
    val startedAtMillis: Long,
    val consumedBeforeStartMillis: Long = 0,
) {
    fun remainingMillis(now: Long = System.currentTimeMillis()): Long =
        (limitMinutes * 60_000L - consumedBeforeStartMillis - (now - startedAtMillis))
            .coerceAtLeast(0)
}
