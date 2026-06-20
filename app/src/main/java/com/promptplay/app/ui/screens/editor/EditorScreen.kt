package com.promptplay.app.ui.screens.editor

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(
    sessionId: String,
    fileName: String?,
    onNavigateBack: () -> Unit,
    onNavigateToAssets: (String) -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: EditorViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val hapticFeedback = LocalHapticFeedback.current

    if (uiState.showFindReplaceDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.toggleFindReplaceDialog() },
            title = { Text("Find and Replace") },
            text = {
                Column {
                    OutlinedTextField(
                        value = uiState.findText,
                        onValueChange = { viewModel.onFindTextChanged(it) },
                        label = { Text("Find") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = uiState.replaceText,
                        onValueChange = { viewModel.onReplaceTextChanged(it) },
                        label = { Text("Replace") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { viewModel.performReplaceAll() }) {
                    Text("Replace All")
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.toggleFindReplaceDialog() }) {
                    Text("Cancel")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(fileName ?: "main.js") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.undo() }) {
                        Text("<", style = TextStyle(fontFamily = FontFamily.Monospace))
                    }
                    IconButton(onClick = { viewModel.redo() }) {
                        Text(">", style = TextStyle(fontFamily = FontFamily.Monospace))
                    }
                    IconButton(onClick = { viewModel.toggleFindReplaceDialog() }) {
                        Icon(Icons.Default.Search, contentDescription = "Find/Replace")
                    }
                    AnimatedVisibility(visible = uiState.runtimeErrorLine != null) {
                        IconButton(onClick = { viewModel.askAiToFix() }) {
                            Icon(Icons.Default.Build, contentDescription = "Fix", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                    IconButton(onClick = { viewModel.saveCode() }) {
                        Icon(Icons.Default.Check, contentDescription = "Save")
                    }
                    IconButton(onClick = { 
                        hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                        viewModel.runCode() 
                    }) {
                        Icon(Icons.Default.PlayArrow, contentDescription = "Run")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Basic Editor with Line Numbers
            Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                // Line numbers
                Column(
                    modifier = Modifier
                        .width(40.dp)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(vertical = 8.dp),
                    horizontalAlignment = androidx.compose.ui.Alignment.End
                ) {
                    val lineCount = uiState.code.count { it == '\n' } + 1
                    for (i in 1..lineCount) {
                        val isErrorLine = uiState.runtimeErrorLine == i
                        Text(
                            text = i.toString(),
                            style = TextStyle(
                                fontFamily = FontFamily.Monospace,
                                color = if (isErrorLine) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                            ),
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .background(if (isErrorLine) MaterialTheme.colorScheme.errorContainer else Color.Transparent)
                                .fillMaxWidth(),
                            textAlign = androidx.compose.ui.text.style.TextAlign.End
                        )
                    }
                }

                // Editor
                BasicTextField(
                    value = uiState.code,
                    onValueChange = { viewModel.onCodeChanged(it) },
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(8.dp),
                    textStyle = TextStyle(
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    visualTransformation = JsSyntaxHighlighter(uiState.runtimeErrorLine)
                )
            }

            // Error Console
            if (uiState.errors.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .background(MaterialTheme.colorScheme.errorContainer)
                        .padding(8.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text("Console", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onErrorContainer)
                    uiState.errors.forEach { error ->
                        Text(error, style = TextStyle(fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.error))
                    }
                }
            }
        }
    }
}

class JsSyntaxHighlighter(private val errorLine: Int? = null) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val keywords = listOf("function", "var", "let", "const", "if", "else", "return", "for", "while")
        val keywordPattern = "\\b(${keywords.joinToString("|")})\\b".toRegex()
        val stringPattern = "\".*?\"|'.*?'".toRegex()
        val commentPattern = "//.*|/\\*[\\s\\S]*?\\*/".toRegex()
        val numberPattern = "\\b\\d+(\\.\\d+)?\\b".toRegex()

        val annotatedString = buildAnnotatedString {
            append(text.text)
            
            // Error line highlighting
            if (errorLine != null) {
                var currentLine = 1
                var lineStart = 0
                for (i in 0..text.text.length) {
                    val isNewline = i == text.text.length || text.text[i] == '\n'
                    if (isNewline) {
                        if (currentLine == errorLine) {
                            addStyle(SpanStyle(background = Color(0x33FF0000)), lineStart, i)
                        }
                        currentLine++
                        lineStart = i + 1
                    }
                }
            }

            // Keywords
            keywordPattern.findAll(text.text).forEach { result ->
                addStyle(SpanStyle(color = Color(0xFFC678DD)), result.range.first, result.range.last + 1)
            }
            
            // Strings
            stringPattern.findAll(text.text).forEach { result ->
                addStyle(SpanStyle(color = Color(0xFF98C379)), result.range.first, result.range.last + 1)
            }
            
            // Comments
            commentPattern.findAll(text.text).forEach { result ->
                addStyle(SpanStyle(color = Color(0xFF5C6370)), result.range.first, result.range.last + 1)
            }
            
            // Numbers
            numberPattern.findAll(text.text).forEach { result ->
                addStyle(SpanStyle(color = Color(0xFFD19A66)), result.range.first, result.range.last + 1)
            }
        }
        
        return TransformedText(annotatedString, OffsetMapping.Identity)
    }
}
