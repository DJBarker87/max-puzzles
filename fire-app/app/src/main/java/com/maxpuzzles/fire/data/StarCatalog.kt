package com.maxpuzzles.fire.data

import android.content.Context
import org.json.JSONObject

private fun isTwoLetterWord(word: String): Boolean =
    word.trim().lowercase().length == 2

enum class StarPracticeGroup(val title: String, val subtitle: String) {
    STARTER("Starter sounds", "Phonics · Start here"),
    SOUND_PATTERNS("Sound patterns", "Phonics · Growing"),
    TRICKY("Tricky words", "Exception words · Challenge"),
    DAYS("Days of the week", "Calendar words · Challenge"),
    MIXED("Mixed challenge", "All Year 1 · Adaptive"),
    CUSTOM("My words", "Grown-up list · Adaptive"),
}

data class StarWordLibrary(
    val groups: Map<StarPracticeGroup, List<String>>,
    val contexts: Map<String, String>,
) {
    fun words(group: StarPracticeGroup, customWords: List<String>): List<String> =
        (if (group == StarPracticeGroup.CUSTOM) customWords else groups[group].orEmpty())
            .filterNot(::isTwoLetterWord)

    fun context(word: String): String? = contexts[word.trim().lowercase()]

    fun displayForm(word: String): String =
        if (groups[StarPracticeGroup.DAYS].orEmpty().any { it.equals(word.trim(), ignoreCase = true) }) {
            word.trim().uppercase()
        } else {
            word.trim()
        }

    fun spokenPrompt(word: String, customContext: String? = null): String {
        StarSpellerPolicy.oneLetterSoundDescription(word)?.let { return "Spell $it." }
        val context = StarSpellerPolicy.sanitizedContext(customContext ?: context(word))
        return buildString {
            append("Spell the word ${word.trim()}.")
            if (context != null) append(" $context")
        }
    }
}

object StarSpellerPolicy {
    const val POINTS_PER_WORD = 100
    const val POINTS_PER_HINT = 10
    const val MAXIMUM_HINT_USES = POINTS_PER_WORD / POINTS_PER_HINT

    private val exampleWords = mapOf(
        'b' to "ball", 'c' to "cat", 'd' to "dog", 'e' to "egg", 'f' to "fish",
        'g' to "goat", 'h' to "hat", 'j' to "jam", 'k' to "kite", 'l' to "leg",
        'm' to "moon", 'n' to "nest", 'o' to "octopus", 'p' to "pig", 'q' to "queen",
        'r' to "rocket", 's' to "sun", 't' to "tap", 'u' to "umbrella", 'v' to "van",
        'w' to "web", 'x' to "box", 'y' to "yellow", 'z' to "zip",
    )

    fun points(hintUses: Int): Int =
        (POINTS_PER_WORD - hintUses.coerceAtLeast(0) * POINTS_PER_HINT).coerceAtLeast(0)

    fun canUseAnotherHint(hintUses: Int): Boolean = hintUses < MAXIMUM_HINT_USES

    fun oneLetterSoundDescription(word: String): String? {
        val cleaned = word.trim().lowercase()
        if (cleaned.length != 1 || cleaned == "a" || cleaned == "i") return null
        val letter = cleaned.single()
        val example = exampleWords[letter] ?: return null
        val location = if (letter == 'x') "at the end of" else "at the start of"
        return "the one-letter sound $location $example"
    }

    /** Reject bare graphemes in family-authored context so TTS never turns /k/ into "see". */
    fun sanitizedContext(context: String?): String? {
        val cleaned = context?.trim()?.takeIf(String::isNotEmpty) ?: return null
        cleaned.forEachIndexed { index, character ->
            val lower = character.lowercaseChar()
            if (lower !in 'b'..'z' || lower == 'i') return@forEachIndexed
            fun connected(offset: Int): Boolean {
                val adjacentIndex = index + offset
                if (adjacentIndex !in cleaned.indices) return false
                val adjacent = cleaned[adjacentIndex]
                if (adjacent.isLetter()) return true
                if (adjacent != '\'' && adjacent != '’') return false
                val beyond = adjacentIndex + offset
                return beyond in cleaned.indices && cleaned[beyond].isLetter()
            }
            if (!connected(-1) && !connected(1)) return null
        }
        return cleaned
    }
}

object StarCatalog {
    @Volatile
    private var cached: StarWordLibrary? = null

    fun load(context: Context): StarWordLibrary =
        cached ?: synchronized(this) {
            cached ?: context.assets.open("star_words.json").bufferedReader().use { reader ->
                val root = JSONObject(reader.readText())
                val groups = root.getJSONObject("groups")
                val contexts = root.getJSONObject("contexts")
                StarWordLibrary(
                    groups = mapOf(
                        StarPracticeGroup.STARTER to groups.getJSONArray("starter").strings().filterNot(::isTwoLetterWord),
                        StarPracticeGroup.SOUND_PATTERNS to groups.getJSONArray("soundPatterns").strings().filterNot(::isTwoLetterWord),
                        StarPracticeGroup.TRICKY to groups.getJSONArray("tricky").strings().filterNot(::isTwoLetterWord),
                        StarPracticeGroup.DAYS to groups.getJSONArray("days").strings().filterNot(::isTwoLetterWord),
                        StarPracticeGroup.MIXED to groups.getJSONArray("mixed").strings().filterNot(::isTwoLetterWord),
                    ),
                    contexts = contexts.keys().asSequence().associateWith(contexts::getString),
                ).also { library ->
                    check(library.groups.getValue(StarPracticeGroup.MIXED).none(::isTwoLetterWord))
                    cached = library
                }
            }
        }

    fun hintLetters(word: String, typedCount: Int): Set<Char> {
        val normalized = word.trim().lowercase()
        if (typedCount !in normalized.indices) return emptySet()
        val correct = normalized[typedCount]
        val alphabet = ('a'..'z').toList()
        val correctIndex = alphabet.indexOf(correct)
        if (correctIndex < 0) return emptySet()
        val choices = linkedSetOf(correct)
        var offset = 5 + (typedCount * 7) % alphabet.size
        while (choices.size < 3) {
            choices += alphabet[(correctIndex + offset) % alphabet.size]
            offset += 7
        }
        return choices
    }

    private fun org.json.JSONArray.strings(): List<String> =
        (0 until length()).map(::getString)

}
