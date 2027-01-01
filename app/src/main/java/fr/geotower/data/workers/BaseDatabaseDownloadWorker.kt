package fr.geotower.data.workers

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import fr.geotower.MainActivity
import fr.geotower.R
import fr.geotower.data.config.RemoteFeatureFlags
import fr.geotower.data.db.DbOperationTimings
import fr.geotower.data.notifications.NotificationHistoryStore
import fr.geotower.utils.AppLogger
import fr.geotower.utils.AppNotifications
import fr.geotower.utils.NotificationIconResources
import kotlinx.coroutines.CancellationException

/**
 * Socle commun aux workers de téléchargement de bases de données (mobile, radio, eNB/gNB) :
 * service de premier plan, progression, pause/reprise, notification Android 16 Baklava,
 * historique de notifications, retries et deep-link vers la carte de réglages correspondante.
 */
abstract class BaseDatabaseDownloadWorker(
    protected val appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    protected abstract val logTag: String
    protected abstract val featureFlagTarget: RemoteFeatureFlags.DatabaseTarget
    protected abstract val timingKey: String
    protected abstract val pauseOperationKey: String
    protected abstract val progressNotificationId: Int
    protected abstract val resultNotificationId: Int
    protected abstract val historyType: String

    protected abstract fun databaseDisplayName(): String
    protected abstract fun settingsSectionAnchor(): String
    protected abstract fun hasExistingValidDatabase(): Boolean
    protected abstract suspend fun performDownload(onProgress: suspend (Int) -> Unit): Boolean

    private val notificationManager: NotificationManager by lazy {
        appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    }

    private var isUpdatingExistingDatabase = false

    override suspend fun doWork(): Result {
        if (!RemoteFeatureFlags.isDatabaseDownloadAllowed(featureFlagTarget)) {
            return Result.success()
        }

        createChannel()
        DbOperationTimings.markStart(appContext, timingKey)
        return try {
            isUpdatingExistingDatabase = hasExistingValidDatabase()
            setForeground(createForegroundInfo(0))
            awaitIfPaused(0)

            val success = performDownload { progress ->
                awaitIfPaused(progress)
                setProgress(workDataOf(KEY_PROGRESS to progress, KEY_PAUSED to false))
                notifySafely(progressNotificationId, createProgressNotification(progress, paused = false))
            }

            if (success) {
                OperationPauseStore.clear(appContext, pauseOperationKey)
                DbOperationTimings.finish(appContext, timingKey)
                setProgress(workDataOf(KEY_PROGRESS to 100, KEY_PAUSED to false))
                showSuccessNotification()
                Result.success(
                    workDataOf(
                        DownloadNotificationCenter.KEY_SUCCESSFUL_DATABASE_DOWNLOAD to true,
                        DownloadNotificationCenter.KEY_DATABASE_DISPLAY_NAME to databaseDisplayName()
                    )
                )
            } else {
                OperationPauseStore.clear(appContext, pauseOperationKey)
                DbOperationTimings.clearStart(appContext, timingKey)
                showErrorNotification()
                failureResult()
            }
        } catch (e: CancellationException) {
            DbOperationTimings.clearStart(appContext, timingKey)
            cancelSafely(progressNotificationId)
            throw e
        } catch (e: Exception) {
            AppLogger.w(logTag, "Database download worker failed", e)
            retryOrFail()
        }
    }

    private fun retryOrFail(): Result {
        OperationPauseStore.clear(appContext, pauseOperationKey)
        cancelSafely(progressNotificationId)
        return if (runAttemptCount < MAX_RETRY_ATTEMPTS) {
            Result.retry()
        } else {
            DbOperationTimings.clearStart(appContext, timingKey)
            showErrorNotification()
            failureResult()
        }
    }

    /** Dans une mise à jour groupée, une erreur est déjà notifiée et ne doit pas bloquer la suite. */
    private fun failureResult(): Result =
        if (inputData.getBoolean(KEY_CONTINUE_AFTER_FAILURE, false)) Result.success() else Result.failure()

    private fun notifySafely(id: Int, notification: Notification) {
        // Les notifications de fin obéissent à l'interrupteur maître ; celle de progression est
        // imposée par Android tant que le service de premier plan tourne.
        if (id != progressNotificationId && !AppNotifications.canPost(appContext)) return
        runCatching {
            notificationManager.notify(id, notification)
        }.onFailure { error ->
            AppLogger.w(logTag, "Database download notification update failed", error)
        }
    }

    private fun cancelSafely(id: Int) {
        runCatching { notificationManager.cancel(id) }
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                appContext.getString(R.string.notification_database_channel_name),
                NotificationManager.IMPORTANCE_LOW
            )
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun createForegroundInfo(progress: Int): ForegroundInfo {
        val notification = createProgressNotification(progress)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(progressNotificationId, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            ForegroundInfo(progressNotificationId, notification)
        }
    }

    private fun createProgressNotification(progress: Int, paused: Boolean = false): Notification {
        val databaseName = databaseDisplayName()
        val title = appContext.getString(
            if (isUpdatingExistingDatabase) R.string.notification_database_download_title
            else R.string.notification_database_first_download_title,
            databaseName
        )
        val content = if (paused) {
            appContext.getString(R.string.appstrings_operation_paused)
        } else {
            appContext.getString(R.string.notification_database_download_progress, progress)
        }
        val pendingIntent = settingsPendingIntent(0, showSuccessPopup = false)
        val cancelLabel = appContext.getString(R.string.appstrings_download_cancel)
        val cancelIntent = WorkManager.getInstance(appContext).createCancelPendingIntent(id)
        val actionIconRes = NotificationIconResources.smallIconRes(appContext)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA) {
            val progressStyle = Notification.ProgressStyle()
                .setProgress(progress)
                .setProgressSegments(listOf(Notification.ProgressStyle.Segment(100)))

            val nativeBuilder = Notification.Builder(appContext, CHANNEL_ID)
                .setContentTitle(title)
                .setContentText(content)
                .setContentIntent(pendingIntent)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setCategory(Notification.CATEGORY_PROGRESS)
                .setStyle(progressStyle)
                .addAction(
                    Notification.Action.Builder(
                        Icon.createWithResource(appContext, actionIconRes),
                        cancelLabel,
                        cancelIntent
                    ).build()
                )
            NotificationIconResources.applyTo(nativeBuilder, appContext)

            runCatching {
                Notification.Builder::class.java
                    .getMethod("setShortCriticalText", CharSequence::class.java)
                    .invoke(nativeBuilder, "$progress%")
            }
            runCatching {
                Notification.Builder::class.java
                    .getMethod("setRequestPromotedOngoing", Boolean::class.javaPrimitiveType)
                    .invoke(nativeBuilder, true)
            }

            return nativeBuilder.build().apply {
                extras.putBoolean("android.requestPromotedOngoing", true)
                extras.putString("android.shortCriticalText", "$progress%")
            }
        }

        val builder = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(content)
            .setContentIntent(pendingIntent)
            .setProgress(100, progress, false)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .addAction(actionIconRes, cancelLabel, cancelIntent)
        NotificationIconResources.applyTo(builder, appContext)
        return builder.build()
    }

    private suspend fun awaitIfPaused(progress: Int) {
        if (!OperationPauseStore.isPaused(appContext, pauseOperationKey)) return
        setProgress(workDataOf(KEY_PROGRESS to progress, KEY_PAUSED to true))
        notifySafely(progressNotificationId, createProgressNotification(progress, paused = true))
        OperationPauseStore.awaitUntilResumed(appContext, pauseOperationKey)
        setProgress(workDataOf(KEY_PROGRESS to progress, KEY_PAUSED to false))
        notifySafely(progressNotificationId, createProgressNotification(progress, paused = false))
    }

    private fun showSuccessNotification() {
        recordHistory(NotificationHistoryStore.STATUS_SUCCESS)
        val databaseName = databaseDisplayName()
        val notification = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setContentTitle(appContext.getString(R.string.notification_database_downloaded_title, databaseName))
            .setContentText(appContext.getString(R.string.notification_database_downloaded_content, databaseName))
            .setContentIntent(settingsPendingIntent(1, showSuccessPopup = true))
            .setAutoCancel(true)
            .let { NotificationIconResources.applyTo(it, appContext) }
            .build()
        notifySafely(resultNotificationId, notification)
    }

    private fun showErrorNotification() {
        recordHistory(NotificationHistoryStore.STATUS_ERROR)
        val notification = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setContentTitle(
                appContext.getString(R.string.notification_database_download_failed_title, databaseDisplayName())
            )
            .setContentText(appContext.getString(R.string.notification_database_download_failed_content))
            .setContentIntent(settingsPendingIntent(2, showSuccessPopup = false))
            .setAutoCancel(true)
            .let { NotificationIconResources.applyTo(it, appContext) }
            .build()
        notifySafely(resultNotificationId, notification)
    }

    /** Consigne l'événement même lorsque les notifications système sont désactivées. */
    private fun recordHistory(status: String) {
        NotificationHistoryStore.record(
            context = appContext,
            type = historyType,
            status = status,
            target = "geotower://settings?section=${settingsSectionAnchor()}",
            posted = AppNotifications.canPost(appContext)
        )
    }

    private fun settingsPendingIntent(requestCode: Int, showSuccessPopup: Boolean): PendingIntent {
        val intent = Intent(appContext, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            data = Uri.parse("geotower://settings?section=${settingsSectionAnchor()}")
            if (showSuccessPopup) {
                putExtra("SHOW_DB_SUCCESS_POPUP", true)
                putExtra(DownloadNotificationCenter.EXTRA_DATABASE_DISPLAY_NAME, databaseDisplayName())
            }
        }
        val uniqueRequestCode = if (requestCode == 0) progressNotificationId else resultNotificationId + requestCode
        return PendingIntent.getActivity(
            appContext,
            uniqueRequestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        const val CHANNEL_ID = "db_download_channel"
        const val KEY_PROGRESS = "progress"
        const val KEY_PAUSED = "paused"
        const val KEY_CONTINUE_AFTER_FAILURE = "continue_after_failure"
        private const val MAX_RETRY_ATTEMPTS = 3
    }
}
