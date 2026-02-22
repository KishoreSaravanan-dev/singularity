# Quick Reference - AIService API

## Initialization (MainActivity)

```kotlin
override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    AIService.init(this)  // ⚡ Call once at app startup
}
```

## Model Management

### Download Model (with progress)
```kotlin
viewModelScope.launch {
    AIService.ensureModelReady().collect { status ->
        when (status.state) {
            ModelState.DOWNLOADING -> {
                progressBar.progress = status.progress  // 0.0 to 1.0
                statusText.text = status.message
            }
            ModelState.READY -> {
                // Model ready to use!
            }
            ModelState.ERROR -> {
                errorText.text = status.error
            }
        }
    }
}
```

### Check if Ready
```kotlin
if (AIService.isModelReady()) {
    // Use AI features
} else {
    // Show "Download model first" message
}
```

### Get Status
```kotlin
val status = AIService.getStatus()
println("State: ${status.state}, Ready: ${status.isModelReady}")
```

## Core Operations

### LLM Inference (Chat)
```kotlin
viewModelScope.launch {
    val result = AIService.runInference("What is Kotlin?")
    
    result.onSuccess { response ->
        chatHistory.add(response)
    }
    
    result.onFailure { error ->
        showError(error.message)
    }
}
```

### Speech-to-Text (STT)
```kotlin
viewModelScope.launch {
    val audioBytes = recordAudio()  // Get audio data
    val result = AIService.transcribe(audioBytes)
    
    result.onSuccess { text ->
        displayTranscription(text)
    }
}
```

### Text-to-Speech (TTS)
```kotlin
viewModelScope.launch {
    val result = AIService.speak("Hello, world!")
    
    result.onFailure { error ->
        showError("TTS failed: ${error.message}")
    }
}
```

### Voice Activity Detection (VAD)
```kotlin
viewModelScope.launch {
    val audioStream = getAudioStream()  // Flow<FloatArray>
    
    AIService.streamVAD(audioStream).collect { isSpeaking ->
        if (isSpeaking) {
            indicator.color = Color.Green
        } else {
            indicator.color = Color.Gray
        }
    }
}
```

## Error Handling Patterns

### Pattern 1: Safe Unwrap
```kotlin
val result = AIService.runInference(prompt)
val response = result.getOrElse { 
    "Error: ${it.message}" 
}
```

### Pattern 2: Success/Failure
```kotlin
val result = AIService.transcribe(audio)

result.onSuccess { text ->
    // Handle success
}

result.onFailure { error ->
    // Handle error
}
```

### Pattern 3: Fold
```kotlin
val result = AIService.speak(text)

result.fold(
    onSuccess = { /* Success logic */ },
    onFailure = { error -> /* Error logic */ }
)
```

## Example: Complete Feature

```kotlin
class SummarizerViewModel : ViewModel() {
    
    private val _summary = MutableStateFlow("")
    val summary: StateFlow<String> = _summary.asStateFlow()
    
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()
    
    fun summarizeText(text: String) {
        // Guard: Check model ready
        if (!AIService.isModelReady()) {
            _summary.value = "Please download AI model first"
            return
        }
        
        // Guard: Check input
        if (text.isBlank()) {
            _summary.value = "No text to summarize"
            return
        }
        
        _isLoading.value = true
        
        viewModelScope.launch {
            // Build prompt
            val prompt = "Summarize this text in 2-3 sentences:\n\n$text"
            
            // Run inference
            val result = AIService.runInference(prompt)
            
            // Handle result
            _summary.value = result.getOrElse { error ->
                "Summarization failed: ${error.message}"
            }
            
            _isLoading.value = false
        }
    }
}
```

## Debugging

### Enable Logging
```kotlin
// Logs automatically enabled with tag "AIService"
// View in Logcat:
adb logcat -s AIService
```

### Get Debug Info
```kotlin
println(AIService.getDebugInfo())

// Output:
// === AIService Debug Info ===
// State: READY
// LLM Model ID: abc123
// Is Downloading: false
// SDK Initialized: true
// Available Storage: 2048MB
// Max Memory: 512MB
```

