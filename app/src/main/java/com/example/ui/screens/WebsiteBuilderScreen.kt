package com.example.ui.screens

import android.annotation.SuppressLint
import android.webkit.WebView
import android.webkit.WebViewClient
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
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Preview
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.model.AiTaskState
import com.example.data.model.WebsiteTemplate
import com.example.ui.components.GlassCard
import com.example.ui.components.GradientActionButton
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.JetBrainsMonoFamily

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebsiteBuilderScreen(
    htmlCode: String,
    taskState: AiTaskState,
    onBack: () -> Unit,
    onGenerateWebsite: (String, String) -> Unit,
    onUpdateHtml: (String) -> Unit,
    onSaveWebsite: (String, String) -> Unit,
    onExportHtml: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTemplate by remember { mutableStateOf(WebsiteTemplate.PORTFOLIO) }
    var prompt by remember { mutableStateOf(WebsiteTemplate.PORTFOLIO.promptStarter) }
    var showCode by remember { mutableStateOf(false) }
    var showHostingDialog by remember { mutableStateOf(false) }
    var siteName by remember { mutableStateOf("my_website.html") }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") }
                Column(modifier = Modifier.weight(1f)) {
                    Text("AI Website Builder", style = MaterialTheme.typography.headlineSmall)
                    Text("Build & preview responsive HTML/CSS/JS live", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = { showHostingDialog = true }) {
                    Icon(Icons.Rounded.Info, "Hosting instructions")
                }
            }
        }

        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WebsiteTemplate.entries.forEach { tpl ->
                    FilterChip(
                        selected = selectedTemplate == tpl,
                        onClick = {
                            selectedTemplate = tpl
                            prompt = tpl.promptStarter
                        },
                        label = { Text(tpl.label) }
                    )
                }
            }
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = prompt,
                    onValueChange = { prompt = it },
                    label = { Text("Describe your website") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("website_prompt_input"),
                    maxLines = 4
                )
                Spacer(Modifier.height(10.dp))
                GradientActionButton(
                    text = if (taskState is AiTaskState.Loading || taskState is AiTaskState.Streaming) "Building..." else "Build Website",
                    icon = Icons.Rounded.Language,
                    enabled = prompt.isNotBlank() && taskState !is AiTaskState.Loading && taskState !is AiTaskState.Streaming,
                    onClick = { onGenerateWebsite(prompt, selectedTemplate.label) },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "website_build_btn"
                )
            }
        }

        if (taskState is AiTaskState.Loading || taskState is AiTaskState.Streaming) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = ElectricCyan)
                        Text("Generating responsive HTML, CSS & JS...")
                    }
                }
            }
        }

        if (taskState is AiTaskState.Error) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(taskState.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !showCode,
                        onClick = { showCode = false },
                        label = { Text("Preview") },
                        leadingIcon = { Icon(Icons.Rounded.Preview, null, modifier = Modifier.size(16.dp)) }
                    )
                    FilterChip(
                        selected = showCode,
                        onClick = { showCode = true },
                        label = { Text("Code") },
                        leadingIcon = { Icon(Icons.Rounded.Code, null, modifier = Modifier.size(16.dp)) }
                    )
                }
                Row {
                    IconButton(onClick = { onSaveWebsite(siteName, htmlCode) }) {
                        Icon(Icons.Rounded.Save, "Save HTML project")
                    }
                    IconButton(onClick = { onExportHtml(siteName, htmlCode) }) {
                        Icon(Icons.Rounded.Share, "Export HTML file")
                    }
                }
            }
        }

        item {
            if (!showCode) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(380.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color(0xFF0A0D1B))
                ) {
                    AndroidView(
                        factory = { ctx ->
                            WebView(ctx).apply {
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                settings.allowFileAccess = false
                                settings.allowContentAccess = false
                                webViewClient = WebViewClient()
                            }
                        },
                        update = { webView ->
                            webView.loadDataWithBaseURL(null, htmlCode, "text/html", "UTF-8", null)
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            } else {
                OutlinedTextField(
                    value = htmlCode,
                    onValueChange = onUpdateHtml,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(360.dp),
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily)
                )
            }
        }

        item {
            OutlinedTextField(
                value = siteName,
                onValueChange = { siteName = it },
                label = { Text("Export file name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    if (showHostingDialog) {
        AlertDialog(
            onDismissRequest = { showHostingDialog = false },
            title = { Text("Free Hosting & Deployment Guide") },
            text = {
                Text(
                    "1. Tap Export / Share to save your .html file.\n" +
                        "2. Upload it as index.html to GitHub Pages, Netlify Drop, or Vercel for free instant HTTPS hosting.\n" +
                        "3. You can also edit the live HTML/CSS/JS directly in the Code tab before sharing."
                )
            },
            confirmButton = {
                TextButton(onClick = { showHostingDialog = false }) { Text("Got it") }
            }
        )
    }
}
