package com.familia.listacompra.notifications

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequest
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

/** Decide cuándo se buscan novedades de la familia. */
interface FamilyNewsScheduler {
    /** Las busca ahora y después cada cierto tiempo, también tras reiniciar el móvil. */
    fun start()

    fun stop()

    /** Las busca una vez sin esperar, para poder probarlo. */
    fun checkNow()
}

private const val PERIODIC_WORK = "family_news"
private const val ONE_TIME_WORK = "family_news_now"

class WorkManagerNewsScheduler(private val context: Context) : FamilyNewsScheduler {

    private val workManager get() = WorkManager.getInstance(context)

    private val needsNetwork = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .build()

    override fun start() {
        // 15 minutos, el mínimo que permite Android. Puede retrasarse para ahorrar batería.
        val request = PeriodicWorkRequestBuilder<FamilyNewsWorker>(
            PeriodicWorkRequest.MIN_PERIODIC_INTERVAL_MILLIS,
            TimeUnit.MILLISECONDS,
        ).setConstraints(needsNetwork).build()
        workManager.enqueueUniquePeriodicWork(
            PERIODIC_WORK,
            ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE,
            request,
        )
    }

    override fun stop() {
        workManager.cancelUniqueWork(PERIODIC_WORK)
    }

    override fun checkNow() {
        val request = OneTimeWorkRequestBuilder<FamilyNewsWorker>()
            .setConstraints(needsNetwork)
            .build()
        workManager.enqueueUniqueWork(ONE_TIME_WORK, ExistingWorkPolicy.KEEP, request)
    }
}
