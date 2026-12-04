package ir.pianova.app.core.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioCaptureConfigTest {
    @Test
    fun keepsOnlyRatesAcceptedByTheDeviceInPreferenceOrder() {
        val configurations = AudioCaptureConfig.supportedConfigurations { rate ->
            when (rate) {
                22_050 -> 4096
                16_000 -> 0
                44_100 -> -1
                48_000 -> 8192
                else -> 0
            }
        }

        assertEquals(
            listOf(
                AudioCaptureConfiguration(22_050, 4096),
                AudioCaptureConfiguration(48_000, 8192)
            ),
            configurations
        )
    }

    @Test
    fun continuesWhenADeviceRateQueryThrows() {
        val configurations = AudioCaptureConfig.supportedConfigurations { rate ->
            if (rate == 22_050) error("unsupported")
            if (rate == 16_000) -2
            if (rate == 44_100) 6144 else -2
        }

        assertEquals(listOf(AudioCaptureConfiguration(44_100, 6144)), configurations)
    }

    @Test
    fun returnsEmptyWhenNoRateIsSupported() {
        val configurations = AudioCaptureConfig.supportedConfigurations { -2 }
        assertTrue(configurations.isEmpty())
    }
}
