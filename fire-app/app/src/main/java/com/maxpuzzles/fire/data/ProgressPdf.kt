package com.maxpuzzles.fire.data

import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import java.io.OutputStream
import java.text.DateFormat
import java.util.Date

object ProgressPdf {
    fun write(store: PlayerStore, output: OutputStream) {
        val profile = store.activeProfile() ?: return
        val document = PdfDocument()
        try {
            val page = document.startPage(PdfDocument.PageInfo.Builder(900, 1_200, 1).create())
            val canvas = page.canvas
            canvas.drawColor(Color.WHITE)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(15, 15, 35)
                typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.NORMAL)
            }
            fun line(text: String, y: Float, size: Float = 20f, bold: Boolean = false) {
                paint.textSize = size
                paint.typeface = android.graphics.Typeface.create(
                    "sans-serif",
                    if (bold) android.graphics.Typeface.BOLD else android.graphics.Typeface.NORMAL,
                )
                canvas.drawText(text, 70f, y, paint)
            }
            line("Max Puzzles · Progress report", 72f, 34f, true)
            line(profile.name, 116f, 27f, true)
            line("Created ${DateFormat.getDateInstance().format(Date())}", 148f, 16f)
            paint.color = Color.rgb(55, 65, 81)
            line("${profile.puzzlesCompleted} activities complete · ${profile.coins} stars · ${profile.cometPoints} comet points", 190f)

            paint.color = Color.rgb(15, 15, 35)
            line("Comet Writer", 248f, 25f, true)
            val writing = store.writingAttempts()
            val mastered = (('a'..'z').map(Char::toString) + ('A'..'Z').map(Char::toString) + ('0'..'9').map(Char::toString))
                .count { store.masteryForCharacter(it) == MasteryLevel.MASTERED }
            line("$mastered of 62 symbols mastered · ${writing.size} recorded attempts", 282f)
            writing.takeLast(6).reversed().forEachIndexed { index, attempt ->
                line("${attempt.character}  ${attempt.score}/100  ${attempt.assistance.title}", 320f + index * 30f, 17f)
            }

            line("Star Speller", 530f, 25f, true)
            val spelling = store.spellingAttempts()
            val secureWords = spelling.map(SpellingAttempt::word).distinct().count {
                store.spellingMastery(it) in setOf(MasteryLevel.SECURE, MasteryLevel.MASTERED)
            }
            line("$secureWords words secure or mastered · ${spelling.size} recorded attempts", 564f)
            spelling.takeLast(6).reversed().forEachIndexed { index, attempt ->
                line(
                    "${attempt.word}  ${attempt.points}/100  ${attempt.errorCount} errors  ${attempt.hintUses} hints",
                    602f + index * 30f,
                    17f,
                )
            }

            line("Circuit Challenge", 812f, 25f, true)
            line("${store.circuitTotalStars()} of 210 story stars earned", 846f)
            val completedDots = store.completedDotPuzzleIds().size
            line("Dot-to-Dot Discovery", 910f, 25f, true)
            line("$completedDots of 84 pictures completed", 944f)

            paint.color = Color.rgb(75, 85, 99)
            line("Progress is stored locally on this device. Scores are practice signals, not assessments.", 1_105f, 15f)
            line("Maxi’s Mighty Mindgames", 1_140f, 15f, true)
            document.finishPage(page)
            document.writeTo(output)
        } finally {
            document.close()
        }
    }
}
