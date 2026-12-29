package com.pyqbymanvi.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pyqbymanvi.app.data.export.ExportManager
import com.pyqbymanvi.app.data.export.PdfQuestionItem
import com.pyqbymanvi.app.data.local.AttemptAnswerEntity
import com.pyqbymanvi.app.data.local.QuestionEntity
import com.pyqbymanvi.app.data.local.TestAttemptEntity
import com.pyqbymanvi.app.data.model.LanguageMode
import com.pyqbymanvi.app.data.model.PdfExportMode
import com.pyqbymanvi.app.data.model.ReviewTab
import com.pyqbymanvi.app.data.model.TestConfig
import com.pyqbymanvi.app.data.model.TestMode
import com.pyqbymanvi.app.data.repo.ResolvedQuestionText
import com.pyqbymanvi.app.data.repo.TestRepository
import com.pyqbymanvi.app.data.util.DateUtils
import com.pyqbymanvi.app.ui.AppViewModel
import com.pyqbymanvi.app.ui.components.PyqBadge
import com.pyqbymanvi.app.ui.components.ScoreProgressRing
import com.pyqbymanvi.app.ui.components.StatMiniChip
import com.pyqbymanvi.app.ui.components.TimeConsumingBadge
import com.pyqbymanvi.app.ui.theme.AmberPyq
import com.pyqbymanvi.app.ui.theme.CrimsonBgDark
import com.pyqbymanvi.app.ui.theme.CrimsonBgLight
import com.pyqbymanvi.app.ui.theme.CrimsonError
import com.pyqbymanvi.app.ui.theme.EmeraldBgDark
import com.pyqbymanvi.app.ui.theme.EmeraldBgLight
import com.pyqbymanvi.app.ui.theme.EmeraldSuccess
import com.pyqbymanvi.app.ui.theme.PurpleMarked
import com.pyqbymanvi.app.ui.theme.isAppDark
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResultDashboardScreen(
    attemptId: Long,
    vm: AppViewModel,
    onBackHome: () -> Unit,
    onReattemptWrong: (TestConfig) -> Unit
) {
    val context = LocalContext.current
    val prefs by vm.preferences.collectAsState()
    val bookmarkIds by vm.bookmarkIds.collectAsState()
    val dark = isAppDark(prefs.themeMode)
    val scope = rememberCoroutineScope()

    var attempt by remember { mutableStateOf<TestAttemptEntity?>(null) }
    var questions by remember { mutableStateOf<List<QuestionEntity>>(emptyList()) }
    var answers by remember { mutableStateOf<Map<String, AttemptAnswerEntity>>(emptyMap()) }
    val translationsMap = remember { mutableStateMapOf<String, ResolvedQuestionText>() }
    var selectedTab by remember { mutableStateOf(ReviewTab.ALL) }
    var showPdfDialog by remember { mutableStateOf(false) }
    var isExporting by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(attemptId) {
        isLoading = true
        val att = vm.testRepo.getAttempt(attemptId)
        attempt = att
        if (att != null) {
            val qIds = TestRepository.decodeStringArray(att.questionIdsJson)
            val qs = vm.testRepo.getQuestionsByIds(qIds)
            questions = qs
            answers = vm.testRepo.getAnswersForAttempt(attemptId).associateBy { it.questionId }
            qs.forEach { q ->
                vm.translationRepo.getCachedEnglish(q)?.let { translationsMap[q.id] = it }
            }
        }
        isLoading = false
    }

    val att = attempt
    val avgTimeSec = remember(att) {
        if (att != null && att.totalQuestions > 0) att.elapsedSec / att.totalQuestions else 0
    }
    val slowThreshold = remember(avgTimeSec) { maxOf(90, avgTimeSec * 2) }

    val filteredItems = remember(questions, answers, selectedTab, slowThreshold) {
        questions.mapIndexed { idx, q -> Triple(idx + 1, q, answers[q.id]) }
            .filter { (_, _, ans) ->
                when (selectedTab) {
                    ReviewTab.ALL -> true
                    ReviewTab.CORRECT -> ans?.isCorrect == true
                    ReviewTab.INCORRECT -> ans?.isCorrect == false
                    ReviewTab.MARKED -> ans?.isMarkedForReview == true
                    ReviewTab.SKIPPED -> ans?.selectedOption == null || ans.selectedOption == "SKIP"
                    ReviewTab.SLOW -> (ans?.timeSpentSec ?: 0) >= 90 || ((ans?.timeSpentSec ?: 0) >= slowThreshold && (ans?.timeSpentSec ?: 0) >= 30)
                }
            }
    }

    if (showPdfDialog && att != null) {
        AlertDialog(
            onDismissRequest = { showPdfDialog = false },
            title = { Text("Export ${selectedTab.label} PDF") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Exporting ${filteredItems.size} question(s) from \"${selectedTab.label}\" tab with PYQ BY MANVI branding & Devanagari font support.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    PdfExportMode.entries.forEach { mode ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    showPdfDialog = false
                                    isExporting = true
                                    scope.launch {
                                        runCatching {
                                            val pdfItems = filteredItems.map { (num, q, ans) ->
                                                PdfQuestionItem(num, q, ans, translationsMap[q.id])
                                            }
                                            val file = ExportManager.exportReviewPdf(
                                                context = context,
                                                testTitle = att.title,
                                                categoryLabel = selectedTab.label,
                                                items = pdfItems,
                                                mode = mode,
                                                languageMode = LanguageMode.fromCode(att.languageMode),
                                                fontSizeLevel = prefs.fontSizeLevel
                                            )
                                            ExportManager.shareFile(
                                                context,
                                                file,
                                                "application/pdf",
                                                "Share / Print PDF"
                                            )
                                        }.onFailure {
                                            vm.emitToast("Could not generate PDF. Please retry.")
                                        }
                                        isExporting = false
                                    }
                                }
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(mode.label, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                Text(mode.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showPdfDialog = false }) { Text("Cancel") }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Test Result", style = MaterialTheme.typography.titleLarge)
                        att?.let {
                            Text(it.title, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBackHome) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    att?.let { a ->
                        IconButton(onClick = {
                            ExportManager.shareText(context, ExportManager.buildScoreShareText(a))
                        }) {
                            Icon(Icons.Rounded.Share, contentDescription = "Share summary")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { padding ->
        if (isLoading || att == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        val attempted = att.correctCount + att.incorrectCount
        val acc = if (attempted > 0) att.correctCount * 100f / attempted else 0f
        val wrongIds = questions.filter { answers[it.id]?.isCorrect == false }.map { it.id }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding),
            contentPadding = PaddingValues(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Score Summary Hero Card
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = if (dark) 0.dp else 2.dp),
                    border = if (dark) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            ScoreProgressRing(
                                progress = if (att.maxScore > 0) att.score / att.maxScore else 0f,
                                centerTitle = String.format(Locale.US, "%.1f", att.score),
                                centerSubtitle = "of ${att.maxScore.toInt()}",
                                activeColor = when {
                                    acc >= 75f -> EmeraldSuccess
                                    acc >= 50f -> AmberPyq
                                    else -> CrimsonError
                                }
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    "Accuracy: ${String.format(Locale.US, "%.1f%%", acc)}",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                                )
                                Text(
                                    "Total Time: ${DateUtils.formatDuration(att.elapsedSec)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    "Avg Time: ${avgTimeSec}s / question",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (att.negativeMarkEnabled) {
                                    Text(
                                        "Neg. Marking: -${String.format(Locale.US, "%.2f", att.negativeMarkValue)} / wrong",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AmberPyq
                                    )
                                }
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StatMiniChip("Correct", "${att.correctCount}", EmeraldSuccess, Modifier.weight(1f))
                            StatMiniChip("Wrong", "${att.incorrectCount}", CrimsonError, Modifier.weight(1f))
                            StatMiniChip("Skipped", "${att.skippedCount}", AmberPyq, Modifier.weight(1f))
                            StatMiniChip("Marked", "${att.markedCount}", PurpleMarked, Modifier.weight(1f))
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { ExportManager.shareText(context, ExportManager.buildScoreShareText(att)) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Rounded.Share, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Share Summary", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            if (wrongIds.isNotEmpty()) {
                                Button(
                                    onClick = {
                                        onReattemptWrong(
                                            TestConfig(
                                                mode = TestMode.REATTEMPT_WRONG,
                                                title = "Re-attempt Wrong (${att.title.take(18)})",
                                                subject = att.subject,
                                                questionIds = wrongIds,
                                                durationMinutes = wrongIds.size.coerceIn(5, 60)
                                            )
                                        )
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonError)
                                ) {
                                    Icon(Icons.Rounded.Replay, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text("Retry Wrong", maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }

            // Categorized Review Tabs
            item {
                ScrollableTabRow(
                    selectedTabIndex = selectedTab.ordinal,
                    containerColor = MaterialTheme.colorScheme.surface,
                    edgePadding = 12.dp
                ) {
                    ReviewTab.entries.forEach { tab ->
                        Tab(
                            selected = selectedTab == tab,
                            onClick = { selectedTab = tab },
                            text = { Text(tab.label, style = MaterialTheme.typography.labelLarge) }
                        )
                    }
                }
            }

            // Print / Export PDF Button inside every category tab
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "${filteredItems.size} question(s) in ${selectedTab.label}",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        enabled = filteredItems.isNotEmpty() && !isExporting,
                        onClick = { showPdfDialog = true },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        if (isExporting) {
                            CircularProgressIndicator(Modifier.size(15.dp), strokeWidth = 2.dp, color = Color.White)
                        } else {
                            Icon(Icons.Rounded.PictureAsPdf, null, Modifier.size(16.dp))
                        }
                        Spacer(Modifier.width(5.dp))
                        Text("Print / Export PDF", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            if (filteredItems.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "No questions in the \"${selectedTab.label}\" tab.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                itemsIndexed(filteredItems, key = { _, t -> "${selectedTab.name}_${t.second.id}" }) { _, (num, q, ans) ->
                    ReviewQuestionCard(
                        number = num,
                        question = q,
                        answer = ans,
                        translation = translationsMap[q.id],
                        languageMode = LanguageMode.fromCode(att.languageMode),
                        fontScale = prefs.fontSizeLevel.scale,
                        isBookmarked = q.id in bookmarkIds,
                        isSlow = (ans?.timeSpentSec ?: 0) >= 90 || ((ans?.timeSpentSec ?: 0) >= slowThreshold && (ans?.timeSpentSec ?: 0) >= 30),
                        dark = dark,
                        onToggleBookmark = { vm.toggleBookmark(q.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ReviewQuestionCard(
    number: Int,
    question: QuestionEntity,
    answer: AttemptAnswerEntity?,
    translation: ResolvedQuestionText?,
    languageMode: LanguageMode,
    fontScale: Float,
    isBookmarked: Boolean,
    isSlow: Boolean,
    dark: Boolean,
    onToggleBookmark: () -> Unit
) {
    val userChoice = answer?.selectedOption
    val timeSec = answer?.timeSpentSec ?: 0

    fun format(hi: String, en: String?): String {
        val cleanEn = en?.trim().orEmpty()
        return when (languageMode) {
            LanguageMode.HINDI -> hi
            LanguageMode.ENGLISH -> cleanEn.ifBlank { hi }
            LanguageMode.BILINGUAL -> if (cleanEn.isNotBlank() && cleanEn != hi) "$hi\n$cleanEn" else hi
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        "Q$number",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (question.pyqTag.isNotBlank()) PyqBadge(question.pyqTag)
                    if (isSlow) TimeConsumingBadge(timeSec)
                }
                IconButton(onClick = onToggleBookmark, modifier = Modifier.size(28.dp)) {
                    Icon(
                        if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        contentDescription = "Bookmark",
                        tint = if (isBookmarked) AmberPyq else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Text(
                format(question.question, translation?.questionTextEn?.ifBlank { question.questionEn }),
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = (15f * fontScale).sp,
                    lineHeight = (22f * fontScale).sp,
                    fontWeight = FontWeight.SemiBold
                )
            )

            listOf(
                Triple("A", question.optionA, translation?.optAEn?.ifBlank { question.optionAEn }),
                Triple("B", question.optionB, translation?.optBEn?.ifBlank { question.optionBEn }),
                Triple("C", question.optionC, translation?.optCEn?.ifBlank { question.optionCEn }),
                Triple("D", question.optionD, translation?.optDEn?.ifBlank { question.optionDEn })
            ).forEach { (key, hi, en) ->
                val isCorrect = key.equals(question.correct, true)
                val isWrongUser = userChoice != null && userChoice.equals(key, true) && !isCorrect
                val bg = when {
                    isCorrect -> if (dark) EmeraldBgDark else EmeraldBgLight
                    isWrongUser -> if (dark) CrimsonBgDark else CrimsonBgLight
                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = bg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "($key) ${format(hi, en)}" + when {
                            isCorrect && userChoice.equals(key, true) -> "  ✓ (Your Answer)"
                            isCorrect -> "  ✓ (Correct)"
                            isWrongUser -> "  ✗ (Your Answer)"
                            else -> ""
                        },
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = (13.4f * fontScale).sp,
                            fontWeight = if (isCorrect || isWrongUser) FontWeight.Bold else FontWeight.Normal
                        ),
                        color = when {
                            isCorrect -> EmeraldSuccess
                            isWrongUser -> CrimsonError
                            else -> MaterialTheme.colorScheme.onSurface
                        },
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }
            }

            Text(
                buildString {
                    append("Correct: ${question.correct}")
                    if (userChoice == null || userChoice == "SKIP") append("  •  Skipped")
                    else append("  •  Your Choice: $userChoice")
                    if (timeSec > 0) append("  •  Time: ${timeSec}s")
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (question.explanation.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Icon(Icons.Rounded.Lightbulb, null, tint = EmeraldSuccess, modifier = Modifier.size(15.dp))
                            Text("Explanation", style = MaterialTheme.typography.labelSmall, color = EmeraldSuccess)
                        }
                        Text(
                            question.explanation,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = (12.8f * fontScale).sp,
                                lineHeight = (19f * fontScale).sp
                            )
                        )
                    }
                }
            }
        }
    }
}
