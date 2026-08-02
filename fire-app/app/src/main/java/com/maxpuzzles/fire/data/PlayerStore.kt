package com.maxpuzzles.fire.data

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.text.Normalizer
import java.util.Locale
import java.util.UUID

data class PlayerProfile(
    val id: String,
    val name: String,
    val writingHand: WritingHand = WritingHand.RIGHT,
    val coins: Int = 0,
    val puzzlesCompleted: Int = 0,
    val cometPoints: Int = 0,
)

/**
 * Local-first persistence shared by every Fire module.
 *
 * Values are namespaced by profile so a child switch cannot leak progress. Small summaries live
 * in SharedPreferences and Android's backup/device-transfer channel; sampled handwriting trails
 * and session snapshots are bounded to keep launch reads predictable on older Fire tablets.
 */
class PlayerStore(context: Context) {
    private val preferences: SharedPreferences =
        context.getSharedPreferences("max_puzzles_players", Context.MODE_PRIVATE)

    var soundEnabled: Boolean
        get() = preferences.getBoolean(KEY_SOUND, true)
        set(value) = preferences.edit().putBoolean(KEY_SOUND, value).apply()

    var soundEffectsVolume: Float
        get() = preferences.getFloat(KEY_SOUND_VOLUME, 0.55f).coerceIn(0f, 1f)
        set(value) = preferences.edit().putFloat(KEY_SOUND_VOLUME, value.coerceIn(0f, 1f)).apply()

    var voiceEnabled: Boolean
        get() = if (preferences.contains(KEY_VOICE)) {
            preferences.getBoolean(KEY_VOICE, true)
        } else {
            // Older Fire builds used one switch for both feedback and speech.
            soundEnabled
        }
        set(value) = preferences.edit().putBoolean(KEY_VOICE, value).apply()

    var voiceVolume: Float
        get() = preferences.getFloat(KEY_VOICE_VOLUME, 0.9f).coerceIn(0f, 1f)
        set(value) = preferences.edit().putFloat(KEY_VOICE_VOLUME, value.coerceIn(0f, 1f)).apply()

    var musicEnabled: Boolean
        get() = preferences.getBoolean(KEY_MUSIC, true)
        set(value) = preferences.edit().putBoolean(KEY_MUSIC, value).apply()

    var musicVolume: Float
        get() = preferences.getFloat(KEY_MUSIC_VOLUME, 0.2f).coerceIn(0f, 1f)
        set(value) = preferences.edit().putFloat(KEY_MUSIC_VOLUME, value.coerceIn(0f, 1f)).apply()

    val hasCompletedCircuitTutorial: Boolean
        get() = preferences.getBoolean(activeKey("circuit.tutorialComplete"), false)

    fun completeCircuitTutorial() {
        preferences.edit().putBoolean(activeKey("circuit.tutorialComplete"), true).apply()
    }

    var writingLinesEnabled: Boolean
        get() = preferences.getBoolean(activeKey("writing.lines"), true)
        set(value) = preferences.edit().putBoolean(activeKey("writing.lines"), value).apply()

    var writingScalePercent: Int
        get() = preferences.getInt(activeKey("writing.scale"), 100).coerceIn(70, 140)
        set(value) = preferences.edit().putInt(activeKey("writing.scale"), value.coerceIn(70, 140)).apply()

    var stylusOnly: Boolean
        get() = preferences.getBoolean(activeKey("writing.stylusOnly"), false)
        set(value) = preferences.edit().putBoolean(activeKey("writing.stylusOnly"), value).apply()

    val hasCompletedOnboarding: Boolean
        get() = preferences.getBoolean(KEY_ONBOARDED, false)

    val activeProfileId: String?
        get() = preferences.getString(KEY_ACTIVE_ID, null)

    fun profiles(): List<PlayerProfile> {
        val ids = preferences.getStringSet(KEY_PROFILE_IDS, emptySet()).orEmpty()
        return ids.mapNotNull(::loadProfile).sortedBy { it.name.lowercase() }
    }

    fun activeProfile(): PlayerProfile? = activeProfileId?.let(::loadProfile)

