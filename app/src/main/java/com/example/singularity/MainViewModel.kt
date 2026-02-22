package com.example.singularity

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.singularity.services.AIService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ChatMessage(val text: String, val isUser: Boolean)

class MainViewModel : ViewModel() {

    // --- Setup ---
    private val _setupStatus = MutableStateFlow("Not Started")
    val setupStatus: StateFlow<String> = _setupStatus.asStateFlow()
    
    private val _setupProgress = MutableStateFlow(0f)
    val setupProgress: StateFlow<Float> = _setupProgress.asStateFlow()
    
    private val _isSetupInProgress = MutableStateFlow(false)
    val isSetupInProgress: StateFlow<Boolean> = _isSetupInProgress.asStateFlow()
    
    private val _setupError = MutableStateFlow<String?>(null)
    val setupError: StateFlow<String?> = _setupError.asStateFlow()

    fun setupModels() {
        if (_isSetupInProgress.value) {
            _setupStatus.value = "Setup already in progress..."
            return
        }
        
        viewModelScope.launch {
            _isSetupInProgress.value = true
            _setupError.value = null
            
            try {
                AIService.ensureModelReady().collect { status ->
                    _setupStatus.value = status.message
                    _setupProgress.value = status.progress
                    
                    if (status.error != null) {
                        _setupError.value = status.error
                    }
                    
                    if (status.state == AIService.ModelState.READY) {
                        _isSetupInProgress.value = false
                    } else if (status.state == AIService.ModelState.ERROR) {
                        _isSetupInProgress.value = false
                    }
                }
            } catch (e: Exception) {
                _setupError.value = e.message
                _setupStatus.value = "Error: ${e.message}"
                _isSetupInProgress.value = false
            }
        }
    }
    
    fun retrySetup() {
        _setupError.value = null
        setupModels()
    }
    
    fun checkModelStatus() {
        val status = AIService.getStatus()
        _setupStatus.value = if (status.isModelReady) {
            "Model is ready!"
        } else {
            "Model not ready. Current state: ${status.state}"
        }
    }

    // --- LLM ---
    private val _chatHistory = MutableStateFlow<List<ChatMessage>>(emptyList())
    val chatHistory: StateFlow<List<ChatMessage>> = _chatHistory.asStateFlow()

    private val _chatInput = MutableStateFlow("")
    val chatInput: StateFlow<String> = _chatInput.asStateFlow()

    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()

    fun onChatInputChange(newInput: String) {
        _chatInput.value = newInput
    }

    fun sendMessage() {
        val userMessage = _chatInput.value.trim()
        if (userMessage.isBlank()) return

        _chatInput.value = ""
        _chatHistory.value += ChatMessage(userMessage, true)
        _isGenerating.value = true

        viewModelScope.launch {
            val result = AIService.runInference(userMessage)
            val response = result.getOrElse { 
                "Error: ${it.message}"
            }
            _chatHistory.value += ChatMessage(response, false)
            _isGenerating.value = false
        }
    }

    // --- STT ---
    private val _sttText = MutableStateFlow("")
    val sttText: StateFlow<String> = _sttText.asStateFlow()

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private var recordingJob: kotlinx.coroutines.Job? = null
    private val audioBuffer = java.io.ByteArrayOutputStream()

    fun startRecording() {
        if (_isRecording.value) return
        _isRecording.value = true
        _sttText.value = "Recording..."
        audioBuffer.reset()
        
        recordingJob = viewModelScope.launch {
            try {
                AudioRecorder.recordingByteFlow().collect { bytes ->
                    audioBuffer.write(bytes)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun stopRecording() {
        if (!_isRecording.value) return
        _isRecording.value = false
        recordingJob?.cancel()
        
        _sttText.value = "Transcribing..."
        
        viewModelScope.launch {
            val audioData = audioBuffer.toByteArray()
            if (audioData.isNotEmpty()) {
                val result = AIService.transcribe(audioData)
                _sttText.value = result.getOrElse {
                    "Transcription failed: ${it.message}"
                }
            } else {
                _sttText.value = "No audio captured"
            }
        }
    }

    // --- TTS ---
    private val _ttsInput = MutableStateFlow("")
    val ttsInput: StateFlow<String> = _ttsInput.asStateFlow()

    fun onTtsInputChange(newInput: String) {
        _ttsInput.value = newInput
    }

    fun speak() {
        val text = _ttsInput.value.trim()
        if (text.isBlank()) return

        viewModelScope.launch {
            AIService.speak(text)
        }
    }

    // --- VAD ---
    private val _vadStatus = MutableStateFlow(false) // true = speaking
    val vadStatus: StateFlow<Boolean> = _vadStatus.asStateFlow()

    fun startVad() {
        viewModelScope.launch {
            try {
                AIService.streamVAD(AudioRecorder.recordingFlow()).collect { isSpeaking ->
                    _vadStatus.value = isSpeaking
                }
            } catch (e: SecurityException) {
                // Permission not granted
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}
