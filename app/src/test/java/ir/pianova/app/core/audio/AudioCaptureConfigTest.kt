package ir.pianova.app.core.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioCaptureConfigTest {
    @Test
    fun keepsOnlyRatesAcceptedByTheDeviceInPreferenceOrder() {
        val configurations = AudioCaptureConfig.supportedConfigurations { rate ->
            when (rate) {
                44_100 -> -1
                48_000 -> 8192
                22_050 -> 4096
                else -> 0
            }
        }

        assertEquals(
            listOf(
                AudioCaptureConfiguration(48_000, 8192),
                AudioCaptureConfiguration(22_050, 4096)
            ),
            configurations
        )
    }

    @Test
    fun continuesWhenADeviceRateQueryThrows() {
        val configurations = AudioCaptureConfig.supportedConfigurations { rate ->
            if (rate == 44_100) error("unsupported")
            if (rate == 48_000) 6144 else -2
        }

        assertEquals(listOf(AudioCaptureConfiguration(48_000, 6144)), configurations)
    }

    @Test
    fun returnsEmptyWhenNoRateIsSupported() {
        val configurations = AudioCaptureConfig.supportedConfigurations { -2 }
        assertTrue(configurations.isEmpty())
    }
}
