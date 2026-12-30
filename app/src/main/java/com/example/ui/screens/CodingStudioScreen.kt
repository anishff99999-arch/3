package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.AiTaskState
import com.example.data.model.CodeLanguage
import com.example.ui.components.GlassCard
import com.example.ui.components.GradientActionButton
import com.example.ui.components.StatusPill
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonViolet

@Composable
fun CodingStudioScreen(
    generatedCode: String,
    taskState: AiTaskState,
    onBack: () -> Unit,
    onRunTask: (CodeLanguage, String, String) -> Unit,
    onSaveFile: (String, String, String) -> Unit,
    onCopyCode: (String) -> Unit,
    onShareFile: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedLang by remember { mutableStateOf(CodeLanguage.KOTLIN) }
    var selectedAction by remember { mutableStateOf("Generate") }
    var promptText by remember { mutableStateOf("") }
    var fileName by remember { mutableStateOf("solution") }
    val actions = listOf("Generate", "Debug", "Explain", "Fix")
    val previewGrid = if (LocalInspectionMode.current) painterResource(R.drawable.img_studio_grid) else null

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") }
                Column(modifier = Modifier.weight(1f)) {
                    Text("AI Coding Studio", style = MaterialTheme.typography.headlineSmall)
                    Text("Generate, debug, explain & export code", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
                    .clip(RoundedCornerShape(22.dp))
            ) {
                AsyncImage(
                    model = R.drawable.img_studio_grid,
                    contentDescription = "Coding studio backdrop",
                    placeholder = previewGrid,
                    error = previewGrid,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.horizontalGradient(listOf(Color(0xDA070812), Color(0x55080B18))))
                        .padding(16.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.Code, null, tint = ElectricCyan, modifier = Modifier.size(30.dp))
                        Column {
                            Text("${selectedLang.label} • $selectedAction Mode", style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Text("Streaming real AI code output", style = MaterialTheme.typography.bodySmall, color = Color(0xFFD5DCF8))
                        }
                    }
                }
            }
        }

        item {
            Text("Language", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CodeLanguage.entries.forEach { lang ->
                    FilterChip(
                        selected = selectedLang == lang,
                        onClick = { selectedLang = lang },
                        label = { Text(lang.label) }
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text("Action", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                actions.forEach { act ->
                    FilterChip(
                        selected = selectedAction == act,
                        onClick = { selectedAction = act },
                        label = { Text(act) }
                    )
                }
            }
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = promptText,
                    onValueChange = { promptText = it },
                    label = { Text("Describe what to build or paste code") },
                    placeholder = { Text("e.g. Create a Compose login screen with validation") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp)
                        .testTag("coding_prompt_input")
                )
                Spacer(Modifier.height(10.dp))
                GradientActionButton(
                    text = if (taskState is AiTaskState.Loading) "Running..." else "$selectedAction ${selectedLang.label}",
                    icon = Icons.Rounded.Code,
                    enabled = promptText.isNotBlank() && taskState !is AiTaskState.Loading,
                    onClick = { onRunTask(selectedLang, selectedAction, promptText) },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "coding_run_btn"
                )
            }
        }

        if (taskState is AiTaskState.Error) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(taskState.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        if (generatedCode.isNotBlank() || taskState is AiTaskState.Loading) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        StatusPill(
                            label = if (taskState is AiTaskState.Loading) "Generating..." else "${selectedLang.label} Output",
                            accentColor = ElectricCyan
                        )
                        Row {
                            IconButton(onClick = { onCopyCode(generatedCode) }) {
                                Icon(Icons.Rounded.ContentCopy, "Copy code")
                            }
                            IconButton(onClick = { onShareFile("$fileName.${selectedLang.extension}", generatedCode) }) {
                                Icon(Icons.Rounded.Share, "Share file")
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    if (taskState is AiTaskState.Loading && generatedCode.isBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Text("Writing code...")
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFF0A0D1B))
                                .horizontalScroll(rememberScrollState())
                                .padding(12.dp)
                        ) {
                            Text(
                                text = generatedCode,
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFD8E4FF)
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = fileName,
                            onValueChange = { fileName = it },
                            label = { Text("File name") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        GradientActionButton(
                            text = "Save",
                            icon = Icons.Rounded.Save,
                            enabled = generatedCode.isNotBlank(),
                            onClick = {
                                onSaveFile(
                                    "$fileName.${selectedLang.extension}",
                                    selectedLang.label,
                                    generatedCode
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}
