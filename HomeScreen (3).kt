package com.pyqbymanvi.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pyqbymanvi.app.data.local.QuestionEntity
import com.pyqbymanvi.app.data.model.SubjectSummary
import com.pyqbymanvi.app.data.model.TestConfig
import com.pyqbymanvi.app.data.model.TestMode
import com.pyqbymanvi.app.data.util.DateUtils
import com.pyqbymanvi.app.ui.AppViewModel
import com.pyqbymanvi.app.ui.components.PyqBadge
import com.pyqbymanvi.app.ui.theme.AmberPyq
import com.pyqbymanvi.app.ui.theme.CrimsonError
import com.pyqbymanvi.app.ui.theme.EmeraldSuccess
import com.pyqbymanvi.app.ui.theme.IndigoAccent
import com.pyqbymanvi.app.ui.theme.IndigoPrimary
import com.pyqbymanvi.app.ui.theme.PurpleMarked
import com.pyqbymanvi.app.ui.theme.TealAccent
import com.pyqbymanvi.app.ui.theme.isAppDark
import kotlinx.coroutines.delay

@Composable
fun HomeScreen(
    vm: AppViewModel,
    onSubjectClick: (String) -> Unit,
    onOpenCustomBuilder: () -> Unit,
    onOpenPreTest: (TestConfig) -> Unit,
    onOpenSettings: () -> Unit
) {
    val prefs by vm.preferences.collectAsState()
    val subjects by vm.subjectSummaries.collectAsState()
    val activeQCount by vm.activeQuestionCount.collectAsState()
    val activePyqCount by vm.activePyqCount.collectAsState()
    val onlyPyq by vm.onlyPyqFilter.collectAsState()
    val isSyncing by vm.isSyncing.collectAsState()
    val latestSync by vm.latestSyncLog.collectAsState()
    val streak by vm.streakInfo.collectAsState()
    val weakArea by vm.weakAreaInfo.collectAsState()
    val bookmarkIds by vm.bookmarkIds.collectAsState()
    val dark = isAppDark(prefs.themeMode)

    var searchQuery by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<List<QuestionEntity>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }
    var showGoalDialog by remember { mutableStateOf(false) }

    LaunchedEffect(searchQuery) {
        val q = searchQuery.trim()
        if (q.length < 2) {
            searchResults = emptyList()
            isSearching = false
            return@LaunchedEffect
        }
        isSearching = true
        delay(220)
        searchResults = vm.searchGlobal(q)
        isSearching = false
    }

    if (showGoalDialog) {
        var sliderVal by remember { mutableFloatStateOf(prefs.dailyGoal.toFloat()) }
        AlertDialog(
            onDismissRequest = { showGoalDialog = false },
            title = { Text("Set Daily Question Goal") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "${sliderVal.toInt()} questions / day",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Slider(
                        value = sliderVal,
                        onValueChange = { sliderVal = it },
                        valueRange = 10f..250f,
                        steps = 23
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(25, 50, 100, 150).forEach { preset ->
                            FilterChip(
                                selected = sliderVal.toInt() == preset,
                                onClick = { sliderVal = preset.toFloat() },
                                label = { Text("$preset") }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    vm.setDailyGoal(sliderVal.toInt())
                    showGoalDialog = false
                }) { Text("Save Goal") }
            },
            dismissButton = {
                TextButton(onClick = { showGoalDialog = false }) { Text("Cancel") }
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 96.dp)
    ) {
        // Prominent Top Hero Header
        item {
            val heroBrush = if (dark) {
                Brush.linearGradient(listOf(Color(0xFF141B38), Color(0xFF0D111A)))
            } else {
                Brush.linearGradient(listOf(IndigoPrimary, Color(0xFF312E81)))
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(heroBrush)
                    .padding(horizontal = 18.dp, vertical = 18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "MOCK TEST MANVI RATHORE",
                                color = Color.White,
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 0.3.sp,
                                    fontSize = 19.sp
                                ),
                                maxLines = 2
                            )
                            Spacer(Modifier.height(4.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = AmberPyq
                                ) {
                                    Text(
                                        text = "PYQ BY MANVI",
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = 0.6.sp
                                        ),
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                    )
                                }
                                Text(
                                    text = "$activeQCount Qs cached offline",
                                    color = Color.White.copy(alpha = 0.78f),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { vm.toggleThemeQuick() },
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.14f))
                            ) {
                                Icon(
                                    imageVector = if (dark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                    contentDescription = "Toggle theme",
                                    tint = Color.White,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            IconButton(
                                onClick = onOpenSettings,
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.14f))
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Settings,
                                    contentDescription = "Settings",
                                    tint = Color.White,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }

                    // Prominent Refresh / Sync Tests bar inside Hero
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { vm.openSyncSheet() }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    val dotColor = when {
                                        isSyncing -> AmberPyq
                                        latestSync?.status == "ERROR" -> CrimsonError
                                        latestSync?.status == "SUCCESS" || latestSync?.status == "UP_TO_DATE" -> EmeraldSuccess
                                        else -> Color.LightGray
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(dotColor)
                                    )
                                    Text(
                                        text = when {
                                            isSyncing -> "Syncing latest tests..."
                                            latestSync?.status == "ERROR" -> "Offline mode • Sync issue"
                                            else -> "Synced ${DateUtils.formatRelativeTime(prefs.lastSyncTime)}"
                                        },
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                                Text(
                                    text = "Tap to view Sync Health Report",
                                    color = Color.White.copy(alpha = 0.7f),
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Button(
                                onClick = { vm.syncNow(showSheetOnFinish = true) },
                                enabled = !isSyncing,
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.White,
                                    contentColor = IndigoPrimary
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                if (isSyncing) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = IndigoPrimary
                                    )
                                } else {
                                    Icon(
                                        Icons.Rounded.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    if (isSyncing) "Syncing" else "Sync Tests",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                }
            }
        }

        // Daily Target & Study Streak Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = if (dark) 0.dp else 2.dp),
                border = if (dark) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = AmberPyq.copy(alpha = 0.16f),
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Rounded.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = AmberPyq,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = "${streak.streakDays}-Day Streak",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                                )
                                Text(
                                    text = "Today: ${streak.todaySolved} / ${prefs.dailyGoal} questions solved",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.clickable { showGoalDialog = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(13.dp))
                                Text("Goal", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }

                    val prog = (streak.todaySolved.toFloat() / prefs.dailyGoal.coerceAtLeast(1)).coerceIn(0f, 1f)
                    LinearProgressIndicator(
                        progress = { prog },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = if (prog >= 1f) EmeraldSuccess else MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                }
            }
        }

        // Global Question Search Bar
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                placeholder = {
                    Text(
                        "Search questions, topics or PYQ tag (e.g. REET, 1857)",
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                )
            )
            Spacer(Modifier.height(10.dp))
        }

        // Instant Search Results Panel
        if (searchQuery.trim().length >= 2) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        if (isSearching) "Searching..." else "${searchResults.size} matching question(s)",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (searchResults.isNotEmpty()) {
                        TextButton(onClick = {
                            onOpenPreTest(
                                TestConfig(
                                    mode = TestMode.CUSTOM_MOCK,
                                    title = "Search: ${searchQuery.trim().take(24)}",
                                    questionIds = searchResults.map { it.id },
                                    durationMinutes = (searchResults.size).coerceIn(5, 60)
                                )
                            )
                        }) {
                            Icon(Icons.Rounded.PlayArrow, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Practice All")
                        }
                    }
                }
            }

            items(searchResults.take(30), key = { "search_${it.id}" }) { q ->
                val isBookmarked = q.id in bookmarkIds
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 5.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (q.pyqTag.isNotBlank()) PyqBadge(q.pyqTag)
                            else Text(
                                "${q.subject} › ${q.testName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { vm.toggleBookmark(q.id) },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                    contentDescription = "Bookmark",
                                    tint = if (isBookmarked) AmberPyq else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Text(
                            text = q.question,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${q.subject} • ${q.testName} • Ans: ${q.correct}",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldSuccess
                        )
                    }
                }
            }
            if (!isSearching && searchResults.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "No questions match \"${searchQuery.trim()}\". Try another keyword or PYQ tag.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            return@LazyColumn
        }

        // Quick Action Row: Custom Mock Builder + Only PYQs toggle
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onOpenCustomBuilder,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(7.dp))
                    Text("Custom Mock Builder", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }

                FilterChip(
                    selected = onlyPyq,
                    onClick = { vm.toggleOnlyPyqFilter() },
                    modifier = Modifier.height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    label = {
                        Text(
                            "Only PYQs",
                            style = MaterialTheme.typography.labelMedium
                        )
                    },
                    leadingIcon = {
                        Icon(
                            Icons.Rounded.Verified,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = AmberPyq,
                        selectedLabelColor = Color.White,
                        selectedLeadingIconColor = Color.White
                    )
                )
            }
        }

        // Weak Areas Smart Card
        item {
            AnimatedVisibility(visible = weakArea.totalWeakQuestions > 0) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (dark) Color(0xFF2B1218) else Color(0xFFFFF1F2)
                    ),
                    border = BorderStroke(1.dp, CrimsonError.copy(alpha = 0.25f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Bolt,
                                    contentDescription = null,
                                    tint = CrimsonError,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    "Weak Areas",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = CrimsonError
                                )
                            }
                            Spacer(Modifier.height(3.dp))
                            Text(
                                buildString {
                                    append("${weakArea.totalWeakQuestions} question(s) need focus")
                                    weakArea.weakestSubject?.let { s ->
                                        val acc = weakArea.weakestAccuracy?.toInt() ?: 0
                                        append(" • $s ($acc% acc)")
                                    }
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = {
                                onOpenPreTest(
                                    TestConfig(
                                        mode = TestMode.WEAK_AREAS,
                                        title = "Weak Areas Focus Test",
                                        questionIds = weakArea.weakQuestionIds,
                                        durationMinutes = weakArea.weakQuestionIds.size.coerceIn(10, 45)
                                    )
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonError),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text("Practice", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        // Section Header: Subjects
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    if (onlyPyq) "Subjects (PYQs Only)" else "Subjects",
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    if (onlyPyq) "$activePyqCount PYQs" else "${subjects.size} subjects",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (subjects.isEmpty()) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (isSyncing) {
                            CircularProgressIndicator()
                            Text(
                                "Downloading your mock tests for offline use...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Icon(
                                Icons.Rounded.HealthAndSafety,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(42.dp)
                            )
                            Text(
                                if (onlyPyq) "No PYQ-tagged questions found" else "No tests cached yet",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                if (onlyPyq) "Turn off 'Only PYQs' filter to browse all questions."
                                else "Tap Sync Tests to download your complete question bank for fast offline practice.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(onClick = {
                                if (onlyPyq) vm.setOnlyPyqFilter(false)
                                else vm.syncNow(showSheetOnFinish = true)
                            }) {
                                Text(if (onlyPyq) "Show All Questions" else "Sync Tests Now")
                            }
                        }
                    }
                }
            }
        } else {
            items(subjects, key = { it.subject }) { sub ->
                SubjectCard(
                    summary = sub,
                    dark = dark,
                    onClick = { onSubjectClick(sub.subject) }
                )
            }
        }
    }
}

