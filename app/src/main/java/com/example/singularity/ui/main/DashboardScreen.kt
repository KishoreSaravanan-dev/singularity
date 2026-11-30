package com.example.singularity.ui.main

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.singularity.data.model.*
import com.example.singularity.services.AIService
import com.example.singularity.ui.theme.*
import com.example.singularity.viewmodel.SingularityViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SingularityMainScreen(viewModel: SingularityViewModel = viewModel()) {
    var selectedTab by remember { mutableStateOf(0) }
    val tabs = listOf("Dashboard", "Tasks", "Projects", "AI Assistant", "Settings")
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Singularity", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = GlassSurface,
                    titleContentColor = TextPrimary
                )
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = GlassSurface,
                contentColor = TextPrimary
            ) {
                tabs.forEachIndexed { index, tab ->
                    NavigationBarItem(
                        icon = {
                            Icon(
                                when (index) {
                                    0 -> Icons.Default.Dashboard
                                    1 -> Icons.Default.CheckCircle
                                    2 -> Icons.Default.Folder
                                    3 -> Icons.Default.Psychology
                                    else -> Icons.Default.Settings
                                },
                                contentDescription = tab
                            )
                        },
                        label = { Text(tab) },
                        selected = selectedTab == index,
                        onClick = { selectedTab = index }
                    )
                }
            }
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding)) {
            when (selectedTab) {
                0 -> DashboardScreen(viewModel)
                1 -> TasksScreen(viewModel)
                2 -> ProjectsScreen(viewModel)
                3 -> AIAssistantScreen(viewModel)
                4 -> SettingsScreen(viewModel)
            }
        }
    }
}

@Composable
fun DashboardScreen(viewModel: SingularityViewModel) {
    val todayStats by viewModel.todayStats.collectAsState()
    val tasks by viewModel.tasks.collectAsState()
    val projects by viewModel.projects.collectAsState()
    val dailySummary by viewModel.dailySummary.collectAsState()
    val isAIProcessing by viewModel.isAIProcessing.collectAsState()
    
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
                "Today's Overview",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
        }
        
        // Stats Cards
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatCard(
                    title = "Completed",
                    value = todayStats["tasks_completed"]?.toString() ?: "0",
                    icon = Icons.Default.CheckCircle,
                    color = StatusCompleted,
                    modifier = Modifier.weight(1f)
                )
                StatCard(
                    title = "In Progress",
                    value = todayStats["tasks_in_progress"]?.toString() ?: "0",
                    icon = Icons.Default.Schedule,
                    color = StatusPending,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatCard(
                    title = "Work Logs",
                    value = todayStats["work_logs"]?.toString() ?: "0",
                    icon = Icons.Default.Description,
                    color = AIAccent,
                    modifier = Modifier.weight(1f)
                )
                StatCard(
                    title = "Time (min)",
                    value = todayStats["total_minutes"]?.toString() ?: "0",
                    icon = Icons.Default.Timer,
                    color = StatusActive,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        
        // AI Daily Summary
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
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.Psychology,
                                contentDescription = null,
                                tint = AIAccent
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "AI Daily Summary",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        
                        Button(
                            onClick = { viewModel.generateDailySummary() },
                            enabled = !isAIProcessing && AIService.isModelReady()
                        ) {
                            if (isAIProcessing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Text("Generate")
                            }
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    if (dailySummary != null) {
                        Text(
                            dailySummary!!.summary,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    } else {
                        Text(
                            "Click 'Generate' to create an AI-powered summary of your day",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.7f)
                        )
                    }
                }
            }
        }
        
        // Quick Actions
        item {
            Text(
                "Quick Actions",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }
        
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickActionButton(
                    title = "New Task",
                    icon = Icons.Default.Add,
                    onClick = { /* Navigate to new task */ },
                    modifier = Modifier.weight(1f)
                )
                QuickActionButton(
                    title = "Log Work",
                    icon = Icons.Default.Edit,
                    onClick = { /* Navigate to work log */ },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        
        // Recent Tasks
        item {
            Text(
                "Recent Tasks",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }
        
        items(tasks.take(5)) { task ->
            TaskCard(task = task, onClick = { viewModel.selectTask(task) })
        }
        
        // Active Projects
        item {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                "Active Projects",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }
        
        items(projects.filter { it.status == ProjectStatus.ACTIVE }.take(3)) { project ->
            ProjectCard(project = project, onClick = { viewModel.selectProject(project) })
        }
        }
    }
}

@Composable
fun StatCard(
    title: String,
    value: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    GlassCard(
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(32.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                value,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = color
            )
            Text(
                title,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun QuickActionButton(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        modifier = modifier.height(60.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Icon(icon, contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text(title)
    }
}

@Composable
fun TaskCard(task: Task, onClick: () -> Unit) {
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Status indicator
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(
                        when (task.status) {
                            TaskStatus.TODO -> Color.Gray
                            TaskStatus.IN_PROGRESS -> StatusPending
                            TaskStatus.BLOCKED -> StatusBlocked
                            TaskStatus.COMPLETED -> StatusCompleted
                            TaskStatus.ARCHIVED -> Color.LightGray
                        }
                    )
            )
            
            Spacer(modifier = Modifier.width(12.dp))
            
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    task.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium
                )
                if (task.description.isNotEmpty()) {
                    Text(
                        task.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
            
            // Priority badge
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = when (task.priority) {
                    Priority.LOW -> Color.Gray
                    Priority.MEDIUM -> StatusPending
                    Priority.HIGH -> Color(0xFFFF9800)
                    Priority.URGENT -> StatusBlocked
                }
            ) {
                Text(
                    task.priority.name,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White
                )
            }
        }
    }
}

@Composable
fun ProjectCard(project: Project, onClick: () -> Unit) {
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    project.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = StatusActive.copy(alpha = 0.2f)
                ) {
                    Text(
                        project.status.name,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
            
            if (project.description.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    project.description,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 2
                )
            }
        }
    }
}