    @Synchronized
    fun createProfile(rawName: String, writingHand: WritingHand = WritingHand.RIGHT): PlayerProfile {
        val name = sanitizeName(rawName)
        require(name.isNotEmpty())
        require(isProfileNameAvailable(name))
        val profile = PlayerProfile(UUID.randomUUID().toString(), name, writingHand)
        val ids = preferences.getStringSet(KEY_PROFILE_IDS, emptySet()).orEmpty().toMutableSet()
        ids += profile.id
        preferences.edit()
            .putStringSet(KEY_PROFILE_IDS, ids)
            .putString(KEY_ACTIVE_ID, profile.id)
            .putBoolean(KEY_ONBOARDED, true)
            .apply()
        saveProfile(profile)
        return profile
    }

    fun selectProfile(id: String) {
        if (loadProfile(id) != null) preferences.edit().putString(KEY_ACTIVE_ID, id).apply()
    }

    fun renameActive(rawName: String): Boolean {
        val profile = activeProfile() ?: return false
        val name = sanitizeName(rawName)
        if (name.isNotEmpty() && isProfileNameAvailable(name, profile.id)) {
            saveProfile(profile.copy(name = name))
            return true
        }
        return false
    }

    fun isProfileNameAvailable(rawName: String, excludingId: String? = null): Boolean {
        val candidate = sanitizeName(rawName)
        if (candidate.isEmpty()) return false
        return profiles().none { profile ->
            profile.id != excludingId && normalizedProfileName(profile.name) == normalizedProfileName(candidate)
        }
    }

    private fun normalizedProfileName(value: String): String =
        Normalizer.normalize(value.trim(), Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "")
            .lowercase(Locale.UK)

    fun setWritingHand(hand: WritingHand) {
        val profile = activeProfile() ?: return
        saveProfile(profile.copy(writingHand = hand))
    }

    @Synchronized
    fun deleteProfile(id: String): Boolean {
        val ids = preferences.getStringSet(KEY_PROFILE_IDS, emptySet()).orEmpty().toMutableSet()
        if (id !in ids || ids.size <= 1) return false
        ids -= id
        val editor = preferences.edit().putStringSet(KEY_PROFILE_IDS, ids)
        preferences.all.keys.filter { it.startsWith("profile.$id.") }.forEach(editor::remove)
        if (activeProfileId == id) editor.putString(KEY_ACTIVE_ID, ids.first())
        editor.apply()
        return true
    }

    fun recordCompletedPuzzle(coins: Int) {
        val profile = activeProfile() ?: return
        saveProfile(
            profile.copy(
                coins = (profile.coins + coins).coerceAtLeast(0),
                puzzlesCompleted = profile.puzzlesCompleted + 1,
            ),
        )
    }

    fun addCometPoints(points: Int) {
        val profile = activeProfile() ?: return
        saveProfile(profile.copy(cometPoints = (profile.cometPoints + points).coerceAtLeast(0)))
    }

    // Circuit story

    fun circuitLevelRecord(chapter: Int, level: Int): CircuitLevelRecord {
        val prefix = activeKey("circuit.$chapter.$level")
        val best = preferences.getLong("$prefix.bestMs", -1L).takeIf { it >= 0L }
        return CircuitLevelRecord(
            chapter = chapter,
            level = level,
            stars = preferences.getInt("$prefix.stars", 0),
            bestTimeMillis = best,
            attempts = preferences.getInt("$prefix.attempts", 0),
        )
    }

    fun recordCircuitAttempt(
        chapter: Int,
        level: Int,
        stars: Int,
        elapsedMillis: Long,
        completed: Boolean,
    ) {
        val old = circuitLevelRecord(chapter, level)
        val prefix = activeKey("circuit.$chapter.$level")
        val best = if (completed) {
            old.bestTimeMillis?.let { minOf(it, elapsedMillis) } ?: elapsedMillis
        } else {
            old.bestTimeMillis
        }
        preferences.edit()
            .putInt("$prefix.stars", maxOf(old.stars, if (completed) stars.coerceIn(1, 3) else 0))
            .putInt("$prefix.attempts", old.attempts + 1)
            .apply {
                if (best != null) putLong("$prefix.bestMs", best)
            }
            .apply()
    }

