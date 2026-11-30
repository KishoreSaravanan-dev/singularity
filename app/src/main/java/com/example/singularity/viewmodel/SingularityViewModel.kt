package com.example.singularity.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.singularity.data.model.*
import com.example.singularity.data.repository.SingularityRepository
import com.example.singularity.services.AIService
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

/**
 * Main ViewModel for Singularity app
 * Integrates task management with AI assistance
 */
class SingularityViewModel(application: Application) : AndroidViewModel(application) {
    
    private val repository = SingularityRepository(application)
    
    // ═══════════════════════════════════════════════════════════════════
    // DATA STREAMS
    // ═══════════════════════════════════════════════════════════════════
    
    val tasks: StateFlow<List<Task>> = repository.tasks
    val projects: StateFlow<List<Project>> = repository.projects
    val workLogs: StateFlow<List<WorkLogEntry>> = repository.workLogs
    
    // ═══════════════════════════════════════════════════════════════════
    // UI STATE
    // ═══════════════════════════════════════════════════════════════════
    
    private val _selectedProject = MutableStateFlow<Project?>(null)
    val selectedProject: StateFlow<Project?> = _selectedProject.asStateFlow()
    
    private val _selectedTask = MutableStateFlow<Task?>(null)
    val selectedTask: StateFlow<Task?> = _selectedTask.asStateFlow()
    
    private val _isAIProcessing = MutableStateFlow(false)
    val isAIProcessing: StateFlow<Boolean> = _isAIProcessing.asStateFlow()
    
    private val _aiResponse = MutableStateFlow("")
    val aiResponse: StateFlow<String> = _aiResponse.asStateFlow()
    
    private val _dailySummary = MutableStateFlow<DailySummary?>(null)
    val dailySummary: StateFlow<DailySummary?> = _dailySummary.asStateFlow()
    
    private val _todayStats = MutableStateFlow<Map<String, Int>>(emptyMap())
    val todayStats: StateFlow<Map<String, Int>> = _todayStats.asStateFlow()
    
    init {
        refreshStats()
    }
    
    // ═══════════════════════════════════════════════════════════════════
    // TASK OPERATIONS
    // ═══════════════════════════════════════════════════════════════════
    
    fun createTask(
        title: String,
        description: String = "",
        projectId: String? = null,
        priority: Priority = Priority.MEDIUM
    ) {
        val task = Task(
            title = title,
            description = description,
            projectId = projectId,
            priority = priority
        )
        repository.addTask(task)
        refreshStats()
        
        // Optionally get AI suggestions for the task
        if (AIService.isModelReady()) {
            generateTaskSuggestions(task.id)
        }
    }
    
    fun updateTaskStatus(taskId: String, status: TaskStatus) {
        val task = repository.getTask(taskId) ?: return
        val updated = task.copy(
            status = status,
            completedAt = if (status == TaskStatus.COMPLETED) System.currentTimeMillis() else null
        )
        repository.updateTask(updated)
        refreshStats()
    }
    
    fun updateTaskPriority(taskId: String, priority: Priority) {
        val task = repository.getTask(taskId) ?: return
        repository.updateTask(task.copy(priority = priority))
    }
    
    fun deleteTask(taskId: String) {
        repository.deleteTask(taskId)
        refreshStats()
    }
    
    fun selectTask(task: Task?) {
        _selectedTask.value = task
    }
    
    // ═══════════════════════════════════════════════════════════════════
    // PROJECT OPERATIONS
    // ═══════════════════════════════════════════════════════════════════
    
    fun createProject(
        name: String,
        description: String = "",
        priority: Priority = Priority.MEDIUM
    ) {
        val project = Project(
            name = name,
            description = description,
            priority = priority,
            status = ProjectStatus.PLANNING
        )
        repository.addProject(project)
        
        // Generate AI insights for new project
        if (AIService.isModelReady()) {
            generateProjectInsights(project.id)
        }
    }
    
