package fr.geotower.data.workers

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import fr.geotower.R
import fr.geotower.data.api.EnbDatabaseDownloader
import fr.geotower.data.config.RemoteFeatureFlags
import fr.geotower.data.db.DbOperationTimings
import fr.geotower.data.db.EnbDatabaseValidator
import fr.geotower.data.notifications.NotificationHistoryStore
import java.util.concurrent.TimeUnit

/** Téléchargement de la base des identifiants eNB/gNB. */
class EnbDatabaseDownloadWorker(
    context: Context,
    params: WorkerParameters
) : BaseDatabaseDownloadWorker(context, params) {

    override val logTag: String = "GeoTowerEnbDb"
    override val featureFlagTarget = RemoteFeatureFlags.DatabaseTarget.ENB
    override val timingKey: String = DbOperationTimings.ENB_DOWNLOAD
    override val pauseOperationKey: String = OperationPauseStore.ENB_DB_DOWNLOAD
    override val progressNotificationId: Int = DownloadNotificationCenter.ENB_DB_DOWNLOAD_PROGRESS_NOTIFICATION_ID
    override val resultNotificationId: Int = DownloadNotificationCenter.ENB_DB_DOWNLOAD_RESULT_NOTIFICATION_ID
    override val historyType: String = NotificationHistoryStore.TYPE_DB_ENB

    override fun databaseDisplayName(): String =
        appContext.getString(R.string.notification_history_type_db_enb)

    override fun settingsSectionAnchor(): String = "db_enb"

    override fun hasExistingValidDatabase(): Boolean =
        EnbDatabaseValidator.validateDatabaseFile(
            appContext.getDatabasePath(EnbDatabaseValidator.DB_NAME)
        ).isValid

    override suspend fun performDownload(onProgress: suspend (Int) -> Unit): Boolean =
        EnbDatabaseDownloader.downloadUpdate(appContext, onProgress)

    companion object {
        const val UNIQUE_WORK_NAME = "enb_db_download"
        const val WORK_TAG = "database_download_enb"
        const val KEY_PROGRESS = BaseDatabaseDownloadWorker.KEY_PROGRESS
        const val KEY_PAUSED = BaseDatabaseDownloadWorker.KEY_PAUSED

        fun buildRequest(
            continueAfterFailure: Boolean = false,
            bulkActionTag: String? = null
        ) = OneTimeWorkRequestBuilder<EnbDatabaseDownloadWorker>()
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
            )
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .setInputData(workDataOf(KEY_CONTINUE_AFTER_FAILURE to continueAfterFailure))
            .addTag(WORK_TAG)
            .addTag(DownloadNotificationCenter.DATABASE_DOWNLOADS_WORK_TAG)
            .apply { bulkActionTag?.let(::addTag) }
            .build()

        fun enqueue(workManager: WorkManager) {
            workManager.enqueueUniqueWork(
                UNIQUE_WORK_NAME,
                ExistingWorkPolicy.KEEP,
                buildRequest()
            )
        }
    }
}
