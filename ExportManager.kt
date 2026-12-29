package com.pyqbymanvi.app.data.export

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.room.withTransaction
import com.pyqbymanvi.app.data.local.AppDatabase
import com.pyqbymanvi.app.data.local.AttemptAnswerEntity
import com.pyqbymanvi.app.data.local.BookmarkEntity
import com.pyqbymanvi.app.data.local.DailyActivityEntity
import com.pyqbymanvi.app.data.local.FlaggedQuestionEntity
import com.pyqbymanvi.app.data.local.MistakeEntity
import com.pyqbymanvi.app.data.local.QuestionEntity
import com.pyqbymanvi.app.data.local.TestAttemptEntity
import com.pyqbymanvi.app.data.model.FontSizeLevel
import com.pyqbymanvi.app.data.model.LanguageMode
import com.pyqbymanvi.app.data.model.PdfExportMode
import com.pyqbymanvi.app.data.repo.ResolvedQuestionText
import com.pyqbymanvi.app.data.util.DateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class PdfQuestionItem(
    val number: Int,
    val question: QuestionEntity,
    val answer: AttemptAnswerEntity?,
    val translatedEn: ResolvedQuestionText?
)

/**
 * Handles:
 * - Native Devanagari-capable PDF export (Compact & Detailed) branded "PYQ BY MANVI"
 * - Shareable branded text score summaries (zero URL exposed!)
 * - Flagged questions CSV / JSON export
 * - Full JSON Backup & Restore (never includes internal sheet URL)
 */
object ExportManager {

    private const val PAGE_WIDTH = 595 // A4 width in pt
    private const val PAGE_HEIGHT = 842 // A4 height in pt
    private const val MARGIN_H = 38f
    private const val MARGIN_TOP = 54f
    private const val MARGIN_BOTTOM = 44f
    private const val CONTENT_WIDTH = (PAGE_WIDTH - MARGIN_H * 2).toInt()

