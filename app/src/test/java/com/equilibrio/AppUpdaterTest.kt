package com.equilibrio

import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.equilibrio.updater.AppReleaseInfo
import com.equilibrio.updater.AppUpdateManager
import com.equilibrio.updater.AppUpdateState
import com.equilibrio.updater.GitHubReleaseParser
import com.equilibrio.updater.PackageReplacedReceiver
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppUpdaterTest {

  private lateinit var context: Context

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    AppUpdateManager.resetToIdle()
  }

  @After
  fun tearDown() {
    AppUpdateManager.resetToIdle()
    AppUpdateManager.cleanupUpdateCache(context)
  }

  @Test
  fun parseUpdateJson_validatesSchemaAndRejectsUntrustedOrIncompletePayloads() {
    val validHash = "a".repeat(64)
    val raw = """
      {
        "versionCode": 42,
        "versionName": "v2.1.0",
        "changelog": "- Respaldo completo en la nube",
        "apkUrl": "https://github.com/FRXZYu/Sesto/releases/download/v2.1.0/app-release.apk",
        "sha256": "SHA256:$validHash"
      }
    """.trimIndent()

    val parsed = GitHubReleaseParser.parseUpdateJson(raw)
    assertNotNull(parsed)
    assertEquals(42, parsed?.versionCode)
    assertEquals("2.1.0", parsed?.versionName)
    assertEquals("- Respaldo completo en la nube", parsed?.changelog)
    assertEquals(validHash, parsed?.sha256)

    // Rechaza URLs que no son HTTPS de GitHub
    val untrusted = """
      {
        "versionCode": 42,
        "versionName": "2.1.0",
        "apkUrl": "https://evil.example.com/app.apk",
        "sha256": "$validHash"
      }
    """.trimIndent()
    assertNull(GitHubReleaseParser.parseUpdateJson(untrusted))

    // Rechaza si no hay ni versionCode válido ni versionName
    val missingVersion = """
      {
        "apkUrl": "https://github.com/FRXZYu/Sesto/releases/download/v2.1.0/app.apk",
        "sha256": "$validHash"
      }
    """.trimIndent()
    assertNull(GitHubReleaseParser.parseUpdateJson(missingVersion))
  }

  @Test
  fun parseGitHubReleaseLatest_picksApkAssetAndExtractsShaFromBody() {
    val expectedSha = "0123456789abcdef".repeat(4)
    val releaseJson = """
      {
        "tag_name": "v1.4.0",
        "name": "Equilibrio 1.4.0",
        "draft": false,
        "body": "Novedades:\n- Mejoras en foto de perfil\nversionCode: 15\nSHA256: $expectedSha",
        "assets": [
          {
            "name": "notes.txt",
            "browser_download_url": "https://github.com/FRXZYu/Sesto/releases/download/v1.4.0/notes.txt"
          },
          {
            "name": "equilibrio-v1.4.0.apk",
            "browser_download_url": "https://github.com/FRXZYu/Sesto/releases/download/v1.4.0/equilibrio-v1.4.0.apk"
          }
        ]
      }
    """.trimIndent()

    val parsed = GitHubReleaseParser.parseGitHubReleaseLatest(releaseJson)
    assertNotNull(parsed)
    assertEquals(15, parsed?.versionCode)
    assertEquals("1.4.0", parsed?.versionName)
    assertEquals(expectedSha, parsed?.sha256)
    assertEquals("v1.4.0", parsed?.tagName)
    assertTrue(parsed?.apkUrl?.endsWith(".apk") == true)
  }

  @Test
  fun parseGitHubReleaseLatest_ignoresDraftAndUsesChecksumAssetWhenBodyHasNoSha() {
    val draftJson = """{"tag_name": "v9.0.0", "draft": true, "assets": []}"""
    assertNull(GitHubReleaseParser.parseGitHubReleaseLatest(draftJson))

    val checksum = "f".repeat(64)
    val releaseWithShaAsset = """
      {
        "tag_name": "v2.0.0",
        "draft": false,
        "body": "Lanzamiento 2.0",
        "assets": [
          {
            "name": "equilibrio-vc20.apk",
            "browser_download_url": "https://github.com/FRXZYu/Sesto/releases/download/v2.0.0/equilibrio-vc20.apk"
          },
          {
            "name": "equilibrio-vc20.apk.sha256",
            "browser_download_url": "https://github.com/FRXZYu/Sesto/releases/download/v2.0.0/equilibrio-vc20.apk.sha256"
          }
        ]
      }
    """.trimIndent()

    val parsed = GitHubReleaseParser.parseGitHubReleaseLatest(releaseWithShaAsset) { url ->
      if (url.endsWith(".sha256")) "$checksum  equilibrio-vc20.apk" else null
    }
    assertNotNull(parsed)
    assertEquals(20, parsed?.versionCode)
    assertEquals(checksum, parsed?.sha256)
  }

  @Test
  fun isUpdateAvailable_comparesVersionCodeFirstAndFallsBackToSemver() {
    val newerByCode = AppReleaseInfo(
      versionCode = 10,
      versionName = "1.0.0",
      changelog = "",
      apkUrl = "https://github.com/FRXZYu/Sesto/releases/download/v1.0/app.apk",
      sha256 = "a".repeat(64)
    )
    assertTrue(GitHubReleaseParser.isUpdateAvailable(newerByCode, installedVersionCode = 9, installedVersionName = "1.0.0"))
    assertFalse(GitHubReleaseParser.isUpdateAvailable(newerByCode, installedVersionCode = 10, installedVersionName = "1.0.0"))

    val semverOnly = newerByCode.copy(versionCode = -1, versionName = "1.2.0")
    assertTrue(GitHubReleaseParser.isUpdateAvailable(semverOnly, installedVersionCode = 1, installedVersionName = "1.1.9"))
    assertFalse(GitHubReleaseParser.isUpdateAvailable(semverOnly, installedVersionCode = 1, installedVersionName = "1.2.0"))
  }

  @Test
  fun isTrustedGitHubUrl_allowsOfficialGitHubHostsAndRejectsHttpOrForeignDomains() {
    assertTrue(GitHubReleaseParser.isTrustedGitHubUrl("https://github.com/FRXZYu/Sesto/releases/download/v1/app.apk"))
    assertTrue(GitHubReleaseParser.isTrustedGitHubUrl("https://objects.githubusercontent.com/github-production-release-asset/123"))
    assertTrue(GitHubReleaseParser.isTrustedGitHubUrl("https://raw.githubusercontent.com/FRXZYu/Sesto/main/update.json"))
    assertFalse(GitHubReleaseParser.isTrustedGitHubUrl("http://github.com/FRXZYu/Sesto/releases/download/v1/app.apk"))
    assertFalse(GitHubReleaseParser.isTrustedGitHubUrl("https://github.com.evil.org/app.apk"))
  }

  @Test
  fun verifyFileSha256_validatesCorrectChecksumAndRejectsMismatchOrBlank() {
    val tempFile = File.createTempFile("equilibrio_test_", ".apk", context.cacheDir)
    try {
      tempFile.writeText("contenido-de-prueba-apk-equilibrio")
      val actualSha = tempFile.inputStream().use { GitHubReleaseParser.computeSha256(it) }

      assertTrue(GitHubReleaseParser.verifyFileSha256(tempFile, actualSha))
      assertTrue(GitHubReleaseParser.verifyFileSha256(tempFile, "sha256:${actualSha.uppercase()}"))
      assertFalse(GitHubReleaseParser.verifyFileSha256(tempFile, "0".repeat(64)))
      assertFalse(GitHubReleaseParser.verifyFileSha256(tempFile, ""))
    } finally {
      tempFile.delete()
    }
  }

  @Test
  fun downloadAndInstall_rejectsMissingChecksumBeforeNetworkAndPackageReplacedCleansUpAndConsumesRelaunch() = runBlocking {
    val releaseWithoutSha = AppReleaseInfo(
      versionCode = 99,
      versionName = "9.9.0",
      changelog = "Prueba",
      apkUrl = "https://github.com/FRXZYu/Sesto/releases/download/v9.9.0/app.apk",
      sha256 = ""
    )
    AppUpdateManager.downloadAndInstall(context, releaseWithoutSha)
    val state = AppUpdateManager.updateState.value
    // En Robolectric canRequestPackageInstalls() puede ser false (Available con permiso pendiente) o true (Error de SHA)
    assertTrue(state is AppUpdateState.Available || state is AppUpdateState.Error)

    val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
    val dummyApk = File(updatesDir, "temp.apk").apply { writeText("apk") }
    assertTrue(dummyApk.exists())

    AppUpdateManager.markPendingUpdateRelaunch(context, true)
    assertTrue(AppUpdateManager.consumePendingUpdateRelaunch(context))
    assertFalse(AppUpdateManager.consumePendingUpdateRelaunch(context))

    AppUpdateManager.markPendingUpdateRelaunch(context, true)
    PackageReplacedReceiver().onReceive(context, Intent(Intent.ACTION_MY_PACKAGE_REPLACED))
    assertFalse(dummyApk.exists())
    assertFalse(AppUpdateManager.consumePendingUpdateRelaunch(context))
  }
}
