package com.pyqbymanvi.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pyqbymanvi.app.data.model.LanguageMode
import com.pyqbymanvi.app.ui.AppViewModel
import com.pyqbymanvi.app.ui.theme.AmberPyq
import com.pyqbymanvi.app.ui.theme.EmeraldSuccess
import kotlinx.coroutines.launch
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PreTestSetupScreen(
    vm: AppViewModel,
    onBack: () -> Unit,
    onLaunchAttempt: (Long) -> Unit
) {
    val config by vm.pendingTestConfig.collectAsState()
    val current = config
    val scope = rememberCoroutineScope()

    if (current == null) {
        onBack()
        return
    }

    var unlimitedTimer by remember { mutableStateOf(current.durationMinutes == 0) }
    var durationMin by remember { mutableIntStateOf(if (current.durationMinutes > 0) current.durationMinutes else 30) }
    var negEnabled by remember { mutableStateOf(current.negativeMarkEnabled) }
    var negValue by remember { mutableFloatStateOf(current.negativeMarkValue) }
    var languageMode by remember { mutableStateOf(current.languageMode) }
    var shuffleQuestions by remember { mutableStateOf(current.shuffleQuestions) }
    var shuffleOptions by remember { mutableStateOf(current.shuffleOptions) }
    var instantMode by remember { mutableStateOf(current.instantPracticeMode) }
    var isStarting by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Test Setup", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        },
        bottomBar = {
            Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 8.dp) {
                Button(
                    enabled = !isStarting && current.questionIds.isNotEmpty(),
                    onClick = {
                        isStarting = true
                        scope.launch {
                            val updated = current.copy(
                                durationMinutes = if (unlimitedTimer) 0 else durationMin,
                                negativeMarkEnabled = negEnabled,
                                negativeMarkValue = if (negEnabled) negValue else 0f,
                                languageMode = languageMode,
                                shuffleQuestions = shuffleQuestions,
                                shuffleOptions = shuffleOptions,
                                instantPracticeMode = instantMode
                            )
                            val id = vm.createAndLaunchAttempt(updated)
                            onLaunchAttempt(id)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .height(52.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.PlayArrow, null)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (isStarting) "Starting..." else "Start Test (${current.questionIds.size} Questions)",
                        style = MaterialTheme.typography.titleMedium
                    )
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Test Info Card
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            current.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            buildString {
                                if (current.subject.isNotBlank()) append("${current.subject} • ")
                                append("${current.questionIds.size} Questions")
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                        )
                    }
                }
            }

            // Answer Reveal Mode
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Answer Reveal Mode", style = MaterialTheme.typography.titleMedium)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ModeOptionCard(
                                title = "Instant Practice",
                                subtitle = "See answer & explanation immediately",
                                icon = Icons.Rounded.Bolt,
                                selected = instantMode,
                                accent = EmeraldSuccess,
                                modifier = Modifier.weight(1f),
                                onClick = { instantMode = true }
                            )
                            ModeOptionCard(
                                title = "Exam Mode",
                                subtitle = "Answers shown after submit & timer",
                                icon = Icons.Rounded.School,
                                selected = !instantMode,
                                accent = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f),
                                onClick = { instantMode = false }
                            )
                        }
                    }
                }
            }

            // Timer
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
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
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.Timer, null, tint = MaterialTheme.colorScheme.primary)
                                Text("Timer", style = MaterialTheme.typography.titleMedium)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("No Timer", style = MaterialTheme.typography.bodySmall)
                                Switch(checked = unlimitedTimer, onCheckedChange = { unlimitedTimer = it })
                            }
                        }
                        if (!unlimitedTimer) {
                            Text(
                                "$durationMin minutes",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Slider(
                                value = durationMin.toFloat(),
                                onValueChange = { durationMin = it.toInt() },
                                valueRange = 5f..180f
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(10, 15, 30, 45, 60, 90).forEach { m ->
                                    FilterChip(
                                        selected = durationMin == m,
                                        onClick = { durationMin = m },
                                        label = { Text("${m}m") }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Negative Marking
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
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
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.RemoveCircleOutline, null, tint = AmberPyq)
                                Text("Negative Marking", style = MaterialTheme.typography.titleMedium)
                            }
                            Switch(checked = negEnabled, onCheckedChange = { negEnabled = it })
                        }
                        if (negEnabled) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                val presets = listOf(
                                    "0" to 0f,
                                    "0.25" to 0.25f,
                                    "1/3 (0.33)" to (1f / 3f),
                                    "0.50" to 0.5f
                                )
                                presets.forEach { (label, value) ->
                                    FilterChip(
                                        selected = abs(negValue - value) < 0.02f,
                                        onClick = {
                                            negValue = value
                                            if (value == 0f) negEnabled = false
                                        },
                                        label = { Text(label) }
                                    )
                                }
                            }
                            Text(
                                "Default RPSC / RSMSSB deduction: 1/3 mark per wrong answer.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Language Preference
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Translate, null, tint = MaterialTheme.colorScheme.tertiary)
                            Text("Language Display", style = MaterialTheme.typography.titleMedium)
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            LanguageMode.entries.forEach { lm ->
                                FilterChip(
                                    selected = languageMode == lm,
                                    onClick = { languageMode = lm },
                                    label = { Text(lm.label) }
                                )
                            }
                        }
                    }
                }
            }

            // Shuffle toggles
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Shuffle, null, tint = MaterialTheme.colorScheme.primary)
                            Text("Randomization", style = MaterialTheme.typography.titleMedium)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Shuffle Questions", style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = shuffleQuestions, onCheckedChange = { shuffleQuestions = it })
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Shuffle Options (A–D)", style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = shuffleOptions, onCheckedChange = { shuffleOptions = it })
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun ModeOptionCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) accent.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) accent else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, null, tint = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(22.dp))
            Text(
                title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = if (selected) accent else MaterialTheme.colorScheme.onSurface
            )
            Text(
                subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
