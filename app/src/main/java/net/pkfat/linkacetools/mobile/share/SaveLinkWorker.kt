/*
 * LinkAce Tools: Mobile Browser
 * A production of The Ministry of Digital Affairs
 */
package net.pkfat.linkacetools.mobile.share

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import kotlinx.coroutines.CancellationException
import net.pkfat.linkacetools.mobile.data.ApiException
import net.pkfat.linkacetools.mobile.data.LinkAceApi
import net.pkfat.linkacetools.mobile.data.NewLink
import net.pkfat.linkacetools.mobile.data.SettingsStore
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Saves a link in the background when the popup couldn't (offline, server
 * down, rate limited). Android runs it once there's a network connection and
 * retries with growing gaps, even if the app is closed or the phone restarts.
 */
class SaveLinkWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val payload = inputData.getString(KEY_LINK) ?: return Result.failure()
        val link = LinkAceApi.json.decodeFromString(NewLink.serializer(), payload)
        val config = SettingsStore(applicationContext).current()
        if (!config.isComplete) return Result.failure()

        return try {
            config.api().createLink(link)
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (e: ApiException) {
            if (e.retryable && runAttemptCount < MAX_RETRIES) Result.retry() else Result.failure()
        } catch (e: IOException) {
            if (runAttemptCount < MAX_RETRIES) Result.retry() else Result.failure()
        }
    }

    companion object {
        private const val KEY_LINK = "link"
        private const val MAX_RETRIES = 10

        fun enqueue(context: Context, link: NewLink) {
            val request = OneTimeWorkRequestBuilder<SaveLinkWorker>()
                .setInputData(workDataOf(KEY_LINK to LinkAceApi.json.encodeToString(NewLink.serializer(), link)))
                .setConstraints(
                    Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
                )
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
                .build()
            WorkManager.getInstance(context).enqueue(request)
        }
    }
}
