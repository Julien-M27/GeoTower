package fr.geotower.data.workers

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequest
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import fr.geotower.R
import fr.geotower.data.api.DatabaseDownloader
import fr.geotower.data.config.RemoteFeatureFlags
import fr.geotower.data.db.DatabaseCountry
import fr.geotower.data.db.DatabaseCountryStore
import fr.geotower.data.db.DbOperationTimings
import fr.geotower.data.db.GeoTowerDatabaseValidator
import fr.geotower.data.notifications.NotificationHistoryStore
import java.util.concurrent.TimeUnit

class DatabaseDownloadWorker(
    context: Context,
    params: WorkerParameters
) : BaseDatabaseDownloadWorker(context, params) {

    override val logTag: String = "GeoTowerDb"
    override val featureFlagTarget = RemoteFeatureFlags.DatabaseTarget.MOBILE
    override val timingKey: String = DbOperationTimings.MOBILE_DOWNLOAD
    override val pauseOperationKey: String = OperationPauseStore.MOBILE_DB_DOWNLOAD
    override val progressNotificationId: Int
        get() = if (targetCountry() == DatabaseCountry.CA) {
            DownloadNotificationCenter.CA_DB_DOWNLOAD_PROGRESS_NOTIFICATION_ID
        } else {
            DownloadNotificationCenter.DB_DOWNLOAD_PROGRESS_NOTIFICATION_ID
        }
    override val resultNotificationId: Int
        get() = if (targetCountry() == DatabaseCountry.CA) {
            DownloadNotificationCenter.CA_DB_DOWNLOAD_RESULT_NOTIFICATION_ID
        } else {
            DownloadNotificationCenter.DB_DOWNLOAD_RESULT_NOTIFICATION_ID
        }
    override val historyType: String = NotificationHistoryStore.TYPE_DB_MOBILE

    private fun targetCountry(): DatabaseCountry =
        inputData.getString(KEY_COUNTRY)
            ?.let { raw -> runCatching { DatabaseCountry.valueOf(raw) }.getOrNull() }
            ?: GeoTowerDatabaseValidator.activeCountry(appContext)

    override fun databaseDisplayName(): String {
        val base = appContext.getString(R.string.notification_history_type_db_mobile)
        val country = if (targetCountry() == DatabaseCountry.CA) "Canada" else "France"
        return "$base ($country)"
    }

    override fun settingsSectionAnchor(): String =
        if (targetCountry() == DatabaseCountry.CA) "db_mobile_ca" else "db_mobile_fr"

    override fun hasExistingValidDatabase(): Boolean =
        GeoTowerDatabaseValidator
            .getInstalledDatabaseStatus(appContext, country = targetCountry())
            .state == GeoTowerDatabaseValidator.LocalDatabaseState.VALID

    override suspend fun performDownload(onProgress: suspend (Int) -> Unit): Boolean =
        DatabaseDownloader.downloadUpdate(appContext, country = targetCountry(), onProgress = onProgress)

    companion object {
        const val UNIQUE_WORK_NAME = "db_download"
        const val WORK_TAG = "database_download_mobile"
        const val KEY_PROGRESS = BaseDatabaseDownloadWorker.KEY_PROGRESS
        const val KEY_PAUSED = BaseDatabaseDownloadWorker.KEY_PAUSED
        private const val KEY_COUNTRY = "country"

        fun countryTag(country: DatabaseCountry): String =
            "database_download_country_${country.code}"

        fun buildRequest(
            continueAfterFailure: Boolean = false,
            bulkActionTag: String? = null,
            country: DatabaseCountry? = null
        ): OneTimeWorkRequest {
            val resolvedCountry = country ?: DatabaseCountryStore.getActive()
            return OneTimeWorkRequestBuilder<DatabaseDownloadWorker>()
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build()
                )
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
                .setInputData(
                    workDataOf(
                        KEY_CONTINUE_AFTER_FAILURE to continueAfterFailure,
                        KEY_COUNTRY to resolvedCountry.name
                    )
                )
                .addTag(WORK_TAG)
                .addTag(countryTag(resolvedCountry))
                .addTag(DownloadNotificationCenter.DATABASE_DOWNLOADS_WORK_TAG)
                .apply { bulkActionTag?.let(::addTag) }
                .build()
        }

        fun uniqueWorkNameFor(country: DatabaseCountry): String =
            "${UNIQUE_WORK_NAME}_${country.code}"

        fun enqueue(
            workManager: WorkManager,
            country: DatabaseCountry? = null
        ) {
            val resolvedCountry = country ?: DatabaseCountryStore.getActive()
            workManager.enqueueUniqueWork(
                uniqueWorkNameFor(resolvedCountry),
                ExistingWorkPolicy.KEEP,
                buildRequest(country = resolvedCountry)
            )
        }
    }
}
