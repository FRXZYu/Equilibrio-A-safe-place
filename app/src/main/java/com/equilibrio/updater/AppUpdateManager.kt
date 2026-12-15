package com.equilibrio.updater

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import android.provider.Settings
import com.equilibrio.BuildConfig
import com.equilibrio.MainActivity
import com.equilibrio.notifications.NotificationHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

sealed interface AppUpdateState {
  data object Idle : AppUpdateState
  data object Checking : AppUpdateState
  data class UpToDate(
    val currentVersionName: String,
    val currentVersionCode: Int
  ) : AppUpdateState

  data class Available(
    val release: AppReleaseInfo,
    val needsUnknownSourcesPermission: Boolean
  ) : AppUpdateState

  data class Downloading(
    val release: AppReleaseInfo,
    val progress: Float,
    val downloadedBytes: Long,
    val totalBytes: Long,
    val verifying: Boolean = false
  ) : AppUpdateState

  data class Installing(
    val release: AppReleaseInfo
  ) : AppUpdateState

  data class Error(
    val message: String,
    val lastRelease: AppReleaseInfo? = null,
    val canRetryInstall: Boolean = false
  ) : AppUpdateState
}

object AppUpdateManager {
  private const val PREFS_NAME = "equilibrio_updater_prefs"
  private const val KEY_PENDING_RELAUNCH = "pending_update_relaunch"
  private const val NOTIFICATION_ID_UPDATED = 1099

  private val _updateState = MutableStateFlow<AppUpdateState>(AppUpdateState.Idle)
  val updateState: StateFlow<AppUpdateState> = _updateState.asStateFlow()

  private val httpClient: OkHttpClient by lazy {
    OkHttpClient.Builder()
      .connectTimeout(15, TimeUnit.SECONDS)
      .readTimeout(45, TimeUnit.SECONDS)
      .followRedirects(true)
      .build()
  }

