package com.equilibrio.updater

import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.InputStream
import java.net.URI
import java.security.MessageDigest
import java.util.Locale

data class AppReleaseInfo(
  val versionCode: Int,
  val versionName: String,
  val changelog: String,
  val apkUrl: String,
  val sha256: String,
  val tagName: String = ""
)

object GitHubReleaseParser {
  const val REPO_OWNER = "FRXZYu"
  const val REPO_NAME = "Equilibrio-A-safe-place"
  const val RAW_UPDATE_JSON_URL =
    "https://raw.githubusercontent.com/$REPO_OWNER/$REPO_NAME/main/update.json"
  const val LATEST_RELEASE_API_URL =
    "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/releases/latest"

  private val SHA256_HEX_REGEX = Regex("^[0-9a-f]{64}$")
  private val BODY_SHA256_REGEX = Regex(
    """sha-?256\s*[:=]\s*([0-9a-fA-F]{64})""",
    RegexOption.IGNORE_CASE
  )
  private val STANDALONE_SHA256_REGEX = Regex("""\b([0-9a-fA-F]{64})\b""")
  private val BODY_VERSION_CODE_REGEX = Regex(
    """version_?code\s*[:=]\s*(\d+)""",
    RegexOption.IGNORE_CASE
  )
  private val ASSET_VC_REGEX = Regex("""(?:vc|build|vcode)[_-]?(\d+)""", RegexOption.IGNORE_CASE)

  fun isTrustedGitHubUrl(rawUrl: String): Boolean {
    val trimmed = rawUrl.trim()
    if (!trimmed.startsWith("https://", ignoreCase = true)) return false
    val host = runCatching { URI(trimmed).host?.lowercase(Locale.ROOT) }.getOrNull() ?: return false
    return host == "github.com" ||
      host.endsWith(".github.com") ||
      host == "githubusercontent.com" ||
      host.endsWith(".githubusercontent.com")
  }

  fun normalizeSha256(raw: String?): String? {
    if (raw.isNullOrBlank()) return null
    val cleaned = raw.trim()
      .removePrefix("sha256:")
      .removePrefix("SHA256:")
      .trim()
      .lowercase(Locale.ROOT)
    return cleaned.takeIf { SHA256_HEX_REGEX.matches(it) }
  }

  fun extractSha256FromText(text: String?): String? {
    if (text.isNullOrBlank()) return null
    val explicit = BODY_SHA256_REGEX.find(text)?.groupValues?.getOrNull(1)
    normalizeSha256(explicit)?.let { return it }

    val lineCandidate = text.lineSequence().firstOrNull { line ->
      line.contains(".apk", ignoreCase = true) || line.trim().matches(Regex("^[0-9a-fA-F]{64}(\\s+.*)?$"))
    }
    if (lineCandidate != null) {
      val token = STANDALONE_SHA256_REGEX.find(lineCandidate)?.groupValues?.getOrNull(1)
      normalizeSha256(token)?.let { return it }
    }
    return null
  }

  fun parseUpdateJson(rawJson: String): AppReleaseInfo? {
    val json = runCatching { JSONObject(rawJson) }.getOrNull() ?: return null
    val versionCode = when {
      json.has("versionCode") -> json.optInt("versionCode", -1)
      json.has("version_code") -> json.optInt("version_code", -1)
      else -> -1
    }
    val versionName = json.optString("versionName")
      .ifBlank { json.optString("version_name") }
      .ifBlank { json.optString("tag_name") }
      .ifBlank { json.optString("name") }
      .trim()
      .removePrefix("v")
      .removePrefix("V")
    val changelog = json.optString("changelog")
      .ifBlank { json.optString("releaseNotes") }
      .ifBlank { json.optString("notes") }
      .ifBlank { json.optString("body") }
      .trim()
    val apkUrl = json.optString("apkUrl")
      .ifBlank { json.optString("apk_url") }
      .ifBlank { json.optString("downloadUrl") }
      .ifBlank { json.optString("download_url") }
      .ifBlank { json.optString("url") }
      .trim()
    val sha256 = normalizeSha256(
      json.optString("sha256").ifBlank { json.optString("checksum") }
    ).orEmpty()

    if (apkUrl.isBlank() || !isTrustedGitHubUrl(apkUrl)) return null
    if (versionCode <= 0 && versionName.isBlank()) return null

    return AppReleaseInfo(
      versionCode = versionCode,
      versionName = versionName.ifBlank { versionCode.toString() },
      changelog = changelog.ifBlank { "Mejoras de estabilidad y sincronización." },
      apkUrl = apkUrl,
      sha256 = sha256
    )
  }

