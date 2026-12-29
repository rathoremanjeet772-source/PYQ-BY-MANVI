package com.pyqbymanvi.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pyqbymanvi.app.data.local.QuestionEntity
import com.pyqbymanvi.app.data.model.QuestionPool
import com.pyqbymanvi.app.data.model.TestConfig
import com.pyqbymanvi.app.data.model.TestMode
import com.pyqbymanvi.app.ui.AppViewModel
import com.pyqbymanvi.app.ui.theme.EmeraldSuccess
import kotlinx.coroutines.launch

/**
 * Custom Mock Builder: multi-select subjects, specific topics (Test_Name),
 * question pool (All, Unattempted Only, PYQs Only), and question count.
 * Intentionally omits any "Filter by PYQ Exam/Year" selector to keep scrolling fast and clean.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CustomMockBuilderScreen(
    vm: AppViewModel,
    onBack: () -> Unit,
    onProceedToSetup: (TestConfig) -> Unit
) {
    val scope = rememberCoroutineScope()
    var allQuestions by remember { mutableStateOf<List<QuestionEntity>>(emptyList()) }
    var selectedSubjects by remember { mutableStateOf<Set<String>>(emptySet()) }
    var selectedTopics by remember { mutableStateOf<Set<Pair<String, String>>>(emptySet()) }
    var selectedPool by remember { mutableStateOf(QuestionPool.ALL) }
    var desiredCount by remember { mutableIntStateOf(25) }
    var matchingPool by remember { mutableStateOf<List<QuestionEntity>>(emptyList()) }

    LaunchedEffect(Unit) {
        allQuestions = vm.testRepo.getAllActiveQuestions()
    }

    val subjects = remember(allQuestions) {
        allQuestions.map { it.subject }.distinct().sorted()
    }

    val availableTopics = remember(allQuestions, selectedSubjects) {
        allQuestions
            .filter { selectedSubjects.isEmpty() || it.subject in selectedSubjects }
            .map { it.subject to it.testName }
            .distinct()
            .sortedWith(compareBy({ it.first }, { it.second }))
    }

    LaunchedEffect(allQuestions, selectedSubjects, selectedTopics, selectedPool) {
        if (allQuestions.isEmpty()) {
            matchingPool = emptyList()
            return@LaunchedEffect
        }
        matchingPool = vm.testRepo.buildCustomPool(selectedSubjects, selectedTopics, selectedPool)
        if (desiredCount > matchingPool.size && matchingPool.isNotEmpty()) {
            desiredCount = matchingPool.size
        } else if (desiredCount == 0 && matchingPool.isNotEmpty()) {
            desiredCount = matchingPool.size.coerceAtMost(25)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Tune, null, tint = MaterialTheme.colorScheme.primary)
                        Text("Custom Mock Builder", style = MaterialTheme.typography.titleLarge)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            "${matchingPool.size} Matching",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = if (matchingPool.isNotEmpty()) EmeraldSuccess else MaterialTheme.colorScheme.error
                        )
                        val pickCount = desiredCount.coerceAtMost(matchingPool.size)
                        Text(
                            "Selecting $pickCount questions",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        enabled = matchingPool.isNotEmpty(),
                        onClick = {
                            scope.launch {
                                val pickCount = desiredCount.coerceAtMost(matchingPool.size).coerceAtLeast(1)
                                val chosen = matchingPool.shuffled().take(pickCount)
                                val label = when {
                                    selectedTopics.size == 1 -> selectedTopics.first().second
                                    selectedSubjects.size == 1 -> "${selectedSubjects.first()} Custom"
                                    else -> "Custom Mock ($pickCount Qs)"
                                }
                                onProceedToSetup(
                                    TestConfig(
                                        mode = TestMode.CUSTOM_MOCK,
                                        title = label,
                                        subject = selectedSubjects.firstOrNull().orEmpty(),
                                        questionIds = chosen.map { it.id },
                                        durationMinutes = (pickCount * 0.8f).toInt().coerceIn(5, 180)
                                    )
                                )
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp)
                    ) {
                        Text("Next: Setup")
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.Rounded.ArrowForward, null, Modifier.size(18.dp))
                    }
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Question Pool Selection
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("1. Question Pool", style = MaterialTheme.typography.titleMedium)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            QuestionPool.entries.forEach { pool ->
                                FilterChip(
                                    selected = selectedPool == pool,
                                    onClick = { selectedPool = pool },
                                    label = { Text(pool.label) },
                                    leadingIcon = if (selectedPool == pool) {
                                        { Icon(Icons.Rounded.CheckCircle, null, Modifier.size(16.dp)) }
                                    } else null,
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.primary
                                    )
                                )
                            }
                        }
                    }
                }
            }

            // 2. Subjects Selection
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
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
                            Text("2. Select Subjects", style = MaterialTheme.typography.titleMedium)
                            Row {
                                TextButton(onClick = {
                                    selectedSubjects = subjects.toSet()
                                    selectedTopics = emptySet()
                                }) { Text("All") }
                                TextButton(onClick = {
                                    selectedSubjects = emptySet()
                                    selectedTopics = emptySet()
                                }) { Text("Clear") }
                            }
                        }
                        if (selectedSubjects.isEmpty()) {
                            Text(
                                "All subjects included by default. Tap specific subjects to narrow down.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            subjects.forEach { sub ->
                                val isSelected = sub in selectedSubjects
                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        val next = selectedSubjects.toMutableSet()
                                        if (isSelected) next.remove(sub) else next.add(sub)
                                        selectedSubjects = next
                                        selectedTopics = selectedTopics.filter { next.isEmpty() || it.first in next }.toSet()
                                    },
                                    label = { Text(sub) }
                                )
                            }
                        }
                    }
                }
            }

            // 3. Topics Selection (Test_Name)
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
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
                            Text("3. Specific Topics (${availableTopics.size})", style = MaterialTheme.typography.titleMedium)
                            if (selectedTopics.isNotEmpty()) {
                                TextButton(onClick = { selectedTopics = emptySet() }) { Text("Clear") }
                            }
                        }
                        if (availableTopics.isEmpty()) {
                            Text(
                                "No topics available yet. Sync tests first.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                availableTopics.forEach { pair ->
                                    val isSelected = pair in selectedTopics
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = {
                                            val next = selectedTopics.toMutableSet()
                                            if (isSelected) next.remove(pair) else next.add(pair)
                                            selectedTopics = next
                                        },
                                        label = { Text(pair.second) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. Question Count
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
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
                            Text("4. Question Count", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${desiredCount.coerceAtMost(matchingPool.size)} Qs",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        val maxQ = matchingPool.size.coerceAtLeast(1)
                        if (maxQ > 1) {
                            Slider(
                                value = desiredCount.coerceIn(1, maxQ).toFloat(),
                                onValueChange = { desiredCount = it.toInt() },
                                valueRange = 1f..maxQ.toFloat()
                            )
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(10, 20, 30, 50, 100).filter { it <= maxQ }.forEach { preset ->
                                FilterChip(
                                    selected = desiredCount == preset,
                                    onClick = { desiredCount = preset },
                                    label = { Text("$preset") }
                                )
                            }
                            if (maxQ > 0) {
                                FilterChip(
                                    selected = desiredCount == maxQ,
                                    onClick = { desiredCount = maxQ },
                                    label = { Text("All ($maxQ)") }
                                )
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