    fun circuitTotalStars(): Int =
        (1..10).sumOf { chapter -> (1..7).sumOf { level -> circuitLevelRecord(chapter, level).stars } }

    fun isCircuitLevelUnlocked(chapter: Int, level: Int): Boolean {
        if (chapter == 1 && level == 1) return true
        if (level > 1) return circuitLevelRecord(chapter, level - 1).stars > 0
        return chapter > 1 && circuitLevelRecord(chapter - 1, 7).stars > 0
    }

    // Dot-to-Dot

    fun completedDotPuzzleIds(): Set<String> =
        preferences.getStringSet(activeKey("dot.completed"), emptySet()).orEmpty()

    fun markDotPuzzleComplete(id: String): Boolean {
        val wasNew = id !in completedDotPuzzleIds()
        val ids = completedDotPuzzleIds().toMutableSet().apply { add(id) }
        preferences.edit().putStringSet(activeKey("dot.completed"), ids).apply()
        return wasNew
    }

    fun dotInteractionMode(): String =
        preferences.getString(activeKey("dot.interactionMode"), DotInteractionMode.TAP.name)
            ?: DotInteractionMode.TAP.name

    fun setDotInteractionMode(mode: DotInteractionMode) {
        preferences.edit().putString(activeKey("dot.interactionMode"), mode.name).apply()
    }

    fun dotProgress(puzzleId: String, mode: String): Int =
        preferences.getInt(activeKey("dot.progress.$mode.$puzzleId"), 0)

    fun saveDotProgress(puzzleId: String, mode: String, index: Int) {
        preferences.edit().putInt(activeKey("dot.progress.$mode.$puzzleId"), index.coerceAtLeast(0)).apply()
    }

    fun clearDotProgress(puzzleId: String, mode: String) {
        preferences.edit().remove(activeKey("dot.progress.$mode.$puzzleId")).apply()
    }

    fun colouredDotRegions(puzzleId: String): Set<String> =
        preferences.getStringSet(activeKey("dot.colour.$puzzleId"), emptySet()).orEmpty()

    fun saveColouredDotRegions(puzzleId: String, regions: Set<Int>) {
        preferences.edit()
            .putStringSet(activeKey("dot.colour.$puzzleId"), regions.map(Int::toString).toSet())
            .apply()
    }

    fun resetDotColouring(puzzleId: String) {
        preferences.edit()
            .remove(activeKey("dot.colour.$puzzleId"))
            .remove(activeKey("dot.colour.strokes.$puzzleId"))
            .apply()
    }

