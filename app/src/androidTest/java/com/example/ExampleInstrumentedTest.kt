package com.example

import android.content.pm.PackageManager
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.core.database.MihrabDatabase
import com.example.core.security.BackupCrypto
import com.example.core.security.PasswordHasher
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * On-device Android instrumented test suite.
 * Run on a physical device or AVD via:
 *   ./gradlew :app:connectedDebugAndroidTest
 */
@RunWith(AndroidJUnit4::class)
class ExampleInstrumentedTest {

  @get:Rule
  val composeRule = createAndroidComposeRule<MainActivity>()

  @Test
  fun useAppContext_andVerifyOfflinePermissions() {
    val appContext = InstrumentationRegistry.getInstrumentation().targetContext
    assertEquals(BuildConfig.APPLICATION_ID, appContext.packageName)

    val pkgInfo = appContext.packageManager.getPackageInfo(
      appContext.packageName,
      PackageManager.GET_PERMISSIONS
    )
    val requested = pkgInfo.requestedPermissions?.toList().orEmpty()
    assertFalse(requested.contains("android.permission.INTERNET"))
    assertFalse(requested.contains("android.permission.READ_EXTERNAL_STORAGE"))
  }

  @Test
  fun mainActivity_launchesAndReachesFirstInteractiveScreen() {
    composeRule.waitForIdle()
    assertFalse(composeRule.activity.isFinishing)
    composeRule.waitUntil(timeoutMillis = 10_000) {
      val onSetup = runCatching {
        composeRule.onNodeWithTag("setup_next_step1").assertIsDisplayed()
        true
      }.getOrDefault(false)
      val onLock = runCatching {
        composeRule.onNodeWithTag("lock_unlock_button").assertIsDisplayed()
        true
      }.getOrDefault(false)
      val onHome = runCatching {
        composeRule.onNodeWithTag("nav_tab_today").assertIsDisplayed()
        true
      }.getOrDefault(false)
      onSetup || onLock || onHome
    }
  }

  @Test
  fun roomDatabase_andCryptoInterop_workOnDeviceApiLevel() {
    val appContext = InstrumentationRegistry.getInstrumentation().targetContext
    val db = MihrabDatabase.createInMemory(appContext)
    try {
      assertTrue(db.openHelper.writableDatabase.isOpen)
    } finally {
      db.close()
    }

    val hashed = PasswordHasher.hashPassword("DevicePass#26".toCharArray(), iterations = 15_000)
    assertTrue(PasswordHasher.verifyPassword("DevicePass#26".toCharArray(), hashed.saltHex, hashed.hashHex, hashed.iterations))

    val encrypted = BackupCrypto.encrypt("{\"ok\":true}", "Backup#2026".toCharArray())
    assertEquals("{\"ok\":true}", BackupCrypto.decrypt(encrypted, "Backup#2026".toCharArray()))
  }
}
