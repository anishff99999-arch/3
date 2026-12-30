package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.local.DocumentNoteEntity
import com.example.data.model.AiTaskState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassCard
import com.example.ui.components.GradientActionButton
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberPulse
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.NovaRose
import kotlinx.coroutines.launch

@Composable
fun DocumentAiScreen(
    taskState: AiTaskState,
    savedNotes: List<DocumentNoteEntity>,
    onBack: () -> Unit,
    onReadTextUri: suspend (Uri) -> String,
    onAnalyze: (title: String, sourceType: String, prompt: String, textBody: String, imageUri: Uri?, pdfUri: Uri?) -> Unit,
    onCopyText: (String) -> Unit,
    onDeleteNote: (DocumentNoteEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    var mode by remember { mutableStateOf("Summarize") }
    var title by remember { mutableStateOf("") }
    var prompt by remember { mutableStateOf("Summarize the key points clearly.") }
    var textBody by remember { mutableStateOf("") }
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    var selectedPdfUri by remember { mutableStateOf<Uri?>(null) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedImageUri = uri
            selectedPdfUri = null
            if (title.isBlank()) title = "Image Analysis"
        }
    }

    val docPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val isPdf = uri.toString().lowercase().contains("pdf")
            if (isPdf) {
                selectedPdfUri = uri
                selectedImageUri = null
                if (title.isBlank()) title = "PDF Summary"
            } else {
                selectedPdfUri = null
                selectedImageUri = null
                scope.launch {
                    textBody = onReadTextUri(uri)
                    if (title.isBlank()) title = "Text Document"
                }
            }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Docs, PDF & Image AI", style = MaterialTheme.typography.headlineSmall)
                    Text("Zero-permission Photo Picker & PDF Reader", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val modes = listOf(
                    "Summarize" to "Summarize the key points clearly in bullet points.",
                    "Translate HI" to "Translate this accurately into simple natural Hindi.",
                    "Solve Math" to "Solve this math problem step-by-step and highlight the final answer.",
                    "Study Notes" to "Explain this simply like a teacher and create 5 quiz questions."
                )
                modes.forEach { (label, starter) ->
                    FilterChip(
                        selected = mode == label,
                        onClick = {
                            mode = label
                            prompt = starter
                        },
                        label = { Text(label) }
                    )
                }
            }
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Image, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Pick Image")
                    }
                    Button(
                        onClick = {
                            docPicker.launch(arrayOf("application/pdf", "text/*"))
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.PictureAsPdf, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Pick PDF/TXT")
                    }
                }

                if (selectedImageUri != null) {
                    Spacer(Modifier.height(8.dp))
                    StatusPill("Photo attached (ready for Vision AI)", accentColor = NovaRose, icon = Icons.Rounded.Image)
                }
                if (selectedPdfUri != null) {
                    Spacer(Modifier.height(8.dp))
                    StatusPill("PDF attached (first 3 pages rendered)", accentColor = AmberPulse, icon = Icons.Rounded.PictureAsPdf)
                }

                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = prompt,
                    onValueChange = { prompt = it },
                    label = { Text("Instruction / Question") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 3
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = textBody,
                    onValueChange = { textBody = it },
                    label = { Text("Or paste text / math problem here") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                )
                Spacer(Modifier.height(10.dp))
                GradientActionButton(
                    text = if (taskState is AiTaskState.Loading) "Analyzing..." else "Analyze with AI",
                    icon = Icons.Rounded.AutoAwesome,
                    enabled = (textBody.isNotBlank() || selectedImageUri != null || selectedPdfUri != null) && taskState !is AiTaskState.Loading,
                    onClick = {
                        val srcType = when {
                            selectedPdfUri != null -> "PDF"
                            selectedImageUri != null -> "Image"
                            mode == "Solve Math" -> "Math"
                            else -> "Text"
                        }
                        onAnalyze(title, srcType, prompt, textBody, selectedImageUri, selectedPdfUri)
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        when (taskState) {
            is AiTaskState.Loading -> item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = ElectricCyan)
                        Text("Processing document/image...")
                    }
                }
            }

            is AiTaskState.Streaming -> item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(taskState.text, style = MaterialTheme.typography.bodyMedium)
                }
            }

            is AiTaskState.Success -> item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        StatusPill("Saved to Library", accentColor = ElectricCyan)
                        IconButton(onClick = { onCopyText(taskState.text) }) {
                            Icon(Icons.Rounded.ContentCopy, "Copy analysis")
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(taskState.text, style = MaterialTheme.typography.bodyMedium)
                }
            }

            is AiTaskState.Error -> item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(taskState.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                }
            }

            AiTaskState.Idle -> Unit
        }

        item {
            Spacer(Modifier.height(4.dp))
            Text("Saved Analyses (${savedNotes.size})", style = MaterialTheme.typography.titleMedium)
        }

        if (savedNotes.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Description,
                    title = "No document analyses yet",
                    message = "Upload a PDF, pick an image, or paste a math problem above."
                )
            }
        } else {
            items(savedNotes, key = { it.id }) { note ->
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        StatusPill(note.sourceType, accentColor = AmberPulse)
                        Spacer(Modifier.width(8.dp))
                        Text(note.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        IconButton(onClick = { onCopyText(note.analysis) }) {
                            Icon(Icons.Rounded.ContentCopy, "Copy", modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { onDeleteNote(note) }) {
                            Icon(Icons.Rounded.DeleteOutline, "Delete", modifier = Modifier.size(18.dp))
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(note.analysis.take(260) + if (note.analysis.length > 260) "..." else "", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
