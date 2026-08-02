package com.maxpuzzles.fire.game

import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PointF
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import java.io.OutputStream
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** Classroom print renderer matching the iOS Puzzle Maker: monochrome A4, two puzzles per page. */
object CircuitPdf {
    fun write(puzzle: AdvancedCircuitPuzzle, output: OutputStream) =
        writeBatch(listOf(puzzle), includeAnswers = true, output = output)

    fun writeBatch(
        puzzles: List<AdvancedCircuitPuzzle>,
        includeAnswers: Boolean,
        output: OutputStream,
    ) {
        require(puzzles.isNotEmpty())
        val document = PdfDocument()
        try {
            var pageNumber = 1
            puzzles.chunked(2).forEachIndexed { index, pair ->
                drawPage(document, pair, pageNumber++, "Circuit Challenge", index * 2, showSolution = false)
            }
            if (includeAnswers) {
                puzzles.chunked(2).forEachIndexed { index, pair ->
                    drawPage(document, pair, pageNumber++, "Answer Key", index * 2, showSolution = true)
                }
            }
            document.writeTo(output)
        } finally {
            document.close()
        }
    }

    private fun drawPage(
        document: PdfDocument,
        puzzles: List<AdvancedCircuitPuzzle>,
        pageNumber: Int,
        heading: String,
        puzzleOffset: Int,
        showSolution: Boolean,
    ) {
        // A4 proportions at a print-friendly raster density.
        val width = 1_190
        val height = 1_684
        val page = document.startPage(PdfDocument.PageInfo.Builder(width, height, pageNumber).create())
        val canvas = page.canvas
        canvas.drawColor(Color.WHITE)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
        }
        paint.textSize = 34f
        canvas.drawText("Max's Puzzles · $heading", width / 2f, 48f, paint)
        puzzles.forEachIndexed { index, puzzle ->
            val top = 72f + index * 780f
            drawPuzzle(canvas, puzzle, RectF(42f, top, width - 42f, top + 735f), puzzleOffset + index + 1, showSolution, paint)
        }
        if (puzzles.size == 2) {
            paint.strokeWidth = 1.5f
            paint.color = Color.LTGRAY
            canvas.drawLine(35f, 842f, width - 35f, 842f, paint)
        }
        paint.color = Color.DKGRAY
        paint.textSize = 14f
        paint.typeface = Typeface.DEFAULT
        canvas.drawText("Two puzzles per A4 · Page $pageNumber", width / 2f, height - 18f, paint)
        document.finishPage(page)
    }

    private fun drawPuzzle(
        canvas: android.graphics.Canvas,
        puzzle: AdvancedCircuitPuzzle,
        bounds: RectF,
        number: Int,
        showSolution: Boolean,
        paint: Paint,
    ) {
        paint.color = Color.BLACK
        paint.typeface = Typeface.create("sans-serif", Typeface.BOLD)
        paint.textSize = 26f
        paint.textAlign = Paint.Align.LEFT
        canvas.drawText("Puzzle $number · ${puzzle.settings.name}", bounds.left + 8f, bounds.top + 28f, paint)
        paint.textAlign = Paint.Align.RIGHT
        paint.textSize = 16f
        paint.typeface = Typeface.DEFAULT
        canvas.drawText(if (showSolution) "Solution path" else "Name: ____________________", bounds.right - 8f, bounds.top + 26f, paint)
        paint.textAlign = Paint.Align.CENTER
        paint.textSize = 15f
        canvas.drawText(
            if (showSolution) "The bold route is the answer."
            else "Solve each hex, then follow the connector with that answer from START to FINISH.",
            bounds.centerX(), bounds.top + 54f, paint,
        )

        val gridTop = bounds.top + 84f
        val gridHeight = bounds.height() - 104f
        val colPitch = (bounds.width() - 90f) / puzzle.settings.columns
        val rowPitch = gridHeight / puzzle.settings.rows
        val radius = min(colPitch * 0.43f, rowPitch * 0.39f).coerceAtLeast(25f)
        val centers = puzzle.nodes.associate { node ->
            node.coordinate to PointF(
                bounds.left + 45f + colPitch * (node.coordinate.column + 0.5f),
                gridTop + rowPitch * (node.coordinate.row + 0.5f),
            )
        }

        puzzle.connectors.forEach { connector ->
            val first = centers.getValue(connector.first)
            val second = centers.getValue(connector.second)
            paint.style = Paint.Style.STROKE
            paint.color = if (showSolution && connector.solution) Color.BLACK else Color.rgb(125, 125, 125)
            paint.strokeWidth = if (showSolution && connector.solution) 8f else 2.5f
            canvas.drawLine(first.x, first.y, second.x, second.y, paint)
            paint.style = Paint.Style.FILL
            paint.color = Color.WHITE
            canvas.drawRoundRect(RectF((first.x + second.x) / 2 - 18f, (first.y + second.y) / 2 - 14f,
                (first.x + second.x) / 2 + 18f, (first.y + second.y) / 2 + 14f), 5f, 5f, paint)
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 1.4f
            paint.color = Color.BLACK
            canvas.drawRoundRect(RectF((first.x + second.x) / 2 - 18f, (first.y + second.y) / 2 - 14f,
                (first.x + second.x) / 2 + 18f, (first.y + second.y) / 2 + 14f), 5f, 5f, paint)
            paint.style = Paint.Style.FILL
            paint.textSize = 13f
            paint.typeface = Typeface.create("sans-serif", Typeface.BOLD)
            canvas.drawText(connector.value.toString(), (first.x + second.x) / 2, (first.y + second.y) / 2 + 5f, paint)
        }

        puzzle.nodes.forEach { node ->
            val center = centers.getValue(node.coordinate)
            val hex = Path()
            repeat(6) { point ->
                val angle = Math.toRadians((60.0 * point - 90.0))
                val x = center.x + radius * cos(angle).toFloat()
                val y = center.y + radius * sin(angle).toFloat()
                if (point == 0) hex.moveTo(x, y) else hex.lineTo(x, y)
            }
            hex.close()
            paint.style = Paint.Style.FILL
            paint.color = Color.WHITE
            canvas.drawPath(hex, paint)
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = if (node.isStart || node.isFinish) 4f else 2.2f
            paint.color = Color.BLACK
            canvas.drawPath(hex, paint)
            paint.style = Paint.Style.FILL
            paint.typeface = Typeface.create("sans-serif", Typeface.BOLD)
            paint.textSize = if (puzzle.settings.columns >= 7) 13f else 17f
            paint.color = Color.BLACK
            val label = when {
                node.isFinish -> "FINISH"
                node.isStart -> "START\n${node.expression}"
                else -> node.expression
            }
            val lines = label.split('\n')
            lines.forEachIndexed { index, line ->
                canvas.drawText(line, center.x, center.y + (index - (lines.size - 1) / 2f) * 18f + 6f, paint)
            }
        }
    }
}