  fun canInstallUnknownApps(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      runCatching { context.packageManager.canRequestPackageInstalls() }.getOrDefault(false)
    } else {
      true
    }
  }

  fun buildUnknownSourcesSettingsIntent(context: Context): Intent {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      Intent(
        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
        Uri.parse("package:${context.packageName}")
      )
    } else {
      Intent(Settings.ACTION_SECURITY_SETTINGS)
    }
  }

  fun refreshPermissionStateIfNeeded(context: Context) {
    val current = _updateState.value
    if (current is AppUpdateState.Available) {
      _updateState.value = current.copy(
        needsUnknownSourcesPermission = !canInstallUnknownApps(context)
      )
    }
  }

  fun resetToIdle() {
    _updateState.value = AppUpdateState.Idle
  }

  suspend fun checkForUpdates(
    context: Context,
    installedVersionCode: Int = BuildConfig.VERSION_CODE,
    installedVersionName: String = BuildConfig.VERSION_NAME
  ) {
    if (_updateState.value is AppUpdateState.Checking ||
      _updateState.value is AppUpdateState.Downloading ||
      _updateState.value is AppUpdateState.Installing
    ) {
      return
    }

    _updateState.value = AppUpdateState.Checking

    val releaseResult = withContext(Dispatchers.IO) {
      fetchLatestRelease()
    }

    releaseResult.fold(
      onSuccess = { release ->
        if (release == null) {
          _updateState.value = AppUpdateState.UpToDate(
            currentVersionName = installedVersionName,
            currentVersionCode = installedVersionCode
          )
        } else if (GitHubReleaseParser.isUpdateAvailable(
            remote = release,
            installedVersionCode = installedVersionCode,
            installedVersionName = installedVersionName
          )
        ) {
          _updateState.value = AppUpdateState.Available(
            release = release,
            needsUnknownSourcesPermission = !canInstallUnknownApps(context)
          )
        } else {
          _updateState.value = AppUpdateState.UpToDate(
            currentVersionName = installedVersionName,
            currentVersionCode = installedVersionCode
          )
        }
      },
      onFailure = { err ->
        _updateState.value = AppUpdateState.Error(
          message = err.localizedMessage?.takeIf { it.isNotBlank() }
            ?: "No pudimos consultar las actualizaciones en GitHub.",
          lastRelease = null,
          canRetryInstall = false
        )
      }
    )
  }

  private fun fetchLatestRelease(): Result<AppReleaseInfo?> {
    return try {
      val rawUpdateBody = fetchText(GitHubReleaseParser.RAW_UPDATE_JSON_URL)
      val rawRelease = rawUpdateBody?.let { GitHubReleaseParser.parseUpdateJson(it) }

      val latestJsonBody = fetchText(
        GitHubReleaseParser.LATEST_RELEASE_API_URL,
        acceptHeader = "application/vnd.github+json"
      )
      val latestRelease = latestJsonBody?.let {
        GitHubReleaseParser.parseGitHubReleaseLatest(it) { assetUrl ->
          fetchText(assetUrl)
        }
      }

      val chosen = when {
        rawRelease != null && latestRelease != null -> {
          if (latestRelease.versionCode > rawRelease.versionCode ||
            (latestRelease.versionCode <= 0 &&
              GitHubReleaseParser.compareSemver(latestRelease.versionName, rawRelease.versionName) > 0)
          ) {
            latestRelease
          } else {
            rawRelease
          }
        }
        latestRelease != null -> latestRelease
        rawRelease != null -> rawRelease
        else -> null
      }

      if (chosen == null && rawUpdateBody == null && latestJsonBody == null) {
        Result.failure(IllegalStateException("Sin conexión con GitHub Releases. Revisa tu internet."))
      } else {
        Result.success(chosen)
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  private fun fetchText(url: String, acceptHeader: String = "application/json"): String? {
    if (!GitHubReleaseParser.isTrustedGitHubUrl(url)) return null
    val request = Request.Builder()
      .url(url)
      .header("Accept", acceptHeader)
      .header("User-Agent", "Equilibrio-Android-Updater")
      .build()
    return runCatching {
      httpClient.newCall(request).execute().use { response ->
        if (!response.isSuccessful) return@use null
        response.body?.string()
      }
    }.getOrNull()
  }

  suspend fun downloadAndInstall(context: Context, release: AppReleaseInfo) {
    val appContext = context.applicationContext
    if (!canInstallUnknownApps(appContext)) {
      _updateState.value = AppUpdateState.Available(
        release = release,
        needsUnknownSourcesPermission = true
      )
      return
    }

    if (GitHubReleaseParser.normalizeSha256(release.sha256) == null) {
      _updateState.value = AppUpdateState.Error(
        message = "Este lanzamiento no incluye checksum SHA-256 para verificar el APK.",
        lastRelease = release,
        canRetryInstall = true
      )
      return
    }

    if (!GitHubReleaseParser.isTrustedGitHubUrl(release.apkUrl)) {
      _updateState.value = AppUpdateState.Error(
        message = "La URL del APK no pertenece a un dominio oficial de GitHub.",
        lastRelease = release,
        canRetryInstall = false
      )
      return
    }

    _updateState.value = AppUpdateState.Downloading(
      release = release,
      progress = 0f,
      downloadedBytes = 0L,
      totalBytes = -1L,
      verifying = false
    )

    val downloadResult = withContext(Dispatchers.IO) {
      runCatching {
        val updatesDir = File(appContext.cacheDir, "updates").apply { mkdirs() }
        updatesDir.listFiles()?.forEach { oldFile -> oldFile.delete() }
        val apkFile = File(updatesDir, "equilibrio_v${release.versionCode.coerceAtLeast(1)}.apk")

        val request = Request.Builder()
          .url(release.apkUrl)
          .header("User-Agent", "Equilibrio-Android-Updater")
          .build()

        httpClient.newCall(request).execute().use { response ->
          if (!response.isSuccessful) {
            throw IllegalStateException("Error al descargar APK (HTTP ${response.code}).")
          }
          val body = response.body ?: throw IllegalStateException("La descarga está vacía.")
          val totalBytes = body.contentLength()
          var downloadedBytes = 0L
          val buffer = ByteArray(16 * 1024)

          body.byteStream().use { input ->
            FileOutputStream(apkFile).use { output ->
              while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                output.write(buffer, 0, read)
                downloadedBytes += read
                val progress = if (totalBytes > 0L) {
                  (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                } else {
                  0f
                }
                _updateState.value = AppUpdateState.Downloading(
                  release = release,
                  progress = progress,
                  downloadedBytes = downloadedBytes,
                  totalBytes = totalBytes,
                  verifying = false
                )
              }
              output.flush()
            }
          }
        }

        _updateState.value = AppUpdateState.Downloading(
          release = release,
          progress = 1f,
          downloadedBytes = apkFile.length(),
          totalBytes = apkFile.length(),
          verifying = true
        )

        if (!GitHubReleaseParser.verifyFileSha256(apkFile, release.sha256)) {
          apkFile.delete()
          throw SecurityException("La firma SHA-256 del APK descargado no coincide con el lanzamiento.")
        }

        apkFile
      }
    }

    downloadResult.fold(
      onSuccess = { apkFile ->
        launchPackageInstaller(appContext, release, apkFile)
      },
      onFailure = { err ->
        if (err is CancellationException) throw err
        _updateState.value = AppUpdateState.Error(
          message = err.localizedMessage?.takeIf { it.isNotBlank() }
            ?: "Ocurrió un error al descargar o verificar la actualización.",
          lastRelease = release,
          canRetryInstall = true
        )
      }
    )
  }

  private suspend fun launchPackageInstaller(
    context: Context,
    release: AppReleaseInfo,
    apkFile: File
  ) {
    _updateState.value = AppUpdateState.Installing(release)
    markPendingUpdateRelaunch(context, true)

    val installResult = withContext(Dispatchers.IO) {
      runCatching {
        val packageInstaller = context.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(
          PackageInstaller.SessionParams.MODE_FULL_INSTALL
        ).apply {
          setAppPackageName(context.packageName)
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
          }
        }
        val sessionId = packageInstaller.createSession(params)
        packageInstaller.openSession(sessionId).use { session ->
          FileInputStream(apkFile).use { input ->
            session.openWrite("equilibrio_update", 0, apkFile.length()).use { output ->
              input.copyTo(output, bufferSize = 16 * 1024)
              session.fsync(output)
            }
          }

          val intent = Intent(context, UpdateInstallStatusReceiver::class.java).apply {
            action = UpdateInstallStatusReceiver.ACTION_INSTALL_STATUS
          }
          val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
          } else {
            PendingIntent.FLAG_UPDATE_CURRENT
          }
          val statusPendingIntent = PendingIntent.getBroadcast(
            context,
            sessionId,
            intent,
            flags
          )
          session.commit(statusPendingIntent.intentSender)
        }
      }
    }

    installResult.onFailure { err ->
      markPendingUpdateRelaunch(context, false)
      _updateState.value = AppUpdateState.Error(
        message = err.localizedMessage?.takeIf { it.isNotBlank() }
          ?: "No se pudo iniciar la instalación.",
        lastRelease = release,
        canRetryInstall = true
      )
    }
  }

  internal fun onInstallerStatusError(context: Context, message: String) {
    markPendingUpdateRelaunch(context, false)
    val lastRelease = when (val current = _updateState.value) {
      is AppUpdateState.Installing -> current.release
      is AppUpdateState.Available -> current.release
      is AppUpdateState.Error -> current.lastRelease
      else -> null
    }
    _updateState.value = AppUpdateState.Error(
      message = message,
      lastRelease = lastRelease,
      canRetryInstall = lastRelease != null
    )
  }

  internal fun onInstallerSucceeded(context: Context) {
    cleanupUpdateCache(context)
    _updateState.value = AppUpdateState.UpToDate(
      currentVersionName = BuildConfig.VERSION_NAME,
      currentVersionCode = BuildConfig.VERSION_CODE
    )
    relaunchApp(context)
  }

  internal fun markPendingUpdateRelaunch(context: Context, pending: Boolean) {
    context.applicationContext
      .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .putBoolean(KEY_PENDING_RELAUNCH, pending)
      .apply()
  }

  internal fun consumePendingUpdateRelaunch(context: Context): Boolean {
    val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val wasPending = prefs.getBoolean(KEY_PENDING_RELAUNCH, false)
    if (wasPending) {
      prefs.edit().putBoolean(KEY_PENDING_RELAUNCH, false).apply()
    }
    return wasPending
  }

  internal fun cleanupUpdateCache(context: Context) {
    runCatching {
      File(context.applicationContext.cacheDir, "updates").deleteRecursively()
    }
  }

  internal fun relaunchApp(context: Context) {
    val appContext = context.applicationContext
    val launchIntent = appContext.packageManager.getLaunchIntentForPackage(appContext.packageName)
      ?: Intent(appContext, MainActivity::class.java)
    launchIntent.addFlags(
      Intent.FLAG_ACTIVITY_NEW_TASK or
        Intent.FLAG_ACTIVITY_CLEAR_TOP or
        Intent.FLAG_ACTIVITY_SINGLE_TOP
    )
    val started = runCatching {
      appContext.startActivity(launchIntent)
      true
    }.getOrDefault(false)

    if (!started) {
      NotificationHelper.showNotification(
        context = appContext,
        notificationId = NOTIFICATION_ID_UPDATED,
        channelId = NotificationHelper.CHANNEL_DAILY_REMINDER,
        title = "Equilibrio actualizado",
        body = "La nueva versión se instaló correctamente. Toca aquí para abrir la app."
      )
    }
  }
}

