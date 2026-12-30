package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.local.MemoryEntity
import com.example.data.model.AppSettings
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassCard
import com.example.ui.components.GradientActionButton
import com.example.ui.components.StatusPill
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldGlow

@Composable
fun MemoryScreen(
    settings: AppSettings,
    memories: List<MemoryEntity>,
    onBack: () -> Unit,
    onToggleMemoryEnabled: (Boolean) -> Unit,
    onSaveCustomInstructions: (String) -> Unit,
    onAddMemory: (String, String) -> Unit,
    onUpdateMemory: (MemoryEntity) -> Unit,
    onDeleteMemory: (MemoryEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var factInput by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Preference") }
    var instructionsDraft by remember(settings.customInstructions) { mutableStateOf(settings.customInstructions) }
    val categories = listOf("Preference", "Personal", "Work", "Instruction")

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Smart Memory", style = MaterialTheme.typography.headlineSmall)
                    Text("100% local & user-controlled context", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = settings.memoryEnabled, onCheckedChange = onToggleMemoryEnabled)
            }
        }

        // Custom Instructions
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Custom Instructions", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = instructionsDraft,
                    onValueChange = { instructionsDraft = it },
                    placeholder = { Text("e.g. Always reply concisely and give step-by-step code examples.") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 4
                )
                Spacer(Modifier.height(8.dp))
                Button(onClick = { onSaveCustomInstructions(instructionsDraft) }) {
                    Text("Save Instructions")
                }
            }
        }

        // Add New Memory
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Add Memory", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = factInput,
                    onValueChange = { factInput = it },
                    label = { Text("What should Vavasiya remember?") },
                    placeholder = { Text("e.g. I am learning Kotlin and Android Studio") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                GradientActionButton(
                    text = "Save Memory",
                    icon = Icons.Rounded.Add,
                    enabled = factInput.isNotBlank(),
                    onClick = {
                        onAddMemory(factInput, category)
                        factInput = ""
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        item {
            Text("Saved Memories (${memories.size})", style = MaterialTheme.typography.titleMedium)
        }

        if (memories.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Psychology,
                    title = "No memories saved yet",
                    message = "Add preferences or facts above so Vavasiya AI gives personalized replies."
                )
            }
        } else {
            items(memories, key = { it.id }) { mem ->
                GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 12) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        StatusPill(
                            label = mem.category,
                            accentColor = if (mem.isActive) EmeraldGlow else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.width(8.dp))
                        Spacer(Modifier.weight(1f))
                        Switch(
                            checked = mem.isActive,
                            onCheckedChange = { onUpdateMemory(mem.copy(isActive = it)) }
                        )
                        IconButton(onClick = { onDeleteMemory(mem) }) {
                            Icon(Icons.Rounded.DeleteOutline, "Delete memory", modifier = Modifier.size(18.dp))
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(mem.fact, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }
    }
}
