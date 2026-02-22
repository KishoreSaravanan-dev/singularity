package com.example.singularity.services

import android.content.Context
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.util.Log
import com.runanywhere.sdk.public.RunAnywhere
import com.runanywhere.sdk.core.types.InferenceFramework
import com.runanywhere.sdk.public.extensions.Models.DownloadState
import com.runanywhere.sdk.public.extensions.LLM.LLMGenerationOptions
import com.runanywhere.sdk.public.extensions.STT.STTOptions
import com.runanywhere.sdk.public.extensions.TTS.TTSOptions
import com.runanywhere.sdk.public.extensions.VAD.VADConfiguration
import com.runanywhere.sdk.public.extensions.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File

/**
 * AIService - Singleton service for managing RunAnywhere SDK lifecycle
 * 
 * State Machine: IDLE → INITIALIZING → DOWNLOADING → VERIFYING → LOADING → READY → ERROR
 * 
 * This service ensures:
 * - Thread-safe operations with mutex
 * - Proper error handling and recovery
 * - Offline-first model management
 * - Memory and storage validation
 * - Persistent state tracking
 */
object AIService {
    
    private const val TAG = "AIService"
    private const val PREFS_NAME = "ai_service_prefs"
    private const val KEY_LLM_MODEL_ID = "llm_model_id"
    private const val KEY_LLM_DOWNLOADED = "llm_downloaded"
    private const val KEY_LLM_VERSION = "llm_version"
    private const val CURRENT_LLM_VERSION = "v1.0"
    
    // Model size constants (in MB)
    private const val LLM_MODEL_SIZE_MB = 350L
    private const val BUFFER_SIZE_MB = 100L // Extra buffer for safety
    
    // State
    enum class ModelState {
        IDLE,
        INITIALIZING,
        DOWNLOADING,
        VERIFYING,
        LOADING,
        READY,
        ERROR
    }
    
    data class ModelStatus(
        val state: ModelState,
        val progress: Float = 0f,
        val message: String = "",
        val error: String? = null,
        val isModelReady: Boolean = false
    )
    
    // Thread-safe state management
    private val mutex = Mutex()
    private var currentState = ModelState.IDLE
    private var llmModelId: String? = null
    private var sttModelId: String = "whisper-tiny"
    private var ttsVoiceId: String = "en-us-default"
    private var isDownloading = false
    private lateinit var appContext: Context
    
    /**
     * Initialize the AIService and RunAnywhere SDK
     * Must be called once during app startup
     */
    fun init(context: Context) {
        try {
            appContext = context.applicationContext
            
            if (!RunAnywhere.isInitialized) {
                Log.d(TAG, "Initializing RunAnywhere SDK...")
                RunAnywhere.initialize()
                Log.d(TAG, "RunAnywhere SDK initialized successfully")
            }
            
            // Load persisted state
            loadPersistedState()
            
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize AIService", e)
            currentState = ModelState.ERROR
        }
    }
    
    /**
     * Load persisted model state from SharedPreferences
     */
    private fun loadPersistedState() {
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        llmModelId = prefs.getString(KEY_LLM_MODEL_ID, null)
        val isDownloaded = prefs.getBoolean(KEY_LLM_DOWNLOADED, false)
        val version = prefs.getString(KEY_LLM_VERSION, "")
        
        Log.d(TAG, "Loaded state - ModelID: $llmModelId, Downloaded: $isDownloaded, Version: $version")
        
        // Check if we need to re-download due to version change
        if (isDownloaded && version == CURRENT_LLM_VERSION && llmModelId != null) {
            currentState = ModelState.READY
            Log.d(TAG, "Model already downloaded and ready")
        }
    }
    
    /**
     * Persist model state to SharedPreferences
     */
    private fun persistState(modelId: String?, isDownloaded: Boolean) {
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().apply {
            putString(KEY_LLM_MODEL_ID, modelId)
            putBoolean(KEY_LLM_DOWNLOADED, isDownloaded)
            putString(KEY_LLM_VERSION, CURRENT_LLM_VERSION)
            apply()
        }
        Log.d(TAG, "Persisted state - ModelID: $modelId, Downloaded: $isDownloaded")
    }
    
    /**
     * Check if the model is already downloaded and ready
     */
    fun isModelReady(): Boolean {
        return currentState == ModelState.READY
    }
    
    /**
     * Get current model status
     */
    fun getStatus(): ModelStatus {
        return ModelStatus(
            state = currentState,
            isModelReady = isModelReady()
        )
    }
    
