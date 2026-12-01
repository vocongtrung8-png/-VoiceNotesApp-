package com.voicenotes.app.ui

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.MediaStore
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.voicenotes.app.R
import com.voicenotes.app.data.Recording
import com.voicenotes.app.util.AudioFileProcessor
import kotlinx.coroutines.launch

@Composable
fun MainScreen(
    viewModel: MainViewModel = viewModel(),
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() }
) {
    val recordings by viewModel.recordings.observeAsState(initial = emptyList())
    val recordingState by viewModel.recordingState.observeAsState(initial = MainViewModel.RecordingState.Idle)
    val partialText by viewModel.partialText.observeAsState(initial = "")
    val errorMessage by viewModel.errorMessage.observeAsState(initial = null)
    val fileTranscriptionState by viewModel.fileTranscriptionState.observeAsState(initial = MainViewModel.FileTranscriptionState.Idle)
    val showSettings by remember { mutableStateOf(false) }
    val showDeleteConfirm by remember { mutableStateOf<Recording?>(null) }
    val showFilePicker by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    // File picker launcher
    val pickAudioFile = rememberLauncherForActivityResult(ActivityResultContracts.PickContent()) { uri: Uri? ->
        uri?.let { viewModel.transcribeAudioFile(it) }
    }

    // Handle file picker dialog
    LaunchedEffect(showFilePicker) {
        if (showFilePicker) {
            pickAudioFile.launch(arrayOf("audio/*"))
            showFilePicker = false
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name), fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                actions = {
                    IconButton(onClick = { showSettings = true }) {
                        Icon(Icons.Default.Settings, contentDescription = stringResource(R.string.settings))
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            Box(modifier = Modifier.padding(16.dp)) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.End,
                    horizontalAlignment = Alignment.End
                ) {
                    // File upload FAB
                    FloatingActionButton(
                        onClick = { showFilePicker = true },
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(bottom = 12.dp)
                    ) {
                        Icon(Icons.Default.FileUpload, contentDescription = "导入音频文件")
                    }

                    // Main recording FAB
                    when (recordingState) {
                        is MainViewModel.RecordingState.Idle -> {
                            ExtendedFloatingActionButton(
                                onClick = { viewModel.toggleRecording() },
                                icon = { Icon(Icons.Default.Mic, contentDescription = stringResource(R.string.start_recording)) },
                                text = { Text(stringResource(R.string.start_recording)) },
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                        is MainViewModel.RecordingState.Recording -> {
                            ExtendedFloatingActionButton(
                                onClick = { viewModel.toggleRecording() },
                                icon = { Icon(Icons.Default.Stop, contentDescription = stringResource(R.string.stop_recording)) },
                                text = { Text(stringResource(R.string.stop_recording)) },
                                containerColor = Color.Red,
                                contentColor = Color.White
                            )
                        }
                        is MainViewModel.RecordingState.Processing -> {
                            ExtendedFloatingActionButton(
                                onClick = {},
                                icon = { CircularProgressIndicator(color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp) },
                                text = { Text(stringResource(R.string.processing)) },
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                enabled = false
                            )
                        }
                    }
                }
            }
        },
        floatingActionButtonPosition = androidx.compose.material3.FabPosition.End
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Recording indicator
                when (recordingState) {
                    is MainViewModel.RecordingState.Recording -> RecordingIndicator(partialText)
                    is MainViewModel.RecordingState.Processing -> ProcessingIndicator()
                    else -> androidx.compose.runtime.ComposableSingletons$MainScreenKt.getLambda-1$app_voicenotes_app$1()
                }

                // File transcription indicator
                when (fileTranscriptionState) {
                    is MainViewModel.FileTranscriptionState.Processing -> FileTranscriptionIndicator(fileTranscriptionState)
                    is MainViewModel.FileTranscriptionState.Completed -> {
                        // Show success briefly then clear
                        LaunchedEffect(key1 = fileTranscriptionState) {
                            androidx.compose.material3.SnackbarHostState().showSnackbar("文件转写完成")
                        }
                    }
                    is MainViewModel.FileTranscriptionState.Error -> {
                        // Error handled in errorMessage
                    }
                    else -> androidx.compose.runtime.ComposableSingletons$MainScreenKt.getLambda-2$app_voicenotes_app$1()
                }

                // Error message
                errorMessage?.let { msg ->
                    Surface(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = msg,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }

                // Recordings list
                if (recordings.isEmpty()) {
                    androidx.compose.foundation.layout.Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.Center,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.no_recordings),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 16.sp,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "点击麦克风图标开始录音，或点击上传图标导入音频文件",
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(recordings) { recording ->
                            RecordingCard(
                                recording = recording,
                                onClick = { viewModel.updateRecording(recording) },
                                onDelete = { showDeleteConfirm = recording },
                                onCopy = { copyToClipboard(recording) },
                                onShare = { shareRecording(recording) }
                            )
                        }
                    }
                }
            }

            // Settings Dialog
            if (showSettings) {
                SettingsDialog(onDismiss = { showSettings = false }, viewModel = viewModel)
            }

            // Delete Confirm Dialog
            showDeleteConfirm?.let { recording ->
                DeleteConfirmDialog(
                    recording = recording,
                    onConfirm = {
                        viewModel.deleteRecording(recording)
                        showDeleteConfirm = null
                    },
                    onDismiss = { showDeleteConfirm = null }
                )
            }
        }
    }
}