    fun updateProjectStatus(projectId: String, status: ProjectStatus) {
        val project = repository.getProject(projectId) ?: return
        repository.updateProject(project.copy(status = status))
    }
    
    fun deleteProject(projectId: String) {
        repository.deleteProject(projectId)
        refreshStats()
    }
    
    fun selectProject(project: Project?) {
        _selectedProject.value = project
    }
    
    // ═══════════════════════════════════════════════════════════════════
    // WORK LOG OPERATIONS
    // ═══════════════════════════════════════════════════════════════════
    
    fun logWork(
        content: String,
        taskId: String? = null,
        projectId: String? = null,
        durationMinutes: Int? = null
    ) {
        val workLog = WorkLogEntry(
            content = content,
            taskId = taskId,
            projectId = projectId,
            durationMinutes = durationMinutes
        )
        repository.addWorkLog(workLog)
        refreshStats()
    }
    
    // ═══════════════════════════════════════════════════════════════════
    // AI-POWERED FEATURES
    // ═══════════════════════════════════════════════════════════════════
    
    /**
     * Generate AI suggestions for task breakdown and optimization
     */
    fun generateTaskSuggestions(taskId: String) {
        val task = repository.getTask(taskId) ?: return
        
        if (!AIService.isModelReady()) {
            _aiResponse.value = "AI model not ready. Please download it first."
            return
        }
        
        _isAIProcessing.value = true
        
        viewModelScope.launch {
            val prompt = """
                Analyze this task and provide 3 actionable suggestions:
                
                Title: ${task.title}
                Description: ${task.description}
                Priority: ${task.priority}
                Status: ${task.status}
                
                Provide suggestions for:
                1. Breaking down the task into subtasks
                2. Time estimation
                3. Potential blockers or dependencies
                
                Keep each suggestion concise (1-2 sentences).
            """.trimIndent()
            
            val result = AIService.runInference(prompt)
            
            result.onSuccess { response ->
                _aiResponse.value = response
                
                // Parse suggestions and update task
                val suggestions = parseSuggestions(response)
                val updated = task.copy(aiSuggestions = suggestions)
                repository.updateTask(updated)
            }
            
            result.onFailure { error ->
                _aiResponse.value = "AI error: ${error.message}"
            }
            
            _isAIProcessing.value = false
        }
    }
    
    /**
     * Generate daily summary using AI
     */
    fun generateDailySummary() {
        if (!AIService.isModelReady()) {
            return
        }
        
        _isAIProcessing.value = true
        
        viewModelScope.launch {
            val todayLogs = repository.getWorkLogsByDate(System.currentTimeMillis())
            val todayTasks = tasks.value.filter { task ->
                val today = System.currentTimeMillis()
                val startOfDay = today - (today % (24 * 60 * 60 * 1000))
                task.updatedAt >= startOfDay
            }
            
            if (todayLogs.isEmpty() && todayTasks.isEmpty()) {
                _aiResponse.value = "No activity today to summarize"
                _isAIProcessing.value = false
                return@launch
            }
            
            val dateFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
            val logsText = todayLogs.joinToString("\n") { log ->
                "- ${dateFormat.format(Date(log.timestamp))}: ${log.content}"
            }
            
            val tasksText = todayTasks.joinToString("\n") { task ->
                "- [${task.status}] ${task.title}"
            }
            
            val prompt = """
                Generate a professional daily work summary based on:
                
                WORK LOGS:
                $logsText
                
                TASKS:
                $tasksText
                
                Provide:
                1. Summary of key activities (2-3 sentences)
                2. Main accomplishments
                3. Recommendations for tomorrow
                
                Keep it concise and actionable.
            """.trimIndent()
            
            val result = AIService.runInference(prompt)
            
            result.onSuccess { response ->
                val summary = DailySummary(
                    date = System.currentTimeMillis(),
                    tasksCompleted = todayTasks.count { it.status == TaskStatus.COMPLETED },
                    tasksCreated = todayTasks.size,
                    totalTimeMinutes = todayLogs.sumOf { it.durationMinutes ?: 0 },
                    summary = response,
                    highlights = extractHighlights(response),
                    suggestions = extractSuggestions(response)
                )
                _dailySummary.value = summary
            }
            
            result.onFailure { error ->
                _aiResponse.value = "Failed to generate summary: ${error.message}"
            }
            
            _isAIProcessing.value = false
        }
    }
    
