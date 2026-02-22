package com.example.singularity

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.isActive

object AudioRecorder {
    private const val SAMPLE_RATE = 16000
    private const val CHANNEL_CONFIG = AudioFormat.CHANNEL_IN_MONO
    private const val AUDIO_FORMAT = AudioFormat.ENCODING_PCM_16BIT
    private const val BUFFER_SIZE_FACTOR = 2

    @SuppressLint("MissingPermission")
    fun recordingFlow(): Flow<FloatArray> = flow {
        val minBufferSize = AudioRecord.getMinBufferSize(SAMPLE_RATE, CHANNEL_CONFIG, AUDIO_FORMAT)
        val bufferSize = minBufferSize * BUFFER_SIZE_FACTOR
        val audioRecord = AudioRecord(
            MediaRecorder.AudioSource.MIC,
            SAMPLE_RATE,
            CHANNEL_CONFIG,
            AUDIO_FORMAT,
            bufferSize
        )

        val buffer = ShortArray(minBufferSize)
        audioRecord.startRecording()

        try {
            while (currentCoroutineContext().isActive) {
                val readCount = audioRecord.read(buffer, 0, buffer.size)
                if (readCount > 0) {
                    // Convert ShortArray to FloatArray (-1.0 to 1.0)
                    val floats = FloatArray(readCount)
                    for (i in 0 until readCount) {
                        floats[i] = buffer[i] / 32768f
                    }
                    emit(floats)
                }
            }
        } finally {
            audioRecord.stop()
            audioRecord.release()
        }
    }

    @SuppressLint("MissingPermission")
    fun recordingByteFlow(): Flow<ByteArray> = flow {
        val minBufferSize = AudioRecord.getMinBufferSize(SAMPLE_RATE, CHANNEL_CONFIG, AUDIO_FORMAT)
        val bufferSize = minBufferSize * BUFFER_SIZE_FACTOR
        val audioRecord = AudioRecord(
            MediaRecorder.AudioSource.MIC,
            SAMPLE_RATE,
            CHANNEL_CONFIG,
            AUDIO_FORMAT,
            bufferSize
        )

        val buffer = ByteArray(minBufferSize)
        audioRecord.startRecording()

        try {
            while (currentCoroutineContext().isActive) {
                val readCount = audioRecord.read(buffer, 0, buffer.size)
                if (readCount > 0) {
                    emit(buffer.copyOfRange(0, readCount))
                }
            }
        } finally {
            audioRecord.stop()
            audioRecord.release()
        }
    }
}