    suspend fun exportReviewPdf(
        context: Context,
        testTitle: String,
        categoryLabel: String,
        items: List<PdfQuestionItem>,
        mode: PdfExportMode,
        languageMode: LanguageMode,
        fontSizeLevel: FontSizeLevel
    ): File = withContext(Dispatchers.IO) {
        val pdf = PdfDocument()
        val scale = fontSizeLevel.scale.coerceIn(0.85f, 1.25f)

        val primaryColor = Color.rgb(30, 41, 82)
        val amberBg = Color.rgb(254, 243, 199)
        val amberText = Color.rgb(146, 64, 14)
        val greenBg = Color.rgb(220, 252, 231)
        val greenText = Color.rgb(22, 101, 52)
        val redBg = Color.rgb(254, 226, 226)
        val redText = Color.rgb(153, 27, 27)
        val mutedText = Color.rgb(100, 116, 139)
        val bodyColor = Color.rgb(15, 23, 42)
        val borderColor = Color.rgb(226, 232, 240)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = borderColor
            strokeWidth = 0.8f
        }
        val watermarkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(14, 30, 41, 82)
            textSize = 46f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor
            textSize = 14f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedText
            textSize = 8.5f
        }
        val pillTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = amberText
            textSize = 7.8f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val qPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = bodyColor
            textSize = 10.2f * scale
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val optPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(30, 41, 59)
            textSize = 9.4f * scale
        }
        val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedText
            textSize = 8.5f * scale
        }
        val ansPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = greenText
            textSize = 9.3f * scale
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        var pageNumber = 0
        var page: PdfDocument.Page? = null
        var canvas: Canvas? = null
        var y = MARGIN_TOP

        fun startPage() {
            page?.let { pdf.finishPage(it) }
            pageNumber++
            val info = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
            page = pdf.startPage(info)
            canvas = page!!.canvas

            val c = canvas!!
            // Subtle diagonal watermark
            c.save()
            c.translate(PAGE_WIDTH / 2f, PAGE_HEIGHT / 2f)
            c.rotate(-32f)
            c.drawText("PYQ BY MANVI", 0f, 0f, watermarkPaint)
            c.restore()

            // Top branded header bar
            c.drawText("PYQ BY MANVI", MARGIN_H, 28f, headerPaint)
            val dateStr = DateUtils.formatDateTime(System.currentTimeMillis())
            val rightMeta = "$categoryLabel  •  ${items.size} Qs"
            val rightWidth = subHeaderPaint.measureText(rightMeta)
            c.drawText(rightMeta, PAGE_WIDTH - MARGIN_H - rightWidth, 27f, subHeaderPaint)
            c.drawText(testTitle.take(65), MARGIN_H, 40f, subHeaderPaint)
            val dateWidth = subHeaderPaint.measureText(dateStr)
            c.drawText(dateStr, PAGE_WIDTH - MARGIN_H - dateWidth, 40f, subHeaderPaint)
            c.drawLine(MARGIN_H, 46f, PAGE_WIDTH - MARGIN_H, 46f, strokePaint)

            // Footer
            c.drawLine(MARGIN_H, PAGE_HEIGHT - 30f, PAGE_WIDTH - MARGIN_H, PAGE_HEIGHT - 30f, strokePaint)
            c.drawText("Generated by PYQ BY MANVI • For focused revision", MARGIN_H, PAGE_HEIGHT - 16f, subHeaderPaint)
            val pText = "Page $pageNumber"
            c.drawText(pText, PAGE_WIDTH - MARGIN_H - subHeaderPaint.measureText(pText), PAGE_HEIGHT - 16f, subHeaderPaint)

            y = MARGIN_TOP + 8f
        }

        fun makeLayout(text: String, paint: TextPaint, width: Int): StaticLayout {
            return StaticLayout.Builder.obtain(text, 0, text.length, paint, width.coerceAtLeast(80))
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(2.5f, 1.12f)
                .setIncludePad(false)
                .build()
        }

        fun formatText(hi: String, en: String?): String {
            val cleanEn = en?.trim().orEmpty()
            return when (languageMode) {
                LanguageMode.HINDI -> hi
                LanguageMode.ENGLISH -> cleanEn.ifBlank { hi }
                LanguageMode.BILINGUAL -> if (cleanEn.isNotBlank()) "$hi\n$cleanEn" else hi
            }
        }

        fun ensureSpace(neededHeight: Float) {
            if (page == null || y + neededHeight > PAGE_HEIGHT - MARGIN_BOTTOM) {
                startPage()
            }
        }

        startPage()

        for (item in items) {
            val q = item.question
            val tr = item.translatedEn
            val qText = "Q${item.number}. ${formatText(q.question, tr?.questionTextEn?.ifBlank { q.questionEn })}"
            val qLayout = makeLayout(qText, qPaint, CONTENT_WIDTH - 16)

            val hasPyq = q.pyqTag.isNotBlank()
            val pyqHeight = if (hasPyq) 18f else 0f

            if (mode == PdfExportMode.COMPACT) {
                val correctOptionText = when (q.correct.uppercase()) {
                    "A" -> formatText(q.optionA, tr?.optAEn?.ifBlank { q.optionAEn })
                    "B" -> formatText(q.optionB, tr?.optBEn?.ifBlank { q.optionBEn })
                    "C" -> formatText(q.optionC, tr?.optCEn?.ifBlank { q.optionCEn })
                    "D" -> formatText(q.optionD, tr?.optDEn?.ifBlank { q.optionDEn })
                    else -> ""
                }
                val ansStr = "Ans (${q.correct}): $correctOptionText"
                val ansLayout = makeLayout(ansStr, ansPaint, CONTENT_WIDTH - 16)
                val cardH = pyqHeight + qLayout.height + ansLayout.height + 24f

                ensureSpace(cardH.coerceAtMost(PAGE_HEIGHT - MARGIN_TOP - MARGIN_BOTTOM - 20f))
                val c = canvas!!

                bgPaint.color = Color.rgb(248, 250, 252)
                val rect = RectF(MARGIN_H, y, PAGE_WIDTH - MARGIN_H, y + cardH - 6f)
                c.drawRoundRect(rect, 6f, 6f, bgPaint)
                c.drawRoundRect(rect, 6f, 6f, strokePaint)

                var cy = y + 8f
                if (hasPyq) {
                    val badgeW = (pillTextPaint.measureText(q.pyqTag) + 12f).coerceAtMost(240f)
                    bgPaint.color = amberBg
                    c.drawRoundRect(RectF(MARGIN_H + 8f, cy, MARGIN_H + 8f + badgeW, cy + 13f), 4f, 4f, bgPaint)
                    c.drawText(q.pyqTag.take(36), MARGIN_H + 14f, cy + 9.5f, pillTextPaint)
                    cy += pyqHeight
                }
                c.save()
                c.translate(MARGIN_H + 8f, cy)
                qLayout.draw(c)
                c.restore()
                cy += qLayout.height + 5f

                c.save()
                c.translate(MARGIN_H + 8f, cy)
                ansLayout.draw(c)
                c.restore()

                y += cardH + 4f
            } else {
                // Detailed Mode
                val opts = listOf(
                    "A" to formatText(q.optionA, tr?.optAEn?.ifBlank { q.optionAEn }),
                    "B" to formatText(q.optionB, tr?.optBEn?.ifBlank { q.optionBEn }),
                    "C" to formatText(q.optionC, tr?.optCEn?.ifBlank { q.optionCEn }),
                    "D" to formatText(q.optionD, tr?.optDEn?.ifBlank { q.optionDEn })
                )
                val optLayouts = opts.map { (key, text) -> key to makeLayout("($key) $text", optPaint, CONTENT_WIDTH - 28) }
                val userChoice = item.answer?.selectedOption
                val timeSec = item.answer?.timeSpentSec ?: 0
                val statusStr = buildString {
                    append("Correct: ${q.correct}")
                    if (userChoice != null && userChoice != "SKIP") append("  •  Your Answer: $userChoice")
                    else append("  •  Skipped / Not Attempted")
                    if (timeSec > 0) append("  •  Time: ${timeSec}s")
                }
                val statusLayout = makeLayout(statusStr, metaPaint, CONTENT_WIDTH - 16)
                val expLayout = if (q.explanation.isNotBlank()) {
                    makeLayout("Explanation: ${q.explanation}", metaPaint, CONTENT_WIDTH - 16)
                } else null

                val totalOptsH = optLayouts.sumOf { it.second.height + 6 }
                val expH = if (expLayout != null) expLayout.height + 10f else 0f
                val cardH = pyqHeight + qLayout.height + totalOptsH + statusLayout.height + expH + 30f

                ensureSpace(cardH.coerceAtMost(PAGE_HEIGHT - MARGIN_TOP - MARGIN_BOTTOM - 20f))
                val c = canvas!!

                var cy = y + 6f
                // Header card start line
                if (hasPyq) {
                    val badgeW = (pillTextPaint.measureText(q.pyqTag) + 12f).coerceAtMost(260f)
                    bgPaint.color = amberBg
                    c.drawRoundRect(RectF(MARGIN_H, cy, MARGIN_H + badgeW, cy + 14f), 4f, 4f, bgPaint)
                    c.drawText(q.pyqTag.take(40), MARGIN_H + 6f, cy + 10f, pillTextPaint)
                    cy += pyqHeight
                }

                c.save()
                c.translate(MARGIN_H, cy)
                qLayout.draw(c)
                c.restore()
                cy += qLayout.height + 6f

                for ((key, layout) in optLayouts) {
                    val isCorrect = key.equals(q.correct, true)
                    val isWrongUser = userChoice != null && key.equals(userChoice, true) && !isCorrect
                    val boxH = layout.height + 6f
                    if (cy + boxH > PAGE_HEIGHT - MARGIN_BOTTOM) {
                        startPage()
                        cy = y
                    }
                    if (isCorrect) {
                        bgPaint.color = greenBg
                        canvas!!.drawRoundRect(RectF(MARGIN_H + 4f, cy - 2f, PAGE_WIDTH - MARGIN_H, cy + boxH - 2f), 4f, 4f, bgPaint)
                    } else if (isWrongUser) {
                        bgPaint.color = redBg
                        canvas!!.drawRoundRect(RectF(MARGIN_H + 4f, cy - 2f, PAGE_WIDTH - MARGIN_H, cy + boxH - 2f), 4f, 4f, bgPaint)
                    }
                    canvas!!.save()
                    canvas!!.translate(MARGIN_H + 10f, cy + 1f)
                    layout.draw(canvas!!)
                    canvas!!.restore()
                    cy += boxH + 1f
                }

                if (cy + statusLayout.height + 10f > PAGE_HEIGHT - MARGIN_BOTTOM) {
                    startPage()
                    cy = y
                }
                cy += 3f
                val oldColor = metaPaint.color
                metaPaint.color = if (item.answer?.isCorrect == false) redText else greenText
                canvas!!.save()
                canvas!!.translate(MARGIN_H + 4f, cy)
                statusLayout.draw(canvas!!)
                canvas!!.restore()
                metaPaint.color = oldColor
                cy += statusLayout.height + 5f

                if (expLayout != null) {
                    val eHeight = expLayout.height + 10f
                    if (cy + eHeight > PAGE_HEIGHT - MARGIN_BOTTOM) {
                        startPage()
                        cy = y
                    }
                    bgPaint.color = Color.rgb(241, 245, 249)
                    canvas!!.drawRoundRect(RectF(MARGIN_H + 4f, cy - 2f, PAGE_WIDTH - MARGIN_H, cy + eHeight - 2f), 4f, 4f, bgPaint)
                    canvas!!.save()
                    canvas!!.translate(MARGIN_H + 10f, cy + 3f)
                    expLayout.draw(canvas!!)
                    canvas!!.restore()
                    cy += eHeight + 4f
                }

                canvas!!.drawLine(MARGIN_H, cy + 4f, PAGE_WIDTH - MARGIN_H, cy + 4f, strokePaint)
                y = cy + 12f
            }
        }

        page?.let { pdf.finishPage(it) }

        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val safeCat = categoryLabel.replace(Regex("[^A-Za-z0-9]+"), "_").take(24)
        val file = File(dir, "PYQ_BY_MANVI_${safeCat}_$stamp.pdf")
        FileOutputStream(file).use { pdf.writeTo(it) }
        pdf.close()
        file
    }

    fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "PYQ BY MANVI")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }

    fun buildScoreShareText(attempt: TestAttemptEntity): String {
        val attempted = attempt.correctCount + attempt.incorrectCount
        val acc = if (attempted > 0) String.format(Locale.US, "%.1f%%", attempt.correctCount * 100f / attempted) else "0%"
        val scoreStr = String.format(Locale.US, "%.2f / %.0f", attempt.score, attempt.maxScore)
        val avgTime = if (attempt.totalQuestions > 0) "${attempt.elapsedSec / attempt.totalQuestions}s" else "0s"
        return buildString {
            appendLine("🏆 PYQ BY MANVI — Mock Test Score")
            appendLine("━━━━━━━━━━━━━━━━━━━━")
            appendLine("📝 Test: ${attempt.title}")
            if (attempt.subject.isNotBlank()) appendLine("📚 Subject: ${attempt.subject}")
            appendLine("🎯 Score: $scoreStr")
            appendLine("📊 Accuracy: $acc")
            appendLine("✅ Correct: ${attempt.correctCount}   ❌ Wrong: ${attempt.incorrectCount}")
            appendLine("⏭️ Skipped: ${attempt.skippedCount}   🔖 Marked: ${attempt.markedCount}")
            appendLine("⏱️ Time: ${DateUtils.formatDuration(attempt.elapsedSec)} (Avg $avgTime/Q)")
            appendLine("━━━━━━━━━━━━━━━━━━━━")
            append("Practicing daily on PYQ BY MANVI")
        }
    }

    fun shareText(context: Context, text: String, title: String = "Share Score Summary") {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
            putExtra(Intent.EXTRA_SUBJECT, "PYQ BY MANVI")
        }
        context.startActivity(Intent.createChooser(intent, title))
    }

    suspend fun exportFlaggedCsv(
        context: Context,
        flagged: List<FlaggedQuestionEntity>,
        questionsById: Map<String, QuestionEntity>
    ): File = withContext(Dispatchers.IO) {
        fun esc(s: String): String {
            val cleaned = s.replace("\"", "\"\"")
            return "\"$cleaned\""
        }
        val sb = StringBuilder()
        sb.appendLine("Subject,Test_Name,PYQ_Tag,Question,Correct,Flag_Reason,Note,Flagged_At")
        for (f in flagged) {
            val q = questionsById[f.questionId]
            sb.appendLine(
                listOf(
                    esc(q?.subject.orEmpty()),
                    esc(q?.testName.orEmpty()),
                    esc(q?.pyqTag.orEmpty()),
                    esc(q?.question.orEmpty()),
                    esc(q?.correct.orEmpty()),
                    esc(f.reason),
                    esc(f.note),
                    esc(DateUtils.formatDateTime(f.flaggedAt))
                ).joinToString(",")
            )
        }
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "PYQ_BY_MANVI_Flagged_${System.currentTimeMillis()}.csv")
        file.writeText(sb.toString(), Charsets.UTF_8)
        file
    }

    suspend fun exportFlaggedJson(
        context: Context,
        flagged: List<FlaggedQuestionEntity>,
        questionsById: Map<String, QuestionEntity>
    ): File = withContext(Dispatchers.IO) {
        val arr = JSONArray()
        for (f in flagged) {
            val q = questionsById[f.questionId]
            arr.put(
                JSONObject()
                    .put("questionId", f.questionId)
                    .put("subject", q?.subject.orEmpty())
                    .put("testName", q?.testName.orEmpty())
                    .put("pyqTag", q?.pyqTag.orEmpty())
                    .put("question", q?.question.orEmpty())
                    .put("correct", q?.correct.orEmpty())
                    .put("reason", f.reason)
                    .put("note", f.note)
                    .put("flaggedAt", f.flaggedAt)
            )
        }
        val root = JSONObject()
            .put("app", "PYQ BY MANVI")
            .put("exportedAt", System.currentTimeMillis())
            .put("flaggedCount", flagged.size)
            .put("flaggedQuestions", arr)

        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "PYQ_BY_MANVI_Flagged_${System.currentTimeMillis()}.json")
        file.writeText(root.toString(2), Charsets.UTF_8)
        file
    }

    suspend fun createBackupJson(db: AppDatabase): String = withContext(Dispatchers.IO) {
        val root = JSONObject()
        root.put("app", "PYQ BY MANVI")
        root.put("schemaVersion", 1)
        root.put("exportedAt", System.currentTimeMillis())

        val attemptsArr = JSONArray()
        for (a in db.testAttemptDao().getAll()) {
            attemptsArr.put(
                JSONObject()
                    .put("attemptId", a.attemptId)
                    .put("mode", a.mode)
                    .put("title", a.title)
                    .put("subject", a.subject)
                    .put("testName", a.testName)
                    .put("questionIdsJson", a.questionIdsJson)
                    .put("optionOrdersJson", a.optionOrdersJson)
                    .put("totalQuestions", a.totalQuestions)
                    .put("answeredCount", a.answeredCount)
                    .put("correctCount", a.correctCount)
                    .put("incorrectCount", a.incorrectCount)
                    .put("skippedCount", a.skippedCount)
                    .put("markedCount", a.markedCount)
                    .put("score", a.score.toDouble())
                    .put("maxScore", a.maxScore.toDouble())
                    .put("negativeMarkValue", a.negativeMarkValue.toDouble())
                    .put("negativeMarkEnabled", a.negativeMarkEnabled)
                    .put("durationSec", a.durationSec)
                    .put("elapsedSec", a.elapsedSec)
                    .put("instantPracticeMode", a.instantPracticeMode)
                    .put("languageMode", a.languageMode)
                    .put("completed", a.completed)
                    .put("startedAt", a.startedAt)
                    .put("completedAt", a.completedAt ?: JSONObject.NULL)
            )
        }
        root.put("attempts", attemptsArr)

        val answersArr = JSONArray()
        for (ans in db.attemptAnswerDao().getAll()) {
            answersArr.put(
                JSONObject()
                    .put("attemptId", ans.attemptId)
                    .put("questionId", ans.questionId)
                    .put("selectedOption", ans.selectedOption ?: JSONObject.NULL)
                    .put("isMarkedForReview", ans.isMarkedForReview)
                    .put("isCorrect", ans.isCorrect ?: JSONObject.NULL)
                    .put("timeSpentSec", ans.timeSpentSec)
                    .put("updatedAt", ans.updatedAt)
            )
        }
        root.put("answers", answersArr)

        val bookmarksArr = JSONArray()
        for (b in db.userLibraryDao().getAllBookmarks()) {
            bookmarksArr.put(JSONObject().put("questionId", b.questionId).put("createdAt", b.createdAt))
        }
        root.put("bookmarks", bookmarksArr)

        val mistakesArr = JSONArray()
        for (m in db.userLibraryDao().getAllMistakes()) {
            mistakesArr.put(
                JSONObject()
                    .put("questionId", m.questionId)
                    .put("wrongCount", m.wrongCount)
                    .put("lastWrongAt", m.lastWrongAt)
                    .put("resolved", m.resolved)
            )
        }
        root.put("mistakes", mistakesArr)

        val flaggedArr = JSONArray()
        for (f in db.userLibraryDao().getAllFlagged()) {
            flaggedArr.put(
                JSONObject()
                    .put("questionId", f.questionId)
                    .put("reason", f.reason)
                    .put("note", f.note)
                    .put("flaggedAt", f.flaggedAt)
            )
        }
        root.put("flagged", flaggedArr)

        val dailyArr = JSONArray()
        for (d in db.userLibraryDao().getAllDailyActivity()) {
            dailyArr.put(
                JSONObject()
                    .put("dateKey", d.dateKey)
                    .put("solvedCount", d.solvedCount)
                    .put("correctCount", d.correctCount)
                    .put("testsCompleted", d.testsCompleted)
            )
        }
        root.put("dailyActivity", dailyArr)

        root.toString(2)
    }

    suspend fun restoreBackupJson(db: AppDatabase, jsonString: String): String = withContext(Dispatchers.IO) {
        val root = JSONObject(jsonString)
        val attemptsArr = root.optJSONArray("attempts") ?: JSONArray()
        val answersArr = root.optJSONArray("answers") ?: JSONArray()
        val bookmarksArr = root.optJSONArray("bookmarks") ?: JSONArray()
        val mistakesArr = root.optJSONArray("mistakes") ?: JSONArray()
        val flaggedArr = root.optJSONArray("flagged") ?: JSONArray()
        val dailyArr = root.optJSONArray("dailyActivity") ?: JSONArray()

        db.withTransaction {
            val attemptDao = db.testAttemptDao()
            val answerDao = db.attemptAnswerDao()
            val lib = db.userLibraryDao()

            for (i in 0 until attemptsArr.length()) {
                val o = attemptsArr.getJSONObject(i)
                attemptDao.upsert(
                    TestAttemptEntity(
                        attemptId = o.getLong("attemptId"),
                        mode = o.optString("mode", "TOPIC_TEST"),
                        title = o.optString("title", "Mock Test"),
                        subject = o.optString("subject", ""),
                        testName = o.optString("testName", ""),
                        questionIdsJson = o.optString("questionIdsJson", "[]"),
                        optionOrdersJson = o.optString("optionOrdersJson", "{}"),
                        totalQuestions = o.optInt("totalQuestions", 0),
                        answeredCount = o.optInt("answeredCount", 0),
                        correctCount = o.optInt("correctCount", 0),
                        incorrectCount = o.optInt("incorrectCount", 0),
                        skippedCount = o.optInt("skippedCount", 0),
                        markedCount = o.optInt("markedCount", 0),
                        score = o.optDouble("score", 0.0).toFloat(),
                        maxScore = o.optDouble("maxScore", 0.0).toFloat(),
                        negativeMarkValue = o.optDouble("negativeMarkValue", 1.0 / 3.0).toFloat(),
                        negativeMarkEnabled = o.optBoolean("negativeMarkEnabled", true),
                        durationSec = o.optInt("durationSec", 0),
                        elapsedSec = o.optInt("elapsedSec", 0),
                        instantPracticeMode = o.optBoolean("instantPracticeMode", false),
                        languageMode = o.optString("languageMode", "HI"),
                        completed = o.optBoolean("completed", true),
                        startedAt = o.optLong("startedAt", System.currentTimeMillis()),
                        completedAt = if (o.isNull("completedAt")) null else o.optLong("completedAt")
                    )
                )
            }

            val ansList = ArrayList<AttemptAnswerEntity>(answersArr.length())
            for (i in 0 until answersArr.length()) {
                val o = answersArr.getJSONObject(i)
                ansList.add(
                    AttemptAnswerEntity(
                        attemptId = o.getLong("attemptId"),
                        questionId = o.getString("questionId"),
                        selectedOption = if (o.isNull("selectedOption")) null else o.optString("selectedOption"),
                        isMarkedForReview = o.optBoolean("isMarkedForReview", false),
                        isCorrect = if (o.isNull("isCorrect")) null else o.optBoolean("isCorrect"),
                        timeSpentSec = o.optInt("timeSpentSec", 0),
                        updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                    )
                )
            }
            ansList.chunked(400).forEach { answerDao.upsertChunk(it) }

            for (i in 0 until bookmarksArr.length()) {
                val o = bookmarksArr.getJSONObject(i)
                lib.addBookmark(BookmarkEntity(o.getString("questionId"), o.optLong("createdAt", System.currentTimeMillis())))
            }

            val mistakeList = List(mistakesArr.length()) { i ->
                val o = mistakesArr.getJSONObject(i)
                MistakeEntity(
                    questionId = o.getString("questionId"),
                    wrongCount = o.optInt("wrongCount", 1),
                    lastWrongAt = o.optLong("lastWrongAt", System.currentTimeMillis()),
                    resolved = o.optBoolean("resolved", false)
                )
            }
            mistakeList.chunked(400).forEach { lib.upsertMistakesChunk(it) }

            val flagList = List(flaggedArr.length()) { i ->
                val o = flaggedArr.getJSONObject(i)
                FlaggedQuestionEntity(
                    questionId = o.getString("questionId"),
                    reason = o.optString("reason", "Other"),
                    note = o.optString("note", ""),
                    flaggedAt = o.optLong("flaggedAt", System.currentTimeMillis())
                )
            }
            flagList.chunked(400).forEach { lib.upsertFlagsChunk(it) }

            val dailyList = List(dailyArr.length()) { i ->
                val o = dailyArr.getJSONObject(i)
                DailyActivityEntity(
                    dateKey = o.getString("dateKey"),
                    solvedCount = o.optInt("solvedCount", 0),
                    correctCount = o.optInt("correctCount", 0),
                    testsCompleted = o.optInt("testsCompleted", 0)
                )
            }
            dailyList.chunked(400).forEach { lib.upsertDailyActivityChunk(it) }
        }

        "Restored ${attemptsArr.length()} attempts, ${bookmarksArr.length()} bookmarks, ${mistakesArr.length()} mistakes, and ${flaggedArr.length()} flagged items."
    }
}
