package ir.pianova.app.core.audio

data class AudioCaptureConfiguration(
    val sampleRate: Int,
    val minBufferSize: Int
)

/**
 * Tries common Android microphone rates in a deterministic preference order.
 * Device support is queried at runtime because advertised rates vary by model.
 */
internal object AudioCaptureConfig {
    private val preferredSampleRates = listOf(44_100, 48_000, 22_050, 16_000)

    fun supportedConfigurations(minBufferSize: (Int) -> Int): List<AudioCaptureConfiguration> =
        preferredSampleRates.mapNotNull { sampleRate ->
            val bufferSize = runCatching { minBufferSize(sampleRate) }.getOrNull()
                ?: return@mapNotNull null
            if (bufferSize <= 0) return@mapNotNull null
            AudioCaptureConfiguration(sampleRate, bufferSize)
        }
}