class UpdateInstallStatusReceiver : BroadcastReceiver() {
  companion object {
    const val ACTION_INSTALL_STATUS = "com.equilibrio.updater.ACTION_INSTALL_STATUS"
  }

  override fun onReceive(context: Context, intent: Intent) {
    val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
    when (status) {
      PackageInstaller.STATUS_PENDING_USER_ACTION -> {
        @Suppress("DEPRECATION")
        val confirmIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
          intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
        } else {
          intent.getParcelableExtra(Intent.EXTRA_INTENT)
        }
        if (confirmIntent != null) {
          confirmIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
          runCatching { context.startActivity(confirmIntent) }.onFailure { err ->
            AppUpdateManager.onInstallerStatusError(
              context,
              err.localizedMessage ?: "No se pudo abrir el diálogo de instalación."
            )
          }
        }
      }
      PackageInstaller.STATUS_SUCCESS -> {
        AppUpdateManager.onInstallerSucceeded(context)
      }
      PackageInstaller.STATUS_FAILURE_ABORTED -> {
        AppUpdateManager.onInstallerStatusError(
          context,
          "Instalación cancelada por el usuario."
        )
      }
      else -> {
        val statusMsg = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)
          ?.takeIf { it.isNotBlank() }
          ?: "No se pudo completar la instalación (código $status)."
        AppUpdateManager.onInstallerStatusError(context, statusMsg)
      }
    }
  }
}

class PackageReplacedReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    if (intent.action != Intent.ACTION_MY_PACKAGE_REPLACED) return
    AppUpdateManager.cleanupUpdateCache(context)
    if (AppUpdateManager.consumePendingUpdateRelaunch(context)) {
      AppUpdateManager.relaunchApp(context)
    }
  }
}
