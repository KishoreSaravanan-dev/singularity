package com.example.singularity.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.singularity.ChatMessage
import com.example.singularity.MainViewModel
import com.example.singularity.features.worklog.WorkLogScreen
import com.example.singularity.ui.theme.GlassBackground
import com.example.singularity.ui.theme.GlassCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RunAnywhereDemoScreen(viewModel: MainViewModel = viewModel()) {
    var selectedTab by remember { mutableStateOf(0) }
    val tabs = listOf("Setup", "Work Log", "LLM", "STT", "TTS", "VAD")

    Scaffold(
        topBar = {
            Column {
                CenterAlignedTopAppBar(title = { Text("RunAnywhere Demo") })
                ScrollableTabRow(selectedTabIndex = selectedTab) {
                    tabs.forEachIndexed { index, title ->
                        Tab(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            text = { Text(title) }
                        )
                    }
                }
            }
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding)) {
            when (selectedTab) {
                0 -> SetupScreen(viewModel)
                1 -> WorkLogScreen()
                2 -> LLMScreen(viewModel)
                3 -> STTScreen(viewModel)
                4 -> TTSScreen(viewModel)
                5 -> VADScreen(viewModel)
            }
        }
    }
}

@Composable
fun SetupScreen(viewModel: MainViewModel) {
    val status by viewModel.setupStatus.collectAsState()
    val progress by viewModel.setupProgress.collectAsState()
    val isInProgress by viewModel.isSetupInProgress.collectAsState()
    val error by viewModel.setupError.collectAsState()

    GlassBackground(
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
        Text(
            text = "AI Model Setup",
            style = MaterialTheme.typography.headlineMedium
        )
        Spacer(modifier = Modifier.height(16.dp))
        
        // Status text
        Text(
            text = status,
            style = MaterialTheme.typography.bodyLarge,
            color = if (error != null) MaterialTheme.colorScheme.error else Color.Unspecified
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // Progress bar (only show during download)
        if (isInProgress && progress > 0f) {
            LinearProgressIndicator(
                progress = progress,
                modifier = Modifier
                    .fillMaxWidth(0.8f)
                    .height(8.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "${(progress * 100).toInt()}%",
                style = MaterialTheme.typography.bodySmall,
                color = Color.Gray
            )
        }
        
        Spacer(modifier = Modifier.height(24.dp))
        
        // Download button
        Button(
            onClick = { 
                if (error != null) {
                    viewModel.retrySetup()
                } else {
                    viewModel.setupModels()
                }
            },
            enabled = !isInProgress
        ) {
            if (isInProgress) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(if (error != null) "Retry Download" else "Download & Load Models")
        }
        
        Spacer(modifier = Modifier.height(8.dp))
        
        // Check status button
        if (!isInProgress) {
            OutlinedButton(onClick = { viewModel.checkModelStatus() }) {
                Text("Check Model Status")
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // Info text
        Text(
            text = "Note: LLM download is ~350MB\nRequires stable internet connection",
            style = MaterialTheme.typography.bodySmall,
            color = Color.Gray,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        
        // Error display
        if (error != null) {
            Spacer(modifier = Modifier.height(16.dp))
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.padding(horizontal = 16.dp)
            ) {
                Text(
                    text = "Error: $error",
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
        }
    }
}

@Composable
fun LLMScreen(viewModel: MainViewModel) {
    val chatHistory by viewModel.chatHistory.collectAsState()
    val chatInput by viewModel.chatInput.collectAsState()
    val isGenerating by viewModel.isGenerating.collectAsState()

    GlassBackground(
        modifier = Modifier.fillMaxSize()
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                reverseLayout = false
            ) {
                items(chatHistory) { message ->
                    ChatBubble(message)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                TextField(
                    value = chatInput,
                    onValueChange = { viewModel.onChatInputChange(it) },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("Ask something...") },
                    enabled = !isGenerating
                )
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = { viewModel.sendMessage() },
                    enabled = !isGenerating && chatInput.isNotBlank()
                ) {
                    Text(if (isGenerating) "..." else "Send")
                }
            }
        }
    }
}

@Composable
fun ChatBubble(message: ChatMessage) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        contentAlignment = if (message.isUser) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        GlassCard(
            modifier = Modifier
                .widthIn(max = 300.dp)
        ) {
            Text(
                text = message.text,
                modifier = Modifier.padding(8.dp),
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Composable
fun STTScreen(viewModel: MainViewModel) {
    val sttText by viewModel.sttText.collectAsState()
    val isRecording by viewModel.isRecording.collectAsState()

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = if (sttText.isEmpty()) "Press record and speak" else sttText,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(16.dp)
        )

        Button(
            onClick = {
                if (isRecording) viewModel.stopRecording() else viewModel.startRecording()
            }
        ) {
            Text(if (isRecording) "Stop Recording" else "Start Recording")
        }
    }
}

@Composable
fun TTSScreen(viewModel: MainViewModel) {
    val ttsInput by viewModel.ttsInput.collectAsState()

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        TextField(
            value = ttsInput,
            onValueChange = { viewModel.onTtsInputChange(it) },
            label = { Text("Text to speak") },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(16.dp))
        Button(onClick = { viewModel.speak() }) {
            Text("Speak")
        }
    }
}

@Composable
fun VADScreen(viewModel: MainViewModel) {
    val isSpeaking by viewModel.vadStatus.collectAsState()

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(100.dp)
                .background(
                    color = if (isSpeaking) Color.Green else Color.Gray,
                    shape = RoundedCornerShape(50)
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (isSpeaking) "Speaking" else "Silent",
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Button(onClick = { viewModel.startVad() }) {
            Text("Start VAD")
        }
    }
}
