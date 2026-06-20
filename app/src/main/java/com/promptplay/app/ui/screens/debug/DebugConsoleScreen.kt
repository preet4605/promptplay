package com.promptplay.app.ui.screens.debug

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.promptplay.app.util.DebugEvent
import com.promptplay.app.util.DebugLogger
import java.text.SimpleDateFormat
import java.util.*

import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import com.promptplay.app.util.FileLogger
import android.content.Intent
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.Switch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DebugConsoleScreen() {
    val context = LocalContext.current
    val events by produceState<List<DebugEvent>>(initialValue = emptyList()) {
        val list = mutableListOf<DebugEvent>()
        list.addAll(DebugLogger.events.replayCache)
        value = list.toList().reversed()
        DebugLogger.events.collect {
            if (!list.contains(it)) {
                list.add(it)
                value = list.toList().reversed()
            }
        }
    }
    
    var filterType by remember { mutableStateOf<String?>("All") }
    var fileLoggingEnabled by remember { mutableStateOf(FileLogger.isEnabled) }

    val filteredEvents = remember(events, filterType) {
        if (filterType == "All") events else events.filter { it.javaClass.simpleName == filterType }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Debug Console") },
            actions = {
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Text("File Log")
                    Switch(
                        checked = fileLoggingEnabled,
                        onCheckedChange = { 
                            fileLoggingEnabled = it
                            FileLogger.isEnabled = it
                        }
                    )
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = {
                        val file = FileLogger.getCurrentLogFile()
                        if (file != null && file.exists()) {
                            val logText = file.readText()
                            val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                            val clip = android.content.ClipData.newPlainText("App Log", logText)
                            clipboard.setPrimaryClip(clip)

                            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_STREAM, uri)
                                putExtra(Intent.EXTRA_SUBJECT, "PromptPlay Bug Report")
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Report Issue"))
                        }
                    }) {
                        Text("Report this")
                    }
                }
            }
        )
        
        val filters = remember { listOf("All", "LlmCall", "ProviderSwitch", "AssetDownload", "ScriptError", "RuntimeEvent") }
        val selectedIndex = remember(filterType) { filters.indexOf(filterType).coerceAtLeast(0) }
        ScrollableTabRow(selectedTabIndex = selectedIndex) {
            filters.forEachIndexed { index, filter ->
                Tab(
                    selected = filterType == filter,
                    onClick = { filterType = filter },
                    text = { Text(filter) }
                )
            }
        }
        
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(filteredEvents) { event ->
                EventItem(event)
            }
        }
    }
}

@Composable
fun EventItem(event: DebugEvent) {
    val color = when (event) {
        is DebugEvent.ScriptError -> Color(0xFFFF5252)
        is DebugEvent.AssetDownload -> if (event.success) Color(0xFF4CAF50) else Color(0xFFFF5252)
        is DebugEvent.LlmCall -> Color(0xFF2196F3)
        is DebugEvent.ProviderSwitch -> Color(0xFFFF9800)
        is DebugEvent.RuntimeEvent -> Color.Gray
    }
    
    val format = remember { SimpleDateFormat("HH:mm:ss.SSS", Locale.getDefault()) }
    val timeStr = format.format(Date(event.timestamp))

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.1f))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(text = "[$timeStr] ${event.javaClass.simpleName}", style = MaterialTheme.typography.labelSmall, color = color)
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = event.message, style = MaterialTheme.typography.bodyMedium)
            
            when (event) {
                is DebugEvent.ScriptError -> event.throwable?.let {
                    Text(text = it.stackTraceToString(), style = MaterialTheme.typography.bodySmall, color = color)
                }
                is DebugEvent.LlmCall -> event.details?.let {
                    Text(text = it, style = MaterialTheme.typography.bodySmall)
                }
                else -> {}
            }
        }
    }
}
