package com.example.util

import android.Manifest
import android.app.RecoverableSecurityException
import android.content.Context
import android.content.Intent
import android.content.IntentSender
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.Settings
import androidx.core.content.ContextCompat
import java.io.File

sealed class StorageDeleteResult {
    data class Deleted(val deletedCount: Int) : StorageDeleteResult()
    data class NeedsPermission(
        val intentSender: IntentSender,
        val pendingTrackIds: List<String>,
        val deletedTrackIds: List<String> = emptyList()
    ) : StorageDeleteResult()
    data class Failed(val reason: String) : StorageDeleteResult()
}

sealed class TagWriteResult {
    data class Success(
        val embeddedInFile: Boolean,
        val updatedMediaStore: Boolean
    ) : TagWriteResult()
    data class NeedsPermission(
        val intentSender: IntentSender
    ) : TagWriteResult()
    data class Failed(val reason: String) : TagWriteResult()
}

/**
 * Unified storage access helper covering:
 * - Android 11+ (API 30-36) `MANAGE_EXTERNAL_STORAGE` (All Files Access)
 * - Play-friendly Scoped Storage consent requests (`MediaStore.createDeleteRequest` / `createWriteRequest`)
 * - Android 10 (API 29) `RecoverableSecurityException`
 * - Legacy API 24-28 `READ_EXTERNAL_STORAGE` / `WRITE_EXTERNAL_STORAGE`
 */
object StorageAccessHelper {

    fun hasAllFilesAccess(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                Environment.isExternalStorageManager()
            } catch (_: Exception) {
                false
            }
        } else {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.WRITE_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
        }
    }

    fun hasAudioReadAccess(context: Context): Boolean {
        if (hasAllFilesAccess(context)) return true
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_MEDIA_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
        }
    }

    fun isAppOwnedFile(context: Context, filePath: String?): Boolean {
        if (filePath.isNullOrBlank()) return false
        return try {
            val fileCanonical = File(filePath).canonicalPath
            val filesDirCanonical = context.filesDir.canonicalPath
            val cacheDirCanonical = context.cacheDir.canonicalPath
            fileCanonical.startsWith(filesDirCanonical) || fileCanonical.startsWith(cacheDirCanonical)
        } catch (_: Exception) {
            false
        }
    }

    fun buildAllFilesAccessIntent(context: Context): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                data = Uri.parse("package:${context.packageName}")
            }
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:${context.packageName}")
            }
        }
    }

    fun createDeleteIntentSender(context: Context, uris: List<Uri>): IntentSender? {
        if (uris.isEmpty()) return null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            return try {
                MediaStore.createDeleteRequest(context.contentResolver, uris).intentSender
            } catch (_: Exception) {
                null
            }
        }
        return null
    }

    fun createWriteIntentSender(context: Context, uris: List<Uri>): IntentSender? {
        if (uris.isEmpty()) return null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            return try {
                MediaStore.createWriteRequest(context.contentResolver, uris).intentSender
            } catch (_: Exception) {
                null
            }
        }
        return null
    }

    fun resolveRecoverableSecurityIntentSender(throwable: Throwable): IntentSender? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && throwable is RecoverableSecurityException) {
            try {
                throwable.userAction.actionIntent.intentSender
            } catch (_: Exception) {
                null
            }
        } else {
            null
        }
    }
}
