package app.tiviate.player

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.tiviate.data.AppSettings
import app.tiviate.data.SettingsStore
import app.tiviate.data.StereoUpmixMode
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import app.tiviate.data.sync.HttpClients
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.LooperMode

@RunWith(AndroidJUnit4::class)
@LooperMode(LooperMode.Mode.PAUSED)
class UpmixSettingsTest {
    @Test
    fun legacySwitchAndFullStereoSettingsRoundTrip() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val store = SettingsStore.forFile(File.createTempFile("upmix", ".preferences_pb", context.cacheDir))
        store.importRaw(mapOf("stereo_upmix" to false))
        assertEquals(StereoUpmixMode.OFF, store.settings.first().stereoUpmixMode)
        store.importRaw(mapOf("stereo_upmix" to true))
        assertEquals(StereoUpmixMode.SURROUND, store.settings.first().stereoUpmixMode)
        assertEquals(85, store.settings.first().rearSpeakerPercent)
        store.update { it.copy(stereoUpmixMode = StereoUpmixMode.FULL_STEREO, rearSpeakerPercent = 73) }
        val backup = store.exportRaw()
        assertFalse(backup.containsKey("stereo_upmix"))
        store.importRaw(backup)
        assertEquals(StereoUpmixMode.FULL_STEREO, store.settings.first().stereoUpmixMode)
        assertEquals(73, store.settings.first().rearSpeakerPercent)
        store.update { it.copy(stereoUpmixMode = StereoUpmixMode.OFF) }
        assertEquals(73, store.settings.first().rearSpeakerPercent)
        store.importRaw(mapOf("rear_speaker_percent" to 0))
        assertEquals(50, store.settings.first().rearSpeakerPercent)
        store.update { it.copy(rearSpeakerPercent = 120) }
        assertEquals(100, store.settings.first().rearSpeakerPercent)
    }

    @Test
    fun upmixIsOptInAndOnlyModeChangesRebuildThePlayer() {
        val settings = AppSettings(tunneling = true)
        assertFalse(settings.stereoUpmix)
        val engine = Media3Engine(ApplicationProvider.getApplicationContext(), HttpClients.create(), settings)
        try {
            val original = engine.player
            val enabled = settings.copy(stereoUpmixMode = StereoUpmixMode.SURROUND)
            engine.reconfigure(enabled)
            val upmixed = engine.player
            assertNotSame(original, upmixed)
            engine.reconfigure(enabled)
            assertSame(upmixed, engine.player)
            val full = enabled.copy(stereoUpmixMode = StereoUpmixMode.FULL_STEREO)
            engine.reconfigure(full)
            val mirrored = engine.player
            assertNotSame(upmixed, mirrored)
            engine.reconfigure(full.copy(rearSpeakerPercent = 50))
            assertSame(mirrored, engine.player)
            engine.reconfigure(settings)
            assertNotSame(mirrored, engine.player)
        } finally {
            engine.release()
        }
    }
}
