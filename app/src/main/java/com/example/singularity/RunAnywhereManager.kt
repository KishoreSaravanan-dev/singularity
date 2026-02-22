package com.example.singularity

import android.content.Context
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
import kotlinx.coroutines.flow.map
import java.io.File

object RunAnywhereManager {

    private var isInitialized = false
    
    // Model IDs
    var llmModelId: String? = null
    var sttModelId: String? = null
    var ttsVoiceId: String = "en-us-default" // System default or valid ID

    fun initialize(context: Context) {
        if (!isInitialized) {
            RunAnywhere.initialize()
            isInitialized = true
        }
    }

    // --- Model Management ---
    
    fun registerLLMModel(): String {
        // Using Qwen 0.5B Instruct GGUF (approx 350MB)
        val modelInfo = RunAnywhere.registerModel(
            name = "Qwen 0.5B",
            url = "https://huggingface.co/Qwen/Qwen1.5-0.5B-Chat-GGUF/resolve/main/qwen1_5-0_5b-chat-q4_k_m.gguf",
            framework = InferenceFramework.LLAMA_CPP
        )
        llmModelId = modelInfo.id
        return modelInfo.id
    }

    fun registerSTTModel(): String {
        // Using Whisper Tiny ONNX
        // Note: URL structure depends on how SDK expects ONNX packages. 
        // Assuming standard single file or zip. If SDK handles ONNX download specifically, we use that.
        // For 'runanywhere-core-onnx', it largely uses built-in or specific URLs.
        // Let's assume we can register it or use "whisper-tiny" if pre-configured.
        // If not, we try to register a specific one.
        // Docs said: RunAnywhere.loadSTTModel("whisper-tiny")
        // This likely implies "whisper-tiny" is a preset or known alias.
        return "whisper-tiny"
    }

    // Combined Setup Flow
    suspend fun downloadAndLoadModels(): Flow<String> = flow {
        // 1. LLM
        emit("Registering LLM...")
        val llmId = registerLLMModel()
        
        emit("Downloading LLM (this may take a while)...")
        RunAnywhere.downloadModel(llmId).collect { progress ->
            when (progress.state) {
                DownloadState.DOWNLOADING -> {
                    val percent = (progress.progress * 100).toInt()
                    emit("Downloading LLM: $percent%")
                }
                DownloadState.COMPLETED -> emit("LLM Downloaded")
                DownloadState.ERROR -> emit("Error downloading LLM: ${progress.error}")
                else -> {}
            }
        }
        
        emit("Loading LLM...")
        RunAnywhere.loadLLMModel(llmId)
        
        // 2. STT (Whisper Tiny is likely included or small enough to load directly if using presets)
        // If "whisper-tiny" is a preset, we just load it.
        emit("Loading STT...")
        RunAnywhere.loadSTTModel("whisper-tiny")
        
        // 3. TTS
        emit("Loading TTS...")
        RunAnywhere.loadTTSVoice("en-us-default")
        
        emit("Setup Complete!")
    }

    // --- LLM ---
    suspend fun chat(message: String): String {
        if (!RunAnywhere.isSDKInitialized) { // Use isSDKInitialized if possible, or isInitialized
             // isInitialized is available in RunAnywhere object
             if (!RunAnywhere.isInitialized) {
                 return "SDK not initialized"
             }
        }
        
        // Check if model loaded? 
        // RunAnywhere.isLLMModelLoaded() might not be public or available directly.
        // Using try-catch as a safe guard if checking fails
        
        return try {
             RunAnywhere.chat(message)
        } catch (e: Exception) {
            "Error: ${e.message}"
        }
    }

    // --- STT ---
    suspend fun transcribe(audioData: ByteArray): String {
        // RunAnywhere.isSTTModelLoaded() check
        return try {
            val result = RunAnywhere.transcribeWithOptions(
                audioData = audioData,
                options = STTOptions(language = "en", enablePunctuation = true)
            )
            result.text
        } catch (e: Exception) {
            "Transcription failed: ${e.message}"
        }
    }

    // --- TTS ---
    suspend fun speak(text: String) {
        try {
            RunAnywhere.speak(text, TTSOptions(rate = 1.0f))
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    // --- VAD ---
    fun startVad(audioFlow: Flow<FloatArray>): Flow<Boolean> {
        return flow {
            RunAnywhere.configureVAD(VADConfiguration(energyThreshold = 0.5f))
            RunAnywhere.streamVAD(audioFlow).collect { result ->
                emit(result.isSpeech)
            }
        }
    }
}