  fun parseGitHubReleaseLatest(
    rawJson: String,
    fetchText: ((String) -> String?)? = null
  ): AppReleaseInfo? {
    val root = runCatching { JSONObject(rawJson) }.getOrNull() ?: return null
    if (root.optBoolean("draft", false)) return null

    val tagName = root.optString("tag_name").trim()
    val releaseName = root.optString("name").trim()
    val body = root.optString("body").trim()
    val assets = root.optJSONArray("assets") ?: JSONArray()

    var updateJsonFromAsset: AppReleaseInfo? = null
    var apkAssetUrl = ""
    var apkAssetName = ""
    var apkAssetDigestSha = ""
    var shaAssetUrl = ""

    for (i in 0 until assets.length()) {
      val asset = assets.optJSONObject(i) ?: continue
      val name = asset.optString("name").trim()
      val downloadUrl = asset.optString("browser_download_url").trim()
      if (!isTrustedGitHubUrl(downloadUrl)) continue

      when {
        name.equals("update.json", ignoreCase = true) && fetchText != null -> {
          val rawAssetJson = runCatching { fetchText(downloadUrl) }.getOrNull()
          if (!rawAssetJson.isNullOrBlank()) {
            updateJsonFromAsset = parseUpdateJson(rawAssetJson)
          }
        }
        name.endsWith(".apk", ignoreCase = true) && apkAssetUrl.isBlank() -> {
          apkAssetUrl = downloadUrl
          apkAssetName = name
          apkAssetDigestSha = normalizeSha256(asset.optString("digest")).orEmpty()
        }
        (name.endsWith(".sha256", ignoreCase = true) ||
          name.endsWith(".sha256.txt", ignoreCase = true) ||
          name.contains("checksum", ignoreCase = true)) && shaAssetUrl.isBlank() -> {
          shaAssetUrl = downloadUrl
        }
      }
    }

    if (updateJsonFromAsset != null) {
      return updateJsonFromAsset.copy(
        tagName = tagName,
        changelog = updateJsonFromAsset.changelog.ifBlank {
          body.ifBlank { "Nueva versión disponible." }
        }
      )
    }

    if (apkAssetUrl.isBlank()) return null

    val explicitVersionCode = BODY_VERSION_CODE_REGEX.find(body)?.groupValues?.getOrNull(1)?.toIntOrNull()
      ?: ASSET_VC_REGEX.find(apkAssetName)?.groupValues?.getOrNull(1)?.toIntOrNull()
      ?: tagName.removePrefix("v").removePrefix("V").toIntOrNull()
      ?: -1

    val cleanVersionName = tagName
      .ifBlank { releaseName }
      .trim()
      .removePrefix("v")
      .removePrefix("V")
      .ifBlank { if (explicitVersionCode > 0) explicitVersionCode.toString() else "" }

    var resolvedSha = apkAssetDigestSha
      .ifBlank { extractSha256FromText(body).orEmpty() }
    if (resolvedSha.isBlank() && shaAssetUrl.isNotBlank() && fetchText != null) {
      val shaFileText = runCatching { fetchText(shaAssetUrl) }.getOrNull()
      resolvedSha = extractSha256FromText(shaFileText).orEmpty()
    }

    return AppReleaseInfo(
      versionCode = explicitVersionCode,
      versionName = cleanVersionName.ifBlank { "Nueva versión" },
      changelog = body.ifBlank { "Mejoras generales y correcciones en Equilibrio." },
      apkUrl = apkAssetUrl,
      sha256 = resolvedSha,
      tagName = tagName
    )
  }

  fun isUpdateAvailable(
    remote: AppReleaseInfo,
    installedVersionCode: Int,
    installedVersionName: String
  ): Boolean {
    if (remote.versionCode > 0) {
      return remote.versionCode > installedVersionCode
    }
    return compareSemver(remote.versionName, installedVersionName) > 0
  }

  fun compareSemver(remoteVersion: String, localVersion: String): Int {
    val remoteParts = remoteVersion
      .removePrefix("v").removePrefix("V")
      .substringBefore("-")
      .split(".")
      .map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
    val localParts = localVersion
      .removePrefix("v").removePrefix("V")
      .substringBefore("-")
      .split(".")
      .map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
    val maxLen = maxOf(remoteParts.size, localParts.size)
    for (i in 0 until maxLen) {
      val r = remoteParts.getOrElse(i) { 0 }
      val l = localParts.getOrElse(i) { 0 }
      if (r != l) return r.compareTo(l)
    }
    return 0
  }

  fun computeSha256(inputStream: InputStream): String {
    val digest = MessageDigest.getInstance("SHA-256")
    val buffer = ByteArray(8192)
    while (true) {
      val read = inputStream.read(buffer)
      if (read <= 0) break
      digest.update(buffer, 0, read)
    }
    return digest.digest().joinToString("") { "%02x".format(it) }
  }

  fun verifyFileSha256(file: File, expectedSha256: String): Boolean {
    val expected = normalizeSha256(expectedSha256) ?: return false
    if (!file.exists() || !file.isFile) return false
    val actual = FileInputStream(file).use { computeSha256(it) }
    return MessageDigest.isEqual(actual.toByteArray(), expected.toByteArray())
  }
}
