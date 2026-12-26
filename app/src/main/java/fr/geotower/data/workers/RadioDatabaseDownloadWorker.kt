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
import fr.geotower.data.api.RadioDatabaseDownloader
import fr.geotower.data.config.RemoteFeatureFlags
import fr.geotower.data.db.DbOperationTimings
import fr.geotower.data.db.RadioDatabaseValidator
import fr.geotower.data.notifications.NotificationHistoryStore
import java.util.concurrent.TimeUnit

/** Téléchargement de la base radio (FM/DAB+/TV/etc.). */
class RadioDatabaseDownloadWorker(
    context: Context,
    params: WorkerParameters
) : BaseDatabaseDownloadWorker(context, params) {

    override val logTag: String = "GeoTowerRadioDb"
    override val featureFlagTarget = RemoteFeatureFlags.DatabaseTarget.RADIO
    override val timingKey: String = DbOperationTimings.RADIO_DOWNLOAD
    override val pauseOperationKey: String = OperationPauseStore.RADIO_DB_DOWNLOAD
    override val progressNotificationId: Int = DownloadNotificationCenter.RADIO_DB_DOWNLOAD_PROGRESS_NOTIFICATION_ID
    override val resultNotificationId: Int = DownloadNotificationCenter.RADIO_DB_DOWNLOAD_RESULT_NOTIFICATION_ID
    override val historyType: String = NotificationHistoryStore.TYPE_DB_RADIO

    override fun databaseDisplayName(): String =
        appContext.getString(R.string.notification_history_type_db_radio)

    override fun settingsSectionAnchor(): String = "db_radio"

    override fun hasExistingValidDatabase(): Boolean =
        RadioDatabaseValidator.validateDatabaseFile(
            appContext.getDatabasePath(RadioDatabaseValidator.DB_NAME)
        ).isValid

    override suspend fun performDownload(onProgress: suspend (Int) -> Unit): Boolean =
        RadioDatabaseDownloader.downloadUpdate(appContext, onProgress)

    companion object {
        const val UNIQUE_WORK_NAME = "radio_db_download"
        const val WORK_TAG = "database_download_radio"
        const val KEY_PROGRESS = BaseDatabaseDownloadWorker.KEY_PROGRESS
        const val KEY_PAUSED = BaseDatabaseDownloadWorker.KEY_PAUSED

        fun buildRequest(
            continueAfterFailure: Boolean = false,
            bulkActionTag: String? = null
        ) = OneTimeWorkRequestBuilder<RadioDatabaseDownloadWorker>()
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
