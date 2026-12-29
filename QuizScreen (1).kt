package com.pyqbymanvi.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.OutlinedFlag
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RateReview
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pyqbymanvi.app.data.local.AttemptAnswerEntity
import com.pyqbymanvi.app.data.local.QuestionEntity
import com.pyqbymanvi.app.data.local.TestAttemptEntity
import com.pyqbymanvi.app.data.model.FontSizeLevel
import com.pyqbymanvi.app.data.model.LanguageMode
import com.pyqbymanvi.app.data.repo.ResolvedQuestionText
import com.pyqbymanvi.app.data.repo.TestRepository
import com.pyqbymanvi.app.data.util.DateUtils
import com.pyqbymanvi.app.ui.AppViewModel
import com.pyqbymanvi.app.ui.components.AutoTranslatedBadge
import com.pyqbymanvi.app.ui.components.PyqBadge
import com.pyqbymanvi.app.ui.components.StatMiniChip
import com.pyqbymanvi.app.ui.theme.AmberPyq
import com.pyqbymanvi.app.ui.theme.CrimsonBgDark
import com.pyqbymanvi.app.ui.theme.CrimsonBgLight
import com.pyqbymanvi.app.ui.theme.CrimsonError
import com.pyqbymanvi.app.ui.theme.EmeraldBgDark
import com.pyqbymanvi.app.ui.theme.EmeraldBgLight
import com.pyqbymanvi.app.ui.theme.EmeraldSuccess
import com.pyqbymanvi.app.ui.theme.PurpleMarked
import com.pyqbymanvi.app.ui.theme.isAppDark
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuizScreen(
    attemptId: Long,
    vm: AppViewModel,
    onExitHome: () -> Unit,
    onSubmitted: (Long) -> Unit
) {
    val prefs by vm.preferences.collectAsState()
    val bookmarkIds by vm.bookmarkIds.collectAsState()
    val flaggedEntities by vm.flagged.collectAsState()
    val flaggedIds = remember(flaggedEntities) { flaggedEntities.map { it.questionId }.toSet() }
    val dark = isAppDark(prefs.themeMode)
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var attempt by remember { mutableStateOf<TestAttemptEntity?>(null) }
    var questions by remember { mutableStateOf<List<QuestionEntity>>(emptyList()) }
    var optionOrders by remember { mutableStateOf<Map<String, List<String>>>(emptyMap()) }
    var isLoading by remember { mutableStateOf(true) }

    val answersMap = remember { mutableStateMapOf<String, AttemptAnswerEntity>() }
    val translationsMap = remember { mutableStateMapOf<String, ResolvedQuestionText>() }
    val perQuestionSec = remember { mutableStateMapOf<String, Int>() }

    var elapsedSec by remember { mutableIntStateOf(0) }
    var isPaused by remember { mutableStateOf(false) }
    var languageMode by remember { mutableStateOf(prefs.defaultLanguage) }
    var isSubmitting by remember { mutableStateOf(false) }

    var showPaletteSheet by remember { mutableStateOf(false) }
    var showExitDialog by remember { mutableStateOf(false) }
    var showSubmitDialog by remember { mutableStateOf(false) }
    var flagTargetQuestion by remember { mutableStateOf<QuestionEntity?>(null) }

    val showScrollToTop by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 1 }
    }

    // Load attempt, questions, saved answers
    LaunchedEffect(attemptId) {
        isLoading = true
        val att = vm.testRepo.getAttempt(attemptId)
        if (att == null) {
            vm.emitToast("Test session not found.")
            onExitHome()
            return@LaunchedEffect
        }
        attempt = att
        elapsedSec = att.elapsedSec
        languageMode = LanguageMode.fromCode(att.languageMode)
        val qIds = TestRepository.decodeStringArray(att.questionIdsJson)
        optionOrders = TestRepository.decodeOptionOrders(att.optionOrdersJson)
        val loadedQs = vm.testRepo.getQuestionsByIds(qIds)
        questions = loadedQs
        val savedAnswers = vm.testRepo.getAnswersForAttempt(attemptId)
        savedAnswers.forEach {
            answersMap[it.questionId] = it
            perQuestionSec[it.questionId] = it.timeSpentSec
        }
        // Pre-warm CSV/cached English
        loadedQs.forEach { q ->
            vm.translationRepo.getCachedEnglish(q)?.let { translationsMap[q.id] = it }
        }
        isLoading = false
    }

    // Summary counters
    val answeredCount by remember {
        derivedStateOf {
            questions.count { q ->
                val sel = answersMap[q.id]?.selectedOption
                sel != null && sel != "SKIP"
            }
        }
    }
    val skippedCount by remember {
        derivedStateOf { questions.count { answersMap[it.id]?.selectedOption == "SKIP" } }
    }
    val markedCount by remember {
        derivedStateOf { questions.count { answersMap[it.id]?.isMarkedForReview == true } }
    }
    val unansweredCount by remember {
        derivedStateOf { (questions.size - answeredCount - skippedCount).coerceAtLeast(0) }
    }

    fun doSubmit() {
        val att = attempt ?: return
        if (isSubmitting) return
        isSubmitting = true
        scope.launch {
            val merged = HashMap<String, AttemptAnswerEntity>()
            questions.forEach { q ->
                val prev = answersMap[q.id]
                val sec = perQuestionSec[q.id] ?: prev?.timeSpentSec ?: 0
                merged[q.id] = AttemptAnswerEntity(
                    attemptId = attemptId,
                    questionId = q.id,
                    selectedOption = prev?.selectedOption,
                    isMarkedForReview = prev?.isMarkedForReview ?: false,
                    isCorrect = prev?.isCorrect,
                    timeSpentSec = sec
                )
            }
            val qMap = questions.associateBy { it.id }
            vm.testRepo.submitAttempt(att.attemptId, merged, qMap, elapsedSec)
            vm.refreshWeakAreas()
            onSubmitted(att.attemptId)
        }
    }

    // Live timer + per-question active time tracking + periodic auto-save
    LaunchedEffect(isLoading, isPaused, isSubmitting, attempt?.durationSec) {
        if (isLoading || isPaused || isSubmitting) return@LaunchedEffect
        val att = attempt ?: return@LaunchedEffect
        while (!isPaused && !isSubmitting) {
            delay(1000L)
            elapsedSec++
            val topIdx = listState.firstVisibleItemIndex.coerceIn(0, (questions.size - 1).coerceAtLeast(0))
            questions.getOrNull(topIdx)?.let { activeQ ->
                perQuestionSec[activeQ.id] = (perQuestionSec[activeQ.id] ?: 0) + 1
            }
            if (elapsedSec % 10 == 0) {
                vm.testRepo.updateAttemptElapsed(attemptId, elapsedSec)
            }
            if (att.durationSec > 0 && elapsedSec >= att.durationSec) {
                vm.emitToast("Time is up! Submitting test automatically.")
                doSubmit()
                break
            }
        }
    }

    // Auto-translate visible items when EN or BOTH is selected
    LaunchedEffect(languageMode, listState.firstVisibleItemIndex, questions.size) {
        if (languageMode == LanguageMode.HINDI || questions.isEmpty()) return@LaunchedEffect
        val start = listState.firstVisibleItemIndex.coerceAtLeast(0)
        val end = (start + 4).coerceAtMost(questions.lastIndex)
        for (idx in start..end) {
            val q = questions[idx]
            val existing = translationsMap[q.id]
            if (existing == null || existing.offlineUnavailable) {
                translationsMap[q.id] = ResolvedQuestionText("", "", "", "", "", "", false, isLoading = true)
                val res = vm.translationRepo.ensureTranslated(q, includeExplanation = true)
                translationsMap[q.id] = res
            }
        }
    }

    fun persistQuestionState(q: QuestionEntity, selected: String?, marked: Boolean) {
        val isCorrect = if (selected != null && selected != "SKIP") {
            selected.equals(q.correct, ignoreCase = true)
        } else null
        val updated = AttemptAnswerEntity(
            attemptId = attemptId,
            questionId = q.id,
            selectedOption = selected,
            isMarkedForReview = marked,
            isCorrect = isCorrect,
            timeSpentSec = perQuestionSec[q.id] ?: 0,
            updatedAt = System.currentTimeMillis()
        )
        answersMap[q.id] = updated
        scope.launch {
            vm.testRepo.saveAnswerProgress(attemptId, updated, answeredCount, markedCount, elapsedSec)
        }
    }

    // Guard accidental back press
    BackHandler {
        if (showPaletteSheet) showPaletteSheet = false
        else showExitDialog = true
    }

    // Dialogs
    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            title = { Text("Pause or Exit Test?") },
            text = {
                Text(
                    "Your progress ($answeredCount/${questions.size} answered) is saved automatically. What would you like to do?"
                )
            },
            confirmButton = {
                Button(onClick = { showExitDialog = false }) {
                    Text("Resume Test")
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = {
                        showExitDialog = false
                        scope.launch {
                            vm.testRepo.updateAttemptElapsed(attemptId, elapsedSec)
                            onExitHome()
                        }
                    }) {
                        Text("Save & Exit")
                    }
                    TextButton(onClick = {
                        showExitDialog = false
                        doSubmit()
                    }) {
                        Text("Submit", color = CrimsonError)
                    }
                }
            }
        )
    }

    if (showSubmitDialog) {
        AlertDialog(
            onDismissRequest = { showSubmitDialog = false },
            title = { Text("Submit Test Summary") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Please review your attempt summary before submitting:")
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StatMiniChip("Answered", "$answeredCount", EmeraldSuccess, Modifier.weight(1f))
                        StatMiniChip("Unanswered", "$unansweredCount", MaterialTheme.colorScheme.onSurfaceVariant, Modifier.weight(1f))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StatMiniChip("Marked", "$markedCount", PurpleMarked, Modifier.weight(1f))
                        StatMiniChip("Skipped", "$skippedCount", AmberPyq, Modifier.weight(1f))
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSubmitDialog = false
                        doSubmit()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess)
                ) {
                    Text("Submit Now")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSubmitDialog = false }) { Text("Keep Solving") }
            }
        )
    }

    flagTargetQuestion?.let { q ->
        var selectedReason by remember { mutableStateOf("Wrong Answer Key") }
        var note by remember { mutableStateOf("") }
        val reasons = listOf("Wrong Answer Key", "Typo / Spelling Error", "Incomplete Question", "Wrong PYQ Tag", "Other")
        AlertDialog(
            onDismissRequest = { flagTargetQuestion = null },
            title = { Text("Flag Question Issue") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    reasons.forEach { r ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedReason = r }
                                .padding(vertical = 2.dp)
                        ) {
                            RadioButton(selected = selectedReason == r, onClick = { selectedReason = r })
                            Text(r, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Optional note") },
                        singleLine = false,
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    vm.flagQuestion(q.id, selectedReason, note)
                    flagTargetQuestion = null
                }) {
                    Text("Save Flag")
                }
            },
            dismissButton = {
                TextButton(onClick = { flagTargetQuestion = null }) { Text("Cancel") }
            }
        )
    }

    if (showPaletteSheet) {
        ModalBottomSheet(
            onDismissRequest = { showPaletteSheet = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 26.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Question Palette (${questions.size})", style = MaterialTheme.typography.titleLarge)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LegendDot(EmeraldSuccess, "Ans ($answeredCount)")
                    LegendDot(PurpleMarked, "Marked ($markedCount)")
                    LegendDot(AmberPyq, "Skip ($skippedCount)")
                    LegendDot(MaterialTheme.colorScheme.outline, "Left ($unansweredCount)")
                }
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 46.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(290.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(questions) { idx, q ->
                        val ans = answersMap[q.id]
                        val bg = when {
                            ans?.isMarkedForReview == true -> PurpleMarked
                            ans?.selectedOption == "SKIP" -> AmberPyq
                            ans?.selectedOption != null -> EmeraldSuccess
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        }
                        val fg = if (ans?.isMarkedForReview == true || ans?.selectedOption != null) Color.White
                        else MaterialTheme.colorScheme.onSurface
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(bg)
                                .clickable {
                                    showPaletteSheet = false
                                    scope.launch { listState.animateScrollToItem(idx) }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "${idx + 1}",
                                color = fg,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }
    }

    val att = attempt
    val remainingSec = if (att != null && att.durationSec > 0) (att.durationSec - elapsedSec).coerceAtLeast(0) else -1
    val isLowTime = remainingSec in 0..60

    Scaffold(
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 4.dp
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Row 1: Timer, Pause, Palette, Submit
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isLowTime) CrimsonError.copy(alpha = 0.16f)
                                else MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Timer,
                                        null,
                                        tint = if (isLowTime) CrimsonError else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = if (remainingSec >= 0) DateUtils.formatDuration(remainingSec)
                                        else DateUtils.formatDuration(elapsedSec),
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                        color = if (isLowTime) CrimsonError else MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            IconButton(
                                onClick = { isPaused = !isPaused },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    if (isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                    contentDescription = if (isPaused) "Resume" else "Pause"
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedButton(
                                onClick = { showPaletteSheet = true },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier.height(34.dp)
                            ) {
                                Icon(Icons.Rounded.GridView, null, Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("$answeredCount/${questions.size}", style = MaterialTheme.typography.labelSmall)
                            }
                            Button(
                                onClick = { showSubmitDialog = true },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                modifier = Modifier.height(34.dp)
                            ) {
                                Text("Submit", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // Row 2: Quick Language Toggle (HI | EN | Both) + Font Size (A- / A+)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            LanguageMode.entries.forEach { lm ->
                                val selected = languageMode == lm
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.clickable {
                                        languageMode = lm
                                        vm.setDefaultLanguage(lm)
                                    }
                                ) {
                                    Text(
                                        lm.shortLabel,
                                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.clickable { vm.setFontSize(prefs.fontSizeLevel.smaller()) }
                            ) {
                                Text(
                                    "A-",
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                            Text(
                                prefs.fontSizeLevel.shortLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.clickable { vm.setFontSize(prefs.fontSizeLevel.larger()) }
                            ) {
                                Text(
                                    "A+",
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        floatingActionButton = {
            AnimatedVisibility(visible = showScrollToTop) {
                SmallFloatingActionButton(
                    onClick = { scope.launch { listState.animateScrollToItem(0) } },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.White
                ) {
                    Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Scroll to top")
                }
            }
        }
    ) { padding ->
        when {
            isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
            isPaused -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                        .padding(padding),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Rounded.Pause, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(44.dp))
                            Text("Test Paused", style = MaterialTheme.typography.headlineSmall)
                            Text(
                                "Timer is paused. Questions are hidden so you can take a clean break.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(onClick = { isPaused = false }) {
                                Icon(Icons.Rounded.PlayArrow, null)
                                Spacer(Modifier.width(6.dp))
                                Text("Resume Test")
                            }
                        }
                    }
                }
            }
            else -> {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                        .padding(padding),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    itemsIndexed(questions, key = { _, q -> q.id }) { idx, q ->
                        val ans = answersMap[q.id]
                        val optOrder = optionOrders[q.id] ?: listOf("A", "B", "C", "D")
                        val tr = translationsMap[q.id]
                        QuizQuestionCard(
                            index = idx + 1,
                            total = questions.size,
                            question = q,
                            optionOrder = optOrder,
                            answer = ans,
                            languageMode = languageMode,
                            fontScale = prefs.fontSizeLevel.scale,
                            instantMode = att?.instantPracticeMode == true,
                            translation = tr,
                            isBookmarked = q.id in bookmarkIds,
                            isFlagged = q.id in flaggedIds,
                            dark = dark,
                            onSelectOption = { optKey ->
                                val nextSel = if (ans?.selectedOption == optKey && att?.instantPracticeMode != true) null else optKey
                                persistQuestionState(q, nextSel, ans?.isMarkedForReview ?: false)
                            },
                            onSkip = {
                                val nextSel = if (ans?.selectedOption == "SKIP") null else "SKIP"
                                persistQuestionState(q, nextSel, ans?.isMarkedForReview ?: false)
                            },
                            onToggleMark = {
                                persistQuestionState(q, ans?.selectedOption, !(ans?.isMarkedForReview ?: false))
                            },
                            onToggleBookmark = { vm.toggleBookmark(q.id) },
                            onFlag = { flagTargetQuestion = q },
                            onRetryTranslate = {
                                scope.launch {
                                    translationsMap[q.id] = ResolvedQuestionText("", "", "", "", "", "", false, isLoading = true)
                                    translationsMap[q.id] = vm.translationRepo.ensureTranslated(q, includeExplanation = true)
                                }
                            }
                        )
                    }

                    item {
                        Button(
                            onClick = { showSubmitDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess)
                        ) {
                            Icon(Icons.Rounded.CheckCircle, null)
                            Spacer(Modifier.width(8.dp))
                            Text("Review & Submit Test", style = MaterialTheme.typography.titleMedium)
                        }
                        Spacer(Modifier.height(48.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun QuizQuestionCard(
    index: Int,
    total: Int,
    question: QuestionEntity,
    optionOrder: List<String>,
    answer: AttemptAnswerEntity?,
    languageMode: LanguageMode,
    fontScale: Float,
    instantMode: Boolean,
    translation: ResolvedQuestionText?,
    isBookmarked: Boolean,
    isFlagged: Boolean,
    dark: Boolean,
    onSelectOption: (String) -> Unit,
    onSkip: () -> Unit,
    onToggleMark: () -> Unit,
    onToggleBookmark: () -> Unit,
    onFlag: () -> Unit,
    onRetryTranslate: () -> Unit
) {
    val selected = answer?.selectedOption
    val isMarked = answer?.isMarkedForReview == true
    val revealed = instantMode && selected != null && selected != "SKIP"

    fun textFor(hi: String, en: String?): String {
        val cleanEn = en?.trim().orEmpty()
        return when (languageMode) {
            LanguageMode.HINDI -> hi
            LanguageMode.ENGLISH -> cleanEn.ifBlank { hi }
            LanguageMode.BILINGUAL -> if (cleanEn.isNotBlank() && cleanEn != hi) "$hi\n$cleanEn" else hi
        }
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = if (dark) 0.dp else 2.dp),
        border = if (isMarked) BorderStroke(1.5.dp, PurpleMarked)
        else if (dark) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        else null
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Prominent PYQ badge at very top of card
            if (question.pyqTag.isNotBlank()) {
                PyqBadge(question.pyqTag)
            }

            // Question Meta Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            "Q$index / $total",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    if (languageMode != LanguageMode.HINDI && translation?.isAutoTranslated == true) {
                        AutoTranslatedBadge()
                    }
                    if (languageMode != LanguageMode.HINDI && translation?.isLoading == true) {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onToggleBookmark, modifier = Modifier.size(32.dp)) {
                        Icon(
                            if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            contentDescription = "Bookmark",
                            tint = if (isBookmarked) AmberPyq else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(onClick = onFlag, modifier = Modifier.size(32.dp)) {
                        Icon(
                            if (isFlagged) Icons.Rounded.Flag else Icons.Rounded.OutlinedFlag,
                            contentDescription = "Flag issue",
                            tint = if (isFlagged) CrimsonError else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            // Polite offline translation notice
            if (languageMode != LanguageMode.HINDI && translation?.offlineUnavailable == true) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.CloudOff, null, tint = AmberPyq, modifier = Modifier.size(16.dp))
                            Text(
                                "You're offline. Showing Hindi until connected for translation.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                        TextButton(onClick = onRetryTranslate, contentPadding = PaddingValues(horizontal = 6.dp)) {
                            Text("Retry", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            // Question Text (scaled)
            Text(
                text = textFor(question.question, translation?.questionTextEn?.ifBlank { question.questionEn }),
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = (15.5f * fontScale).sp,
                    lineHeight = (23f * fontScale).sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = MaterialTheme.colorScheme.onSurface
            )

            // 4 Options (A–D, honoring option shuffle mapping)
            optionOrder.forEachIndexed { displayIdx, originalKey ->
                val displayLabel = listOf("A", "B", "C", "D")[displayIdx]
                val hiText = when (originalKey) {
                    "A" -> question.optionA
                    "B" -> question.optionB
                    "C" -> question.optionC
                    else -> question.optionD
                }
                val enText = when (originalKey) {
                    "A" -> translation?.optAEn?.ifBlank { question.optionAEn }
                    "B" -> translation?.optBEn?.ifBlank { question.optionBEn }
                    "C" -> translation?.optCEn?.ifBlank { question.optionCEn }
                    else -> translation?.optDEn?.ifBlank { question.optionDEn }
                }

                val isSelected = selected == originalKey
                val isCorrectOpt = originalKey.equals(question.correct, ignoreCase = true)

                val bgColor = when {
                    revealed && isCorrectOpt -> if (dark) EmeraldBgDark else EmeraldBgLight
                    revealed && isSelected && !isCorrectOpt -> if (dark) CrimsonBgDark else CrimsonBgLight
                    !revealed && isSelected -> MaterialTheme.colorScheme.primaryContainer
                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f)
                }
                val borderColor = when {
                    revealed && isCorrectOpt -> EmeraldSuccess
                    revealed && isSelected && !isCorrectOpt -> CrimsonError
                    !revealed && isSelected -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.outlineVariant
                }
                val badgeBg = when {
                    revealed && isCorrectOpt -> EmeraldSuccess
                    revealed && isSelected && !isCorrectOpt -> CrimsonError
                    !revealed && isSelected -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.surface
                }
                val badgeFg = if ((revealed && (isCorrectOpt || isSelected)) || (!revealed && isSelected)) Color.White
                else MaterialTheme.colorScheme.onSurface

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = bgColor,
                    border = BorderStroke(if (isSelected || (revealed && isCorrectOpt)) 1.6.dp else 1.dp, borderColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectOption(originalKey) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(badgeBg)
                                .border(1.dp, borderColor.copy(alpha = 0.4f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(displayLabel, color = badgeFg, style = MaterialTheme.typography.labelMedium)
                        }
                        Text(
                            text = textFor(hiText, enText),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = (14.2f * fontScale).sp,
                                lineHeight = (20.5f * fontScale).sp
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // 5th "Skip / Not Attempted" + Mark for Review Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selected == "SKIP",
                    onClick = onSkip,
                    label = { Text("Skip / Not Attempted", style = MaterialTheme.typography.labelSmall) },
                    leadingIcon = { Icon(Icons.Rounded.SkipNext, null, Modifier.size(16.dp)) },
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = isMarked,
                    onClick = onToggleMark,
                    label = { Text(if (isMarked) "Marked" else "Mark Review", style = MaterialTheme.typography.labelSmall) },
                    leadingIcon = {
                        Icon(
                            Icons.Rounded.RateReview,
                            null,
                            Modifier.size(15.dp),
                            tint = if (isMarked) PurpleMarked else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                )
            }

            // Instant Practice Mode Explanation
            AnimatedVisibility(visible = revealed && question.explanation.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (dark) Color(0xFF14241E) else Color(0xFFF0FDF4),
                    border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.Lightbulb, null, tint = EmeraldSuccess, modifier = Modifier.size(17.dp))
                            Text(
                                "Explanation (Correct: ${question.correct})",
                                style = MaterialTheme.typography.labelMedium,
                                color = EmeraldSuccess
                            )
                        }
                        Text(
                            text = textFor(question.explanation, translation?.explanationEn),
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = (13.2f * fontScale).sp,
                                lineHeight = (19.5f * fontScale).sp
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