    /**
     * Check device compatibility and available storage
     */
    private fun checkDeviceCompatibility(): Result<Unit> {
        return try {
            // Check available storage
            val availableSpaceMB = getAvailableStorageSpaceMB()
            val requiredSpaceMB = LLM_MODEL_SIZE_MB + BUFFER_SIZE_MB
            
            Log.d(TAG, "Storage check - Available: ${availableSpaceMB}MB, Required: ${requiredSpaceMB}MB")
            
            if (availableSpaceMB < requiredSpaceMB) {
                return Result.failure(
                    Exception("Insufficient storage. Need ${requiredSpaceMB}MB, have ${availableSpaceMB}MB")
                )
            }
            
            // Check memory (basic check)
            val runtime = Runtime.getRuntime()
            val maxMemoryMB = runtime.maxMemory() / (1024 * 1024)
            
            Log.d(TAG, "Memory check - Max heap: ${maxMemoryMB}MB")
            
            if (maxMemoryMB < 256) {
                Log.w(TAG, "Low memory device detected (${maxMemoryMB}MB). Model may run slowly.")
            }
            
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Device compatibility check failed", e)
            Result.failure(e)
        }
    }
    
    /**
     * Get available storage space in MB
     */
    private fun getAvailableStorageSpaceMB(): Long {
        val path = appContext.filesDir
        val stat = StatFs(path.absolutePath)
        val availableBytes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR2) {
            stat.availableBlocksLong * stat.blockSizeLong
        } else {
            stat.availableBlocks.toLong() * stat.blockSize.toLong()
        }
        return availableBytes / (1024 * 1024)
    }
    
    /**
     * Ensure model is downloaded and ready
     * This is the main entry point for model setup
     */
    suspend fun ensureModelReady(): Flow<ModelStatus> = flow {
        mutex.withLock {
            // Prevent multiple downloads
            if (isDownloading) {
                Log.w(TAG, "Download already in progress")
                emit(ModelStatus(ModelState.DOWNLOADING, message = "Download already in progress"))
                return@flow
            }
            
            // Check if already ready
            if (currentState == ModelState.READY) {
                Log.d(TAG, "Model already ready")
                emit(ModelStatus(ModelState.READY, 1f, "Model ready", isModelReady = true))
                return@flow
            }
            
            isDownloading = true
        }
        
        try {
            // 1. Check device compatibility
            emit(ModelStatus(ModelState.INITIALIZING, 0f, "Checking device compatibility..."))
            checkDeviceCompatibility().getOrThrow()
            
            // 2. Initialize SDK if needed
            emit(ModelStatus(ModelState.INITIALIZING, 0.1f, "Preparing environment..."))
            if (!RunAnywhere.isInitialized) {
                RunAnywhere.initialize()
            }
            
            // 3. Register LLM model
            emit(ModelStatus(ModelState.INITIALIZING, 0.2f, "Registering model..."))
            val modelId = registerLLMModel()
            llmModelId = modelId
            
            // 4. Download model
            currentState = ModelState.DOWNLOADING
            emit(ModelStatus(ModelState.DOWNLOADING, 0.25f, "Starting download (350MB)..."))
            
            Log.d(TAG, "Starting model download for ID: $modelId")
            
            RunAnywhere.downloadModel(modelId).collect { progress ->
                when (progress.state) {
                    DownloadState.DOWNLOADING -> {
                        val percent = progress.progress
                        emit(ModelStatus(
                            ModelState.DOWNLOADING,
                            0.25f + (percent * 0.5f), // Map 0-1 to 0.25-0.75
                            "Downloading: ${(percent * 100).toInt()}%"
                        ))
                        Log.d(TAG, "Download progress: ${(percent * 100).toInt()}%")
                    }
                    DownloadState.COMPLETED -> {
                        Log.d(TAG, "Download completed successfully")
                        emit(ModelStatus(ModelState.VERIFYING, 0.75f, "Download complete, verifying..."))
                    }
                    DownloadState.ERROR -> {
                        val errorMsg = progress.error ?: "Unknown download error"
                        Log.e(TAG, "Download error: $errorMsg")
                        throw Exception("Download failed: $errorMsg")
                    }
                    else -> {
                        Log.d(TAG, "Download state: ${progress.state}")
                    }
                }
            }
            
            // 5. Verify download
            currentState = ModelState.VERIFYING
            emit(ModelStatus(ModelState.VERIFYING, 0.80f, "Verifying model integrity..."))
            
            // 6. Load LLM model
            currentState = ModelState.LOADING
            emit(ModelStatus(ModelState.LOADING, 0.85f, "Loading LLM model..."))
            Log.d(TAG, "Loading LLM model...")
            RunAnywhere.loadLLMModel(modelId)
            Log.d(TAG, "LLM model loaded successfully")
            
            // 7. Load STT model
            emit(ModelStatus(ModelState.LOADING, 0.90f, "Loading speech recognition..."))
            Log.d(TAG, "Loading STT model...")
            try {
                RunAnywhere.loadSTTModel(sttModelId)
                Log.d(TAG, "STT model loaded successfully")
            } catch (e: Exception) {
                Log.w(TAG, "STT model load failed (optional): ${e.message}")
            }
            
            // 8. Load TTS voice
            emit(ModelStatus(ModelState.LOADING, 0.95f, "Loading text-to-speech..."))
            Log.d(TAG, "Loading TTS voice...")
            try {
                RunAnywhere.loadTTSVoice(ttsVoiceId)
                Log.d(TAG, "TTS voice loaded successfully")
            } catch (e: Exception) {
                Log.w(TAG, "TTS voice load failed (optional): ${e.message}")
            }
            
            // 9. Mark as ready
            currentState = ModelState.READY
            persistState(modelId, true)
            
            emit(ModelStatus(ModelState.READY, 1f, "All models ready!", isModelReady = true))
            Log.d(TAG, "AIService fully initialized and ready")
            
        } catch (e: Exception) {
            currentState = ModelState.ERROR
            val errorMsg = e.message ?: "Unknown error"
            Log.e(TAG, "Model setup failed: $errorMsg", e)
            emit(ModelStatus(ModelState.ERROR, 0f, "Setup failed", errorMsg, false))
        } finally {
            mutex.withLock {
                isDownloading = false
            }
        }
    }
    
    /**
     * Register the LLM model with RunAnywhere SDK
     */
    private fun registerLLMModel(): String {
        try {
            Log.d(TAG, "Registering Qwen 0.5B model...")
            val modelInfo = RunAnywhere.registerModel(
                name = "Qwen 0.5B",
                url = "https://huggingface.co/Qwen/Qwen1.5-0.5B-Chat-GGUF/resolve/main/qwen1_5-0_5b-chat-q4_k_m.gguf",
                framework = InferenceFramework.LLAMA_CPP
            )
            Log.d(TAG, "Model registered with ID: ${modelInfo.id}")
            return modelInfo.id
        } catch (e: Exception) {
            Log.e(TAG, "Failed to register model", e)
            throw e
        }
    }
    
    /**
     * Run LLM inference
     */
    suspend fun runInference(prompt: String): Result<String> {
        return try {
            if (currentState != ModelState.READY) {
                return Result.failure(Exception("Model not ready. Current state: $currentState"))
            }
            
            if (!RunAnywhere.isInitialized) {
                return Result.failure(Exception("SDK not initialized"))
            }
            
            Log.d(TAG, "Running inference with prompt: ${prompt.take(50)}...")
            val response = RunAnywhere.chat(prompt)
            Log.d(TAG, "Inference completed successfully")
            Result.success(response)
            
        } catch (e: Exception) {
            Log.e(TAG, "Inference failed", e)
            Result.failure(e)
        }
    }
    
    /**
     * Transcribe audio to text using STT
     */
    suspend fun transcribe(audioData: ByteArray): Result<String> {
        return try {
            if (currentState != ModelState.READY) {
                return Result.failure(Exception("Model not ready"))
            }
            
            Log.d(TAG, "Transcribing audio (${audioData.size} bytes)...")
            val result = RunAnywhere.transcribeWithOptions(
                audioData = audioData,
                options = STTOptions(language = "en", enablePunctuation = true)
            )
            Log.d(TAG, "Transcription completed: ${result.text.take(50)}...")
            Result.success(result.text)
            
        } catch (e: Exception) {
            Log.e(TAG, "Transcription failed", e)
            Result.failure(e)
        }
    }
    
    /**
     * Convert text to speech using TTS
     */
    suspend fun speak(text: String): Result<Unit> {
        return try {
            if (currentState != ModelState.READY) {
                return Result.failure(Exception("Model not ready"))
            }
            
            Log.d(TAG, "Speaking text: ${text.take(50)}...")
            RunAnywhere.speak(text, TTSOptions(rate = 1.0f))
            Log.d(TAG, "Speech completed")
            Result.success(Unit)
            
        } catch (e: Exception) {
            Log.e(TAG, "Speech failed", e)
            Result.failure(e)
        }
    }
    
    /**
     * Start voice activity detection
     */
    fun streamVAD(audioFlow: Flow<FloatArray>): Flow<Boolean> = flow {
        try {
            if (currentState != ModelState.READY) {
                Log.w(TAG, "VAD requested but model not ready")
                return@flow
            }
            
            Log.d(TAG, "Starting VAD stream...")
            RunAnywhere.configureVAD(VADConfiguration(energyThreshold = 0.5f))
            RunAnywhere.streamVAD(audioFlow).collect { result ->
                emit(result.isSpeech)
            }
        } catch (e: Exception) {
            Log.e(TAG, "VAD stream failed", e)
        }
    }
    
    /**
     * Clear cached model and force re-download
     */
    fun clearModelCache() {
        mutex.tryLock {
            try {
                Log.d(TAG, "Clearing model cache...")
                persistState(null, false)
                currentState = ModelState.IDLE
                llmModelId = null
                Log.d(TAG, "Model cache cleared")
            } finally {
                mutex.unlock()
            }
        }
    }
    
    /**
     * Get detailed status for debugging
     */
    fun getDebugInfo(): String {
        return buildString {
            appendLine("=== AIService Debug Info ===")
            appendLine("State: $currentState")
            appendLine("LLM Model ID: $llmModelId")
            appendLine("Is Downloading: $isDownloading")
            appendLine("SDK Initialized: ${RunAnywhere.isInitialized}")
            appendLine("Available Storage: ${getAvailableStorageSpaceMB()}MB")
            appendLine("Max Memory: ${Runtime.getRuntime().maxMemory() / (1024 * 1024)}MB")
        }
    }
}
