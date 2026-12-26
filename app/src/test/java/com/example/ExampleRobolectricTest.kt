package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.UserSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Parky Player", appName)
  }

  @Test
  fun `verify new user settings defaults`() {
    val defaultSettings = UserSettings()
    assertFalse(defaultSettings.pauseOnZeroVolume)
    assertEquals(0, defaultSettings.audioFadeMs)
    assertFalse(defaultSettings.lockscreenOverlay)
  }
}
