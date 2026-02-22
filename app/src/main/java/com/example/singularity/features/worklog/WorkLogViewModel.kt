package com.example.singularity.features.worklog

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.singularity.services.AIService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

data class WorkLogEntry(
    val id: String = UUID.randomUUID().toString(),
    val timestamp: Long = System.currentTimeMillis(),
    val content: String,
    val summary: String? = null
)

class WorkLogViewModel : ViewModel() {
    
    private val _entries = MutableStateFlow<List<WorkLogEntry>>(emptyList())
    val entries: StateFlow<List<WorkLogEntry>> = _entries.asStateFlow()
    
    private val _currentInput = MutableStateFlow("")
    val currentInput: StateFlow<String> = _currentInput.asStateFlow()
    
    private val _isSummarizing = MutableStateFlow(false)
    val isSummarizing: StateFlow<Boolean> = _isSummarizing.asStateFlow()
    
    private val _dailySummary = MutableStateFlow("")
    val dailySummary: StateFlow<String> = _dailySummary.asStateFlow()
    
    fun onInputChange(text: String) {
        _currentInput.value = text
    }
    
    fun addEntry() {
        val content = _currentInput.value.trim()
        if (content.isBlank()) return
        
        val entry = WorkLogEntry(content = content)
        _entries.value = listOf(entry) + _entries.value
        _currentInput.value = ""
    }
    
    fun generateDailySummary() {
        if (_entries.value.isEmpty()) {
            _dailySummary.value = "No entries to summarize"
            return
        }
        
        if (!AIService.isModelReady()) {
            _dailySummary.value = "AI Model not ready. Please download models first."
            return
        }
        
        _isSummarizing.value = true
        
        viewModelScope.launch {
            try {
                // Build prompt with all entries
                val dateFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
                val entriesText = _entries.value.reversed().joinToString("\n") { entry ->
                    "- ${dateFormat.format(Date(entry.timestamp))}: ${entry.content}"
                }
                
                val prompt = """
                    Please provide a concise summary of my work day based on these log entries:
                    
                    $entriesText
                    
                    Summarize the key activities, accomplishments, and any issues encountered. Keep it professional and brief (3-5 sentences).
                """.trimIndent()
                
                val result = AIService.runInference(prompt)
                
                result.onSuccess { summary ->
                    _dailySummary.value = summary
                    
                    // Update entries with generated summary
                    _entries.value = _entries.value.map { entry ->
                        if (entry.summary == null) {
                            entry.copy(summary = "Part of: $summary")
                        } else entry
                    }
                }
                
                result.onFailure { error ->
                    _dailySummary.value = "Failed to generate summary: ${error.message}"
                }
                
            } catch (e: Exception) {
                _dailySummary.value = "Error: ${e.message}"
            } finally {
                _isSummarizing.value = false
            }
        }
    }
    
    fun summarizeEntry(entryId: String) {
        val entry = _entries.value.find { it.id == entryId } ?: return
        
        if (!AIService.isModelReady()) {
            return
        }
        
        viewModelScope.launch {
            try {
                val prompt = """
                    Summarize this work log entry in one concise sentence:
                    
                    "${entry.content}"
                """.trimIndent()
                
                val result = AIService.runInference(prompt)
                
                result.onSuccess { summary ->
                    _entries.value = _entries.value.map {
                        if (it.id == entryId) it.copy(summary = summary) else it
                    }
                }
                
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
    
    fun clearEntries() {
        _entries.value = emptyList()
        _dailySummary.value = ""
    }
    
    fun getTodayStats(): String {
        val count = _entries.value.size
        val totalWords = _entries.value.sumOf { it.content.split("\\s+".toRegex()).size }
        return "Today: $count entries, $totalWords words"
    }
}
