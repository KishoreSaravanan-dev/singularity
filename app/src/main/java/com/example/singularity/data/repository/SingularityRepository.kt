package com.example.singularity.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.example.singularity.data.model.*
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Repository for managing tasks, projects, and work logs
 * Uses SharedPreferences for persistence
 */
class SingularityRepository(context: Context) {
    
    private val prefs: SharedPreferences = context.getSharedPreferences("singularity_data", Context.MODE_PRIVATE)
    private val gson = Gson()
    
    // In-memory caches
    private val _tasks = MutableStateFlow<List<Task>>(loadTasks())
    val tasks: StateFlow<List<Task>> = _tasks.asStateFlow()
    
    private val _projects = MutableStateFlow<List<Project>>(loadProjects())
    val projects: StateFlow<List<Project>> = _projects.asStateFlow()
    
    private val _workLogs = MutableStateFlow<List<WorkLogEntry>>(loadWorkLogs())
    val workLogs: StateFlow<List<WorkLogEntry>> = _workLogs.asStateFlow()
    
    // ═══════════════════════════════════════════════════════════════════
    // TASKS
    // ═══════════════════════════════════════════════════════════════════
    
    fun addTask(task: Task) {
        val currentTasks = _tasks.value.toMutableList()
        currentTasks.add(task)
        _tasks.value = currentTasks
        saveTasks(currentTasks)
    }
    
    fun updateTask(task: Task) {
        val currentTasks = _tasks.value.toMutableList()
        val index = currentTasks.indexOfFirst { it.id == task.id }
        if (index >= 0) {
            currentTasks[index] = task.copy(updatedAt = System.currentTimeMillis())
            _tasks.value = currentTasks
            saveTasks(currentTasks)
        }
    }
    
    fun deleteTask(taskId: String) {
        val currentTasks = _tasks.value.toMutableList()
        currentTasks.removeAll { it.id == taskId }
        _tasks.value = currentTasks
        saveTasks(currentTasks)
    }
    
    fun getTask(taskId: String): Task? {
        return _tasks.value.find { it.id == taskId }
    }
    
    fun getTasksByProject(projectId: String): List<Task> {
        return _tasks.value.filter { it.projectId == projectId }
    }
    
    fun getTasksByStatus(status: TaskStatus): List<Task> {
        return _tasks.value.filter { it.status == status }
    }
    
    // ═══════════════════════════════════════════════════════════════════
    // PROJECTS
    // ═══════════════════════════════════════════════════════════════════
    
    fun addProject(project: Project) {
        val currentProjects = _projects.value.toMutableList()
        currentProjects.add(project)
        _projects.value = currentProjects
        saveProjects(currentProjects)
    }
    
    fun updateProject(project: Project) {
        val currentProjects = _projects.value.toMutableList()
        val index = currentProjects.indexOfFirst { it.id == project.id }
        if (index >= 0) {
            currentProjects[index] = project.copy(updatedAt = System.currentTimeMillis())
            _projects.value = currentProjects
            saveProjects(currentProjects)
        }
    }
    
    fun deleteProject(projectId: String) {
        val currentProjects = _projects.value.toMutableList()
        currentProjects.removeAll { it.id == projectId }
        _projects.value = currentProjects
        saveProjects(currentProjects)
    }
    
    fun getProject(projectId: String): Project? {
        return _projects.value.find { it.id == projectId }
    }
    
    // ═══════════════════════════════════════════════════════════════════
    // WORK LOGS
    // ═══════════════════════════════════════════════════════════════════
    
    fun addWorkLog(workLog: WorkLogEntry) {
        val currentLogs = _workLogs.value.toMutableList()
        currentLogs.add(0, workLog) // Add at beginning
        _workLogs.value = currentLogs
        saveWorkLogs(currentLogs)
    }
    
    fun getWorkLogsByDate(date: Long): List<WorkLogEntry> {
        // Get logs for specific day
        val startOfDay = date - (date % (24 * 60 * 60 * 1000))
        val endOfDay = startOfDay + (24 * 60 * 60 * 1000)
        return _workLogs.value.filter { it.timestamp in startOfDay until endOfDay }
    }
    
    fun getWorkLogsByTask(taskId: String): List<WorkLogEntry> {
        return _workLogs.value.filter { it.taskId == taskId }
    }
    
    // ═══════════════════════════════════════════════════════════════════
    // PERSISTENCE
    // ═══════════════════════════════════════════════════════════════════
    
    private fun loadTasks(): List<Task> {
        val json = prefs.getString("tasks", null) ?: return emptyList()
        return try {
            gson.fromJson(json, object : TypeToken<List<Task>>() {}.type)
        } catch (e: Exception) {
            emptyList()
        }
    }
    
    private fun saveTasks(tasks: List<Task>) {
        val json = gson.toJson(tasks)
        prefs.edit().putString("tasks", json).apply()
    }
    
    private fun loadProjects(): List<Project> {
        val json = prefs.getString("projects", null) ?: return emptyList()
        return try {
            gson.fromJson(json, object : TypeToken<List<Project>>() {}.type)
        } catch (e: Exception) {
            emptyList()
        }
    }
    
    private fun saveProjects(projects: List<Project>) {
        val json = gson.toJson(projects)
        prefs.edit().putString("projects", json).apply()
    }
    
    private fun loadWorkLogs(): List<WorkLogEntry> {
        val json = prefs.getString("work_logs", null) ?: return emptyList()
        return try {
            gson.fromJson(json, object : TypeToken<List<WorkLogEntry>>() {}.type)
        } catch (e: Exception) {
            emptyList()
        }
    }
    
    private fun saveWorkLogs(workLogs: List<WorkLogEntry>) {
        val json = gson.toJson(workLogs)
        prefs.edit().putString("work_logs", json).apply()
    }
    
    // ═══════════════════════════════════════════════════════════════════
    // STATISTICS
    // ═══════════════════════════════════════════════════════════════════
    
    fun getTodayStats(): Map<String, Int> {
        val today = System.currentTimeMillis()
        val todayLogs = getWorkLogsByDate(today)
        val todayTasks = _tasks.value.filter { 
            it.updatedAt > (today - (today % (24 * 60 * 60 * 1000)))
        }
        
        return mapOf(
            "tasks_completed" to todayTasks.count { it.status == TaskStatus.COMPLETED },
            "tasks_in_progress" to todayTasks.count { it.status == TaskStatus.IN_PROGRESS },
            "work_logs" to todayLogs.size,
            "total_minutes" to todayLogs.sumOf { it.durationMinutes ?: 0 }
        )
    }
}