    fun dotColourStrokes(puzzleId: String): List<DotColourStroke> {
        val raw = preferences.getString(activeKey("dot.colour.strokes.$puzzleId"), null)
            ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { index ->
                val item = array.getJSONObject(index)
                val points = item.getJSONArray("points")
                DotColourStroke(
                    id = item.getLong("id"),
                    regionID = item.getInt("region"),
                    swatchID = item.getInt("swatch"),
                    normalizedLineWidth = item.optDouble("width", 0.032).toFloat(),
                    points = (0 until points.length()).map { pointIndex ->
                        val point = points.getJSONArray(pointIndex)
                        NormalizedPoint(point.getDouble(0).toFloat(), point.getDouble(1).toFloat())
                    },
                )
            }
        }.getOrDefault(emptyList()).let(DotColourStrokeSampler::bounded)
    }

    fun saveDotColourStrokes(puzzleId: String, strokes: List<DotColourStroke>) {
        val encoded = JSONArray()
        DotColourStrokeSampler.bounded(strokes).forEach { stroke ->
            encoded.put(
                JSONObject()
                    .put("id", stroke.id)
                    .put("region", stroke.regionID)
                    .put("swatch", stroke.swatchID)
                    .put("width", stroke.normalizedLineWidth)
                    .put(
                        "points",
                        JSONArray().apply {
                            stroke.points.forEach { point -> put(JSONArray().put(point.x).put(point.y)) }
                        },
                    ),
            )
        }
        preferences.edit().putString(activeKey("dot.colour.strokes.$puzzleId"), encoded.toString()).apply()
    }

    // Comet Writer

    fun writingAttempts(): List<WritingAttempt> =
        jsonArray(activeKey("writing.attempts")).mapNotNull(::decodeWritingAttempt)

    fun recordWritingAttempt(attempt: WritingAttempt) {
        val bounded = (writingAttempts() + attempt).takeLast(MAX_ATTEMPTS)
        preferences.edit().putString(activeKey("writing.attempts"), encodeWritingAttempts(bounded)).apply()
        addCometPoints(attempt.pointsEarned)
    }

    fun bestWritingScore(character: String): Int? =
        writingAttempts().filter { it.character == character }.maxOfOrNull(WritingAttempt::score)

    fun masteryForCharacter(character: String): MasteryLevel {
        val scores = writingAttempts().filter { it.character == character }.map(WritingAttempt::score)
        val best = scores.maxOrNull() ?: return MasteryLevel.NEW
        return when {
            best >= 92 && scores.count { it >= 85 } >= 2 -> MasteryLevel.MASTERED
            best >= 80 -> MasteryLevel.SECURE
            else -> MasteryLevel.PRACTISING
        }
    }

    // Star Speller

    fun spellingAttempts(): List<SpellingAttempt> =
        jsonArray(activeKey("spelling.attempts")).mapNotNull(::decodeSpellingAttempt)

    fun recordSpellingAttempt(attempt: SpellingAttempt) {
        val bounded = (spellingAttempts() + attempt).takeLast(MAX_SPELLING_ATTEMPTS)
        preferences.edit().putString(activeKey("spelling.attempts"), encodeSpellingAttempts(bounded)).apply()
    }

    fun spellingMastery(word: String): MasteryLevel {
        val attempts = spellingAttempts().filter { it.word.equals(word, ignoreCase = true) }
        if (attempts.isEmpty()) return MasteryLevel.NEW
        val recent = attempts.sortedByDescending(SpellingAttempt::timestamp).take(3)
        return when {
            recent.size == 3 && recent.all { it.wasSuccessful && it.errorCount == 0 && it.hintUses == 0 } ->
                MasteryLevel.MASTERED
            recent.count(SpellingAttempt::wasSuccessful) >= 2 &&
                recent.sumOf { it.errorCount + it.hintUses } <= 1 -> MasteryLevel.SECURE
            else -> MasteryLevel.PRACTISING
        }
    }

    fun adaptiveWords(allowed: List<String>, count: Int): List<String> {
        val unique = allowed.distinctBy { it.trim().lowercase() }
            .filter { it.trim().isNotEmpty() && it.trim().lowercase().length != 2 }
        if (unique.isEmpty()) return emptyList()
        val attempts = spellingAttempts()
        val byWord = attempts.groupBy { it.word.trim().lowercase() }
        val rotation = attempts.size % unique.size
        val rotated = unique.drop(rotation) + unique.take(rotation)
        val sourceOrder = rotated.mapIndexed { index, word -> word.trim().lowercase() to index }.toMap()
        val ranked = rotated.sortedWith { left, right ->
            val leftRecords = byWord[left.trim().lowercase()].orEmpty()
            val rightRecords = byWord[right.trim().lowercase()].orEmpty()
            val masteryComparison = spellingMastery(left).ordinal.compareTo(spellingMastery(right).ordinal)
            if (masteryComparison != 0) return@sortedWith masteryComparison
            fun support(records: List<SpellingAttempt>) = records.takeLast(3)
                .sumOf { it.errorCount * 2 + it.hintUses + if (it.wasSuccessful) 0 else 3 }
            val supportComparison = support(rightRecords).compareTo(support(leftRecords))
            if (supportComparison != 0) return@sortedWith supportComparison
            val lastComparison = (leftRecords.maxOfOrNull(SpellingAttempt::timestamp) ?: 0L)
                .compareTo(rightRecords.maxOfOrNull(SpellingAttempt::timestamp) ?: 0L)
            if (lastComparison != 0) return@sortedWith lastComparison
            sourceOrder.getValue(left.trim().lowercase()).compareTo(sourceOrder.getValue(right.trim().lowercase()))
        }
        val target = count.coerceAtLeast(1)
        return List(target) { ranked[it % ranked.size] }
    }

    fun hasStartedStarSpeller(): Boolean =
        preferences.getBoolean(activeKey("starSpeller.hasStarted"), false)

    fun markStarSpellerStarted() {
        preferences.edit().putBoolean(activeKey("starSpeller.hasStarted"), true).apply()
    }

    fun activeSpellingSession(): ActiveSpellingSession? {
        val raw = preferences.getString(activeKey("spelling.session"), null) ?: return null
        return runCatching {
            val json = JSONObject(raw)
            ActiveSpellingSession(
                group = json.getString("group"),
                words = json.getJSONArray("words").strings(),
                currentIndex = json.getInt("index"),
                score = json.getInt("score"),
                readyForHandwriting = json.optBoolean("handwriting"),
            ).takeIf { session ->
                session.words.none { it.trim().lowercase().length == 2 }
            }
        }.getOrNull()
    }

    fun saveSpellingSession(session: ActiveSpellingSession?) {
        if (session == null) {
            preferences.edit().remove(activeKey("spelling.session")).apply()
            return
        }
        val json = JSONObject()
            .put("group", session.group)
            .put("words", JSONArray(session.words))
            .put("index", session.currentIndex)
            .put("score", session.score)
            .put("handwriting", session.readyForHandwriting)
        preferences.edit().putString(activeKey("spelling.session"), json.toString()).apply()
    }

    // Custom family words

    fun customWords(): List<CustomWord> =
        jsonArray(activeKey("customWords")).mapNotNull(::decodeCustomWord)

    fun recordingFilesForProfile(profileId: String): List<String> =
        jsonArray("profile.$profileId.customWords")
            .mapNotNull(::decodeCustomWord)
            .mapNotNull(CustomWord::recordingFile)

    fun addCustomWord(rawWord: String, context: String? = null): Boolean {
        val word = rawWord.lowercase().filter { it in 'a'..'z' }
        if (word.length !in 1..MAX_CUSTOM_WORD_LENGTH) return false
        val existing = customWords()
        if (existing.size >= MAX_CUSTOM_WORDS || existing.any { it.text.equals(word, true) }) return false
        saveCustomWords(existing + CustomWord(
            text = word,
            context = context?.trim()?.take(MAX_CONTEXT_SENTENCE_LENGTH)?.takeIf(String::isNotEmpty),
        ))
        return true
    }

    fun updateCustomWord(word: CustomWord) {
        val sanitized = word.copy(
            context = word.context?.trim()?.take(MAX_CONTEXT_SENTENCE_LENGTH)?.takeIf(String::isNotEmpty),
        )
        saveCustomWords(customWords().map { if (it.id == word.id) sanitized else it })
    }

    fun deleteCustomWord(id: String): String? {
        val old = customWords()
        val removed = old.firstOrNull { it.id == id } ?: return null
        saveCustomWords(old.filterNot { it.id == id })
        return removed.recordingFile
    }

    // Parent timer

    fun hasParentPasscode(): Boolean = preferences.contains(KEY_PASSCODE_HASH)

    fun setParentPasscode(passcode: String): Boolean {
        if (passcode.length != 4 || !passcode.all(Char::isDigit)) return false
        preferences.edit().putString(KEY_PASSCODE_HASH, passcodeHash(passcode)).apply()
        return true
    }

    fun verifyParentPasscode(passcode: String): Boolean =
        preferences.getString(KEY_PASSCODE_HASH, null) == passcodeHash(passcode)

    fun playTimerState(): PlayTimerState? {
        val minutes = preferences.getInt(KEY_TIMER_MINUTES, 0)
        if (minutes <= 0) return null
        return PlayTimerState(
            limitMinutes = minutes,
            startedAtMillis = preferences.getLong(KEY_TIMER_STARTED, System.currentTimeMillis()),
            consumedBeforeStartMillis = preferences.getLong(KEY_TIMER_CONSUMED, 0L),
        )
    }

    fun startPlayTimer(minutes: Int) {
        require(minutes in 5..180)
        preferences.edit()
            .putInt(KEY_TIMER_MINUTES, minutes)
            .putLong(KEY_TIMER_STARTED, System.currentTimeMillis())
            .putLong(KEY_TIMER_CONSUMED, 0L)
            .apply()
    }

    fun removePlayTimer() {
        preferences.edit()
            .remove(KEY_TIMER_MINUTES)
            .remove(KEY_TIMER_STARTED)
            .remove(KEY_TIMER_CONSUMED)
            .apply()
    }

    fun clearAll() = preferences.edit().clear().apply()

    private fun loadProfile(id: String): PlayerProfile? {
        val name = preferences.getString("profile.$id.name", null) ?: return null
        return PlayerProfile(
            id = id,
            name = name,
            writingHand = runCatching {
                WritingHand.valueOf(preferences.getString("profile.$id.hand", WritingHand.RIGHT.name)!!)
            }.getOrDefault(WritingHand.RIGHT),
            coins = preferences.getInt("profile.$id.coins", 0),
            puzzlesCompleted = preferences.getInt("profile.$id.puzzles", 0),
            cometPoints = preferences.getInt("profile.$id.cometPoints", 0),
        )
    }

    private fun saveProfile(profile: PlayerProfile) {
        preferences.edit()
            .putString("profile.${profile.id}.name", profile.name)
            .putString("profile.${profile.id}.hand", profile.writingHand.name)
            .putInt("profile.${profile.id}.coins", profile.coins)
            .putInt("profile.${profile.id}.puzzles", profile.puzzlesCompleted)
            .putInt("profile.${profile.id}.cometPoints", profile.cometPoints)
            .apply()
    }

    private fun activeKey(suffix: String): String =
        "profile.${activeProfileId ?: "guest"}.$suffix"

    private fun jsonArray(key: String): List<JSONObject> {
        val array = runCatching { JSONArray(preferences.getString(key, "[]")) }.getOrNull() ?: return emptyList()
        return (0 until array.length()).mapNotNull { array.optJSONObject(it) }
    }

    private fun decodeWritingAttempt(json: JSONObject): WritingAttempt? = runCatching {
        val breakdown = json.getJSONObject("breakdown")
        WritingAttempt(
            id = json.getString("id"),
            profileId = json.getString("profileId"),
            character = json.getString("character"),
            assistance = TraceAssistance.valueOf(json.getString("assistance")),
            score = json.getInt("score"),
            pointsEarned = json.optInt("points", (json.getInt("score") / 10).coerceAtLeast(1)),
            breakdown = ScoreBreakdown(
                breakdown.getInt("path"),
                breakdown.getInt("formation"),
                breakdown.getInt("lines"),
                breakdown.getInt("smooth"),
                breakdown.getInt("solo"),
            ),
            trace = json.optJSONArray("trace")?.let { points ->
                (0 until points.length()).mapNotNull { index ->
                    points.optJSONArray(index)?.let { NormalizedPoint(it.getDouble(0).toFloat(), it.getDouble(1).toFloat()) }
                }
            }.orEmpty(),
            corrections = json.optJSONArray("corrections")?.strings()?.toSet().orEmpty(),
            mode = runCatching {
                WritingMissionMode.valueOf(json.optString("mode", WritingMissionMode.GUIDED.name))
            }.getOrDefault(WritingMissionMode.GUIDED),
            timestamp = json.getLong("timestamp"),
        )
    }.getOrNull()

    private fun encodeWritingAttempts(attempts: List<WritingAttempt>): String = JSONArray().apply {
        attempts.forEach { attempt ->
            put(
                JSONObject()
                    .put("id", attempt.id)
                    .put("profileId", attempt.profileId)
                    .put("character", attempt.character)
                    .put("assistance", attempt.assistance.name)
                    .put("score", attempt.score)
                    .put("points", attempt.pointsEarned)
                    .put("mode", attempt.mode.name)
                    .put("breakdown", JSONObject()
                        .put("path", attempt.breakdown.pathAccuracy)
                        .put("formation", attempt.breakdown.formation)
                        .put("lines", attempt.breakdown.linePlacement)
                        .put("smooth", attempt.breakdown.smoothness)
                        .put("solo", attempt.breakdown.independence))
                    .put("trace", JSONArray(attempt.trace.map { JSONArray(listOf(it.x, it.y)) }))
                    .put("corrections", JSONArray(attempt.corrections.toList()))
                    .put("timestamp", attempt.timestamp),
            )
        }
    }.toString()

    private fun decodeSpellingAttempt(json: JSONObject): SpellingAttempt? = runCatching {
        val legacyFirstTry = json.optBoolean("firstTry", false)
        SpellingAttempt(
            id = json.getString("id"),
            profileId = json.getString("profileId"),
            word = json.getString("word"),
            checkAttempts = json.optInt("checks", if (legacyFirstTry) 1 else 2).coerceAtLeast(1),
            errorCount = json.optInt("errors", if (legacyFirstTry) 0 else 1).coerceAtLeast(0),
            hintUses = json.optInt("hints", 0).coerceAtLeast(0),
            wasSuccessful = json.optBoolean("success", true),
            points = json.optInt("points", 0).coerceAtLeast(0),
            timestamp = json.getLong("timestamp"),
        )
    }.getOrNull()

    private fun encodeSpellingAttempts(attempts: List<SpellingAttempt>): String = JSONArray().apply {
        attempts.forEach { attempt ->
            put(
                JSONObject()
                    .put("id", attempt.id)
                    .put("profileId", attempt.profileId)
                    .put("word", attempt.word)
                    .put("checks", attempt.checkAttempts)
                    .put("errors", attempt.errorCount)
                    .put("hints", attempt.hintUses)
                    .put("success", attempt.wasSuccessful)
                    .put("points", attempt.points)
                    .put("timestamp", attempt.timestamp),
            )
        }
    }.toString()

    private fun decodeCustomWord(json: JSONObject): CustomWord? = runCatching {
        CustomWord(
            id = json.getString("id"),
            text = json.getString("text"),
            context = json.optString("context").takeIf(String::isNotEmpty),
            recordingFile = json.optString("recording").takeIf(String::isNotEmpty),
        )
    }.getOrNull()

    private fun saveCustomWords(words: List<CustomWord>) {
        val json = JSONArray(words.map {
            JSONObject()
                .put("id", it.id)
                .put("text", it.text)
                .put("context", it.context ?: "")
                .put("recording", it.recordingFile ?: "")
        })
        preferences.edit().putString(activeKey("customWords"), json.toString()).apply()
    }

    private fun JSONArray.strings(): List<String> =
        (0 until length()).mapNotNull { optString(it).takeIf(String::isNotEmpty) }

    private fun passcodeHash(passcode: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest("$PASSCODE_SALT:$passcode".toByteArray())
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun sanitizeName(raw: String): String = raw.trim().take(MAX_NAME_LENGTH)

    companion object {
        const val MAX_NAME_LENGTH = 24
        const val MAX_CUSTOM_WORD_LENGTH = 10
        const val MAX_CUSTOM_WORDS = 100
        const val MAX_CONTEXT_SENTENCE_LENGTH = 160
        private const val MAX_ATTEMPTS = 300
        private const val MAX_SPELLING_ATTEMPTS = 500
        private const val KEY_PROFILE_IDS = "profile_ids"
        private const val KEY_ACTIVE_ID = "active_profile_id"
        private const val KEY_ONBOARDED = "onboarded"
        private const val KEY_SOUND = "sound_enabled"
        private const val KEY_SOUND_VOLUME = "sound_effects_volume"
        private const val KEY_VOICE = "voice_enabled"
        private const val KEY_VOICE_VOLUME = "voice_volume"
        private const val KEY_MUSIC = "music_enabled"
        private const val KEY_MUSIC_VOLUME = "music_volume"
        private const val KEY_PASSCODE_HASH = "parent_passcode_hash"
        private const val KEY_TIMER_MINUTES = "timer_minutes"
        private const val KEY_TIMER_STARTED = "timer_started"
        private const val KEY_TIMER_CONSUMED = "timer_consumed"
        private const val PASSCODE_SALT = "max-puzzles-parent-gate-v1"
    }
}
