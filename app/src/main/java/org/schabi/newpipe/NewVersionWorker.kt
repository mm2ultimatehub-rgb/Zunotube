package org.schabi.newpipe

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.PendingIntentCompat
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.core.net.toUri
import androidx.preference.PreferenceManager
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import java.io.IOException
import org.json.JSONException
import org.json.JSONObject
import org.schabi.newpipe.extractor.downloader.Response
import org.schabi.newpipe.extractor.exceptions.ReCaptchaException
import org.schabi.newpipe.util.ReleaseVersionUtil

class NewVersionWorker(
    context: Context,
    workerParams: WorkerParameters
) : Worker(context, workerParams) {

    private fun showManualCheckFailed() {
        if (inputData.getBoolean(IS_MANUAL, false)) {
            ContextCompat.getMainExecutor(applicationContext).execute {
                Toast.makeText(
                    applicationContext,
                    R.string.update_check_failed_toast,
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    /**
     * Notifies the user about a newer release. The notification opens the release notes,
     * while its action button opens the exact signed APK asset.
     */
    private fun compareAppVersionAndShowNotification(
        versionName: String,
        releaseNotes: String,
        releasePageUrl: String,
        apkLocationUrl: String,
        versionCode: Int
    ) {
        if (BuildConfig.VERSION_CODE >= versionCode) {
            if (inputData.getBoolean(IS_MANUAL, false)) {
                ContextCompat.getMainExecutor(applicationContext).execute {
                    Toast.makeText(
                        applicationContext,
                        R.string.app_update_unavailable_toast,
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
            return
        }

        val releaseIntent = Intent(Intent.ACTION_VIEW, releasePageUrl.toUri()).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val releasePendingIntent = PendingIntentCompat.getActivity(
            applicationContext,
            1,
            releaseIntent,
            PendingIntent.FLAG_UPDATE_CURRENT,
            false
        )

        val downloadIntent = Intent(Intent.ACTION_VIEW, apkLocationUrl.toUri()).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val downloadPendingIntent = PendingIntentCompat.getActivity(
            applicationContext,
            2,
            downloadIntent,
            PendingIntent.FLAG_UPDATE_CURRENT,
            false
        )

        val notesPreview = releaseNotes
            .lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .filterNot {
                it.startsWith("Version:", ignoreCase = true) ||
                    it.startsWith("Version Code:", ignoreCase = true) ||
                    it.startsWith("Package:", ignoreCase = true) ||
                    it.startsWith("Signed with", ignoreCase = true) ||
                    it.equals("ZunoTube Android release.", ignoreCase = true)
            }
            .take(6)
            .joinToString("\n")
            .take(1200)
            .ifBlank {
                applicationContext.getString(
                    R.string.app_update_available_notification_text,
                    versionName
                )
            }

        val channelId = applicationContext.getString(R.string.app_update_notification_channel_id)
        val notification = NotificationCompat.Builder(applicationContext, channelId)
            .setSmallIcon(R.drawable.ic_newpipe_update)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(releasePendingIntent)
            .setContentTitle(
                applicationContext.getString(R.string.app_update_available_notification_title)
            )
            .setContentText(
                applicationContext.getString(
                    R.string.app_update_available_notification_text,
                    versionName
                )
            )
            .setStyle(NotificationCompat.BigTextStyle().bigText(notesPreview))
            .addAction(
                R.drawable.ic_file_download,
                applicationContext.getString(R.string.download_update_apk),
                downloadPendingIntent
            )
            .build()

        val notificationManager = NotificationManagerCompat.from(applicationContext)
        if (notificationManager.areNotificationsEnabled()) {
            notificationManager.notify(2000, notification)
        }
    }

    @Throws(IOException::class, ReCaptchaException::class)
    private fun checkNewVersion() {
        if (!ReleaseVersionUtil.isReleaseApk) {
            return
        }

        if (!inputData.getBoolean(IS_MANUAL, false)) {
            val prefs = PreferenceManager.getDefaultSharedPreferences(applicationContext)
            val expiry = prefs.getLong(applicationContext.getString(R.string.update_expiry_key), 0)
            if (!ReleaseVersionUtil.isLastUpdateCheckExpired(expiry)) {
                return
            }
        }

        val response = DownloaderImpl.getInstance().get(ZUNOTUBE_RELEASES_API_URL)
        handleResponse(response)
    }

    private fun saveUpdateCheckExpiry(response: Response) {
        try {
            val newExpiry = ReleaseVersionUtil.coerceUpdateCheckExpiry(response.getHeader("expires"))
            PreferenceManager.getDefaultSharedPreferences(applicationContext).edit {
                putLong(applicationContext.getString(R.string.update_expiry_key), newExpiry)
            }
        } catch (e: Exception) {
            if (DEBUG) {
                Log.w(TAG, "Could not extract and save new expiry date", e)
            }
        }
    }

    private fun handleResponse(response: Response) {
        try {
            val release = JSONObject(response.responseBody())
            val versionName = release.optString("tag_name").removePrefix("v")
            val releaseNotes = release.optString("body")
            val versionCode = Regex(
                """(?im)^version code:\s*(\d+)\s*$"""
            ).find(releaseNotes)?.groupValues?.get(1)?.toIntOrNull()

            val releasePageUrl = release.optString("html_url")
                .takeIf { it.startsWith(RELEASE_PAGE_PREFIX) }
                ?: RELEASES_URL

            val assets = release.optJSONArray("assets")
            var apkLocationUrl: String? = null
            if (assets != null) {
                for (index in 0 until assets.length()) {
                    val asset = assets.optJSONObject(index) ?: continue
                    val name = asset.optString("name")
                    val url = asset.optString("browser_download_url")
                    val contentType = asset.optString("content_type")
                    val size = asset.optLong("size", 0L)
                    if (name.endsWith(".apk", ignoreCase = true) &&
                        url.startsWith(APK_DOWNLOAD_PREFIX) &&
                        contentType == APK_CONTENT_TYPE &&
                        size > 0L
                    ) {
                        apkLocationUrl = url
                        break
                    }
                }
            }

            if (versionName.isNotBlank() && versionCode != null && apkLocationUrl != null) {
                saveUpdateCheckExpiry(response)
                compareAppVersionAndShowNotification(
                    versionName,
                    releaseNotes,
                    releasePageUrl,
                    apkLocationUrl,
                    versionCode
                )
            } else {
                if (DEBUG) {
                    Log.w(TAG, "Latest ZunoTube release has no valid version code or signed APK asset")
                }
                showManualCheckFailed()
            }
        } catch (e: JSONException) {
            if (DEBUG) {
                Log.w(TAG, "Could not parse latest ZunoTube release JSON", e)
            }
            showManualCheckFailed()
        }
    }

    override fun doWork(): Result {
        return try {
            checkNewVersion()
            Result.success()
        } catch (e: IOException) {
            Log.w(TAG, "Could not fetch ZunoTube release API: probably network problem", e)
            showManualCheckFailed()
            Result.failure()
        } catch (e: ReCaptchaException) {
            Log.e(TAG, "ReCaptchaException should never happen here.", e)
            showManualCheckFailed()
            Result.failure()
        }
    }

    companion object {
        private val DEBUG = MainActivity.DEBUG
        private val TAG = NewVersionWorker::class.java.simpleName
        private const val ZUNOTUBE_RELEASES_API_URL =
            "https://api.github.com/repos/mm2ultimatehub-rgb/Zunotube/releases/latest"
        private const val RELEASES_URL = "https://github.com/mm2ultimatehub-rgb/Zunotube/releases"
        private const val RELEASE_PAGE_PREFIX =
            "https://github.com/mm2ultimatehub-rgb/Zunotube/releases/"
        private const val APK_DOWNLOAD_PREFIX =
            "https://github.com/mm2ultimatehub-rgb/Zunotube/releases/download/"
        private const val APK_CONTENT_TYPE = "application/vnd.android.package-archive"
        private const val UPDATE_CHECK_WORK_NAME = "zunotube_release_update_check"
        private const val IS_MANUAL = "isManual"

        @JvmStatic
        fun enqueueNewVersionCheckingWork(context: Context, isManual: Boolean) {
            val workRequest = OneTimeWorkRequestBuilder<NewVersionWorker>()
                .setInputData(workDataOf(IS_MANUAL to isManual))
                .build()
            val workPolicy = if (isManual) {
                ExistingWorkPolicy.REPLACE
            } else {
                ExistingWorkPolicy.KEEP
            }
            WorkManager.getInstance(context).enqueueUniqueWork(
                UPDATE_CHECK_WORK_NAME,
                workPolicy,
                workRequest
            )
        }
    }
}
