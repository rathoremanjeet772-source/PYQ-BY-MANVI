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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pyqbymanvi.app.data.export.ExportManager
import com.pyqbymanvi.app.data.local.QuestionEntity
import com.pyqbymanvi.app.data.model.TestConfig
import com.pyqbymanvi.app.data.model.TestMode
import com.pyqbymanvi.app.data.util.DateUtils
import com.pyqbymanvi.app.ui.AppViewModel
import com.pyqbymanvi.app.ui.components.AccuracyTrendChart
import com.pyqbymanvi.app.ui.components.PyqBadge
import com.pyqbymanvi.app.ui.theme.AmberPyq
import com.pyqbymanvi.app.ui.theme.CrimsonError
import com.pyqbymanvi.app.ui.theme.EmeraldSuccess
import com.pyqbymanvi.app.ui.theme.isAppDark
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun MistakeBankScreen(
    vm: AppViewModel,
    onStartPractice: (TestConfig) -> Unit
) {
    val prefs by vm.preferences.collectAsState()
    val mistakes by vm.mistakes.collectAsState()
    val dark = isAppDark(prefs.themeMode)
    var questionsMap by remember { mutableStateOf<Map<String, QuestionEntity>>(emptyMap()) }

    LaunchedEffect(mistakes) {
        val ids = mistakes.map { it.questionId }
        questionsMap = vm.testRepo.getQuestionsByIds(ids).associateBy { it.id }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 2.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Mistake Bank", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        "${mistakes.size} unresolved question(s)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (mistakes.isNotEmpty()) {
                    Button(
                        onClick = {
                            onStartPractice(
                                TestConfig(
                                    mode = TestMode.MISTAKE_BANK,
                                    title = "Mistake Bank Revision",
                                    questionIds = mistakes.map { it.questionId },
                                    durationMinutes = mistakes.size.coerceIn(5, 60)
                                )
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonError),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Revise All", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        if (mistakes.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(28.dp)
                ) {
                    Icon(Icons.Rounded.CheckCircle, null, tint = EmeraldSuccess, modifier = Modifier.size(48.dp))
                    Text("Clean Slate!", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Incorrect answers from tests are collected here automatically for focused revision. Once answered correctly on re-attempt, they clear automatically.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(mistakes, key = { it.questionId }) { m ->
                    val q = questionsMap[m.questionId]
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = if (dark) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = CrimsonError.copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            "Missed ${m.wrongCount}x",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = CrimsonError,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                    if (q != null && q.pyqTag.isNotBlank()) PyqBadge(q.pyqTag)
                                }
                                IconButton(
                                    onClick = { vm.resolveMistake(m.questionId) },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(Icons.Rounded.CheckCircle, "Mark mastered", tint = EmeraldSuccess, modifier = Modifier.size(20.dp))
                                }
                            }
                            if (q != null) {
                                Text(
                                    q.question,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    maxLines = 4,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "${q.subject} • ${q.testName} • Correct: ${q.correct}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldSuccess
                                )
                            } else {
                                Text("Question cached offline", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BookmarksScreen(
    vm: AppViewModel,
    onStartPractice: (TestConfig) -> Unit
) {
    val prefs by vm.preferences.collectAsState()
    val bookmarkIds by vm.bookmarkIds.collectAsState()
    val dark = isAppDark(prefs.themeMode)
    var questions by remember { mutableStateOf<List<QuestionEntity>>(emptyList()) }
    var search by remember { mutableStateOf("") }

    LaunchedEffect(bookmarkIds) {
        questions = vm.testRepo.getQuestionsByIds(bookmarkIds.toList())
    }

    val filtered = remember(questions, search) {
        val s = search.trim().lowercase()
        if (s.isEmpty()) questions
        else questions.filter {
            it.question.lowercase().contains(s) ||
                it.pyqTag.lowercase().contains(s) ||
                it.testName.lowercase().contains(s) ||
                it.subject.lowercase().contains(s)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 2.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Bookmarks", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        "${questions.size} saved question(s)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (filtered.isNotEmpty()) {
                    Button(
                        onClick = {
                            onStartPractice(
                                TestConfig(
                                    mode = TestMode.BOOKMARKS,
                                    title = "Saved Bookmarks Practice",
                                    questionIds = filtered.map { it.id },
                                    durationMinutes = filtered.size.coerceIn(5, 60)
                                )
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Practice", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        if (questions.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(28.dp)
                ) {
                    Icon(Icons.Rounded.Bookmark, null, tint = AmberPyq, modifier = Modifier.size(48.dp))
                    Text("No Bookmarks Yet", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Tap the star/bookmark icon on any question while practicing or reviewing to save it here.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Search bookmarks by keyword or PYQ tag...") },
                        leadingIcon = { Icon(Icons.Rounded.Search, null) },
                        trailingIcon = {
                            if (search.isNotEmpty()) {
                                IconButton(onClick = { search = "" }) { Icon(Icons.Rounded.Close, "Clear") }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                        )
                    )
                }
                items(filtered, key = { it.id }) { q ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = if (dark) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (q.pyqTag.isNotBlank()) PyqBadge(q.pyqTag)
                                else Text(
                                    q.subject,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                IconButton(onClick = { vm.toggleBookmark(q.id) }, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Rounded.Bookmark, "Remove", tint = AmberPyq, modifier = Modifier.size(20.dp))
                                }
                            }
                            Text(q.question, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                            val ansText = when (q.correct.uppercase()) {
                                "A" -> q.optionA
                                "B" -> q.optionB
                                "C" -> q.optionC
                                else -> q.optionD
                            }
                            Text(
                                "Ans (${q.correct}): $ansText",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = EmeraldSuccess
                            )
                            Text(
                                "${q.subject} • ${q.testName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HistoryScreen(
    vm: AppViewModel,
    onOpenResult: (Long) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs by vm.preferences.collectAsState()
    val attempts by vm.completedAttempts.collectAsState()
    val flagged by vm.flagged.collectAsState()
    val dark = isAppDark(prefs.themeMode)
    var tabIndex by remember { mutableIntStateOf(0) }
    var flaggedQuestionsMap by remember { mutableStateOf<Map<String, QuestionEntity>>(emptyMap()) }

    LaunchedEffect(flagged) {
        flaggedQuestionsMap = vm.testRepo.getQuestionsByIds(flagged.map { it.questionId }).associateBy { it.id }
    }

    val trendPoints = remember(attempts) {
        attempts.take(12).reversed().map { a ->
            val att = a.correctCount + a.incorrectCount
            if (att > 0) a.correctCount * 100f / att else 0f
        }
    }

    val topicStats = remember(attempts) {
        attempts.filter { it.testName.isNotBlank() }
            .groupBy { it.testName }
            .map { (name, list) ->
                val c = list.sumOf { it.correctCount }
                val tot = list.sumOf { it.correctCount + it.incorrectCount }
                val acc = if (tot > 0) c * 100f / tot else 0f
                Triple(name, list.size, acc)
            }
            .sortedBy { it.third }
            .take(8)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 2.dp) {
            Column {
                Text(
                    "History & Flagged",
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                )
                TabRow(selectedTabIndex = tabIndex, containerColor = MaterialTheme.colorScheme.surface) {
                    Tab(
                        selected = tabIndex == 0,
                        onClick = { tabIndex = 0 },
                        text = { Text("Attempts (${attempts.size})") }
                    )
                    Tab(
                        selected = tabIndex == 1,
                        onClick = { tabIndex = 1 },
                        text = { Text("Flagged (${flagged.size})") }
                    )
                }
            }
        }

        if (tabIndex == 0) {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = if (dark) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Accuracy Trend (Recent Tests)", style = MaterialTheme.typography.titleMedium)
                            AccuracyTrendChart(trendPoints)
                        }
                    }
                }

                if (topicStats.isNotEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = if (dark) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Topic Accuracy Breakdown", style = MaterialTheme.typography.titleMedium)
                                topicStats.forEach { (name, count, acc) ->
                                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                name,
                                                style = MaterialTheme.typography.bodySmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                "${acc.toInt()}% ($count)",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (acc >= 70f) EmeraldSuccess else AmberPyq
                                            )
                                        }
                                        LinearProgressIndicator(
                                            progress = { (acc / 100f).coerceIn(0f, 1f) },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(999.dp)),
                                            color = if (acc >= 70f) EmeraldSuccess else if (acc >= 45f) AmberPyq else CrimsonError,
                                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (attempts.isEmpty()) {
                    item {
                        Box(
                            Modifier.fillMaxWidth().padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.History, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(42.dp))
                                Text("No completed tests yet", style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }
                } else {
                    items(attempts, key = { it.attemptId }) { a ->
                        val att = a.correctCount + a.incorrectCount
                        val acc = if (att > 0) a.correctCount * 100f / att else 0f
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenResult(a.attemptId) },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = if (dark) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(a.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        DateUtils.formatDateTime(a.completedAt ?: a.startedAt) +
                                            " • ${DateUtils.formatDuration(a.elapsedSec)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        "✓ ${a.correctCount}   ✗ ${a.incorrectCount}   ⏭ ${a.skippedCount}",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        String.format(Locale.US, "%.1f/%.0f", a.score, a.maxScore),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        "${acc.toInt()}% acc",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (acc >= 60f) EmeraldSuccess else AmberPyq
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Flagged Questions Tab
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            enabled = flagged.isNotEmpty(),
                            onClick = {
                                scope.launch {
                                    val file = ExportManager.exportFlaggedCsv(context, flagged, flaggedQuestionsMap)
                                    ExportManager.shareFile(context, file, "text/csv", "Export Flagged CSV")
                                }
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.Download, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Export CSV")
                        }
                        OutlinedButton(
                            enabled = flagged.isNotEmpty(),
                            onClick = {
                                scope.launch {
                                    val file = ExportManager.exportFlaggedJson(context, flagged, flaggedQuestionsMap)
                                    ExportManager.shareFile(context, file, "application/json", "Export Flagged JSON")
                                }
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.Download, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Export JSON")
                        }
                    }
                }

                if (flagged.isEmpty()) {
                    item {
                        Box(
                            Modifier.fillMaxWidth().padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.Flag, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(42.dp))
                                Text("No Flagged Questions", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Use the flag icon during a quiz to note typos or suspected wrong answer keys for easy review later.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(flagged, key = { it.questionId }) { f ->
                        val q = flaggedQuestionsMap[f.questionId]
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = if (dark) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.ErrorOutline, null, tint = CrimsonError, modifier = Modifier.size(16.dp))
                                        Text(f.reason, style = MaterialTheme.typography.labelMedium, color = CrimsonError)
                                    }
                                    IconButton(onClick = { vm.removeFlag(f.questionId) }, modifier = Modifier.size(28.dp)) {
                                        Icon(Icons.Rounded.DeleteOutline, "Remove flag", modifier = Modifier.size(18.dp))
                                    }
                                }
                                if (q != null) {
                                    Text(
                                        q.question,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        "${q.subject} • ${q.testName} • Key: ${q.correct}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (f.note.isNotBlank()) {
                                    Text(
                                        "Note: ${f.note}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = AmberPyq
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