### Clear Cache (Force Re-download)
```kotlin
AIService.clearModelCache()
// Next call to ensureModelReady() will re-download
```

## State Machine Reference

```
IDLE          → Initial state, no model
    ↓
INITIALIZING  → Checking device, preparing SDK
    ↓
DOWNLOADING   → Downloading model from server
    ↓
VERIFYING     → Validating downloaded model
    ↓
LOADING       → Loading model into memory
    ↓
READY         → ✅ Ready for inference
    ↓ (if error)
ERROR         → ❌ Failed, can retry
```

## Common Patterns

### Pattern: Ensure Model Before Operation
```kotlin
suspend fun performAIOperation(input: String): String {
    // Step 1: Ensure model ready
    if (!AIService.isModelReady()) {
        AIService.ensureModelReady().collect { /* Wait */ }
    }
    
    // Step 2: Perform operation
    return AIService.runInference(input)
        .getOrElse { "Error: ${it.message}" }
}
```

### Pattern: Progress Feedback
```kotlin
fun setupWithProgress() {
    viewModelScope.launch {
        AIService.ensureModelReady().collect { status ->
            _progressPercent.value = (status.progress * 100).toInt()
            _statusMessage.value = status.message
            _isComplete.value = status.state == ModelState.READY
        }
    }
}
```

### Pattern: Retry on Error
```kotlin
fun setupWithRetry() {
    viewModelScope.launch {
        AIService.ensureModelReady().collect { status ->
            when (status.state) {
                ModelState.READY -> {
                    _showRetryButton.value = false
                }
                ModelState.ERROR -> {
                    _errorMessage.value = status.error
                    _showRetryButton.value = true
                }
                else -> {
                    _showRetryButton.value = false
                }
            }
        }
    }
}
```

## Best Practices

✅ **DO:**
- Always call `AIService.init(context)` in MainActivity
- Check `isModelReady()` before AI operations
- Use `Result<T>` pattern for error handling
- Provide user feedback during downloads
- Handle errors gracefully, never crash

❌ **DON'T:**
- Call RunAnywhere SDK directly from UI/ViewModel
- Assume model is ready without checking
- Ignore Result.onFailure
- Block UI thread during operations
- Download multiple times (AIService handles this)

## Performance Tips

1. **First Launch**: Download takes 2-3 minutes
   - Show clear progress
   - Explain wait time to user
   - Allow app usage during download (if possible)

2. **Subsequent Launches**: Model loads in 2-5 seconds
   - Show loading state
   - Pre-load on app start for instant access

3. **Inference**: 100-500ms per query
   - Show typing indicator
   - Stream responses if possible
   - Cache repeated queries

4. **Memory**: 350-500MB RAM usage
   - Warn on low-memory devices
   - Consider smaller models for old devices

## Migration Checklist

If migrating from old RunAnywhereManager:

- [ ] Replace `RunAnywhereManager.initialize()` with `AIService.init()`
- [ ] Update all `RunAnywhereManager.chat()` to `AIService.runInference()`
- [ ] Update all `RunAnywhereManager.transcribe()` to `AIService.transcribe()`
- [ ] Update all `RunAnywhereManager.speak()` to `AIService.speak()`
- [ ] Add Result handling for all operations
- [ ] Remove try-catch around old manager calls (AIService handles errors)
- [ ] Update UI to show progress during download
- [ ] Test all AI features

## Testing Checklist

- [ ] App launches successfully
- [ ] Model downloads with progress
- [ ] Download completes and persists
- [ ] Model loads on restart (no re-download)
- [ ] Chat produces responses
- [ ] STT transcribes audio
- [ ] TTS speaks text
- [ ] VAD detects speech
- [ ] Errors show clear messages
- [ ] Retry works after errors
- [ ] Low storage shows error
- [ ] Multiple clicks handled gracefully

---

**Quick Help:**
- Issues? Check logs: `adb logcat -s AIService`
- Debug: `AIService.getDebugInfo()`
- Reset: `AIService.clearModelCache()`
- Docs: See `AI_SERVICE_FIX.md`
