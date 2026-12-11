package dev.pambudi.moka.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.annotation.StringRes
import dev.pambudi.moka.BuildConfig
import dev.pambudi.moka.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data class UpToDate(val version: String) : UpdateState
    data class Available(val release: Release) : UpdateState
    data class NeedsPermission(val release: Release) : UpdateState
    data class Downloading(val release: Release, val percent: Int) : UpdateState
    data object Installing : UpdateState
    data class Failed(@StringRes val message: Int) : UpdateState
}

/**
 * The "Update app" flow, kept outside the UI so a download survives leaving Settings.
 * Only runs when the user taps the row: no check on app start.
 */
object AppUpdate {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _state = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val state: StateFlow<UpdateState> = _state.asStateFlow()

    /** Debug builds (`dev.pambudi.moka.debug`) only compare versions and never install. */
    val canInstall: Boolean get() = !BuildConfig.DEBUG

    fun check() {
        val now = _state.value
        if (now is UpdateState.Checking || now is UpdateState.Downloading || now is UpdateState.Installing) return
        _state.value = UpdateState.Checking
        scope.launch {
            _state.value = try {
                val release = Updater.latest()
                if (release != null && Updater.isNewer(release.version, BuildConfig.VERSION_NAME)) {
                    UpdateState.Available(release)
                } else {
                    UpdateState.UpToDate(BuildConfig.VERSION_NAME)
                }
            } catch (_: Exception) {
                UpdateState.Failed(R.string.app_update_check_failed)
            }
        }
    }

    /** "Later" or closing a dialog. */
    fun dismiss() {
        val now = _state.value
        if (now is UpdateState.Available || now is UpdateState.NeedsPermission) _state.value = UpdateState.Idle
    }

    /** "Update": asks for the install permission once, then downloads and installs. */
    fun update(context: Context) {
        val release = when (val now = _state.value) {
            is UpdateState.Available -> now.release
            is UpdateState.NeedsPermission -> now.release
            else -> return
        }
        if (!canInstall) return
        if (!context.packageManager.canRequestPackageInstalls()) {
            _state.value = UpdateState.NeedsPermission(release)
            return
        }
        download(context.applicationContext, release)
    }

    fun openPermissionSettings(context: Context) {
        val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    /** Back from Android's settings: continue when the permission was granted. */
    fun onResume(context: Context) {
        val now = _state.value
        if (now is UpdateState.NeedsPermission && context.packageManager.canRequestPackageInstalls()) {
            download(context.applicationContext, now.release)
        }
    }

    private fun download(context: Context, release: Release) {
        _state.value = UpdateState.Downloading(release, 0)
        scope.launch {
            val apk = try {
                Updater.download(context, release) { pct -> _state.value = UpdateState.Downloading(release, pct) }
            } catch (_: ChecksumException) {
                _state.value = UpdateState.Failed(R.string.app_update_checksum)
                return@launch
            } catch (_: Exception) {
                _state.value = UpdateState.Failed(R.string.app_update_download_failed)
                return@launch
            }
            _state.value = UpdateState.Installing
            try {
                Updater.install(context, apk)
            } catch (_: Exception) {
                _state.value = UpdateState.Failed(R.string.app_update_install_failed)
            }
        }
    }

    internal fun installerOpened() {
        if (_state.value is UpdateState.Installing) _state.value = UpdateState.Idle
    }

    internal fun installFailed() {
        _state.value = UpdateState.Failed(R.string.app_update_install_failed)
    }
}