    /**
     * Generate project insights using AI
     */
    fun generateProjectInsights(projectId: String) {
        val project = repository.getProject(projectId) ?: return
        val projectTasks = repository.getTasksByProject(projectId)
        
        if (!AIService.isModelReady()) return
        
        _isAIProcessing.value = true
        
        viewModelScope.launch {
            val tasksBreakdown = projectTasks.groupBy { it.status }
            val prompt = """
                Analyze this project and provide insights:
                
                Project: ${project.name}
                Description: ${project.description}
                Status: ${project.status}
                
                Tasks Breakdown:
                - TODO: ${tasksBreakdown[TaskStatus.TODO]?.size ?: 0}
                - In Progress: ${tasksBreakdown[TaskStatus.IN_PROGRESS]?.size ?: 0}
                - Completed: ${tasksBreakdown[TaskStatus.COMPLETED]?.size ?: 0}
                - Blocked: ${tasksBreakdown[TaskStatus.BLOCKED]?.size ?: 0}
                
                Provide:
                1. Project health assessment
                2. Potential risks
                3. Optimization suggestions
                
                Keep it brief (3-4 sentences).
            """.trimIndent()
            
            val result = AIService.runInference(prompt)
            
            result.onSuccess { insights ->
                val updated = project.copy(aiInsights = insights)
                repository.updateProject(updated)
                _aiResponse.value = insights
            }
            
            _isAIProcessing.value = false
        }
    }
    
    /**
     * Smart task prioritization using AI
     */
    fun optimizeTaskPriorities() {
        if (!AIService.isModelReady()) return
        
        val allTasks = tasks.value.filter { it.status != TaskStatus.COMPLETED }
        if (allTasks.isEmpty()) return
        
        _isAIProcessing.value = true
        
        viewModelScope.launch {
            val tasksDesc = allTasks.take(10).joinToString("\n") { task ->
                "- ${task.title} (${task.priority}, Due: ${task.dueDate?.let { Date(it) } ?: "None"})"
            }
            
            val prompt = """
                Review these tasks and suggest priority adjustments:
                
                $tasksDesc
                
                Consider:
                - Due dates
                - Current priority
                - Task dependencies
                - Workload balance
                
                Provide concise recommendations.
            """.trimIndent()
            
            val result = AIService.runInference(prompt)
            
            result.onSuccess { response ->
                _aiResponse.value = response
            }
            
            _isAIProcessing.value = false
        }
    }
    
    // ═══════════════════════════════════════════════════════════════════
    // UTILITY FUNCTIONS
    // ═══════════════════════════════════════════════════════════════════
    
    private fun refreshStats() {
        _todayStats.value = repository.getTodayStats()
    }
    
    private fun parseSuggestions(aiResponse: String): List<String> {
        return aiResponse.split("\n")
            .filter { it.trim().isNotEmpty() }
            .take(5)
    }
    
    private fun extractHighlights(summary: String): List<String> {
        // Simple extraction - look for bullet points or numbered lists
        return summary.split("\n")
            .filter { it.contains("•") || it.matches(Regex("\\d+\\..*")) }
            .map { it.trim() }
            .take(3)
    }
    
    private fun extractSuggestions(summary: String): List<String> {
        return summary.split("\n")
            .filter { it.lowercase().contains("recommend") || it.lowercase().contains("suggest") }
            .map { it.trim() }
            .take(3)
    }
    
    fun clearAIResponse() {
        _aiResponse.value = ""
    }
}
