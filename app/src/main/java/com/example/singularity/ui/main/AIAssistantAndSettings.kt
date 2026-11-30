package com.example.singularity.ui.main

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.singularity.services.AIService
import com.example.singularity.MainViewModel
import com.example.singularity.viewmodel.SingularityViewModel
import com.example.singularity.ui.theme.GlassCard
import com.example.singularity.ui.theme.GlassAICard
import com.example.singularity.ui.theme.GlassBackground
import kotlinx.coroutines.launch

@Composable
fun AIAssistantScreen(viewModel: SingularityViewModel) {
    val isAIProcessing by viewModel.isAIProcessing.collectAsState()
    val aiResponse by viewModel.aiResponse.collectAsState()
    var inputText by remember { mutableStateOf("") }
    val coroutineScope = rememberCoroutineScope()
    
    GlassBackground(
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
        // Header
        Text(
            "AI Assistant",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // Quick Actions
        Text(
            "Quick Actions",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        
        Spacer(modifier = Modifier.height(12.dp))
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ActionButton(
                title = "Daily Summary",
                icon = Icons.Default.Summarize,
                onClick = { viewModel.generateDailySummary() },
                enabled = !isAIProcessing,
                modifier = Modifier.weight(1f)
            )
            
            ActionButton(
                title = "Optimize Tasks",
                icon = Icons.Default.TrendingUp,
                onClick = { viewModel.optimizeTaskPriorities() },
                enabled = !isAIProcessing,
                modifier = Modifier.weight(1f)
            )
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // Chat Interface
        Text(
            "Chat with AI",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        
        Spacer(modifier = Modifier.height(12.dp))
        
        // Response Display
        GlassAICard(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            Box(modifier = Modifier.padding(16.dp)) {
                if (isAIProcessing) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator()
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("AI is thinking...")
                    }
                } else if (aiResponse.isNotEmpty()) {
                    LazyColumn {
                        item {
                            Text(
                                aiResponse,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                } else {
                    Text(
                        "Ask me anything about your tasks, projects, or productivity!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        
        Spacer(modifier = Modifier.height(12.dp))
        
        // Input
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Ask AI a question...") },
                enabled = !isAIProcessing && AIService.isModelReady()
            )
            
            Button(
                onClick = {
                    if (inputText.isNotBlank()) {
                        val query = inputText
                        inputText = ""
                        viewModel.clearAIResponse()
                        // Use the AI service directly for chat
                        coroutineScope.launch {
                            AIService.runInference(query).onSuccess { response ->
                                // Response will be handled by viewModel
                            }
                        }
                    }
                },
                enabled = !isAIProcessing && inputText.isNotBlank() && AIService.isModelReady()
            ) {
                Icon(Icons.Default.Send, contentDescription = "Send")
            }
        }
        
        if (!AIService.isModelReady()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                "⚠️ AI Model not ready. Go to Settings to download.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }
        }
    }
}

@Composable
fun ActionButton(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(56.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = null)
            Spacer(modifier = Modifier.height(4.dp))
            Text(title, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
fun SettingsScreen(viewModel: SingularityViewModel) {
    val mainViewModel: MainViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
    val setupStatus by mainViewModel.setupStatus.collectAsState()
    val setupProgress by mainViewModel.setupProgress.collectAsState()
    val isSetupInProgress by mainViewModel.isSetupInProgress.collectAsState()
    val setupError by mainViewModel.setupError.collectAsState()
    
    GlassBackground(
        modifier = Modifier.fillMaxSize()
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
        // Header
        item {
            Text(
                "Settings",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
        }
        
        // AI Model Setup Section
        item {
            GlassAICard(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "AI Model",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                if (AIService.isModelReady()) "✓ Ready" else "Not Downloaded",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        
                        Icon(
                            if (AIService.isModelReady()) Icons.Default.CheckCircle else Icons.Default.CloudDownload,
                            contentDescription = null,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    Text(
                        setupStatus,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    
                    if (isSetupInProgress && setupProgress > 0f) {
                        Spacer(modifier = Modifier.height(12.dp))
                        LinearProgressIndicator(
                            progress = setupProgress,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            "${(setupProgress * 100).toInt()}%",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    Button(
                        onClick = {
                            if (setupError != null) {
                                mainViewModel.retrySetup()
                            } else if (!AIService.isModelReady()) {
                                mainViewModel.setupModels()
                            }
                        },
                        enabled = !isSetupInProgress,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (isSetupInProgress) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(
                            when {
                                setupError != null -> "Retry Download"
                                AIService.isModelReady() -> "Model Ready"
                                else -> "Download AI Model (350MB)"
                            }
                        )
                    }
                    
                    if (setupError != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "Error: $setupError",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                        
                        // Force Reset button on error
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = {
                                AIService.forceReset()
                                mainViewModel.checkModelStatus()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Force Reset & Try Again")
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "Note: Requires stable internet connection and 450MB free space",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        
        // About Section
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "About Singularity",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "Version: 1.0.0",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        "AI-powered task and project management",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        
        // Debug Info
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "Debug Information",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        AIService.getDebugInfo(),
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                    )
                    
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    OutlinedButton(
                        onClick = { mainViewModel.checkModelStatus() },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Refresh Status")
                    }
                }
            }
        }
        }
    }
}