@Composable
fun RecordingIndicator(partialText: String) {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        color = Color.Red.copy(alpha = 0.1f),
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.ui.graphics.BorderStroke(2.dp, Color.Red)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.animation.graphics.vector.AnimatedVisibility(
                        visible = true,
                        enter = androidx.compose.animation.core.expandHorizontally(),
                        exit = androidx.compose.animation.core.shrinkHorizontally()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Mic,
                            contentDescription = "Recording",
                            tint = Color.Red,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Text(
                        text = "正在录音…",
                        color = Color.Red,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
                RecordingPulse()
            }
            if (partialText.isNotBlank()) {
                Text(
                    text = partialText,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(top = 8.dp).fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun RecordingPulse() {
    var scale by remember { mutableStateOf(1f) }
    androidx.compose.animation.animateFloatAsState(
        targetValue = if (scale == 1f) 1.3f else 1f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = androidx.compose.animation.core.tween(800, delayMillis = 0, easing = androidx.compose.animation.core.LinearEasing),
            repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
        )
    ).value.also { scale = it }

    androidx.compose.foundation.Box(
        modifier = Modifier
            .size(12.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .background(Color.Red, RoundedCornerShape(6.dp))
    )
}

@Composable
fun ProcessingIndicator() {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CircularProgressIndicator(
                color = MaterialTheme.colorScheme.primary,
                strokeWidth = 3.dp,
                modifier = Modifier.size(24.dp)
            )
            Text(
                text = "正在提炼重点…",
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(start = 12.dp)
            )
        }
    }
}

@Composable
fun FileTranscriptionIndicator(state: MainViewModel.FileTranscriptionState) {
    val fileName = when (state) {
        is MainViewModel.FileTranscriptionState.Processing -> state.fileName
        else -> ""
    }
    Surface(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.2f),
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.ui.graphics.BorderStroke(1.dp, MaterialTheme.colorScheme.secondary)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CircularProgressIndicator(
                color = MaterialTheme.colorScheme.secondary,
                strokeWidth = 3.dp,
                modifier = Modifier.size(24.dp)
            )
            Column(modifier = Modifier.padding(start = 12.dp).fillMaxWidth()) {
                Text(
                    text = "正在转写音频文件…",
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    fontWeight = FontWeight.Medium
                )
                if (fileName.isNotBlank()) {
                    Text(
                        text = fileName,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.7f),
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun RecordingCard(
    recording: Recording,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit
) {
    val showExpanded = remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        onClick = { showExpanded.value = !showExpanded.value },
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = formatTimestamp(recording.createdAt),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(onClick = onCopy) {
                        Icon(Icons.Default.ContentCopy, contentDescription = "复制", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = onShare) {
                        Icon(Icons.Default.Share, contentDescription = "分享", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Default.Delete, contentDescription = "删除", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }

            // Original text preview
            Text(
                text = if (recording.originalText.isBlank()) "(无识别文本)" else recording.originalText,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 14.sp,
                maxLines = if (showExpanded.value) Int.MAX_VALUE else 3,
                overflow = if (showExpanded.value) androidx.compose.ui.text.TextOverflow.Visible else androidx.compose.ui.text.TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 8.dp)
            )

            // Key points
            if (recording.keyPoints.isNotBlank()) {
                Divider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(vertical = 8.dp))
                Text(
                    text = "重点提炼",
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
                Text(
                    text = recording.keyPoints,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 13.sp,
                    maxLines = if (showExpanded.value) Int.MAX_VALUE else 5,
                    overflow = if (showExpanded.value) androidx.compose.ui.text.TextOverflow.Visible else androidx.compose.ui.text.TextOverflow.Ellipsis
                )
            }

            // Duration
            Text(
                text = "时长: ${formatDuration(recording.durationMs)}",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.sp,
                modifier = Modifier.padding(top = 8.dp).fillMaxWidth()
            )
        }
    }
}

@Composable
fun SettingsDialog(onDismiss: () -> Unit, viewModel: MainViewModel) {
    var prompt by remember { mutableStateOf(viewModel.getSummarizePrompt()) }
    var autoSummarize by remember { mutableStateOf(viewModel.getAutoSummarize()) }
    var language by remember { mutableStateOf(viewModel.getLanguage()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("设置", fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.padding(16.dp).fillMaxWidth()) {
                androidx.compose.material3.TextField(
                    value = prompt,
                    onValueChange = { prompt = it },
                    label = { Text("提炼提示词") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                    maxLines = 5,
                    singleLine = false
                )
                androidx.compose.material3.Switch(
                    checked = autoSummarize,
                    onCheckedChange = { autoSummarize = it },
                    modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                    colors = androidx.compose.material3.SwitchDefaults.colors(
                        checkedThumbColor = MaterialTheme.colorScheme.primary,
                        checkedTrackColor = MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Text("自动提炼重点", modifier = Modifier.padding(start = 8.dp))
                }
                androidx.compose.material3.TextField(
                    value = language,
                    onValueChange = { language = it },
                    label = { Text("识别语言 (如: zh-CN, en-US)") },
                    modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                val prefs = viewModel.application.applicationContext.getSharedPreferences("voicenotes_prefs", Context.MODE_PRIVATE)
                prefs.edit().putString("summarize_prompt", prompt).putBoolean("auto_summarize", autoSummarize).putString("language", language).apply()
                onDismiss()
            }) {
                Text("保存")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消")
            }
        }
    )
}

@Composable
fun DeleteConfirmDialog(
    recording: Recording,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("确认删除") },
        text = { Text("确定删除这条记录吗？\n${recording.originalText.take(50)}…") },
        confirmButton = {
            Button(onClick = onConfirm, colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)) {
                Text("删除", color = MaterialTheme.colorScheme.onError)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消")
            }
        }
    )
}

private fun copyToClipboard(recording: Recording) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val clipboardManager = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val clipText = if (recording.keyPoints.isNotBlank()) {
        "【原文】\n${recording.originalText}\n\n【重点】\n${recording.keyPoints}"
    } else {
        recording.originalText
    }
    clipboardManager.primaryClip = ClipData.newPlainText("VoiceNotes", clipText)
    snackbarHostState.showSnackbar("已复制到剪贴板")
}

private fun shareRecording(recording: Recording) {
    val text = "【VoiceNotes 录音】\n\n原文：\n${recording.originalText}\n\n重点：\n${recording.keyPoints}"
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    val context = androidx.compose.ui.platform.LocalContext.current
    context.startActivity(Intent.createChooser(intent, "分享到"))
}

private fun formatTimestamp(timestamp: Long): String {
    return java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.getDefault()).format(java.util.Date(timestamp))
}

private fun formatDuration(ms: Long): String {
    val seconds = (ms / 1000) % 60
    val minutes = (ms / 60000) % 60
    val hours = ms / 3600000
    return if (hours > 0) String.format("%d:%02d:%02d", hours, minutes, seconds)
    else String.format("%02d:%02d", minutes, seconds)
}