@Composable
private fun SubjectCard(
    summary: SubjectSummary,
    dark: Boolean,
    onClick: () -> Unit
) {
    val (icon, tint) = remember(summary.subject) { subjectVisual(summary.subject) }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = if (dark) 0.dp else 2.dp),
        border = if (dark) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = tint.copy(alpha = 0.14f),
                modifier = Modifier.size(50.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = summary.subject,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "${summary.testCount} Tests • ${summary.questionCount} Qs",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (summary.pyqCount > 0) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = AmberPyq.copy(alpha = 0.15f)
                        ) {
                            Text(
                                "${summary.pyqCount} PYQ",
                                style = MaterialTheme.typography.labelSmall,
                                color = AmberPyq,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                summary.accuracyPercent?.let { acc ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        LinearProgressIndicator(
                            progress = { (acc / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .width(90.dp)
                                .height(5.dp)
                                .clip(RoundedCornerShape(999.dp)),
                            color = if (acc >= 70f) EmeraldSuccess else AmberPyq,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                        Text(
                            "${acc.toInt()}% accuracy",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Icon(
                Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun subjectVisual(subject: String): Pair<ImageVector, Color> {
    val s = subject.lowercase()
    return when {
        s.contains("भूगोल") || s.contains("geography") -> Icons.Rounded.Public to TealAccent
        s.contains("इतिहास") || s.contains("history") -> Icons.Rounded.AutoStories to AmberPyq
        s.contains("कला") || s.contains("art") || s.contains("culture") -> Icons.Rounded.AutoStories to PurpleMarked
        s.contains("राज") || s.contains("polity") -> Icons.Rounded.Verified to IndigoAccent
        s.contains("विज्ञान") || s.contains("science") -> Icons.Rounded.Science to EmeraldSuccess
        s.contains("मनोविज्ञान") || s.contains("psychology") || s.contains("teaching") -> Icons.Rounded.Psychology to PurpleMarked
        else -> Icons.Rounded.MenuBook to IndigoAccent
    }
}
